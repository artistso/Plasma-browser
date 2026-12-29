from dataclasses import replace
from pathlib import Path
from tempfile import TemporaryDirectory
import hashlib
import unittest
from unittest.mock import patch

import model_catalog as m
from plasma_ai import PolicyError


class ModelCatalogTests(unittest.TestCase):
    def test_catalog_pinned(self):
        self.assertEqual(len(m.MODELS), 2)
        for model in m.MODELS.values():
            self.assertRegex(model.revision, r"^[0-9a-f]{40}$")
            self.assertRegex(model.sha256, r"^[0-9a-f]{64}$")
            self.assertIn(model.revision, model.download_url)
            self.assertTrue(model.download_url.startswith("https://huggingface.co/"))
            self.assertFalse(model.receipt()["redistributed_by_plasma"])
        d = m.MODELS["deepseek-r1-distill-1.5b"]
        self.assertEqual(d.license, "MIT")
        self.assertIn("Apache-2.0", d.ancestry)
        self.assertNotEqual(d.sha256, m.MODELS["qwen-coder-1.5b"].sha256)

    def test_verify_and_mutation(self):
        data = b"GGUFexample"
        model = replace(m.MODELS["qwen-coder-1.5b"], size_bytes=len(data), sha256=hashlib.sha256(data).hexdigest())
        with TemporaryDirectory() as folder:
            path = Path(folder) / "example.gguf"
            path.write_bytes(data)
            m.verify_file(model, path)
            path.write_bytes(b"GGUFexamplf")
            with self.assertRaises(PolicyError):
                m.verify_file(model, path)
            path.write_bytes(b"GGUF")
            with self.assertRaises(PolicyError):
                m.verify_file(model, path)

    def test_symlink_and_magic_reject(self):
        data = b"bad!example"
        model = replace(m.MODELS["qwen-coder-1.5b"], size_bytes=len(data), sha256=hashlib.sha256(data).hexdigest())
        with TemporaryDirectory() as folder:
            path = Path(folder) / "example.gguf"
            path.write_bytes(data)
            with self.assertRaises(PolicyError):
                m.verify_file(model, path)
            alias = Path(folder) / "link.gguf"
            alias.symlink_to(path)
            with self.assertRaises(PolicyError):
                m.verify_file(model, alias)

    def test_strict_final_and_no_leaked_expectations(self):
        self.assertTrue(m.score("text\nFINAL: RNA", "RNA"))
        self.assertFalse(m.score("RNA", "RNA"))
        self.assertFalse(m.score("FINAL: RNA\nextra", "RNA"))
        self.assertNotIn("42", m.TESTS[0][1])

    def test_completion_no_reasoning_or_tools(self):
        data = {"choices": [{"message": {"content": "<think>private</think>FINAL: 42", "reasoning_content": "private2"},
                            "finish_reason": "stop"}], "usage": {"completion_tokens": 12}}
        with patch("model_catalog.rpc", return_value=data) as rpc:
            answer = m.completion(8080, "key", "alias", "synthetic")
            self.assertEqual(answer["answer"], "FINAL: 42")
            self.assertNotIn("reasoning_content", answer)
            sent = rpc.call_args.args[-1]
            self.assertEqual(sent["model"], "alias")
            self.assertEqual(sent["messages"], [{"role": "user", "content": "synthetic"}])
            self.assertEqual(sent["max_tokens"], m.MAX_GENERATION)
        data["choices"][0]["message"]["content"] = "<think>unfinished"
        with patch("model_catalog.rpc", return_value=data):
            self.assertEqual(m.completion(8080, "key", "alias", "synthetic")["answer"], "")
        data["choices"][0]["message"]["tool_calls"] = ["unsupported"]
        with patch("model_catalog.rpc", return_value=data):
            with self.assertRaises(PolicyError):
                m.completion(8080, "key", "alias", "synthetic")

    def test_loopback_and_response_limit(self):
        with self.assertRaises(PolicyError):
            m.rpc(8080, "key", "GET", "/some-other-endpoint")
        with patch("model_catalog.http.client.HTTPConnection") as hc:
            conn = hc.return_value
            conn.getresponse.return_value.status = 302
            with self.assertRaises(PolicyError):
                m.rpc(8080, "key", "GET", "/health")
            hc.assert_called_once_with("127.0.0.1", 8080, timeout=2)
            conn.getresponse.return_value.status = 200
            conn.getresponse.return_value.read.return_value = b"x" * (m.MAX_HTTP + 1)
            with self.assertRaises(PolicyError):
                m.rpc(8080, "key", "GET", "/health")


if __name__ == "__main__":
    unittest.main()
