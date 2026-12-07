# Google Docs handoff in SuperIA — 7 December 2026

## Implemented

The private document archive now offers an **“Invia a Google Docs”** action for the currently selected extracted document.

Assistant replies in the main chat also expose a compact **“Docs”** action, so the user can send generated text to the Android share chooser without leaving the chat.

- Uses Android's standard `ACTION_SEND` intent with MIME type `text/plain`.
- Transfers the selected document title and extracted text to the Android share chooser.
- The user must explicitly select Google Docs (if installed) or another compatible destination.
- The original encrypted archive remains in SuperIA; sharing creates a separate copy in the chosen app.
- No Google password, OAuth token, API key, or payment method is requested or stored by SuperIA.
- No Google API call is made and no cloud document is created silently.

## Deliberate limitations

This is a user-controlled Android handoff, not a full Google Docs API connector. It currently supports text extracted from a selected imported document. Formatting, images, tables, comments, collaborative editing, listing existing Drive files, and direct creation through the Docs API are not implemented.

A full Docs API connection requires a Google Cloud project, an Android OAuth client configuration, verified redirect/deep-link handling, narrowly scoped Google authorization, encrypted per-device refresh-token storage, token revocation, and strict quota safeguards. No client ID or Google project configuration is present in the repository, so the app must not pretend that direct OAuth/API access is already active. Any future API implementation must remain within the free quota and fail closed rather than enabling paid billing.

## Verification

- Code change is isolated to the selected-document action in `DocumentsPanel.kt`.
- CI validation is required after this commit.
- Real-device handoff to Google Docs still needs testing on the Realme C75, including behavior when Google Docs is not installed.

## Source

- Google Docs API: https://developers.google.com/workspace/docs/api
- Android sharing data: https://developer.android.com/training/sharing/send
- Google Docs API limits: https://developers.google.com/workspace/docs/api/limits?hl=it

No provider account, Google Cloud project, billing profile, or API credential was created or configured.
