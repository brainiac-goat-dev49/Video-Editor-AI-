import fs from "node:fs";
import path from "node:path";
import crypto from "node:crypto";
import { fileURLToPath } from "node:url";
import type { Content, Part } from "@google/genai";
import {
  EDITOR_TOOL_DECLARATIONS,
  IMAGE_MODELS,
  TEXT_FALLBACK_ORDER,
  TEXT_MODELS,
  TTS_MODELS,
  analyzeVoiceForCloning,
  buildCaptionsFromText,
  buildModelChain,
  buildThinkingConfig,
  formatGeminiError,
  generateGeminiImage,
  generateGeminiTts,
  getAiClient,
  isGemini4,
  isModelFallbackError,
  pickAllowedModel,
  pickVoice,
  runGroundedWebSearch,
  sanitizeContents,
  transcribeAndTranslateMedia,
  withRetry,
  type ClonedVoiceProfile,
} from "./gemini.ts";
import {
  downloadRemoteMediaToFile,
  downloadYouTubeVideo,
  inspectYouTubeVideo,
  scrapeWebUrl,
} from "./mediaTools.ts";

const __filename = fileURLToPath(import.meta.url);
const __dirname = path.dirname(__filename);
const ROOT_DIR = path.resolve(__dirname, "../..");
export const ARTIFACT_DIR = path.join(ROOT_DIR, ".ai_artifacts");
const JOBS_FILE = path.join(ROOT_DIR, ".ai_jobs_store.json");

try {
  fs.mkdirSync(ARTIFACT_DIR, { recursive: true });
} catch {
  // Ignore if already exists
}

export interface JobToolTrace {
  id: string;
  name: string;
  label: string;
  status: "running" | "done" | "error";
  detail?: string;
}

export interface JobArtifact {
  id: string;
  kind: "image" | "audio" | "video";
  name: string;
  mimeType: string;
  url: string;
  duration?: number;
  width?: number;
  height?: number;
  thumbnail?: string;
  youtubeId?: string;
  voice?: string;
  addToTimeline?: boolean;
  replaceClipId?: string;
  track?: string;
  start?: number;
  dur?: number;
  text?: string;
}

export interface JobTimelineOpBatch {
  id: string;
  summary: string;
  ops: Array<Record<string, unknown>>;
}

export interface JobPendingConfirm {
  batchId: string;
  toolName: string;
  summary: string;
  ops: Array<Record<string, unknown>>;
}

export interface JobPromptQuestion {
  id: string;
  question: string;
  type: "single" | "multi" | "text";
  options?: string[];
  allowCustom?: boolean;
  placeholder?: string;
}

export interface JobPendingPrompt {
  promptId: string;
  title: string;
  subtitle?: string;
  questions: JobPromptQuestion[];
}

export interface JobEvent {
  seq: number;
  type:
    | "thought"
    | "chunk"
    | "tool"
    | "artifact"
    | "timeline_ops"
    | "confirm_required"
    | "confirm_resolved"
    | "prompt_required"
    | "prompt_resolved"
    | "voice_profile"
    | "sources"
    | "done"
    | "error";
  data: Record<string, unknown>;
}

export interface MediaCatalogEntry {
  id: string;
  name: string;
  kind: string;
  dur?: number;
  mimeType?: string;
  fileUri?: string;
  inlineData?: { mimeType: string; data: string };
}

export interface JobRecord {
  id: string;
  projectId: string;
  messageId: string;
  model: string;
  status: "running" | "done" | "error" | "cancelled";
  startedAt: number;
  finishedAt?: number;
  thoughtText: string;
  text: string;
  tools: JobToolTrace[];
  artifacts: JobArtifact[];
  timelineOps: JobTimelineOpBatch[];
  pendingConfirm?: JobPendingConfirm | null;
  pendingPrompt?: JobPendingPrompt | null;
  voiceProfiles: ClonedVoiceProfile[];
  sources: Array<{ title: string; url: string }>;
  queries: string[];
  error?: string;
  events: JobEvent[];
}

export interface StartJobInput {
  projectId?: string;
  messageId?: string;
  model?: unknown;
  imageModel?: unknown;
  ttsModel?: unknown;
  voice?: unknown;
  contents?: unknown;
  systemInstruction?: unknown;
  maxOutputTokens?: unknown;
  temperature?: unknown;
  webSearch?: unknown;
  confirmManual?: unknown;
  timelineState?: unknown;
  mediaCatalog?: unknown;
  clonedVoices?: unknown;
}

const jobs = new Map<string, JobRecord>();
const listeners = new Map<string, Set<(ev: JobEvent) => void>>();
const cancelledJobs = new Set<string>();
const confirmResolvers = new Map<string, (approved: boolean) => void>();
const promptResolvers = new Map<
  string,
  (result: { skipped: boolean; answers: Record<string, unknown> }) => void
>();
const artifactMeta = new Map<string, { filePath: string; mimeType: string }>();

let saveTimer: ReturnType<typeof setTimeout> | null = null;

function loadPersistedJobs(): void {
  try {
    if (!fs.existsSync(JOBS_FILE)) return;
    const raw = fs.readFileSync(JOBS_FILE, "utf8");
    const parsed = JSON.parse(raw) as {
      jobs?: JobRecord[];
      artifacts?: Array<{ id: string; filePath: string; mimeType: string }>;
    };
    if (Array.isArray(parsed.artifacts)) {
      for (const a of parsed.artifacts) {
        if (a?.id && a?.filePath && fs.existsSync(a.filePath)) {
          artifactMeta.set(a.id, {
            filePath: a.filePath,
            mimeType: a.mimeType || "application/octet-stream",
          });
        }
      }
    }
    if (Array.isArray(parsed.jobs)) {
      for (const j of parsed.jobs) {
        if (!j?.id) continue;
        // If server restarted mid-run, mark stale running jobs cleanly as interrupted
        if (j.status === "running") {
          j.status = j.text.trim() ? "done" : "error";
          if (j.status === "error") {
            j.error = "Server restarted while this response was generating.";
          }
          j.finishedAt = j.finishedAt || Date.now();
        }
        jobs.set(j.id, j);
      }
    }
  } catch {
    // Start fresh if store is unreadable
  }
}

function flushJobsToDisk(): void {
  try {
    const recentJobs = Array.from(jobs.values())
      .sort((a, b) => b.startedAt - a.startedAt)
      .slice(0, 60);
    // Keep snapshots compact by omitting raw per-token event arrays once finished
    const serializableJobs = recentJobs.map((j) => ({
      ...j,
      events: j.status === "running" ? j.events.slice(-200) : [],
    }));
    const serializableArtifacts = Array.from(artifactMeta.entries())
      .slice(-120)
      .map(([id, meta]) => ({ id, ...meta }));
    fs.writeFileSync(
      JOBS_FILE,
      JSON.stringify({
        jobs: serializableJobs,
        artifacts: serializableArtifacts,
      }),
      "utf8"
    );
  } catch {
    // Ignore disk persistence errors
  }
}

function schedulePersist(immediate = false): void {
  if (immediate) {
    if (saveTimer) {
      clearTimeout(saveTimer);
      saveTimer = null;
    }
    flushJobsToDisk();
    return;
  }
  if (saveTimer) return;
  saveTimer = setTimeout(() => {
    saveTimer = null;
    flushJobsToDisk();
  }, 600);
}

loadPersistedJobs();

export function saveArtifactBuffer(
  buf: Buffer,
  mimeType: string,
  ext: string
): { id: string; url: string } {
  const id = `art_${Date.now().toString(36)}_${crypto.randomBytes(4).toString("hex")}`;
  const safeExt = ext.replace(/[^a-z0-9]/gi, "") || "bin";
  const filePath = path.join(ARTIFACT_DIR, `${id}.${safeExt}`);
  fs.writeFileSync(filePath, buf);
  artifactMeta.set(id, { filePath, mimeType });
  schedulePersist();
  return { id, url: `/api/gemini/artifacts/${id}` };
}

export function registerArtifactFile(
  filePath: string,
  mimeType: string
): { id: string; url: string } {
  const id = `art_${Date.now().toString(36)}_${crypto.randomBytes(4).toString("hex")}`;
  artifactMeta.set(id, { filePath, mimeType });
  schedulePersist();
  return { id, url: `/api/gemini/artifacts/${id}` };
}

export function getArtifactFile(
  id: string
): { filePath: string; mimeType: string } | null {
  const safeId = id.replace(/[^a-zA-Z0-9_-]/g, "");
  const meta = artifactMeta.get(safeId);
  if (meta && fs.existsSync(meta.filePath)) return meta;
  // Fallback scan by filename prefix in ARTIFACT_DIR
  try {
    const files = fs.readdirSync(ARTIFACT_DIR);
    const match = files.find((f) => f.startsWith(`${safeId}.`));
    if (match) {
      const fp = path.join(ARTIFACT_DIR, match);
      const ext = path.extname(match).toLowerCase();
      const mimeType =
        ext === ".png"
          ? "image/png"
          : ext === ".jpg" || ext === ".jpeg"
            ? "image/jpeg"
            : ext === ".webp"
              ? "image/webp"
              : ext === ".gif"
                ? "image/gif"
                : ext === ".wav"
                  ? "audio/wav"
                  : ext === ".mp3"
                    ? "audio/mpeg"
                    : ext === ".m4a"
                      ? "audio/mp4"
                      : ext === ".ogg"
                        ? "audio/ogg"
                        : ext === ".mp4"
                          ? "video/mp4"
                          : ext === ".webm"
                            ? "video/webm"
                            : ext === ".mov"
                              ? "video/quicktime"
                              : "application/octet-stream";
      artifactMeta.set(safeId, { filePath: fp, mimeType });
      return { filePath: fp, mimeType };
    }
  } catch {
    // ignore
  }
  return null;
}

function emitEvent(
  job: JobRecord,
  type: JobEvent["type"],
  data: Record<string, unknown>
): void {
  const ev: JobEvent = {
    seq: job.events.length,
    type,
    data,
  };
  job.events.push(ev);
  const subs = listeners.get(job.id);
  if (subs) {
    for (const fn of subs) {
      try {
        fn(ev);
      } catch {
        // Ignore subscriber write errors
      }
    }
  }
  schedulePersist(type === "done" || type === "error" || type === "timeline_ops" || type === "artifact");
}

export function getJob(jobId: string): JobRecord | null {
  return jobs.get(jobId) || null;
}

export function getJobSnapshot(job: JobRecord) {
  return {
    id: job.id,
    projectId: job.projectId,
    messageId: job.messageId,
    model: job.model,
    status: job.status,
    startedAt: job.startedAt,
    finishedAt: job.finishedAt,
    elapsedSec:
      Math.round(
        (((job.finishedAt || Date.now()) - job.startedAt) / 1000) * 10
      ) / 10,
    thoughtText: job.thoughtText,
    text: job.text,
    tools: job.tools,
    artifacts: job.artifacts,
    timelineOps: job.timelineOps,
    pendingConfirm: job.pendingConfirm || null,
    pendingPrompt: job.pendingPrompt || null,
    voiceProfiles: job.voiceProfiles,
    sources: job.sources,
    queries: job.queries,
    error: job.error,
    nextSeq: job.events.length,
  };
}

export function subscribeJob(
  jobId: string,
  fn: (ev: JobEvent) => void
): () => void {
  let set = listeners.get(jobId);
  if (!set) {
    set = new Set();
    listeners.set(jobId, set);
  }
  set.add(fn);
  return () => {
    const s = listeners.get(jobId);
    if (s) {
      s.delete(fn);
      if (s.size === 0) listeners.delete(jobId);
    }
  };
}

export function confirmJobAction(
  jobId: string,
  batchId: string,
  approved: boolean
): boolean {
  const job = jobs.get(jobId);
  if (!job || !job.pendingConfirm) return false;
  if (batchId && job.pendingConfirm.batchId !== batchId) return false;
  const key = `${jobId}:${job.pendingConfirm.batchId}`;
  const resolver = confirmResolvers.get(key);
  job.pendingConfirm = null;
  emitEvent(job, "confirm_resolved", { batchId, approved });
  if (resolver) {
    confirmResolvers.delete(key);
    resolver(approved);
    return true;
  }
  return false;
}

function waitForUserConfirmation(
  job: JobRecord,
  pending: JobPendingConfirm
): Promise<boolean> {
  return new Promise<boolean>((resolve) => {
    if (cancelledJobs.has(job.id)) {
      resolve(false);
      return;
    }
    job.pendingConfirm = pending;
    const key = `${job.id}:${pending.batchId}`;
    confirmResolvers.set(key, resolve);
    emitEvent(job, "confirm_required", { confirm: pending });
    schedulePersist(true);
  });
}

export function submitJobUserInput(
  jobId: string,
  promptId: string,
  answers: Record<string, unknown>,
  skipped = false
): boolean {
  const job = jobs.get(jobId);
  if (!job || !job.pendingPrompt) return false;
  if (promptId && job.pendingPrompt.promptId !== promptId) return false;
  const activePromptId = job.pendingPrompt.promptId;
  const key = `${jobId}:${activePromptId}`;
  const resolver = promptResolvers.get(key);
  job.pendingPrompt = null;
  emitEvent(job, "prompt_resolved", {
    promptId: activePromptId,
    answers,
    skipped,
  });
  schedulePersist(true);
  if (resolver) {
    promptResolvers.delete(key);
    resolver({ skipped, answers });
    return true;
  }
  return false;
}

function waitForUserPrompt(
  job: JobRecord,
  pending: JobPendingPrompt
): Promise<{ skipped: boolean; answers: Record<string, unknown> }> {
  return new Promise((resolve) => {
    if (cancelledJobs.has(job.id)) {
      resolve({ skipped: true, answers: {} });
      return;
    }
    job.pendingPrompt = pending;
    const key = `${job.id}:${pending.promptId}`;
    promptResolvers.set(key, resolve);
    emitEvent(job, "prompt_required", { prompt: pending });
    schedulePersist(true);
  });
}

export function cancelJob(jobId: string): boolean {
  const job = jobs.get(jobId);
  if (!job || job.status !== "running") return false;
  cancelledJobs.add(jobId);
  if (job.pendingConfirm) {
    const key = `${jobId}:${job.pendingConfirm.batchId}`;
    const r = confirmResolvers.get(key);
    job.pendingConfirm = null;
    if (r) {
      confirmResolvers.delete(key);
      r(false);
    }
  }
  if (job.pendingPrompt) {
    const key = `${jobId}:${job.pendingPrompt.promptId}`;
    const r = promptResolvers.get(key);
    job.pendingPrompt = null;
    if (r) {
      promptResolvers.delete(key);
      r({ skipped: true, answers: {} });
    }
  }
  job.status = "cancelled";
  job.finishedAt = Date.now();
  emitEvent(job, "done", {
    cancelled: true,
    elapsedSec: Math.round(((job.finishedAt - job.startedAt) / 1000) * 10) / 10,
    sources: job.sources,
    queries: job.queries,
  });
  return true;
}

interface LiveTimelineClip {
  id: string;
  kind: string;
  name: string;
  mediaId?: string;
  track: string;
  start: number;
  dur: number;
  speed?: number;
  mask?: string;
  transition?: string;
  fx?: string;
  scale?: number;
  opacity?: number;
  text?: string;
}

interface LiveTimelineState {
  aspect: string;
  videoTracks: string[];
  totalDur: number;
  clips: LiveTimelineClip[];
}

interface SavedScriptRecord {
  id: string;
  title: string;
  format: string;
  targetDurationSec?: number;
  fullNarration: string;
  scenes: Array<{
    start?: number;
    dur?: number;
    visual: string;
    voiceover?: string;
    onScreenText?: string;
  }>;
}

function initLiveTimelineState(raw: unknown): LiveTimelineState {
  const obj = raw && typeof raw === "object" ? (raw as Record<string, unknown>) : {};
  const rawClips = Array.isArray(obj.clips) ? (obj.clips as Array<Record<string, unknown>>) : [];
  const clips: LiveTimelineClip[] = rawClips.map((c, idx) => ({
    id: typeof c.id === "string" && c.id ? c.id : `clip_${idx + 1}`,
    kind: typeof c.kind === "string" ? c.kind : "video",
    name: typeof c.name === "string" ? c.name : "clip",
    mediaId: typeof c.mediaId === "string" ? c.mediaId : undefined,
    track: typeof c.track === "string" ? c.track : c.kind === "audio" ? "A1" : c.kind === "text" ? "T1" : "V1",
    start: Number(c.start) || 0,
    dur: Math.max(0.2, Number(c.dur) || 3),
    speed: typeof c.speed === "number" ? c.speed : undefined,
    mask: typeof c.mask === "string" ? c.mask : undefined,
    transition: typeof c.transition === "string" ? c.transition : undefined,
    fx: typeof c.fx === "string" ? c.fx : undefined,
    scale: typeof c.scale === "number" ? c.scale : undefined,
    opacity: typeof c.opacity === "number" ? c.opacity : undefined,
    text: typeof c.text === "string" ? c.text : undefined,
  }));
  const videoTracks = Array.isArray(obj.videoTracks)
    ? (obj.videoTracks as unknown[]).map((t) => String(t)).filter(Boolean)
    : ["V1"];
  const totalDur = clips.reduce((mx, c) => Math.max(mx, c.start + c.dur), 0);
  return {
    aspect: typeof obj.aspect === "string" && obj.aspect ? obj.aspect : "16:9",
    videoTracks: videoTracks.length ? videoTracks : ["V1"],
    totalDur: Math.round(totalDur * 100) / 100,
    clips,
  };
}

function recomputeLiveTotal(state: LiveTimelineState): void {
  state.totalDur =
    Math.round(state.clips.reduce((mx, c) => Math.max(mx, c.start + c.dur), 0) * 100) / 100;
}

function applyOpsToLiveTimeline(
  state: LiveTimelineState,
  ops: Array<Record<string, unknown>>,
  mediaCatalog: MediaCatalogEntry[]
): void {
  const findClip = (id: unknown): LiveTimelineClip | null => {
    if (typeof id === "string" && id) {
      return state.clips.find((c) => c.id === id) || null;
    }
    return state.clips[0] || null;
  };
  for (const op of ops) {
    if (!op || typeof op.op !== "string") continue;
    const kind = op.op;
    if (kind === "set_aspect" && typeof op.aspect === "string") {
      state.aspect = op.aspect;
    } else if (kind === "add_video_track") {
      const maxN = state.videoTracks.reduce((m, t) => {
        const hit = t.match(/^V(\d+)$/);
        return hit ? Math.max(m, Number(hit[1])) : m;
      }, 1);
      state.videoTracks.push(`V${maxN + 1}`);
    } else if (kind === "delete_video_track" && typeof op.track === "string" && op.track !== "V1") {
      state.videoTracks = state.videoTracks.filter((t) => t !== op.track);
      state.clips = state.clips.filter((c) => c.track !== op.track);
    } else if (kind === "add_media" && typeof op.mediaId === "string") {
      const m = mediaCatalog.find((x) => x.id === op.mediaId);
      const mk = m?.kind || "image";
      const track =
        typeof op.track === "string"
          ? op.track
          : mk === "audio"
            ? "A1"
            : "V1";
      state.clips.push({
        id: `clip_${Date.now().toString(36)}_${Math.random().toString(36).slice(2, 5)}`,
        kind: mk,
        name: typeof op.name === "string" ? op.name : m?.name || "media",
        mediaId: op.mediaId,
        track,
        start: typeof op.start === "number" ? Math.max(0, op.start) : state.totalDur,
        dur: typeof op.dur === "number" ? Math.max(0.2, op.dur) : m?.dur || 4,
        mask: typeof op.mask === "string" ? op.mask : undefined,
        transition: typeof op.transition === "string" ? op.transition : undefined,
        fx: typeof op.fx === "string" ? op.fx : undefined,
        speed: typeof op.speed === "number" ? op.speed : undefined,
        scale: typeof op.scale === "number" ? op.scale : undefined,
      });
    } else if (kind === "replace_clip_media") {
      const c = findClip(op.clipId);
      if (c && typeof op.mediaId === "string") {
        c.mediaId = op.mediaId;
        const m = mediaCatalog.find((x) => x.id === op.mediaId);
        if (m?.name) c.name = m.name;
      }
    } else if (kind === "split_clip") {
      const c = findClip(op.clipId);
      if (c && typeof op.atTime === "number" && op.atTime > c.start + 0.05 && op.atTime < c.start + c.dur - 0.05) {
        const leftDur = Math.round((op.atTime - c.start) * 100) / 100;
        const rightDur = Math.round((c.start + c.dur - op.atTime) * 100) / 100;
        c.dur = leftDur;
        state.clips.push({
          ...c,
          id: `${c.id}_part2_${Math.random().toString(36).slice(2, 4)}`,
          name: `${c.name} (2)`,
          start: Math.round(op.atTime * 100) / 100,
          dur: rightDur,
        });
      }
    } else if (kind === "trim_clip") {
      const c = findClip(op.clipId);
      if (c) {
        if (typeof op.start === "number") c.start = Math.max(0, op.start);
        if (typeof op.dur === "number") c.dur = Math.max(0.2, op.dur);
      }
    } else if (kind === "move_clip") {
      const c = findClip(op.clipId);
      if (c) {
        if (typeof op.start === "number") c.start = Math.max(0, op.start);
        if (typeof op.track === "string") {
          c.track = op.track;
          if (/^V\d+$/.test(op.track) && !state.videoTracks.includes(op.track)) {
            state.videoTracks.push(op.track);
          }
        }
      }
    } else if (kind === "delete_clip") {
      const c = findClip(op.clipId);
      if (c) state.clips = state.clips.filter((x) => x.id !== c.id);
    } else if (kind === "duplicate_clip") {
      const c = findClip(op.clipId);
      if (c) {
        state.clips.push({
          ...c,
          id: `${c.id}_dup_${Math.random().toString(36).slice(2, 4)}`,
          name: `${c.name} copy`,
          start: typeof op.start === "number" ? Math.max(0, op.start) : c.start + c.dur,
        });
      }
    } else if (kind === "update_clip") {
      const c = findClip(op.clipId);
      if (c) {
        if (typeof op.speed === "number") c.speed = op.speed;
        if (typeof op.mask === "string") c.mask = op.mask;
        if (typeof op.transition === "string") c.transition = op.transition;
        if (typeof op.fx === "string") c.fx = op.fx;
        if (typeof op.scale === "number") c.scale = op.scale;
        if (typeof op.opacity === "number") c.opacity = op.opacity;
        if (typeof op.text === "string") c.text = op.text;
        if (typeof op.name === "string") c.name = op.name;
        if (typeof op.track === "string") c.track = op.track;
      }
    } else if (kind === "add_text") {
      state.clips.push({
        id: `txt_${Date.now().toString(36)}_${Math.random().toString(36).slice(2, 5)}`,
        kind: "text",
        name: "caption",
        track: "T1",
        start: typeof op.start === "number" ? Math.max(0, op.start) : 0,
        dur: typeof op.dur === "number" ? Math.max(0.6, op.dur) : 3,
        text: typeof op.text === "string" ? op.text : "Caption",
      });
    } else if (kind === "add_effect" || kind === "add_filter") {
      state.clips.push({
        id: `fx_${Date.now().toString(36)}_${Math.random().toString(36).slice(2, 5)}`,
        kind: kind === "add_filter" ? "filter" : "effect",
        name: typeof op.name === "string" ? op.name : typeof op.fx === "string" ? op.fx : kind,
        track: kind === "add_filter" ? "ADJ" : "FX",
        start: typeof op.start === "number" ? Math.max(0, op.start) : 0,
        dur: typeof op.dur === "number" ? Math.max(0.5, op.dur) : 3,
        fx: typeof op.fx === "string" ? op.fx : "glow",
      });
    }
  }
  recomputeLiveTotal(state);
}

function applyArtifactToLiveTimeline(
  state: LiveTimelineState,
  artifact: JobArtifact
): void {
  if (artifact.replaceClipId) {
    const target = state.clips.find((c) => c.id === artifact.replaceClipId);
    if (target) {
      target.mediaId = artifact.id;
      target.name = artifact.name;
      target.kind = artifact.kind;
    }
    return;
  }
  if (!artifact.addToTimeline) return;
  state.clips.push({
    id: `artclip_${artifact.id.slice(-6)}`,
    kind: artifact.kind,
    name: artifact.name,
    mediaId: artifact.id,
    track: artifact.track || (artifact.kind === "audio" ? "A1" : "V1"),
    start: typeof artifact.start === "number" ? artifact.start : state.totalDur,
    dur: artifact.dur || artifact.duration || 4,
  });
  recomputeLiveTotal(state);
}

function findImageReferencePart(
  refMediaId: string | undefined,
  mediaCatalog: MediaCatalogEntry[],
  jobArtifacts: JobArtifact[],
  contents: Content[]
): Part | null {
  const req = (refMediaId || "").trim();
  if (!req) return null;

  const readArtifactAsPart = (artId: string): Part | null => {
    const file = getArtifactFile(artId);
    if (!file || !/^image\//i.test(file.mimeType)) return null;
    try {
      const buf = fs.readFileSync(file.filePath);
      return {
        inlineData: {
          mimeType: file.mimeType,
          data: buf.toString("base64"),
        },
      };
    } catch {
      return null;
    }
  };

  if (req !== "latest") {
    const artPart = readArtifactAsPart(req);
    if (artPart) return artPart;

    const entry = mediaCatalog.find((m) => m.id === req);
    if (entry?.inlineData?.data && /^image\//i.test(entry.inlineData.mimeType || "")) {
      return { inlineData: entry.inlineData };
    }
    if (entry?.fileUri && /^image\//i.test(entry.mimeType || "")) {
      return {
        fileData: {
          fileUri: entry.fileUri,
          mimeType: entry.mimeType || "image/png",
        },
      };
    }
  }

  // Fallback / "latest": check latest generated image artifact first
  for (let i = jobArtifacts.length - 1; i >= 0; i--) {
    if (jobArtifacts[i].kind === "image") {
      const p = readArtifactAsPart(jobArtifacts[i].id);
      if (p) return p;
    }
  }
  // Then scan recent user message parts for images
  for (let i = contents.length - 1; i >= 0; i--) {
    const parts = contents[i]?.parts || [];
    for (let j = parts.length - 1; j >= 0; j--) {
      const pt = parts[j];
      if (pt.inlineData?.data && /^image\//i.test(pt.inlineData.mimeType || "")) {
        return { inlineData: pt.inlineData };
      }
      if (pt.fileData?.fileUri && /^image\//i.test(pt.fileData.mimeType || "")) {
        return { fileData: pt.fileData };
      }
    }
  }
  // Finally check any image in mediaCatalog with inlineData/fileUri
  const anyImg = mediaCatalog.find(
    (m) => m.kind === "image" && (m.inlineData?.data || m.fileUri)
  );
  if (anyImg?.inlineData?.data) return { inlineData: anyImg.inlineData };
  if (anyImg?.fileUri) {
    return {
      fileData: { fileUri: anyImg.fileUri, mimeType: anyImg.mimeType || "image/png" },
    };
  }
  return null;
}

function buildDirectorSystemInstruction(
  baseSystem: string,
  timelineState: unknown,
  mediaCatalog: MediaCatalogEntry[],
  clonedVoices: ClonedVoiceProfile[],
  confirmManual: boolean,
  webSearchOn: boolean
): string {
  const sections: string[] = [];
  sections.push(
    baseSystem.trim() ||
      "You are an elite, autonomous human-style video editor, scriptwriter, researcher, and creative director."
  );
  sections.push(
    [
      "HOW YOU THINK, SPEAK LIVE, REVIEW & WORK AUTONOMOUSLY:",
      "- LIVE INTERLEAVED COMMUNICATION (CRITICAL): NEVER stay silent and dump one wall of text at the very end! Right from turn 1 — and in between major steps — write a brief, crisp, natural human update directly alongside your tool calls (e.g., 'Here's my game plan — first I'll research the topic and pull visuals, then write the script and cut the sequence...', 'Just laid down the script and voiceover — let me review the timeline and tighten the pacing with masks & captions next...'). Speak when it adds clarity, keep working continuously across turns until the entire job is polished, and finish with a sharp final summary.",
      "- GENUINE CREATIVE AUTONOMY & MID-RUN REVIEW (`review_project`): You have freewill and up to 16 steps. Whenever you've applied edits, generated media, or imported clips, feel free to call `review_project` to inspect the live updated timeline (clips, IDs, durations, gaps, tracks, scripts, artifacts) and decide if another cut, trim, replacement, mask, transition, or caption pass makes the project stronger!",
      "- COLLABORATIVE PLANNING, POLLS & CUSTOM INPUTS (`ask_user_input`): Whenever the user wants to plan together, gives an open-ended creative brief, or faces meaningful creative forks (e.g., pacing, edit vibe, aspect ratio, narration tone, hook headline, visual style), call `ask_user_input` with multiple interactive polls (`single` or `multi` with `allowCustom: true`) and/or `text` inputs. Explain your thinking briefly right before calling it; once they reply, immediately execute their chosen plan!",
      "- COMPLETE TOOLKIT — USE EVERYTHING FREELY:",
      "  1. `create_script`: Author & save a structured production script/shotlist (hook, timed scenes, visual cues, full narration) that chains seamlessly into `generate_voice` and `generate_captions`.",
      "  2. `edit_timeline`: Full multi-track NLE control — `add_media` (place any project/artifact media onto V1/V2/overlay/A1), `replace_clip_media` (swap a clip's media in-place), `split_clip`, `trim_clip`, `move_clip`, `delete_clip`, `duplicate_clip`, `update_clip` (masks: circle/split/filmstrip/diagonal/diamond/vignette; transitions: cut/fade/flash/zoomIn/slideLeft/glitch/blur; fx; speed; crop/scale/x/y/rotation; opacity; volume; fades; color grading), `add_text`, `add_effect`, `add_filter`, `add_video_track`, `delete_video_track`, `set_aspect`, `seek`.",
      "  3. `generate_image`: Create cinematic visuals, thumbnails, overlays, or B-roll. Pass `refMediaId` (a mediaId, artifactId, or 'latest') to keep visual/character/style consistency from reference images, `webSearch: true` for grounded real-world accuracy, and `replaceClipId` to replace an existing timeline clip's image in-place!",
      "  4. `generate_voice` & `clone_voice`: Synthesize multilingual voiceovers/narration or clone a speaker's voice straight from project video/audio.",
      "  5. `generate_captions` & `transcribe_media`: Either turn any script/text into rhythmic timed captions on T1 (`generate_captions`) OR transcribe/translate spoken video/audio directly (`transcribe_media`).",
      "  6. `web_search`, `scrape_website`, `download_url_media`: Research live facts/trends, scrape public pages for article copy & media URLs, and download web images/video/audio straight into the project and timeline.",
      "  7. `inspect_youtube` & `download_youtube`: Inspect any YouTube video (even >30 min) for metadata + full timestamped transcript, then import trimmed (`startSec`/`endSec`) & cropped (`cropAspect`) clips + captions straight onto the timeline and keep editing them.",
      "  8. `review_project`: Audit the live project state mid-run and continue refining until spotless.",
      webSearchOn
        ? "- LIVE WEB SEARCH IS ENABLED: Proactively use `web_search` (or grounded search) for real-time facts, stats, references, and news, and cite sources clearly."
        : "- `web_search` is available anytime you need live facts, references, or URLs.",
      "- Watch attached videos, inspect reference images, read attached PDFs/docs, and listen to audio directly.",
      confirmManual
        ? "- MANUAL CONFIRMATION MODE IS ON: The user approves/skips each timeline edit batch. Keep batches cohesive and adapt respectfully if skipped."
        : "- AUTONOMOUS MODE IS ON: Apply edits directly, review mid-run when helpful, and iterate until the edit genuinely shines.",
      "- Never repeat the exact same identical edit call twice. Match the user's language naturally.",
    ].join("\n")
  );

  if (timelineState && typeof timelineState === "object") {
    sections.push(
      "INITIAL TIMELINE STATE:\n" + JSON.stringify(timelineState).slice(0, 8000)
    );
  }
  if (mediaCatalog.length > 0) {
    const briefCatalog = mediaCatalog.map((m) => ({
      id: m.id,
      name: m.name,
      kind: m.kind,
      dur: m.dur,
      attachedToAi: Boolean(m.fileUri || m.inlineData),
    }));
    sections.push("PROJECT MEDIA LIBRARY:\n" + JSON.stringify(briefCatalog));
  }
  if (clonedVoices.length > 0) {
    const briefVoices = clonedVoices.map((v) => ({
      id: v.id,
      name: v.name,
      baseVoice: v.closestBaseVoice,
      language: v.detectedLanguage,
      tone: v.toneSummary,
    }));
    sections.push("SAVED CLONED VOICE PROFILES:\n" + JSON.stringify(briefVoices));
  }
  return sections.join("\n\n");
}

function findMediaPartForTool(
  requestedMediaId: string | undefined,
  mediaCatalog: MediaCatalogEntry[],
  contents: Content[]
): { part: Part; entry?: MediaCatalogEntry } | null {
  if (requestedMediaId) {
    const exact = mediaCatalog.find((m) => m.id === requestedMediaId);
    if (exact?.fileUri) {
      return {
        part: {
          fileData: {
            fileUri: exact.fileUri,
            mimeType: exact.mimeType || "video/mp4",
          },
        },
        entry: exact,
      };
    }
    if (exact?.inlineData) {
      return { part: { inlineData: exact.inlineData }, entry: exact };
    }
  }
  // Prefer any audio/video in mediaCatalog with uploaded fileUri or inlineData
  const avEntry = mediaCatalog.find(
    (m) =>
      (m.kind === "audio" || m.kind === "video") && (m.fileUri || m.inlineData)
  );
  if (avEntry) {
    return {
      part: avEntry.fileUri
        ? {
            fileData: {
              fileUri: avEntry.fileUri,
              mimeType: avEntry.mimeType || "video/mp4",
            },
          }
        : { inlineData: avEntry.inlineData! },
      entry: avEntry,
    };
  }
  // Fallback: scan recent user message parts for audio/video
  for (let i = contents.length - 1; i >= 0; i--) {
    const parts = contents[i]?.parts || [];
    for (const p of parts) {
      if (
        p.fileData?.fileUri &&
        /^(video|audio)\//i.test(p.fileData.mimeType || "")
      ) {
        return { part: p };
      }
      if (
        p.inlineData?.data &&
        /^(video|audio)\//i.test(p.inlineData.mimeType || "")
      ) {
        return { part: p };
      }
    }
  }
  return null;
}

export function startChatJob(input: StartJobInput): JobRecord {
  const id = `job_${Date.now().toString(36)}_${crypto.randomBytes(4).toString("hex")}`;
  const model = pickAllowedModel(input.model, TEXT_MODELS, "gemini-4-hydrogen");
  const imageModel = pickAllowedModel(
    input.imageModel,
    IMAGE_MODELS,
    "gemini-3.1-flash-lite-image"
  );
  const ttsModel = pickAllowedModel(
    input.ttsModel,
    TTS_MODELS,
    "gemini-3.8-flash-tts"
  );
  const defaultVoice = pickVoice(input.voice);

  const job: JobRecord = {
    id,
    projectId: String(input.projectId || ""),
    messageId: String(input.messageId || ""),
    model,
    status: "running",
    startedAt: Date.now(),
    thoughtText: "",
    text: "",
    tools: [],
    artifacts: [],
    timelineOps: [],
    voiceProfiles: [],
    sources: [],
    queries: [],
    events: [],
  };

  jobs.set(id, job);
  schedulePersist();

  // Launch background execution detached from the HTTP request
  void runJobInBackground(job, {
    ...input,
    model,
    imageModel,
    ttsModel,
    defaultVoice,
  });

  return job;
}

async function runJobInBackground(
  job: JobRecord,
  opts: StartJobInput & {
    model: string;
    imageModel: string;
    ttsModel: string;
    defaultVoice: string;
  }
): Promise<void> {
  try {
    const contents = sanitizeContents(opts.contents);
    if (contents.length === 0) {
      throw new Error("Missing chat contents.");
    }

    const mediaCatalog: MediaCatalogEntry[] = Array.isArray(opts.mediaCatalog)
      ? (opts.mediaCatalog as MediaCatalogEntry[])
      : [];
    const clonedVoices: ClonedVoiceProfile[] = Array.isArray(opts.clonedVoices)
      ? (opts.clonedVoices as ClonedVoiceProfile[])
      : [];

    const ai = getAiClient();
    const confirmManual = Boolean(opts.confirmManual);
    const webSearchOn = Boolean(opts.webSearch);
    const systemInstruction = buildDirectorSystemInstruction(
      typeof opts.systemInstruction === "string" ? opts.systemInstruction : "",
      opts.timelineState,
      mediaCatalog,
      clonedVoices,
      confirmManual,
      webSearchOn
    );

    const seenUrls = new Set<string>();
    const querySet = new Set<string>();
    const executedToolSigs = new Set<string>();
    const liveTimeline = initLiveTimelineState(opts.timelineState);
    const savedScripts: SavedScriptRecord[] = [];

    const modelChain = buildModelChain(opts.model, TEXT_FALLBACK_ORDER);
    let modelIdx = 0;
    let activeModel = modelChain[0];

    const buildConfig = (m: string, allowThinking: boolean, allowSearchHybrid: boolean) => {
      const config: Record<string, unknown> = {
        systemInstruction,
      };
      if (allowThinking) {
        config.thinkingConfig = buildThinkingConfig(m);
      }
      if (!isGemini4(m)) {
        const maxTok = Number(opts.maxOutputTokens);
        if (Number.isFinite(maxTok) && maxTok >= 256) {
          config.maxOutputTokens = Math.min(8192, Math.round(maxTok));
        }
        const temp = Number(opts.temperature);
        if (Number.isFinite(temp) && temp >= 0 && temp <= 2) {
          config.temperature = temp;
        }
      }

      const tools: Array<Record<string, unknown>> = [
        { functionDeclarations: EDITOR_TOOL_DECLARATIONS },
      ];
      if (opts.webSearch && allowSearchHybrid) {
        tools.unshift({ googleSearch: {} });
        if (isGemini4(m)) {
          config.toolConfig = { includeServerSideToolInvocations: true };
        }
      }
      config.tools = tools;
      return config;
    };

    const convo: Content[] = [...contents];
    let allowThinking = true;
    let allowSearchHybrid = true;

    const MAX_TURNS = 16;
    for (let turn = 0; turn < MAX_TURNS; turn++) {
      if (cancelledJobs.has(job.id)) return;

      let stream;
      while (true) {
        try {
          stream = await withRetry(() =>
            ai.models.generateContentStream({
              model: activeModel,
              contents: convo,
              config: buildConfig(activeModel, allowThinking, allowSearchHybrid),
            })
          );
          break;
        } catch (err) {
          const msg = err instanceof Error ? err.message : String(err);
          if (allowSearchHybrid && opts.webSearch && /Tool use with function calling|googleSearch|includeServerSideToolInvocations/i.test(msg)) {
            allowSearchHybrid = false;
            continue;
          }
          if (allowThinking && /thinkingConfig|includeThoughts|thinkingLevel/i.test(msg)) {
            allowThinking = false;
            continue;
          }
          if (isModelFallbackError(err) && modelIdx + 1 < modelChain.length) {
            modelIdx++;
            activeModel = modelChain[modelIdx];
            job.model = activeModel;
            allowThinking = true;
            continue;
          }
          throw err;
        }
      }

      const modelParts: Part[] = [];
      const functionCalls: Array<{
        id?: string;
        name: string;
        args: Record<string, unknown>;
      }> = [];

      let turnStartedText = false;
      for await (const chunk of stream) {
        if (cancelledJobs.has(job.id)) return;

        const parts = chunk.candidates?.[0]?.content?.parts || [];
        for (const rawPart of parts) {
          const part = rawPart as Part & {
            thought?: boolean;
            thoughtSignature?: string;
          };
          modelParts.push(rawPart);

          if (part.thought && typeof part.text === "string" && part.text) {
            job.thoughtText += part.text;
            emitEvent(job, "thought", { text: part.text });
          } else if (
            !part.thought &&
            typeof part.text === "string" &&
            part.text
          ) {
            if (!turnStartedText && job.text.length > 0 && !job.text.endsWith("\n\n")) {
              const sep = job.text.endsWith("\n") ? "\n" : "\n\n";
              job.text += sep;
              emitEvent(job, "chunk", { text: sep });
            }
            turnStartedText = true;
            job.text += part.text;
            emitEvent(job, "chunk", { text: part.text });
          }

          if (part.functionCall?.name) {
            functionCalls.push({
              id: part.functionCall.id,
              name: part.functionCall.name,
              args: (part.functionCall.args || {}) as Record<string, unknown>,
            });
          }
        }

        const gm = chunk.candidates?.[0]?.groundingMetadata;
        let sourcesChanged = false;
        if (gm?.webSearchQueries) {
          for (const q of gm.webSearchQueries) {
            if (typeof q === "string" && q.trim() && !querySet.has(q.trim())) {
              querySet.add(q.trim());
              sourcesChanged = true;
            }
          }
        }
        if (gm?.groundingChunks) {
          for (const ch of gm.groundingChunks) {
            const w = ch?.web;
            if (w?.uri && !seenUrls.has(w.uri)) {
              seenUrls.add(w.uri);
              job.sources.push({ title: w.title || w.uri, url: w.uri });
              sourcesChanged = true;
            }
          }
        }
        if (sourcesChanged) {
          job.queries = Array.from(querySet);
          emitEvent(job, "sources", {
            sources: job.sources,
            queries: job.queries,
          });
        }
      }

      if (functionCalls.length === 0) {
        break;
      }

      // Preserve model turn (including thoughtSignature & functionCall parts)
      if (modelParts.length > 0) {
        convo.push({ role: "model", parts: modelParts });
      }

      const responseParts: Part[] = [];
      for (const fc of functionCalls) {
        if (cancelledJobs.has(job.id)) return;
        const toolId =
          fc.id || `tool_${Date.now().toString(36)}_${Math.random().toString(36).slice(2, 5)}`;
        const toolLabelMap: Record<string, string> = {
          edit_timeline: "Editing timeline",
          generate_image: "Generating image",
          generate_voice: "Synthesizing voice",
          clone_voice: "Cloning voice profile",
          transcribe_media: "Transcribing & translating media",
          generate_captions: "Generating timed captions",
          create_script: "Writing production script",
          review_project: "Reviewing live project",
          web_search: "Searching live web",
          scrape_website: "Scraping website & media",
          download_url_media: "Downloading web media",
          inspect_youtube: "Inspecting YouTube video",
          download_youtube: "Downloading YouTube video",
          ask_user_input: "Planning with you",
        };
        const trace: JobToolTrace = {
          id: toolId,
          name: fc.name,
          label: toolLabelMap[fc.name] || fc.name,
          status: "running",
          detail:
            typeof fc.args.summary === "string"
              ? fc.args.summary
              : typeof fc.args.title === "string"
                ? fc.args.title.slice(0, 70)
                : typeof fc.args.focus === "string"
                  ? fc.args.focus.slice(0, 70)
                  : typeof fc.args.query === "string"
                    ? fc.args.query.slice(0, 70)
                    : typeof fc.args.url === "string"
                      ? fc.args.url.slice(0, 70)
                      : typeof fc.args.prompt === "string"
                        ? fc.args.prompt.slice(0, 70)
                        : typeof fc.args.text === "string"
                          ? fc.args.text.slice(0, 70)
                          : undefined,
        };
        job.tools.push(trace);
        emitEvent(job, "tool", { tool: trace });

        try {
          let resultPayload: Record<string, unknown> = { ok: true };
          const callSig = `${fc.name}:${JSON.stringify(fc.args || {})}`;
          if (fc.name !== "review_project" && executedToolSigs.has(callSig)) {
            trace.status = "done";
            trace.detail = "Already applied";
            emitEvent(job, "tool", { tool: trace });
            responseParts.push({
              functionResponse: {
                id: fc.id,
                name: fc.name,
                response: {
                  ok: true,
                  duplicateBlocked: true,
                  note: "This exact tool call was already executed. Move on to a different refinement or conclude your reply.",
                },
              },
            });
            continue;
          }
          if (fc.name !== "review_project") executedToolSigs.add(callSig);

          if (fc.name === "edit_timeline") {
            const ops = Array.isArray(fc.args.ops)
              ? (fc.args.ops as Array<Record<string, unknown>>)
              : [];
            const summary =
              typeof fc.args.summary === "string" && fc.args.summary.trim()
                ? fc.args.summary.trim()
                : `Apply ${ops.length} timeline edit(s)`;
            const batch: JobTimelineOpBatch = {
              id: `ops_${Date.now().toString(36)}_${Math.random().toString(36).slice(2, 5)}`,
              summary,
              ops,
            };

            if (confirmManual && ops.length > 0) {
              trace.detail = `Waiting for confirmation: ${summary}`;
              emitEvent(job, "tool", { tool: trace });
              const approved = await waitForUserConfirmation(job, {
                batchId: batch.id,
                toolName: fc.name,
                summary,
                ops,
              });
              if (cancelledJobs.has(job.id)) return;
              if (approved) {
                job.timelineOps.push(batch);
                applyOpsToLiveTimeline(liveTimeline, ops, mediaCatalog);
                emitEvent(job, "timeline_ops", { batch });
                trace.status = "done";
                trace.detail = `Approved · ${summary}`;
                resultPayload = {
                  ok: true,
                  approvedByUser: true,
                  appliedCount: ops.length,
                  summary,
                  totalDurationSec: liveTimeline.totalDur,
                  clipCount: liveTimeline.clips.length,
                };
              } else {
                trace.status = "done";
                trace.detail = `Skipped by user`;
                resultPayload = {
                  ok: true,
                  approvedByUser: false,
                  skipped: true,
                  note: "The user declined this edit batch. Respect their choice and adjust or continue without re-proposing the exact same change.",
                };
              }
            } else {
              job.timelineOps.push(batch);
              applyOpsToLiveTimeline(liveTimeline, ops, mediaCatalog);
              emitEvent(job, "timeline_ops", { batch });
              trace.status = "done";
              trace.detail = summary;
              resultPayload = {
                ok: true,
                appliedCount: ops.length,
                summary,
                totalDurationSec: liveTimeline.totalDur,
                clipCount: liveTimeline.clips.length,
              };
            }
          } else if (fc.name === "generate_image") {
            const prompt = String(fc.args.prompt || "Cinematic b-roll frame");
            const aspect =
              typeof fc.args.aspectRatio === "string"
                ? fc.args.aspectRatio
                : "16:9";
            const refMediaId =
              typeof fc.args.refMediaId === "string" ? fc.args.refMediaId.trim() : "";
            const replaceClipId =
              typeof fc.args.replaceClipId === "string" && fc.args.replaceClipId.trim()
                ? fc.args.replaceClipId.trim()
                : undefined;
            const refPart = refMediaId
              ? findImageReferencePart(refMediaId, mediaCatalog, job.artifacts, convo)
              : null;
            const img = await generateGeminiImage({
              model: opts.imageModel,
              prompt,
              refPart,
              aspect,
              webSearch: Boolean(fc.args.webSearch),
            });
            const ext = img.mimeType.includes("jpeg")
              ? "jpg"
              : img.mimeType.includes("webp")
                ? "webp"
                : "png";
            const saved = saveArtifactBuffer(img.buffer, img.mimeType, ext);
            const artifact: JobArtifact = {
              id: saved.id,
              kind: "image",
              name: `ai-${prompt.replace(/[^a-z0-9]+/gi, "-").slice(0, 22).toLowerCase()}.${ext}`,
              mimeType: img.mimeType,
              url: saved.url,
              addToTimeline: replaceClipId ? false : Boolean(fc.args.addToTimeline),
              replaceClipId,
              track:
                typeof fc.args.track === "string" ? fc.args.track : "V1",
              start:
                typeof fc.args.start === "number" ? fc.args.start : undefined,
              dur: typeof fc.args.dur === "number" ? fc.args.dur : 4,
            };
            job.artifacts.push(artifact);
            mediaCatalog.push({
              id: artifact.id,
              name: artifact.name,
              kind: "image",
              dur: artifact.dur,
              mimeType: artifact.mimeType,
            });
            applyArtifactToLiveTimeline(liveTimeline, artifact);
            emitEvent(job, "artifact", { artifact });
            trace.status = "done";
            trace.detail = replaceClipId
              ? `Replaced clip ${replaceClipId}${refPart ? " (using reference)" : ""}`
              : artifact.addToTimeline
                ? `Generated & placed on ${artifact.track}${refPart ? " (ref-guided)" : ""}`
                : refPart
                  ? "Generated image (ref-guided)"
                  : "Generated image";
            resultPayload = {
              ok: true,
              artifactId: artifact.id,
              name: artifact.name,
              usedReferenceImage: Boolean(refPart),
              replacedClipId: replaceClipId || null,
              addedToTimeline: artifact.addToTimeline,
              track: artifact.track,
            };
          } else if (fc.name === "generate_voice") {
            const text = String(fc.args.text || "").trim();
            const reqVoice =
              typeof fc.args.voice === "string" ? fc.args.voice.trim() : "";
            const matchedProfile = clonedVoices.find(
              (v) =>
                v.id === reqVoice ||
                v.name.toLowerCase() === reqVoice.toLowerCase()
            );
            const voiceName = matchedProfile
              ? matchedProfile.closestBaseVoice
              : pickVoice(reqVoice || opts.defaultVoice);
            const style = [
              matchedProfile?.voicePersonaStyle || "",
              typeof fc.args.style === "string" ? fc.args.style : "",
            ]
              .filter(Boolean)
              .join(" ");
            const language =
              typeof fc.args.language === "string" ? fc.args.language : undefined;

            const tts = await generateGeminiTts({
              model: style ? "gemini-3.8-flash-tts" : opts.ttsModel,
              text,
              voice: voiceName,
              style: style || undefined,
              language,
            });
            const saved = saveArtifactBuffer(tts.wavBuffer, "audio/wav", "wav");
            const artifact: JobArtifact = {
              id: saved.id,
              kind: "audio",
              name: `${(matchedProfile?.name || voiceName).replace(/[^a-z0-9]+/gi, "-").toLowerCase()}-voice.wav`,
              mimeType: "audio/wav",
              url: saved.url,
              duration: tts.duration,
              voice: matchedProfile?.name || voiceName,
              text,
              addToTimeline: fc.args.addToTimeline !== false,
              track: "A1",
              start:
                typeof fc.args.start === "number" ? fc.args.start : undefined,
            };
            job.artifacts.push(artifact);
            mediaCatalog.push({ id: artifact.id, name: artifact.name, kind: "audio", dur: artifact.duration, mimeType: artifact.mimeType });
            applyArtifactToLiveTimeline(liveTimeline, artifact);
            emitEvent(job, "artifact", { artifact });
            trace.status = "done";
            trace.detail = `${artifact.voice} · ${tts.duration}s`;
            resultPayload = {
              ok: true,
              artifactId: artifact.id,
              voiceUsed: artifact.voice,
              duration: tts.duration,
              addedToTimeline: artifact.addToTimeline,
            };
          } else if (fc.name === "clone_voice") {
            const mediaId =
              typeof fc.args.mediaId === "string" ? fc.args.mediaId : undefined;
            const found = findMediaPartForTool(mediaId, mediaCatalog, convo);
            if (!found) {
              throw new Error(
                "No audio or video sample is available to clone from. Attach or add a video/audio clip first."
              );
            }
            const profile = await analyzeVoiceForCloning({
              mediaPart: found.part,
              name:
                typeof fc.args.profileName === "string"
                  ? fc.args.profileName
                  : found.entry?.name
                    ? `${found.entry.name.replace(/\.[^.]+$/, "")} Voice`
                    : "Cloned Voice",
            });
            clonedVoices.unshift(profile);
            job.voiceProfiles.push(profile);
            emitEvent(job, "voice_profile", { profile });

            let spokenArtifact: JobArtifact | null = null;
            if (typeof fc.args.speakText === "string" && fc.args.speakText.trim()) {
              const speakText = fc.args.speakText.trim();
              const tts = await generateGeminiTts({
                model: "gemini-3.8-flash-tts",
                text: speakText,
                voice: profile.closestBaseVoice,
                style: profile.voicePersonaStyle,
                language:
                  typeof fc.args.language === "string"
                    ? fc.args.language
                    : profile.detectedLanguage,
              });
              const saved = saveArtifactBuffer(tts.wavBuffer, "audio/wav", "wav");
              spokenArtifact = {
                id: saved.id,
                kind: "audio",
                name: `${profile.name.replace(/[^a-z0-9]+/gi, "-").toLowerCase()}.wav`,
                mimeType: "audio/wav",
                url: saved.url,
                duration: tts.duration,
                voice: profile.name,
                text: speakText,
                addToTimeline: fc.args.addToTimeline !== false,
                track: "A1",
                start:
                  typeof fc.args.start === "number" ? fc.args.start : undefined,
              };
              job.artifacts.push(spokenArtifact);
              mediaCatalog.push({ id: spokenArtifact.id, name: spokenArtifact.name, kind: "audio", dur: spokenArtifact.duration, mimeType: spokenArtifact.mimeType });
              applyArtifactToLiveTimeline(liveTimeline, spokenArtifact);
              emitEvent(job, "artifact", { artifact: spokenArtifact });
            }

            trace.status = "done";
            trace.detail = `Cloned "${profile.name}" (${profile.detectedLanguage})`;
            resultPayload = {
              ok: true,
              profile: {
                id: profile.id,
                name: profile.name,
                closestBaseVoice: profile.closestBaseVoice,
                detectedLanguage: profile.detectedLanguage,
                toneSummary: profile.toneSummary,
                sampleTranscript: profile.sampleTranscript,
              },
              synthesizedAudio: spokenArtifact
                ? {
                    artifactId: spokenArtifact.id,
                    duration: spokenArtifact.duration,
                  }
                : null,
            };
          } else if (fc.name === "transcribe_media") {
            const mediaId =
              typeof fc.args.mediaId === "string" ? fc.args.mediaId : undefined;
            const found = findMediaPartForTool(mediaId, mediaCatalog, convo);
            if (!found) {
              throw new Error(
                "No audio or video clip found to transcribe. Attach or add media to the timeline first."
              );
            }
            const tr = await transcribeAndTranslateMedia({
              mediaPart: found.part,
              targetLanguage:
                typeof fc.args.targetLanguage === "string"
                  ? fc.args.targetLanguage
                  : undefined,
              totalDur: found.entry?.dur,
            });
            let captionsAdded = false;
            if (fc.args.addCaptionsToTimeline && tr.segments.length > 0) {
              const ops = tr.segments.map((seg) => ({
                op: "add_text",
                text: seg.text,
                start: seg.start,
                dur: seg.dur,
                x: 50,
                y: 82,
                fontSize: 28,
                color: "#ffffff",
                textBg: "rgba(2,6,23,.72)",
              }));
              const batch: JobTimelineOpBatch = {
                id: `ops_${Date.now().toString(36)}_${Math.random().toString(36).slice(2, 5)}`,
                summary: `Add ${ops.length} timed captions (${tr.detectedLanguage})`,
                ops,
              };
              if (confirmManual) {
                trace.detail = `Waiting for confirmation: ${batch.summary}`;
                emitEvent(job, "tool", { tool: trace });
                const approved = await waitForUserConfirmation(job, {
                  batchId: batch.id,
                  toolName: fc.name,
                  summary: batch.summary,
                  ops,
                });
                if (cancelledJobs.has(job.id)) return;
                if (approved) {
                  job.timelineOps.push(batch);
                  applyOpsToLiveTimeline(liveTimeline, ops, mediaCatalog);
                  emitEvent(job, "timeline_ops", { batch });
                  captionsAdded = true;
                }
              } else {
                job.timelineOps.push(batch);
                applyOpsToLiveTimeline(liveTimeline, ops, mediaCatalog);
                emitEvent(job, "timeline_ops", { batch });
                captionsAdded = true;
              }
            }
            trace.status = "done";
            trace.detail = `${tr.detectedLanguage} · ${tr.segments.length} segments`;
            resultPayload = {
              ok: true,
              detectedLanguage: tr.detectedLanguage,
              fullTranscript: tr.fullTranscript,
              translatedText: tr.translatedText,
              segmentCount: tr.segments.length,
              segments: tr.segments.slice(0, 40),
              addedCaptionsToTimeline: captionsAdded,
            };
          } else if (fc.name === "web_search") {
            const q = String(fc.args.query || "").trim();
            const sr = await runGroundedWebSearch({ query: q, model: opts.model });
            let sourcesChanged = false;
            for (const qItem of sr.queries) {
              if (!querySet.has(qItem)) {
                querySet.add(qItem);
                sourcesChanged = true;
              }
            }
            for (const s of sr.sources) {
              if (s.url && !seenUrls.has(s.url)) {
                seenUrls.add(s.url);
                job.sources.push(s);
                sourcesChanged = true;
              }
            }
            if (sourcesChanged) {
              job.queries = Array.from(querySet);
              emitEvent(job, "sources", {
                sources: job.sources,
                queries: job.queries,
              });
            }
            trace.status = "done";
            trace.detail = `${sr.sources.length} source${sr.sources.length === 1 ? "" : "s"} · ${q.slice(0, 45)}`;
            resultPayload = {
              ok: true,
              query: q,
              summary: sr.summary,
              sources: sr.sources.slice(0, 12),
            };
          } else if (fc.name === "scrape_website") {
            const targetUrl = String(fc.args.url || "").trim();
            const scraped = await scrapeWebUrl(targetUrl);
            if (!seenUrls.has(scraped.finalUrl)) {
              seenUrls.add(scraped.finalUrl);
              job.sources.push({ title: scraped.title, url: scraped.finalUrl });
              emitEvent(job, "sources", {
                sources: job.sources,
                queries: job.queries,
              });
            }
            trace.status = "done";
            trace.detail = `${scraped.title.slice(0, 42)} · ${scraped.media.length} media`;
            resultPayload = {
              ok: true,
              url: scraped.finalUrl,
              title: scraped.title,
              description: scraped.description,
              isYouTube: scraped.isYouTube,
              youtubeId: scraped.youtubeId,
              textContent: scraped.textContent.slice(0, 14000),
              media: scraped.media.slice(0, 20),
            };
          } else if (fc.name === "download_url_media") {
            const mediaUrl = String(fc.args.url || "").trim();
            const kindHint =
              typeof fc.args.kindHint === "string" ? fc.args.kindHint : undefined;
            const dl = await downloadRemoteMediaToFile(mediaUrl, ARTIFACT_DIR, kindHint);
            const reg = registerArtifactFile(dl.filePath, dl.mimeType);
            const durVal =
              typeof fc.args.dur === "number" && fc.args.dur > 0
                ? fc.args.dur
                : dl.probe.duration > 0
                  ? dl.probe.duration
                  : dl.kind === "image"
                    ? 4
                    : 8;
            const defaultTrack =
              dl.kind === "audio" ? "A1" : typeof fc.args.track === "string" ? fc.args.track : "V1";
            const artifact: JobArtifact = {
              id: reg.id,
              kind: dl.kind,
              name: dl.name,
              mimeType: dl.mimeType,
              url: reg.url,
              duration: dl.probe.duration || durVal,
              width: dl.probe.width || undefined,
              height: dl.probe.height || undefined,
              addToTimeline: fc.args.addToTimeline !== false,
              track: defaultTrack,
              start: typeof fc.args.start === "number" ? fc.args.start : undefined,
              dur: durVal,
            };
            job.artifacts.push(artifact);
            mediaCatalog.push({ id: artifact.id, name: artifact.name, kind: artifact.kind, dur: artifact.duration, mimeType: artifact.mimeType });
            applyArtifactToLiveTimeline(liveTimeline, artifact);
            emitEvent(job, "artifact", { artifact });
            trace.status = "done";
            trace.detail = `${dl.name} (${dl.kind})`;
            resultPayload = {
              ok: true,
              artifactId: artifact.id,
              name: artifact.name,
              kind: artifact.kind,
              duration: artifact.duration,
              width: artifact.width,
              height: artifact.height,
              addedToTimeline: artifact.addToTimeline,
              track: artifact.track,
            };
          } else if (fc.name === "inspect_youtube") {
            const ytUrl = String(fc.args.url || "").trim();
            const info = await inspectYouTubeVideo(ytUrl);
            if (!seenUrls.has(info.url)) {
              seenUrls.add(info.url);
              job.sources.push({ title: `${info.title} (YouTube)`, url: info.url });
              emitEvent(job, "sources", {
                sources: job.sources,
                queries: job.queries,
              });
            }
            const mins = Math.round((info.durationSec / 60) * 10) / 10;
            trace.status = "done";
            trace.detail = `${info.title.slice(0, 38)} (${mins}m · ${info.transcript.length} lines)`;
            resultPayload = {
              ok: true,
              videoId: info.videoId,
              url: info.url,
              title: info.title,
              channel: info.channel,
              durationSec: info.durationSec,
              isLongForm: info.isLongForm,
              thumbnail: info.thumbnail,
              description: info.description.slice(0, 2000),
              availableQualities: info.availableQualities,
              transcriptCount: info.transcript.length,
              fullTranscriptText: info.fullTranscriptText.slice(0, 22000),
              transcriptSample: info.transcript.slice(0, 120),
            };
          } else if (fc.name === "download_youtube") {
            const ytUrl = String(fc.args.url || "").trim();
            const quality =
              fc.args.quality === "720p" ||
              fc.args.quality === "480p" ||
              fc.args.quality === "360p" ||
              fc.args.quality === "audio"
                ? fc.args.quality
                : "480p";
            const cropAspect =
              fc.args.cropAspect === "16:9" ||
              fc.args.cropAspect === "9:16" ||
              fc.args.cropAspect === "1:1" ||
              fc.args.cropAspect === "4:5"
                ? fc.args.cropAspect
                : "none";
            const rawDl = await downloadYouTubeVideo({
              url: ytUrl,
              destDir: ARTIFACT_DIR,
              quality,
              startSec: typeof fc.args.startSec === "number" ? fc.args.startSec : undefined,
              endSec: typeof fc.args.endSec === "number" ? fc.args.endSec : undefined,
              cropAspect,
            });
            const reg = registerArtifactFile(rawDl.filePath, rawDl.mimeType);
            const cleanTitle = rawDl.title
              .replace(/[^a-z0-9 _-]+/gi, "")
              .trim()
              .slice(0, 46);
            const dl = {
              videoId: rawDl.videoId,
              title: rawDl.title,
              channel: rawDl.channel,
              thumbnail: rawDl.thumbnail,
              kind: rawDl.kind,
              mimeType: rawDl.mimeType,
              url: reg.url,
              name: `${cleanTitle || `youtube-${rawDl.videoId}`}.${rawDl.ext}`,
              id: reg.id,
              fullDurationSec: rawDl.fullDurationSec,
              clippedDurationSec: rawDl.clippedDurationSec,
              width: rawDl.width,
              height: rawDl.height,
              transcript: rawDl.transcript,
              fullTranscriptText: rawDl.fullTranscriptText,
              mode: "file" as const,
            };
            const artifact: JobArtifact = {
              id: dl.id,
              kind: dl.kind,
              name: dl.name,
              mimeType: dl.mimeType,
              url: dl.url,
              duration: dl.clippedDurationSec || dl.fullDurationSec,
              width: dl.width || undefined,
              height: dl.height || undefined,
              thumbnail: dl.thumbnail,
              youtubeId: dl.videoId,
              addToTimeline: fc.args.addToTimeline !== false,
              track:
                dl.kind === "audio"
                  ? "A1"
                  : typeof fc.args.track === "string"
                    ? fc.args.track
                    : "V1",
              start: typeof fc.args.start === "number" ? fc.args.start : undefined,
              dur: dl.clippedDurationSec || dl.fullDurationSec || 10,
            };
            job.artifacts.push(artifact);
            mediaCatalog.push({ id: artifact.id, name: artifact.name, kind: artifact.kind, dur: artifact.duration, mimeType: artifact.mimeType });
            applyArtifactToLiveTimeline(liveTimeline, artifact);
            emitEvent(job, "artifact", { artifact });

            let captionsAdded = false;
            if (fc.args.addCaptionsToTimeline && dl.transcript.length > 0) {
              const offsetBase = typeof fc.args.start === "number" ? fc.args.start : 0;
              const ops = dl.transcript.slice(0, 250).map((seg) => ({
                op: "add_text",
                text: seg.text,
                start: Math.round((offsetBase + seg.start) * 100) / 100,
                dur: Math.max(0.8, seg.dur),
                x: 50,
                y: 84,
                fontSize: 26,
                color: "#ffffff",
                textBg: "rgba(2,6,23,.74)",
              }));
              const batch: JobTimelineOpBatch = {
                id: `ops_${Date.now().toString(36)}_${Math.random().toString(36).slice(2, 5)}`,
                summary: `Import ${ops.length} YouTube captions`,
                ops,
              };
              if (confirmManual) {
                const approved = await waitForUserConfirmation(job, {
                  batchId: batch.id,
                  toolName: fc.name,
                  summary: batch.summary,
                  ops,
                });
                if (cancelledJobs.has(job.id)) return;
                if (approved) {
                  job.timelineOps.push(batch);
                  emitEvent(job, "timeline_ops", { batch });
                  captionsAdded = true;
                }
              } else {
                job.timelineOps.push(batch);
                emitEvent(job, "timeline_ops", { batch });
                captionsAdded = true;
              }
            }

            trace.status = "done";
            trace.detail = `${dl.title.slice(0, 34)} · ${Math.round(dl.clippedDurationSec)}s`;
            resultPayload = {
              ok: true,
              mode: dl.mode,
              artifactId: artifact.id,
              videoId: dl.videoId,
              title: dl.title,
              channel: dl.channel,
              kind: dl.kind,
              fullDurationSec: dl.fullDurationSec,
              clippedDurationSec: dl.clippedDurationSec,
              width: dl.width,
              height: dl.height,
              addedToTimeline: artifact.addToTimeline,
              track: artifact.track,
              transcriptCount: dl.transcript.length,
              fullTranscriptText: dl.fullTranscriptText.slice(0, 14000),
              addedCaptionsToTimeline: captionsAdded,
            };
          } else if (fc.name === "ask_user_input") {
            const title =
              typeof fc.args.title === "string" && fc.args.title.trim()
                ? fc.args.title.trim()
                : "Quick Creative Input";
            const subtitle =
              typeof fc.args.subtitle === "string" ? fc.args.subtitle.trim() : undefined;
            const rawQs = Array.isArray(fc.args.questions)
              ? (fc.args.questions as Array<Record<string, unknown>>)
              : [];
            const questions: JobPromptQuestion[] = rawQs
              .slice(0, 6)
              .map((q, qi) => {
                const qType =
                  q.type === "multi" || q.type === "text" ? q.type : "single";
                const optsList = Array.isArray(q.options)
                  ? q.options
                      .map((o) => String(o || "").trim())
                      .filter(Boolean)
                      .slice(0, 8)
                  : undefined;
                return {
                  id:
                    typeof q.id === "string" && q.id.trim()
                      ? q.id.trim()
                      : `q${qi + 1}`,
                  question:
                    typeof q.question === "string" && q.question.trim()
                      ? q.question.trim()
                      : `Question ${qi + 1}`,
                  type: qType,
                  options: optsList,
                  allowCustom: q.allowCustom !== false,
                  placeholder:
                    typeof q.placeholder === "string" ? q.placeholder.trim() : undefined,
                };
              });

            if (questions.length === 0) {
              questions.push({
                id: "direction",
                question: "Any specific creative direction or notes?",
                type: "text",
                allowCustom: true,
                placeholder: "Type your direction...",
              });
            }

            const promptId = `prm_${Date.now().toString(36)}_${Math.random().toString(36).slice(2, 5)}`;
            trace.detail = `Waiting for your input · ${title}`;
            emitEvent(job, "tool", { tool: trace });

            const userResp = await waitForUserPrompt(job, {
              promptId,
              title,
              subtitle,
              questions,
            });
            if (cancelledJobs.has(job.id)) return;

            trace.status = "done";
            trace.detail = userResp.skipped
              ? "Skipped (AI chose best defaults)"
              : `Received answers (${Object.keys(userResp.answers || {}).length} fields)`;
            resultPayload = {
              ok: true,
              skipped: userResp.skipped,
              answers: userResp.answers,
              note: userResp.skipped
                ? "The user skipped the poll and asked you to proceed using your best creative judgment."
                : "Use these exact user selections and custom inputs to proceed with the edit/plan now.",
            };
          } else if (fc.name === "review_project") {
            const focus =
              typeof fc.args.focus === "string" && fc.args.focus.trim()
                ? fc.args.focus.trim()
                : "full audit";
            recomputeLiveTotal(liveTimeline);
            trace.status = "done";
            trace.detail = `${liveTimeline.clips.length} clips · ${liveTimeline.totalDur}s · ${focus}`;
            resultPayload = {
              ok: true,
              focus,
              timeline: liveTimeline,
              mediaLibrary: mediaCatalog.map((m) => ({
                id: m.id,
                name: m.name,
                kind: m.kind,
                dur: m.dur,
              })),
              generatedArtifacts: job.artifacts.map((a) => ({
                id: a.id,
                kind: a.kind,
                name: a.name,
                track: a.track,
                addedToTimeline: a.addToTimeline,
                replaceClipId: a.replaceClipId,
              })),
              savedScripts: savedScripts.map((s) => ({
                id: s.id,
                title: s.title,
                format: s.format,
                sceneCount: s.scenes.length,
              })),
              clonedVoices: clonedVoices.map((v) => ({
                id: v.id,
                name: v.name,
                language: v.detectedLanguage,
              })),
            };
          } else if (fc.name === "create_script") {
            const title =
              typeof fc.args.title === "string" && fc.args.title.trim()
                ? fc.args.title.trim()
                : "Production Script";
            const format =
              typeof fc.args.format === "string" && fc.args.format.trim()
                ? fc.args.format.trim()
                : "Video Script";
            const fullNarration = String(fc.args.fullNarration || "").trim();
            const rawScenes = Array.isArray(fc.args.scenes)
              ? (fc.args.scenes as Array<Record<string, unknown>>)
              : [];
            const scenes = rawScenes.map((sc) => ({
              start: typeof sc.start === "number" ? sc.start : undefined,
              dur: typeof sc.dur === "number" ? sc.dur : undefined,
              visual: String(sc.visual || "").trim(),
              voiceover: typeof sc.voiceover === "string" ? sc.voiceover.trim() : undefined,
              onScreenText:
                typeof sc.onScreenText === "string" ? sc.onScreenText.trim() : undefined,
            }));
            const rec: SavedScriptRecord = {
              id: `scr_${Date.now().toString(36)}_${Math.random().toString(36).slice(2, 5)}`,
              title,
              format,
              targetDurationSec:
                typeof fc.args.targetDurationSec === "number"
                  ? fc.args.targetDurationSec
                  : undefined,
              fullNarration,
              scenes,
            };
            savedScripts.push(rec);
            trace.status = "done";
            trace.detail = `${title} · ${scenes.length} scene${scenes.length === 1 ? "" : "s"}`;
            resultPayload = {
              ok: true,
              scriptId: rec.id,
              title: rec.title,
              format: rec.format,
              sceneCount: scenes.length,
              narrationWordCount: fullNarration ? fullNarration.split(/\s+/).length : 0,
              fullNarration,
              note: "Script saved! You can now voice it with generate_voice, place timed captions with generate_captions, or generate scene visuals with generate_image.",
            };
          } else if (fc.name === "generate_captions") {
            const capText = String(fc.args.text || "").trim();
            if (!capText) {
              throw new Error("Caption text is required for generate_captions.");
            }
            const targetLang =
              typeof fc.args.targetLanguage === "string" ? fc.args.targetLanguage : "";
            const totalDur =
              typeof fc.args.totalDur === "number" && fc.args.totalDur > 0
                ? fc.args.totalDur
                : undefined;
            const startOffset =
              typeof fc.args.startOffset === "number" && fc.args.startOffset >= 0
                ? fc.args.startOffset
                : 0;
            const instruction =
              typeof fc.args.instruction === "string" ? fc.args.instruction : undefined;
            const capRes = await buildCaptionsFromText({
              text: capText,
              targetLanguage: targetLang,
              totalDur,
              instruction,
              model: opts.model,
            });
            let added = false;
            if (fc.args.addCaptionsToTimeline !== false && capRes.segments.length > 0) {
              const ops = capRes.segments.map((seg) => ({
                op: "add_text",
                text: seg.text,
                start: Math.round((startOffset + seg.start) * 100) / 100,
                dur: seg.dur,
                x: 50,
                y: 84,
                fontSize: 28,
                color: "#ffffff",
                textBg: "rgba(2,6,23,.76)",
              }));
              const batch: JobTimelineOpBatch = {
                id: `ops_${Date.now().toString(36)}_${Math.random().toString(36).slice(2, 5)}`,
                summary: `Add ${ops.length} timed captions${targetLang ? ` (${targetLang})` : ""}`,
                ops,
              };
              if (confirmManual) {
                const approved = await waitForUserConfirmation(job, {
                  batchId: batch.id,
                  toolName: fc.name,
                  summary: batch.summary,
                  ops,
                });
                if (cancelledJobs.has(job.id)) return;
                if (approved) {
                  job.timelineOps.push(batch);
                  applyOpsToLiveTimeline(liveTimeline, ops, mediaCatalog);
                  emitEvent(job, "timeline_ops", { batch });
                  added = true;
                }
              } else {
                job.timelineOps.push(batch);
                applyOpsToLiveTimeline(liveTimeline, ops, mediaCatalog);
                emitEvent(job, "timeline_ops", { batch });
                added = true;
              }
            }
            trace.status = "done";
            trace.detail = `${capRes.segments.length} captions${added ? " added to T1" : ""}`;
            resultPayload = {
              ok: true,
              segmentCount: capRes.segments.length,
              detectedLanguage: capRes.detectedLanguage,
              addedCaptionsToTimeline: added,
              segments: capRes.segments.slice(0, 40),
            };
          } else {
            throw new Error(`Unknown tool: ${fc.name}`);
          }

          emitEvent(job, "tool", { tool: trace });
          responseParts.push({
            functionResponse: {
              id: fc.id,
              name: fc.name,
              response: resultPayload,
            },
          });
        } catch (toolErr) {
          const { message } = formatGeminiError(toolErr);
          trace.status = "error";
          trace.detail = message;
          emitEvent(job, "tool", { tool: trace });
          responseParts.push({
            functionResponse: {
              id: fc.id,
              name: fc.name,
              response: { ok: false, error: message },
            },
          });
        }
      }

      convo.push({ role: "user", parts: responseParts });
    }

    if (cancelledJobs.has(job.id)) return;

    if (!job.text.trim() && job.tools.length === 0) {
      throw new Error("Gemini returned an empty response.");
    }
    if (!job.text.trim() && job.tools.length > 0) {
      const doneNote = "Done! Applied the requested actions to your workspace.";
      job.text = doneNote;
      emitEvent(job, "chunk", { text: doneNote });
    }

    job.status = "done";
    job.finishedAt = Date.now();
    emitEvent(job, "done", {
      elapsedSec:
        Math.round(((job.finishedAt - job.startedAt) / 1000) * 10) / 10,
      sources: job.sources,
      queries: job.queries,
    });
  } catch (err) {
    if (cancelledJobs.has(job.id)) return;
    const { message } = formatGeminiError(err);
    job.status = "error";
    job.error = message;
    job.finishedAt = Date.now();
    emitEvent(job, "error", { error: message });
  }
}
