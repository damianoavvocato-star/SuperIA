"""Persist short-lived, configuration-bound upstream provider probe results."""
from __future__ import annotations

import time
from contextlib import closing

from app.database import connect_database

PROVIDER_PROBE_MAX_AGE_SECONDS = 15 * 60


def initialize_provider_probe_store(database_url: str) -> None:
    with closing(connect_database(database_url)) as connection:
        connection.execute(
            """
            CREATE TABLE IF NOT EXISTS provider_probe_results (
                provider_id TEXT PRIMARY KEY,
                model TEXT NOT NULL,
                config_fingerprint TEXT NOT NULL,
                probed_at BIGINT NOT NULL
            )
            """
        )
        connection.commit()


def record_provider_probe(
    database_url: str,
    provider_id: str,
    model: str,
    config_fingerprint: str,
    *,
    now: int | None = None,
) -> None:
    if not all((provider_id, model, config_fingerprint)):
        raise ValueError("Provider probe identity is incomplete.")
    # Read-only freshness checks must not run DDL on the request path.
    timestamp = int(time.time()) if now is None else int(now)
    with closing(connect_database(database_url)) as connection:
        connection.execute(
            """
            INSERT INTO provider_probe_results
                (provider_id, model, config_fingerprint, probed_at)
            VALUES (?, ?, ?, ?)
            ON CONFLICT (provider_id) DO UPDATE SET
                model = excluded.model,
                config_fingerprint = excluded.config_fingerprint,
                probed_at = excluded.probed_at
            """,
            (provider_id, model, config_fingerprint, timestamp),
        )
        connection.commit()


def invalidate_provider_probes(database_url: str) -> None:
    initialize_provider_probe_store(database_url)
    with closing(connect_database(database_url)) as connection:
        connection.execute("DELETE FROM provider_probe_results")
        connection.commit()


def has_fresh_provider_probe(
    database_url: str,
    provider_id: str,
    model: str,
    config_fingerprint: str,
    *,
    max_age_seconds: int = PROVIDER_PROBE_MAX_AGE_SECONDS,
    now: int | None = None,
) -> bool:
    if max_age_seconds < 1:
        return False
    initialize_provider_probe_store(database_url)
    timestamp = int(time.time()) if now is None else int(now)
    with closing(connect_database(database_url)) as connection:
        row = connection.execute(
            """
            SELECT model, config_fingerprint, probed_at
            FROM provider_probe_results
            WHERE provider_id = ?
            """,
            (provider_id,),
        ).fetchone()
    if row is None:
        return False
    probed_at = int(row["probed_at"])
    return (
        row["model"] == model
        and row["config_fingerprint"] == config_fingerprint
        and 0 <= timestamp - probed_at <= max_age_seconds
    )
