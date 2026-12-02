CREATE TABLE IF NOT EXISTS pairing_ip_limits (
  ip_hash TEXT PRIMARY KEY NOT NULL,
  window_start INTEGER NOT NULL,
  request_count INTEGER NOT NULL CHECK (request_count >= 1),
  updated_at INTEGER NOT NULL
);

CREATE INDEX IF NOT EXISTS idx_pairing_ip_limits_updated_at
  ON pairing_ip_limits(updated_at);
