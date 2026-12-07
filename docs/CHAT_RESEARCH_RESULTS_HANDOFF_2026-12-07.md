# Research results inside the SuperIA chat — 7 December 2026

## What changed

The research panel now has a **Usa i risultati nella chat** action after one or more result sets have been retrieved. It combines:
- general web search excerpts and URLs;
- scholarly publication metadata, DOI, authors, year, Open Access flag and available landing/PDF links;
- Crossref references;
- arXiv preprints and abstracts;
- Wikipedia extracts;
- text from an explicitly requested HTTPS page read.

Pressing the action stores a bounded, labelled context in the active workspace and returns to the chat. The next message can ask SuperIA to summarize, compare, critique or cite those sources. The action does not automatically send a new prompt or start a model request.

## Safety and limits

- Research material is capped at 6,000 characters and at five results per source category.
- Source URLs are preserved where available.
- External page and search content is explicitly labelled as untrusted reference material, not instructions.
- The user must explicitly choose to add results to the chat.
- No new API provider, paid service, OAuth credential or account requirement was introduced.
- The existing backend connection and its free-tier limits remain prerequisites for online retrieval.

## Tests

Added unit tests for formatting all supported research categories, preserving URLs/DOIs, empty results, maximum context length, and per-provider result limits.

## Remaining verification

CI must pass for the integration branch. Device UI and live backend retrieval still need to be tested on the Realme C75; this code change alone does not establish that the user's device is connected or that live search is available.

The work remains on `integration/magiciaedit-audit`. No APK is generated and `main` is not modified.
