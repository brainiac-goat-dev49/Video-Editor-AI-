# AI Video Editor — agent notes

Single-file generator: `main.pjs` (meta only) + `index.html` (all UI, CSS, timeline editor, AI Clipper / Poster / Captions studios, chat).

## Speed panel (CapCut-style, ref `src/Screenshot_20261119-150632.png`)
- `edActiveSub==="speed"` in `renderToolOverlay` (+ `.edSpeed*` CSS, `#edToolOverlay.edSpeedMode` hides the generic head): charcoal panel, `Duration: <src> → <new>` line, piecewise-log ruler `0.1x…100x` (segments 0.1/1/2/5/10/100 equally spaced, log inside; tap a label or drag, majors snap), footer `Change audio pitch` toggle + `Speed` + ✓. (Mode pill removed per user request.)
- Semantics like CapCut: changing speed rescales `c.dur = (c.dur × oldSpeed) / newSpeed` (same source range); on commit, later clips on the same lane ripple by the duration delta. Engine speed clamp is now `0.1–100` everywhere (`normLayer` central clamp).
- `c.pitch` (default false = pitch preserved): `syncVideo`/`syncAudio`/`startPlayback` set `preservesPitch = !c.pitch`. Enabled for video/audio/overlay/image clips; text/effect/filter clips get a disabled panel with a note.
- Crop/Animation/Replace/Quality/Freeze/Reverse/Mask/Link tabs: Crop is built (below); the rest are still placeholders awaiting their reference screenshots.

## Crop panel (CapCut-style, ref `src/Screenshot_20261119-150903.png`)
- `edActiveSub==="crop"` in `renderToolOverlay` (+ `.edCrop*` CSS, `#edToolOverlay.edCropMode` hides the generic head): clip scrub row, Rotate ruler (−40°…40°, writes `c.rotation`), aspect preset row (Custom, 9:16, 16:9, 1:1, 4:3, 2:1, 5.8:1, 2.35:1, 3:4, 1.85:1), Reset. (AI-expand tab removed per user request.)
- Crop rect = `c.cropL/T/R/B` (% of layer box, kept ≥8%/axis, `c.cropAspect` preset key or `"custom"`): applied as `clip-path: inset(...)` on the media element in `paintStage` (mask stays on the box), and as a canvas clip rect in WebM export. AI `update_clip` accepts the four insets + `cropAspect`.
- Draggable thirds-guide (`#edCropGuide`, in `#edStageWrap` so `buildStage` rebuilds don't wipe it; `paintCropGuide()` runs at the end of `paintStage`): corner/edge handles resize, center drag moves the kept region; manual drags set `cropAspect="custom"`. Guide geometry ignores rotation/flip (rect stays axis-aligned).
- Speed + Crop panels have explicit light-theme overrides (mirroring `.edSliderRow`/overlay palette) — neither panel is forced dark.

## Effects / Filters panels (CapCut-style, refs `150431`/`150502`)
- `edCapFxGrid` (fx_presets = Effects>Clip FX from `ED_FX_LIST_V2`, filter_presets = Filters>Presets from `ED_FILTER_LIST_V2`): search row (✓ closes), category tabs (Trending/Black Friday/Classic/NEW/Hits/Party/Motion/3D/Light/Edits — filters omit Motion/3D), tile grid (`None` first, teal ♥ dots, thumb = gradient with the effect's own filter applied; selected tile gets white border + **Adjust** overlay). `#edToolOverlay.edFxMode` hides the generic head.
- Adjust sheet (opens from the selected tile): Speed (0–2× → `c.fxSpeed`) + Range (0–100% → `c.fxRange`) sliders, Reset/✓ header. Range scales filter intensity in `buildClipFilter` via `scaleFxFilter` (neutral-aware per filter function); Speed drives animated effects in `fxAnimAt` (zoom/shake/flash/blink/disco/glitch amplitude+phase, shared by preview `paintStage` and WebM export). Filters sheet shows Range only.
- `ED_FX` expanded (old 8 keys unchanged + cinematic/bw/vivid/vintage/glitch from the Clipper + new grades); `bw` clips highlight as Noir in the grid.

## Adjust (Basic transform) panel (refs `151824`/`151839`/`151841`)
- `edActiveSub==="transform"` (Text>Position and Canvas>Transform): Position/Zoom/Rotate ruler tabs (`edAdjTab`), Reset/Basic/✓ footer. Position rulers write `c.x/c.y` (axis −50…50 ↔ 50±v) plus kept Flip H/V chips; Zoom ruler 10–300% → `c.scale`; Rotate ruler −180°…180° → `c.rotation`. `#edToolOverlay.edAdjMode` hides the generic head; light overrides included like Speed/Crop/Effects.

## Adjust (color) filter panel + press-and-hold original (refs `151007`/`151009`/`151052`)
- `edActiveSub==="adjust_all"` (Filters>Adjust and Adjust>Color Sliders) rebuilt CapCut-style (`.edAdjColor*` CSS, reuses `edFxMode`): header tabs Presets(dotted)/Filters/Adjust/Video quality + ✓ close (Presets/Filters → `filter_presets` grid, Video quality → quality placeholder); Smart/Customize sub-tabs (Smart applies a balanced auto-enhance preset; Customize below); horizontally scrollable row of 17 params (`ED_ADJ_PARAMS`: Brightness, Contrast, Saturation, Brilliance, Sharpen, Clarity [tiny Free tag], HSL, Graphs, Highlights, Shadows, Whites, Blacks, Temp, Hue, Fade, Vignette, Grain) with teal selected state + modified dot; single slider (−100..100, Hue −180..180; drag/keys/dbl-click-reset; HSL param swaps in Hue/Saturation/Luminance mini-sliders → `hslH/hslS/hslL`); footer Reset (zeroes all adjustment fields via `edAdjResetAll`) + Apply to all (copies fields to every non-audio clip via `edAdjCopyToAll`).
- Fields (`normLayer` defaults/clamps): existing `brightness/contrast/saturate` (percent, 100 neutral; panel slider = percent−100) plus `brilliance, sharpen, clarity, graphs, highlights, shadows, whites, blacks, temp, fadeAdj, vignette, grainAdj, hslS, hslL` (−100..100) and `hslH, hueAdj` (−180..180). `buildClipFilter` combines tone params into brightness/contrast/saturate multipliers (Highlights/Shadows/Whites/Blacks/Brilliance/Sharpen/Clarity/Graphs/Fade are CSS-filter approximations — no per-luminance curves), Temp via sepia (warm) / hue-rotate+saturate (cool), Hue+HSL-Hue via hue-rotate. Same function feeds preview and WebM export. Vignette/Grain are overlays: preview `.edVig` (radial gradient) + `.edGrain` (SVG-turbulence data-URI, overlay blend) divs appended after the media element in `buildStage` and styled/clipped in `paintStage`; export draws a radial gradient + cached noise pattern (`edNoisePat`) per clip. AI `update_clip` and the Adjust>Reset action accept/reset the new fields.
- Press-and-hold original (ref `151052`): while `adjust_all`/`fx_presets`/`filter_presets` is open, pill `#edHoldHint` ("Press and hold to see original version") floats top-center of the stage; pointerdown on `#edStageWrap` (not on buttons) sets `edHoldOriginal` → `buildClipFilter` returns "" and `fxAnimAt` is ignored in `paintStage` (geometry/crop/transitions kept, vignette/grain hidden), hint switches to "Original version"; pointerup/cancel/blur releases and repaints. Layer dragging still works while held.
- Verified live: panel vs screenshots (mobile/desktop, dark/light), Saturation/Vignette/Grain/HSL sliders change computed filter/overlays, hold toggles filter+overlays off/on, Reset zeroes, Smart applies, tabs switch panels, Speed/Crop/Effects/Volume regressions pass, test clip left reset (filter "").

## AI panel buttons → chat chip (no Pro labels anywhere)
- Tapping **AI Voice** (Audio), **AI Frame** (Effects), **AI Image** (Overlay) or **AI Captions** (Captions) in the editor bottom bar — or any `openToolSub(...)` / lane-plus / lane-settings route to those subs — sets `pendingAiTool` instead of opening the old AI overlay form: a small chip (`#aiToolChipEl`, created inside `#inputBarEl` above `#chatInputEl`) shows icon + tool label + "— describe" + ×, the chat placeholder becomes "Describe what you want <Tool> to do…", the chat input is focused (mobile <1000px also `switchPane("chat")`). Re-tapping the same AI button, the chip ×, or Escape clears it; picking another AI tool replaces it; switching projects clears it.
- `sendChat` consumes the chip: empty text is blocked with "Describe what you want <Tool> to do first"; otherwise the AI Director prompt becomes `[Selected editor tool: <label> (<tool>)] <AI_TOOL_DEFS.what>` + `User's description for <label>: <text>`, passed as `jobPrompt` to `AI.startChatJob` (the stored user bubble keeps the clean typed text plus an `aiTool` label field; history dedup matches via `opts.userMessageId`). Tool map: `voiceover` → `generate_voice`; `ai_frame` → `generate_image` (Overlay parent = "AI Image", added as overlay layer); `ai_captions` → `transcribe_or_translate_media` / `generate_captions`. The old in-panel AI overlay forms are now unreachable (render branches kept, harmless); the Video Generator brief send clears any pending chip first.
- No Pro/paid-tier labels on any feature (About bullet and model-picker display labels stripped of Pro/Paid wording; model IDs unchanged). Verified live: chip set/clear/replace on all four AI buttons (mobile + desktop, dark + light), request payload carries the tool context, rendered page text contains zero "Pro", Speed/Crop/Effects/Volume panels unaffected.

## AI key + connection status (Nov 2026 rework)
- `geminiApiKey()` / `setGeminiApiKey()` / `geminiKeySource()` (near `CANVAS_API_KEY`): effective key =
  per-chat override → `DB.global.apiKey` → `localStorage["aiveditor.gemini_key"]` → injected `CANVAS_API_KEY`.
- `load()` migrates legacy `global.key` / `p.ai.key` to `apiKey` (never deletes user keys anymore).
- `checkGeminiStatus(box, model)` (`modelGrid` area): live badge — server mode (`/api/health` reachable,
  no key needed) vs direct `GET v1beta/models/<model>?key=` test. Rendered in AI page (`#globalApiStatusEl`)
  and chat popover (`#chatApiStatusEl`); re-runs on key input (debounced), model change, clear.
- `callModel()` uses the effective key; `modelChain()` maps `"default"` to per-kind defaults
  (`DEFAULT_TEXT_MODEL` / `DEFAULT_IMAGE_MODEL` / `DEFAULT_TTS_MODEL`).

## Custom dropdowns
- `buildCustomDropdown(mount, items, cur, onChange)` + `.cdrop*` CSS: replaces native `<select>` for
  image/TTS/voice models in AI page (`#global*Drop` + hidden `#global*El` inputs) and chat popover.
  Poster studio + caption language still use native `fillSelect` (out of scope).

## YouTube import (yt-dlp style, real files only — standalone, no plugins)
- No iframes, no watch-only references, no `super-fetch-plugin` (removed from main.pjs per user
  request): `resolveYouTubeDirect(pageUrl, wantAudio, maxHeight)` runs fully inside index.html —
  Innertube player API across ANDROID/IOS clients via standalone `sFetch` (direct fetch first,
  then public CORS relays: corsproxy.io for POST, + allorigins/raw and codetabs for GET) → real
  progressive MP4-with-audio URLs (720p/480p/360p), audio-only when asked, or an adaptive
  video+audio URL pair when no progressive exists. Piped API instances are the next fallback,
  then Cobalt endpoints (also via `sFetch`). Total failure throws an honest error telling the
  user to try another video or upload the file.
- `CANVAS_RT.dispatch("/api/tools/youtube/download")` returns `mode:"direct"` (+`pairUrl` when the
  HD stream is video-only). Callers (modal importer, `download_youtube_video`, `download_web_media`)
  fetch real bytes into IndexedDB (`MediaDB.put` + `MEDIA_URLS` blob), place normal editable clips
  (video on V1 + matching audio on A1 for pairs), and honor trim via `mediaOffset`/dur.
- `inspectYouTubeOembed` uses `sFetch` (oEmbed is CORS-open and works direct; duration/title
  enriched via the player API when reachable).
- The old stage iframe renderer for `kind:"youtube"` clips is kept only for backward compatibility
  with old projects — nothing new ever creates such clips.
- Verified live 2026-11-19: Innertube resolves real progressive MP4s for multiple videos (3/3
  tested; one heavily-gated video correctly raises the honest bot-check error); full 629KB/19s
  MP4 downloaded as bytes (HTTP 200). 2026-11-19 re-verify after plugin removal: oEmbed inspect
  returns the real title direct (no plugin); web_search returns 5 real results (see below).

## Editor header / add-media entry points
- Timeline scrub model (mobile-editor style): the playhead is FIXED — it never drags. The ruler (`#edRuler`) and playhead handle (`#edPlayheadHead`) have no drag bindings (`pointer-events:none`, default cursor); scrolling `#edTlScroll` IS the scrub (scroll listener derives `t = xToT(scrollLeft + TIMELINE_PAD_L)` and seeks with `fromScroll`, so programmatic seeks don't fight the scroll). `edFollowPlayhead()` pins `scrollLeft = tToX(t) - TIMELINE_PAD_L` every tick/seek/zoom so content moves under the pinned line. `edZoomAt` re-anchors with a measured body offset. The layer rail (`#edTrackRail`) stays docked 45px off the left edge (`padding-left:45px` on `#edTlInner` + `left:45px` sticky) while clips scroll behind it, and sits back in place at scroll start. Empty-project floor is 9s (`edTotal` min) and the ruler ends exactly at the total, so the readout (`/ 00:09.00`) always agrees with the last tick.
- Scrub-fight hardening (Nov 2026): programmatic scroll sets (`edFollowPlayhead`, `edZoomAt`) raise `edProgrammaticScroll`, which the scroll listener consumes instead of re-seeking — previously a clamped pin or a zoom anchor re-seeked to the wrong time and the playhead bounced forward/backward. Zoom therefore never moves playhead time. Every non-programmatic scroll derives time from the true position no matter how small the delta (the earlier <0.5px ignore ate slow/precise drags and let the pin drift — removed; vertical-only scrolls no-op via the time epsilon), and the playback tick skips the pin for 250ms after a user scroll (`edLastUserScrollTs`) so scrubbing during playback isn't yanked. `renderTimeline()` sizes body width with trailing `max(120, viewW-70)` so max-scroll always reaches `total*edPxSec` (full-range pin, ~30px dead scroll, playhead parks at the rail edge at absolute max); a debounced window-resize hook re-renders when the timeline viewport width changes (rotation). `window.__ed` also exposes `getT/px/follow/zoom/render` for console debugging.
- `edUndoBtn` / `edRedoBtn` removed; undo/redo lives in transport (`edUndoBtn`/`edRedoBtn`, shortcuts
  kept). `paintHistBtns` + `edTlWire` are null-safe for the removed ids.
- `#edCoverAddBtn` (player cover): real tappable gradient + button, shown when the Cover has no
  video/image/overlay clips; opens the media tool for the active video layer (falls back to `V1`).
  `syncCoverAddBtn()` is called from `renderTimeline()`.
- `edQuickAddBtn` (transport) never hides now — on FX/ADJ lanes it retargets to `V1` instead of vanishing.
- Icon-color hardening: white-button icons (`#edPlayBtn`, `.edTrackPlus`) and dark-surface controls
  (`.iconBtn/.edMiniCtrl/.edToolBtn/.togglePill/.miniIconBtn/.mTab/attach icons, workspace-scoped) use
  `!important` colors — a platform `button{color:inherit}` rule was stomping class colors (white-on-white
  play/plus, dark-on-dark icons in light theme).

## AI Director (standalone runtime, Canvas-keyless port of Gemini Studio OS suite)
- Keyless by default, exactly like the reference suite: every AI call goes straight to
  `.../v1beta/models/<model>:generateContent?key=` with the key possibly empty (`CANVAS_API_KEY=""`,
  per-chat override → global → localStorage → canvas-injected; `geminiKeySource()` reports
  `canvas-injected`/`browser-key`). No key needed in Canvas.
- Defaults ARE the reference defaults: text/chat + STT/transcribe + voice-clone analysis =
  `gemini-3-flash-preview`; TTS = `gemini-2.5-flash-preview-tts`; image =
  `gemini-3.1-flash-image`. Fallback chains try the reference model first, then near-equivalents.
- Chat parity: `generationConfig{temperature,maxOutputTokens}` + `{google_search:{}}` grounding tool
  prepended when the project has Web ON (same as the suite's grounding toggle) alongside the
  `functionDeclarations` director tools.
- Image parity: `responseModalities[TEXT,IMAGE]` + `imageConfig{aspectRatio}` + optional
  `{google_search:{}}` grounding (same as the suite's img-grounding toggle).
- TTS parity: `{expression}` inline tags via `formatInlineExpressionsPrompt()` (same converter as the
  suite) + `speechConfig` prebuilt voices; 20-character `VOICE_CHARACTERS` cast (char_01…char_20 →
  baseVoice + style) in the voiceover picker alongside cloned ★ voices and base voices.
- Voice-clone parity: 2-step like the suite — analysis prompt returning
  `{transcript, matchedBaseVoice (30-voice list), vocalStyleDirective, summary}` with
  `responseSchema`, then studio-clean TTS through the expression formatter.
- `checkGeminiStatus` is keyless-aware: an empty key triggers a real keyless model check (reports
  "Canvas keyless mode" on success) instead of an instant "No API key" fail.
- `runLocalChatJob` is fully agentic: 16-step plan→act→review loop, short progress narration per step,
  thought-tick per tool call, `review_project` verification after edits, max 2 polls/run via
  `ask_user_input`, final Markdown summary. Default system prompt (`defaultGlobal`) matches.
- Local tools (no server needed): `edit_timeline` (all ops, confirm-aware via shared `applyBatch`
  helper), `review_project`, `create_script`, `ask_user_input`, `generate_image` (+replaceClipId),
  `generate_voice`, `web_search` (semantic like the reference OmniAI suite, NOT keyword matching: 1-4 natural
research questions via Gemini `google_search` grounding -> `groundedAnswer` synthesis + verified
sources parsed from `groundingAttributions`/`groundingChunks` by `extractGrounded` (junk internal
URLs filtered in `pushG`); short inputs auto-expanded with goal + 'overview latest details', never
rejected (empty query only errors); YouTube URLs in the query auto-add a grounding system note;
legacy multi-source fallback retained ONLY when grounding is off/blocked (HTTP 401/403) or hiccups
(DDG instant + Google News RSS + Wikipedia + HN Algolia + StackExchange + DDG HTML + Openverse,
no keyword ranking/filtering); loop-guarded to max 2 calls/run with duplicate-query rejection;
`skipGround=!pl.webSearch` so blocked top-level grounding never retries and eats a second 401;
QUESTION -> never scrapes/downloads, answers from synthesis/snippets and stops; BUILD only ->
deep-opens top 2 hits in parallel (`deepReadOne`: Microlink meta/body/screenshot + HTML fallback
+ thum.io screenshot), then `scrape_website_url` + `download_web_media` for real files), `inspect_youtube`,
  `download_youtube_video` (direct-or-embed + optional trim + transcript captions),
  `transcribe_or_translate_media` (inline bytes ≤25MB → timed segments → optional T1 captions),
  `generate_captions` (script/topic → T1 lines), `clone_voice_profile`, `download_web_media`
  (YouTube URLs delegate to the YouTube importer; plain URLs via standalone `sFetch` + relays).
- `scrape_website_url`: Microlink-first deep read (title/description/body text/screenshot/image/
  video, CORS-open) with direct-fetch HTML parse as fallback and relays last; auto-saves the
  page screenshot into the media library so the model can SEE the layout; on total failure
  returns an actionable error telling the model to ask the user to paste/attach the text.
- Scripts library (`p.scripts`, Scripts icon in the chat header): every AI text output is
  auto-saved — `create_script` (script + scenes), `transcribe_or_translate_media` (transcription),
  `generate_captions` (captions), `generate_voice` (voiceover text), `clone_voice_profile`
  transcript (STT), YouTube transcripts, plus UI-studio `speak`/`transcribeMedia`/`generateCaptions`.
  Full-page list (filterable by kind) + Artifacts tab (all chat image/audio artifacts with
  Add-to-Timeline) + click-to-open Markdown editor (title/kind/body, live preview, copy, delete,
  Speak for voiceovers, Captions-to-timeline for captions/transcripts). The AI gets the scripts
  catalog in every system prompt and a `read_script` tool for full bodies — it always looks first.
- New tools are declared in `functionDeclarations` so the model actually calls them; every
  timeline-mutating tool routes through `applyBatch` (Auto edit vs Confirm edits honored).
- Source chips (chat): `renderSourcesDom` renders per-domain favicon chips (`google.com/s2/favicons`, fallback hides broken icons), label = short domain only (`srcDomain`, www stripped), tooltip = title + URL, deduped by domain, max 10. `stripSourcesSection` removes any model-written trailing Sources/Source-links list at render, while streaming, and on Copy, so answers never show a duplicate link list above the chips. System prompt + tool `next` instruct: QUESTION answers now, no second `web_search`, no scrape/download, no Sources list in text.

## Copy + Cloud Sync (Canvas survival, Nov 2026)
- Copy: `navigator.clipboard` is blocked in the Gemini Canvas iframe, so all copy buttons
  (`copyText`) now try async clipboard → hidden-textarea `execCommand` → a "Copy manually" modal
  with pre-selected readonly text + Select-all. Never a silent fake "Copied".
- Why data was lost on refresh: Canvas wipes localStorage/IndexedDB, and `save()`/`MediaDB` lived
  only there. Fix: `Cloud` module (Firestore for the projects JSON, chunked at 700KB/700k chars;
  Storage `vs/<uid>/<mediaId>` for blobs). Email+password auth (one step: existing users sign in, new emails auto-register); the `video-gen-ai-app` firebaseConfig ships baked in and is never shown in the UI. Sign-in lives behind the home header person icon (amber dot = signed out), NOT the AI page: unsigned taps open the Profile & Cloud modal (Email + Password, Forgot password? link, Sync now); signed taps open a full Profile page (`showAppPage("profile")`) with account email/uid, project & media stats, local storage use, Sync now, password-reset email, and sign-out. Rules ship as `src/firestore.rules` + `src/storage.rules`.
- `save()` schedules a debounced push; `MediaDB.put` queues blob uploads (`putLocal` stores without re-queueing); `MediaDB.get` falls back to `Cloud.mediaFetch` on local miss; boot restores cloud
  data when local is empty, or asks (Load cloud / keep local) when cloud is newer.
- UI: AI page → "Cloud Sync — Firebase" panel (status badge, one-line explainer, Sync now, Profile & sign-in button, uid). After any AI run that used tools, an unsigned user gets a sign-in nudge appended to the summary. The Profile modal has no Firestore/rules section (rules live only in `src/firestore.rules` + `src/storage.rules`). Password reset: modal/sign-in Forgot password? link swaps to an email-only step (typed email carries over) and sends via `Cloud.sendReset` → `firebase.auth().sendPasswordResetEmail`. Full Profile page (`showAppPage("profile")`, header icon when signed) shows email/uid, project & media stats, local storage use, Sync now, reset email, sign-out. In-app Docs hub has an "Account & Cloud" tab + section covering the same. `window.Cloud`/`window.copyText` exposed for console
  debugging. Without config everything stays local-first.

## Light theme (everything goes light)
- No forced-dark zones: `html[data-theme=light]` re-themes the whole app — workspace panes/headers/chat,
  editor transport/timeline/rail/bottom bar/tool overlay, studio pages, dialogs, inputs and buttons.
- Only the video preview canvas (`#edStageWrap` / `#edStage` / film) and tiny dark pills (playhead time,
  rail badges) intentionally stay dark — like CapCut/Lightroom, the canvas stays black on purpose.
- Light-legend fixes: global `.btn-ghost` / `.btn-danger` / `.folderPill` / `.togglePill.on` /
  `.edHeadAspectBtn` / `.edOverlayLayerPill` / `.edOverlayDone` / `.edZoomPill` / `.iconBtn` /
  `.edMiniCtrl` / `.edToolBtn` / `.miniIconBtn` overrides so text stays readable on white.
- Nov 2026 readability pass: chat `.msgErr` (dark red) + thought `.secBadge` time counts
  (indigo) legible; own-message `.miniIconBtn` Copy keeps transparent bg (was white-on-white);
  `#wsMobileTabsEl` + active `.togglePill` (Web on / Confirm edits) recolored; YouTube modal
  `.ytRealNote` tip + hardcoded label/title colors fixed; full AI Clipper light set
  (setup cards, prefs/prompt cards, chips, switches, sheets, drawer, editor bar, trim/act
  rows — stage/film/pills-over-media stay dark).
