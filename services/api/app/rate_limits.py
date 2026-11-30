"""Shared database-backed fixed-window rate limiting for authenticated API actions."""
from __future__ import annotations

import time
from contextlib import closing

from app.database import connect_database


def initialize_rate_limit_store(database_url: str) -> None:
    with closing(connect_database(database_url)) as connection:
        connection.execute(
            """
            CREATE TABLE IF NOT EXISTS rate_limit_counters (
                scope_key TEXT PRIMARY KEY,
                window_start BIGINT NOT NULL,
                request_count BIGINT NOT NULL
            )
            """
        )
        connection.commit()


def consume_rate_limit(
    database_url: str,
    scope_key: str,
    *,
    limit: int,
    window_seconds: int,
    now: int | None = None,
) -> tuple[bool, int, int]:
    """Atomically consume one slot; returns (allowed, retry_after, observed_count)."""
    if limit < 1 or window_seconds < 1 or not scope_key:
        raise ValueError("Rate-limit parameters are invalid.")
    timestamp = int(time.time()) if now is None else int(now)
    window_start = timestamp - (timestamp % window_seconds)
    # Schema is provisioned by the admin readiness check, not on every chat request.
    with closing(connect_database(database_url)) as connection:
        row = connection.execute(
            """
            INSERT INTO rate_limit_counters (scope_key, window_start, request_count)
            VALUES (?, ?, 1)
            ON CONFLICT (scope_key) DO UPDATE SET
                request_count = CASE
                    WHEN rate_limit_counters.window_start = excluded.window_start
                    THEN rate_limit_counters.request_count + 1
                    ELSE 1
                END,
                window_start = excluded.window_start
            RETURNING request_count
            """,
            (scope_key, window_start),
        ).fetchone()
        connection.commit()
        count = int(row["request_count"])
    retry_after = max(1, window_start + window_seconds - timestamp)
    return count <= limit, retry_after, count
