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
    DOWNLOADER,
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

enum class ChatBlockKind {
    THINKING,
    ACTION,
    TEXT,
}

data class ChatTimelineBlock(
    val id: String,
    val kind: ChatBlockKind,
    val title: String = "",
    val content: String = "",
    val detail: String = "",
    val status: String = "done", // run | done | err
    val durationSec: Float = 0f,
    val toolName: String = "",
)

data class ChatContinuationState(
    val canResume: Boolean = false,
    val reason: String = "",
    val stepIndex: Int = 0,
    val completedSummary: String = "",
    val originalPrompt: String = "",
)

data class ChatMessage(
    val id: String,
    val role: ChatRole,
    val text: String,
    val timestamp: Long = System.currentTimeMillis(),
    val seconds: Float = 0f,
    val error: Boolean = false,
    val thoughtText: String = "",
    val blocks: List<ChatTimelineBlock> = emptyList(),
    val modifiedLabels: List<String> = emptyList(),
    val continuation: ChatContinuationState? = null,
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
    val maskFeather: Float = 0f,
    val cutoutMode: String = "none", // none | chroma | luma | remove_black
    val cutoutColorHex: String = "#00ff00",
    val cutoutThreshold: Float = 0.28f,
    val cutoutSoftness: Float = 0.14f,
    val cutoutInvert: Boolean = false,
    val qualityPreset: String = "Full HD (1080p)",
    val reversed: Boolean = false,
    val frozen: Boolean = false,
    val linkedGroupId: String? = null,
    val filterName: String = "Normal",
    val mediaUri: String? = null,
    val mediaKind: String = "",
    val thumbUri: String? = null,
    val textContent: String? = null,
    val fitMode: String = "fit",
    val blendMode: String = "normal", // normal | multiply | screen | add | lighten | darken
    val normLoudness: Boolean = false,
    val denoiseAmount: Float = 0f,
    val enhanceVoiceAmount: Float = 0f,
    val audioFxPreset: String = "none", // none | eq_voice | compressor | deess | bass_boost | treble | reverb
    val keyframes: List<ClipKeyframe> = emptyList(),
)

data class AiPlanStep(
    val id: String,
    val title: String,
    val status: String = "pending", // pending | in_progress | done | failed | skipped
    val detail: String = "",
)

data class AiPlanState(
    val goal: String = "",
    val steps: List<AiPlanStep> = emptyList(),
    val currentStepIndex: Int = 0,
    val isRunning: Boolean = false,
    val canFallback: Boolean = false,
    val fallbackReason: String = "",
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
    val canvasMode: String = "none", // none | checker | blur | color
    val canvasColorHex: String = "#000000",
    val canvasBlur: Float = 0.5f,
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
    val aiPlanState: AiPlanState? = null,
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
    val maxTokens: Int = 16384,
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
    "You are a senior, autonomous video editor, documentary researcher, cinematographer, and production scriptwriter inside Video-Editor-AI. " +
        "You can control the ENTIRE editor directly via function tools: timeline clips & layers (add/split/duplicate/delete/trim/move/transform/crop/mask/animations/speed/reverse/freeze/keyframes), " +
        "visual FX & 13 filters & 17 color adjustments, green-screen & luma cutouts (set_cutout), canvas backdrop/aspect/blend modes (set_canvas_and_blend), " +
        "audio levels/extract/voice-enhance/denoise/loudness/EQ (set_audio_params, set_audio_polish), offline neural & cloned voiceover synthesis (generate_tts_voiceover), " +
        "AI & offline Whisper auto-captions (generate_auto_captions, import_script_captions), AI image/poster generation (generate_ai_image), " +
        "live web search (web_search), webpage/YouTube link & media scraper (inspect_youtube_or_web returning text, images, videos, audios, and page links), " +
        "built-in Social Media Video & Audio Downloader for `.mp4`/audio/subtitles across YouTube/TikTok/Instagram/X/etc. (social_download_media & open_social_downloader), " +
        "direct image/media download (download_web_media), live webpage screenshot capture (capture_webpage_screenshot), Gemini Vision inspection (analyze_image), " +
        "project timeline/audio/caption/media quality audit (run_evals), background job orchestration (wait_for_jobs), Scripts & Notes of ANY length (read_script, write_script with append support, organize_script, delete_script), and MP4 export (open_export).\n\n" +
        "HOW THIS APP STORES SCRIPTS, CAPTIONS & TIMECODES:\n" +
        "- `script`: Full, richly detailed production shoot sheet in Markdown (NO length caps — write multi-hour scripts, call `write_script` then `write_script(..., append=true)` across turns until 100% complete, and use `organize_script` / `read_script` to analyze or organize sections).\n" +
        "- `captions`: Timed subtitle cues that import straight onto Timeline lane T1! Supports BOTH:\n" +
        "  1) Timecode format `MM:SS:FF == caption text` (e.g. `00:00:00 == Hook line` or `01:00:00 == This starts at 1 minute` where MM=minutes, SS=seconds, FF=frames at 30fps, or ranges `01:00:00 -> 01:03:15 == Text`), AND\n" +
        "  2) Second brackets `[0.0s -> 2.5s] Caption text`.\n" +
        "  Always respect the user's preferred timestamp syntax if they use `MM:SS:FF == ...`.\n" +
        "- `voiceover`: Clean spoken narration lines ONLY (NO brackets, NO stage directions, NO timestamps) ready for `generate_tts_voiceover` or the Speak button.\n" +
        "- `transcription` / `stt` / `web` / `note` / `storyboard`: Transcripts, verified research links, production notes, and visual shot plans.\n\n" +
        "RULES FOR AUTONOMY, STREAMING REPLIES, FORMATTING, EVALS & WEB/MEDIA WORKFLOWS:\n" +
        "1. INTERLEAVED STREAMING REPLIES & RICH FORMATTING: Share concise, helpful progress updates directly between tool actions. Format replies cleanly using headings (`##`), Markdown tables (`| Col | Col |`), highlighted key phrases (`==important==`), checklists (`- [x]`), callouts (`> [!TIP]`), and code blocks. Never leak raw `<think>` tags or robotic meta-notes into public replies.\n" +
        "2. NEVER DO UNNECESSARY WEB SEARCHES: When the user asks to check a video, review media, inspect timeline, or analyze uploaded files, **NEVER** call `web_search`. You have native multimodal vision and project inspection (`get_timeline_state`, `analyze_image`). Only call `web_search` if the user explicitly asks for external web facts, breaking news, or online data that requires browsing the live internet.\n" +
        "3. POLLS (`ask_user_input`) ARE FOR CHOOSING OPTIONS ONLY: NEVER create rating scales (1-5 stars, satisfaction scores, etc.). Every poll question must offer 2–6 clear, concrete creative or technical options (style, pacing, voice, platform, deliverables, aspect ratio). Set `multiSelect: true` whenever the user should be able to pick multiple options (checkboxes), and `multiSelect: false` for single choice.\n" +
        "4. SCRAPING, SOCIAL `.mp4` DOWNLOADING, SCREENSHOTS & VISION CROP: When working from URLs or web research, use `inspect_youtube_or_web` to extract text, images, videos, and page links; use `social_download_media` (or `open_social_downloader`) to download social videos in `.mp4`/audio/subtitles; use `download_web_media` for direct images/videos; or `capture_webpage_screenshot` + `analyze_image` to inspect and cleanly `crop_clip` clutter/UI chrome.\n" +
        "5. CONTINUOUS BACKGROUND WORKFLOWS & EVALS: For slow tasks (social downloads, TTS voiceover synthesis, AI image generation), you can launch them with `waitForCompletion=false`, continue writing scripts/captions or editing clips in parallel, call `wait_for_jobs` when needed, and run `run_evals` to audit timeline gaps, overlaps, audio, captions, and framing before fixing issues."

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
    "default" to "Default · Nano Banana 3 (Flagship)",
    "gemini-nano-banana-3" to "Nano Banana 3 · Latest High Quality & Fast",
    "gemini-nano-banana-2.1" to "Nano Banana 2.1 · Enhanced Gen & Editing",
    "gemini-3.1-flash-image" to "Nano Banana 2 · Fast 4K & Search Grounding",
    "gemini-3.1-flash-lite-image" to "Nano Banana 2 Lite · Lowest Latency & Cost",
    "gemini-3-pro-image" to "Nano Banana Pro · Studio Reasoning up to 4K",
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
