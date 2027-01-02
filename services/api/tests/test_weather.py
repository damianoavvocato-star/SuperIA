import asyncio
import json

import httpx
import pytest

from app.weather import (
    OpenMeteoWeatherClient,
    WeatherLocationNotFound,
    WeatherUnavailable,
)


def test_open_meteo_resolves_location_and_returns_current_hourly_daily_forecast():
    requests = []

    def handler(request):
        requests.append(request)
        if request.url.host == "geocoding-api.open-meteo.com":
            return httpx.Response(200, json={"results": [{
                "name": "Mazara del Vallo", "admin1": "Sicilia", "country": "Italia",
                "latitude": 37.65, "longitude": 12.59
            }]})
        return httpx.Response(200, json={
            "timezone": "Europe/Rome",
            "current": {
                "time": "2026-12-07T15:00", "temperature_2m": 16.2,
                "relative_humidity_2m": 72, "apparent_temperature": 15.1,
                "is_day": 1, "precipitation": 0.0, "weather_code": 2,
                "wind_speed_10m": 12.0, "wind_direction_10m": 240,
                "wind_gusts_10m": 22.0
            },
            "hourly": {
                "time": ["2026-12-07T15:00", "2026-12-07T16:00"],
                "temperature_2m": [16.2, 15.8], "precipitation_probability": [10, 15],
                "precipitation": [0.0, 0.1], "weather_code": [2, 3], "wind_speed_10m": [12, 14]
            },
            "daily": {
                "time": ["2026-12-07", "2026-12-08"],
                "weather_code": [2, 61], "temperature_2m_max": [17, 15],
                "temperature_2m_min": [12, 11], "precipitation_probability_max": [15, 75],
                "sunrise": ["07:10", "07:11"], "sunset": ["16:50", "16:49"]
            }
        })

    factory = lambda **kwargs: httpx.AsyncClient(transport=httpx.MockTransport(handler), **kwargs)
    result = asyncio.run(OpenMeteoWeatherClient(client_factory=factory).forecast("Mazara del Vallo"))

    assert len(requests) == 2
    assert result["location"]["country"] == "Italia"
    assert result["current"]["temperature_c"] == 16.2
    assert result["hourly"][0]["precipitation_probability_percent"] == 10
    assert result["daily"][1]["temperature_max_c"] == 15
    assert result["attribution_url"] == "https://open-meteo.com/"


def test_open_meteo_returns_location_not_found():
    def handler(request):
        return httpx.Response(200, json={"results": []})

    factory = lambda **kwargs: httpx.AsyncClient(transport=httpx.MockTransport(handler), **kwargs)
    with pytest.raises(WeatherLocationNotFound):
        asyncio.run(OpenMeteoWeatherClient(client_factory=factory).forecast("Località inesistente"))


def test_open_meteo_fails_closed_on_rate_limit():
    def handler(request):
        return httpx.Response(429, text="rate limit")

    factory = lambda **kwargs: httpx.AsyncClient(transport=httpx.MockTransport(handler), **kwargs)
    with pytest.raises(WeatherUnavailable):
        asyncio.run(OpenMeteoWeatherClient(client_factory=factory).forecast("Roma"))


@pytest.mark.parametrize("location", ["", "x", " " * 3, "a" * 121])
def test_open_meteo_rejects_invalid_location(location):
    client = OpenMeteoWeatherClient()
    with pytest.raises(ValueError):
        asyncio.run(client.forecast(location))
