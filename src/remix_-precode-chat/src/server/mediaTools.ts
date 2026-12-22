import fs from "node:fs";
import os from "node:os";
import path from "node:path";
import net from "node:net";
import crypto from "node:crypto";
import { execFile } from "node:child_process";
import { promisify } from "node:util";
import { Readable } from "node:stream";
import { pipeline } from "node:stream/promises";
import { Innertube, UniversalCache } from "youtubei.js";

const execFileAsync = promisify(execFile);

const USER_AGENT =
  "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36";

export interface ScrapedMediaItem {
  kind: "image" | "video" | "audio";
  url: string;
  alt?: string;
  source?: string;
}

export interface ScrapedPageResult {
  url: string;
  finalUrl: string;
  hostname: string;
  title: string;
  description: string;
  siteName: string;
  favicon: string;
  textContent: string;
  media: ScrapedMediaItem[];
  isYouTube: boolean;
  youtubeId?: string;
}

export interface ProbedMediaInfo {
  duration: number;
  width: number;
  height: number;
  hasAudio: boolean;
  hasVideo: boolean;
}

export interface YouTubeTranscriptSegment {
  start: number;
  dur: number;
  text: string;
}

export interface YouTubeInspectResult {
  videoId: string;
  url: string;
  title: string;
  channel: string;
  durationSec: number;
  thumbnail: string;
  description: string;
  isLongForm: boolean;
  transcript: YouTubeTranscriptSegment[];
  fullTranscriptText: string;
  availableQualities: string[];
}

export function extractYouTubeId(rawUrl: string): string | null {
  const s = String(rawUrl || "").trim();
  if (/^[A-Za-z0-9_-]{11}$/.test(s)) return s;
  const m = s.match(
    /(?:youtube\.com\/(?:watch\?(?:[^#\s]*&)?v=|shorts\/|embed\/|live\/|v\/)|youtu\.be\/)([A-Za-z0-9_-]{11})/i
  );
  return m ? m[1] : null;
}

function isPrivateIp(host: string): boolean {
  const clean = host.replace(/^\[|\]$/g, "").toLowerCase();
  if (
    clean === "localhost" ||
    clean === "0.0.0.0" ||
    clean === "::1" ||
    clean.endsWith(".local") ||
    clean.endsWith(".internal")
  ) {
    return true;
  }
  const ipType = net.isIP(clean);
  if (ipType === 4) {
    const parts = clean.split(".").map(Number);
    if (parts[0] === 10) return true;
    if (parts[0] === 127) return true;
    if (parts[0] === 169 && parts[1] === 254) return true;
    if (parts[0] === 172 && parts[1] >= 16 && parts[1] <= 31) return true;
    if (parts[0] === 192 && parts[1] === 168) return true;
  }
  if (ipType === 6) {
    if (clean.startsWith("fc") || clean.startsWith("fd") || clean.startsWith("fe80")) {
      return true;
    }
  }
  return false;
}

export function assertPublicHttpUrl(rawUrl: string): URL {
  const trimmed = String(rawUrl || "").trim();
  if (!trimmed) throw new Error("URL is required.");
  const withProto = /^https?:\/\//i.test(trimmed) ? trimmed : `https://${trimmed}`;
  let parsed: URL;
  try {
    parsed = new URL(withProto);
  } catch {
    throw new Error("Invalid URL format.");
  }
  if (parsed.protocol !== "http:" && parsed.protocol !== "https:") {
    throw new Error("Only http:// and https:// URLs are supported.");
  }
  if (isPrivateIp(parsed.hostname)) {
    throw new Error("Private/local network URLs cannot be fetched.");
  }
  return parsed;
}

function decodeHtmlEntities(str: string): string {
  return str
    .replace(/&nbsp;/gi, " ")
    .replace(/&amp;/gi, "&")
    .replace(/&lt;/gi, "<")
    .replace(/&gt;/gi, ">")
    .replace(/&quot;/gi, '"')
    .replace(/&#39;|&apos;/gi, "'")
    .replace(/&#(\d+);/g, (_, code) => {
      const n = Number(code);
      return Number.isFinite(n) ? String.fromCharCode(n) : "";
    })
    .replace(/&#x([0-9a-f]+);/gi, (_, hex) => {
      const n = parseInt(hex, 16);
      return Number.isFinite(n) ? String.fromCharCode(n) : "";
    });
}

function resolveAbsoluteUrl(candidate: string, baseUrl: string): string | null {
  const c = String(candidate || "").trim();
  if (!c || c.startsWith("data:") || c.startsWith("javascript:") || c.startsWith("blob:")) {
    return null;
  }
  try {
    const u = new URL(c, baseUrl);
    if (u.protocol !== "http:" && u.protocol !== "https:") return null;
    if (isPrivateIp(u.hostname)) return null;
    return u.toString();
  } catch {
    return null;
  }
}

function extractAttr(tag: string, attrName: string): string {
  const re = new RegExp(
    `\\b${attrName}\\s*=\\s*(?:"([^"]*)"|'([^']*)'|([^\\s"'=<>` + "`" + `]+))`,
    "i"
  );
  const m = tag.match(re);
  return decodeHtmlEntities((m?.[1] ?? m?.[2] ?? m?.[3] ?? "").trim());
}

export async function scrapeWebUrl(rawUrl: string): Promise<ScrapedPageResult> {
  const parsed = assertPublicHttpUrl(rawUrl);
  const ytId = extractYouTubeId(parsed.toString());

  if (ytId) {
    try {
      const info = await inspectYouTubeVideo(parsed.toString());
      return {
        url: parsed.toString(),
        finalUrl: info.url,
        hostname: "youtube.com",
        title: info.title,
        description: info.description.slice(0, 600),
        siteName: "YouTube",
        favicon: "https://www.youtube.com/favicon.ico",
        textContent: [
          `YouTube Video: ${info.title}`,
          `Channel: ${info.channel}`,
          `Duration: ${Math.floor(info.durationSec / 60)}m ${Math.floor(info.durationSec % 60)}s (${info.durationSec}s)`,
          info.description ? `Description:\n${info.description.slice(0, 3000)}` : "",
          info.fullTranscriptText
            ? `Transcript Excerpt:\n${info.fullTranscriptText.slice(0, 14000)}`
            : "",
        ]
          .filter(Boolean)
          .join("\n\n"),
        media: info.thumbnail
          ? [{ kind: "image", url: info.thumbnail, alt: info.title, source: "youtube-thumbnail" }]
          : [],
        isYouTube: true,
        youtubeId: ytId,
      };
    } catch {
      // Fall through to standard HTML fetch if InnerTube fails
    }
  }

  const controller = new AbortController();
  const timeout = setTimeout(() => controller.abort(), 16_000);
  let resp: globalThis.Response;
  try {
    resp = await fetch(parsed.toString(), {
      method: "GET",
      redirect: "follow",
      signal: controller.signal,
      headers: {
        "User-Agent": USER_AGENT,
        Accept:
          "text/html,application/xhtml+xml,application/xml;q=0.9,image/*,video/*,audio/*,*/*;q=0.8",
        "Accept-Language": "en-US,en;q=0.9",
      },
    });
  } finally {
    clearTimeout(timeout);
  }

  if (!resp.ok) {
    throw new Error(`Failed to fetch URL (HTTP ${resp.status}).`);
  }

  const finalUrl = resp.url || parsed.toString();
  const finalParsed = new URL(finalUrl);
  const contentType = (resp.headers.get("content-type") || "").toLowerCase();

  // Direct media URL shortcut
  if (
    contentType.startsWith("image/") ||
    contentType.startsWith("video/") ||
    contentType.startsWith("audio/")
  ) {
    const kind: "image" | "video" | "audio" = contentType.startsWith("video/")
      ? "video"
      : contentType.startsWith("audio/")
        ? "audio"
        : "image";
    const baseName = decodeURIComponent(
      finalParsed.pathname.split("/").filter(Boolean).pop() || `media.${kind}`
    );
    return {
      url: parsed.toString(),
      finalUrl,
      hostname: finalParsed.hostname,
      title: baseName,
      description: `Direct ${kind} file (${contentType})`,
      siteName: finalParsed.hostname,
      favicon: `${finalParsed.origin}/favicon.ico`,
      textContent: `Direct ${kind} asset at ${finalUrl} (${contentType})`,
      media: [{ kind, url: finalUrl, alt: baseName, source: "direct" }],
      isYouTube: false,
    };
  }

  const rawBody = (await resp.text()).slice(0, 1_800_000);

  // Plain text / JSON / XML / Markdown endpoint
  if (
    contentType.includes("application/json") ||
    contentType.startsWith("text/plain") ||
    contentType.includes("text/markdown")
  ) {
    return {
      url: parsed.toString(),
      finalUrl,
      hostname: finalParsed.hostname,
      title: finalParsed.pathname.split("/").filter(Boolean).pop() || finalParsed.hostname,
      description: rawBody.slice(0, 240).replace(/\s+/g, " ").trim(),
      siteName: finalParsed.hostname,
      favicon: `${finalParsed.origin}/favicon.ico`,
      textContent: rawBody.slice(0, 24_000),
      media: [],
      isYouTube: false,
    };
  }

  // HTML scraping
  const titleMatch = rawBody.match(/<title[^>]*>([\s\S]*?)<\/title>/i);
  let title = decodeHtmlEntities((titleMatch?.[1] || "").replace(/\s+/g, " ").trim());
  let description = "";
  let siteName = finalParsed.hostname;
  let favicon = `${finalParsed.origin}/favicon.ico`;

  const media: ScrapedMediaItem[] = [];
  const seenMedia = new Set<string>();
  const pushMedia = (kind: "image" | "video" | "audio", rawSrc: string, alt?: string, source?: string) => {
    const abs = resolveAbsoluteUrl(rawSrc, finalUrl);
    if (!abs || seenMedia.has(abs)) return;
    if (kind === "image" && /1x1|pixel|spacer|tracking|blank\.gif|\.svg(\?|$)/i.test(abs)) {
      return;
    }
    seenMedia.add(abs);
    media.push({ kind, url: abs, alt: alt?.slice(0, 120), source });
  };

  // Meta tags (OpenGraph, Twitter, description)
  const metaTags = rawBody.match(/<meta\b[^>]*>/gi) || [];
  for (const tag of metaTags) {
    const prop = (extractAttr(tag, "property") || extractAttr(tag, "name")).toLowerCase();
    const content = extractAttr(tag, "content");
    if (!prop || !content) continue;
    if ((prop === "og:title" || prop === "twitter:title") && !title) title = content;
    if (prop === "og:title" && content.length > title.length * 0.6) title = content;
    if (
      (prop === "og:description" || prop === "description" || prop === "twitter:description") &&
      !description
    ) {
      description = content;
    }
    if (prop === "og:site_name") siteName = content;
    if (prop === "og:image" || prop === "og:image:secure_url" || prop === "twitter:image") {
      pushMedia("image", content, title || "Cover image", prop);
    }
    if (prop === "og:video" || prop === "og:video:url" || prop === "og:video:secure_url") {
      if (/\.(mp4|webm|mov|m4v)(\?|$)/i.test(content)) {
        pushMedia("video", content, title || "Featured video", prop);
      }
    }
    if (prop === "og:audio" || prop === "og:audio:url") {
      pushMedia("audio", content, title || "Featured audio", prop);
    }
  }

  // Favicon
  const linkTags = rawBody.match(/<link\b[^>]*>/gi) || [];
  for (const tag of linkTags) {
    const rel = extractAttr(tag, "rel").toLowerCase();
    const href = extractAttr(tag, "href");
    if (rel.includes("icon") && href) {
      const abs = resolveAbsoluteUrl(href, finalUrl);
      if (abs) {
        favicon = abs;
        break;
      }
    }
  }

  // Video & source tags
  const videoTags = rawBody.match(/<video\b[^>]*>/gi) || [];
  for (const tag of videoTags) {
    const src = extractAttr(tag, "src") || extractAttr(tag, "data-src");
    const poster = extractAttr(tag, "poster");
    if (src) pushMedia("video", src, "Video element", "video");
    if (poster) pushMedia("image", poster, "Video poster", "poster");
  }

  const audioTags = rawBody.match(/<audio\b[^>]*>/gi) || [];
  for (const tag of audioTags) {
    const src = extractAttr(tag, "src") || extractAttr(tag, "data-src");
    if (src) pushMedia("audio", src, "Audio element", "audio");
  }

  const sourceTags = rawBody.match(/<source\b[^>]*>/gi) || [];
  for (const tag of sourceTags) {
    const src = extractAttr(tag, "src") || extractAttr(tag, "srcset").split(",")[0]?.trim().split(/\s+/)[0] || "";
    const type = extractAttr(tag, "type").toLowerCase();
    if (!src) continue;
    if (type.startsWith("video/") || /\.(mp4|webm|mov|m4v)(\?|$)/i.test(src)) {
      pushMedia("video", src, "Video source", "source");
    } else if (type.startsWith("audio/") || /\.(mp3|wav|m4a|ogg|aac)(\?|$)/i.test(src)) {
      pushMedia("audio", src, "Audio source", "source");
    } else if (type.startsWith("image/")) {
      pushMedia("image", src, "Picture source", "source");
    }
  }

  // Direct media links in anchor tags
  const anchorTags = rawBody.match(/<a\b[^>]*>/gi) || [];
  for (const tag of anchorTags) {
    const href = extractAttr(tag, "href");
    if (!href) continue;
    if (/\.(mp4|webm|mov|m4v)(\?|$)/i.test(href)) {
      pushMedia("video", href, "Linked video", "link");
    } else if (/\.(mp3|wav|m4a|ogg|flac)(\?|$)/i.test(href)) {
      pushMedia("audio", href, "Linked audio", "link");
    }
  }

  // Image tags (up to 30 high-value images)
  const imgTags = rawBody.match(/<img\b[^>]*>/gi) || [];
  for (const tag of imgTags) {
    if (media.length >= 36) break;
    const srcset = extractAttr(tag, "srcset") || extractAttr(tag, "data-srcset");
    let chosen =
      extractAttr(tag, "data-src") ||
      extractAttr(tag, "data-original") ||
      extractAttr(tag, "src");
    if (srcset) {
      const candidates = srcset
        .split(",")
        .map((part) => part.trim().split(/\s+/)[0])
        .filter(Boolean);
      if (candidates.length > 0) {
        chosen = candidates[candidates.length - 1];
      }
    }
    const alt = extractAttr(tag, "alt") || extractAttr(tag, "title");
    if (chosen) pushMedia("image", chosen, alt, "img");
  }

  // Extract clean readable page text
  const cleanedHtml = rawBody
    .replace(/<script\b[\s\S]*?<\/script>/gi, " ")
    .replace(/<style\b[\s\S]*?<\/style>/gi, " ")
    .replace(/<noscript\b[\s\S]*?<\/noscript>/gi, " ")
    .replace(/<svg\b[\s\S]*?<\/svg>/gi, " ")
    .replace(/<!--[\s\S]*?-->/g, " ")
    .replace(/<\/(p|div|h1|h2|h3|h4|h5|h6|li|tr|blockquote|section|article|br)>/gi, "\n")
    .replace(/<br\s*\/?>/gi, "\n")
    .replace(/<[^>]+>/g, " ");

  const textContent = decodeHtmlEntities(cleanedHtml)
    .replace(/[ \t\r]+/g, " ")
    .replace(/\n\s*\n\s*\n+/g, "\n\n")
    .trim()
    .slice(0, 22_000);

  return {
    url: parsed.toString(),
    finalUrl,
    hostname: finalParsed.hostname,
    title: title || finalParsed.hostname,
    description: description || textContent.slice(0, 240).replace(/\s+/g, " "),
    siteName,
    favicon,
    textContent,
    media: media.slice(0, 30),
    isYouTube: Boolean(ytId),
    youtubeId: ytId || undefined,
  };
}

export async function probeMediaFile(filePath: string): Promise<ProbedMediaInfo> {
  try {
    const { stdout } = await execFileAsync(
      "ffprobe",
      [
        "-v",
        "error",
        "-show_entries",
        "format=duration:stream=codec_type,width,height",
        "-of",
        "json",
        filePath,
      ],
      { timeout: 15_000 }
    );
    const parsed = JSON.parse(stdout || "{}") as {
      format?: { duration?: string };
      streams?: Array<{ codec_type?: string; width?: number; height?: number }>;
    };
    const streams = Array.isArray(parsed.streams) ? parsed.streams : [];
    const vStream = streams.find((s) => s.codec_type === "video");
    const aStream = streams.find((s) => s.codec_type === "audio");
    const dur = Number(parsed.format?.duration);
    return {
      duration: Number.isFinite(dur) && dur > 0 ? Math.round(dur * 10) / 10 : 0,
      width: Number(vStream?.width) || 0,
      height: Number(vStream?.height) || 0,
      hasAudio: Boolean(aStream),
      hasVideo: Boolean(vStream),
    };
  } catch {
    return { duration: 0, width: 0, height: 0, hasAudio: false, hasVideo: false };
  }
}

export async function downloadRemoteMediaToFile(
  rawUrl: string,
  destDir: string,
  kindHint?: string
): Promise<{
  filePath: string;
  mimeType: string;
  ext: string;
  name: string;
  kind: "image" | "video" | "audio";
  size: number;
  probe: ProbedMediaInfo;
}> {
  const parsed = assertPublicHttpUrl(rawUrl);
  const controller = new AbortController();
  const timeout = setTimeout(() => controller.abort(), 90_000);
  let resp: globalThis.Response;
  try {
    resp = await fetch(parsed.toString(), {
      method: "GET",
      redirect: "follow",
      signal: controller.signal,
      headers: {
        "User-Agent": USER_AGENT,
        Referer: `${parsed.origin}/`,
      },
    });
  } finally {
    clearTimeout(timeout);
  }

  if (!resp.ok || !resp.body) {
    throw new Error(`Could not download remote media (HTTP ${resp.status}).`);
  }

  const ct = (resp.headers.get("content-type") || "").split(";")[0].trim().toLowerCase();
  const urlPath = decodeURIComponent(parsed.pathname.split("/").filter(Boolean).pop() || "media");
  const urlExt = path.extname(urlPath).replace(".", "").toLowerCase();

  let kind: "image" | "video" | "audio" = "image";
  if (ct.startsWith("video/") || /^(mp4|webm|mov|m4v|mkv)$/i.test(urlExt) || kindHint === "video") {
    kind = "video";
  } else if (
    ct.startsWith("audio/") ||
    /^(mp3|wav|m4a|ogg|aac|flac)$/i.test(urlExt) ||
    kindHint === "audio"
  ) {
    kind = "audio";
  }

  const extFromMime: Record<string, string> = {
    "image/jpeg": "jpg",
    "image/jpg": "jpg",
    "image/png": "png",
    "image/webp": "webp",
    "image/gif": "gif",
    "video/mp4": "mp4",
    "video/webm": "webm",
    "video/quicktime": "mov",
    "audio/mpeg": "mp3",
    "audio/wav": "wav",
    "audio/x-wav": "wav",
    "audio/mp4": "m4a",
    "audio/ogg": "ogg",
  };
  const ext =
    extFromMime[ct] ||
    (urlExt && urlExt.length <= 5 ? urlExt : kind === "video" ? "mp4" : kind === "audio" ? "mp3" : "png");
  const mimeType =
    ct && ct !== "application/octet-stream"
      ? ct
      : kind === "video"
        ? `video/${ext === "mov" ? "quicktime" : ext}`
        : kind === "audio"
          ? ext === "mp3"
            ? "audio/mpeg"
            : `audio/${ext}`
          : `image/${ext === "jpg" ? "jpeg" : ext}`;

  fs.mkdirSync(destDir, { recursive: true });
  const id = `dl_${Date.now().toString(36)}_${crypto.randomBytes(4).toString("hex")}`;
  const filePath = path.join(destDir, `${id}.${ext}`);

  const maxBytes = 350 * 1024 * 1024;
  let downloaded = 0;
  const ws = fs.createWriteStream(filePath);
  const nodeStream = Readable.fromWeb(resp.body as unknown as import("node:stream/web").ReadableStream);

  try {
    await new Promise<void>((resolve, reject) => {
      nodeStream.on("data", (chunk: Buffer) => {
        downloaded += chunk.length;
        if (downloaded > maxBytes) {
          nodeStream.destroy(new Error("Remote media exceeds 350 MB limit."));
          ws.destroy();
        }
      });
      pipeline(nodeStream, ws).then(resolve).catch(reject);
    });
  } catch (err) {
    try {
      if (fs.existsSync(filePath)) fs.unlinkSync(filePath);
    } catch {
      // ignore
    }
    throw err;
  }

  const probe = kind === "video" || kind === "audio" ? await probeMediaFile(filePath) : { duration: 3, width: 0, height: 0, hasAudio: false, hasVideo: false };
  const cleanName = urlPath.replace(/[^a-zA-Z0-9._-]+/g, "_").slice(0, 64) || `${kind}.${ext}`;
  return {
    filePath,
    mimeType,
    ext,
    name: cleanName.includes(".") ? cleanName : `${cleanName}.${ext}`,
    kind,
    size: downloaded,
    probe,
  };
}

let cachedYt: Innertube | null = null;

async function getYouTubeClient(): Promise<Innertube> {
  if (!cachedYt) {
    cachedYt = await Innertube.create({
      cache: new UniversalCache(false),
      generate_session_locally: true,
    });
  }
  return cachedYt;
}

export async function inspectYouTubeVideo(rawUrl: string): Promise<YouTubeInspectResult> {
  const videoId = extractYouTubeId(rawUrl);
  if (!videoId) {
    throw new Error("Could not recognize a valid YouTube video URL or ID.");
  }
  let title = `YouTube Video (${videoId})`;
  let channel = "YouTube Creator";
  let durationSec = 0;
  let thumbnail = `https://i.ytimg.com/vi/${videoId}/hqdefault.jpg`;
  let description = "";

  // 1. Fetch via oembed first for instant reliable metadata
  try {
    const oeResp = await fetch(
      `https://www.youtube.com/oembed?url=https://www.youtube.com/watch?v=${videoId}&format=json`,
      { headers: { "User-Agent": USER_AGENT } }
    );
    if (oeResp.ok) {
      const oe = (await oeResp.json()) as { title?: string; author_name?: string; thumbnail_url?: string };
      if (oe.title) title = oe.title;
      if (oe.author_name) channel = oe.author_name;
      if (oe.thumbnail_url) thumbnail = oe.thumbnail_url;
      durationSec = 240;
    }
  } catch {
    // ignore
  }

  if (title && title !== `YouTube Video (${videoId})`) {
    durationSec = 240; // Default estimate if YouTube basic duration omitted
  }

  // 2. Enrich via InnerTube if available
  try {
    const yt = await getYouTubeClient();
    const info = await yt.getBasicInfo(videoId);
    const basic = info.basic_info;
    if (basic.title) title = basic.title;
    if (basic.author || basic.channel?.name) channel = basic.author || basic.channel?.name || "YouTube Creator";
    if (basic.duration) durationSec = Number(basic.duration) || 0;
    const thumbs = basic.thumbnail || [];
    if (thumbs.length > 0 && thumbs[thumbs.length - 1]?.url) {
      thumbnail = thumbs[thumbs.length - 1].url;
    }
    if (basic.short_description) description = basic.short_description;
  } catch {
    // ignore
  }

  if (!durationSec) {
    durationSec = 240;
  }

  // Extract built-in YouTube captions / transcript if available (fast even for 30+ min videos!)
  const transcript: YouTubeTranscriptSegment[] = [];
  try {
    const yt = await getYouTubeClient();
    const fullInfo = await yt.getInfo(videoId);
    const trData = await fullInfo.getTranscript();
    const initialSegments =
      trData?.transcript?.content?.body?.initial_segments || [];
    for (const seg of initialSegments) {
      const s = seg as {
        start_ms?: string;
        end_ms?: string;
        snippet?: { text?: string };
      };
      const text = (s.snippet?.text || "").replace(/\s+/g, " ").trim();
      if (!text) continue;
      const startMs = Number(s.start_ms) || 0;
      const endMs = Number(s.end_ms) || startMs + 2500;
      transcript.push({
        start: Math.round((startMs / 1000) * 100) / 100,
        dur: Math.max(0.5, Math.round(((endMs - startMs) / 1000) * 100) / 100),
        text,
      });
    }
  } catch {
    // Transcript may not be enabled on this video; AI can still transcribe downloaded audio directly
  }

  const fullTranscriptText = transcript.map((s) => s.text).join(" ");

  return {
    videoId,
    url: `https://www.youtube.com/watch?v=${videoId}`,
    title,
    channel,
    durationSec,
    thumbnail,
    description,
    isLongForm: durationSec >= 1800,
    transcript,
    fullTranscriptText,
    availableQualities: ["720p", "480p", "360p", "audio"],
  };
}

export interface YouTubeDownloadOptions {
  url: string;
  destDir: string;
  quality?: "720p" | "480p" | "360p" | "audio";
  startSec?: number;
  endSec?: number;
  cropAspect?: "none" | "16:9" | "9:16" | "1:1" | "4:5";
}

export interface YouTubeDownloadResult {
  videoId: string;
  title: string;
  channel: string;
  thumbnail: string;
  fullDurationSec: number;
  clippedDurationSec: number;
  startSec: number;
  endSec?: number;
  kind: "video" | "audio";
  mimeType: string;
  ext: string;
  filePath: string;
  size: number;
  width: number;
  height: number;
  transcript: YouTubeTranscriptSegment[];
  fullTranscriptText: string;
}

async function downloadUrlToTempFile(
  url: string,
  destPath: string,
  userAgent: string
): Promise<number> {
  const controller = new AbortController();
  const timeout = setTimeout(() => controller.abort(), 180_000);
  try {
    const resp = await fetch(url, {
      method: "GET",
      redirect: "follow",
      signal: controller.signal,
      headers: {
        "User-Agent": userAgent,
        Accept: "*/*",
      },
    });
    if (!resp.ok || !resp.body) {
      throw new Error(`HTTP ${resp.status}`);
    }
    const ws = fs.createWriteStream(destPath);
    const nodeStream = Readable.fromWeb(
      resp.body as unknown as import("node:stream/web").ReadableStream
    );
    await pipeline(nodeStream, ws);
    const sz = fs.existsSync(destPath) ? fs.statSync(destPath).size : 0;
    if (sz < 2048) {
      throw new Error("Downloaded stream was empty.");
    }
    return sz;
  } catch (err) {
    try {
      if (fs.existsSync(destPath)) fs.unlinkSync(destPath);
    } catch {
      // ignore
    }
    throw err;
  } finally {
    clearTimeout(timeout);
  }
}

export async function downloadYouTubeVideo(
  opts: YouTubeDownloadOptions
): Promise<YouTubeDownloadResult> {
  const videoId = extractYouTubeId(opts.url);
  if (!videoId) {
    throw new Error("Invalid YouTube URL.");
  }

  const quality = opts.quality || "480p";
  const audioOnly = quality === "audio";
  const startSec =
    typeof opts.startSec === "number" && Number.isFinite(opts.startSec) && opts.startSec > 0
      ? opts.startSec
      : 0;
  const endSec =
    typeof opts.endSec === "number" &&
    Number.isFinite(opts.endSec) &&
    opts.endSec > startSec
      ? opts.endSec
      : undefined;
  const cropAspect = opts.cropAspect || "none";
  const maxHeight = quality === "720p" ? 720 : quality === "480p" ? 480 : 360;

  const inspect = await inspectYouTubeVideo(opts.url);
  const yt = await getYouTubeClient();

  fs.mkdirSync(opts.destDir, { recursive: true });
  const baseId = `yt_${videoId}_${Date.now().toString(36)}`;
  const rawVidPath = path.join(os.tmpdir(), `${baseId}_v.mp4`);
  const rawAudPath = path.join(os.tmpdir(), `${baseId}_a.m4a`);
  const rawMuxPath = path.join(os.tmpdir(), `${baseId}_raw.${audioOnly ? "m4a" : "mp4"}`);
  const outExt = audioOnly ? "m4a" : "mp4";
  const outPath = path.join(opts.destDir, `${baseId}.${outExt}`);

  const IOS_UA = "com.google.ios.youtube/19.29.1 (iPhone16,2; U; CPU iOS 17_5_1 like Mac OS X;)";
  const ANDROID_UA = "com.google.android.youtube/19.29.37 (Linux; U; Android 14)";

  const cropFilters: Record<string, string> = {
    "9:16": "crop=ih*9/16:ih:(iw-ih*9/16)/2:0",
    "1:1": "crop=min(iw\\,ih):min(iw\\,ih):(iw-min(iw\\,ih))/2:(ih-min(iw\\,ih))/2",
    "4:5": "crop=ih*4/5:ih:(iw-ih*4/5)/2:0",
    "16:9": "crop=iw:iw*9/16:0:(ih-iw*9/16)/2",
  };
  const needsCrop = !audioOnly && cropAspect !== "none" && Boolean(cropFilters[cropAspect]);
  const needsTrim = startSec > 0 || Boolean(endSec);

  const cleanupTemps = () => {
    for (const f of [rawVidPath, rawAudPath, rawMuxPath]) {
      try {
        if (fs.existsSync(f)) fs.unlinkSync(f);
      } catch {
        // ignore
      }
    }
  };

  let producedOut = false;
  let lastErr: unknown = null;

  try {
    // Strategy 1: IOS client adaptive direct MP4 video + M4A audio (real 720p/480p/360p MP4, zero keys!)
    try {
      const iosInfo = await yt.getBasicInfo(videoId, { client: "IOS" });
      const adaptive = (iosInfo.streaming_data?.adaptive_formats || []).filter(
        (f) => typeof f.url === "string" && f.url.length > 0
      );
      const audioCandidates = adaptive
        .filter((f) => f.has_audio && !f.has_video && (f.mime_type || "").includes("audio/mp4"))
        .sort((a, b) => (b.bitrate || 0) - (a.bitrate || 0));
      const bestAudio =
        audioCandidates[0] ||
        adaptive.find((f) => f.has_audio && !f.has_video);

      if (audioOnly && bestAudio?.url) {
        await downloadUrlToTempFile(bestAudio.url, rawAudPath, IOS_UA);
        const ffArgs: string[] = ["-y"];
        if (startSec > 0) ffArgs.push("-ss", String(startSec));
        ffArgs.push("-i", rawAudPath);
        if (endSec && endSec > startSec) {
          ffArgs.push("-t", String(Math.max(0.5, endSec - startSec)));
        }
        ffArgs.push("-vn", "-c:a", "aac", "-b:a", "128k", "-movflags", "+faststart", outPath);
        await execFileAsync("ffmpeg", ffArgs, { timeout: 300_000 });
        producedOut = fs.existsSync(outPath) && fs.statSync(outPath).size > 2048;
      } else if (!audioOnly && bestAudio?.url) {
        const videoCandidates = adaptive
          .filter(
            (f) =>
              f.has_video &&
              !f.has_audio &&
              (f.mime_type || "").includes("video/mp4") &&
              !(f.mime_type || "").includes("av01")
          )
          .sort((a, b) => (b.height || 0) - (a.height || 0));
        const pickedVideo =
          videoCandidates.find((f) => (f.height || 0) <= maxHeight) ||
          videoCandidates[videoCandidates.length - 1];

        if (pickedVideo?.url) {
          await Promise.all([
            downloadUrlToTempFile(pickedVideo.url, rawVidPath, IOS_UA),
            downloadUrlToTempFile(bestAudio.url, rawAudPath, IOS_UA),
          ]);
          const ffArgs: string[] = ["-y"];
          if (startSec > 0) ffArgs.push("-ss", String(startSec));
          ffArgs.push("-i", rawVidPath);
          if (startSec > 0) ffArgs.push("-ss", String(startSec));
          ffArgs.push("-i", rawAudPath);
          if (endSec && endSec > startSec) {
            ffArgs.push("-t", String(Math.max(0.5, endSec - startSec)));
          }
          ffArgs.push("-map", "0:v:0", "-map", "1:a:0");
          if (needsCrop) {
            ffArgs.push(
              "-vf",
              cropFilters[cropAspect],
              "-c:v",
              "libx264",
              "-preset",
              "veryfast",
              "-crf",
              "23",
              "-c:a",
              "aac",
              "-b:a",
              "128k"
            );
          } else if (needsTrim) {
            ffArgs.push(
              "-c:v",
              "libx264",
              "-preset",
              "veryfast",
              "-crf",
              "23",
              "-c:a",
              "aac",
              "-b:a",
              "128k"
            );
          } else {
            ffArgs.push("-c:v", "copy", "-c:a", "copy");
          }
          ffArgs.push("-shortest", "-movflags", "+faststart", outPath);
          await execFileAsync("ffmpeg", ffArgs, { timeout: 300_000 });
          producedOut = fs.existsSync(outPath) && fs.statSync(outPath).size > 2048;
        }
      }

      // Strategy 1b: IOS HLS manifest directly via ffmpeg if adaptive missed
      if (!producedOut && iosInfo.streaming_data?.hls_manifest_url) {
        const ffArgs: string[] = ["-y", "-user_agent", IOS_UA];
        if (startSec > 0) ffArgs.push("-ss", String(startSec));
        ffArgs.push("-i", iosInfo.streaming_data.hls_manifest_url);
        if (endSec && endSec > startSec) {
          ffArgs.push("-t", String(Math.max(0.5, endSec - startSec)));
        }
        if (audioOnly) {
          ffArgs.push("-vn", "-c:a", "aac", "-b:a", "128k", "-movflags", "+faststart", outPath);
        } else if (needsCrop) {
          ffArgs.push(
            "-vf",
            cropFilters[cropAspect],
            "-c:v",
            "libx264",
            "-preset",
            "veryfast",
            "-crf",
            "23",
            "-c:a",
            "aac",
            "-b:a",
            "128k",
            "-movflags",
            "+faststart",
            outPath
          );
        } else {
          ffArgs.push("-c", "copy", "-bsf:a", "aac_adtstoasc", "-movflags", "+faststart", outPath);
        }
        await execFileAsync("ffmpeg", ffArgs, { timeout: 300_000 });
        producedOut = fs.existsSync(outPath) && fs.statSync(outPath).size > 2048;
      }
    } catch (err) {
      lastErr = err;
    }

    // Strategy 2: ANDROID client direct muxed progressive MP4 (itag 18 — single fast HTTP 200 stream!)
    if (!producedOut) {
      try {
        const andInfo = await yt.getBasicInfo(videoId, { client: "ANDROID" });
        const muxed = (andInfo.streaming_data?.formats || []).find(
          (f) => typeof f.url === "string" && f.url.length > 0
        );
        if (!muxed?.url) {
          throw new Error("ANDROID client returned no direct muxed stream URL.");
        }
        await downloadUrlToTempFile(muxed.url, rawMuxPath, ANDROID_UA);
        const ffArgs: string[] = ["-y"];
        if (startSec > 0) ffArgs.push("-ss", String(startSec));
        ffArgs.push("-i", rawMuxPath);
        if (endSec && endSec > startSec) {
          ffArgs.push("-t", String(Math.max(0.5, endSec - startSec)));
        }
        if (audioOnly) {
          ffArgs.push("-vn", "-c:a", "aac", "-b:a", "128k", "-movflags", "+faststart", outPath);
        } else if (needsCrop) {
          ffArgs.push(
            "-vf",
            cropFilters[cropAspect],
            "-c:v",
            "libx264",
            "-preset",
            "veryfast",
            "-crf",
            "23",
            "-c:a",
            "aac",
            "-b:a",
            "128k",
            "-movflags",
            "+faststart",
            outPath
          );
        } else if (needsTrim) {
          ffArgs.push(
            "-c:v",
            "libx264",
            "-preset",
            "veryfast",
            "-crf",
            "23",
            "-c:a",
            "aac",
            "-b:a",
            "128k",
            "-movflags",
            "+faststart",
            outPath
          );
        } else {
          ffArgs.push("-c", "copy", "-movflags", "+faststart", outPath);
        }
        try {
          await execFileAsync("ffmpeg", ffArgs, { timeout: 300_000 });
        } catch {
          if (!audioOnly) fs.copyFileSync(rawMuxPath, outPath);
          else throw new Error("ffmpeg audio extraction failed.");
        }
        producedOut = fs.existsSync(outPath) && fs.statSync(outPath).size > 2048;
      } catch (err) {
        lastErr = err;
      }
    }
  } finally {
    cleanupTemps();
  }

  if (!producedOut || !fs.existsSync(outPath)) {
    const detail = lastErr instanceof Error ? lastErr.message : String(lastErr || "");
    throw new Error(
      `Could not download real video stream for YouTube ID ${videoId}: ${detail || "video may be private, age-restricted, or region-locked."}`
    );
  }

  const stat = fs.statSync(outPath);
  const probe = await probeMediaFile(outPath);

  // Filter transcript to the clipped range if trimmed
  let clippedTranscript = inspect.transcript;
  if (startSec > 0 || endSec) {
    const maxEnd = endSec || inspect.durationSec || 999999;
    clippedTranscript = inspect.transcript
      .filter((s) => s.start + s.dur >= startSec && s.start <= maxEnd)
      .map((s) => ({
        start: Math.max(0, Math.round((s.start - startSec) * 100) / 100),
        dur: s.dur,
        text: s.text,
      }));
  }

  return {
    videoId,
    title: inspect.title,
    channel: inspect.channel,
    thumbnail: inspect.thumbnail,
    fullDurationSec: inspect.durationSec || probe.duration,
    clippedDurationSec: probe.duration || (endSec ? endSec - startSec : inspect.durationSec),
    startSec,
    endSec,
    kind: audioOnly ? "audio" : "video",
    mimeType: audioOnly ? "audio/mp4" : "video/mp4",
    ext: outExt,
    filePath: outPath,
    size: stat.size,
    width: probe.width,
    height: probe.height,
    transcript: clippedTranscript,
    fullTranscriptText: clippedTranscript.map((s) => s.text).join(" "),
  };
}

export async function extractDocumentTextFromBuffer(
  buf: Buffer,
  fileName: string,
  mimeType: string
): Promise<{ text: string; format: string }> {
  const ext = path.extname(fileName || "").toLowerCase();
  // Office Open XML (.docx, .pptx, .xlsx) via python3 stdlib zipfile + ElementTree
  if (
    ext === ".docx" ||
    ext === ".pptx" ||
    ext === ".xlsx" ||
    /wordprocessingml|presentationml|spreadsheetml/i.test(mimeType)
  ) {
    const tmpFile = path.join(
      os.tmpdir(),
      `doc_${Date.now()}_${crypto.randomBytes(4).toString("hex")}${ext || ".zip"}`
    );
    fs.writeFileSync(tmpFile, buf);
    const pyScript = `
import sys, zipfile, xml.etree.ElementTree as ET
path = sys.argv[1]
out = []
with zipfile.ZipFile(path, 'r') as z:
    names = sorted(z.namelist())
    if 'word/document.xml' in names:
        root = ET.fromstring(z.read('word/document.xml'))
        for p in root.iter():
            if p.tag.endswith('}p'):
                txt = ''.join(t.text or '' for t in p.iter() if t.tag.endswith('}t'))
                if txt.strip():
                    out.append(txt.strip())
    elif any(n.startswith('ppt/slides/slide') and n.endswith('.xml') for n in names):
        slides = [n for n in names if n.startswith('ppt/slides/slide') and n.endswith('.xml')]
        for idx, sn in enumerate(slides, 1):
            root = ET.fromstring(z.read(sn))
            lines = [t.text.strip() for t in root.iter() if t.tag.endswith('}t') and t.text and t.text.strip()]
            if lines:
                out.append(f"--- Slide {idx} ---\\n" + "\\n".join(lines))
    elif 'xl/sharedStrings.xml' in names or any(n.startswith('xl/worksheets/sheet') for n in names):
        shared = []
        if 'xl/sharedStrings.xml' in names:
            sroot = ET.fromstring(z.read('xl/sharedStrings.xml'))
            for si in sroot.iter():
                if si.tag.endswith('}si'):
                    shared.append(''.join(t.text or '' for t in si.iter() if t.tag.endswith('}t')))
        sheets = [n for n in names if n.startswith('xl/worksheets/sheet') and n.endswith('.xml')]
        for idx, sh in enumerate(sheets, 1):
            root = ET.fromstring(z.read(sh))
            rows = []
            for row in root.iter():
                if row.tag.endswith('}row'):
                    vals = []
                    for c in row:
                        t_attr = c.attrib.get('t', '')
                        v_el = next((ch for ch in c if ch.tag.endswith('}v')), None)
                        if v_el is not None and v_el.text is not None:
                            if t_attr == 's' and v_el.text.isdigit() and int(v_el.text) < len(shared):
                                vals.append(shared[int(v_el.text)])
                            else:
                                vals.append(v_el.text)
                    if vals:
                        rows.append(' | '.join(vals))
            if rows:
                out.append(f"--- Sheet {idx} ---\\n" + "\\n".join(rows[:200]))
print("\\n".join(out)[:32000])
`;
    try {
      const { stdout } = await execFileAsync("python3", ["-c", pyScript, tmpFile], {
        timeout: 15_000,
      });
      return { text: (stdout || "").trim(), format: ext.replace(".", "").toUpperCase() || "OFFICE" };
    } finally {
      try {
        if (fs.existsSync(tmpFile)) fs.unlinkSync(tmpFile);
      } catch {
        // ignore
      }
    }
  }

  // Plain text / code / markdown / CSV / JSON / SRT / VTT / HTML
  const text = buf.toString("utf8").replace(/\u0000/g, "").slice(0, 32_000);
  return { text, format: ext.replace(".", "").toUpperCase() || "TEXT" };
}
