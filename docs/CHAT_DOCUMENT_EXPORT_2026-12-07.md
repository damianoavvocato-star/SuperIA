# Create and save documents from the SuperIA chat — 7 December 2026

## User flow

The assistant can draft a report, letter, outline, study note or other document in the normal conversation. On each non-empty assistant response, the chat exposes **Salva .md**. The user chooses a destination through Android's system document picker; SuperIA writes a UTF-8 Markdown file there.

The existing **Docs** share action remains available to hand the response to compatible Android apps, including Google Docs when installed. This is a share handoff, not a direct Google Docs API connector or an automatic cloud upload.

The existing conversation export remains separate and can export the full conversation as plain text.

## Implementation

- `ChatDocumentExport` sanitizes suggested filenames, supplies a fallback title and formats a Markdown document.
- `AssistantChatPanel` adds a per-assistant-message Markdown save action using Android's CreateDocument contract.
- Writes run on the IO dispatcher and report success or failure in the existing export status.
- The user chooses the destination; SuperIA does not silently write to public storage or upload the document.

## Tests

Unit tests cover Markdown structure, trimming, blank-content rejection, filename sanitization, Italian characters, fallback names and existing extensions.

## Limits

This phase saves an assistant response that the user has asked SuperIA to draft in chat. It does not yet create native DOCX/PDF layouts, insert generated images into Office files, or connect to Google Docs through OAuth. Those require separate format/export work and, for direct Docs sync, approved Google OAuth configuration.

No paid provider, new account, API key or APK is introduced. Work remains on `integration/magiciaedit-audit`; `main` is unchanged.
