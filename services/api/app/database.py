"""SQLite/PostgreSQL adapter used by the API persistence layer."""
from __future__ import annotations

import sqlite3
from contextvars import ContextVar, Token
from dataclasses import dataclass
from typing import Any


_HYPERDRIVE_CONFIG: ContextVar[dict[str, str | int] | None] = ContextVar(
    "superia_hyperdrive_config",
    default=None,
)


def bind_hyperdrive_config(
    *, host: str, port: int, user: str, password: str, database: str
) -> Token:
    """Bind Cloudflare Hyperdrive details to the current request context."""
    values = {
        "host": str(host).strip(),
        "port": int(port),
        "user": str(user).strip(),
        "password": str(password),
        "database": str(database).strip(),
    }
    if (
        not values["host"]
        or not values["user"]
        or not values["password"]
        or not values["database"]
        or not 1 <= int(values["port"]) <= 65535
    ):
        raise ValueError("Hyperdrive database binding is incomplete")
    return _HYPERDRIVE_CONFIG.set(values)


def reset_hyperdrive_config(token: Token) -> None:
    """Restore the previous request-local Hyperdrive binding."""
    _HYPERDRIVE_CONFIG.reset(token)


@dataclass
class DatabaseConnection:
    raw: Any
    dialect: str

    def execute(self, statement: str, parameters: tuple[Any, ...] = ()) -> Any:
        if self.dialect == "postgres":
            statement = statement.replace("?", "%s")
        return self.raw.execute(statement, parameters)

    def commit(self) -> None:
        self.raw.commit()

    def close(self) -> None:
        self.raw.close()

    def __enter__(self):
        return self

    def __exit__(self, exc_type, exc, traceback) -> None:
        try:
            if exc_type is not None:
                self.raw.rollback()
        finally:
            self.close()



def is_postgres_url(database_url: str) -> bool:
    value = (database_url or "").strip()
    return value.startswith(("postgresql://", "postgres://", "postgresql+psycopg://"))


def validate_deployment_database_url(database_url: str, environment: str, setting_name: str) -> None:
    """Require shared PostgreSQL for staging/production; SQLite remains local/test only."""
    mode = (environment or "development").strip().lower()
    if mode in {"staging", "production"} and not is_postgres_url(database_url):
        raise ValueError(f"{setting_name} must be a PostgreSQL URL in {mode}; SQLite/temp storage is forbidden.")

def connect_database(database_url: str) -> DatabaseConnection:
    """Open SQLite for local/test use or PostgreSQL for configured deployments."""
    value = (database_url or "").strip()
    if not value:
        raise ValueError("Database URL/path is required")
    if value.startswith(("postgresql://", "postgres://", "postgresql+psycopg://")):
        try:
            import psycopg
            from psycopg.rows import dict_row
        except ImportError as exc:  # pragma: no cover - deployment dependency
            raise RuntimeError("PostgreSQL driver psycopg is not installed") from exc
        hyperdrive = _HYPERDRIVE_CONFIG.get()
        if hyperdrive is not None:
            raw = psycopg.connect(
                host=hyperdrive["host"],
                port=int(hyperdrive["port"]),
                user=hyperdrive["user"],
                password=hyperdrive["password"],
                dbname=hyperdrive["database"],
                sslmode="disable",
                row_factory=dict_row,
                connect_timeout=5,
            )
        else:
            normalized = value.replace("postgresql+psycopg://", "postgresql://", 1)
            raw = psycopg.connect(normalized, row_factory=dict_row, connect_timeout=5)
        return DatabaseConnection(raw, "postgres")
    if value.startswith("sqlite:///"):
        value = value[len("sqlite:///"):]
        if not value.startswith("/"):
            value = "/" + value
    raw = sqlite3.connect(value, timeout=10)
    raw.row_factory = sqlite3.Row
    return DatabaseConnection(raw, "sqlite")
