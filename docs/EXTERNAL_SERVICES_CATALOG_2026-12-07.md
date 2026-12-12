# External AI, productivity and research services — 7 December 2026

This inventory is a screening record, not a claim that every service has been integrated into SuperIA. It distinguishes a free consumer website from a free developer API. A website quota must never be treated as an API entitlement.

## Requested services

| Service | What it is useful for | Access found | SuperIA decision |
|---|---|---|---|
| Amazon Freevee | Free ad-supported streaming | Standalone service/app discontinued in August 2025; content moved to Prime Video | Do not integrate Freevee as an active service |
| Google Docs | Create, read and edit documents | Official Docs API standard usage has no additional charge within quotas; the current Italian limits page warns that quota increases/excess use may incur Google Cloud billing during 2026; requires Google Cloud project and OAuth | Good candidate for a permission-based document connector; no paid quota tier |
| Perplexity | Web research with cited answers | Consumer Free plan offers basic searches and limited advanced searches; API is separate | Optional external research app; do not assume free API access |
| Playground AI | Image generation and design | Free web tier has limited image generation; API access is restricted/request-based | Link-out only; not a free API integration |
| Fotor | Image generation/editing, enhancement and some video tools | Official API has a small developer trial (50 tokens); ongoing calls consume paid tokens | Exclude from automatic routing; website free tier is separate |
| CapCut | Manual video editing, templates and captions | Free basic editor; Pro/AI credits and advanced features paid; no public official editing/render API verified | Link-out only; never automate private endpoints or scrape the app |
| Anytype | Local-first notes, knowledge base and object/document management | Official local API runs with the Anytype app (default localhost:31009); API v2 is pre-release | Candidate for opt-in local integration; verify Android availability and pairing first |
| Pollar | European news summaries, search and source links | Free anonymous reading; not a general AI model; no public API verified | Optional news source link only |

## Similar services researched

| Service | Useful capability | Free/API status | Decision |
|---|---|---|---|
| Google Gemini API | Chat, multimodal input and selected image/audio models | Official free tier for selected models with quotas; some user data may be used to improve Google products; payment-method and account hard-stop requirements need confirmation | Candidate; do not enable paid billing |
| OpenRouter Free Models | One API for multiple free chat models | Official `:free` model variants are $0; free plan has 20 requests/minute and 50 requests/day; free variants do not require credit purchases. Other $0 models may require a funded account | Strong candidate for controlled testing, but keep automatic routing disabled until data-policy review and model allow-list enforcement |
| Mistral API / La Plateforme | Chat and document/speech models | Official free experimentation tier exists; current per-model quotas, card requirement and hard-stop behavior need confirmation | Candidate, not auto-routed |
| Hugging Face Inference Providers | Large selection of hosted models | Free account gets $0.10 monthly credits; extra use requires purchased credits/pay-as-you-go | Not a sustainable free provider; exclude from automatic routing |
| Cerebras Inference | Fast hosted open-model inference | $5 trial requires a valid payment method and expires after 30 days; usage pauses when exhausted unless paid credits are bought | Exclude under the no-card rule |

## Existing catalog entries retained

The existing inventory continues to include Google Flow, Google Pomelli, Fish Audio, Groq Whisper, Deepgram, AssemblyAI, Speechmatics, ElevenLabs, Leonardo AI, Ideogram, Adobe Firefly, Dreamina, PixVerse, Kling, Runway, Suno and Artflow. Their API/web-app/free-tier distinctions remain in `services/api/src/app/providers/media_catalog.py`.

## Safety and cost rules

1. A free website plan does not grant API access.
2. Do not scrape websites, automate consumer web apps, call private endpoints, or bypass account limits.
3. Do not store provider passwords or personal API keys in the repository or Android APK.
4. Any future account-based integration must use explicit user authorization and secure secret storage.
5. No provider enters automatic routing unless its exact model is $0, no payment method is required, a hard quota stop is verified, and its data policy is approved.
6. Never silently upgrade a provider account, attach a payment method, buy credits, or fall back from a free model to a paid model.
7. For Anytype, local API availability must be proven on the supported Android device before implementation is advertised.
8. For Google Docs, use the standard API quotas and OAuth scopes requested only when the user asks for document access; do not turn on paid Workspace/MCP tiers.

## Official references

- Freevee transition: https://www.latimes.com/entertainment-arts/business/story/2024-11-13/amazons-freevee-to-shut-down and https://techcrunch.com/2025/07/02/amazon-is-shutting-down-its-freevee-app-in-august/
- Google Docs API limits: https://developers.google.com/workspace/docs/api/limits?hl=it
- Perplexity plans: https://www.perplexity.ai/enterprise/pricing and https://www.perplexity.ai/help-center/en/articles/11187416-which-perplexity-subscription-plan-is-right-for-you
- Playground pricing: https://playgroundai.com/design/pricing
- Fotor developer API: https://developers.fotor.com/ and https://docs.fotor.com/
- CapCut pricing: https://www.capcut.com/pricing
- Anytype API: https://developers.anytype.io/ and https://developers.anytype.io/docs/reference/v2/anytype-api/
- Pollar help: https://new.pollar.news/en/help
- Gemini API pricing: https://ai.google.dev/gemini-api/docs/pricing
- OpenRouter free models and pricing: https://openrouter.ai/collections/free-models/ and https://openrouter.ai/pricing
- Mistral pricing: https://mistral.ai/pricing/ and free API tier announcement: https://mistral.ai/news/september-24-release/
- Hugging Face inference billing: https://huggingface.co/docs/inference-providers/pricing
- Cerebras pricing: https://www.cerebras.ai/pricing

## Implementation status

- Added these services and capability classifications to the SuperIA provider catalog.
- Google Docs now has a basic, user-confirmed Android share handoff from both assistant chat replies and selected extracted documents; this is not yet a direct OAuth/Docs API connector. See [Google Docs handoff](GOOGLE_DOCS_ANDROID_HANDOFF_2026-12-07.md).
- Added regression tests to ensure web-only/free-trial services are not mistaken for free APIs.
- No new third-party account was created, no API key was requested or stored, and no external API was called.
- No paid service has been activated.
- The current change is on `integration/magiciaedit-audit`, not `main`.
