const crypto = require("node:crypto");
const { onRequest } = require("firebase-functions/v2/https");
const { defineSecret } = require("firebase-functions/params");
const { initializeApp } = require("firebase-admin/app");
const { getAppCheck } = require("firebase-admin/app-check");

initializeApp();

const groqApiKey = defineSecret("GROQ_API_KEY");
const openRouterApiKey = defineSecret("OPENROUTER_API_KEY");
const vercelAiGatewayApiKey = defineSecret("VERCEL_AI_GATEWAY_API_KEY");
const edenAiApiKey = defineSecret("EDENAI_API_KEY");
const playServiceAccountJson = defineSecret("PLAY_SERVICE_ACCOUNT_JSON");

const GROQ_URL = "https://api.groq.com/openai/v1/chat/completions";
const OPENROUTER_URL = "https://openrouter.ai/api/v1/chat/completions";
const VERCEL_AI_URL = "https://ai-gateway.vercel.sh/v1/chat/completions";
const EDENAI_URL = "https://api.edenai.run/v3/chat/completions";
const ANDROID_PUBLISHER_SCOPE = "https://www.googleapis.com/auth/androidpublisher";
const DEFAULT_OAUTH_TOKEN_URL = "https://oauth2.googleapis.com/token";

const EXPECTED_PACKAGE_NAME = "com.aistudio.narcistos.kxmpzq";

const VALID_PLAY_PRODUCTS = new Set([
  "crucible_full_unlock",
  "narcistos_pass_monthly",
  "credits_100_pack",
  "credits_500_pack",
  "credits_1500_pack",
]);

const RATE_LIMIT_WINDOW_MS = 10 * 60 * 1000;
const RATE_LIMIT_BY_TIER = {
  free: 20,
  pass: 60,
};
const rateLimitBuckets = new Map();

let cachedPlayToken = null;
let cachedPlayTokenExpiryMs = 0;

function extractClientKey(req, tier) {
  const forwarded = req.header("x-forwarded-for");
  const ip = typeof forwarded === "string" && forwarded.trim()
    ? forwarded.split(",")[0].trim()
    : req.ip || "unknown";
  return `${tier}:${ip}`;
}

function checkRateLimit(req, tier) {
  const now = Date.now();
  const limit = RATE_LIMIT_BY_TIER[tier] || RATE_LIMIT_BY_TIER.free;
  const key = extractClientKey(req, tier);

  if (rateLimitBuckets.size > 2000) {
    for (const [bucketKey, entry] of rateLimitBuckets.entries()) {
      if (entry.resetAtMs <= now) {
        rateLimitBuckets.delete(bucketKey);
      }
    }
  }

  let entry = rateLimitBuckets.get(key);
  if (!entry || entry.resetAtMs <= now) {
    entry = { count: 0, resetAtMs: now + RATE_LIMIT_WINDOW_MS };
    rateLimitBuckets.set(key, entry);
  }

  if (entry.count >= limit) {
    const retryAfterSeconds = Math.max(1, Math.ceil((entry.resetAtMs - now) / 1000));
    return { allowed: false, retryAfterSeconds, remaining: 0 };
  }

  entry.count += 1;
  return {
    allowed: true,
    retryAfterSeconds: 0,
    remaining: Math.max(0, limit - entry.count),
  };
}

function base64UrlEncode(input) {
  const buf = Buffer.isBuffer(input) ? input : Buffer.from(input, "utf8");
  return buf
    .toString("base64")
    .replace(/=/g, "")
    .replace(/\+/g, "-")
    .replace(/\//g, "_");
}

async function getPlayAccessToken(serviceAccount) {
  const now = Date.now();
  if (cachedPlayToken && now < cachedPlayTokenExpiryMs - 60_000) {
    return cachedPlayToken;
  }

  const clientEmail = serviceAccount?.client_email;
  const privateKey = serviceAccount?.private_key;
  const tokenUri = serviceAccount?.token_uri || DEFAULT_OAUTH_TOKEN_URL;

  if (!clientEmail || !privateKey) {
    throw new Error("PLAY_SERVICE_ACCOUNT_JSON is missing client_email or private_key");
  }

  const iat = Math.floor(now / 1000);
  const exp = iat + 3600;
  const header = base64UrlEncode(JSON.stringify({ alg: "RS256", typ: "JWT" }));
  const payload = base64UrlEncode(
    JSON.stringify({
      iss: clientEmail,
      scope: ANDROID_PUBLISHER_SCOPE,
      aud: tokenUri,
      iat,
      exp,
    })
  );

  const signingInput = `${header}.${payload}`;
  const signer = crypto.createSign("RSA-SHA256");
  signer.update(signingInput);
  signer.end();
  const signature = base64UrlEncode(signer.sign(privateKey));
  const assertion = `${signingInput}.${signature}`;

  const tokenResp = await fetch(tokenUri, {
    method: "POST",
    signal: AbortSignal.timeout(15000),
    headers: { "Content-Type": "application/x-www-form-urlencoded" },
    body: new URLSearchParams({
      grant_type: "urn:ietf:params:oauth:grant-type:jwt-bearer",
      assertion,
    }),
  });

  const tokenBodyText = await tokenResp.text();
  if (!tokenResp.ok) {
    throw new Error(`OAuth token exchange failed (${tokenResp.status}): ${tokenBodyText}`);
  }

  const tokenJson = JSON.parse(tokenBodyText);
  if (!tokenJson.access_token) {
    throw new Error("OAuth response missing access_token");
  }

  cachedPlayToken = tokenJson.access_token;
  cachedPlayTokenExpiryMs = now + (Number(tokenJson.expires_in) || 3600) * 1000;
  return cachedPlayToken;
}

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
    secrets: [groqApiKey, openRouterApiKey, vercelAiGatewayApiKey, edenAiApiKey],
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

    const { provider, systemInstruction, prompt, temperature, tier } = req.body || {};
    const normalizedTier = tier === "pass" ? "pass" : "free";

    const rateCheck = checkRateLimit(req, normalizedTier);
    if (!rateCheck.allowed) {
      res.setHeader("Retry-After", String(rateCheck.retryAfterSeconds));
      res.status(429).json({
        error: "Rate limit exceeded",
        tier: normalizedTier,
        retryAfterSeconds: rateCheck.retryAfterSeconds,
      });
      return;
    }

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
    } else if (provider === "vercel") {
      endpoint = VERCEL_AI_URL;
      apiKey = vercelAiGatewayApiKey.value();
      model = "openai/gpt-4o-mini";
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

      res.status(200).json({
        content,
        provider,
        tier: normalizedTier,
        remainingRequestsInWindow: rateCheck.remaining,
      });
    } catch (err) {
      const status = err?.name === "TimeoutError" ? 504 : 502;
      res.status(status).json({ error: "Proxy request failed", message: err.message });
    }
  }
);

exports.verifyPlayPurchase = onRequest(
  {
    region: "us-west2",
    secrets: [playServiceAccountJson],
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
    if (
      typeof packageName !== "string" ||
      (packageName !== EXPECTED_PACKAGE_NAME && !packageName.startsWith("com.aistudio."))
    ) {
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

    const rawSecret = playServiceAccountJson.value();
    if (!rawSecret || !rawSecret.trim()) {
      res.status(503).json({
        error: "PLAY_SERVICE_ACCOUNT_JSON secret not configured",
        configured: false,
      });
      return;
    }

    let serviceAccount;
    try {
      serviceAccount = JSON.parse(rawSecret);
    } catch (parseErr) {
      res.status(500).json({ error: "Invalid PLAY_SERVICE_ACCOUNT_JSON format" });
      return;
    }

    const normalizedType = productType === "subs" ? "subs" : "inapp";
    const encodedPkg = encodeURIComponent(packageName);
    const encodedToken = encodeURIComponent(purchaseToken.trim());
    const encodedProduct = encodeURIComponent(productId);

    const playUrl =
      normalizedType === "subs"
        ? `https://androidpublisher.googleapis.com/androidpublisher/v3/applications/${encodedPkg}/purchases/subscriptionsv2/tokens/${encodedToken}`
        : `https://androidpublisher.googleapis.com/androidpublisher/v3/applications/${encodedPkg}/purchases/products/${encodedProduct}/tokens/${encodedToken}`;

    try {
      const accessToken = await getPlayAccessToken(serviceAccount);
      const playResp = await fetch(playUrl, {
        method: "GET",
        signal: AbortSignal.timeout(15000),
        headers: {
          Authorization: `Bearer ${accessToken}`,
        },
      });

      const playBodyText = await playResp.text();
      if (!playResp.ok) {
        if (playResp.status === 400 || playResp.status === 404 || playResp.status === 410) {
          res.status(200).json({
            valid: false,
            productId,
            productType: normalizedType,
            packageName,
            reason: `Google Play rejected token (${playResp.status})`,
            verifiedAtMs: Date.now(),
          });
          return;
        }
        res.status(502).json({
          error: `Google Play Developer API error (${playResp.status})`,
          details: playBodyText,
        });
        return;
      }

      const playData = JSON.parse(playBodyText);
      if (normalizedType === "subs") {
        const subState = playData.subscriptionState || "SUBSCRIPTION_STATE_UNSPECIFIED";
        const isActive =
          subState === "SUBSCRIPTION_STATE_ACTIVE" ||
          subState === "SUBSCRIPTION_STATE_IN_GRACE_PERIOD";
        const lineItems = Array.isArray(playData.lineItems) ? playData.lineItems : [];
        const matchesProduct =
          lineItems.length === 0 || lineItems.some((item) => item?.productId === productId);

        res.status(200).json({
          valid: isActive && matchesProduct,
          productId,
          productType: normalizedType,
          packageName,
          state: subState,
          orderId: playData.latestOrderId || null,
          verifiedAtMs: Date.now(),
        });
        return;
      }

      // INAPP product: purchaseState 0 = Purchased, 1 = Canceled, 2 = Pending
      const purchaseState = Number(playData.purchaseState);
      const isPurchased = purchaseState === 0;
      res.status(200).json({
        valid: isPurchased,
        productId,
        productType: normalizedType,
        packageName,
        purchaseState,
        consumptionState: Number(playData.consumptionState ?? 0),
        acknowledgementState: Number(playData.acknowledgementState ?? 0),
        orderId: playData.orderId || null,
        verifiedAtMs: Date.now(),
      });
    } catch (err) {
      const status = err?.name === "TimeoutError" ? 504 : 502;
      res.status(status).json({
        error: "Play verification failed",
        message: err.message,
      });
    }
  }
);
