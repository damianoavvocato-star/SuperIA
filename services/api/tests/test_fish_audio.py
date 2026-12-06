import os

import httpx
import pytest

from app.providers.fish_audio import (
    FISH_AUDIO_FREE_MODEL,
    FISH_AUDIO_TTS_URL,
    FishAudioDisabled,
    FishAudioTTS,
    FishAudioUpstreamError,
)


@pytest.fixture(autouse=True)
def configure_free_tts(monkeypatch):
    monkeypatch.setenv("SUPERIA_FISH_AUDIO_TTS_ENABLED", "true")
    monkeypatch.setenv("FISH_AUDIO_API_KEY", "test-token")


@pytest.mark.asyncio
async def test_sends_only_the_explicit_zero_price_model():
    seen = {}

    async def handler(request):
        seen["model"] = request.headers.get("model")
        seen["authorization"] = request.headers.get("authorization")
        seen["url"] = str(request.url)
        return httpx.Response(200, headers={"content-type": "audio/mpeg"}, content=b"mp3-audio")

    client = httpx.AsyncClient(transport=httpx.MockTransport(handler))
    try:
        audio = await FishAudioTTS(client).synthesize("Ciao mondo", "voice-123")
    finally:
        await client.aclose()

    assert audio == b"mp3-audio"
    assert seen == {
        "model": FISH_AUDIO_FREE_MODEL,
        "authorization": "Bearer test-token",
        "url": FISH_AUDIO_TTS_URL,
    }


@pytest.mark.asyncio
async def test_payment_required_fails_without_paid_model_fallback():
    requested_models = []

    async def handler(request):
        requested_models.append(request.headers.get("model"))
        return httpx.Response(402, json={"detail": "payment required"})

    client = httpx.AsyncClient(transport=httpx.MockTransport(handler))
    try:
        with pytest.raises(FishAudioUpstreamError, match="nessun fallback"):
            await FishAudioTTS(client).synthesize("Ciao", "voice-123")
    finally:
        await client.aclose()

    assert requested_models == [FISH_AUDIO_FREE_MODEL]


@pytest.mark.asyncio
async def test_disabled_or_missing_credentials_never_make_network_call(monkeypatch):
    monkeypatch.setenv("SUPERIA_FISH_AUDIO_TTS_ENABLED", "false")
    with pytest.raises(FishAudioDisabled):
        await FishAudioTTS().synthesize("Ciao", "voice-123")

    monkeypatch.setenv("SUPERIA_FISH_AUDIO_TTS_ENABLED", "true")
    monkeypatch.delenv("FISH_AUDIO_API_KEY")
    with pytest.raises(FishAudioDisabled):
        await FishAudioTTS().synthesize("Ciao", "voice-123")


@pytest.mark.asyncio
async def test_invalid_text_and_voice_are_rejected_before_network():
    with pytest.raises(ValueError):
        await FishAudioTTS().synthesize("   ", "voice-123")
    with pytest.raises(ValueError):
        await FishAudioTTS().synthesize("Ciao", "")


@pytest.mark.asyncio
async def test_rejects_non_audio_response():
    async def handler(request):
        return httpx.Response(200, headers={"content-type": "application/json"}, json={"audio": "not-audio"})

    client = httpx.AsyncClient(transport=httpx.MockTransport(handler))
    try:
        with pytest.raises(FishAudioUpstreamError, match="formato inatteso"):
            await FishAudioTTS(client).synthesize("Ciao", "voice-123")
    finally:
        await client.aclose()
