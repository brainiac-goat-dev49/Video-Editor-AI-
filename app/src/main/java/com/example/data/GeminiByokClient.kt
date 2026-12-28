package com.example.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import okhttp3.Call
import okhttp3.Callback
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.URLEncoder
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

data class GeminiChatResult(
    val ok: Boolean,
    val text: String,
    val sources: List<GroundingSource> = emptyList(),
    val elapsedSeconds: Float = 0f,
    val modelUsed: String = "",
)

/**
 * Direct BYOK client for Google's Generative Language REST API (no Firebase, no Canvas keyless proxy).
 * Features:
 * - Automatic model fallback chain (404 / 429 / 503 switch seamlessly to the next working model)
 * - Live on-device web search grounding + optional Gemini google_search tool with graceful fallback
 * - Real /v1beta/models verification against the user's API key
 */
object GeminiByokClient {
    private const val BASE_URL = "https://generativelanguage.googleapis.com/v1beta/models/"
    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(90, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()

    private fun effectiveMaxTokensForModel(modelId: String, requested: Int): Int {
        val ceiling = if (modelId.contains("2.0")) 8192 else 32768
        return requested.coerceIn(256, ceiling)
    }

    private suspend fun executeCancellable(req: Request): Pair<Int, String> =
        suspendCancellableCoroutine { cont ->
            val call: Call = client.newCall(req)
            cont.invokeOnCancellation { call.cancel() }
            call.enqueue(
                object : Callback {
                    override fun onFailure(call: Call, e: IOException) {
                        if (cont.isActive) cont.resumeWithException(e)
                    }

                    override fun onResponse(call: Call, response: Response) {
                        response.use { resp ->
                            val code = resp.code
                            val body = runCatching { resp.body?.string().orEmpty() }.getOrDefault("")
                            if (cont.isActive) cont.resume(code to body)
                        }
                    }
                },
            )
        }

    suspend fun checkModelStatus(apiKey: String, selectedModelId: String): GeminiConnectionStatus =
        withContext(Dispatchers.IO) {
            val cleanKey = apiKey.trim()
            val display = modelDisplayName(selectedModelId)
            if (cleanKey.isEmpty()) {
                return@withContext GeminiConnectionStatus.MissingKey(display)
            }
            val primaryModel = resolveRestModelId(selectedModelId)
            val encodedKey = URLEncoder.encode(cleanKey, "UTF-8")

            // Check primary model directly first
            val req = Request.Builder()
                .url("$BASE_URL${URLEncoder.encode(primaryModel, "UTF-8")}?key=$encodedKey")
                .get()
                .build()

            try {
                client.newCall(req).execute().use { resp ->
                    val bodyStr = resp.body?.string().orEmpty()
                    if (resp.isSuccessful) {
                        return@withContext GeminiConnectionStatus.Connected(
                            modelId = primaryModel,
                            modelDisplay = display,
                        )
                    }
                    // If primary model alias returns 404, verify key via models list and pick first available fallback
                    if (resp.code == 404) {
                        val fallback = findFirstAvailableModel(cleanKey)
                        if (fallback != null) {
                            return@withContext GeminiConnectionStatus.Connected(
                                modelId = fallback,
                                modelDisplay = "$display (auto → $fallback)",
                            )
                        }
                    }
                    val errMsg = parseApiError(bodyStr, resp.code)
                    GeminiConnectionStatus.Error(errMsg)
                }
            } catch (e: Exception) {
                GeminiConnectionStatus.Error(e.message ?: "Network error contacting Gemini API")
            }
        }

    private fun findFirstAvailableModel(cleanKey: String): String? = runCatching {
        val encodedKey = URLEncoder.encode(cleanKey, "UTF-8")
        val req = Request.Builder()
            .url("https://generativelanguage.googleapis.com/v1beta/models?key=$encodedKey")
            .get()
            .build()
        client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) return@runCatching null
            val arr = JSONObject(resp.body?.string().orEmpty()).optJSONArray("models") ?: return@runCatching null
            val available = mutableSetOf<String>()
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val methods = obj.optJSONArray("supportedGenerationMethods")
                val supportsGenerate = if (methods == null) false else (0 until methods.length()).any {
                    methods.optString(it) == "generateContent"
                }
                if (supportsGenerate) {
                    val name = obj.optString("name").removePrefix("models/")
                    if (name.isNotBlank()) available.add(name)
                }
            }
            TEXT_MODEL_FALLBACK_ORDER.firstOrNull { it in available }
                ?: available.firstOrNull { it.startsWith("gemini-") && !it.contains("embedding") }
        }
    }.getOrNull()

    suspend fun generateChatReply(
        apiKey: String,
        selectedModelId: String,
        systemInstruction: String,
        history: List<ChatMessage>,
        webSearch: Boolean,
        maxTokens: Int,
        temperature: Float,
    ): GeminiChatResult = withContext(Dispatchers.IO) {
        val startedAt = System.currentTimeMillis()
        val cleanKey = apiKey.trim()
        if (cleanKey.isEmpty()) {
            return@withContext GeminiChatResult(
                ok = false,
                text = "No Gemini API key configured. Paste your own API key in AI Settings (or the chat sliders popover) — this open-source app sends requests directly from your device.",
                elapsedSeconds = 0f,
            )
        }

        // Perform live on-device web search when Web toggle is enabled
        val liveSearchResults = if (webSearch) {
            val lastQuery = history.lastOrNull { it.role == ChatRole.USER }?.text.orEmpty().take(160)
            if (lastQuery.isNotBlank()) WebAndMediaTools.searchWeb(lastQuery, maxResults = 5) else emptyList()
        } else {
            emptyList()
        }

        val liveSources = liveSearchResults.map { GroundingSource(title = it.title, url = it.url) }
        val effectiveSystem = buildString {
            append(systemInstruction.trim())
            if (liveSearchResults.isNotEmpty()) {
                append("\n\nLIVE WEB SEARCH CONTEXT (cite relevant links naturally):\n")
                liveSearchResults.forEachIndexed { idx, r ->
                    append("${idx + 1}. ${r.title} (${r.url})\n")
                    if (r.snippet.isNotBlank()) append("   ${r.snippet}\n")
                }
            }
        }

        // Build clean alternating Gemini contents (skip error/streaming placeholders and merge consecutive roles)
        val contents = JSONArray()
        var lastRole: String? = null
        history.takeLast(24).forEach { msg ->
            if (msg.error || msg.isStreaming) return@forEach
            val bodyText = msg.text.trim()
            if (bodyText.isEmpty()) return@forEach
            val role = if (msg.role == ChatRole.USER) "user" else "model"
            if (contents.length() == 0 && role != "user") return@forEach
            if (role == lastRole && contents.length() > 0) {
                val prevObj = contents.optJSONObject(contents.length() - 1)
                prevObj?.optJSONArray("parts")?.put(JSONObject().put("text", bodyText))
            } else {
                val parts = JSONArray().put(JSONObject().put("text", bodyText))
                contents.put(
                    JSONObject()
                        .put("role", role)
                        .put("parts", parts),
                )
                lastRole = role
            }
        }
        if (contents.length() == 0) {
            return@withContext GeminiChatResult(ok = false, text = "Enter a message first.")
        }

        val primaryModel = resolveRestModelId(selectedModelId)
        val modelChain = buildList {
            add(primaryModel)
            TEXT_MODEL_FALLBACK_ORDER.forEach { if (it !in this) add(it) }
        }
        val encodedKey = URLEncoder.encode(cleanKey, "UTF-8")

        var lastError = "Unable to reach Gemini API."
        for (modelId in modelChain) {
            val attemptWithTool = webSearch && liveSearchResults.isEmpty()
            val result = callGenerateContent(
                encodedKey = encodedKey,
                modelId = modelId,
                systemInstruction = effectiveSystem,
                contents = contents,
                useGoogleSearchTool = attemptWithTool,
                maxTokens = maxTokens,
                temperature = temperature,
            )
            if (result.isSuccess) {
                val (replyText, nativeSources) = result.getOrThrow()
                val elapsed = ((System.currentTimeMillis() - startedAt).coerceAtLeast(100L)) / 1000f
                val mergedSources = buildList {
                    val seen = mutableSetOf<String>()
                    (liveSources + nativeSources).forEach { s ->
                        if (seen.add(s.url)) add(s)
                    }
                }
                return@withContext GeminiChatResult(
                    ok = true,
                    text = replyText,
                    sources = mergedSources,
                    elapsedSeconds = elapsed,
                    modelUsed = modelId,
                )
            }

            val err = result.exceptionOrNull()
            val errMsg = err?.message.orEmpty()
            lastError = errMsg

            // If google_search tool caused 400 on this model, retry the SAME model without the tool
            if (attemptWithTool && (
                    errMsg.contains("INVALID_ARGUMENT", ignoreCase = true) ||
                        errMsg.contains("tool", ignoreCase = true) ||
                        errMsg.contains("google_search", ignoreCase = true)
                    )
            ) {
                val retryPlain = callGenerateContent(
                    encodedKey = encodedKey,
                    modelId = modelId,
                    systemInstruction = effectiveSystem,
                    contents = contents,
                    useGoogleSearchTool = false,
                    maxTokens = maxTokens,
                    temperature = temperature,
                )
                if (retryPlain.isSuccess) {
                    val (replyText, _) = retryPlain.getOrThrow()
                    val elapsed = ((System.currentTimeMillis() - startedAt).coerceAtLeast(100L)) / 1000f
                    return@withContext GeminiChatResult(
                        ok = true,
                        text = replyText,
                        sources = liveSources,
                        elapsedSeconds = elapsed,
                        modelUsed = modelId,
                    )
                }
            }

            // Stop immediately on invalid key / auth error — no point retrying other models
            if (errMsg.contains("API_KEY_INVALID", true) ||
                errMsg.contains("API key not valid", true) ||
                errMsg.contains("PERMISSION_DENIED", true) ||
                errMsg.contains("HTTP 401", true) ||
                errMsg.contains("HTTP 403", true)
            ) {
                break
            }

            // Only continue fallback chain on 404 / 429 / 503 / overloaded errors
            val canFallback = Regex("404|NOT_FOUND|429|RESOURCE_EXHAUSTED|quota|503|UNAVAILABLE|overloaded", RegexOption.IGNORE_CASE)
                .containsMatchIn(errMsg)
            if (!canFallback) break
        }

        val elapsed = ((System.currentTimeMillis() - startedAt).coerceAtLeast(100L)) / 1000f
        GeminiChatResult(
            ok = false,
            text = lastError.ifBlank { "Network error contacting Gemini API." },
            sources = liveSources,
            elapsedSeconds = elapsed,
        )
    }

    /**
     * Multimodal Gemini Vision inspection for project images and webpage screenshots.
     * Returns raw JSON text (or prose fallback) describing what is visible plus suggested crop margins.
     */
    suspend fun analyzeImageWithVision(
        apiKey: String,
        selectedModelId: String,
        base64Jpeg: String,
        analysisPrompt: String,
    ): Result<String> = withContext(Dispatchers.IO) {
        val cleanKey = apiKey.trim()
        if (cleanKey.isEmpty()) {
            return@withContext Result.failure(IllegalStateException("No Gemini API key configured."))
        }
        val primaryModel = resolveRestModelId(selectedModelId)
        val modelChain = buildList {
            add(primaryModel)
            TEXT_MODEL_FALLBACK_ORDER.forEach { if (it !in this) add(it) }
        }
        val encodedKey = URLEncoder.encode(cleanKey, "UTF-8")
        val promptText = buildString {
            appendLine(analysisPrompt.ifBlank { "Analyze this image for video editing B-roll." })
            appendLine()
            appendLine("Respond ONLY with valid JSON containing:")
            appendLine("""{"summary": "concise description of main subject, visible text, and any clutter/browser chrome", "textDetected": "key readable text if any", "qualityNotes": "sharpness/framing/lighting notes", "cropSuggestion": {"cropL": 0, "cropT": 0, "cropR": 0, "cropB": 0, "aspect": "custom", "reason": "why these % margins (each 0..45) frame the subject cleanly"}}""")
        }

        val parts = JSONArray()
            .put(JSONObject().put("text", promptText))
            .put(
                JSONObject().put(
                    "inline_data",
                    JSONObject()
                        .put("mime_type", "image/jpeg")
                        .put("data", base64Jpeg),
                ),
            )
        val contents = JSONArray().put(
            JSONObject()
                .put("role", "user")
                .put("parts", parts),
        )

        var lastError = "Vision analysis failed."
        for (modelId in modelChain) {
            try {
                val payload = JSONObject()
                    .put("contents", contents)
                    .put(
                        "generationConfig",
                        JSONObject()
                            .put("temperature", 0.2)
                            .put("maxOutputTokens", 1024),
                    )
                val req = Request.Builder()
                    .url("$BASE_URL${URLEncoder.encode(modelId, "UTF-8")}:generateContent?key=$encodedKey")
                    .post(payload.toString().toRequestBody(jsonMediaType))
                    .build()
                val (code, bodyStr) = executeCancellable(req)
                if (code !in 200..299) {
                    lastError = parseApiError(bodyStr, code)
                    continue
                }
                val root = JSONObject(bodyStr)
                val respParts = root.optJSONArray("candidates")
                    ?.optJSONObject(0)
                    ?.optJSONObject("content")
                    ?.optJSONArray("parts")
                val text = buildString {
                    if (respParts != null) {
                        for (i in 0 until respParts.length()) {
                            val p = respParts.optJSONObject(i) ?: continue
                            if (p.optBoolean("thought", false)) continue
                            val t = p.optString("text")
                            if (t.isNotBlank()) append(t)
                        }
                    }
                }.trim()
                if (text.isNotEmpty()) {
                    return@withContext Result.success(text)
                }
            } catch (e: Exception) {
                lastError = e.message ?: lastError
            }
        }
        Result.failure(IllegalStateException(lastError))
    }

    /**
     * Single turn of the autonomous tool-calling loop using SSE streaming (`streamGenerateContent?alt=sse`)
     * with native Gemini thinking process extraction, live delta callbacks, and automatic model fallback.
     */
    suspend fun streamAutonomousTurn(
        apiKey: String,
        selectedModelId: String,
        systemInstruction: String,
        contents: JSONArray,
        maxTokens: Int,
        temperature: Float,
        onStreamDelta: (thoughtDelta: String, textDelta: String) -> Unit = { _, _ -> },
    ): GeminiTurnResult = withContext(Dispatchers.IO) {
        val startedAt = System.currentTimeMillis()
        val cleanKey = apiKey.trim()
        if (cleanKey.isEmpty()) {
            return@withContext GeminiTurnResult(
                ok = false,
                text = "No Gemini API key configured. Paste your own API key in AI Settings (or the chat sliders popover) — requests run directly from your device.",
            )
        }
        val primaryModel = resolveRestModelId(selectedModelId)
        val modelChain = buildList {
            add(primaryModel)
            TEXT_MODEL_FALLBACK_ORDER.forEach { if (it !in this) add(it) }
        }
        val encodedKey = URLEncoder.encode(cleanKey, "UTF-8")
        val toolsPayload = JSONArray().put(
            JSONObject().put("function_declarations", AiEditorTools.buildFunctionDeclarations()),
        )

        var lastError = "Unable to reach Gemini API."
        for (modelId in modelChain) {
            val useThinkingCfg = modelId.contains("2.5") || modelId.contains("flash-latest") || modelId.contains("pro")
            val attempt = executeStreamingTurnAttempt(
                encodedKey = encodedKey,
                modelId = modelId,
                systemInstruction = systemInstruction,
                contents = contents,
                toolsPayload = toolsPayload,
                maxTokens = effectiveMaxTokensForModel(modelId, maxTokens),
                temperature = temperature,
                includeThinkingConfig = useThinkingCfg,
                startedAt = startedAt,
                onStreamDelta = onStreamDelta,
            )
            if (attempt.isSuccess) {
                return@withContext attempt.getOrThrow()
            }
            val firstErr = attempt.exceptionOrNull()?.message.orEmpty()
            // If model rejected thinkingConfig, retry exact same model without it
            if (useThinkingCfg && (firstErr.contains("thinking", true) || firstErr.contains("INVALID_ARGUMENT", true))) {
                val retryNoThink = executeStreamingTurnAttempt(
                    encodedKey = encodedKey,
                    modelId = modelId,
                    systemInstruction = systemInstruction,
                    contents = contents,
                    toolsPayload = toolsPayload,
                    maxTokens = effectiveMaxTokensForModel(modelId, maxTokens),
                    temperature = temperature,
                    includeThinkingConfig = false,
                    startedAt = startedAt,
                    onStreamDelta = onStreamDelta,
                )
                if (retryNoThink.isSuccess) {
                    return@withContext retryNoThink.getOrThrow()
                }
                lastError = retryNoThink.exceptionOrNull()?.message.orEmpty()
            } else {
                lastError = firstErr
            }

            if (lastError.contains("API_KEY_INVALID", true) ||
                lastError.contains("API key not valid", true) ||
                lastError.contains("PERMISSION_DENIED", true) ||
                lastError.contains("HTTP 401", true) ||
                lastError.contains("HTTP 403", true)
            ) {
                break
            }
            val canFallback = Regex("404|NOT_FOUND|429|RESOURCE_EXHAUSTED|quota|503|UNAVAILABLE|overloaded|EMPTY|MALFORMED", RegexOption.IGNORE_CASE)
                .containsMatchIn(lastError)
            if (!canFallback) break
        }
        val elapsed = ((System.currentTimeMillis() - startedAt).coerceAtLeast(100L)) / 1000f
        GeminiTurnResult(ok = false, text = lastError.ifBlank { "Network error contacting Gemini API." }, elapsedSeconds = elapsed)
    }

    suspend fun generateAutonomousTurn(
        apiKey: String,
        selectedModelId: String,
        systemInstruction: String,
        contents: JSONArray,
        maxTokens: Int,
        temperature: Float,
    ): GeminiTurnResult = streamAutonomousTurn(
        apiKey = apiKey,
        selectedModelId = selectedModelId,
        systemInstruction = systemInstruction,
        contents = contents,
        maxTokens = maxTokens,
        temperature = temperature,
    )

    private suspend fun executeStreamingTurnAttempt(
        encodedKey: String,
        modelId: String,
        systemInstruction: String,
        contents: JSONArray,
        toolsPayload: JSONArray,
        maxTokens: Int,
        temperature: Float,
        includeThinkingConfig: Boolean,
        startedAt: Long,
        onStreamDelta: (thoughtDelta: String, textDelta: String) -> Unit,
    ): Result<GeminiTurnResult> {
        return try {
            val genCfg = JSONObject()
                .put("maxOutputTokens", maxTokens)
                .put("temperature", temperature.coerceIn(0f, 1.5f).toDouble())
            if (includeThinkingConfig) {
                genCfg.put("thinkingConfig", JSONObject().put("includeThoughts", true))
            }
            val payload = JSONObject().apply {
                if (systemInstruction.isNotBlank()) {
                    put(
                        "system_instruction",
                        JSONObject().put("parts", JSONArray().put(JSONObject().put("text", systemInstruction))),
                    )
                }
                put("contents", contents)
                put("tools", toolsPayload)
                put("generationConfig", genCfg)
            }

            val req = Request.Builder()
                .url("$BASE_URL${URLEncoder.encode(modelId, "UTF-8")}:streamGenerateContent?alt=sse&key=$encodedKey")
                .post(payload.toString().toRequestBody(jsonMediaType))
                .build()

            val call = client.newCall(req)
            val currentJob = kotlin.coroutines.coroutineContext[kotlinx.coroutines.Job]
            val regHandle = currentJob?.invokeOnCompletion { call.cancel() }
            try {
                call.execute().use { resp ->
                    if (!resp.isSuccessful) {
                        val errBody = runCatching { resp.body?.string().orEmpty() }.getOrDefault("")
                        error(parseApiError(errBody, resp.code))
                    }
                    val source = resp.body?.source() ?: error("Empty SSE stream from $modelId")
                    val textBuilder = StringBuilder()
                    val thoughtBuilder = StringBuilder()
                    val toolCalls = mutableListOf<GeminiToolCall>()
                    val rawParts = JSONArray()
                    var finishReason = ""
                    var blockReason = ""
                    var inTagThink = false

                    fun handleJsonChunk(chunkJson: String) {
                        val root = runCatching { JSONObject(chunkJson) }.getOrNull() ?: return
                        root.optJSONObject("promptFeedback")?.optString("blockReason")?.takeIf { it.isNotBlank() }?.let {
                            blockReason = it
                        }
                        val firstCand = root.optJSONArray("candidates")?.optJSONObject(0) ?: return
                        val fr = firstCand.optString("finishReason").trim()
                        if (fr.isNotBlank()) finishReason = fr
                        val parts = firstCand.optJSONObject("content")?.optJSONArray("parts") ?: return
                        for (i in 0 until parts.length()) {
                            val p = parts.optJSONObject(i) ?: continue
                            rawParts.put(p)
                            val fc = p.optJSONObject("functionCall") ?: p.optJSONObject("function_call")
                            if (fc != null) {
                                val fnName = fc.optString("name")
                                val args = fc.optJSONObject("args") ?: JSONObject()
                                if (fnName.isNotBlank()) {
                                    toolCalls.add(
                                        GeminiToolCall(
                                            id = fc.optString("id", "tc_${System.currentTimeMillis()}_${toolCalls.size}"),
                                            name = fnName,
                                            args = args,
                                        ),
                                    )
                                }
                                continue
                            }
                            if (p.optBoolean("thought", false)) {
                                val th = p.optString("text")
                                if (th.isNotEmpty()) {
                                    thoughtBuilder.append(th)
                                    onStreamDelta(th, "")
                                }
                                continue
                            }
                            val rawChunk = p.optString("text")
                            if (rawChunk.isNotEmpty()) {
                                // Handle models that emit <think>...</think> inline inside text parts
                                var rem = rawChunk
                                var thoughtEmit = ""
                                var textEmit = ""
                                while (rem.isNotEmpty()) {
                                    if (!inTagThink) {
                                        val openIdx = rem.indexOf("<think>", ignoreCase = true)
                                        if (openIdx >= 0) {
                                            val before = rem.substring(0, openIdx)
                                            textEmit += before
                                            rem = rem.substring(openIdx + 7)
                                            inTagThink = true
                                        } else {
                                            textEmit += rem
                                            rem = ""
                                        }
                                    } else {
                                        val closeIdx = rem.indexOf("</think>", ignoreCase = true)
                                        if (closeIdx >= 0) {
                                            val inside = rem.substring(0, closeIdx)
                                            thoughtEmit += inside
                                            rem = rem.substring(closeIdx + 8)
                                            inTagThink = false
                                        } else {
                                            thoughtEmit += rem
                                            rem = ""
                                        }
                                    }
                                }
                                if (thoughtEmit.isNotEmpty()) {
                                    thoughtBuilder.append(thoughtEmit)
                                }
                                if (textEmit.isNotEmpty()) {
                                    textBuilder.append(textEmit)
                                }
                                if (thoughtEmit.isNotEmpty() || textEmit.isNotEmpty()) {
                                    onStreamDelta(thoughtEmit, textEmit)
                                }
                            }
                        }
                    }

                    val dataBuf = StringBuilder()
                    while (!source.exhausted()) {
                        val line = source.readUtf8Line() ?: break
                        if (line.startsWith("data:")) {
                            val chunk = line.removePrefix("data:").trimStart()
                            if (chunk == "[DONE]") break
                            if (dataBuf.isNotEmpty()) dataBuf.append('\n')
                            dataBuf.append(chunk)
                        } else if (line.isBlank() && dataBuf.isNotEmpty()) {
                            handleJsonChunk(dataBuf.toString())
                            dataBuf.clear()
                        }
                    }
                    if (dataBuf.isNotEmpty()) {
                        handleJsonChunk(dataBuf.toString())
                        dataBuf.clear()
                    }

                    val (extractedThought, cleanReply) = splitThoughtAndReply(textBuilder.toString())
                    if (extractedThought.isNotBlank()) {
                        if (thoughtBuilder.isNotEmpty()) thoughtBuilder.append("\n")
                        thoughtBuilder.append(extractedThought)
                    }
                    if (cleanReply.isEmpty() && toolCalls.isEmpty() && thoughtBuilder.isEmpty()) {
                        val reason = finishReason.ifBlank { blockReason }.ifBlank { "EMPTY" }
                        error("Model $modelId returned empty content ($reason).")
                    }
                    val elapsed = ((System.currentTimeMillis() - startedAt).coerceAtLeast(100L)) / 1000f
                    Result.success(
                        GeminiTurnResult(
                            ok = true,
                            text = cleanReply,
                            thoughtText = thoughtBuilder.toString().trim(),
                            toolCalls = toolCalls,
                            rawModelParts = rawParts.takeIf { it.length() > 0 },
                            elapsedSeconds = elapsed,
                            modelUsed = modelId,
                            finishReason = finishReason,
                            wasTruncated = finishReason.equals("MAX_TOKENS", ignoreCase = true),
                        ),
                    )
                }
            } finally {
                regHandle?.dispose()
            }
        } catch (ce: kotlinx.coroutines.CancellationException) {
            throw ce
        } catch (t: Throwable) {
            Result.failure(t)
        }
    }

    private suspend fun callGenerateContent(
        encodedKey: String,
        modelId: String,
        systemInstruction: String,
        contents: JSONArray,
        useGoogleSearchTool: Boolean,
        maxTokens: Int,
        temperature: Float,
    ): Result<Pair<String, List<GroundingSource>>> {
        return try {
            val payload = JSONObject().apply {
                if (systemInstruction.isNotBlank()) {
                    put(
                        "system_instruction",
                        JSONObject().put("parts", JSONArray().put(JSONObject().put("text", systemInstruction))),
                    )
                }
                put("contents", contents)
                put(
                    "generationConfig",
                    JSONObject()
                        .put("maxOutputTokens", effectiveMaxTokensForModel(modelId, maxTokens))
                        .put("temperature", temperature.coerceIn(0f, 1.5f).toDouble()),
                )
                if (useGoogleSearchTool) {
                    put("tools", JSONArray().put(JSONObject().put("google_search", JSONObject())))
                }
            }

            val req = Request.Builder()
                .url("$BASE_URL${URLEncoder.encode(modelId, "UTF-8")}:generateContent?key=$encodedKey")
                .post(payload.toString().toRequestBody(jsonMediaType))
                .build()

            val (code, bodyStr) = executeCancellable(req)
            if (code !in 200..299) {
                error(parseApiError(bodyStr, code))
            }
            val root = JSONObject(bodyStr)
            val firstCand = root.optJSONArray("candidates")?.optJSONObject(0)
            val parts = firstCand?.optJSONObject("content")?.optJSONArray("parts")
            val textBuilder = StringBuilder()
            if (parts != null) {
                for (i in 0 until parts.length()) {
                    val partObj = parts.optJSONObject(i) ?: continue
                    // Skip internal thinking parts if returned
                    if (partObj.optBoolean("thought", false)) continue
                    val t = partObj.optString("text")
                    if (t.isNotEmpty()) {
                        if (textBuilder.isNotEmpty()) textBuilder.append("\n")
                        textBuilder.append(t)
                    }
                }
            }
            val sources = mutableListOf<GroundingSource>()
            val chunks = firstCand?.optJSONObject("groundingMetadata")?.optJSONArray("groundingChunks")
            if (chunks != null) {
                for (i in 0 until chunks.length()) {
                    val web = chunks.optJSONObject(i)?.optJSONObject("web") ?: continue
                    val uri = web.optString("uri")
                    val title = web.optString("title", uri)
                    if (uri.isNotBlank()) {
                        sources.add(GroundingSource(title = title.ifBlank { uri }, url = uri))
                    }
                }
            }
            val (_, reply) = splitThoughtAndReply(textBuilder.toString())
            if (reply.isEmpty()) error("Gemini returned an empty response for $modelId.")
            Result.success(reply to sources)
        } catch (ce: kotlinx.coroutines.CancellationException) {
            throw ce
        } catch (t: Throwable) {
            Result.failure(t)
        }
    }

    /**
     * Separates explicit thinking tags (`<think>`, `<thought>`, `<reasoning>`) and leading
     * third-person/meta-planning monologue paragraphs from the final user-facing markdown reply.
     */
    private fun splitThoughtAndReply(rawText: String): Pair<String, String> {
        var working = rawText.trim()
        if (working.isEmpty()) return "" to ""
        val thoughts = mutableListOf<String>()

        val tagRegex = Regex("<(think|thought|reasoning)>([\\s\\S]*?)</\\1>", RegexOption.IGNORE_CASE)
        working = tagRegex.replace(working) { m ->
            val inner = m.groupValues[2].trim()
            if (inner.isNotBlank()) thoughts.add(inner)
            ""
        }.trim()

        val metaPrefixRegex = Regex(
            "^(?:\\*\\*)?(?:thought|thinking|reasoning|internal note)(?::\\s*)" +
                "|^(?:\\*\\*)?(?:the user (?:asks|asked|wants|is asking|requested)|my objective is|my goal is)\\b",
            RegexOption.IGNORE_CASE,
        )
        val paras = working.split(Regex("\\n{2,}"))
            .map { it.trim() }
            .filter { it.isNotEmpty() }
        var stripCount = 0
        while (stripCount < paras.size - 1 && metaPrefixRegex.containsMatchIn(paras[stripCount])) {
            thoughts.add(paras[stripCount])
            stripCount++
        }
        val cleanedReply = if (stripCount > 0) {
            paras.drop(stripCount).joinToString("\n\n").trim()
        } else {
            working
        }
        return thoughts.joinToString("\n\n").trim() to cleanedReply
    }

    suspend fun generateClipperSequence(
        apiKey: String,
        selectedModelId: String,
        sources: List<ClipperSource>,
        stylePreset: String,
        durationPref: String,
        editStyle: String,
        aspect: String,
        autoArrange: Boolean,
        features: ClipperFeatures,
        prompt: String,
        musicName: String?,
        musicDurationSec: Float?,
    ): ClipperSequenceResult = withContext(Dispatchers.IO) {
        val cleanKey = apiKey.trim()
        if (cleanKey.isEmpty() || sources.isEmpty()) {
            return@withContext buildLocalClipperSequence(
                sources = sources,
                stylePreset = stylePreset,
                durationPref = durationPref,
                aspect = aspect,
                autoArrange = autoArrange,
                features = features,
                reasonNote = if (cleanKey.isEmpty()) {
                    "Smart local cut created (add a Gemini API key in AI Settings for AI-directed highlight cuts)."
                } else {
                    "Generated locally using $stylePreset preset pacing."
                },
            )
        }

        val srcDesc = sources.mapIndexed { idx, s ->
            "[$idx] name=\"${s.name}\", kind=${s.kind}, duration=${"%.1f".format(java.util.Locale.US, s.durationSec)}s"
        }.joinToString("\n")

        val sys = """
            You are an expert CapCut-style AI video clipper. Return ONLY valid JSON with no markdown fences:
            {
              "recommendedAspect": "16:9" | "9:16" | "1:1" | "4:5",
              "directorNote": "short 1-2 sentence editing note",
              "clips": [
                {
                  "sourceIndex": 0,
                  "title": "short clip title",
                  "trimStart": 0.0,
                  "trimEnd": 3.5,
                  "mask": "none"|"circle"|"split"|"filmstrip"|"diagonal"|"diamond"|"vignette",
                  "transition": "cut"|"fade"|"flash"|"zoomIn"|"slideLeft"|"glitch"|"blur",
                  "fx": "none"|"noir"|"pop"|"warm"|"cool"|"glow"|"fade"|"blur",
                  "speed": 1.0,
                  "scale": 100,
                  "note": "brief reason"
                }
              ]
            }
        """.trimIndent()

        val userPrompt = buildString {
            appendLine("Style preset: $stylePreset")
            appendLine("Target duration: $durationPref")
            appendLine("Edit style: $editStyle")
            appendLine("Aspect preference: $aspect")
            appendLine("Auto arrange: $autoArrange")
            appendLine("Enabled features: ${features.enabledKeys().joinToString(", ").ifBlank { "none" }}")
            if (!musicName.isNullOrBlank()) {
                appendLine("Background music: $musicName (${musicDurationSec?.toInt() ?: 30}s)")
            }
            if (prompt.isNotBlank()) appendLine("User direction: $prompt")
            appendLine("Sources:")
            appendLine(srcDesc)
        }

        val contents = JSONArray().put(
            JSONObject()
                .put("role", "user")
                .put("parts", JSONArray().put(JSONObject().put("text", userPrompt))),
        )
        val primaryModel = resolveRestModelId(selectedModelId)
        val modelChain = buildList {
            add(primaryModel)
            TEXT_MODEL_FALLBACK_ORDER.forEach { if (it !in this) add(it) }
        }
        val encodedKey = URLEncoder.encode(cleanKey, "UTF-8")

        for (modelId in modelChain) {
            val res = callGenerateContent(
                encodedKey = encodedKey,
                modelId = modelId,
                systemInstruction = sys,
                contents = contents,
                useGoogleSearchTool = false,
                maxTokens = 2048,
                temperature = 0.6f,
            )
            if (res.isSuccess) {
                val rawText = res.getOrThrow().first
                val parsed = parseClipperJson(rawText, sources, features, aspect)
                if (parsed != null) return@withContext parsed
            }
        }

        buildLocalClipperSequence(
            sources = sources,
            stylePreset = stylePreset,
            durationPref = durationPref,
            aspect = aspect,
            autoArrange = autoArrange,
            features = features,
            reasonNote = "AI returned an unexpected format — created a smart $stylePreset sequence locally.",
        )
    }

    private fun parseClipperJson(
        rawText: String,
        sources: List<ClipperSource>,
        features: ClipperFeatures,
        aspectPref: String,
    ): ClipperSequenceResult? = runCatching {
        val cleaned = rawText
            .replace(Regex("```json\\s*", RegexOption.IGNORE_CASE), "")
            .replace("```", "")
            .trim()
        val startIdx = cleaned.indexOf('{')
        val endIdx = cleaned.lastIndexOf('}')
        if (startIdx < 0 || endIdx <= startIdx) return@runCatching null
        val obj = JSONObject(cleaned.substring(startIdx, endIdx + 1))
        val arr = obj.optJSONArray("clips") ?: return@runCatching null
        if (arr.length() == 0) return@runCatching null

        val clips = mutableListOf<ClipperClip>()
        for (i in 0 until arr.length()) {
            val c = arr.optJSONObject(i) ?: continue
            val sIdx = c.optInt("sourceIndex", 0).coerceIn(0, sources.lastIndex)
            val src = sources[sIdx]
            val maxD = src.durationSec.coerceAtLeast(1f)
            val tStart = c.optDouble("trimStart", 0.0).toFloat().coerceIn(0f, (maxD - 0.4f).coerceAtLeast(0f))
            val tEnd = c.optDouble("trimEnd", (tStart + 3f).toDouble()).toFloat().coerceIn(tStart + 0.4f, maxD)
            clips.add(
                ClipperClip(
                    sourceId = src.id,
                    title = c.optString("title", "Clip ${i + 1}").take(36),
                    trimStartSec = tStart,
                    trimEndSec = tEnd,
                    mask = if (features.masks) c.optString("mask", "none") else "none",
                    transition = if (features.transitions) c.optString("transition", "cut") else "cut",
                    fx = if (features.effects) c.optString("fx", "none") else "none",
                    speed = if (features.speeds) c.optDouble("speed", 1.0).toFloat().coerceIn(0.5f, 3.0f) else 1.0f,
                    scale = c.optInt("scale", 100).coerceIn(100, 175),
                    reason = c.optString("note", ""),
                ),
            )
        }
        if (clips.isEmpty()) return@runCatching null
        val recAspect = when {
            aspectPref != "Auto" && aspectPref in CLIPPER_ASPECT_OPTIONS -> aspectPref
            obj.optString("recommendedAspect") in listOf("16:9", "9:16", "1:1", "4:5") -> obj.optString("recommendedAspect")
            else -> "16:9"
        }
        ClipperSequenceResult(
            clips = clips,
            directorNote = obj.optString("directorNote", "AI Clipper sequence ready."),
            recommendedAspect = recAspect,
            usedAi = true,
        )
    }.getOrNull()

    private fun parseApiError(rawBody: String, httpCode: Int): String {
        val parsed = runCatching {
            val obj = JSONObject(rawBody)
            obj.optJSONObject("error")?.optString("message").orEmpty()
        }.getOrDefault("")
        return if (parsed.isNotBlank()) {
            "HTTP $httpCode: ${parsed.take(180)}"
        } else {
            "HTTP $httpCode — check your API key and selected model."
        }
    }

    // ==================== AI Poster, Image-to-Prompt, Auto Captions, Video Storyboard ====================

    data class PosterImageResult(
        val ok: Boolean,
        val localUri: String? = null,
        val modelUsed: String = "",
        val caption: String = "",
        val error: String = "",
    )

    data class StudioCaptionLine(
        val id: String,
        val startSec: Float,
        val endSec: Float,
        val text: String,
        val selected: Boolean = true,
    )

    data class VideoStoryboardResult(
        val title: String,
        val directorSummary: String,
        val script: String,
        val scenes: List<TimelineClip>,
        val usedAi: Boolean,
    )

    private fun resolveImageModelChain(selectedImageModelId: String): List<String> {
        val primary = when (selectedImageModelId.trim()) {
            "", "default",
            "gemini-nano-banana-3",
            "gemini-2.5-flash-image",
            "gemini-2.5-flash-image-preview",
            "imagen-4.0-generate-001",
            "imagen-4.0-fast-generate-001" -> "gemini-nano-banana-3"
            "imagen-4.0-ultra-generate-001" -> "gemini-3-pro-image"
            "imagen-3.0-generate-002" -> "gemini-3.1-flash-image"
            "gemini-nano-banana-2.1",
            "gemini-3.1-flash-image",
            "gemini-3.1-flash-lite-image",
            "gemini-3-pro-image" -> selectedImageModelId.trim()
            else -> selectedImageModelId.trim()
        }
        return listOf(
            primary,
            "gemini-nano-banana-3",
            "gemini-nano-banana-2.1",
            "gemini-3.1-flash-image",
            "gemini-3.1-flash-lite-image",
            "gemini-3-pro-image",
        ).distinct()
    }

    suspend fun refinePosterPrompt(
        apiKey: String,
        selectedModelId: String,
        rawPrompt: String,
        style: String,
        lighting: String,
        camera: String,
        palette: String,
        mood: String,
        layout: String,
        webSearch: Boolean,
    ): GeminiChatResult {
        val sys = "You are an elite art director and prompt engineer. Return ONE concise, richly visual image generation prompt (no preamble, no markdown fences, max 120 words)."
        val user = buildString {
            appendLine("Refine this poster prompt:")
            appendLine("Idea: ${rawPrompt.ifBlank { "bold modern cinematic movie poster" }}")
            appendLine("Style: $style | Lighting: $lighting | Camera: $camera | Palette: $palette | Mood: $mood | Layout: $layout")
        }
        return generateChatReply(
            apiKey = apiKey,
            selectedModelId = selectedModelId,
            systemInstruction = sys,
            history = listOf(ChatMessage(id = "p_ref", role = ChatRole.USER, text = user)),
            webSearch = webSearch,
            maxTokens = 512,
            temperature = 0.75f,
        )
    }

    suspend fun imageToPrompt(
        context: android.content.Context,
        apiKey: String,
        selectedModelId: String,
        imageUri: String,
        extraDirection: String = "",
    ): GeminiChatResult = withContext(Dispatchers.IO) {
        val started = System.currentTimeMillis()
        val cleanKey = apiKey.trim()
        if (cleanKey.isEmpty()) {
            return@withContext GeminiChatResult(ok = false, text = "Add your Gemini API key in AI Settings to run Image to Prompt.")
        }
        val b64Pair = runCatching {
            val uri = android.net.Uri.parse(imageUri)
            val stream = context.contentResolver.openInputStream(uri)
                ?: java.io.File(uri.path.orEmpty()).inputStream()
            val bytes = stream.use { it.readBytes() }
            val mime = context.contentResolver.getType(uri) ?: "image/jpeg"
            android.util.Base64.encodeToString(bytes, android.util.Base64.NO_WRAP) to mime
        }.getOrElse {
            return@withContext GeminiChatResult(ok = false, text = "Could not read reference image: ${it.message}")
        }

        val promptTxt = buildString {
            appendLine("Perform a deep forensic visual breakdown of this image for recreation as an AI image prompt.")
            appendLine("Provide: 1) Master Recreation Prompt, 2) Subject & Composition, 3) Lighting & Color Palette, 4) Camera / Lens Style, 5) Negative Prompt hints.")
            if (extraDirection.isNotBlank()) appendLine("Focus: $extraDirection")
        }
        val contents = JSONArray().put(
            JSONObject()
                .put("role", "user")
                .put(
                    "parts",
                    JSONArray()
                        .put(JSONObject().put("text", promptTxt))
                        .put(
                            JSONObject().put(
                                "inline_data",
                                JSONObject().put("mime_type", b64Pair.second).put("data", b64Pair.first),
                            ),
                        ),
                ),
        )
        val primary = resolveRestModelId(selectedModelId)
        val chain = (listOf(primary) + TEXT_MODEL_FALLBACK_ORDER).distinct()
        val encodedKey = URLEncoder.encode(cleanKey, "UTF-8")
        var lastErr = "Unable to analyze image."
        for (modelId in chain) {
            val res = callGenerateContent(
                encodedKey = encodedKey,
                modelId = modelId,
                systemInstruction = "Be precise, vivid, and concise.",
                contents = contents,
                useGoogleSearchTool = false,
                maxTokens = 1024,
                temperature = 0.4f,
            )
            if (res.isSuccess) {
                val elapsed = ((System.currentTimeMillis() - started).coerceAtLeast(100L)) / 1000f
                return@withContext GeminiChatResult(ok = true, text = res.getOrThrow().first, elapsedSeconds = elapsed, modelUsed = modelId)
            }
            lastErr = res.exceptionOrNull()?.message.orEmpty()
        }
        GeminiChatResult(ok = false, text = lastErr)
    }

    suspend fun generatePosterImage(
        context: android.content.Context,
        apiKey: String,
        selectedImageModelId: String,
        prompt: String,
        aspectRatio: String,
        negativePrompt: String = "",
        referenceImageUri: String? = null,
    ): PosterImageResult = withContext(Dispatchers.IO) {
        val cleanKey = apiKey.trim()
        if (cleanKey.isEmpty()) {
            return@withContext PosterImageResult(
                ok = false,
                error = "No Gemini API key set. Add your API key in AI Settings to generate images.",
            )
        }
        val fullPrompt = buildString {
            append(prompt.trim())
            if (aspectRatio.isNotBlank()) append(". Aspect ratio: $aspectRatio.")
            if (negativePrompt.isNotBlank()) append(" Avoid: ${negativePrompt.trim()}.")
        }
        val parts = JSONArray().put(JSONObject().put("text", fullPrompt))
        if (!referenceImageUri.isNullOrBlank()) {
            runCatching {
                val uri = android.net.Uri.parse(referenceImageUri)
                val stream = context.contentResolver.openInputStream(uri)
                    ?: java.io.File(uri.path.orEmpty()).inputStream()
                val bytes = stream.use { it.readBytes() }
                val mime = context.contentResolver.getType(uri) ?: "image/jpeg"
                val b64 = android.util.Base64.encodeToString(bytes, android.util.Base64.NO_WRAP)
                parts.put(
                    JSONObject().put(
                        "inline_data",
                        JSONObject().put("mime_type", mime).put("data", b64),
                    ),
                )
            }
        }
        val payload = JSONObject()
            .put("contents", JSONArray().put(JSONObject().put("role", "user").put("parts", parts)))
            .put(
                "generationConfig",
                JSONObject().put("responseModalities", JSONArray().put("IMAGE").put("TEXT")),
            )

        val encodedKey = URLEncoder.encode(cleanKey, "UTF-8")
        val mediaDir = java.io.File(context.filesDir, "offline_media").apply { mkdirs() }
        var lastError = "No image-capable Gemini model responded for this API key."

        for (modelId in resolveImageModelChain(selectedImageModelId)) {
            val req = Request.Builder()
                .url("$BASE_URL${URLEncoder.encode(modelId, "UTF-8")}:generateContent?key=$encodedKey")
                .post(payload.toString().toRequestBody(jsonMediaType))
                .build()
            val attempt = runCatching {
                client.newCall(req).execute().use { resp ->
                    val bodyStr = resp.body?.string().orEmpty()
                    if (!resp.isSuccessful) {
                        error(parseApiError(bodyStr, resp.code))
                    }
                    val root = JSONObject(bodyStr)
                    val outParts = root.optJSONArray("candidates")
                        ?.optJSONObject(0)
                        ?.optJSONObject("content")
                        ?.optJSONArray("parts")
                        ?: error("No content returned by $modelId")
                    var savedUri: String? = null
                    var captionTxt = ""
                    for (i in 0 until outParts.length()) {
                        val p = outParts.optJSONObject(i) ?: continue
                        val inline = p.optJSONObject("inlineData") ?: p.optJSONObject("inline_data")
                        if (inline != null) {
                            val b64 = inline.optString("data")
                            val mime = inline.optString("mimeType", inline.optString("mime_type", "image/png"))
                            if (b64.isNotBlank()) {
                                val bytes = android.util.Base64.decode(b64, android.util.Base64.DEFAULT)
                                val ext = if (mime.contains("jpeg") || mime.contains("jpg")) "jpg" else "png"
                                val outFile = java.io.File(mediaDir, "poster_${System.currentTimeMillis()}.$ext")
                                outFile.writeBytes(bytes)
                                savedUri = outFile.toURI().toString()
                            }
                        } else {
                            val t = p.optString("text")
                            if (t.isNotBlank()) captionTxt += t
                        }
                    }
                    if (savedUri == null) error("Model $modelId returned text only (no image bytes).")
                    PosterImageResult(ok = true, localUri = savedUri, modelUsed = modelId, caption = captionTxt.trim())
                }
            }
            if (attempt.isSuccess) return@withContext attempt.getOrThrow()
            lastError = attempt.exceptionOrNull()?.message.orEmpty()
            if (lastError.contains("API_KEY_INVALID", true) || lastError.contains("HTTP 401", true) || lastError.contains("HTTP 403", true)) {
                break
            }
        }
        PosterImageResult(ok = false, error = lastError)
    }

    suspend fun generateAutoCaptions(
        apiKey: String,
        selectedModelId: String,
        sourceText: String,
        language: String,
        direction: String,
        totalDurationSec: Float = 15f,
    ): Pair<List<StudioCaptionLine>, String> = withContext(Dispatchers.IO) {
        val cleanKey = apiKey.trim()
        val seedText = sourceText.trim()
        if (cleanKey.isEmpty()) {
            val local = splitTextToCaptionLines(seedText.ifBlank { "Welcome to Video-Editor-AI. Import your clip and style captions live." }, totalDurationSec)
            return@withContext local to "Formatted locally (add a Gemini API key in AI Settings for AI rewriting/translation)."
        }
        val sys = """
            Return strictly a JSON array of timed video caption lines with no markdown fences:
            [{"start":0.0,"end":2.5,"text":"short punchy caption"}]
        """.trimIndent()
        val user = buildString {
            appendLine("Language: $language")
            if (direction.isNotBlank()) appendLine("Direction: $direction")
            appendLine("Target duration: ${"%.1f".format(java.util.Locale.US, totalDurationSec.coerceAtLeast(4f))}s")
            appendLine("Source script / topic:")
            appendLine(seedText.ifBlank { "Engaging creator video intro about editing faster on Android" })
        }
        val res = generateChatReply(
            apiKey = cleanKey,
            selectedModelId = selectedModelId,
            systemInstruction = sys,
            history = listOf(ChatMessage(id = "cap_ai", role = ChatRole.USER, text = user)),
            webSearch = false,
            maxTokens = 1536,
            temperature = 0.55f,
        )
        if (res.ok) {
            val parsed = runCatching {
                val match = Regex("\\[[\\s\\S]*\\]").find(res.text)?.value ?: res.text
                val arr = JSONArray(match)
                buildList {
                    for (i in 0 until arr.length()) {
                        val o = arr.optJSONObject(i) ?: continue
                        val txt = o.optString("text").trim()
                        if (txt.isEmpty()) continue
                        val s = o.optDouble("start", i * 2.5).toFloat().coerceAtLeast(0f)
                        val e = o.optDouble("end", (s + 2.5f).toDouble()).toFloat().coerceAtLeast(s + 0.5f)
                        add(StudioCaptionLine(id = "cap_${System.currentTimeMillis()}_$i", startSec = s, endSec = e, text = txt))
                    }
                }
            }.getOrDefault(emptyList())
            if (parsed.isNotEmpty()) {
                return@withContext parsed to "Generated ${parsed.size} captions via ${res.modelUsed}"
            }
        }
        val fallback = splitTextToCaptionLines(seedText.ifBlank { "Welcome to Video-Editor-AI." }, totalDurationSec)
        fallback to "Used smart local caption timing (${res.text.take(60)})"
    }

    fun splitTextToCaptionLines(rawText: String, targetDurSec: Float = 15f): List<StudioCaptionLine> {
        val parsed = CaptionTimecodeParser.parseToStudioCaptionLines(
            body = rawText,
            fps = 30,
            targetDurationSec = targetDurSec,
        )
        if (parsed.isNotEmpty()) return parsed
        return listOf(
            StudioCaptionLine(
                id = "cap_loc_${System.currentTimeMillis()}_0",
                startSec = 0f,
                endSec = 2.5f,
                text = "Add your script or record voice dictation",
            ),
        )
    }

    suspend fun generateVideoStoryboard(
        apiKey: String,
        selectedModelId: String,
        title: String,
        prompt: String,
        aspect: String,
        durationPref: String,
    ): VideoStoryboardResult = withContext(Dispatchers.IO) {
        val targetSec = when (durationPref) {
            "15s" -> 15
            "30s" -> 30
            "60s" -> 60
            else -> 24
        }
        val cleanTitle = title.trim().ifEmpty { prompt.trim().take(36).ifEmpty { "AI Video Project" } }
        val cleanKey = apiKey.trim()
        if (cleanKey.isNotEmpty() && prompt.isNotBlank()) {
            val sys = """
                You are an expert video director. Return strictly valid JSON with no markdown fences:
                {
                  "title": "short title",
                  "summary": "1-2 sentence direction",
                  "script": "voiceover narration script",
                  "scenes": [
                    {"name":"Scene title","durationSec":4,"colorHex":"#4f46e5","endHex":"#9333ea","caption":"short on-screen caption","fx":"none"|"cinematic"|"warm"|"cool"|"glow"|"pop"}
                  ]
                }
            """.trimIndent()
            val user = "Title: $cleanTitle\nPrompt: $prompt\nAspect: $aspect\nTarget Duration: ${targetSec}s (4-6 scenes)"
            val res = generateChatReply(
                apiKey = cleanKey,
                selectedModelId = selectedModelId,
                systemInstruction = sys,
                history = listOf(ChatMessage(id = "vid_sb", role = ChatRole.USER, text = user)),
                webSearch = false,
                maxTokens = 1536,
                temperature = 0.7f,
            )
            if (res.ok) {
                val parsed = runCatching {
                    val clean = res.text.replace(Regex("```json\\s*", RegexOption.IGNORE_CASE), "").replace("```", "").trim()
                    val sIdx = clean.indexOf('{')
                    val eIdx = clean.lastIndexOf('}')
                    if (sIdx < 0 || eIdx <= sIdx) return@runCatching null
                    val obj = JSONObject(clean.substring(sIdx, eIdx + 1))
                    val arr = obj.optJSONArray("scenes") ?: return@runCatching null
                    val clips = mutableListOf<TimelineClip>()
                    var cursorMs = 0L
                    for (i in 0 until arr.length()) {
                        val sc = arr.optJSONObject(i) ?: continue
                        val durMs = (sc.optDouble("durationSec", 4.0) * 1000.0).toLong().coerceIn(1500L, 15_000L)
                        val name = sc.optString("name", "Scene ${i + 1}").take(28)
                        clips.add(
                            TimelineClip(
                                id = "sb_v_${System.currentTimeMillis()}_$i",
                                trackType = TrackType.VIDEO,
                                trackId = "V1",
                                name = name,
                                startTimeMs = cursorMs,
                                durationMs = durMs,
                                colorHex = sc.optString("colorHex", "#4f46e5"),
                                gradientEndHex = sc.optString("endHex", "#1e1b4b"),
                                fx = sc.optString("fx", "cinematic"),
                                animation = if (i == 0) "zoom_in" else "fade_in",
                            ),
                        )
                        val cap = sc.optString("caption").trim()
                        if (cap.isNotBlank()) {
                            clips.add(
                                TimelineClip(
                                    id = "sb_t_${System.currentTimeMillis()}_$i",
                                    trackType = TrackType.TEXT,
                                    trackId = "T1",
                                    name = cap.take(20),
                                    startTimeMs = cursorMs,
                                    durationMs = durMs,
                                    colorHex = "#7c3aed",
                                    textContent = cap,
                                    fontSize = 28,
                                    textColor = "#ffffff",
                                    textBg = "rgba(2,6,23,.72)",
                                    y = 82f,
                                ),
                            )
                        }
                        cursorMs += durMs
                    }
                    if (clips.isEmpty()) return@runCatching null
                    VideoStoryboardResult(
                        title = obj.optString("title", cleanTitle).ifBlank { cleanTitle },
                        directorSummary = obj.optString("summary", "AI storyboard ready."),
                        script = obj.optString("script", ""),
                        scenes = clips,
                        usedAi = true,
                    )
                }.getOrNull()
                if (parsed != null) return@withContext parsed
            }
        }

        // Smart offline storyboard template
        val sceneColors = listOf("#4f46e5" to "#9333ea", "#0ea5e9" to "#4f46e5", "#f97316" to "#db2777", "#14b8a6" to "#1e3a8a")
        val count = 4
        val eachMs = ((targetSec.coerceAtLeast(8) * 1000L) / count).coerceIn(2000L, 12_000L)
        val labels = listOf("Hook · Opening", "Core Story", "Peak Moment", "Call to Action")
        val clips = mutableListOf<TimelineClip>()
        var cursorMs = 0L
        for (i in 0 until count) {
            val (c1, c2) = sceneColors[i % sceneColors.size]
            clips.add(
                TimelineClip(
                    id = "sb_loc_v_${System.currentTimeMillis()}_$i",
                    trackType = TrackType.VIDEO,
                    trackId = "V1",
                    name = labels[i],
                    startTimeMs = cursorMs,
                    durationMs = eachMs,
                    colorHex = c1,
                    gradientEndHex = c2,
                    fx = if (i == 2) "glow" else "cinematic",
                    animation = if (i == 0) "zoom_in" else "fade_in",
                ),
            )
            clips.add(
                TimelineClip(
                    id = "sb_loc_t_${System.currentTimeMillis()}_$i",
                    trackType = TrackType.TEXT,
                    trackId = "T1",
                    name = labels[i],
                    startTimeMs = cursorMs,
                    durationMs = eachMs,
                    colorHex = "#7c3aed",
                    textContent = if (i == 0 && prompt.isNotBlank()) prompt.take(44) else labels[i],
                    fontSize = 28,
                    textColor = "#ffffff",
                    textBg = "rgba(2,6,23,.72)",
                    y = 82f,
                ),
            )
            cursorMs += eachMs
        }
        VideoStoryboardResult(
            title = cleanTitle,
            directorSummary = if (cleanKey.isEmpty()) "Starter $targetSec s storyboard created offline — add a Gemini key in AI Settings for custom AI scene planning." else "Starter $targetSec s storyboard created.",
            script = prompt.ifBlank { "Open with a strong visual hook, build the story, highlight your peak moment, and finish with a clear call to action." },
            scenes = clips,
            usedAi = false,
        )
    }
}
