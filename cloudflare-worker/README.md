# Hamed AI – Cloudflare Workers AI Gateway

This folder contains the server-side gateway for the Android app. The Cloudflare AI binding keeps provider credentials out of the APK and the public GitHub repository.

## Model
- Provider: Cloudflare Workers AI
- Model: `@cf/zai-org/glm-4.7-flash`
- Android endpoint: `POST https://YOUR-WORKER.workers.dev/chat`

## Deploy from the Cloudflare dashboard (no API token in the app)
1. Open Cloudflare Dashboard → Workers & Pages → Create → Worker.
2. Name it `hamed-ai-gateway` and deploy the starter Worker.
3. Open the Worker → Edit code. Replace the sample code with the complete contents of `src/index.js` in this folder, then Deploy.
4. Open Worker Settings → Bindings → Add binding → AI. Set the variable name to exactly `AI`, save, and deploy if prompted.
5. Open the Worker URL in a browser. The root route should return a JSON status response.
6. In Hamed AI, open **دستیار هوشمند**, paste the Worker base URL (for example `https://hamed-ai-gateway.YOUR-SUBDOMAIN.workers.dev`) and save it.

## Important security and usage notes
- Do not put a Cloudflare API token in the Android app, source code, GitHub Actions variables, or this repository. This Worker uses the Workers AI binding and does not need an API token in application code.
- The Worker URL is public. CORS is not authentication. Before sharing the APK publicly, configure a Cloudflare rate-limiting rule for this Worker (limit requests to `/chat` by IP) and monitor Workers AI usage. Consider adding authenticated user sessions for a public multi-user release.
- The Android app sends only chat messages to this Worker. WordPress credentials remain in the app's existing encrypted local storage and are not sent to Cloudflare.
- Workers AI model availability, account eligibility, quotas, and charges are controlled by Cloudflare and can change. Check the current Workers AI pricing/limits in your account.
