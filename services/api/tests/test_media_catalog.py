from app.providers.media_catalog import (
    AccessMode,
    Capability,
    automatic_media_providers,
    get_media_provider,
    list_media_providers,
)


def test_catalog_contains_the_requested_creative_services():
    ids = {provider.id for provider in list_media_providers()}
    assert {
        "google_flow", "google_pomelli", "fish_audio", "elevenlabs",
        "leonardo_ai", "ideogram", "adobe_firefly", "dreamina",
        "pixverse", "kling_ai", "runway", "suno", "artflow",
        "groq_whisper", "deepgram_stt", "assemblyai_stt", "speechmatics_stt",
        "google_docs", "anytype", "perplexity", "playground_ai", "fotor",
        "capcut", "pollar_news", "amazon_freevee", "gemini_api",
        "openrouter_free", "mistral_api", "huggingface_inference", "cerebras_inference",
        "gdelt_news", "tomtom_traffic", "cciss_traffic",
    } <= ids


def test_free_website_credits_are_not_treated_as_free_api_access():
    for provider in list_media_providers():
        if provider.free_web_tier and provider.access_mode is not AccessMode.OFFICIAL_API:
            assert provider.eligible_for_automatic_routing is False


def test_fish_audio_is_a_zero_price_tts_candidate_but_not_automatically_routed():
    fish = get_media_provider("fish_audio")
    assert fish is not None
    assert fish.api_zero_price_model == "s3-pro-free"
    assert fish.api_zero_cost_verified is True
    assert Capability.TEXT_TO_SPEECH in fish.capabilities
    assert Capability.SPEECH_TO_TEXT not in fish.capabilities
    assert fish.eligible_for_automatic_routing is False


def test_no_provider_is_automatically_routed_before_all_free_guards_are_verified():
    for capability in Capability:
        assert automatic_media_providers(capability) == ()


def test_paid_api_services_are_explicitly_excluded():
    for provider_id in ("ideogram", "leonardo_ai", "kling_ai", "runway"):
        provider = get_media_provider(provider_id)
        assert provider is not None
        assert provider.access_mode is AccessMode.API_PAID_OR_PREPAID
        assert not provider.eligible_for_automatic_routing


def test_unknown_provider_returns_none():
    assert get_media_provider("made_up_provider") is None


def test_speech_to_text_api_candidates_are_catalogued_but_fail_closed():
    groq = get_media_provider("groq_whisper")
    assert groq is not None
    assert Capability.SPEECH_TO_TEXT in groq.capabilities
    assert groq.api_zero_price_model == "whisper-large-v3-turbo"
    assert groq.api_zero_cost_verified is True
    assert groq.no_payment_method_verified is False
    assert groq.eligible_for_automatic_routing is False

    for provider_id in ("deepgram_stt", "assemblyai_stt", "speechmatics_stt"):
        provider = get_media_provider(provider_id)
        assert provider is not None
        assert Capability.SPEECH_TO_TEXT in provider.capabilities
        assert provider.eligible_for_automatic_routing is False



def test_productivity_and_research_integrations_are_catalogued_without_overclaiming():
    docs = get_media_provider("google_docs")
    assert docs is not None
    assert docs.access_mode is AccessMode.OFFICIAL_API
    assert Capability.DOCUMENT_CREATION in docs.capabilities
    assert not docs.eligible_for_automatic_routing

    anytype = get_media_provider("anytype")
    assert anytype is not None
    assert anytype.access_mode is AccessMode.LOCAL_API
    assert Capability.KNOWLEDGE_MANAGEMENT in anytype.capabilities

    perplexity = get_media_provider("perplexity")
    assert perplexity is not None
    assert perplexity.access_mode is AccessMode.WEB_APP_ONLY
    assert Capability.WEB_RESEARCH in perplexity.capabilities

    pollar = get_media_provider("pollar_news")
    assert pollar is not None
    assert Capability.NEWS_RESEARCH in pollar.capabilities

    gdelt = get_media_provider("gdelt_news")
    assert gdelt is not None
    assert gdelt.access_mode is AccessMode.OFFICIAL_API
    assert gdelt.no_payment_method_verified
    assert gdelt.hard_stop_verified
    assert Capability.NEWS_RESEARCH in gdelt.capabilities
    assert not gdelt.eligible_for_automatic_routing

    cciss = get_media_provider("cciss_traffic")
    assert cciss is not None
    assert cciss.access_mode is AccessMode.OFFICIAL_API
    assert cciss.no_payment_method_verified
    assert cciss.hard_stop_verified
    assert Capability.TRAFFIC_INFORMATION in cciss.capabilities
    assert not cciss.eligible_for_automatic_routing

    traffic = get_media_provider("tomtom_traffic")
    assert traffic is not None
    assert traffic.no_payment_method_verified
    assert not traffic.hard_stop_verified
    assert Capability.TRAFFIC_INFORMATION in traffic.capabilities
    assert not traffic.eligible_for_automatic_routing


def test_creative_web_plans_are_not_mistaken_for_free_apis():
    for provider_id in ("playground_ai", "capcut"):
        provider = get_media_provider(provider_id)
        assert provider is not None
        assert provider.access_mode is AccessMode.WEB_APP_ONLY
        assert not provider.eligible_for_automatic_routing

    fotor = get_media_provider("fotor")
    assert fotor is not None
    assert fotor.access_mode is AccessMode.API_PAID_OR_PREPAID
    assert not fotor.eligible_for_automatic_routing


def test_discontinued_freevee_is_not_an_active_integration():
    freevee = get_media_provider("amazon_freevee")
    assert freevee is not None
    assert freevee.access_mode is AccessMode.DISCONTINUED
    assert not freevee.eligible_for_automatic_routing


def test_free_model_api_candidates_keep_their_guards():
    openrouter = get_media_provider("openrouter_free")
    assert openrouter is not None
    assert openrouter.api_zero_cost_verified
    assert openrouter.no_payment_method_verified
    assert openrouter.hard_stop_verified
    assert not openrouter.data_policy_approved
    assert not openrouter.eligible_for_automatic_routing

    for provider_id in ("gemini_api", "mistral_api", "huggingface_inference", "cerebras_inference"):
        provider = get_media_provider(provider_id)
        assert provider is not None
        assert not provider.eligible_for_automatic_routing
