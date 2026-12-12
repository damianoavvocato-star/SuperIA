# Google Docs and Anytype connector decision — 7 December 2026

## Google Docs

### Working now
SuperIA already offers an explicit Android share handoff:
- Each assistant reply has a **Docs** action that opens the Android share chooser with that reply's text.
- A selected imported document offers **Invia a Google Docs**, sharing its extracted text through the same chooser.
- The user chooses Google Docs (if installed) and confirms the destination. SuperIA does not sign in to Google or create a cloud document silently.

This is a handoff, not a direct Docs API integration.

### Direct API prerequisites
The repository currently has no Google Android OAuth client ID, registered package/signing fingerprint, configured consent screen, or enabled Docs API project. The Android app ID is `it.superiaprivata.app`, but a developer must register the correct signing certificate fingerprints in Google Cloud before authorization can be tested.

Google's Android authorization flow should use the Android app client and the Android Authorization API, not a web OAuth client. Request the narrow `drive.file` scope only, which is limited to files created/opened by this app. Do not request full Drive access. Store only tokens needed by the chosen flow using Android secure storage; do not put credentials in source code or commit secrets.

Google documentation:
- Android authorization: https://developer.android.com/identity/authorization
- Docs API scopes: https://developers.google.com/workspace/docs/api/auth
- OAuth client types and registration: https://developers.google.com/identity/protocols/oauth2
- Docs API limits: https://developers.google.com/workspace/docs/api/limits?hl=it

### Cost guardrails
- Do not enable billing, upgrade a Google Cloud project, or request a paid quota increase.
- Keep the existing share handoff available if OAuth is not configured or consent is denied.
- Direct API creation must fail closed at the free quota; no paid fallback.
- The Italian quota page warns that quota increases/excess use may incur Google Cloud billing. Treat the standard quota as a hard ceiling.

## Anytype

### Verified architecture
Anytype's official Local API runs with **Anytype Desktop on the same computer** at `http://127.0.0.1:31009` by default. Pairing starts with a challenge request; the user approves the app and spaces inside Anytype Desktop and obtains a four-digit code, which is exchanged for a bearer API key.

Official references:
- API overview and v2 status: https://developers.anytype.io/docs/reference/v2/anytype-api/
- Authentication/pairing: https://developers.anytype.io/docs/guides/get-started/authentication/
- Anytype Local API announcement: https://any.coop/A7uPLd1Nea4F2y7hnmkJGik5zcUfzTwFxvsH8AAkzLnzf4Ju/anytype-api-and-mcp-server

### Why SuperIA Android cannot connect directly yet
The loopback address `127.0.0.1` on the Realme C75 refers to the phone itself, not the user's PC. The Desktop API is not a hosted cloud endpoint and should not be exposed over an untrusted network. A direct integration would require a separately designed desktop companion with an authenticated, encrypted, user-enabled bridge/tunnel, plus explicit approval and revocation. This is not present in the repository.

API v2 is marked pre-release by Anytype. For now, Anytype remains catalogued as a possible desktop-side integration, not an operational SuperIA Android connector. Do not ask the user to paste an Anytype API key into chat or store it in the Android app without a reviewed secure bridge.

## Decision and next steps

1. Keep Google Docs share handoff as the functional fallback.
2. Do not implement fake OAuth screens or claim direct cloud document creation until the owner supplies/registers the Google Android OAuth client configuration and the correct signing fingerprints.
3. Keep Anytype marked as desktop-local only. Revisit only if a trusted desktop companion/bridge is explicitly designed and tested.
4. No paid plans, card details, billing activation, API keys, or provider passwords are introduced.
5. Work remains on `integration/magiciaedit-audit`; `main` is untouched. No APK is generated in this phase.
