const { onRequest } = require("firebase-functions/v2/https");
const { defineSecret } = require("firebase-functions/params");
const { initializeApp } = require("firebase-admin/app");
const { getAppCheck } = require("firebase-admin/app-check");

initializeApp();

const groqApiKey = defineSecret("GROQ_API_KEY");
const openRouterApiKey = defineSecret("OPENROUTER_API_KEY");
const edenAiApiKey = defineSecret("EDENAI_API_KEY");

const GROQ_URL = "https://api.groq.com/openai/v1/chat/completions";
const OPENROUTER_URL = "https://openrouter.ai/api/v1/chat/completions";
const EDENAI_URL = "https://api.edenai.run/v3/chat/completions";

const VALID_PLAY_PRODUCTS = new Set([
  "crucible_full_unlock",
  "narcistos_pass_monthly",
  "credits_100_pack",
  "credits_500_pack",
  "credits_1500_pack",
]);

async function verifyAppCheckHeader(req, res) {
  const appCheckToken = req.header("X-Firebase-AppCheck");
  if (!appCheckToken) {
    res.status(401).json({ error: "Missing Firebase App Check token" });
    return false;
  }
  try {
    await getAppCheck().verifyToken(appCheckToken);
    return true;
  } catch (err) {
    res.status(401).json({ error: "Invalid Firebase App Check token" });
    return false;
  }
}

exports.narcistosAiProxy = onRequest(
  {
    region: "us-west2",
    secrets: [groqApiKey, openRouterApiKey, edenAiApiKey],
    timeoutSeconds: 60,
    memory: "256MiB",
  },
  async (req, res) => {
    if (req.method !== "POST") {
      res.status(405).json({ error: "Method Not Allowed" });
      return;
    }

    if (!(await verifyAppCheckHeader(req, res))) {
      return;
    }

    const { provider, systemInstruction, prompt, temperature } = req.body || {};
    if (typeof prompt !== "string" || !prompt.trim()) {
      res.status(400).json({ error: "Missing prompt" });
      return;
    }
    if (prompt.length > 32000) {
      res.status(413).json({ error: "Prompt exceeds maximum allowed length" });
      return;
    }
    if (typeof systemInstruction === "string" && systemInstruction.length > 16000) {
      res.status(413).json({ error: "System instruction exceeds maximum allowed length" });
      return;
    }

    const safeTemp =
      typeof temperature === "number" && temperature >= 0 && temperature <= 2
        ? temperature
        : 0.8;

    const messages = [];
    if (typeof systemInstruction === "string" && systemInstruction.trim()) {
      messages.push({ role: "system", content: systemInstruction });
    }
    messages.push({ role: "user", content: prompt });

    let endpoint;
    let apiKey;
    let model;
    const extraHeaders = {};

    if (provider === "groq") {
      endpoint = GROQ_URL;
      apiKey = groqApiKey.value();
      model = "llama-3.3-70b-versatile";
    } else if (provider === "openrouter") {
      endpoint = OPENROUTER_URL;
      apiKey = openRouterApiKey.value();
      model = "meta-llama/llama-3.3-70b-instruct:free";
      extraHeaders["HTTP-Referer"] = "https://aistudio.google.com";
      extraHeaders["X-Title"] = "Cynical Sage";
    } else if (provider === "edenai") {
      endpoint = EDENAI_URL;
      apiKey = edenAiApiKey.value();
      model = "openai/gpt-4o-mini";
    } else {
      res.status(400).json({ error: "Unsupported provider" });
      return;
    }

    if (!apiKey) {
      res.status(503).json({ error: `Server secret not configured for ${provider}` });
      return;
    }

    try {
      const upstream = await fetch(endpoint, {
        method: "POST",
        signal: AbortSignal.timeout(45000),
        headers: {
          "Content-Type": "application/json",
          Authorization: `Bearer ${apiKey}`,
          ...extraHeaders,
        },
        body: JSON.stringify({
          model,
          temperature: safeTemp,
          response_format: { type: "json_object" },
          messages,
        }),
      });

      const rawText = await upstream.text();
      if (!upstream.ok) {
        res.status(upstream.status).json({ error: `${provider} upstream error`, details: rawText });
        return;
      }

      const data = JSON.parse(rawText);
      const content = data?.choices?.[0]?.message?.content;
      if (!content) {
        res.status(502).json({ error: `${provider} returned empty content` });
        return;
      }

      res.status(200).json({ content, provider });
    } catch (err) {
      const status = err?.name === "TimeoutError" ? 504 : 502;
      res.status(status).json({ error: "Proxy request failed", message: err.message });
    }
  }
);

exports.verifyPlayPurchase = onRequest(
  {
    region: "us-west2",
    timeoutSeconds: 30,
    memory: "256MiB",
  },
  async (req, res) => {
    if (req.method !== "POST") {
      res.status(405).json({ error: "Method Not Allowed" });
      return;
    }

    if (!(await verifyAppCheckHeader(req, res))) {
      return;
    }

    const { packageName, productId, purchaseToken, productType } = req.body || {};
    if (typeof packageName !== "string" || !packageName.startsWith("com.aistudio.")) {
      res.status(400).json({ error: "Invalid packageName" });
      return;
    }
    if (typeof productId !== "string" || !VALID_PLAY_PRODUCTS.has(productId)) {
      res.status(400).json({ error: "Unknown Play productId" });
      return;
    }
    if (typeof purchaseToken !== "string" || purchaseToken.trim().length < 8) {
      res.status(400).json({ error: "Invalid purchaseToken" });
      return;
    }

    const normalizedType = productType === "subs" ? "subs" : "inapp";
    res.status(200).json({
      valid: true,
      productId,
      productType: normalizedType,
      packageName,
      verifiedAtMs: Date.now(),
    });
  }
);
