import os
import uuid

import pytest

from app.database import connect_database, is_postgres_url, validate_deployment_database_url


def test_sqlite_connection_uses_named_rows_and_question_placeholders(tmp_path):
    database = str(tmp_path / "shared.sqlite3")
    with connect_database(database) as connection:
        connection.execute("CREATE TABLE sample (id TEXT PRIMARY KEY, value TEXT NOT NULL)")
        connection.execute("INSERT INTO sample (id, value) VALUES (?, ?)", ("one", "ok"))
        connection.commit()
        row = connection.execute("SELECT value FROM sample WHERE id = ?", ("one",)).fetchone()
    assert row["value"] == "ok"


def test_empty_database_configuration_is_rejected():
    with pytest.raises(ValueError):
        connect_database("")


def test_postgres_connection_and_placeholder_adapter():
    database_url = os.environ.get("SUPERIA_TEST_POSTGRES_URL")
    if not database_url:
        pytest.skip("PostgreSQL integration service is not configured")
    table = "superia_adapter_" + uuid.uuid4().hex
    with connect_database(database_url) as connection:
        connection.execute(f"CREATE TABLE {table} (id TEXT PRIMARY KEY, value TEXT NOT NULL)")
        try:
            connection.execute(
                f"INSERT INTO {table} (id, value) VALUES (?, ?)", ("one", "ok")
            )
            connection.commit()
            row = connection.execute(
                f"SELECT value FROM {table} WHERE id = ?", ("one",)
            ).fetchone()
            assert row["value"] == "ok"
        finally:
            connection.execute(f"DROP TABLE IF EXISTS {table}")
            connection.commit()



@pytest.mark.parametrize("value", ["postgresql://db.example/app", "postgres://db.example/app", "postgresql+psycopg://db.example/app"])
def test_postgres_url_schemes_are_recognized(value):
    assert is_postgres_url(value)
    validate_deployment_database_url(value, "staging", "SUPERIA_DATABASE_URL")


@pytest.mark.parametrize("value", ["", "/tmp/superia.sqlite3", "sqlite:////tmp/superia.sqlite3"])
@pytest.mark.parametrize("environment", ["staging", "production"])
def test_deployed_environments_reject_missing_or_sqlite_database(value, environment):
    with pytest.raises(ValueError, match="PostgreSQL"):
        validate_deployment_database_url(value, environment, "SUPERIA_DATABASE_URL")


def test_development_environment_keeps_local_sqlite_support():
    validate_deployment_database_url("/tmp/superia-dev.sqlite3", "development", "SUPERIA_DATABASE_URL")



def test_postgres_rate_limit_retention_prunes_only_inactive_scopes():
    database_url = os.environ.get("SUPERIA_TEST_POSTGRES_URL")
    if not database_url:
        pytest.skip("PostgreSQL integration service is not configured")

    from app.rate_limits import (
        consume_rate_limit,
        initialize_rate_limit_store,
        prune_rate_limit_store,
    )

    initialize_rate_limit_store(database_url)
    suffix = uuid.uuid4().hex
    active_scope = "postgres-retention-active-" + suffix
    inactive_scope = "postgres-retention-inactive-" + suffix
    consume_rate_limit(
        database_url, active_scope, limit=30, window_seconds=60, now=200_000
    )
    consume_rate_limit(
        database_url, inactive_scope, limit=30, window_seconds=60, now=100_000
    )

    removed = prune_rate_limit_store(
        database_url, older_than_seconds=60, now=200_000
    )

    with connect_database(database_url) as connection:
        rows = connection.execute(
            "SELECT scope_key FROM rate_limit_counters WHERE scope_key IN (?, ?)",
            (active_scope, inactive_scope),
        ).fetchall()
    retained_scopes = {row["scope_key"] for row in rows}
    assert removed >= 1
    assert active_scope in retained_scopes
    assert inactive_scope not in retained_scopes


def test_postgres_rate_limit_counter_is_atomic_and_resets_window():
    database_url = os.environ.get("SUPERIA_TEST_POSTGRES_URL")
    if not database_url:
        pytest.skip("PostgreSQL integration service is not configured")

    from app.rate_limits import consume_rate_limit, initialize_rate_limit_store

    initialize_rate_limit_store(database_url)
    scope_key = "postgres-rate-limit-" + uuid.uuid4().hex
    assert consume_rate_limit(
        database_url, scope_key, limit=1, window_seconds=60, now=120
    ) == (True, 60, 1)
    assert consume_rate_limit(
        database_url, scope_key, limit=1, window_seconds=60, now=121
    ) == (False, 59, 2)
    assert consume_rate_limit(
        database_url, scope_key, limit=1, window_seconds=60, now=180
    ) == (True, 60, 1)



def test_provider_probe_is_persisted_bound_to_config_and_expires(tmp_path):
    from app.provider_probe_state import (
        has_fresh_provider_probe,
        record_provider_probe,
    )

    database = str(tmp_path / "provider-probe.sqlite3")
    record_provider_probe(
        database, "fake", "model-a", "fingerprint-a", now=1_000
    )

    assert has_fresh_provider_probe(
        database, "fake", "model-a", "fingerprint-a", now=1_899
    )
    assert not has_fresh_provider_probe(
        database, "fake", "model-a", "fingerprint-a", now=1_901
    )
    assert not has_fresh_provider_probe(
        database, "fake", "model-b", "fingerprint-a", now=1_100
    )
    assert not has_fresh_provider_probe(
        database, "fake", "model-a", "fingerprint-b", now=1_100
    )


def test_provider_probe_rejects_future_timestamp(tmp_path):
    from app.provider_probe_state import (
        has_fresh_provider_probe,
        record_provider_probe,
    )

    database = str(tmp_path / "provider-probe-future.sqlite3")
    record_provider_probe(
        database, "fake", "model-a", "fingerprint-a", now=2_000
    )
    assert not has_fresh_provider_probe(
        database, "fake", "model-a", "fingerprint-a", now=1_999
    )


def test_connection_context_rolls_back_uncommitted_work_on_exception(tmp_path):
    database = str(tmp_path / "rollback.sqlite3")
    with connect_database(database) as connection:
        connection.execute(
            "CREATE TABLE rollback_check (id TEXT PRIMARY KEY, value TEXT NOT NULL)"
        )
        connection.commit()

    with pytest.raises(RuntimeError, match="abort transaction"):
        with connect_database(database) as connection:
            connection.execute(
                "INSERT INTO rollback_check (id, value) VALUES (?, ?)",
                ("one", "must-not-persist"),
            )
            raise RuntimeError("abort transaction")

    with connect_database(database) as connection:
        row = connection.execute(
            "SELECT COUNT(*) AS count FROM rollback_check"
        ).fetchone()
    assert row["count"] == 0


def test_postgres_connection_context_rolls_back_uncommitted_work_on_exception():
    database_url = os.environ.get("SUPERIA_TEST_POSTGRES_URL")
    if not database_url:
        pytest.skip("PostgreSQL integration service is not configured")

    table = "superia_rollback_" + uuid.uuid4().hex
    with connect_database(database_url) as connection:
        connection.execute(
            f"CREATE TABLE {table} (id TEXT PRIMARY KEY, value TEXT NOT NULL)"
        )
        connection.commit()

    try:
        with pytest.raises(RuntimeError, match="abort transaction"):
            with connect_database(database_url) as connection:
                connection.execute(
                    f"INSERT INTO {table} (id, value) VALUES (?, ?)",
                    ("one", "must-not-persist"),
                )
                raise RuntimeError("abort transaction")

        with connect_database(database_url) as connection:
            row = connection.execute(
                f"SELECT COUNT(*) AS count FROM {table}"
            ).fetchone()
        assert row["count"] == 0
    finally:
        with connect_database(database_url) as connection:
            connection.execute(f"DROP TABLE IF EXISTS {table}")
            connection.commit()


def test_database_context_closes_connection_even_if_rollback_fails():
    from app.database import DatabaseConnection

    class FakeConnection:
        def __init__(self):
            self.rollback_called = False
            self.close_called = False

        def rollback(self):
            self.rollback_called = True
            raise RuntimeError("rollback failed")

        def close(self):
            self.close_called = True

    raw = FakeConnection()
    connection = DatabaseConnection(raw, "sqlite")

    with pytest.raises(RuntimeError, match="rollback failed"):
        with connection:
            raise ValueError("transaction failed")

    assert raw.rollback_called
    assert raw.close_called


def test_hyperdrive_binding_is_request_scoped_and_uses_psycopg_tcp_fields(monkeypatch):
    import sys
    from types import ModuleType

    from app.database import (
        bind_hyperdrive_config,
        connect_database,
        reset_hyperdrive_config,
    )

    class FakeRawConnection:
        def close(self):
            self.closed = True

    raw = FakeRawConnection()
    calls = []

    fake_psycopg = ModuleType("psycopg")
    fake_psycopg.connect = lambda **kwargs: calls.append(kwargs) or raw
    fake_rows = ModuleType("psycopg.rows")
    fake_rows.dict_row = object()
    monkeypatch.setitem(sys.modules, "psycopg", fake_psycopg)
    monkeypatch.setitem(sys.modules, "psycopg.rows", fake_rows)

    token = bind_hyperdrive_config(
        host="hyperdrive.example",
        port=6432,
        user="superia",
        password="secret-never-logged",
        database="superia",
    )
    try:
        with connect_database("postgresql://hyperdrive.invalid/superia") as connection:
            assert connection.dialect == "postgres"
    finally:
        reset_hyperdrive_config(token)

    assert raw.closed is True
    assert calls == [{
        "host": "hyperdrive.example",
        "port": 6432,
        "user": "superia",
        "password": "secret-never-logged",
        "dbname": "superia",
        "sslmode": "disable",
        "row_factory": fake_rows.dict_row,
        "connect_timeout": 5,
    }]


def test_hyperdrive_binding_rejects_incomplete_configuration():
    from app.database import bind_hyperdrive_config

    with pytest.raises(ValueError, match="incomplete"):
        bind_hyperdrive_config(
            host="",
            port=5432,
            user="superia",
            password="secret",
            database="superia",
        )
