"""Keyless Open-Meteo weather lookup for private, non-commercial SuperIA use."""
from __future__ import annotations

import json
from datetime import datetime, timezone
from typing import Callable
from urllib.parse import quote

import httpx

GEOCODING_ENDPOINT = "https://geocoding-api.open-meteo.com/v1/search"
FORECAST_ENDPOINT = "https://api.open-meteo.com/v1/forecast"
MAX_RESPONSE_BYTES = 96 * 1024


class WeatherUnavailable(RuntimeError):
    """Weather service is temporarily unavailable."""


class WeatherLocationNotFound(RuntimeError):
    """No matching location was found."""


class OpenMeteoWeatherClient:
    """Open-Meteo free API adapter. Intended only for non-commercial/private use."""

    def __init__(
        self,
        *,
        client_factory: Callable[..., httpx.AsyncClient] = httpx.AsyncClient,
    ) -> None:
        self.client_factory = client_factory

    async def _get_json(self, url: str, params: dict[str, object]) -> dict[str, object]:
        try:
            async with self.client_factory(timeout=httpx.Timeout(12.0, connect=5.0), follow_redirects=False) as client:
                async with client.stream("GET", url, params=params, headers={"Accept": "application/json"}) as response:
                    if response.status_code == 429:
                        raise WeatherUnavailable("Limite temporaneo del servizio meteo raggiunto.")
                    if response.status_code < 200 or response.status_code >= 300:
                        raise WeatherUnavailable("Il servizio meteo non è disponibile.")
                    body = bytearray()
                    async for chunk in response.aiter_bytes():
                        body.extend(chunk)
                        if len(body) > MAX_RESPONSE_BYTES:
                            raise WeatherUnavailable("La risposta meteo supera il limite consentito.")
            data = json.loads(bytes(body).decode("utf-8"))
        except WeatherUnavailable:
            raise
        except (httpx.HTTPError, UnicodeDecodeError, json.JSONDecodeError, ValueError) as exc:
            raise WeatherUnavailable("Non è stato possibile recuperare i dati meteo.") from exc
        if not isinstance(data, dict):
            raise WeatherUnavailable("Il servizio meteo ha restituito dati non validi.")
        return data

    async def forecast(self, location: str) -> dict[str, object]:
        if not isinstance(location, str) or not 2 <= len(location.strip()) <= 120:
            raise ValueError("Indica una località tra 2 e 120 caratteri.")
        query = location.strip()
        geocoding = await self._get_json(
            GEOCODING_ENDPOINT,
            {"name": query, "count": 5, "language": "it", "format": "json"},
        )
        results = geocoding.get("results")
        if not isinstance(results, list) or not results:
            raise WeatherLocationNotFound("Non ho trovato questa località. Specifica anche provincia o Paese.")
        place = next((item for item in results if isinstance(item, dict)), None)
        if place is None:
            raise WeatherLocationNotFound("Non ho trovato questa località.")
        latitude = place.get("latitude")
        longitude = place.get("longitude")
        if not isinstance(latitude, (int, float)) or not isinstance(longitude, (int, float)):
            raise WeatherUnavailable("Coordinate della località non valide.")
        forecast = await self._get_json(
            FORECAST_ENDPOINT,
            {
                "latitude": latitude,
                "longitude": longitude,
                "current": "temperature_2m,relative_humidity_2m,apparent_temperature,is_day,precipitation,weather_code,wind_speed_10m,wind_direction_10m,wind_gusts_10m",
                "hourly": "temperature_2m,precipitation_probability,precipitation,weather_code,wind_speed_10m",
                "daily": "weather_code,temperature_2m_max,temperature_2m_min,precipitation_probability_max,sunrise,sunset",
                "forecast_days": 7,
                "timezone": "auto",
            },
        )
        current = forecast.get("current")
        hourly = forecast.get("hourly")
        daily = forecast.get("daily")
        if not isinstance(current, dict) or not isinstance(hourly, dict) or not isinstance(daily, dict):
            raise WeatherUnavailable("Previsioni meteo incomplete.")
        hourly_times = hourly.get("time") if isinstance(hourly.get("time"), list) else []
        daily_times = daily.get("time") if isinstance(daily.get("time"), list) else []
        hourly_items = []
        for index, timestamp in enumerate(hourly_times[:24]):
            hourly_items.append({
                "time": timestamp,
                "temperature_c": _at(hourly, "temperature_2m", index),
                "precipitation_probability_percent": _at(hourly, "precipitation_probability", index),
                "precipitation_mm": _at(hourly, "precipitation", index),
                "weather_code": _at(hourly, "weather_code", index),
                "wind_speed_kmh": _at(hourly, "wind_speed_10m", index),
            })
        daily_items = []
        for index, timestamp in enumerate(daily_times[:7]):
            daily_items.append({
                "date": timestamp,
                "weather_code": _at(daily, "weather_code", index),
                "temperature_max_c": _at(daily, "temperature_2m_max", index),
                "temperature_min_c": _at(daily, "temperature_2m_min", index),
                "precipitation_probability_max_percent": _at(daily, "precipitation_probability_max", index),
                "sunrise": _at(daily, "sunrise", index),
                "sunset": _at(daily, "sunset", index),
            })
        return {
            "provider": "open-meteo",
            "location": {
                "name": str(place.get("name", query))[:120],
                "admin1": str(place.get("admin1", ""))[:120],
                "country": str(place.get("country", ""))[:120],
                "latitude": latitude,
                "longitude": longitude,
            },
            "timezone": str(forecast.get("timezone", ""))[:80],
            "current": {
                "time": current.get("time"),
                "temperature_c": current.get("temperature_2m"),
                "feels_like_c": current.get("apparent_temperature"),
                "relative_humidity_percent": current.get("relative_humidity_2m"),
                "is_day": current.get("is_day"),
                "precipitation_mm": current.get("precipitation"),
                "weather_code": current.get("weather_code"),
                "wind_speed_kmh": current.get("wind_speed_10m"),
                "wind_direction_degrees": current.get("wind_direction_10m"),
                "wind_gusts_kmh": current.get("wind_gusts_10m"),
            },
            "hourly": hourly_items,
            "daily": daily_items,
            "fetched_at": datetime.now(timezone.utc).isoformat(),
            "attribution": "Weather data by Open-Meteo.com",
            "attribution_url": "https://open-meteo.com/",
            "data_license": "CC-BY-4.0",
        }


def _at(values: dict[str, object], key: str, index: int) -> object:
    series = values.get(key)
    if isinstance(series, list) and index < len(series):
        return series[index]
    return None
