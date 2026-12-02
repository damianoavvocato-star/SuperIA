import test from "node:test";
import assert from "node:assert/strict";
import worker, { consumePairingAttempt, pairingRateLimitPolicy } from "../src/index.js";

function makeRequest(path = "/api/v1/device/pair", ip = "203.0.113.8") {
  return new Request(`https://edge.example${path}`, {
    method: path.endsWith("/device/pair") ? "POST" : "GET",
    headers: ip ? { "CF-Connecting-IP": ip } : {},
  });
}

function makeEnv({ fail = false, upstreamStatus = 200 } = {}) {
  const counters = new Map();
  const calls = [];
  const DB = {
    prepare(sql) {
      return {
        bind(hash, windowStart, updatedAt) {
          calls.push({ sql, hash, windowStart, updatedAt });
          return {
            async first() {
              if (fail) throw new Error("simulated D1 outage");
              const previous = counters.get(hash);
              const count = previous?.windowStart === windowStart
                ? previous.count + 1
                : 1;
              counters.set(hash, { windowStart, count });
              return { request_count: count };
            },
          };
        },
      };
    },
  };
  return {
    env: {
      DB,
      PAIRING_IP_HASH_SECRET: "test-only-secret-with-at-least-32-bytes",
      API: {
        async fetch(request) {
          return new Response(JSON.stringify({ forwarded: new URL(request.url).pathname }), {
            status: upstreamStatus,
            headers: { "content-type": "application/json" },
          });
        },
      },
    },
    calls,
    counters,
  };
}

test("policy is limited to five pairing attempts in a ten-second window", () => {
  assert.equal(pairingRateLimitPolicy.path, "/api/v1/device/pair");
  assert.equal(pairingRateLimitPolicy.windowSeconds, 10);
  assert.equal(pairingRateLimitPolicy.maxAttempts, 5);
});

test("allows first five attempts and rejects the sixth", async () => {
  const { env } = makeEnv();
  for (let attempt = 1; attempt <= 5; attempt += 1) {
    const result = await consumePairingAttempt(makeRequest(), env, 100);
    assert.equal(result.allowed, true);
    assert.equal(result.count, attempt);
  }
  const blocked = await consumePairingAttempt(makeRequest(), env, 100);
  assert.equal(blocked.allowed, false);
  assert.equal(blocked.count, 6);
  assert.equal(blocked.retryAfter, 10);
});

test("concurrent attempts cannot exceed the atomic allowance", async () => {
  const { env } = makeEnv();
  const results = await Promise.all(
    Array.from({ length: 20 }, () => consumePairingAttempt(makeRequest(), env, 100)),
  );
  assert.equal(results.filter((result) => result.allowed).length, 5);
  assert.equal(results.filter((result) => !result.allowed && !result.unavailable).length, 15);
  assert.deepEqual(results.map((result) => result.count).sort((a, b) => a - b), Array.from({ length: 20 }, (_, i) => i + 1));
});



test("counter resets in the next fixed window", async () => {
  const { env } = makeEnv();
  for (let attempt = 0; attempt < 6; attempt += 1) {
    await consumePairingAttempt(makeRequest(), env, 109);
  }
  const nextWindow = await consumePairingAttempt(makeRequest(), env, 110);
  assert.equal(nextWindow.allowed, true);
  assert.equal(nextWindow.count, 1);
});

test("stores only a keyed hash and never the raw client IP", async () => {
  const { env, calls } = makeEnv();
  await consumePairingAttempt(makeRequest("/api/v1/device/pair", "198.51.100.27"), env, 100);
  assert.equal(calls.length, 1);
  assert.match(calls[0].hash, /^[a-f0-9]{64}$/);
  assert.notEqual(calls[0].hash, "198.51.100.27");
  assert.equal(calls[0].sql.includes("198.51.100.27"), false);
});

test("fails closed when D1 is unavailable", async () => {
  const { env } = makeEnv({ fail: true });
  const result = await consumePairingAttempt(makeRequest(), env, 100);
  assert.deepEqual(result, { allowed: false, unavailable: true });
});

test("fails closed when Cloudflare client IP header is absent", async () => {
  const { env } = makeEnv();
  const result = await consumePairingAttempt(makeRequest("/api/v1/device/pair", null), env, 100);
  assert.deepEqual(result, { allowed: false, unavailable: true });
});

test("edge returns 503 rather than forwarding pairing when D1 fails", async () => {
  const { env } = makeEnv({ fail: true });
  const response = await worker.fetch(makeRequest(), env);
  assert.equal(response.status, 503);
});

test("edge returns 429 and Retry-After after the threshold", async () => {
  const { env } = makeEnv();
  const originalNow = Date.now;
  Date.now = () => 100_000;
  try {
    let response;
    for (let attempt = 0; attempt < 6; attempt += 1) {
      response = await worker.fetch(makeRequest(), env);
    }
    assert.equal(response.status, 429);
    assert.equal(response.headers.get("retry-after"), "10");
  } finally {
    Date.now = originalNow;
  }
});

test("non-pairing routes are forwarded without consuming pairing quota", async () => {
  const { env, calls } = makeEnv();
  const response = await worker.fetch(makeRequest("/api/v1/health"), env);
  assert.equal(response.status, 200);
  assert.equal(calls.length, 0);
});

test("upstream API response is passed through unchanged", async () => {
  const { env } = makeEnv({ upstreamStatus: 401 });
  const response = await worker.fetch(makeRequest("/api/v1/health"), env);
  assert.equal(response.status, 401);
});


test("fails closed when the IP hashing secret is shorter than 32 bytes", async () => {
  const { env } = makeEnv();
  env.PAIRING_IP_HASH_SECRET = "too-short";
  const result = await consumePairingAttempt(makeRequest(), env, 100);
  assert.deepEqual(result, { allowed: false, unavailable: true });
});

test("fails closed when the IP hashing secret is absent", async () => {
  const { env } = makeEnv();
  delete env.PAIRING_IP_HASH_SECRET;
  const result = await consumePairingAttempt(makeRequest(), env, 100);
  assert.deepEqual(result, { allowed: false, unavailable: true });
});
