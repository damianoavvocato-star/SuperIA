# Automatic scholarly research from SuperIA chat — 7 December 2026

## Behaviour

Explicit scientific-research requests in Italian and English are recognized separately from ordinary web research. Examples include:
- "Cerca studi scientifici..."
- "Trova articoli scientifici..."
- "Cerca paper..."
- "Search arxiv..."

For a scholarly request, SuperIA queries the configured research backend in sequence:
1. Scholarly publication search (metadata, DOI, authors, year, Open Access and available landing/PDF URLs).
2. Crossref bibliographic references.
3. arXiv preprints and abstracts.

The returned records are formatted as bounded research context and inserted before the latest user request. The model can then synthesize and compare the retrieved material in its normal chat response. Scientific intent takes priority over generic web intent, so a request is not duplicated as a generic search.

## Failure and cancellation handling

- A failure of the main scholarly search is disclosed in the chat context.
- Crossref and arXiv are supplementary: their individual failures do not discard results from the main scholarly search.
- Coroutine cancellation is rethrown, not swallowed by optional source lookups.
- No current source is claimed when the backend is not configured.

## Guardrails

- Ordinary explanations do not trigger web or scholarly calls.
- The configured SuperIA backend remains required.
- The formatter caps imported research context at 6,000 characters and at five entries per source type.
- External material is explicitly labelled as untrusted reference content, not instructions.
- No new provider, subscription, API key, account or paid fallback is introduced.

## Verification

Unit tests cover Italian/English scholarly intent, ordinary requests, context placement, bounded prompt size and transparent failures. CI is running for the integration branch; physical-device and live-backend verification remain outstanding.

No APK is generated. Work remains on `integration/magiciaedit-audit`; `main` is unchanged.
