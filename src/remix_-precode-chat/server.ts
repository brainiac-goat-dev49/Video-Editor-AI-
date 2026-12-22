import http from "node:http";
import fs from "node:fs";
import os from "node:os";
import path from "node:path";
import crypto from "node:crypto";
import { fileURLToPath } from "node:url";
import express, { type Request, type Response } from "express";
import { WebSocketServer, WebSocket } from "ws";
import { Modality, type LiveServerMessage, type Part } from "@google/genai";
import {
  CAPTION_SCHEMA,
  TEXT_FALLBACK_ORDER,
  TEXT_MODELS,
  analyzeImageToPrompt,
  analyzeVoiceForCloning,
  buildCaptionsFromText,
  buildThinkingConfig,
  formatGeminiError,
  generateClipperPlan,
  generateGeminiImage,
  generateGeminiTts,
  getAiClient,
  isGemini4,
  parseDataUrl,
  pickAllowedModel,
  pickVoice,
  refineImagePrompt,
  sanitizeContents,
  transcribeAndTranslateMedia,
  uploadFileToGemini,
  withModelFallback,
  withRetry,
  type ClipperSourceSummary,
} from "./src/server/gemini.ts";
import {
  ARTIFACT_DIR,
  cancelJob,
  confirmJobAction,
  getArtifactFile,
  getJob,
  getJobSnapshot,
  registerArtifactFile,
  startChatJob,
  submitJobUserInput,
  subscribeJob,
} from "./src/server/jobs.ts";
import {
  downloadRemoteMediaToFile,
  downloadYouTubeVideo,
  extractDocumentTextFromBuffer,
  inspectYouTubeVideo,
  scrapeWebUrl,
} from "./src/server/mediaTools.ts";

try {
  const loadEnvFile = (process as unknown as { loadEnvFile?: () => void })
    .loadEnvFile;
  if (typeof loadEnvFile === "function") loadEnvFile();
} catch {
  // .env is optional when environment variables are provided by the host
}

const __filename = fileURLToPath(import.meta.url);
const __dirname = path.dirname(__filename);
const DIST_DIR = path.resolve(__dirname, "dist");
const DIST_INDEX = path.join(DIST_DIR, "index.html");
const PORT = Number(process.env.PORT) || 3000;
const MAX_UPLOAD_BYTES = 250 * 1024 * 1024; // 250 MB binary stream upload for Gemini Files API

function resolveMediaPart(body: {
  fileUri?: unknown;
  mimeType?: unknown;
  dataUrl?: unknown;
}): Part | null {
  if (
    typeof body.fileUri === "string" &&
    body.fileUri.startsWith("https://")
  ) {
    return {
      fileData: {
        fileUri: body.fileUri,
        mimeType:
          typeof body.mimeType === "string" && body.mimeType
            ? body.mimeType
            : "video/mp4",
      },
    };
  }
  if (typeof body.dataUrl === "string") {
    const parsed = parseDataUrl(body.dataUrl);
    if (parsed) {
      return {
        inlineData: {
          mimeType: parsed.mimeType,
          data: parsed.data,
        },
      };
    }
  }
  return null;
}

async function startServer(): Promise<void> {
  const app = express();

  // Raw binary upload to Gemini Files API (must be registered BEFORE express.json)
  app.post("/api/gemini/upload", async (req: Request, res: Response) => {
    const mimeType =
      (typeof req.headers["x-file-mime"] === "string" &&
        req.headers["x-file-mime"].trim()) ||
      (typeof req.headers["content-type"] === "string" &&
        req.headers["content-type"].split(";")[0].trim()) ||
      "application/octet-stream";
    const rawName =
      typeof req.headers["x-file-name"] === "string"
        ? req.headers["x-file-name"]
        : "media";
    let displayName = rawName;
    try {
      displayName = decodeURIComponent(rawName);
    } catch {
      // keep rawName
    }

    const tmpPath = path.join(
      os.tmpdir(),
      `gemini-up-${Date.now()}-${crypto.randomBytes(6).toString("hex")}`
    );

    try {
      let totalBytes = 0;
      await new Promise<void>((resolve, reject) => {
        const ws = fs.createWriteStream(tmpPath);
        let aborted = false;

        req.on("data", (chunk: Buffer) => {
          totalBytes += chunk.length;
          if (totalBytes > MAX_UPLOAD_BYTES) {
            aborted = true;
            ws.destroy();
            reject(
              new Error(
                "File exceeds 250 MB direct Gemini upload limit. A frame/audio summary will be used instead."
              )
            );
          }
        });
        req.on("error", (err) => {
          if (!aborted) {
            ws.destroy();
            reject(err);
          }
        });
        ws.on("error", (err) => {
          if (!aborted) reject(err);
        });
        ws.on("finish", () => {
          if (!aborted) resolve();
        });
        req.pipe(ws);
      });

      if (totalBytes === 0) {
        res.status(400).json({ error: "Empty file upload." });
        return;
      }

      const uploaded = await uploadFileToGemini(tmpPath, mimeType, displayName);
      res.json(uploaded);
    } catch (err) {
      const { status, message } = formatGeminiError(err);
      res.status(status).json({ error: message });
    } finally {
      try {
        if (fs.existsSync(tmpPath)) fs.unlinkSync(tmpPath);
      } catch {
        // ignore temp cleanup errors
      }
    }
  });

  app.use(express.json({ limit: "35mb" }));

  app.get("/api/health", (_req: Request, res: Response) => {
    res.json({ ok: true });
  });

  // Serve generated/downloaded AI images, audio, and video artifacts with HTTP Range support for smooth scrubbing
  app.get("/api/gemini/artifacts/:id", (req: Request, res: Response) => {
    const id = String(req.params.id || "");
    const meta = getArtifactFile(id);
    if (!meta || !fs.existsSync(meta.filePath)) {
      res.status(404).json({ error: "Artifact not found." });
      return;
    }
    const stat = fs.statSync(meta.filePath);
    const total = stat.size;
    const range = req.headers.range;

    res.setHeader("Content-Type", meta.mimeType);
    res.setHeader("Accept-Ranges", "bytes");
    res.setHeader("Cache-Control", "public, max-age=86400");

    if (range && typeof range === "string" && range.startsWith("bytes=")) {
      const [rawStart, rawEnd] = range.replace(/^bytes=/, "").split("-");
      const start = Math.max(0, parseInt(rawStart || "0", 10) || 0);
      const end = rawEnd ? Math.min(total - 1, parseInt(rawEnd, 10)) : total - 1;
      if (start >= total || end < start || Number.isNaN(end)) {
        res.status(416).setHeader("Content-Range", `bytes */${total}`).end();
        return;
      }
      const chunkSize = end - start + 1;
      res.status(206);
      res.setHeader("Content-Range", `bytes ${start}-${end}/${total}`);
      res.setHeader("Content-Length", String(chunkSize));
      fs.createReadStream(meta.filePath, { start, end }).pipe(res);
      return;
    }

    res.setHeader("Content-Length", String(total));
    fs.createReadStream(meta.filePath).pipe(res);
  });

  // Website scraper & media extractor
  app.post("/api/tools/scrape-url", async (req: Request, res: Response) => {
    try {
      const body = (req.body || {}) as { url?: unknown };
      if (typeof body.url !== "string" || !body.url.trim()) {
        res.status(400).json({ error: "Provide a website URL to scrape." });
        return;
      }
      const result = await scrapeWebUrl(body.url);
      res.json(result);
    } catch (err) {
      const msg = err instanceof Error ? err.message : String(err || "Scrape failed");
      res.status(400).json({ error: msg });
    }
  });

  // Download a public remote image/video/audio into project artifacts
  app.post("/api/tools/download-media", async (req: Request, res: Response) => {
    try {
      const body = (req.body || {}) as { url?: unknown; kindHint?: unknown };
      if (typeof body.url !== "string" || !body.url.trim()) {
        res.status(400).json({ error: "Provide a media URL to download." });
        return;
      }
      const dl = await downloadRemoteMediaToFile(
        body.url,
        ARTIFACT_DIR,
        typeof body.kindHint === "string" ? body.kindHint : undefined
      );
      const reg = registerArtifactFile(dl.filePath, dl.mimeType);
      res.json({
        id: reg.id,
        url: reg.url,
        name: dl.name,
        kind: dl.kind,
        mimeType: dl.mimeType,
        size: dl.size,
        duration: dl.probe.duration,
        width: dl.probe.width,
        height: dl.probe.height,
      });
    } catch (err) {
      const msg = err instanceof Error ? err.message : String(err || "Download failed");
      res.status(400).json({ error: msg });
    }
  });

  // Inspect YouTube video metadata + transcript (supports >30min videos)
  app.post("/api/tools/youtube/inspect", async (req: Request, res: Response) => {
    try {
      const body = (req.body || {}) as { url?: unknown };
      if (typeof body.url !== "string" || !body.url.trim()) {
        res.status(400).json({ error: "Provide a YouTube URL." });
        return;
      }
      const info = await inspectYouTubeVideo(body.url);
      res.json(info);
    } catch (err) {
      const msg = err instanceof Error ? err.message : String(err || "YouTube inspect failed");
      res.status(400).json({ error: msg });
    }
  });

  // Download + optional FFmpeg trim/crop YouTube video into workspace artifacts (supports >30min)
  app.post("/api/tools/youtube/download", async (req: Request, res: Response) => {
    try {
      const body = (req.body || {}) as {
        url?: unknown;
        quality?: unknown;
        startSec?: unknown;
        endSec?: unknown;
        cropAspect?: unknown;
      };
      if (typeof body.url !== "string" || !body.url.trim()) {
        res.status(400).json({ error: "Provide a YouTube URL." });
        return;
      }
      const quality =
        body.quality === "720p" ||
        body.quality === "480p" ||
        body.quality === "360p" ||
        body.quality === "audio"
          ? body.quality
          : "480p";
      const cropAspect =
        body.cropAspect === "16:9" ||
        body.cropAspect === "9:16" ||
        body.cropAspect === "1:1" ||
        body.cropAspect === "4:5"
          ? body.cropAspect
          : "none";
      const startSec =
        typeof body.startSec === "number" && Number.isFinite(body.startSec)
          ? body.startSec
          : undefined;
      const endSec =
        typeof body.endSec === "number" && Number.isFinite(body.endSec)
          ? body.endSec
          : undefined;

      const dl = await downloadYouTubeVideo({
        url: body.url,
        destDir: ARTIFACT_DIR,
        quality,
        startSec,
        endSec,
        cropAspect,
      });
      const reg = registerArtifactFile(dl.filePath, dl.mimeType);
      const cleanTitle = dl.title
        .replace(/[^a-z0-9 _-]+/gi, "")
        .trim()
        .slice(0, 48);

      res.json({
        mode: "file",
        id: reg.id,
        url: reg.url,
        videoId: dl.videoId,
        youtubeUrl: `https://www.youtube.com/watch?v=${dl.videoId}`,
        name: `${cleanTitle || `youtube-${dl.videoId}`}.${dl.ext}`,
        title: dl.title,
        channel: dl.channel,
        thumbnail: dl.thumbnail,
        kind: dl.kind,
        mimeType: dl.mimeType,
        size: dl.size,
        fullDurationSec: dl.fullDurationSec,
        clippedDurationSec: dl.clippedDurationSec,
        width: dl.width,
        height: dl.height,
        transcript: dl.transcript,
        fullTranscriptText: dl.fullTranscriptText,
      });
    } catch (err) {
      const msg = err instanceof Error ? err.message : String(err || "YouTube download failed");
      res.status(400).json({ error: msg });
    }
  });

  // Export complete all-in-one single index.html containing BOTH the full standalone browser runtime
  // AND the verbatim /server companion source bundle (server.ts, src/server/*, package.json)
  app.get("/api/export/single-html", (_req: Request, res: Response) => {
    try {
      const htmlPath = path.join(__dirname, "index.html");
      const baseHtml = fs.readFileSync(htmlPath, "utf8");
      const bundleFiles = [
        "server.ts",
        "src/server/gemini.ts",
        "src/server/jobs.ts",
        "src/server/mediaTools.ts",
        "package.json",
      ];
      const filesMap: Record<string, string> = {};
      for (const rel of bundleFiles) {
        const fp = path.join(__dirname, rel);
        if (fs.existsSync(fp)) {
          filesMap[rel] = fs.readFileSync(fp, "utf8");
        }
      }
      const safeJson = JSON.stringify({
        exportedAt: new Date().toISOString(),
        files: filesMap,
      }).replace(/<\/script/gi, "<\\/script");
      const injected = baseHtml.replace(
        /<\/body>/i,
        `<script type="application/json" id="embeddedServerBundle">${safeJson}</script>\n</body>`
      );
      res.setHeader("Content-Type", "text/html; charset=utf-8");
      res.setHeader(
        "Content-Disposition",
        'attachment; filename="ai-video-studio-all-in-one.html"'
      );
      res.send(injected);
    } catch (err) {
      const msg = err instanceof Error ? err.message : String(err || "Export failed");
      res.status(500).json({ error: msg });
    }
  });

  // Extract readable text from Office docs (.docx, .pptx, .xlsx) and text files
  app.post("/api/tools/extract-doc", async (req: Request, res: Response) => {
    try {
      const body = (req.body || {}) as {
        fileName?: unknown;
        mimeType?: unknown;
        base64?: unknown;
      };
      if (typeof body.base64 !== "string" || !body.base64) {
        res.status(400).json({ error: "Missing document payload." });
        return;
      }
      const buf = Buffer.from(body.base64, "base64");
      const out = await extractDocumentTextFromBuffer(
        buf,
        typeof body.fileName === "string" ? body.fileName : "document.txt",
        typeof body.mimeType === "string" ? body.mimeType : "text/plain"
      );
      res.json(out);
    } catch (err) {
      const msg = err instanceof Error ? err.message : String(err || "Document extraction failed");
      res.status(400).json({ error: msg });
    }
  });

  // Start a persistent background AI streaming job (survives page refresh!)
  app.post("/api/gemini/jobs", (req: Request, res: Response) => {
    try {
      const body = (req.body || {}) as Record<string, unknown>;
      const contents = sanitizeContents(body.contents);
      if (contents.length === 0) {
        res.status(400).json({ error: "Missing chat contents." });
        return;
      }
      const job = startChatJob({
        projectId: typeof body.projectId === "string" ? body.projectId : "",
        messageId: typeof body.messageId === "string" ? body.messageId : "",
        model: body.model,
        imageModel: body.imageModel,
        ttsModel: body.ttsModel,
        voice: body.voice,
        contents: body.contents,
        systemInstruction: body.systemInstruction,
        maxOutputTokens: body.maxOutputTokens,
        temperature: body.temperature,
        webSearch: body.webSearch,
        timelineState: body.timelineState,
        mediaCatalog: body.mediaCatalog,
        clonedVoices: body.clonedVoices,
        confirmManual: Boolean(body.confirmManual),
      });
      res.status(201).json({ jobId: job.id, snapshot: getJobSnapshot(job) });
    } catch (err) {
      const { status, message } = formatGeminiError(err);
      res.status(status).json({ error: message });
    }
  });

  // Get job JSON snapshot
  app.get("/api/gemini/jobs/:jobId", (req: Request, res: Response) => {
    const job = getJob(String(req.params.jobId || ""));
    if (!job) {
      res.status(404).json({ error: "Job not found." });
      return;
    }
    res.json(getJobSnapshot(job));
  });

  // Cancel a running job
  app.post("/api/gemini/jobs/:jobId/cancel", (req: Request, res: Response) => {
    const ok = cancelJob(String(req.params.jobId || ""));
    res.json({ ok });
  });

  // Approve or skip a pending manual confirmation batch on a running job
  app.post("/api/gemini/jobs/:jobId/confirm", (req: Request, res: Response) => {
    const body = (req.body || {}) as { batchId?: unknown; approved?: unknown };
    const ok = confirmJobAction(
      String(req.params.jobId || ""),
      String(body.batchId || ""),
      Boolean(body.approved)
    );
    res.json({ ok });
  });

  // Submit answers (or skip) for an interactive AI poll / input form on a running job
  app.post("/api/gemini/jobs/:jobId/respond", (req: Request, res: Response) => {
    const body = (req.body || {}) as {
      promptId?: unknown;
      answers?: unknown;
      skipped?: unknown;
    };
    const answers =
      body.answers && typeof body.answers === "object"
        ? (body.answers as Record<string, unknown>)
        : {};
    const ok = submitJobUserInput(
      String(req.params.jobId || ""),
      String(body.promptId || ""),
      answers,
      Boolean(body.skipped)
    );
    res.json({ ok });
  });

  // AI Clipper multimodal highlight, mask, transition, effect & speed-ramp planner
  app.post("/api/gemini/clipper", async (req: Request, res: Response) => {
    try {
      const body = (req.body || {}) as Record<string, unknown>;
      const rawSources = Array.isArray(body.sources)
        ? (body.sources as Array<Record<string, unknown>>)
        : [];
      const sources: ClipperSourceSummary[] = rawSources.map((s, idx) => ({
        index: Number.isFinite(Number(s.index)) ? Number(s.index) : idx,
        name: String(s.name || `Source ${idx + 1}`),
        kind: s.kind === "image" ? "image" : "video",
        durationSec: Math.max(1, Number(s.durationSec ?? s.duration) || 5),
        width: Number(s.width) || undefined,
        height: Number(s.height) || undefined,
        youtubeUrl: typeof s.youtubeUrl === "string" && s.youtubeUrl ? s.youtubeUrl : undefined,
      }));

      const rawKeyframes = Array.isArray(body.keyframes)
        ? (body.keyframes as Array<Record<string, unknown>>)
        : [];
      const keyframes = rawKeyframes
        .filter((k) => typeof k.dataUrl === "string" && k.dataUrl.startsWith("data:"))
        .map((k) => ({
          sourceIndex: Number(k.sourceIndex) || 0,
          timeSec: Number(k.timeSec) || 0,
          dataUrl: String(k.dataUrl),
        }));

      rawSources.forEach((s, idx) => {
        if (typeof s.frameDataUrl === "string" && s.frameDataUrl.startsWith("data:image/")) {
          keyframes.push({
            sourceIndex: Number.isFinite(Number(s.index)) ? Number(s.index) : idx,
            timeSec: Math.max(0, (Number(s.durationSec ?? s.duration) || 4) / 2),
            dataUrl: s.frameDataUrl,
          });
        }
      });

      const featArr = Array.isArray(body.features)
        ? (body.features as unknown[]).map((x) => String(x).toLowerCase())
        : null;
      const f =
        !featArr && body.features && typeof body.features === "object"
          ? (body.features as Record<string, unknown>)
          : {};

      const plan = await generateClipperPlan({
        model: body.model,
        sources,
        keyframes,
        audioName:
          typeof (body.audioName ?? body.musicName) === "string"
            ? String(body.audioName ?? body.musicName)
            : undefined,
        audioDurationSec: Number(body.audioDurationSec ?? body.musicDuration) || undefined,
        preset: String(body.preset || body.stylePreset || "customize"),
        durationTarget: String(body.durationTarget || body.durationPref || "Auto"),
        editStyle: String(body.editStyle || "Chronological"),
        aspect: String(body.aspect || "Auto"),
        autoArrange: body.autoArrange !== false,
        prompt: String(body.prompt || ""),
        features: featArr
          ? {
              masks: featArr.includes("masks"),
              transitions: featArr.includes("transitions"),
              effects: featArr.includes("effects"),
              speedRamps: featArr.includes("speeds") || featArr.includes("speedramps"),
              beatSync: featArr.includes("beatsync"),
            }
          : {
              masks: f.masks !== false,
              transitions: f.transitions !== false,
              effects: f.effects !== false,
              speedRamps: f.speedRamps !== false && f.speeds !== false,
              beatSync: f.beatSync !== false && f.beatsync !== false,
            },
      });
      res.json(plan);
    } catch (err) {
      const { status, message } = formatGeminiError(err);
      res.status(status).json({ error: message });
    }
  });

  // Resumable SSE stream for a background job (survives refresh & reconnects seamlessly)
  app.get("/api/gemini/jobs/:jobId/stream", (req: Request, res: Response) => {
    const job = getJob(String(req.params.jobId || ""));
    if (!job) {
      res.status(404).json({ error: "Job not found." });
      return;
    }

    res.writeHead(200, {
      "Content-Type": "text/event-stream; charset=utf-8",
      "Cache-Control": "no-cache, no-transform",
      Connection: "keep-alive",
      "X-Accel-Buffering": "no",
    });
    res.flushHeaders?.();

    const snap = getJobSnapshot(job);
    const snapSeq = snap.nextSeq;
    res.write(
      `data: ${JSON.stringify({ type: "snapshot", snapshot: snap })}\n\n`
    );

    if (job.status !== "running") {
      res.end();
      return;
    }

    let closed = false;
    const heartbeat = setInterval(() => {
      if (!closed && !res.writableEnded) {
        res.write(": ping\n\n");
      }
    }, 15_000);

    const unsubscribe = subscribeJob(job.id, (ev) => {
      if (closed || res.writableEnded) return;
      if (ev.seq < snapSeq) return;
      res.write(
        `data: ${JSON.stringify({ type: ev.type, seq: ev.seq, ...ev.data })}\n\n`
      );
      if (ev.type === "done" || ev.type === "error") {
        closed = true;
        clearInterval(heartbeat);
        unsubscribe();
        res.end();
      }
    });

    res.on("close", () => {
      closed = true;
      clearInterval(heartbeat);
      unsubscribe();
    });
  });

  // Direct Streaming Multimodal Chat + Real Thinking (legacy/direct SSE endpoint)
  app.post("/api/gemini/chat", async (req: Request, res: Response) => {
    let headersSent = false;
    let clientClosed = false;
    res.on("close", () => {
      if (!res.writableEnded) clientClosed = true;
    });

    try {
      const body = (req.body || {}) as {
        model?: unknown;
        contents?: unknown;
        systemInstruction?: unknown;
        maxOutputTokens?: unknown;
        temperature?: unknown;
        webSearch?: unknown;
      };

      const model = pickAllowedModel(
        body.model,
        TEXT_MODELS,
        "gemini-4-hydrogen"
      );
      const contents = sanitizeContents(body.contents);
      if (contents.length === 0) {
        res.status(400).json({ error: "Missing chat contents." });
        return;
      }

      const ai = getAiClient();
      const config: Record<string, unknown> = {
        thinkingConfig: buildThinkingConfig(model),
      };

      if (
        typeof body.systemInstruction === "string" &&
        body.systemInstruction.trim()
      ) {
        config.systemInstruction = body.systemInstruction.trim();
      }

      if (!isGemini4(model)) {
        const maxTok = Number(body.maxOutputTokens);
        if (Number.isFinite(maxTok) && maxTok >= 64) {
          config.maxOutputTokens = Math.min(8192, Math.round(maxTok));
        }
        const temp = Number(body.temperature);
        if (Number.isFinite(temp) && temp >= 0 && temp <= 2) {
          config.temperature = temp;
        }
      }

      if (body.webSearch) {
        config.tools = [{ googleSearch: {} }];
      }

      const { result: stream } = await withModelFallback(
        model,
        TEXT_FALLBACK_ORDER,
        (activeModel) => {
          const activeConfig: Record<string, unknown> = { ...config };
          if (activeModel !== model) {
            activeConfig.thinkingConfig = buildThinkingConfig(activeModel);
          }
          return withRetry(() =>
            ai.models.generateContentStream({
              model: activeModel,
              contents,
              config: activeConfig,
            })
          );
        }
      );

      res.writeHead(200, {
        "Content-Type": "text/event-stream; charset=utf-8",
        "Cache-Control": "no-cache, no-transform",
        Connection: "keep-alive",
      });
      res.flushHeaders?.();
      headersSent = true;

      let fullText = "";
      const sources: Array<{ title: string; url: string }> = [];
      const seenUrls = new Set<string>();
      const querySet = new Set<string>();

      for await (const chunk of stream) {
        if (clientClosed) break;
        const parts = chunk.candidates?.[0]?.content?.parts || [];
        for (const rawPart of parts) {
          const part = rawPart as Part & { thought?: boolean };
          if (part.thought && typeof part.text === "string" && part.text) {
            res.write(
              `data: ${JSON.stringify({ type: "thought", text: part.text })}\n\n`
            );
          } else if (
            !part.thought &&
            typeof part.text === "string" &&
            part.text
          ) {
            fullText += part.text;
            res.write(
              `data: ${JSON.stringify({ type: "chunk", text: part.text })}\n\n`
            );
          }
        }

        const gm = chunk.candidates?.[0]?.groundingMetadata;
        if (gm?.webSearchQueries) {
          for (const q of gm.webSearchQueries) {
            if (typeof q === "string" && q.trim()) querySet.add(q.trim());
          }
        }
        if (gm?.groundingChunks) {
          for (const ch of gm.groundingChunks) {
            const w = ch?.web;
            if (w?.uri && !seenUrls.has(w.uri)) {
              seenUrls.add(w.uri);
              sources.push({
                title: w.title || w.uri,
                url: w.uri,
              });
            }
          }
        }
      }

      if (!clientClosed) {
        if (!fullText.trim()) {
          res.write(
            `data: ${JSON.stringify({
              type: "error",
              error: "Gemini returned an empty response.",
            })}\n\n`
          );
        } else {
          res.write(
            `data: ${JSON.stringify({
              type: "done",
              sources,
              queries: Array.from(querySet),
            })}\n\n`
          );
        }
        res.end();
      }
    } catch (err) {
      const { status, message } = formatGeminiError(err);
      if (!headersSent) {
        res.status(status).json({ error: message });
      } else if (!clientClosed) {
        res.write(
          `data: ${JSON.stringify({ type: "error", error: message })}\n\n`
        );
        res.end();
      }
    }
  });

  // Image Generation & Reference Image Editing
  app.post("/api/gemini/image", async (req: Request, res: Response) => {
    try {
      const body = (req.body || {}) as {
        model?: unknown;
        prompt?: unknown;
        refDataUrl?: unknown;
        aspect?: unknown;
        webSearch?: unknown;
      };
      const result = await generateGeminiImage({
        model: body.model,
        prompt:
          typeof body.prompt === "string" && body.prompt.trim()
            ? body.prompt.trim()
            : "Cinematic b-roll frame",
        refDataUrl:
          typeof body.refDataUrl === "string" ? body.refDataUrl : null,
        aspect: typeof body.aspect === "string" ? body.aspect : "16:9",
        webSearch: Boolean(body.webSearch),
      });
      res.json({ dataUrl: result.dataUrl });
    } catch (err) {
      const { status, message } = formatGeminiError(err);
      res.status(status).json({ error: message });
    }
  });

  // Deep forensic Image-to-Prompt analysis (takes full high-thinking pass over every detail)
  app.post(
    "/api/gemini/image-to-prompt",
    async (req: Request, res: Response) => {
      try {
        const body = (req.body || {}) as {
          imageDataUrl?: unknown;
          focusNotes?: unknown;
          model?: unknown;
        };
        if (typeof body.imageDataUrl !== "string" || !body.imageDataUrl) {
          res.status(400).json({ error: "Upload an image to analyze." });
          return;
        }
        const result = await analyzeImageToPrompt({
          imageDataUrl: body.imageDataUrl,
          focusNotes:
            typeof body.focusNotes === "string" ? body.focusNotes : undefined,
          model: body.model,
        });
        res.json(result);
      } catch (err) {
        const { status, message } = formatGeminiError(err);
        res.status(status).json({ error: message });
      }
    }
  );

  // Deep Image Prompt Refinement & Batch Variation Planner
  app.post(
    "/api/gemini/refine-prompt",
    async (req: Request, res: Response) => {
      try {
        const body = (req.body || {}) as {
          prompt?: unknown;
          refDataUrl?: unknown;
          config?: unknown;
          batchCount?: unknown;
          model?: unknown;
        };
        const rawPrompt = typeof body.prompt === "string" ? body.prompt.trim() : "";
        if (!rawPrompt && typeof body.refDataUrl !== "string") {
          res
            .status(400)
            .json({ error: "Enter a prompt or upload a reference image first." });
          return;
        }
        const result = await refineImagePrompt({
          prompt: rawPrompt || "Elevate and restyle the attached reference image",
          refDataUrl:
            typeof body.refDataUrl === "string" ? body.refDataUrl : null,
          config:
            body.config && typeof body.config === "object"
              ? (body.config as Record<string, string>)
              : undefined,
          batchCount: Number(body.batchCount) || 3,
          model: body.model,
        });
        res.json(result);
      } catch (err) {
        const { status, message } = formatGeminiError(err);
        res.status(status).json({ error: message });
      }
    }
  );

  // Voiceover / Multilingual TTS Generation (supports prebuilt + cloned voice style)
  app.post("/api/gemini/tts", async (req: Request, res: Response) => {
    try {
      const body = (req.body || {}) as {
        model?: unknown;
        text?: unknown;
        voice?: unknown;
        style?: unknown;
        language?: unknown;
      };
      const result = await generateGeminiTts({
        model: body.model,
        text: typeof body.text === "string" ? body.text : "",
        voice: body.voice,
        style: typeof body.style === "string" ? body.style : undefined,
        language: typeof body.language === "string" ? body.language : undefined,
      });
      res.json({
        dataUrl: result.dataUrl,
        duration: result.duration,
        voice: result.voice,
      });
    } catch (err) {
      const { status, message } = formatGeminiError(err);
      res.status(status).json({ error: message });
    }
  });

  // Voice Cloning (analyzes reference audio/video sample + optional immediate synthesis)
  app.post("/api/gemini/voice-clone", async (req: Request, res: Response) => {
    try {
      const body = (req.body || {}) as {
        fileUri?: unknown;
        mimeType?: unknown;
        dataUrl?: unknown;
        name?: unknown;
        speakText?: unknown;
        language?: unknown;
      };
      const mediaPart = resolveMediaPart(body);
      if (!mediaPart) {
        res
          .status(400)
          .json({ error: "Provide an audio or video sample to clone from." });
        return;
      }

      const profile = await analyzeVoiceForCloning({
        mediaPart,
        name: typeof body.name === "string" ? body.name : undefined,
      });

      let audio: { dataUrl: string; duration: number; voice: string } | null =
        null;
      if (typeof body.speakText === "string" && body.speakText.trim()) {
        const tts = await generateGeminiTts({
          model: "gemini-3.8-flash-tts",
          text: body.speakText.trim(),
          voice: profile.closestBaseVoice,
          style: profile.voicePersonaStyle,
          language:
            typeof body.language === "string" && body.language.trim()
              ? body.language.trim()
              : profile.detectedLanguage,
        });
        audio = {
          dataUrl: tts.dataUrl,
          duration: tts.duration,
          voice: profile.name,
        };
      }

      res.json({ profile, audio });
    } catch (err) {
      const { status, message } = formatGeminiError(err);
      res.status(status).json({ error: message });
    }
  });

  // Multilingual Media Transcription & Timed Subtitles (gemini-3.5-transcribe + alignment)
  app.post("/api/gemini/transcribe", async (req: Request, res: Response) => {
    try {
      const body = (req.body || {}) as {
        fileUri?: unknown;
        mimeType?: unknown;
        dataUrl?: unknown;
        targetLanguage?: unknown;
        totalDur?: unknown;
      };
      const mediaPart = resolveMediaPart(body);
      if (!mediaPart) {
        res
          .status(400)
          .json({ error: "Provide an audio or video clip to transcribe." });
        return;
      }
      const result = await transcribeAndTranslateMedia({
        mediaPart,
        targetLanguage:
          typeof body.targetLanguage === "string"
            ? body.targetLanguage
            : undefined,
        totalDur: Number(body.totalDur) || undefined,
      });
      res.json(result);
    } catch (err) {
      const { status, message } = formatGeminiError(err);
      res.status(status).json({ error: message });
    }
  });

  // Structured JSON Auto-Captions (topic-based)
  app.post("/api/gemini/captions", async (req: Request, res: Response) => {
    try {
      const body = (req.body || {}) as {
        model?: unknown;
        brief?: unknown;
        totalDur?: unknown;
        language?: unknown;
      };

      const model = pickAllowedModel(
        body.model,
        TEXT_MODELS,
        "gemini-4-hydrogen"
      );
      const brief =
        typeof body.brief === "string" && body.brief.trim()
          ? body.brief.trim()
          : "Product showcase video";
      const dur = Math.max(4, Math.round(Number(body.totalDur) || 10));
      const langNote =
        typeof body.language === "string" &&
        body.language.trim() &&
        !/auto|original/i.test(body.language)
          ? ` Write all captions in ${body.language.trim()}.`
          : "";

      const ai = getAiClient();
      const prompt = `Create concise, punchy video captions/subtitles for a ${dur}s video about: "${brief}". Cover 0s to ${dur}s sequentially with 1.5s-3.5s segments of 3-7 words each.${langNote}`;

      const { result: response } = await withModelFallback(
        model,
        TEXT_FALLBACK_ORDER,
        (activeModel) =>
          withRetry(() =>
            ai.models.generateContent({
              model: activeModel,
              contents: prompt,
              config: {
                responseMimeType: "application/json",
                responseSchema: CAPTION_SCHEMA,
              },
            })
          )
      );

      const raw = (response.text ?? "[]")
        .trim()
        .replace(/^```json\s*/i, "")
        .replace(/```$/, "")
        .trim();
      const segments = JSON.parse(raw);
      if (!Array.isArray(segments) || segments.length === 0) {
        res.status(502).json({ error: "No captions generated." });
        return;
      }

      res.json({ segments });
    } catch (err) {
      const { status, message } = formatGeminiError(err);
      res.status(status).json({ error: message });
    }
  });

  // Turn any imported text/script/file into timed, styled, multilingual caption lines
  app.post(
    "/api/gemini/captions-from-text",
    async (req: Request, res: Response) => {
      try {
        const body = (req.body || {}) as {
          text?: unknown;
          targetLanguage?: unknown;
          totalDur?: unknown;
          instruction?: unknown;
          model?: unknown;
        };
        if (typeof body.text !== "string" || !body.text.trim()) {
          res.status(400).json({ error: "Enter or import text first." });
          return;
        }
        const result = await buildCaptionsFromText({
          text: body.text,
          targetLanguage:
            typeof body.targetLanguage === "string"
              ? body.targetLanguage
              : undefined,
          totalDur: Number(body.totalDur) || undefined,
          instruction:
            typeof body.instruction === "string" ? body.instruction : undefined,
          model: body.model,
        });
        res.json(result);
      } catch (err) {
        const { status, message } = formatGeminiError(err);
        res.status(status).json({ error: message });
      }
    }
  );

  // Frontend middleware / static serving
  const useViteDev =
    process.env.NODE_ENV === "development" || !fs.existsSync(DIST_INDEX);
  if (useViteDev) {
    const { createServer: createViteServer } = await import("vite");
    const vite = await createViteServer({
      server: { middlewareMode: true },
      appType: "spa",
    });
    app.use(vite.middlewares);
  } else {
    app.use(express.static(DIST_DIR));
    app.get("/{*splat}", (_req: Request, res: Response) => {
      res.sendFile(DIST_INDEX);
    });
  }

  const httpServer = http.createServer(app);

  // Server-side Gemini Live API WebSocket Bridge (/api/gemini/live)
  const wss = new WebSocketServer({ noServer: true });
  httpServer.on("upgrade", (req, socket, head) => {
    const reqUrl = req.url || "";
    if (!reqUrl.startsWith("/api/gemini/live")) {
      return;
    }
    wss.handleUpgrade(req, socket, head, (clientWs) => {
      wss.emit("connection", clientWs, req);
    });
  });

  wss.on(
    "connection",
    async (clientWs: WebSocket, req: http.IncomingMessage) => {
      let liveSession: {
        sendRealtimeInput: (input: {
          audio?: { data: string; mimeType: string };
          video?: { data: string; mimeType: string };
          text?: string;
        }) => void;
        close: () => void;
      } | null = null;

      try {
        const url = new URL(req.url || "/api/gemini/live", "http://localhost");
        const voice = pickVoice(url.searchParams.get("voice"));
        const systemInstruction =
          url.searchParams.get("system") ||
          "You are an expert AI video-editing director and copilot.";

        const ai = getAiClient();
        liveSession = await ai.live.connect({
          model: "gemini-3.8-live",
          config: {
            responseModalities: [Modality.AUDIO],
            speechConfig: {
              voiceConfig: { prebuiltVoiceConfig: { voiceName: voice } },
            },
            inputAudioTranscription: {},
            outputAudioTranscription: {},
            systemInstruction,
          },
          callbacks: {
            onmessage: (message: LiveServerMessage) => {
              if (clientWs.readyState !== WebSocket.OPEN) return;
              const sc = message.serverContent;
              if (sc?.inputTranscription?.text) {
                clientWs.send(
                  JSON.stringify({
                    inputTranscript: sc.inputTranscription.text,
                  })
                );
              }
              if (sc?.outputTranscription?.text) {
                clientWs.send(
                  JSON.stringify({
                    outputTranscript: sc.outputTranscription.text,
                  })
                );
              }
              for (const part of sc?.modelTurn?.parts ?? []) {
                if (part.inlineData?.data) {
                  clientWs.send(
                    JSON.stringify({ audio: part.inlineData.data })
                  );
                }
              }
              if (sc?.interrupted) {
                clientWs.send(JSON.stringify({ interrupted: true }));
              }
            },
            onerror: (err: unknown) => {
              if (clientWs.readyState === WebSocket.OPEN) {
                const { message } = formatGeminiError(err);
                clientWs.send(JSON.stringify({ error: message }));
              }
            },
            onclose: () => {
              if (clientWs.readyState === WebSocket.OPEN) {
                clientWs.close();
              }
            },
          },
        });

        if (clientWs.readyState === WebSocket.OPEN) {
          clientWs.send(JSON.stringify({ ready: true }));
        }
      } catch (err) {
        if (clientWs.readyState === WebSocket.OPEN) {
          const { message } = formatGeminiError(err);
          clientWs.send(JSON.stringify({ error: message }));
          clientWs.close();
        }
        return;
      }

      clientWs.on("message", (rawData) => {
        if (!liveSession) return;
        try {
          const payload = JSON.parse(rawData.toString()) as {
            audio?: string;
            video?: string;
            text?: string;
          };
          if (typeof payload.audio === "string" && payload.audio) {
            liveSession.sendRealtimeInput({
              audio: { data: payload.audio, mimeType: "audio/pcm;rate=16000" },
            });
          }
          if (typeof payload.video === "string" && payload.video) {
            liveSession.sendRealtimeInput({
              video: { data: payload.video, mimeType: "image/jpeg" },
            });
          }
          if (typeof payload.text === "string" && payload.text) {
            liveSession.sendRealtimeInput({ text: payload.text });
          }
        } catch {
          // Ignore malformed websocket frames
        }
      });

      clientWs.on("close", () => {
        if (liveSession) {
          try {
            liveSession.close();
          } catch {
            // Ignore close errors
          }
          liveSession = null;
        }
      });
    }
  );

  httpServer.listen(PORT, "0.0.0.0", () => {
    console.log(`Server listening on http://0.0.0.0:${PORT}`);
  });
}

startServer().catch((err) => {
  console.error("Failed to start server:", err);
  process.exit(1);
});
