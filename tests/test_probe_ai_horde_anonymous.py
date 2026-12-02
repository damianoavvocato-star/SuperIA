import unittest

from scripts.probe_ai_horde_anonymous import (
    PROBE_PROMPT,
    build_chat_payload,
    extract_reply,
    select_chat_model,
)


class AIHordeAnonymousProbeTests(unittest.TestCase):
    def test_selects_live_chat_model_with_most_workers_deterministically(self):
        models = [
            {"name": "z-model", "chat": {"workers": 2}},
            {"name": "a-model", "chat": {"workers": 4}},
            {"name": "b-model", "chat": {"workers": 4}},
            {"name": "image-only", "count": 99},
            {"name": "bad-count", "chat": {"workers": True}},
        ]
        self.assertEqual(select_chat_model(models), "a-model")

    def test_no_live_chat_worker_fails_closed(self):
        with self.assertRaises(RuntimeError):
            select_chat_model([
                {"name": "offline", "chat": {"workers": 0}},
                {"name": "unknown", "chat": {}},
            ])

    def test_payload_is_anonymous_and_caps_internal_kudos(self):
        payload = build_chat_payload("test-model")
        self.assertEqual(payload["messages"], [{"role": "user", "content": PROBE_PROMPT}])
        self.assertEqual(payload["horde"]["max_kudos"], 1)
        self.assertEqual(payload["horde"]["availability_mode"], "fail_fast")
        self.assertNotIn("apikey", payload)
        self.assertNotIn("api_key", payload)

    def test_extracts_only_completed_nonempty_reply(self):
        status = {
            "done": True,
            "generations": [{"message": {"role": "assistant", "content": "SUPERIA_HORDE_OK"}}],
        }
        self.assertEqual(extract_reply(status), "SUPERIA_HORDE_OK")

    def test_incomplete_or_empty_reply_is_rejected(self):
        with self.assertRaises(RuntimeError):
            extract_reply({"done": False, "generations": []})
        with self.assertRaises(RuntimeError):
            extract_reply({"done": True, "generations": [{"message": {"content": ""}}]})


    def test_request_does_not_send_apikey_header(self):
        from scripts.probe_ai_horde_anonymous import request_json

        class FakeResponse:
            status = 200
            def __enter__(self):
                return self
            def __exit__(self, *args):
                return False
            def read(self, limit):
                return b'{"ok":true}'

        class FakeOpener:
            request = None
            def open(self, request, timeout):
                self.request = request
                return FakeResponse()

        opener = FakeOpener()
        result, status = request_json(
            opener, "POST", "https://aihorde.net/api/v2/test", {"messages": []}
        )
        self.assertEqual(result, {"ok": True})
        self.assertEqual(status, 200)
        self.assertIsNone(opener.request.get_header("Apikey"))


if __name__ == "__main__":
    unittest.main()
