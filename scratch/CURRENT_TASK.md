# Current task — Capability Q&A (images/audio/YouTube/web/files/autonomous editing)

## Pending user request (verbatim)
"So I want to ask you questions now: does the AI generate images, does it generate audios, does it analyze YT videos, does it search the web, does it analyze files you import, and does it work with editor as human does autonomously?"

## Verified in index.html (2026-12-19 session)
- Images: `AI.generateImage` → `/api/gemini/image` (line ~3034); Director tool `generate_image` adds to project/timeline or replaces a clip via replaceClipId (~3629, handler ~3729); Poster studio + AI Frame/AI Image chat chips also use it.
- Audio: `AI.speak` TTS → `/api/gemini/tts` returning WAV (~3072, ~3541); `generate_voice` adds voiceover to timeline (~3630); `cloneVoice`/`clone_voice_profile` (~3093). No music-composition tool found (grep for generateMusic/instrumental/BGM: no matches) — speech/voice only.
- YouTube: `inspect_youtube` metadata (~3635); `download_youtube_video` imports video/audio-only with trim + transcript captions (~3634, handler ~4044, transcript saved ~4083); attached YouTube links send transcript text (≤16000 chars) + `fileData{fileUri:mimeType:"video/*"}` so Gemini can watch it (~2883-2890).
- Web: built-in `web_search` tool (1-4 full queries, auto-opens pages, returns text/media/screenshot URLs, ~3631/3742-3922), `scrape_website_url` (~3632/3923), `download_web_media` (~3633). Optional Google grounding via `pl.webSearch` (~3661) with automatic fallback to built-in web_search on 401/403 (~3666-3677).
- Imported files: `buildUserParts` (~2806): image/video/audio via Gemini file upload (auto-uploads up to 2 timeline media per note, ~2956) or inline ≤16MB dataUrl / ≤14MB MediaDB; >240MB video falls back to 8 sampled keyframes (~2823-2835); PDFs via file upload or ≤12MB inline (~2852-2874); other documents via textPreview ≤28000 chars (~2875). Transcripts/scripts/catalog feed the Project Scripts Library.
- Autonomous editing: `runLocalChatJob` (~3605) is a max-16-step plan→act→review loop: narrates progress, `edit_timeline` ops (~3624), `review_project` after edits (~3625), `ask_user_input` polls (max 3 questions × max 2 polls, skippable) (~3614/~3628), finishes with summary. `confirmManual` (Confirm edits vs Auto edit) gates each timeline batch via `applyBatch` (~3641-3652). Question-vs-build split: pure questions answered in chat without touching timeline (~3610).
- Caveat from prior session: live-preview Gemini key was invalid (401) — features/payloads verified, live generation may fail until a working key/route is used.

## Status
- [x] Code verification of all six capabilities
- [x] Answered user in chat (yes/no per item + caveats, incl. no music composition)
- Previous Adjust-panel task remains complete; see src/README.md.

## Follow-up 2026-12-19 — Gemini Canvas paste crashes the site
- Cause: index.html is 786,209 chars / 10,790 lines (JS 576,369 chars ≈563KB lines 1988–10786; CSS 141,417 ≈138KB lines 8–1442; body markup 68,188 ≈67KB lines 1446–1986). Pasting ~768KB (~200k tokens) into Canvas freezes/crashes it. Even esbuild-minified single file is ~692KB — still too big to paste.
- Fix built: split assets extracted to scratch/canvas/ (app.js/app.min.js 496KB, app.css/app.min.css 129KB, body.html 67KB, AI-Video-Editor.min.html combined 692KB) and hostile-minified with esbuild-wasm (whitespace+syntax only, no identifier mangling; syntax validated by transform).
- Hosted uploads (permanent): JS https://user.uploads.dev/file/7e896aa2834a0775f6b04717da687c20.js · CSS https://user.uploads.dev/file/c3c25692829f68e1937b730e9ef70806.css · body https://user.uploads.dev/file/f9b7e9cd1bc8103f74c944ab4c1dc7f3.txt — all verified via cross-origin fetch from live page (200, correct content-type, CORS OK).
- Tiny loader scratch/canvas/AI-Video-Editor-Canvas-loader.html (~2.5KB) pastes into Canvas: fetches CSS+body, injects, then loads JS via <script src> (Blob fallback on error), with loading spinner + error/retry UI. Attached to chat for the user.
- Regeneration recipe on future app updates: re-extract CSS/body/JS line ranges from index.html (re-find </style>, <script>, </script> lines first — ranges shift as code grows), re-minify, re-upload 3 assets, rewrite loader URLs. If Canvas CSP blocks external script, fallbacks: inline CSS+body loader (~200KB paste) or keep using the Perchance-hosted generator directly.
