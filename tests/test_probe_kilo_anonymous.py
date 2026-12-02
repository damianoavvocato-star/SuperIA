import json
import pathlib
import sys
import unittest
from unittest.mock import patch

sys.path.insert(0, str(pathlib.Path(__file__).resolve().parents[1] / "scripts"))
import probe_kilo_anonymous as probe


class FakeResponse:
    def __init__(self, payload, status=200):
        self.status = status
        self.payload = payload

    def __enter__(self):
        return self

    def __exit__(self, *args):
        return False

    def read(self, limit):
        return json.dumps(self.payload).encode()[:limit]


class FakeOpener:
    def __init__(self, responses):
        self.responses = list(responses)
        self.requests = []

    def open(self, request, timeout):
        self.requests.append(request)
        return self.responses.pop(0)


class KiloProbeTests(unittest.TestCase):
    def test_selects_only_explicitly_zero_priced_free_model(self):
        selected = probe.select_free_model([
            {"id": "vendor/paid", "pricing": {"prompt": "0", "completion": "0"}},
            {"id": "vendor/free:free", "pricing": {"prompt": "0", "completion": "0"}},
            {"id": "vendor/not-free:free", "pricing": {"prompt": "0", "completion": "0.000001"}},
        ])
        self.assertEqual(selected, "vendor/free:free")

    def test_rejects_missing_or_ambiguous_prices(self):
        with self.assertRaises(RuntimeError):
            probe.select_free_model([{"id": "vendor/free:free"}])
        with self.assertRaises(RuntimeError):
            probe.select_free_model([{"id": "vendor/free:free", "pricing": {"prompt": False, "completion": 0}}])

    def test_boolean_is_not_a_zero_price(self):
        self.assertFalse(probe.is_zero_price(False))
        self.assertFalse(probe.is_zero_price(True))
        self.assertTrue(probe.is_zero_price("0"))

    def test_one_anonymous_post_only_and_no_authorization_header(self):
        opener = FakeOpener([
            FakeResponse({"data": [{"id": "vendor/free:free", "pricing": {"prompt": "0", "completion": "0"}}]}),
            FakeResponse({"choices": [{"message": {"content": "SUPERIA_KILO_OK"}}]}),
        ])
        with patch.object(probe, "build_opener", return_value=opener), patch.object(probe.time, "monotonic", side_effect=[1.0, 1.5]):
            with patch("sys.stdout"):
                result = probe.main()
        self.assertEqual(result, 0)
        self.assertEqual(len(opener.requests), 2)
        inference = opener.requests[1]
        self.assertEqual(inference.get_method(), "POST")
        self.assertIsNone(inference.get_header("Authorization"))
        self.assertEqual(json.loads(inference.data)["model"], "vendor/free:free")

    def test_paid_or_ambiguous_catalog_never_posts(self):
        opener = FakeOpener([FakeResponse({"data": [
            {"id": "vendor/paid", "pricing": {"prompt": "0.00001", "completion": "0.00001"}}
        ]})])
        with patch.object(probe, "build_opener", return_value=opener):
            with patch("sys.stdout"):
                result = probe.main()
        self.assertEqual(result, 1)
        self.assertEqual(len(opener.requests), 1)
        self.assertEqual(opener.requests[0].get_method(), "GET")


if __name__ == "__main__":
    unittest.main()
