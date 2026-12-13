# Cynical Sage Backend Proxy & Play Verification

These Firebase Cloud Functions keep all gateway API keys and Play Developer credentials exclusively in Firebase Secret Manager (never inside the Android APK). Every request requires a valid Firebase App Check token (`X-Firebase-AppCheck`).

- **Firebase Project**: `gmp-demo-project-046856477`
- **Cloud Region**: `us-west2`
- **Android Package**: `com.aistudio.narcistos.kxmpzq`

## Secrets Required

| Secret Name | Purpose |
| :--- | :--- |
| `GROQ_API_KEY` | Tier 1 ultra-fast inference (`llama-3.3-70b-versatile`) |
| `OPENROUTER_API_KEY` | Tier 2 fallback (`meta-llama/llama-3.3-70b-instruct:free`) |
| `VERCEL_AI_GATEWAY_API_KEY` | Tier 3 fallback (`https://ai-gateway.vercel.sh/v1/chat/completions`, `openai/gpt-4o-mini`) |
| `EDENAI_API_KEY` | Tier 4 fallback (`https://api.edenai.run/v3/chat/completions`, `openai/gpt-4o-mini`) |
| `PLAY_SERVICE_ACCOUNT_JSON` | Full JSON key for a GCP Service Account linked to Google Play Console (`androidpublisher` v3 receipt & subscription verification) |

## Setup & Deploy

1. Ensure your Firebase project is on the **Blaze (pay-as-you-go)** billing plan (required for Cloud Functions v2 and Secret Manager).
2. Authenticate and target the project:
   ```bash
   firebase login
   firebase use gmp-demo-project-046856477
   ```
3. Store the AI gateway keys in Firebase Secret Manager:
   ```bash
   firebase functions:secrets:set GROQ_API_KEY
   firebase functions:secrets:set OPENROUTER_API_KEY
   firebase functions:secrets:set VERCEL_AI_GATEWAY_API_KEY
   firebase functions:secrets:set EDENAI_API_KEY
   ```
4. Configure Google Play receipt verification (`PLAY_SERVICE_ACCOUNT_JSON`):
   - In Google Cloud Console (`gmp-demo-project-046856477`), enable **Google Play Android Developer API** (`androidpublisher.googleapis.com`).
   - Create a Service Account, download its JSON key, and invite that service account email in **Google Play Console -> Users and permissions** with **View financial data, orders, and cancellation survey responses** + **Manage orders and subscriptions**.
   - Upload the JSON contents into Firebase Secrets:
     ```bash
     firebase functions:secrets:set PLAY_SERVICE_ACCOUNT_JSON < service-account.json
     ```
5. Deploy both Cloud Functions to `us-west2`:
   ```bash
   cd backend/functions && npm install
   firebase deploy --only functions:narcistosAiProxy,functions:verifyPlayPurchase
   ```

## Google Play Console SKUs to Create

| SKU | Type | Suggested Price |
| :--- | :--- | :--- |
| `narcistos_pass_monthly` | Subscription (`subs`, monthly) | `$4.99 / mo` |
| `crucible_full_unlock` | Managed One-Time Product (`inapp`) | `$2.99` |
| `credits_100_pack` | Consumable One-Time Product (`inapp`) | `$0.99` |
| `credits_500_pack` | Consumable One-Time Product (`inapp`) | `$3.99` |
| `credits_1500_pack` | Consumable One-Time Product (`inapp`) | `$9.99` |

## Rate Limits & Fallback Behavior

- `narcistosAiProxy` applies burst rate limits per IP and tier (`free`: 20 req / 10 min; `pass`: 60 req / 10 min) on top of the client's **8 free AI turns/day** UTC quota.
- Until secrets are configured or if upstream gateway quotas are exhausted, the Android client automatically falls back to **Firebase AI Logic** (`gemini-4-hydrogen` / `gemini-3.5-flash-lite`) with App Check attestation and zero client-side API keys.
