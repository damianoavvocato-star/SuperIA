# OpenRouter connection in SuperIA chat settings — 7 December 2026

## What was completed

The existing backend already contained the OpenRouter OAuth PKCE flow, encrypted per-device credential storage, free-model price verification, and a no-paid-fallback chat adapter. This change exposes that connection panel inside the unified Android chat settings and handles the OAuth return into the app.

Changes:
- `MainActivity.kt` parses only the expected `superia://oauth/openrouter` callback and accepts the status values `connected`, `cancelled`, and `failed`.
- `AssistantChatPanel.kt` displays the OpenRouter connection panel inside Settings, passes the current backend endpoint/token/device identity, and opens Settings after an OAuth callback.
- `OpenRouterConnectionPanel.kt` uses the current paired-device configuration rather than a stale one-time preference read.
- Pairing now updates the active device ID used by provider status, disconnect and token rotation.

## Security and cost boundaries

- Authorization occurs on the official OpenRouter website; SuperIA does not ask for or store the user's OpenRouter password.
- OAuth uses PKCE and a short-lived, single-use state.
- The provider key is encrypted at rest in the backend credential vault and scoped to the authenticated SuperIA device.
- The adapter fetches the live model catalogue and accepts only concrete model IDs ending in `:free` with explicit zero prompt and completion pricing.
- The dynamic `openrouter/free` alias, paid model IDs, credit use, paid fallback and automatic retry are rejected.
- The user must explicitly connect their own OpenRouter account. This is not a no-account service and free model quotas are limited (currently 50 requests/day and 20/minute on the Free plan).
- OpenRouter's Free plan has no payment options, but it does not provide paid-plan features such as budgets/spend controls. SuperIA therefore enforces its own strict free-model allow-list and does not add credits.
- No credentials were created or inserted by this code change.

## Still to verify

- The OAuth callback and connection flow must be tested end-to-end on a deployed HTTPS backend and a real Android device.
- The Android UI change must pass CI and be tested on the user's phone.
- Google Docs still needs a user-authorized Google OAuth client and deployment configuration before direct document creation can be enabled.
- Anytype's local API requires the Anytype app's pairing/approval flow and a reachable local service; Android-device compatibility is not yet demonstrated.
- Perplexity, Playground AI, Fotor, CapCut and Pollar remain external website/service entries only; cataloguing them does not integrate their web apps.

## Scope

All work is on `integration/magiciaedit-audit`; `main` is unchanged. No APK was generated.
