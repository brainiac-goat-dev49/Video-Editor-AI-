package com.example.data

enum class TrackType(val laneId: String, val label: String, val isAudio: Boolean = false) {
    VIDEO("V1", "Cover"),
    OVERLAY("OV", "Overlay"),
    AUDIO("A1", "Audio", isAudio = true),
    TEXT("T1", "Text"),
    EFFECT("FX", "Effects"),
    FILTER("ADJ", "Filter"),
}

enum class ProjectSort(val key: String, val label: String) {
    RECENT("recent", "Recent"),
    NAME("name", "Name"),
    MESSAGES("messages", "Most chat"),
}

enum class AppPage {
    HOME,
    TRASH,
    DOCS,
    AI,
    ABOUT,
    UPDATES,
    PROFILE,
    POSTER,
    CAPTIONS,
    CLIPPER,
}

enum class ChatRole {
    USER,
    AI,
}

data class GroundingSource(
    val title: String,
    val url: String,
)

data class ChatAttachment(
    val name: String,
    val kind: String = "link", // image | video | youtube | audio | doc | link
    val uri: String? = null,
    val durationLabel: String? = null,
)

data class ChatToolChip(
    val name: String,
    val label: String,
    val status: String = "done", // done | err | run
)

data class ChatArtifact(
    val title: String,
    val kind: String = "clip",
    val trackType: String = "VIDEO",
    val durationMs: Long = 3500L,
    val summary: String = "",
)

data class ChatPollOption(
    val id: String,
    val label: String,
    val detail: String = "",
)

data class ChatPollQuestion(
    val id: String,
    val question: String,
    val options: List<ChatPollOption> = emptyList(),
    val multiSelect: Boolean = false,
    val allowCustom: Boolean = true,
    val selectedLabels: List<String> = emptyList(),
    val customAnswer: String = "",
)

data class ChatPollState(
    val question: String,
    val options: List<ChatPollOption> = emptyList(),
    val multiSelect: Boolean = false,
    val allowCustom: Boolean = true,
    val submitted: Boolean = false,
    val selectedLabels: List<String> = emptyList(),
    val customAnswer: String = "",
    val questions: List<ChatPollQuestion> = emptyList(),
) {
    fun effectiveQuestions(): List<ChatPollQuestion> =
        if (questions.isNotEmpty()) {
            questions
        } else {
            listOf(
                ChatPollQuestion(
                    id = "q_0",
                    question = question,
                    options = options,
                    multiSelect = multiSelect,
                    allowCustom = allowCustom,
                    selectedLabels = selectedLabels,
                    customAnswer = customAnswer,
                ),
            )
        }
}

data class ChatMessage(
    val id: String,
    val role: ChatRole,
    val text: String,
    val timestamp: Long = System.currentTimeMillis(),
    val seconds: Float = 0f,
    val error: Boolean = false,
    val thoughtText: String = "",
    val attachments: List<ChatAttachment> = emptyList(),
    val tools: List<ChatToolChip> = emptyList(),
    val artifacts: List<ChatArtifact> = emptyList(),
    val sources: List<GroundingSource> = emptyList(),
    val poll: ChatPollState? = null,
    val isStreaming: Boolean = false,
    val statusLabel: String = "",
)

data class AiBackgroundNotice(
    val id: String,
    val projectId: String,
    val projectTitle: String,
    val summary: String,
    val needsAction: Boolean = false,
    val timestamp: Long = System.currentTimeMillis(),
)

data class ScriptNote(
    val id: String,
    val title: String,
    val kind: String = "script",
    val body: String = "",
    val updatedAt: Long = System.currentTimeMillis(),
)

data class LaneMeta(
    val label: String = "",
    val locked: Boolean = false,
    val muted: Boolean = false,
    val hidden: Boolean = false,
)

data class ProjectMediaItem(
    val id: String,
    val name: String,
    val kind: String = "image", // image | video | audio
    val uri: String? = null,
    val thumbUri: String? = null,
    val gradientStartHex: String? = null,
    val gradientEndHex: String? = null,
    val durationMs: Long = 4000L,
)

data class ClipKeyframe(
    val id: String,
    val timeOffsetMs: Long,
    val x: Float = 50f,
    val y: Float = 50f,
    val scale: Float = 100f,
    val rotation: Float = 0f,
    val opacity: Float = 1.0f,
    val volume: Float = 1.0f,
)

data class TimelineClip(
    val id: String,
    val trackType: TrackType,
    val trackId: String = trackType.laneId,
    val name: String,
    val startTimeMs: Long,
    val durationMs: Long,
    val colorHex: String,
    val gradientEndHex: String? = null,
    val volume: Float = 1.0f,
    val speed: Float = 1.0f,
    val pitch: Boolean = false,
    val opacity: Float = 1.0f,
    val fadeIn: Float = 0f,
    val fadeOut: Float = 0f,
    val visible: Boolean = true,
    val x: Float = 50f,
    val y: Float = 50f,
    val scale: Float = 100f,
    val rotation: Float = 0f,
    val flipH: Boolean = false,
    val flipV: Boolean = false,
    val cropL: Float = 0f,
    val cropT: Float = 0f,
    val cropR: Float = 0f,
    val cropB: Float = 0f,
    val cropAspect: String = "custom",
    val fx: String = "none",
    val fxSpeed: Float = 1f,
    val fxRange: Float = 100f,
    val brightness: Int = 100,
    val contrast: Int = 100,
    val saturate: Int = 100,
    val brilliance: Int = 0,
    val sharpen: Int = 0,
    val clarity: Int = 0,
    val graphs: Int = 0,
    val highlights: Int = 0,
    val shadows: Int = 0,
    val whites: Int = 0,
    val blacks: Int = 0,
    val temp: Int = 0,
    val hueAdj: Int = 0,
    val fadeAdj: Int = 0,
    val vignette: Int = 0,
    val grainAdj: Int = 0,
    val hslH: Int = 0,
    val hslS: Int = 0,
    val hslL: Int = 0,
    val textColor: String = "#ffffff",
    val textBg: String = "",
    val textAlign: String = "center",
    val fontSize: Int = 28,
    val animation: String = "none",
    val animMode: String = "in",
    val animDuration: Float = 0.55f,
    val maskShape: String = "none",
    val qualityPreset: String = "Full HD (1080p)",
    val reversed: Boolean = false,
    val frozen: Boolean = false,
    val linkedGroupId: String? = null,
    val filterName: String = "Normal",
    val mediaUri: String? = null,
    val mediaKind: String = "",
    val thumbUri: String? = null,
    val textContent: String? = null,
    val keyframes: List<ClipKeyframe> = emptyList(),
)

data class ProjectAiOverride(
    val model: String? = null,
    val imageModel: String? = null,
    val ttsModel: String? = null,
    val voice: String? = null,
    val maxTokens: Int? = null,
    val temperature: Float? = null,
    val confirmManual: Boolean? = null,
    val systemInstruction: String? = null,
    val apiKey: String? = null,
)

data class VideoProject(
    val id: String,
    val title: String,
    val folder: String = "General",
    val durationMs: Long = 0L,
    val aspectRatio: String = "16:9",
    val mediaCount: Int = 0,
    val messageCount: Int = 0,
    val trashed: Boolean = false,
    val webSearch: Boolean = false,
    val clips: List<TimelineClip> = emptyList(),
    val extraVideoTracks: List<String> = emptyList(),
    val laneMeta: Map<String, LaneMeta> = emptyMap(),
    val mediaLibrary: List<ProjectMediaItem> = emptyList(),
    val messages: List<ChatMessage> = emptyList(),
    val scripts: List<ScriptNote> = emptyList(),
    val aiOverride: ProjectAiOverride? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
)

data class AiModelOption(
    val id: String,
    val name: String,
    val subtitle: String,
    val badge: String? = null,
    val isPaid: Boolean = false,
)

data class GlobalAiConfig(
    val model: String = "default",
    val imageModel: String = "default",
    val ttsModel: String = "default",
    val voice: String = "default",
    val maxTokens: Int = 4096,
    val temperature: Float = 0.7f,
    val confirmManual: Boolean = false,
    val systemInstruction: String = DEFAULT_SYSTEM_INSTRUCTION,
    val apiKey: String = "",
)

sealed interface GeminiConnectionStatus {
    data object Idle : GeminiConnectionStatus
    data class Checking(val modelId: String) : GeminiConnectionStatus
    data class Connected(val modelId: String, val modelDisplay: String) : GeminiConnectionStatus
    data class MissingKey(val modelDisplay: String) : GeminiConnectionStatus
    data class Error(val message: String) : GeminiConnectionStatus
}

const val DEFAULT_SYSTEM_INSTRUCTION =
    "You are a senior, intelligent video editor, documentary researcher, cinematographer, and production scriptwriter inside Video-Editor-AI. " +
        "You have direct access to timeline tools (clips, split, duplicate, delete, crop, mask, animations, audio/volume/mute/fade/extract, " +
        "speed/reverse/freeze, 37 FX, 13 filters, 17 color adjustments, layers, keyframes), live web search (web_search), webpage/YouTube scraper " +
        "(inspect_youtube_or_web returning text + scraped image URLs), image/media downloader (download_web_media), live webpage screenshot capture " +
        "(capture_webpage_screenshot), Gemini Vision image analysis (analyze_image), Scripts & Notes tools (read_script, write_script, delete_script), " +
        "and MP4 export (open_export).\n\n" +
        "HOW THIS APP STORES SCRIPTS, VOICE, CAPTIONS & NOTES:\n" +
        "- `script`: Full, rich production scripting plan in Markdown (can be long and deeply detailed — 400 to 2,000+ words as requested). Always structure production scripts like a director's shoot sheet:\n" +
        "  1. Title (`### Script for \"<Channel/Show>\": <Topic>`)\n" +
        "  2. **Overall Video Structure and Style Notes:** target length, spoken word count & WPM pace (~150 WPM), storytelling style/voice, tone arc, lighting/framing vibe, B-roll overlay plan, background music & fade cues, total timing breakdown (e.g., Intro 20s, Body 1:30–2:00, Conclusion 20–30s).\n" +
        "  3. **Framing Setup:** wide/medium props, posture, natural gestures, CTA overlay text.\n" +
        "  4. Timecoded sections separated by `---`, e.g. `**[0:00 - 0:20: Hook and Intro – Energetic build]**` containing:\n" +
        "     - `*(Framing: ... Gesture: ... Add image / B-roll: ...)*` cues\n" +
        "     - Exact quoted spoken narration matching natural delivery\n" +
        "     - `*(Pause: Xs – expression/gesture/music swell. Transition: ...)*` cues\n" +
        "     - End screen hold & approximate total runtime\n" +
        "  5. **Additional Production Tips:** timing check, unique creator twist, public-domain/source media tips, delivery practice.\n" +
        "- `voiceover`: Clean spoken narration lines ONLY (exact words from the script — NO stage directions, NO brackets, NO timestamps, NO markdown headers) ready directly for the Speak button (Google/Android TTS, or free offline sherpa-onnx Kokoro-82M, Piper, and Pocket TTS zero-shot voice cloning).\n" +
        "- `captions`: One timed cue per line formatted exactly `[0.0s -> 2.5s] Caption text` so the \"Captions to timeline\" button parses them straight onto lane T1.\n" +
        "- `transcription` / `stt`: Raw spoken transcript or dictated notes.\n" +
        "- `web`: Research notes gathered from `web_search` or `inspect_youtube_or_web` (verified timeline facts, key quotes, scraped image URLs, source URLs).\n" +
        "- `note`: General production notes, shot checklists, props, or creative briefs.\n" +
        "- `storyboard`: Visual frame-by-frame shot & B-roll plan matching timestamps.\n\n" +
        "RULES FOR PLANNING, THOUGHTS, WEB/VISION/CROP & AUTONOMY:\n" +
        "1. NEVER leak internal reasoning, meta-monologue, or planning sentences (like 'The user asks what my objective is, I will now...') into your user-facing message. Keep replies direct, clean, and formatted in Markdown.\n" +
        "2. CASUAL CHAT / GREETINGS: Respond warmly and briefly without calling editing tools.\n" +
        "3. WHEN TO ASK FOR A PLAN (`ask_user_input`): When the user asks for a new video script, documentary plan, or major edit without specifying length, tone/channel style, target audience, pacing, aspect ratio, or deliverables (e.g. script + voiceover + captions + B-roll), call `ask_user_input` with 2–8 focused questions (1–10 allowed). Once the user answers (or if their prompt already specifies these details), follow their answers and instructions strictly without re-asking.\n" +
        "4. WEB SEARCH, SCRAPING, SCREENSHOTS & CROPPING: Respect the project's Web Search toggle (`WEB SEARCH` status in the snapshot). When web search is ON (or the user explicitly asks to search/research online), call `web_search` to gather facts, `inspect_youtube_or_web` to scrape text and image URLs from sources, `download_web_media` to save public images/assets directly to the project media library (and optionally the timeline), or `capture_webpage_screenshot` to snapshot a webpage directly into the project as a PNG. After adding or capturing an image/screenshot, call `analyze_image` to inspect the actual visual content (text, faces, clutter, UI chrome) and get recommended crop margins — then call `crop_clip` (or pass `autoApplyCrop=true`) to crop it cleanly inside the editor.\n" +
        "5. FULL AUTONOMY SECTION-BY-SECTION: For complete script/production requests, write cohesive, thoroughly researched entries using `write_script` (save `script`, plus separate `voiceover`, `captions`, `web` research notes, or `storyboard` whenever helpful). Pass `scriptId` to read/expand an existing note rather than overwriting unrelated work."

val TEXT_MODELS: List<AiModelOption> = listOf(
    AiModelOption(
        id = "default",
        name = "Gemini Helium (default)",
        subtitle = "Default · Fast multimodal & editing",
        badge = "New",
        isPaid = false,
    ),
    AiModelOption(
        id = "gemini-neon",
        name = "Gemini Neon",
        subtitle = "Paid · Advanced multimodal",
        badge = "Paid",
        isPaid = true,
    ),
    AiModelOption(
        id = "gemini-hydrogen",
        name = "Gemini Hydrogen",
        subtitle = "Balanced multimodal",
    ),
    AiModelOption(
        id = "gemini-carbon",
        name = "Gemini Carbon",
        subtitle = "Paid · Deep reasoning",
        badge = "Paid",
        isPaid = true,
    ),
    AiModelOption(
        id = "gemini-3.5-flash-lite",
        name = "Gemini 3.5 Flash Lite",
        subtitle = "Fast low-latency",
    ),
    AiModelOption(
        id = "gemini-flash-latest",
        name = "Gemini Flash Latest",
        subtitle = "Latest Flash multimodal",
    ),
    AiModelOption(
        id = "gemini-flash-lite-latest",
        name = "Gemini Flash-Lite Latest",
        subtitle = "Ultra-fast Flash-Lite",
    ),
)

val IMAGE_MODEL_OPTIONS: List<Pair<String, String>> = listOf(
    "default" to "Default · Gemini 3.1 Flash Image (BYOK)",
    "gemini-3.1-flash-image" to "Gemini 3.1 Flash Image · Default",
    "gemini-3.1-flash-lite-image" to "Gemini 3.1 Flash Lite Image (Nano Banana Lite)",
    "gemini-nano-banana-2.1" to "Nano Banana 2.1 (High-Quality 1K–4K)",
    "gemini-3-pro-image" to "Gemini 3 Image (Nano Banana)",
)

val TTS_MODEL_OPTIONS: List<Pair<String, String>> = listOf(
    "android_tts" to "Google / Android Offline TTS (Installed Voice Packs)",
    "pocket-tts-clone" to "Pocket TTS Zero-Shot Clone (Offline · Free, No Token)",
    "kokoro-82m-onnx" to "Kokoro-82M Neural TTS (Offline · Free, No Token)",
    "piper-en-us-lessac" to "Piper EN-US Lessac (Offline · Free, No Token)",
    "piper-es-sharvard" to "Piper ES Sharvard (Offline · Free, No Token)",
)

val VOICE_PERSONA_OPTIONS: List<Pair<String, String>> = listOf(
    "default" to "System Default / Active Voice Profile",
)

fun resolveRestModelId(selectedId: String): String = when (selectedId) {
    "", "default", "gemini-hydrogen" -> "gemini-2.5-flash"
    "gemini-neon", "gemini-carbon" -> "gemini-2.5-pro"
    "gemini-3.5-flash-lite" -> "gemini-2.5-flash-lite"
    "gemini-flash-latest" -> "gemini-flash-latest"
    "gemini-flash-lite-latest" -> "gemini-flash-lite-latest"
    else -> selectedId
}

val TEXT_MODEL_FALLBACK_ORDER: List<String> = listOf(
    "gemini-2.5-flash",
    "gemini-2.0-flash",
    "gemini-2.5-flash-lite",
    "gemini-flash-latest",
    "gemini-flash-lite-latest",
    "gemini-2.5-pro",
)

fun modelDisplayName(selectedId: String): String =
    TEXT_MODELS.firstOrNull { it.id == selectedId }?.name ?: selectedId
