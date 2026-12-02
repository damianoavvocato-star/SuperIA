import unittest

from scripts.probe_ai_horde_anonymous import (
    ANONYMOUS_KEY,
    PROMPT,
    build_chat_payload,
    consume_sse,
    select_chat_model,
)


class AIHordeAnonymousProbeTests(unittest.TestCase):
    def test_selects_first_published_online_chat_model(self):
        self.assertEqual(
            select_chat_model({
                "data": [
                    {"id": "model/one", "x_horde": {"workers": 3}},
                    {"id": "model/two", "x_horde": {"workers": 9}},
                ]
            }),
            "model/one",
        )

    def test_rejects_empty_or_malformed_catalog(self):
        with self.assertRaises(RuntimeError):
            select_chat_model({"data": []})
        with self.assertRaises(RuntimeError):
            select_chat_model({"data": "not-a-list"})

    def test_payload_matches_android_streaming_request(self):
        payload = build_chat_payload("test-model")
        self.assertEqual(payload["messages"], [{"role": "user", "content": PROMPT}])
        continued = build_chat_payload("test-model", [{"role": "user", "content": "one"}, {"role": "assistant", "content": "two"}, {"role": "user", "content": "three"}])
        self.assertEqual(len(continued["messages"]), 3)
        self.assertTrue(payload["stream"])
        self.assertEqual(payload["max_tokens"], 32)
        self.assertNotIn("horde", payload)
        self.assertNotIn("api_key", payload)

    def test_anonymous_key_is_public_sentinel(self):
        self.assertEqual(ANONYMOUS_KEY, "0000000000")

    def test_parses_streamed_delta_and_done_marker(self):
        import io
        raw = (
            b'data: {"choices":[{"delta":{"content":"SUPERIA_"}}]}\n\n'
            b'data: {"choices":[{"delta":{"content":"HORDE_OK"}}]}\n\n'
            b'data: [DONE]\n\n'
        )
        self.assertEqual(consume_sse(io.BytesIO(raw)), "SUPERIA_HORDE_OK")

    def test_rejects_stream_without_done_or_with_error(self):
        import io
        with self.assertRaises(RuntimeError):
            consume_sse(io.BytesIO(b'data: {"choices":[{"delta":{"content":"partial"}}]}\n\n'))
        with self.assertRaises(RuntimeError):
            consume_sse(io.BytesIO(b'data: {"error":{"message":"busy"}}\n\ndata: [DONE]\n\n'))


if __name__ == "__main__":
    unittest.main()
