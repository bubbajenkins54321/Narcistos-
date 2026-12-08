const { onRequest } = require("firebase-functions/v2/https");
const { defineSecret } = require("firebase-functions/params");
const { initializeApp } = require("firebase-admin/app");
const { getAppCheck } = require("firebase-admin/app-check");

initializeApp();

const edenAiApiKey = defineSecret("EDENAI_API_KEY");
const openRouterApiKey = defineSecret("OPENROUTER_API_KEY");

const EDENAI_URL = "https://api.edenai.run/v3/chat/completions";
const OPENROUTER_URL = "https://openrouter.ai/api/v1/chat/completions";

exports.narcistosAiProxy = onRequest(
  {
    region: "us-west2",
    secrets: [edenAiApiKey, openRouterApiKey],
    timeoutSeconds: 60,
    memory: "256MiB",
  },
  async (req, res) => {
    if (req.method !== "POST") {
      res.status(405).json({ error: "Method Not Allowed" });
      return;
    }

    const appCheckToken = req.header("X-Firebase-AppCheck");
    if (!appCheckToken) {
      res.status(401).json({ error: "Missing Firebase App Check token" });
      return;
    }

    try {
      await getAppCheck().verifyToken(appCheckToken);
    } catch (err) {
      res.status(401).json({ error: "Invalid Firebase App Check token" });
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

    if (provider === "edenai") {
      endpoint = EDENAI_URL;
      apiKey = edenAiApiKey.value();
      model = "openai/gpt-4o-mini";
    } else if (provider === "openrouter") {
      endpoint = OPENROUTER_URL;
      apiKey = openRouterApiKey.value();
      model = "deepseek/deepseek-chat:free";
      extraHeaders["HTTP-Referer"] = "https://ai.studio";
      extraHeaders["X-Title"] = "Cynical Sage";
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

      res.status(200).json({ content });
    } catch (err) {
      const status = err?.name === "TimeoutError" ? 504 : 502;
      res.status(status).json({ error: "Proxy request failed", message: err.message });
    }
  }
);
