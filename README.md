# Video-Editor-AI

**Video-Editor-AI** is an open-source, local-first, BYOK (Bring Your Own Key) Android video editing studio built with **Kotlin** and **Jetpack Compose (Material 3)**. All projects, timelines, scripts, voice profiles, and cached media stay directly on your device—no backend server, no Firebase, and no account required.

<img src="https://user.uploads.dev/file/848853f0a6f0a5294c8adff35033f414.jpg">
---

## Features

| Studio / Tool | What it does |
| --- | --- |
| **Timeline Editor Workspace** | Multi-layer timeline (`V1`, `V2+`, `OV`, `A1`, `T1`, `FX`, `ADJ`) with drag-to-trim, split, duplicate, ripple speed (`0.1x–100x`), freeze, reverse, link, undo/redo, safe-area guides, and lane lock/mute/hide/rename. |
| **Live Preview Canvas** | Real-time crop clipping, masks (`circle`, `rounded`, `split_h`, `split_v`, `mirror`, `filmstrip`, `diagonal`, `diamond`, `vignette`), 37 FX presets, 13 filters, 17 color adjustments, grain/vignette/light-leak/scanlines, clip entry animations, and **Hold-to-Compare Original**. |
| **AI Clipper Studio** | Full-bleed 3-stage workflow: pick an edit style & options → auto-plan highlight cuts with your Gemini model (or smart local pacing offline) → trim, swap masks/FX/transitions, reorder, undo/redo, and send straight to the workspace timeline. |
| **AI Poster Studio** | Text-to-Image, Image-to-Image, and Image-to-Prompt forensic breakdown with style, lighting, camera, color palette, mood, layout, negative prompt, web-search grounding, batch count (1–4), and one-tap **Send to Workspace**. |
| **Auto Captions Studio** | Import video/audio/text/SRT, dictate live with offline-preferred **Speech-to-Text (STT)**, run AI auto-captioning or local line splitting, apply styling presets (*Hormozi Bold*, *Cinematic Minimal*, *Neon Karaoke*, *News Lower-Third*, *Clean Pill Box*), export `.SRT`/`.VTT`/`.TXT`, and push captions to `T1`. |
| **AI Video Generator** | Enter a title, prompt, aspect ratio, and target duration to generate a timed multi-scene storyboard, on-screen captions, and narration script directly inside a new Workspace project (with an offline starter template fallback). |
| **Offline Voice, TTS, STT & Voice Profiles** | Synthesize multi-language narration straight to `.WAV` onto track `A1` using Android's built-in offline **Text-to-Speech**, dictate captions via **SpeechRecognizer**, save custom voice-clone pitch/rate/language profiles, and optionally connect your own **Kokoro-FastAPI** or **HuggingFace** endpoint (Whisper / Kokoro / F5-TTS / XTTS-v2) without bloating the APK. |
| **YouTube & Web Import** | Auto-detects YouTube links, webpages, and direct media URLs; caches YouTube public `oEmbed` metadata & thumbnails offline, scrapes direct public images/video/audio into on-device storage, and runs live DuckDuckGo/Wikipedia web searches with one-tap attach to AI Chat. |
| **AI Workspace Chat** | Per-project BYOK Gemini model override, live web search grounding, system instruction tuning, temperature/max-token sliders, script & note drawer, and full offline messaging resilience. |
| **Responsive UI & Themes** | Adapts cleanly across phones, foldables, and tablets (`Compact` bottom bar vs `Expanded` side rail), with crisp Dark & Light themes and local-only Trash/Restore. |

---

## Architecture & Tech Stack

- **Language & UI:** Kotlin, Jetpack Compose, Material 3, Navigation Compose
- **State & Storage:** `AndroidViewModel`, `StateFlow`, `StudioStorage` (on-device JSON persistence), `filesDir/offline_media/` local media cache
- **Networking:** OkHttp (`GeminiByokClient`, `WebAndMediaTools`, optional Kokoro/HuggingFace endpoints), Coil for image loading
- **Audio / Speech:** Android `TextToSpeech` (WAV export) & `SpeechRecognizer` (offline-preferred dictation gated by runtime `RECORD_AUDIO` permission)
- **Offline Awareness:** Live `ConnectivityManager.NetworkCallback` via `NetworkMonitor`

---

## Getting Started (BYOK Setup)

1. Open **Video-Editor-AI** and go to the **AI** tab.
2. Paste your own **Gemini API key** (stored strictly on your device).
3. Choose your preferred default text, image, and voice models — automatic fallback chains handle `404`/`429`/`503` responses seamlessly.
4. Optionally configure a self-hosted **Kokoro-FastAPI** URL or **HuggingFace** token inside **Timeline Editor → Audio → AI Voice → Kokoro / HF Models** (built-in offline Android TTS & STT work out of the box with zero extra setup).

> **Privacy Note:** This project uses **zero Firebase**, **zero analytics**, and **zero middleman servers**. API calls travel directly from your device to your selected provider using your own key.

---

## Building the APK with GitHub Actions

This repository ships with `.github/workflows/build-apk.yml`, which compiles and publishes a signed `Video-Editor-AI.apk` on every push or manual workflow dispatch.

- Provide your own signing keystore via `DEBUG_KEYSTORE_BASE64` in repository **Secrets** (or leave unset to auto-generate a debug keystore during the workflow run).
- Download the latest built APK directly from the **Actions** tab artifacts or the **Releases** page.

### Local Build

```bash
./gradlew :app:assembleDebug
```

Requires JDK 17+ and Android SDK (see `app/build.gradle.kts` for `compileSdk`/`minSdk`).

---

## YouTube & Media Compliance

Video-Editor-AI uses **public YouTube oEmbed metadata** and caches cover thumbnails locally for offline project continuity. Direct ripping of restricted YouTube streams is intentionally omitted for Google Play and YouTube policy compliance; direct public MP4/MP3/PNG/JPG URLs and local Photo Picker files cache offline directly onto your device.

---

## Permissions

| Permission | Reason |
| --- | --- |
| `INTERNET` | Direct BYOK Gemini requests, web search/scraping, and optional Kokoro/HuggingFace endpoints. |
| `ACCESS_NETWORK_STATE` | Real-time offline mode detection so local editing keeps working seamlessly. |
| `RECORD_AUDIO` | Requested **at runtime only** when you tap **Dictate (STT)** for caption or voiceover transcription. |

---

## Contributing

Contributions, bug reports, and feature PRs are welcome! Please keep PRs focused, avoid hardcoding keys or keystores, preserve local-first offline behavior, and ensure `./gradlew :app:assembleDebug` passes.

## License

Released under the **MIT License** (see `LICENSE` if added to your fork).
