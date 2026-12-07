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
