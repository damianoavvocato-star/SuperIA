from app.provider_probe_state import (
    has_fresh_provider_probe,
    initialize_provider_probe_store,
    record_provider_probe,
)


def test_provider_probe_is_fresh_only_for_matching_configuration(tmp_path):
    database = str(tmp_path / "provider-probe.sqlite3")
    initialize_provider_probe_store(database)
    record_provider_probe(
        database,
        "provider-a",
        "model-a",
        "fingerprint-a",
        now=10_000,
    )

    assert has_fresh_provider_probe(
        database, "provider-a", "model-a", "fingerprint-a", now=10_900
    )
    assert not has_fresh_provider_probe(
        database, "provider-a", "model-b", "fingerprint-a", now=10_900
    )
    assert not has_fresh_provider_probe(
        database, "provider-a", "model-a", "fingerprint-b", now=10_900
    )


def test_provider_probe_expires_after_maximum_age(tmp_path):
    database = str(tmp_path / "provider-probe-expiry.sqlite3")
    initialize_provider_probe_store(database)
    record_provider_probe(
        database,
        "provider-a",
        "model-a",
        "fingerprint-a",
        now=10_000,
    )

    assert has_fresh_provider_probe(
        database,
        "provider-a",
        "model-a",
        "fingerprint-a",
        max_age_seconds=900,
        now=10_900,
    )
    assert not has_fresh_provider_probe(
        database,
        "provider-a",
        "model-a",
        "fingerprint-a",
        max_age_seconds=900,
        now=10_901,
    )


def test_provider_probe_rejects_future_timestamp_and_nonpositive_ttl(tmp_path):
    database = str(tmp_path / "provider-probe-clock.sqlite3")
    initialize_provider_probe_store(database)
    record_provider_probe(
        database,
        "provider-a",
        "model-a",
        "fingerprint-a",
        now=10_001,
    )

    assert not has_fresh_provider_probe(
        database, "provider-a", "model-a", "fingerprint-a", now=10_000
    )
    assert not has_fresh_provider_probe(
        database,
        "provider-a",
        "model-a",
        "fingerprint-a",
        max_age_seconds=0,
        now=10_001,
    )


def test_provider_probe_refuses_incomplete_identity(tmp_path):
    import pytest

    database = str(tmp_path / "provider-probe-invalid.sqlite3")
    initialize_provider_probe_store(database)

    with pytest.raises(ValueError):
        record_provider_probe(database, "provider-a", "", "fingerprint-a", now=10_000)

    assert not has_fresh_provider_probe(
        database, "provider-a", "model-a", "fingerprint-a", now=10_000
    )


def test_new_probe_replaces_previous_configuration_for_same_provider(tmp_path):
    database = str(tmp_path / "provider-probe-replace.sqlite3")
    initialize_provider_probe_store(database)
    record_provider_probe(
        database, "provider-a", "old-model", "old-fingerprint", now=10_000
    )
    record_provider_probe(
        database, "provider-a", "new-model", "new-fingerprint", now=10_100
    )

    assert not has_fresh_provider_probe(
        database, "provider-a", "old-model", "old-fingerprint", now=10_100
    )
    assert has_fresh_provider_probe(
        database, "provider-a", "new-model", "new-fingerprint", now=10_100
    )
