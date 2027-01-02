"""Catalog of external creative AI services; not a claim of live integration.

Only an API with verified zero-price usage, no payment method, a hard quota
stop, and approved data handling may enter automatic routing. Website free
plans are recorded separately and are never treated as API entitlements.
"""
from dataclasses import dataclass
from enum import StrEnum


class AccessMode(StrEnum):
    OFFICIAL_API = "official_api"
    WEB_APP_ONLY = "web_app_only"
    API_PAID_OR_PREPAID = "api_paid_or_prepaid"
    UNVERIFIED = "unverified"
    LOCAL_API = "local_api"
    DISCONTINUED = "discontinued"


class Capability(StrEnum):
    IMAGE_GENERATION = "image_generation"
    IMAGE_EDITING = "image_editing"
    VIDEO_GENERATION = "video_generation"
    VIDEO_EDITING = "video_editing"
    TEXT_TO_SPEECH = "text_to_speech"
    SPEECH_TO_TEXT = "speech_to_text"
    MUSIC_GENERATION = "music_generation"
    SOCIAL_CONTENT = "social_content"
    CHAT_COMPLETION = "chat_completion"
    WEB_RESEARCH = "web_research"
    DOCUMENT_CREATION = "document_creation"
    KNOWLEDGE_MANAGEMENT = "knowledge_management"
    NEWS_RESEARCH = "news_research"
    TRAFFIC_INFORMATION = "traffic_information"
    STREAMING_VIDEO = "streaming_video"


@dataclass(frozen=True)
class MediaProvider:
    id: str
    name: str
    capabilities: frozenset[Capability]
    access_mode: AccessMode
    official_url: str
    free_web_tier: bool
    api_zero_price_model: str | None = None
    api_zero_cost_verified: bool = False
    no_payment_method_verified: bool = False
    hard_stop_verified: bool = False
    data_policy_approved: bool = False
    notes: str = ""

    @property
    def eligible_for_automatic_routing(self) -> bool:
        return (
            self.access_mode is AccessMode.OFFICIAL_API
            and self.api_zero_cost_verified
            and self.no_payment_method_verified
            and self.hard_stop_verified
            and self.data_policy_approved
            and bool(self.api_zero_price_model)
        )


_PROVIDERS = (
    MediaProvider(
        id="google_docs", name="Google Docs",
        capabilities=frozenset({Capability.DOCUMENT_CREATION}),
        access_mode=AccessMode.OFFICIAL_API, official_url="https://developers.google.com/workspace/docs/api",
        free_web_tier=True,
        notes="Official Docs API standard usage is available at no additional cost within quotas. Android currently supports an explicit ACTION_SEND handoff from chat replies and imported document text; this does not create a cloud document directly. Direct Docs API OAuth is blocked until an Android OAuth client, package signing fingerprints, consent configuration and API enablement are supplied. The Italian limits page warns quota increases/excess use may incur Google Cloud billing; enforce conservative quotas and never enable paid tiers. This is a document service, not an AI model.",
    ),
    MediaProvider(
        id="anytype", name="Anytype",
        capabilities=frozenset({Capability.KNOWLEDGE_MANAGEMENT, Capability.DOCUMENT_CREATION}),
        access_mode=AccessMode.LOCAL_API, official_url="https://developers.anytype.io/",
        free_web_tier=True,
        notes="Official API runs only with Anytype Desktop on that same computer at loopback localhost:31009; pairing approval occurs inside Desktop. An Android phone cannot reach a PC loopback endpoint, and the Anytype Android app does not expose this Desktop API. Direct phone integration is therefore blocked without a separately designed, explicitly enabled secure desktop companion/tunnel. API v2 is pre-release; do not claim a working Android connector or expose the bearer key over an untrusted LAN.",
    ),
    MediaProvider(
        id="perplexity", name="Perplexity",
        capabilities=frozenset({Capability.WEB_RESEARCH}),
        access_mode=AccessMode.WEB_APP_ONLY, official_url="https://www.perplexity.ai/",
        free_web_tier=True,
        notes="Free consumer plan supports basic web searches with citations and limited Pro/Research features. The developer API is a separate product and is not included as a free API entitlement. Use as an optional external research destination, not an automatic API route.",
    ),
    MediaProvider(
        id="playground_ai", name="Playground AI",
        capabilities=frozenset({Capability.IMAGE_GENERATION, Capability.IMAGE_EDITING}),
        access_mode=AccessMode.WEB_APP_ONLY, official_url="https://playgroundai.com/design/pricing",
        free_web_tier=True,
        notes="Free web plan has limited image generation and monthly model credits. API access is currently restricted/request-based and not a generally available free API.",
    ),
    MediaProvider(
        id="fotor", name="Fotor",
        capabilities=frozenset({Capability.IMAGE_GENERATION, Capability.IMAGE_EDITING, Capability.VIDEO_GENERATION, Capability.VIDEO_EDITING}),
        access_mode=AccessMode.API_PAID_OR_PREPAID, official_url="https://developers.fotor.com/",
        free_web_tier=True,
        notes="Official API offers a 50-token developer trial after registration; ongoing API calls consume tokens and top-ups are paid. Website free tools do not grant free API use. Excluded from automatic routing.",
    ),
    MediaProvider(
        id="capcut", name="CapCut",
        capabilities=frozenset({Capability.VIDEO_EDITING}),
        access_mode=AccessMode.WEB_APP_ONLY, official_url="https://www.capcut.com/pricing",
        free_web_tier=True,
        notes="Free plan includes basic manual editing; advanced AI features/credits and Pro features are paid. No public official editing/render API was verified. Do not automate the website or use private endpoints.",
    ),
    MediaProvider(
        id="gdelt_news", name="GDELT DOC 2.0",
        capabilities=frozenset({Capability.NEWS_RESEARCH}),
        access_mode=AccessMode.OFFICIAL_API, official_url="https://www.gdeltproject.org/",
        free_web_tier=True, api_zero_price_model="public-doc-api-no-key",
        api_zero_cost_verified=True, no_payment_method_verified=True, hard_stop_verified=True,
        notes="Integrated in SuperIA through the public DOC 2.0 article-list endpoint. No account or API key. Conservative server-side limits apply; results are article metadata and links, not full article text. Attribution to GDELT Project is included. Not an AI model and not eligible for automatic model routing.",
    ),
    MediaProvider(
        id="cciss_traffic", name="CCISS Traffic RSS",
        capabilities=frozenset({Capability.TRAFFIC_INFORMATION}),
        access_mode=AccessMode.OFFICIAL_API, official_url="https://www.cciss.it/web/cciss/rss-feed",
        free_web_tier=True, api_zero_price_model="public-official-rss-no-key",
        api_zero_cost_verified=True, no_payment_method_verified=True, hard_stop_verified=True,
        notes="Integrated in SuperIA via the official CCISS RSS feed. No account or API key. Returns a rolling selection of published alerts, not a complete list of active events; may include planned notices. Empty results never mean the road is clear. Attribution and official source links are preserved.",
    ),
    MediaProvider(
        id="tomtom_traffic", name="TomTom Traffic API",
        capabilities=frozenset({Capability.TRAFFIC_INFORMATION}),
        access_mode=AccessMode.OFFICIAL_API, official_url="https://docs.tomtom.com/pricing",
        free_web_tier=True, api_zero_price_model="traffic-incidents-and-flow-free-monthly-quota",
        api_zero_cost_verified=True, no_payment_method_verified=True,
        notes="Official pricing lists a no-card free monthly quota (Traffic Incidents 2,500/month; Traffic Flow segment data 20,000/month). Requires TomTom developer account and API key; no project key supplied, so not connected or called. Usage must be capped server-side before enabling. Do not silently use paid overages.",
    ),
    MediaProvider(
        id="pollar_news", name="Pollar",
        capabilities=frozenset({Capability.NEWS_RESEARCH}),
        access_mode=AccessMode.WEB_APP_ONLY, official_url="https://new.pollar.news/",
        free_web_tier=True,
        notes="Free European news-reading service with anonymous access to summaries, search and source links. It is not a general AI model; no official public API was verified. Keep as an optional news source only.",
    ),
    MediaProvider(
        id="amazon_freevee", name="Amazon Freevee",
        capabilities=frozenset({Capability.STREAMING_VIDEO}),
        access_mode=AccessMode.DISCONTINUED, official_url="https://www.primevideo.com/",
        free_web_tier=False,
        notes="Standalone Freevee app/service was discontinued in August 2025 and its free content moved to Prime Video. Not an active integration target.",
    ),
    MediaProvider(
        id="gemini_api", name="Google Gemini API",
        capabilities=frozenset({Capability.CHAT_COMPLETION, Capability.IMAGE_GENERATION, Capability.SPEECH_TO_TEXT}),
        access_mode=AccessMode.OFFICIAL_API, official_url="https://ai.google.dev/gemini-api/docs/pricing",
        free_web_tier=True, api_zero_price_model="selected-free-tier-models",
        api_zero_cost_verified=True,
        notes="Official pricing offers selected models with free input/output tokens and limited quotas. Free-tier data may be used to improve Google products. Payment-method requirements and a guaranteed account-level hard stop must be verified before routing; never upgrade the project to paid billing automatically.",
    ),
    MediaProvider(
        id="openrouter_free", name="OpenRouter Free Models",
        capabilities=frozenset({Capability.CHAT_COMPLETION}),
        access_mode=AccessMode.OFFICIAL_API, official_url="https://openrouter.ai/collections/free-models/",
        free_web_tier=True, api_zero_price_model="model-id-suffix-:free",
        api_zero_cost_verified=True, no_payment_method_verified=True, hard_stop_verified=True,
        notes="Official Free plan lists $0 :free model variants, no payment options, and limits of 20 requests/minute and 50/day. Never use non-:free models or enable credit purchases. Data-policy review remains required before automatic routing.",
    ),
    MediaProvider(
        id="mistral_api", name="Mistral API",
        capabilities=frozenset({Capability.CHAT_COMPLETION, Capability.SPEECH_TO_TEXT}),
        access_mode=AccessMode.OFFICIAL_API, official_url="https://mistral.ai/pricing/",
        free_web_tier=True, api_zero_price_model="free-tier-eligible-models",
        api_zero_cost_verified=True,
        notes="Mistral documents a free experimentation tier on La Plateforme/Studio, but current model quotas, card requirement and hard-stop behavior need verification. Paid token-priced APIs are not allowed in automatic routing.",
    ),
    MediaProvider(
        id="huggingface_inference", name="Hugging Face Inference Providers",
        capabilities=frozenset({Capability.CHAT_COMPLETION, Capability.IMAGE_GENERATION, Capability.SPEECH_TO_TEXT}),
        access_mode=AccessMode.OFFICIAL_API, official_url="https://huggingface.co/docs/inference-providers/pricing",
        free_web_tier=True,
        notes="Free accounts receive $0.10 monthly inference credits; extra usage requires purchasing credits/pay-as-you-go. Not a sustainable free provider and not eligible for automatic routing.",
    ),
    MediaProvider(
        id="cerebras_inference", name="Cerebras Inference",
        capabilities=frozenset({Capability.CHAT_COMPLETION}),
        access_mode=AccessMode.API_PAID_OR_PREPAID, official_url="https://www.cerebras.ai/pricing",
        free_web_tier=False,
        notes="Developer trial credit requires a valid payment method and expires after 30 days; usage pauses when exhausted unless paid credits are purchased. Excluded by the no-card requirement.",
    ),
    MediaProvider(
        id="google_flow", name="Google Flow",
        capabilities=frozenset({Capability.IMAGE_GENERATION, Capability.IMAGE_EDITING, Capability.VIDEO_GENERATION, Capability.VIDEO_EDITING}),
        access_mode=AccessMode.WEB_APP_ONLY, official_url="https://labs.google/fx/tools/flow",
        free_web_tier=True,
        notes="Free web allowance is advertised; no public official API for Flow itself is verified. Do not automate its website or treat web credits as API quota.",
    ),
    MediaProvider(
        id="google_pomelli", name="Google Pomelli",
        capabilities=frozenset({Capability.IMAGE_GENERATION, Capability.VIDEO_GENERATION, Capability.SOCIAL_CONTENT}),
        access_mode=AccessMode.WEB_APP_ONLY, official_url="https://labs.google.com/pomelli/about",
        free_web_tier=True,
        notes="Google Labs describes a no-charge standalone experiment; no public API is verified.",
    ),
    MediaProvider(
        id="fish_audio", name="Fish Audio",
        capabilities=frozenset({Capability.TEXT_TO_SPEECH}),
        access_mode=AccessMode.OFFICIAL_API, official_url="https://docs.fish.audio/",
        free_web_tier=True, api_zero_price_model="s3-pro-free",
        api_zero_cost_verified=True,
        notes="Current API pricing lists s3-pro-free at $0 under Fair Use. API is pay-as-you-go; no monthly minimum. Automatic routing remains disabled until account-level no-card and a hard spending/usage stop are verified. STT endpoints are paid.",
    ),
    MediaProvider(
        id="groq_whisper", name="Groq Whisper",
        capabilities=frozenset({Capability.SPEECH_TO_TEXT}),
        access_mode=AccessMode.OFFICIAL_API, official_url="https://console.groq.com/docs/speech-to-text",
        free_web_tier=False, api_zero_price_model="whisper-large-v3-turbo",
        api_zero_cost_verified=True, hard_stop_verified=True,
        notes="Official API docs publish a rate-limited Whisper tier and organization-level audio/request quotas. No payment-card requirement for account signup is not yet verified here, so automatic routing remains disabled. Enforce the documented free-tier model and limits; never switch to a paid model.",
    ),
    MediaProvider(
        id="deepgram_stt", name="Deepgram",
        capabilities=frozenset({Capability.SPEECH_TO_TEXT, Capability.TEXT_TO_SPEECH}),
        access_mode=AccessMode.OFFICIAL_API, official_url="https://deepgram.com/pricing",
        free_web_tier=False,
        notes="Official pricing advertises a one-time $200 API credit with no card and no expiration; after credit, usage is pay-as-you-go. Not eligible for automatic routing until a guaranteed no-charge hard stop is verified.",
    ),
    MediaProvider(
        id="assemblyai_stt", name="AssemblyAI",
        capabilities=frozenset({Capability.SPEECH_TO_TEXT}),
        access_mode=AccessMode.OFFICIAL_API, official_url="https://www.assemblyai.com/pricing/",
        free_web_tier=False,
        notes="Official pricing advertises free transcription access without a card (up to 185 hours prerecorded and 333 hours streaming). Free balance is finite and account upgrade/top-up is needed after exhaustion; no automatic routing until the account-level hard stop is verified.",
    ),
    MediaProvider(
        id="speechmatics_stt", name="Speechmatics",
        capabilities=frozenset({Capability.SPEECH_TO_TEXT, Capability.TEXT_TO_SPEECH}),
        access_mode=AccessMode.OFFICIAL_API, official_url="https://www.speechmatics.com/",
        free_web_tier=False,
        notes="Official site advertises $100 API credit without a card and 55+ languages. Credit is finite; automatic routing is disabled pending verification of post-credit hard stop and account-level safeguards.",
    ),
    MediaProvider(
        id="elevenlabs", name="ElevenLabs",
        capabilities=frozenset({Capability.TEXT_TO_SPEECH, Capability.SPEECH_TO_TEXT}),
        access_mode=AccessMode.OFFICIAL_API, official_url="https://elevenlabs.io/pricing",
        free_web_tier=True,
        notes="Free web/API starter credits are advertised, but the API pricing is metered in USD. Not approved as a zero-cost permanent API route.",
    ),
    MediaProvider(
        id="leonardo_ai", name="Leonardo AI",
        capabilities=frozenset({Capability.IMAGE_GENERATION, Capability.IMAGE_EDITING, Capability.VIDEO_GENERATION}),
        access_mode=AccessMode.API_PAID_OR_PREPAID, official_url="https://leonardo.ai/pricing",
        free_web_tier=True,
        notes="Free web tokens are separate from API access; API requires purchased credits/pay-as-you-go.",
    ),
    MediaProvider(
        id="ideogram", name="Ideogram",
        capabilities=frozenset({Capability.IMAGE_GENERATION, Capability.IMAGE_EDITING}),
        access_mode=AccessMode.API_PAID_OR_PREPAID, official_url="https://ideogram.ai/pricing/",
        free_web_tier=False,
        notes="Hosted API requires prepaid balance/payment method; no free API route.",
    ),
    MediaProvider(
        id="adobe_firefly", name="Adobe Firefly",
        capabilities=frozenset({Capability.IMAGE_GENERATION, Capability.IMAGE_EDITING, Capability.VIDEO_GENERATION, Capability.VIDEO_EDITING}),
        access_mode=AccessMode.WEB_APP_ONLY, official_url="https://firefly.adobe.com/",
        free_web_tier=True,
        notes="Complimentary web generations are limited; no no-cost public API entitlement verified.",
    ),
    MediaProvider(
        id="dreamina", name="Dreamina",
        capabilities=frozenset({Capability.IMAGE_GENERATION, Capability.IMAGE_EDITING, Capability.VIDEO_GENERATION}),
        access_mode=AccessMode.UNVERIFIED, official_url="https://dreamina.capcut.com/",
        free_web_tier=True,
        notes="Free web availability varies by region/account; official no-cost API entitlement not verified.",
    ),
    MediaProvider(
        id="pixverse", name="PixVerse",
        capabilities=frozenset({Capability.IMAGE_GENERATION, Capability.VIDEO_GENERATION, Capability.VIDEO_EDITING}),
        access_mode=AccessMode.UNVERIFIED, official_url="https://pixverse.ai/",
        free_web_tier=True,
        notes="Public free web quota does not establish a free official API entitlement; verify current API terms before integration.",
    ),
    MediaProvider(
        id="kling_ai", name="Kling AI",
        capabilities=frozenset({Capability.IMAGE_GENERATION, Capability.VIDEO_GENERATION, Capability.VIDEO_EDITING}),
        access_mode=AccessMode.API_PAID_OR_PREPAID, official_url="https://kling.ai/dev",
        free_web_tier=True,
        notes="Official API documentation describes purchasing resource packages/top-ups.",
    ),
    MediaProvider(
        id="runway", name="Runway",
        capabilities=frozenset({Capability.IMAGE_GENERATION, Capability.VIDEO_GENERATION, Capability.VIDEO_EDITING}),
        access_mode=AccessMode.API_PAID_OR_PREPAID, official_url="https://runwayml.com/",
        free_web_tier=True,
        notes="Web trial credits are not a permanent free API allowance; API is metered.",
    ),
    MediaProvider(
        id="suno", name="Suno",
        capabilities=frozenset({Capability.MUSIC_GENERATION}),
        access_mode=AccessMode.WEB_APP_ONLY, official_url="https://suno.com/pricing",
        free_web_tier=True,
        notes="Free web plan advertises daily song credits; no official public generation API entitlement verified.",
    ),
    MediaProvider(
        id="artflow", name="Artflow",
        capabilities=frozenset({Capability.IMAGE_GENERATION, Capability.VIDEO_GENERATION}),
        access_mode=AccessMode.UNVERIFIED, official_url="https://artflow.ai/",
        free_web_tier=False,
        notes="Previously researched as discontinued; excluded pending a verified official service restart.",
    ),
)


def list_media_providers() -> tuple[MediaProvider, ...]:
    """Return a stable, immutable provider catalog."""
    return _PROVIDERS


def get_media_provider(provider_id: str) -> MediaProvider | None:
    return next((item for item in _PROVIDERS if item.id == provider_id), None)


def automatic_media_providers(capability: Capability) -> tuple[MediaProvider, ...]:
    """Fail closed: no candidate is routed without every explicit approval."""
    return tuple(
        item for item in _PROVIDERS
        if capability in item.capabilities and item.eligible_for_automatic_routing
    )
