import {
  GoogleGenAI,
  ThinkingLevel,
  Type,
  type Content,
  type FunctionDeclaration,
  type Part,
} from "@google/genai";

export const TEXT_MODELS = [
  "gemini-4-hydrogen",
  "gemini-4-carbon",
  "gemini-4-argon",
  "gemini-3.1-flash-lite",
  "gemini-flash-latest",
  "gemini-flash-lite-latest",
] as const;

export const IMAGE_MODELS = [
  "gemini-3.1-flash-lite-image",
  "gemini-nano-banana-2.1",
  "gemini-3-pro-image",
] as const;

export const TTS_MODELS = [
  "gemini-3.8-flash-tts",
  "gemini-3.8-flash-lite-tts",
] as const;

export const TRANSCRIBE_MODEL = "gemini-3.5-transcribe";

export const VOICES = [
  "Kore",
  "Puck",
  "Charon",
  "Fenrir",
  "Aoede",
  "Zephyr",
] as const;

export interface ClonedVoiceProfile {
  id: string;
  name: string;
  closestBaseVoice: string;
  voicePersonaStyle: string;
  detectedLanguage: string;
  sampleTranscript: string;
  toneSummary: string;
  createdAt: number;
}

let cachedKey: string | undefined;
let cachedAi: GoogleGenAI | null = null;

export function getAiClient(): GoogleGenAI {
  const apiKey = (process.env.GEMINI_API_KEY || "").trim();
  if (!apiKey) {
    throw new Error(
      "GEMINI_API_KEY is not configured on the server. Add it in the Settings > Secrets panel."
    );
  }
  if (!cachedAi || cachedKey !== apiKey) {
    cachedKey = apiKey;
    cachedAi = new GoogleGenAI({
      apiKey,
      apiVersion: "v1beta",
      httpOptions: {
        headers: {
          "User-Agent": "aistudio-build",
        },
      },
    });
  }
  return cachedAi;
}

export function pickAllowedModel(
  requested: unknown,
  allowed: readonly string[],
  fallback: string
): string {
  if (typeof requested === "string" && allowed.includes(requested)) {
    return requested;
  }
  return fallback;
}

export function pickVoice(requested: unknown): string {
  if (
    typeof requested === "string" &&
    (VOICES as readonly string[]).includes(requested)
  ) {
    return requested;
  }
  return "Kore";
}

export function isGemini4(model: string): boolean {
  return model.startsWith("gemini-4-");
}

export function isGemini3(model: string): boolean {
  return model.startsWith("gemini-3");
}

export function buildThinkingConfig(model: string): Record<string, unknown> {
  if (isGemini4(model) || isGemini3(model)) {
    return {
      includeThoughts: true,
      thinkingLevel: ThinkingLevel.MEDIUM,
    };
  }
  // gemini-flash-latest / gemini-flash-lite-latest aliases
  return {
    includeThoughts: true,
  };
}

export const TEXT_FALLBACK_ORDER = [
  "gemini-3.1-flash-lite",
  "gemini-flash-latest",
  "gemini-flash-lite-latest",
  "gemini-4-hydrogen",
  "gemini-4-carbon",
] as const;

export const IMAGE_FALLBACK_ORDER = [
  "gemini-3.1-flash-lite-image",
  "gemini-nano-banana-2.1",
  "gemini-3-pro-image",
] as const;

export const TTS_FALLBACK_ORDER = [
  "gemini-3.8-flash-tts",
  "gemini-3.8-flash-lite-tts",
] as const;

export function isModelFallbackError(err: unknown): boolean {
  const msg = err instanceof Error ? err.message : String(err || "");
  return /429|RESOURCE_EXHAUSTED|quota|rate.?limit|503|UNAVAILABLE|overloaded|high demand|NOT_FOUND|404|model.*not.*found/i.test(
    msg
  );
}

export function buildModelChain(
  primary: string,
  fallbacks: readonly string[]
): string[] {
  const seen = new Set<string>();
  const out: string[] = [];
  for (const m of [primary, ...fallbacks]) {
    if (m && !seen.has(m)) {
      seen.add(m);
      out.push(m);
    }
  }
  return out;
}

export async function withModelFallback<T>(
  primary: string,
  fallbacks: readonly string[],
  fn: (model: string) => Promise<T>
): Promise<{ result: T; modelUsed: string }> {
  const chain = buildModelChain(primary, fallbacks);
  let lastErr: unknown;
  for (let i = 0; i < chain.length; i++) {
    const m = chain[i];
    try {
      const result = await fn(m);
      return { result, modelUsed: m };
    } catch (err) {
      lastErr = err;
      if (!isModelFallbackError(err) || i === chain.length - 1) {
        throw err;
      }
    }
  }
  throw lastErr;
}

export async function withRetry<T>(
  fn: () => Promise<T>,
  attempts = 2
): Promise<T> {
  let lastErr: unknown;
  for (let i = 0; i < attempts; i++) {
    try {
      return await fn();
    } catch (err) {
      lastErr = err;
      const msg = err instanceof Error ? err.message : String(err);
      // Do NOT burn retries on hard 429 quota errors so withModelFallback switches immediately
      if (/429|RESOURCE_EXHAUSTED|quota/i.test(msg)) throw err;
      const retryable =
        /503|502|500|UNAVAILABLE|overloaded|high demand|try again later/i.test(
          msg
        );
      if (!retryable || i === attempts - 1) throw err;
      await new Promise((r) => setTimeout(r, 400 * (i + 1)));
    }
  }
  throw lastErr;
}

export function formatGeminiError(err: unknown): {
  status: number;
  message: string;
} {
  let message =
    err instanceof Error ? err.message : String(err || "Gemini API error");

  for (let depth = 0; depth < 2; depth++) {
    const trimmed = message.trim();
    const jsonStart = trimmed.indexOf("{");
    if (jsonStart < 0) break;
    try {
      const parsed = JSON.parse(trimmed.slice(jsonStart));
      if (typeof parsed?.error?.message === "string" && parsed.error.message) {
        message = parsed.error.message;
        continue;
      }
      if (typeof parsed?.message === "string" && parsed.message) {
        message = parsed.message;
        continue;
      }
    } catch {
      break;
    }
    break;
  }

  if (/GEMINI_API_KEY is not configured/i.test(message)) {
    return { status: 503, message };
  }
  if (/API_KEY_INVALID|PERMISSION_DENIED|403|401/i.test(message)) {
    return {
      status: 403,
      message:
        message +
        " Check your GEMINI_API_KEY in the Settings > Secrets panel.",
    };
  }
  if (/RESOURCE_EXHAUSTED|429|quota/i.test(message)) {
    return { status: 429, message };
  }
  if (/UNAVAILABLE|503|high demand|overloaded/i.test(message)) {
    return { status: 503, message };
  }
  if (/NOT_FOUND|404/i.test(message)) {
    return { status: 404, message };
  }
  if (/INVALID_ARGUMENT|400/i.test(message)) {
    return { status: 400, message };
  }
  return { status: 500, message };
}

export function parseDataUrl(
  dataUrl: string
): { mimeType: string; data: string } | null {
  if (!dataUrl || !dataUrl.startsWith("data:")) return null;
  const comma = dataUrl.indexOf(",");
  if (comma < 0) return null;
  const head = dataUrl.slice(5, comma);
  const mimeType = (head.split(";")[0] || "application/octet-stream").trim();
  const data = dataUrl.slice(comma + 1);
  if (!data) return null;
  return { mimeType, data };
}

export function sanitizeContents(rawContents: unknown): Content[] {
  if (!Array.isArray(rawContents)) return [];
  const out: Content[] = [];
  for (const item of rawContents) {
    if (!item || typeof item !== "object") continue;
    const obj = item as { role?: unknown; parts?: unknown };
    const role = obj.role === "model" ? "model" : "user";
    const rawParts = Array.isArray(obj.parts) ? obj.parts : [];
    const parts: Part[] = [];
    for (const rp of rawParts) {
      if (!rp || typeof rp !== "object") continue;
      const p = rp as {
        text?: unknown;
        inlineData?: { mimeType?: unknown; data?: unknown };
        inline_data?: { mime_type?: unknown; data?: unknown };
        fileData?: { fileUri?: unknown; mimeType?: unknown };
        file_data?: { file_uri?: unknown; mime_type?: unknown };
      };
      if (typeof p.text === "string" && p.text.length > 0) {
        parts.push({ text: p.text });
      } else if (
        p.inlineData &&
        typeof p.inlineData.data === "string" &&
        typeof p.inlineData.mimeType === "string"
      ) {
        parts.push({
          inlineData: {
            mimeType: p.inlineData.mimeType,
            data: p.inlineData.data,
          },
        });
      } else if (
        p.inline_data &&
        typeof p.inline_data.data === "string" &&
        typeof p.inline_data.mime_type === "string"
      ) {
        parts.push({
          inlineData: {
            mimeType: p.inline_data.mime_type,
            data: p.inline_data.data,
          },
        });
      } else if (
        p.fileData &&
        typeof p.fileData.fileUri === "string" &&
        p.fileData.fileUri.startsWith("https://")
      ) {
        parts.push({
          fileData: {
            fileUri: p.fileData.fileUri,
            mimeType:
              typeof p.fileData.mimeType === "string" && p.fileData.mimeType
                ? p.fileData.mimeType
                : "application/octet-stream",
          },
        });
      } else if (
        p.file_data &&
        typeof p.file_data.file_uri === "string" &&
        p.file_data.file_uri.startsWith("https://")
      ) {
        parts.push({
          fileData: {
            fileUri: p.file_data.file_uri,
            mimeType:
              typeof p.file_data.mime_type === "string" && p.file_data.mime_type
                ? p.file_data.mime_type
                : "application/octet-stream",
          },
        });
      }
    }
    if (parts.length > 0) {
      out.push({ role, parts });
    }
  }
  return out;
}

export function pcmBase64ToWavDataUrl(
  b64: string,
  sampleRate = 24000
): { dataUrl: string; duration: number; wavBuffer: Buffer } {
  const bytes = Buffer.from(b64, "base64");
  const len = bytes.length;
  // Gemini 3.8 unary TTS already returns a complete RIFF WAV file
  if (
    len >= 44 &&
    bytes[0] === 0x52 &&
    bytes[1] === 0x49 &&
    bytes[2] === 0x46 &&
    bytes[3] === 0x46
  ) {
    const byteRate = bytes.readUInt32LE(28) || sampleRate * 2;
    return {
      dataUrl: `data:audio/wav;base64,${b64}`,
      duration: Math.max(0.5, Math.round(((len - 44) / byteRate) * 10) / 10),
      wavBuffer: bytes,
    };
  }
  const numCh = 1;
  const bits = 16;
  const byteRate = (sampleRate * numCh * bits) / 8;
  const blockAlign = (numCh * bits) / 8;
  const header = Buffer.alloc(44);
  header.write("RIFF", 0, "ascii");
  header.writeUInt32LE(36 + len, 4);
  header.write("WAVE", 8, "ascii");
  header.write("fmt ", 12, "ascii");
  header.writeUInt32LE(16, 16);
  header.writeUInt16LE(1, 20);
  header.writeUInt16LE(numCh, 22);
  header.writeUInt32LE(sampleRate, 24);
  header.writeUInt32LE(byteRate, 28);
  header.writeUInt16LE(blockAlign, 32);
  header.writeUInt16LE(bits, 34);
  header.write("data", 36, "ascii");
  header.writeUInt32LE(len, 40);

  const wav = Buffer.concat([header, bytes]);
  return {
    dataUrl: `data:audio/wav;base64,${wav.toString("base64")}`,
    duration: Math.max(0.5, Math.round((len / byteRate) * 10) / 10),
    wavBuffer: wav,
  };
}

export async function uploadFileToGemini(
  filePath: string,
  mimeType: string,
  displayName?: string
): Promise<{
  fileUri: string;
  mimeType: string;
  name: string;
  expiresAt: number;
}> {
  const ai = getAiClient();
  const uploaded = await ai.files.upload({
    file: filePath,
    config: {
      mimeType: mimeType || "application/octet-stream",
      displayName: displayName ? displayName.slice(0, 120) : undefined,
    },
  });

  if (!uploaded?.name) {
    throw new Error("Gemini Files API did not return a file handle.");
  }

  let current = uploaded;
  const deadline = Date.now() + 180_000;
  while (current.state === "PROCESSING" && Date.now() < deadline) {
    await new Promise((r) => setTimeout(r, 1500));
    current = await ai.files.get({ name: current.name! });
  }

  if (current.state === "FAILED") {
    throw new Error(
      `Gemini failed to process uploaded media (${displayName || mimeType}).`
    );
  }
  if (!current.uri) {
    throw new Error("Gemini file upload finished without a URI.");
  }

  return {
    fileUri: current.uri,
    mimeType: current.mimeType || mimeType || "application/octet-stream",
    name: current.name || "",
    expiresAt: Date.now() + 46 * 3600 * 1000,
  };
}

export async function generateGeminiImage(opts: {
  model?: unknown;
  prompt: string;
  refDataUrl?: string | null;
  refPart?: Part | null;
  aspect?: string;
  webSearch?: boolean;
}): Promise<{ dataUrl: string; mimeType: string; buffer: Buffer }> {
  const model = pickAllowedModel(
    opts.model,
    IMAGE_MODELS,
    "gemini-3.1-flash-lite-image"
  );
  const prompt = (opts.prompt || "Cinematic b-roll frame").trim();
  const parts: Part[] = [];
  if (opts.refPart && (opts.refPart.inlineData || opts.refPart.fileData)) {
    parts.push(opts.refPart);
  } else if (typeof opts.refDataUrl === "string") {
    const parsed = parseDataUrl(opts.refDataUrl);
    if (parsed) {
      parts.push({
        inlineData: {
          mimeType: parsed.mimeType,
          data: parsed.data,
        },
      });
    }
  }
  parts.push({ text: prompt });

  const allowedRatios = ["1:1", "3:4", "4:3", "9:16", "16:9"];
  const aspectRatio =
    typeof opts.aspect === "string" && allowedRatios.includes(opts.aspect)
      ? opts.aspect
      : "16:9";

  const ai = getAiClient();
  const baseConfig: Record<string, unknown> = {
    responseModalities: ["IMAGE", "TEXT"],
    imageConfig: { aspectRatio },
  };
  if (opts.webSearch) {
    baseConfig.tools = [{ googleSearch: {} }];
  }

  const { result: response } = await withModelFallback(
    model,
    IMAGE_FALLBACK_ORDER,
    async (activeModel) => {
      try {
        return await withRetry(() =>
          ai.models.generateContent({
            model: activeModel,
            contents: { parts },
            config: baseConfig,
          })
        );
      } catch (err) {
        const msg = err instanceof Error ? err.message : String(err);
        if (/imageConfig|aspectRatio|Unknown name|googleSearch|tools/i.test(msg)) {
          return await withRetry(() =>
            ai.models.generateContent({
              model: activeModel,
              contents: { parts },
              config: {
                responseModalities: ["IMAGE", "TEXT"],
              },
            })
          );
        }
        throw err;
      }
    }
  );

  const respParts = response.candidates?.[0]?.content?.parts ?? [];
  for (const part of respParts) {
    if (part.inlineData?.data) {
      const mimeType = part.inlineData.mimeType || "image/png";
      const buffer = Buffer.from(part.inlineData.data, "base64");
      return {
        dataUrl: `data:${mimeType};base64,${part.inlineData.data}`,
        mimeType,
        buffer,
      };
    }
  }

  const fallbackText = respParts
    .map((p) => p.text || "")
    .join(" ")
    .trim();
  throw new Error(fallbackText || "Image model did not return an image.");
}

export async function generateGeminiTts(opts: {
  model?: unknown;
  text: string;
  voice?: unknown;
  style?: string;
  language?: string;
}): Promise<{
  dataUrl: string;
  duration: number;
  voice: string;
  wavBuffer: Buffer;
}> {
  const cleanText = String(opts.text || "").trim();
  if (!cleanText) {
    throw new Error("Enter voiceover script text first.");
  }

  const hasCustomStyle = Boolean(opts.style && opts.style.trim());
  const defaultModel = hasCustomStyle
    ? "gemini-3.8-flash-tts"
    : "gemini-3.8-flash-lite-tts";
  const model = pickAllowedModel(opts.model, TTS_MODELS, defaultModel);
  const voice = pickVoice(opts.voice);
  const ai = getAiClient();

  const styleParts: string[] = [];
  if (opts.style && opts.style.trim()) styleParts.push(opts.style.trim());
  if (
    opts.language &&
    opts.language.trim() &&
    !/auto|original/i.test(opts.language)
  ) {
    styleParts.push(`Speak naturally in ${opts.language.trim()}`);
  }
  const stylePrompt = styleParts.join(". ");

  const buildPart = (withMeta: boolean): Record<string, unknown> => {
    if (withMeta && stylePrompt && model.startsWith("gemini-3.8-")) {
      return {
        text: cleanText,
        speechMetadata: {
          style: stylePrompt,
        },
      };
    }
    if (stylePrompt && !withMeta) {
      return {
        text: `[Speaking style: ${stylePrompt}]\n${cleanText}`,
      };
    }
    return { text: cleanText };
  };

  const callTts = async (useModel: string, withMeta: boolean) => {
    return await withRetry(() =>
      ai.models.generateContent({
        model: useModel,
        contents: [{ role: "user", parts: [buildPart(withMeta) as Part] }],
        config: {
          responseModalities: ["AUDIO"],
          speechConfig: {
            voiceConfig: {
              prebuiltVoiceConfig: { voiceName: voice },
            },
          },
        },
      })
    );
  };

  const { result: response } = await withModelFallback(
    model,
    TTS_FALLBACK_ORDER,
    async (activeModel) => {
      try {
        return await callTts(activeModel, true);
      } catch (err) {
        const msg = err instanceof Error ? err.message : String(err);
        if (/speechMetadata|Unknown name|INVALID_ARGUMENT/i.test(msg)) {
          return await callTts(activeModel, false);
        }
        throw err;
      }
    }
  );

  const respParts = response.candidates?.[0]?.content?.parts ?? [];
  for (const part of respParts) {
    if (part.inlineData?.data) {
      const mime = part.inlineData.mimeType || "audio/L16;rate=24000";
      const rateMatch = mime.match(/rate=(\d+)/i);
      const sampleRate = rateMatch ? Number(rateMatch[1]) : 24000;
      const wav = pcmBase64ToWavDataUrl(part.inlineData.data, sampleRate);
      return {
        dataUrl: wav.dataUrl,
        duration: wav.duration,
        voice,
        wavBuffer: wav.wavBuffer,
      };
    }
  }

  throw new Error("TTS model returned no audio.");
}

const VOICE_CLONE_SCHEMA = {
  type: Type.OBJECT,
  properties: {
    closestBaseVoice: {
      type: Type.STRING,
      description:
        "Pick the closest matching base voice from: Kore, Puck, Charon, Fenrir, Aoede, Zephyr.",
    },
    voicePersonaStyle: {
      type: Type.STRING,
      description:
        "Detailed natural-language voice design prompt capturing pitch, timbre, cadence, accent, pacing, breathiness, warmth, energy, and vocal quirks so a TTS voice design model faithfully mirrors this speaker.",
    },
    detectedLanguage: {
      type: Type.STRING,
      description: "Primary spoken language and regional accent detected.",
    },
    sampleTranscript: {
      type: Type.STRING,
      description: "Exact transcript of what the speaker says in the sample.",
    },
    toneSummary: {
      type: Type.STRING,
      description: "Short 4-8 word label describing this voice.",
    },
  },
  required: [
    "closestBaseVoice",
    "voicePersonaStyle",
    "detectedLanguage",
    "sampleTranscript",
    "toneSummary",
  ],
};

export async function analyzeVoiceForCloning(opts: {
  mediaPart: Part;
  name?: string;
}): Promise<ClonedVoiceProfile> {
  const ai = getAiClient();
  const prompt = [
    "Listen carefully to the human voice in this audio/video clip and create a precise Voice Design clone profile.",
    "Analyze vocal pitch, resonance, gender presentation, age range, regional accent, speaking speed, rhythm, pauses, breath texture, and emotional delivery.",
    `Choose closestBaseVoice strictly from: ${VOICES.join(", ")}.`,
    "Write voicePersonaStyle as a rich, actionable voice direction instruction (2-3 sentences) so Gemini Voice Design TTS mirrors this speaker closely in any language.",
  ].join(" ");

  const { result: response } = await withModelFallback(
    "gemini-4-hydrogen",
    TEXT_FALLBACK_ORDER,
    (activeModel) =>
      withRetry(() =>
        ai.models.generateContent({
          model: activeModel,
          contents: [{ role: "user", parts: [opts.mediaPart, { text: prompt }] }],
          config: {
            responseMimeType: "application/json",
            responseSchema: VOICE_CLONE_SCHEMA,
          },
        })
      )
  );

  const raw = (response.text ?? "{}")
    .trim()
    .replace(/^```json\s*/i, "")
    .replace(/```$/, "")
    .trim();
  const parsed = JSON.parse(raw) as Partial<ClonedVoiceProfile>;

  return {
    id: `voice_${Date.now().toString(36)}_${Math.random().toString(36).slice(2, 6)}`,
    name:
      (opts.name && opts.name.trim()) ||
      parsed.toneSummary ||
      "Cloned Voice",
    closestBaseVoice: pickVoice(parsed.closestBaseVoice),
    voicePersonaStyle:
      parsed.voicePersonaStyle ||
      "Natural conversational voice matching the reference speaker.",
    detectedLanguage: parsed.detectedLanguage || "Auto-detected",
    sampleTranscript: parsed.sampleTranscript || "",
    toneSummary: parsed.toneSummary || "Custom cloned voice",
    createdAt: Date.now(),
  };
}

const TRANSCRIPT_SCHEMA = {
  type: Type.OBJECT,
  properties: {
    detectedLanguage: {
      type: Type.STRING,
      description: "Primary language(s) spoken in the media.",
    },
    fullTranscript: {
      type: Type.STRING,
      description: "Clean full verbatim transcript in the original spoken language.",
    },
    translatedText: {
      type: Type.STRING,
      description:
        "Full translation into the requested target language (or same as fullTranscript if no translation requested).",
    },
    segments: {
      type: Type.ARRAY,
      items: {
        type: Type.OBJECT,
        properties: {
          start: { type: Type.NUMBER, description: "Start time in seconds." },
          dur: {
            type: Type.NUMBER,
            description: "Segment duration in seconds (0.8 to 6).",
          },
          text: {
            type: Type.STRING,
            description:
              "Subtitle line in the requested output language (translated if targetLanguage was specified, otherwise original).",
          },
          originalText: {
            type: Type.STRING,
            description: "Original spoken text for this segment.",
          },
          speaker: {
            type: Type.STRING,
            description: "Speaker label if discernible (e.g. Speaker 1).",
          },
        },
        required: ["start", "dur", "text"],
      },
    },
  },
  required: ["detectedLanguage", "fullTranscript", "translatedText", "segments"],
};

export interface TranscriptResult {
  detectedLanguage: string;
  fullTranscript: string;
  translatedText: string;
  segments: Array<{
    start: number;
    dur: number;
    text: string;
    originalText?: string;
    speaker?: string;
  }>;
}

export async function transcribeAndTranslateMedia(opts: {
  mediaPart: Part;
  targetLanguage?: string;
  totalDur?: number;
}): Promise<TranscriptResult> {
  const ai = getAiClient();
  const targetLang = (opts.targetLanguage || "").trim();
  const wantsTranslation =
    Boolean(targetLang) && !/^(auto|original|none)$/i.test(targetLang);

  // Step 1: High-accuracy speech-to-text with gemini-3.5-transcribe (with fast timeout guard)
  let rawTranscript = "";
  try {
    const trPromise = ai.models.generateContent({
      model: TRANSCRIBE_MODEL,
      contents: [
        {
          role: "user",
          parts: [
            opts.mediaPart,
            {
              text: "Transcribe every spoken word in this media verbatim in its original language(s). Preserve natural punctuation.",
            },
          ],
        },
      ],
    });
    const trResp = await Promise.race([
      trPromise,
      new Promise<null>((resolve) => setTimeout(() => resolve(null), 10_000)),
    ]);
    if (trResp) rawTranscript = (trResp.text || "").trim();
  } catch {
    // If media container isn't accepted directly by audio-only transcribe,
    // Step 2 below still watches & listens directly with gemini-4-hydrogen.
    rawTranscript = "";
  }

  // Step 2: Multimodal timestamped alignment + multilingual translation via gemini-4-hydrogen
  const durHint =
    opts.totalDur && opts.totalDur > 0
      ? `Total media duration is approximately ${opts.totalDur.toFixed(1)} seconds.`
      : "";
  const alignPrompt = [
    "Listen closely to the attached audio/video.",
    rawTranscript
      ? `Reference verbatim transcript from speech recognizer:\n"""\n${rawTranscript}\n"""`
      : "Transcribe all spoken dialogue accurately in its original language(s).",
    durHint,
    wantsTranslation
      ? `Translate the transcript and every timed subtitle segment faithfully into ${targetLang}. Put the ${targetLang} text in each segment's "text" field and the original spoken text in "originalText".`
      : `Keep each segment's "text" field in the original spoken language.`,
    "Break into clean, readable timed subtitle segments (1.2s–4.5s each) synchronized accurately to when words are spoken.",
  ]
    .filter(Boolean)
    .join("\n\n");

  const { result: aligned } = await withModelFallback(
    "gemini-4-hydrogen",
    TEXT_FALLBACK_ORDER,
    (activeModel) =>
      withRetry(() =>
        ai.models.generateContent({
          model: activeModel,
          contents: [{ role: "user", parts: [opts.mediaPart, { text: alignPrompt }] }],
          config: {
            responseMimeType: "application/json",
            responseSchema: TRANSCRIPT_SCHEMA,
          },
        })
      )
  );

  const raw = (aligned.text ?? "{}")
    .trim()
    .replace(/^```json\s*/i, "")
    .replace(/```$/, "")
    .trim();
  const parsed = JSON.parse(raw) as Partial<TranscriptResult>;

  const segments = Array.isArray(parsed.segments)
    ? parsed.segments
        .filter((s) => s && typeof s.text === "string" && s.text.trim())
        .map((s) => ({
          start: Math.max(0, Number(s.start) || 0),
          dur: Math.max(0.6, Number(s.dur) || 2.5),
          text: String(s.text).trim(),
          originalText: s.originalText ? String(s.originalText).trim() : undefined,
          speaker: s.speaker ? String(s.speaker).trim() : undefined,
        }))
    : [];

  return {
    detectedLanguage: parsed.detectedLanguage || "Unknown",
    fullTranscript: parsed.fullTranscript || rawTranscript || "",
    translatedText:
      parsed.translatedText || parsed.fullTranscript || rawTranscript || "",
    segments,
  };
}

const IMAGE_TO_PROMPT_SCHEMA = {
  type: Type.OBJECT,
  properties: {
    masterPrompt: {
      type: Type.STRING,
      description:
        "Comprehensive, production-ready generation prompt capturing every visual detail, subject, pose, clothing, setting, lighting, camera/lens, textures, palette, typography, and atmosphere.",
    },
    shortPrompt: {
      type: Type.STRING,
      description: "Concise 1-2 sentence version of the prompt.",
    },
    subjectBreakdown: {
      type: Type.STRING,
      description:
        "Detailed forensic description of primary & secondary subjects, expressions, poses, garments, props, and spatial placement.",
    },
    composition: {
      type: Type.STRING,
      description: "Framing, rule-of-thirds, depth layers, foreground/midground/background geometry.",
    },
    lighting: {
      type: Type.STRING,
      description: "Key/fill/rim light directions, color temperature, shadows, specular highlights, and atmospheric glow.",
    },
    camera: {
      type: Type.STRING,
      description: "Estimated focal length, aperture/DOF, angle, lens character, grain/film stock.",
    },
    colorPalette: {
      type: Type.STRING,
      description: "Dominant colors, accent hues, contrast, and tonal grading.",
    },
    typography: {
      type: Type.STRING,
      description: "Any visible text, font style, placement, hierarchy, or 'None' if pure imagery.",
    },
    mood: {
      type: Type.STRING,
      description: "Overall emotional tone, genre, and aesthetic vibe.",
    },
    styleTags: {
      type: Type.ARRAY,
      items: { type: Type.STRING },
      description: "6-10 concise style keywords.",
    },
    negativePrompt: {
      type: Type.STRING,
      description: "Recommended elements to avoid when recreating or iterating on this look.",
    },
  },
  required: [
    "masterPrompt",
    "shortPrompt",
    "subjectBreakdown",
    "composition",
    "lighting",
    "camera",
    "colorPalette",
    "typography",
    "mood",
    "styleTags",
    "negativePrompt",
  ],
};

export interface ImageToPromptResult {
  masterPrompt: string;
  shortPrompt: string;
  subjectBreakdown: string;
  composition: string;
  lighting: string;
  camera: string;
  colorPalette: string;
  typography: string;
  mood: string;
  styleTags: string[];
  negativePrompt: string;
  thoughts: string;
}

export async function analyzeImageToPrompt(opts: {
  imageDataUrl: string;
  focusNotes?: string;
  model?: unknown;
}): Promise<ImageToPromptResult> {
  const parsedImg = parseDataUrl(opts.imageDataUrl);
  if (!parsedImg) {
    throw new Error("Upload a valid image first to analyze.");
  }
  const model = pickAllowedModel(opts.model, TEXT_MODELS, "gemini-4-hydrogen");
  const ai = getAiClient();

  const prompt = [
    "Take your time and perform an exhaustive, forensic visual deconstruction of this image.",
    "Inspect EVERY layer carefully before writing: primary and secondary subjects, micro-expressions, posture, wardrobe, textures, material finishes, foreground/midground/background elements, exact spatial composition, lighting direction/softness/color temperature, shadows and reflections, camera angle, focal length, depth of field, color grading, any visible text or poster typography, and emotional atmosphere.",
    opts.focusNotes && opts.focusNotes.trim()
      ? `Special user focus: ${opts.focusNotes.trim()}`
      : "",
    "Synthesize everything into a vivid, faithful, high-precision masterPrompt that an AI image generator can use to recreate or iterate on this exact visual standard.",
  ]
    .filter(Boolean)
    .join("\n\n");

  const { result: response } = await withModelFallback(
    model,
    TEXT_FALLBACK_ORDER,
    async (activeModel) => {
      const activeConfig: Record<string, unknown> = {
        responseMimeType: "application/json",
        responseSchema: IMAGE_TO_PROMPT_SCHEMA,
      };
      if (isGemini4(activeModel) || isGemini3(activeModel)) {
        activeConfig.thinkingConfig = {
          includeThoughts: true,
          thinkingLevel: ThinkingLevel.HIGH,
        };
      }
      try {
        return await withRetry(() =>
          ai.models.generateContent({
            model: activeModel,
            contents: [{ role: "user", parts: [{ inlineData: parsedImg }, { text: prompt }] }],
            config: activeConfig,
          })
        );
      } catch (err) {
        const msg = err instanceof Error ? err.message : String(err);
        if (/thinkingConfig|thinkingLevel|includeThoughts/i.test(msg)) {
          delete activeConfig.thinkingConfig;
          return await withRetry(() =>
            ai.models.generateContent({
              model: activeModel,
              contents: [{ role: "user", parts: [{ inlineData: parsedImg }, { text: prompt }] }],
              config: activeConfig,
            })
          );
        }
        throw err;
      }
    }
  );

  let thoughts = "";
  const respParts = response.candidates?.[0]?.content?.parts || [];
  for (const rawPart of respParts) {
    const p = rawPart as Part & { thought?: boolean };
    if (p.thought && typeof p.text === "string") thoughts += p.text;
  }

  const raw = (response.text ?? "{}")
    .trim()
    .replace(/^```json\s*/i, "")
    .replace(/```$/, "")
    .trim();
  const parsed = JSON.parse(raw) as Partial<ImageToPromptResult>;
  return {
    masterPrompt: parsed.masterPrompt || "",
    shortPrompt: parsed.shortPrompt || "",
    subjectBreakdown: parsed.subjectBreakdown || "",
    composition: parsed.composition || "",
    lighting: parsed.lighting || "",
    camera: parsed.camera || "",
    colorPalette: parsed.colorPalette || "",
    typography: parsed.typography || "None",
    mood: parsed.mood || "",
    styleTags: Array.isArray(parsed.styleTags) ? parsed.styleTags.map(String) : [],
    negativePrompt: parsed.negativePrompt || "",
    thoughts: thoughts.trim(),
  };
}

const REFINE_PROMPT_SCHEMA = {
  type: Type.OBJECT,
  properties: {
    refinedPrompt: {
      type: Type.STRING,
      description:
        "Master, richly detailed image generation prompt synthesizing the user's concept and all selected artistic/technical settings.",
    },
    explanation: {
      type: Type.STRING,
      description: "Brief note explaining how the concept was elevated and structured.",
    },
    variations: {
      type: Type.ARRAY,
      items: { type: Type.STRING },
      description:
        "Distinct creative prompt variations (same core idea, varied camera/composition/mood nuances) for batch generation.",
    },
    suggestedNegative: {
      type: Type.STRING,
      description: "Concise list of artifacts/clutter to avoid.",
    },
  },
  required: ["refinedPrompt", "explanation", "variations", "suggestedNegative"],
};

export interface RefinePromptResult {
  refinedPrompt: string;
  explanation: string;
  variations: string[];
  suggestedNegative: string;
  thoughts: string;
}

export async function refineImagePrompt(opts: {
  prompt: string;
  refDataUrl?: string | null;
  config?: Record<string, string>;
  batchCount?: number;
  model?: unknown;
}): Promise<RefinePromptResult> {
  const model = pickAllowedModel(opts.model, TEXT_MODELS, "gemini-4-hydrogen");
  const ai = getAiClient();
  const count = Math.max(1, Math.min(4, Math.round(Number(opts.batchCount) || 3)));
  const cfg = opts.config || {};

  const parts: Part[] = [];
  if (typeof opts.refDataUrl === "string") {
    const parsedImg = parseDataUrl(opts.refDataUrl);
    if (parsedImg) {
      parts.push({ inlineData: parsedImg });
    }
  }

  const instructions = [
    "You are an elite creative director and visual prompt architect.",
    "Carefully understand the user's intent, every selected design parameter, and any attached reference image.",
    `User concept: "${(opts.prompt || "").trim()}"`,
    `Selected creative configuration: ${JSON.stringify(cfg)}`,
    `Create 1 cohesive, vivid, publication-grade refinedPrompt AND ${count} distinct batch variations that keep the core subject intact while exploring strong framing, lighting, or layout nuances.`,
    "Do not use buzzword spam; use concrete visual, lighting, material, composition, and typography language.",
  ].join("\n\n");
  parts.push({ text: instructions });

  const { result: response } = await withModelFallback(
    model,
    TEXT_FALLBACK_ORDER,
    async (activeModel) => {
      const activeConfig: Record<string, unknown> = {
        responseMimeType: "application/json",
        responseSchema: REFINE_PROMPT_SCHEMA,
      };
      if (isGemini4(activeModel) || isGemini3(activeModel)) {
        activeConfig.thinkingConfig = {
          includeThoughts: true,
          thinkingLevel: ThinkingLevel.MEDIUM,
        };
      }
      try {
        return await withRetry(() =>
          ai.models.generateContent({
            model: activeModel,
            contents: [{ role: "user", parts }],
            config: activeConfig,
          })
        );
      } catch (err) {
        const msg = err instanceof Error ? err.message : String(err);
        if (/thinkingConfig|thinkingLevel|includeThoughts/i.test(msg)) {
          delete activeConfig.thinkingConfig;
          return await withRetry(() =>
            ai.models.generateContent({
              model: activeModel,
              contents: [{ role: "user", parts }],
              config: activeConfig,
            })
          );
        }
        throw err;
      }
    }
  );

  let thoughts = "";
  const respParts = response.candidates?.[0]?.content?.parts || [];
  for (const rawPart of respParts) {
    const p = rawPart as Part & { thought?: boolean };
    if (p.thought && typeof p.text === "string") thoughts += p.text;
  }

  const raw = (response.text ?? "{}")
    .trim()
    .replace(/^```json\s*/i, "")
    .replace(/```$/, "")
    .trim();
  const parsed = JSON.parse(raw) as Partial<RefinePromptResult>;
  return {
    refinedPrompt: parsed.refinedPrompt || opts.prompt,
    explanation: parsed.explanation || "",
    variations: Array.isArray(parsed.variations)
      ? parsed.variations.map(String).filter(Boolean)
      : [],
    suggestedNegative: parsed.suggestedNegative || "",
    thoughts: thoughts.trim(),
  };
}

export async function buildCaptionsFromText(opts: {
  text: string;
  targetLanguage?: string;
  totalDur?: number;
  instruction?: string;
  model?: unknown;
}): Promise<TranscriptResult> {
  const cleanText = (opts.text || "").trim();
  if (!cleanText) {
    throw new Error("Provide script or subtitle text first.");
  }
  const model = pickAllowedModel(opts.model, TEXT_MODELS, "gemini-4-hydrogen");
  const ai = getAiClient();
  const targetLang = (opts.targetLanguage || "").trim();
  const wantsTranslation =
    Boolean(targetLang) && !/^(auto|original|none)$/i.test(targetLang);

  const durHint =
    opts.totalDur && opts.totalDur > 0
      ? `Fit all timed subtitle segments naturally across 0s to ${opts.totalDur.toFixed(1)}s.`
      : "Estimate natural speaking durations (roughly 2.5 words per second, 1.4s to 4.2s per caption line) sequentially starting at 0s.";

  const prompt = [
    "Convert the following text/script/subtitle document into clean, rhythmic, broadcast-ready timed video captions.",
    durHint,
    wantsTranslation
      ? `Translate every caption line faithfully into ${targetLang}. Put the translated caption in "text" and the original source line in "originalText".`
      : `Keep each caption line in the original language and preserve meaning faithfully.`,
    opts.instruction && opts.instruction.trim()
      ? `Additional pacing/formatting direction: ${opts.instruction.trim()}`
      : "",
    "Preserve speaker labels if present in the source text. Break long sentences into punchy 4-9 word subtitle chunks.",
    `SOURCE TEXT:\n"""\n${cleanText.slice(0, 24000)}\n"""`,
  ]
    .filter(Boolean)
    .join("\n\n");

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
            responseSchema: TRANSCRIPT_SCHEMA,
          },
        })
      )
  );

  const raw = (response.text ?? "{}")
    .trim()
    .replace(/^```json\s*/i, "")
    .replace(/```$/, "")
    .trim();
  const parsed = JSON.parse(raw) as Partial<TranscriptResult>;
  const segments = Array.isArray(parsed.segments)
    ? parsed.segments
        .filter((s) => s && typeof s.text === "string" && s.text.trim())
        .map((s) => ({
          start: Math.max(0, Number(s.start) || 0),
          dur: Math.max(0.6, Number(s.dur) || 2.4),
          text: String(s.text).trim(),
          originalText: s.originalText ? String(s.originalText).trim() : undefined,
          speaker: s.speaker ? String(s.speaker).trim() : undefined,
        }))
    : [];

  return {
    detectedLanguage: parsed.detectedLanguage || "Detected",
    fullTranscript: parsed.fullTranscript || cleanText,
    translatedText: parsed.translatedText || parsed.fullTranscript || cleanText,
    segments,
  };
}

export const CAPTION_SCHEMA = {
  type: Type.ARRAY,
  items: {
    type: Type.OBJECT,
    properties: {
      start: { type: Type.NUMBER, description: "Start time in seconds." },
      dur: {
        type: Type.NUMBER,
        description: "Duration in seconds (1.5 to 3.5).",
      },
      text: { type: Type.STRING, description: "Short 3-7 word caption text." },
    },
    required: ["start", "dur", "text"],
  },
};

export const EDITOR_TOOL_DECLARATIONS: FunctionDeclaration[] = [
  {
    name: "edit_timeline",
    description:
      "Apply one or more direct video-editing operations to the user's active timeline (place media from the library, replace a clip's media in-place, split clips, trim, move across tracks V1/V2/overlay/A1, adjust speed/volume/opacity/transform/mask/transition/fade/color/effects, add text captions/titles, add FX or filter tracks, create/remove extra video layers, or change aspect ratio).",
    parameters: {
      type: Type.OBJECT,
      properties: {
        summary: {
          type: Type.STRING,
          description: "Short human-readable summary of the edits being applied.",
        },
        ops: {
          type: Type.ARRAY,
          description: "Ordered list of timeline edit operations.",
          items: {
            type: Type.OBJECT,
            properties: {
              op: {
                type: Type.STRING,
                description:
                  "Operation type: add_media | replace_clip_media | split_clip | trim_clip | move_clip | delete_clip | duplicate_clip | update_clip | add_text | add_effect | add_filter | add_video_track | delete_video_track | set_aspect | seek",
              },
              clipId: {
                type: Type.STRING,
                description: "Target clip id from the current timeline state.",
              },
              mediaId: {
                type: Type.STRING,
                description:
                  "Project mediaId or generated artifactId (used by add_media and replace_clip_media).",
              },
              atTime: {
                type: Type.NUMBER,
                description: "Timeline timestamp in seconds (used by split_clip).",
              },
              start: {
                type: Type.NUMBER,
                description: "Start time in seconds on the timeline.",
              },
              dur: {
                type: Type.NUMBER,
                description: "Duration in seconds.",
              },
              mediaOffset: {
                type: Type.NUMBER,
                description: "Source media in-point offset in seconds.",
              },
              track: {
                type: Type.STRING,
                description:
                  "Destination track: 'V1' (Cover), 'V2'/'V3' (extra bottom video layer), or 'overlay' (Overlay).",
              },
              text: {
                type: Type.STRING,
                description: "Caption or title text content.",
              },
              name: { type: Type.STRING, description: "Clip label." },
              fx: {
                type: Type.STRING,
                description:
                  "Visual preset: none | pop | noir | warm | cool | glow | fade | blur",
              },
              mask: {
                type: Type.STRING,
                description:
                  "Clip shape mask: none | circle | split | filmstrip | diagonal | diamond | vignette",
              },
              transition: {
                type: Type.STRING,
                description:
                  "Incoming clip transition: cut | fade | flash | zoomIn | slideLeft | glitch | blur",
              },
              speed: { type: Type.NUMBER, description: "Playback speed 0.25–4.0." },
              volume: { type: Type.NUMBER, description: "Audio volume 0–100." },
              opacity: { type: Type.NUMBER, description: "Layer opacity 0–100." },
              scale: { type: Type.NUMBER, description: "Layer scale percentage 20–250." },
              x: { type: Type.NUMBER, description: "Horizontal position 0–100 (%)." },
              y: { type: Type.NUMBER, description: "Vertical position 0–100 (%)." },
              rotation: { type: Type.NUMBER, description: "Rotation degrees -180..180." },
              flipH: { type: Type.BOOLEAN, description: "Flip horizontally." },
              flipV: { type: Type.BOOLEAN, description: "Flip vertically." },
              fadeIn: { type: Type.NUMBER, description: "Fade-in seconds 0–3." },
              fadeOut: { type: Type.NUMBER, description: "Fade-out seconds 0–3." },
              brightness: { type: Type.NUMBER, description: "Brightness 20–200." },
              contrast: { type: Type.NUMBER, description: "Contrast 20–200." },
              saturate: { type: Type.NUMBER, description: "Saturation 0–250." },
              blur: { type: Type.NUMBER, description: "Blur px 0–20." },
              fontSize: { type: Type.NUMBER, description: "Text size px 14–96." },
              color: { type: Type.STRING, description: "Hex text color, e.g. #ffffff." },
              textBg: {
                type: Type.STRING,
                description: "Text background CSS color, e.g. rgba(2,6,23,.72).",
              },
              aspect: {
                type: Type.STRING,
                description: "Canvas aspect ratio: 16:9 | 9:16 | 1:1 | 4:5",
              },
              time: { type: Type.NUMBER, description: "Seek timestamp in seconds." },
            },
            required: ["op"],
          },
        },
      },
      required: ["ops"],
    },
  },
  {
    name: "generate_image",
    description:
      "Generate a high-quality image, thumbnail, b-roll frame, or overlay graphic using Gemini image generation. Can optionally use an existing/attached reference image (refMediaId), place the image onto the timeline, OR replace an existing timeline clip's image/visual directly in-place (replaceClipId).",
    parameters: {
      type: Type.OBJECT,
      properties: {
        prompt: {
          type: Type.STRING,
          description: "Detailed visual prompt describing the image to generate or how to transform the reference image.",
        },
        aspectRatio: {
          type: Type.STRING,
          description: "Aspect ratio: 16:9 | 9:16 | 1:1 | 4:3 | 3:4",
        },
        refMediaId: {
          type: Type.STRING,
          description:
            "Optional mediaId or artifactId of an attached/project image to use as visual, character, or style reference (or pass 'latest' to reference the most recently attached/generated image).",
        },
        replaceClipId: {
          type: Type.STRING,
          description:
            "Optional existing timeline clipId whose visual should be replaced in-place by this newly generated image (preserving its start, duration, track, mask, transition, and FX).",
        },
        webSearch: {
          type: Type.BOOLEAN,
          description:
            "Optional: enable Google Search grounding for real-world visual accuracy.",
        },
        addToTimeline: {
          type: Type.BOOLEAN,
          description: "If true, automatically add the generated image to the timeline (ignored if replaceClipId is set, since replaceClipId updates that clip directly).",
        },
        track: {
          type: Type.STRING,
          description: "Target track if adding to timeline: 'V1', 'V2', or 'overlay'.",
        },
        start: {
          type: Type.NUMBER,
          description: "Timeline start time in seconds.",
        },
        dur: {
          type: Type.NUMBER,
          description: "Clip duration in seconds (default 4).",
        },
      },
      required: ["prompt"],
    },
  },
  {
    name: "generate_voice",
    description:
      "Synthesize natural multilingual speech or voiceover audio using Gemini 3.8 TTS (using either a prebuilt voice or a saved cloned voice profile) and optionally place it onto the Audio (A1) track.",
    parameters: {
      type: Type.OBJECT,
      properties: {
        text: {
          type: Type.STRING,
          description:
            "Script text to speak. Supports any language and optional vocal cues like <breath> or <laugh>.",
        },
        voice: {
          type: Type.STRING,
          description:
            "Prebuilt voice name (Kore, Puck, Charon, Fenrir, Aoede, Zephyr) OR the name/id of a saved cloned voice profile.",
        },
        style: {
          type: Type.STRING,
          description:
            "Voice persona, pacing, accent, and emotional delivery style direction.",
        },
        language: {
          type: Type.STRING,
          description: "Target spoken language (e.g. English, Spanish, French, Japanese, Yoruba).",
        },
        addToTimeline: {
          type: Type.BOOLEAN,
          description: "If true, add generated voiceover clip to Audio (A1) track.",
        },
        start: {
          type: Type.NUMBER,
          description: "Start time in seconds on the timeline.",
        },
      },
      required: ["text"],
    },
  },
  {
    name: "clone_voice",
    description:
      "Listen to a voice inside an attached or project video/audio file, build a reusable cloned voice profile matching that speaker's vocal traits, and optionally synthesize new speech in that cloned voice immediately.",
    parameters: {
      type: Type.OBJECT,
      properties: {
        mediaId: {
          type: Type.STRING,
          description:
            "Optional mediaId from the project media catalog to sample the speaker's voice from (defaults to the active audio/video attached to this turn).",
        },
        profileName: {
          type: Type.STRING,
          description: "Name to save this cloned voice profile under.",
        },
        speakText: {
          type: Type.STRING,
          description:
            "Optional script text to immediately synthesize using the newly cloned voice.",
        },
        language: {
          type: Type.STRING,
          description: "Optional language for the synthesized speech.",
        },
        addToTimeline: {
          type: Type.BOOLEAN,
          description:
            "If speakText is provided and true, place the cloned voiceover onto Audio (A1).",
        },
        start: {
          type: Type.NUMBER,
          description: "Start time in seconds if adding to timeline.",
        },
      },
    },
  },
  {
    name: "transcribe_media",
    description:
      "Transcribe speech from an attached or project video/audio clip with timestamps, optionally translate into another language, and optionally place synced subtitles onto the Text (T1) track.",
    parameters: {
      type: Type.OBJECT,
      properties: {
        mediaId: {
          type: Type.STRING,
          description:
            "Optional mediaId from the project media catalog (defaults to the active video/audio attached to this turn).",
        },
        targetLanguage: {
          type: Type.STRING,
          description:
            "Optional target language to translate captions into (omit or 'original' to keep spoken language).",
        },
        addCaptionsToTimeline: {
          type: Type.BOOLEAN,
          description: "If true, place the timed subtitles onto the timeline Text track.",
        },
      },
    },
  },
  {
    name: "web_search",
    description:
      "Search the live web using Google Search grounding to verify facts, current events, trends, statistics, or find reference URLs and sources.",
    parameters: {
      type: Type.OBJECT,
      properties: {
        query: {
          type: Type.STRING,
          description: "Specific web search query.",
        },
      },
      required: ["query"],
    },
  },
  {
    name: "scrape_website",
    description:
      "Fetch and read a public website URL to extract its title, description, clean readable article text, and all downloadable image, video, and audio URLs found on the page.",
    parameters: {
      type: Type.OBJECT,
      properties: {
        url: {
          type: Type.STRING,
          description: "Full http(s) URL of the website or article to read and scrape.",
        },
      },
      required: ["url"],
    },
  },
  {
    name: "download_url_media",
    description:
      "Download an image, video, or audio file directly from a public URL (such as one discovered via scrape_website) into the project library and optionally place it onto the timeline.",
    parameters: {
      type: Type.OBJECT,
      properties: {
        url: {
          type: Type.STRING,
          description: "Direct public media URL to download.",
        },
        kindHint: {
          type: Type.STRING,
          description: "Optional media type hint: 'image' | 'video' | 'audio'.",
        },
        addToTimeline: {
          type: Type.BOOLEAN,
          description: "If true, automatically add the downloaded media to the active timeline.",
        },
        track: {
          type: Type.STRING,
          description: "Target track if adding to timeline: 'V1', 'V2', 'overlay', or 'A1'.",
        },
        start: {
          type: Type.NUMBER,
          description: "Timeline start time in seconds.",
        },
        dur: {
          type: Type.NUMBER,
          description: "Clip duration in seconds (for images or trimmed clips).",
        },
      },
      required: ["url"],
    },
  },
  {
    name: "inspect_youtube",
    description:
      "Inspect any YouTube video URL (including long-form videos over 30 minutes) to get its title, channel, duration, thumbnail, description, and timestamped transcript so you can write scripts, summarize, or pick exact timestamps to cut/trim.",
    parameters: {
      type: Type.OBJECT,
      properties: {
        url: {
          type: Type.STRING,
          description: "YouTube video URL or 11-character video ID.",
        },
      },
      required: ["url"],
    },
  },
  {
    name: "download_youtube",
    description:
      "Download a YouTube video (or audio-only) into the workspace, optionally trimming a specific time range (startSec..endSec), cropping to an aspect ratio (16:9, 9:16, 1:1, 4:5), placing it onto the timeline, and optionally adding its timed captions. Supports videos over 30 minutes.",
    parameters: {
      type: Type.OBJECT,
      properties: {
        url: {
          type: Type.STRING,
          description: "YouTube video URL or 11-character video ID.",
        },
        quality: {
          type: Type.STRING,
          description: "Stream quality: '720p' | '480p' | '360p' | 'audio' (default '480p').",
        },
        startSec: {
          type: Type.NUMBER,
          description: "Optional start timestamp in seconds to trim/cut from.",
        },
        endSec: {
          type: Type.NUMBER,
          description: "Optional end timestamp in seconds to trim/cut to.",
        },
        cropAspect: {
          type: Type.STRING,
          description: "Optional center-crop aspect ratio: 'none' | '16:9' | '9:16' | '1:1' | '4:5'.",
        },
        addToTimeline: {
          type: Type.BOOLEAN,
          description: "If true (default), place the downloaded YouTube clip directly onto the timeline.",
        },
        track: {
          type: Type.STRING,
          description: "Destination track: 'V1' (default for video), 'V2', 'overlay', or 'A1' (for audio).",
        },
        start: {
          type: Type.NUMBER,
          description: "Timeline start position in seconds.",
        },
        addCaptionsToTimeline: {
          type: Type.BOOLEAN,
          description: "If true and YouTube captions exist, place the synced captions onto the Text track.",
        },
      },
      required: ["url"],
    },
  },
  {
    name: "ask_user_input",
    description:
      "Pause briefly to collaborate with the user via interactive polls (single or multi-select) and/or custom text input fields before or during an edit. Use this whenever planning a creative direction, asking the user to pick between multiple visual/pacing options, or requesting specific details (e.g., title text, target platform, vibe, music mood, language) so they can click choices or type custom answers and let you continue seamlessly.",
    parameters: {
      type: Type.OBJECT,
      properties: {
        title: {
          type: Type.STRING,
          description: "Short headline for the interactive planning/poll card (e.g., 'Plan Your Edit Direction').",
        },
        subtitle: {
          type: Type.STRING,
          description: "Optional brief helper text explaining what you'll do with their choices.",
        },
        questions: {
          type: Type.ARRAY,
          description: "One or more interactive poll or input questions.",
          items: {
            type: Type.OBJECT,
            properties: {
              id: {
                type: Type.STRING,
                description: "Short unique key for this question (e.g., 'style', 'pacing', 'hook_text').",
              },
              question: {
                type: Type.STRING,
                description: "Clear question label shown to the user.",
              },
              type: {
                type: Type.STRING,
                description: "'single' (pick one option), 'multi' (pick multiple options), or 'text' (open text input).",
              },
              options: {
                type: Type.ARRAY,
                items: { type: Type.STRING },
                description: "Selectable choices for 'single' or 'multi' polls.",
              },
              allowCustom: {
                type: Type.BOOLEAN,
                description: "If true, also show a custom write-in input box alongside poll options.",
              },
              placeholder: {
                type: Type.STRING,
                description: "Optional placeholder text for custom or text input.",
              },
            },
            required: ["id", "question", "type"],
          },
        },
      },
      required: ["title", "questions"],
    },
  },
  {
    name: "review_project",
    description:
      "Inspect the live, up-to-date project state mid-workflow — including all current timeline clips (with IDs, tracks, start/end, speed, masks, transitions, FX, text), total duration, aspect ratio, project media library, generated artifacts, and saved scripts. Call this whenever you want to check your work, find newly created clip IDs, catch pacing gaps, or plan your next polish pass before finishing.",
    parameters: {
      type: Type.OBJECT,
      properties: {
        focus: {
          type: Type.STRING,
          description:
            "Optional focus note (e.g., 'pacing & gaps', 'captions sync', 'visual variety', 'full audit').",
        },
      },
    },
  },
  {
    name: "create_script",
    description:
      "Write and save a structured video production script & shotlist (hook, scene-by-scene timestamps, visual/b-roll cues, transitions, voiceover lines, and full narration text). You can immediately chain its narration into generate_voice and generate_captions.",
    parameters: {
      type: Type.OBJECT,
      properties: {
        title: {
          type: Type.STRING,
          description: "Script / video title.",
        },
        format: {
          type: Type.STRING,
          description: "Format/style (e.g., 'Short-form Reel', 'YouTube Explainer', 'Documentary', 'Music Montage', 'Ad Spot').",
        },
        targetDurationSec: {
          type: Type.NUMBER,
          description: "Target runtime in seconds.",
        },
        fullNarration: {
          type: Type.STRING,
          description: "Complete clean spoken narration / voiceover script ready for TTS or captions.",
        },
        scenes: {
          type: Type.ARRAY,
          description: "Ordered scene breakdown with timestamps and visual/audio cues.",
          items: {
            type: Type.OBJECT,
            properties: {
              start: { type: Type.NUMBER, description: "Scene start time in seconds." },
              dur: { type: Type.NUMBER, description: "Scene duration in seconds." },
              visual: { type: Type.STRING, description: "Visual / B-roll / mask / transition direction." },
              voiceover: { type: Type.STRING, description: "Spoken line for this scene." },
              onScreenText: { type: Type.STRING, description: "Optional kinetic title or lower-third text." },
            },
            required: ["visual"],
          },
        },
      },
      required: ["title", "fullNarration"],
    },
  },
  {
    name: "generate_captions",
    description:
      "Turn any script, narration, or text into rhythmic, broadcast-ready timed captions (optionally translated into another language) and place them directly onto the timeline Text (T1) track.",
    parameters: {
      type: Type.OBJECT,
      properties: {
        text: {
          type: Type.STRING,
          description: "Narration or script text to split into timed captions.",
        },
        startOffset: {
          type: Type.NUMBER,
          description: "Timeline start offset in seconds (default 0).",
        },
        totalDur: {
          type: Type.NUMBER,
          description: "Optional target total duration in seconds to pace captions across.",
        },
        targetLanguage: {
          type: Type.STRING,
          description: "Optional target language to translate captions into (omit to keep original language).",
        },
        instruction: {
          type: Type.STRING,
          description: "Optional style/pacing cue (e.g., 'punchy 3-5 word viral captions').",
        },
        addCaptionsToTimeline: {
          type: Type.BOOLEAN,
          description: "If true (default), place all generated timed captions onto the T1 Text track.",
        },
      },
      required: ["text"],
    },
  },
];

export async function runGroundedWebSearch(opts: {
  query: string;
  model?: unknown;
}): Promise<{
  summary: string;
  sources: Array<{ title: string; url: string }>;
  queries: string[];
}> {
  const query = String(opts.query || "").trim();
  if (!query) {
    throw new Error("Search query is required.");
  }
  const model = pickAllowedModel(opts.model, TEXT_MODELS, "gemini-4-hydrogen");
  const ai = getAiClient();

  const { result: response } = await withModelFallback(
    model,
    TEXT_FALLBACK_ORDER,
    (activeModel) =>
      withRetry(() =>
        ai.models.generateContent({
          model: activeModel,
          contents: `Search the live web for: "${query}". Provide a concise, factual, up-to-date summary with key details, dates, and URLs.`,
          config: {
            tools: [{ googleSearch: {} }],
          },
        })
      )
  );

  const sources: Array<{ title: string; url: string }> = [];
  const seen = new Set<string>();
  const queries: string[] = [query];
  const gm = response.candidates?.[0]?.groundingMetadata;
  if (gm?.webSearchQueries) {
    for (const q of gm.webSearchQueries) {
      if (typeof q === "string" && q.trim() && !queries.includes(q.trim())) {
        queries.push(q.trim());
      }
    }
  }
  if (gm?.groundingChunks) {
    for (const ch of gm.groundingChunks) {
      const w = ch?.web;
      if (w?.uri && !seen.has(w.uri)) {
        seen.add(w.uri);
        sources.push({ title: w.title || w.uri, url: w.uri });
      }
    }
  }

  return {
    summary: (response.text || "").trim() || "No grounded summary returned.",
    sources,
    queries,
  };
}

export interface ClipperSourceSummary {
  index: number;
  name: string;
  kind: "video" | "image";
  durationSec: number;
  width?: number;
  height?: number;
  youtubeUrl?: string;
}

export interface ClipperClipPlan {
  sourceIndex: number;
  title: string;
  trimStart: number;
  trimEnd: number;
  mask: "none" | "circle" | "split" | "filmstrip" | "diagonal" | "diamond" | "vignette";
  transition: "cut" | "fade" | "flash" | "zoomIn" | "slideLeft" | "glitch" | "blur";
  fx: "none" | "pop" | "noir" | "warm" | "cool" | "glow" | "fade" | "blur";
  speed: number;
  crop: "cover" | "contain" | "zoom120" | "zoom140";
  caption?: string;
  note?: string;
}

export interface ClipperPlanResult {
  directorNote: string;
  recommendedAspect: "16:9" | "9:16" | "1:1" | "4:5";
  clips: ClipperClipPlan[];
}

const VALID_MASKS = new Set([
  "none",
  "circle",
  "split",
  "filmstrip",
  "diagonal",
  "diamond",
  "vignette",
]);
const VALID_TRANSITIONS = new Set([
  "cut",
  "fade",
  "flash",
  "zoomIn",
  "slideLeft",
  "glitch",
  "blur",
]);
const VALID_FX = new Set([
  "none",
  "pop",
  "noir",
  "warm",
  "cool",
  "glow",
  "fade",
  "blur",
]);
const VALID_CROPS = new Set(["cover", "contain", "zoom120", "zoom140"]);

export async function generateClipperPlan(opts: {
  model?: unknown;
  sources: ClipperSourceSummary[];
  keyframes?: Array<{ sourceIndex: number; timeSec: number; dataUrl: string }>;
  audioName?: string;
  audioDurationSec?: number;
  preset: string;
  durationTarget: string;
  editStyle: string;
  aspect: string;
  autoArrange: boolean;
  prompt: string;
  features: {
    masks: boolean;
    transitions: boolean;
    effects: boolean;
    speedRamps: boolean;
    beatSync: boolean;
  };
}): Promise<ClipperPlanResult> {
  if (!Array.isArray(opts.sources) || opts.sources.length === 0) {
    throw new Error("Add at least one video or image source before running AI Clipper.");
  }

  const model = pickAllowedModel(opts.model, TEXT_MODELS, "gemini-4-hydrogen");
  const ai = getAiClient();

  const parts: Part[] = [];
  const keyframes = Array.isArray(opts.keyframes) ? opts.keyframes.slice(0, 14) : [];
  for (const kf of keyframes) {
    const parsed = parseDataUrl(kf.dataUrl);
    if (parsed) {
      parts.push({
        text: `[Keyframe from source #${kf.sourceIndex} at ${kf.timeSec.toFixed(1)}s]`,
      });
      parts.push({
        inlineData: { mimeType: parsed.mimeType, data: parsed.data },
      });
    }
  }
  for (const src of opts.sources) {
    if (src.youtubeUrl && /^https?:\/\/(www\.)?(youtube\.com|youtu\.be)\//i.test(src.youtubeUrl)) {
      parts.push({ text: `[YouTube Video Source #${src.index}: ${src.name}]` });
      parts.push({ fileData: { fileUri: src.youtubeUrl, mimeType: "video/*" } });
    }
  }

  const totalSourceSec = opts.sources.reduce(
    (sum, s) => sum + Math.max(1, Number(s.durationSec) || 4),
    0
  );

  const instruction = [
    "You are an elite music-video & social-media AI Clipper editor (like CapCut AutoCut / AI Clipper).",
    "Analyze the provided source media list, sampled keyframes, audio track info, and user editing preferences, and design an electric, cohesive, watchable multi-clip highlight edit.",
    "",
    `SOURCES (${opts.sources.length} total, combined ${totalSourceSec.toFixed(1)}s):`,
    JSON.stringify(opts.sources),
    opts.audioName
      ? `BACKGROUND AUDIO TRACK: "${opts.audioName}" (${(opts.audioDurationSec || 0).toFixed(1)}s)`
      : "BACKGROUND AUDIO TRACK: none (use source audio)",
    "",
    "USER CONFIGURATION:",
    `- Style Preset: ${opts.preset || "customize"}`,
    `- Target Duration: ${opts.durationTarget || "Auto"}`,
    `- Edit Structure: ${opts.editStyle || "Chronological"}`,
    `- Aspect Ratio Preference: ${opts.aspect || "Auto"}`,
    `- Auto Arrange Clips: ${opts.autoArrange ? "ON (reorder for maximum hook & energy)" : "OFF (preserve source order)"}`,
    `- Enabled Creative Controls: masks=${opts.features.masks}, transitions=${opts.features.transitions}, effects=${opts.features.effects}, speedRamps=${opts.features.speedRamps}, beatSync=${opts.features.beatSync}`,
    `- Custom User Prompt: ${opts.prompt?.trim() || "(none — craft an engaging highlight cut matching the preset)"}`,
    "",
    "RULES:",
    "- Generate between 5 and 14 distinct highlight clips (scaled cleanly to the Target Duration and available source footage).",
    "- Every clip MUST have a valid `sourceIndex` matching one of the provided sources (0 to " + (opts.sources.length - 1) + ").",
    "- For video sources, choose real highlight segments with `0 <= trimStart < trimEnd <= source.durationSec` (each clip at least 1.0s long; if source is short, split it creatively or use distinct moments).",
    "- For image sources, use trimStart=0 and trimEnd between 1.5 and 4.0 seconds.",
    "- If masks is enabled, apply tasteful masks on select hero/accent clips (circle, split, filmstrip, diagonal, diamond, vignette) while keeping many clips 'none' so the edit breathes.",
    "- If transitions is enabled, mix dynamic transitions (cut, fade, flash, zoomIn, slideLeft, glitch, blur) aligned to the vibe and prompt.",
    "- If effects is enabled, pick matching color/fx presets (none, noir, pop, warm, cool, glow, fade, blur).",
    "- If speedRamps is enabled, vary speed naturally (0.6, 0.75, 1.0, 1.25, 1.5, 2.0) on action/transition clips.",
    "- Respect `Auto Arrange Clips`: if OFF, keep sourceIndex non-decreasing and chronological; if ON, open with the strongest visual hook!",
    "- Return STRICT JSON matching the schema.",
  ].join("\n");

  parts.push({ text: instruction });

  const { result: response } = await withModelFallback(
    model,
    TEXT_FALLBACK_ORDER,
    (activeModel) =>
      withRetry(() =>
        ai.models.generateContent({
          model: activeModel,
          contents: { parts },
      config: {
        responseMimeType: "application/json",
        responseSchema: {
          type: Type.OBJECT,
          properties: {
            directorNote: {
              type: Type.STRING,
              description: "1-2 sentence explanation of the creative pacing, masking, and visual plan.",
            },
            recommendedAspect: {
              type: Type.STRING,
              description: "One of: 16:9 | 9:16 | 1:1 | 4:5",
            },
            clips: {
              type: Type.ARRAY,
              items: {
                type: Type.OBJECT,
                properties: {
                  sourceIndex: { type: Type.INTEGER },
                  title: { type: Type.STRING },
                  trimStart: { type: Type.NUMBER },
                  trimEnd: { type: Type.NUMBER },
                  mask: { type: Type.STRING },
                  transition: { type: Type.STRING },
                  fx: { type: Type.STRING },
                  speed: { type: Type.NUMBER },
                  crop: { type: Type.STRING },
                  caption: { type: Type.STRING },
                  note: { type: Type.STRING },
                },
                required: [
                  "sourceIndex",
                  "title",
                  "trimStart",
                  "trimEnd",
                  "mask",
                  "transition",
                  "fx",
                  "speed",
                  "crop",
                ],
              },
            },
          },
          required: ["directorNote", "recommendedAspect", "clips"],
        },
      },
        })
      )
  );

  const rawText = (response.text || "{}").trim();
  const parsed = JSON.parse(rawText) as {
    directorNote?: string;
    recommendedAspect?: string;
    clips?: Array<Record<string, unknown>>;
  };

  const validAspects = new Set(["16:9", "9:16", "1:1", "4:5"]);
  const recommendedAspect = (
    opts.aspect && validAspects.has(opts.aspect)
      ? opts.aspect
      : parsed.recommendedAspect && validAspects.has(parsed.recommendedAspect)
        ? parsed.recommendedAspect
        : "16:9"
  ) as "16:9" | "9:16" | "1:1" | "4:5";

  const rawClips = Array.isArray(parsed.clips) ? parsed.clips : [];
  const normalizedClips: ClipperClipPlan[] = rawClips
    .slice(0, 24)
    .map((rc, idx) => {
      const sIdxRaw = Number(rc.sourceIndex);
      const sourceIndex =
        Number.isFinite(sIdxRaw) && sIdxRaw >= 0 && sIdxRaw < opts.sources.length
          ? Math.floor(sIdxRaw)
          : idx % opts.sources.length;
      const src = opts.sources[sourceIndex];
      const maxDur = Math.max(1.5, Number(src.durationSec) || 5);
      let trimStart = Math.max(0, Number(rc.trimStart) || 0);
      let trimEnd = Number(rc.trimEnd) || Math.min(maxDur, trimStart + 3.2);
      if (src.kind === "image") {
        trimStart = 0;
        trimEnd = Math.max(1.2, Math.min(6, trimEnd || 3));
      } else {
        if (trimStart >= maxDur - 0.5) trimStart = Math.max(0, maxDur - 2.5);
        trimEnd = Math.max(trimStart + 0.8, Math.min(maxDur, trimEnd));
      }
      const rawMask = String(rc.mask || "none");
      const rawTrans = String(rc.transition || "cut");
      const rawFx = String(rc.fx || "none");
      const rawCrop = String(rc.crop || "cover");
      const rawSpeed = Number(rc.speed);
      const speed =
        opts.features.speedRamps && Number.isFinite(rawSpeed)
          ? Math.max(0.5, Math.min(3.0, Math.round(rawSpeed * 20) / 20))
          : 1;

      return {
        sourceIndex,
        title: String(rc.title || `Clip ${idx + 1}`).slice(0, 40),
        trimStart: Math.round(trimStart * 100) / 100,
        trimEnd: Math.round(trimEnd * 100) / 100,
        mask: (opts.features.masks && VALID_MASKS.has(rawMask)
          ? rawMask
          : "none") as ClipperClipPlan["mask"],
        transition: (opts.features.transitions && VALID_TRANSITIONS.has(rawTrans)
          ? rawTrans
          : "cut") as ClipperClipPlan["transition"],
        fx: (opts.features.effects && VALID_FX.has(rawFx)
          ? rawFx
          : "none") as ClipperClipPlan["fx"],
        speed,
        crop: (VALID_CROPS.has(rawCrop)
          ? rawCrop
          : "cover") as ClipperClipPlan["crop"],
        caption: typeof rc.caption === "string" ? rc.caption.slice(0, 90) : undefined,
        note: typeof rc.note === "string" ? rc.note.slice(0, 120) : undefined,
      };
    });

  if (normalizedClips.length === 0) {
    throw new Error("AI Clipper did not produce any clips. Try adjusting your prompt or media.");
  }

  return {
    directorNote:
      (parsed.directorNote || "").trim() ||
      `Created ${normalizedClips.length} smart highlight clips tailored to your ${opts.preset} style.`,
    recommendedAspect,
    clips: normalizedClips,
  };
}


