# Narcistos Backend AI Proxy

This Firebase Cloud Function keeps `EDENAI_API_KEY` and `OPENROUTER_API_KEY` exclusively on the server (Firebase Secret Manager) instead of embedding them in the Android APK. Every request is authenticated with Firebase App Check (`X-Firebase-AppCheck`).

## Setup & Deploy

1. Store your API keys as Firebase Functions secrets:
   ```bash
   firebase functions:secrets:set EDENAI_API_KEY
   firebase functions:secrets:set OPENROUTER_API_KEY
   ```
2. Deploy the proxy function to `us-west2`:
   ```bash
   cd backend/functions && npm install
   firebase deploy --only functions:narcistosAiProxy
   ```

Until the proxy is deployed (or if either upstream fails), the Android app automatically falls back to Firebase AI Logic (`gemini-3.8-flash`) with App Check attestation and zero client-side API keys.
