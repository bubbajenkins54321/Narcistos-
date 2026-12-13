# Cynical Sage Backend Proxy & Play Verification

These Firebase Cloud Functions keep `GROQ_API_KEY`, `OPENROUTER_API_KEY`, and `EDENAI_API_KEY` exclusively on the server (Firebase Secret Manager) instead of embedding them in the Android APK. Every request is authenticated with Firebase App Check (`X-Firebase-AppCheck`).

## Setup & Deploy

1. Store your gateway API keys as Firebase Functions secrets:
   ```bash
   firebase functions:secrets:set GROQ_API_KEY
   firebase functions:secrets:set OPENROUTER_API_KEY
   firebase functions:secrets:set EDENAI_API_KEY
   ```
2. Deploy both functions to `us-west2`:
   ```bash
   cd backend/functions && npm install
   firebase deploy --only functions:narcistosAiProxy,functions:verifyPlayPurchase
   ```

Until the proxy is deployed (or if upstream providers fail), the Android app automatically falls back to Firebase AI Logic (`gemini-4-hydrogen` / `gemini-3.5-flash-lite`) with App Check attestation and zero client-side API keys.
