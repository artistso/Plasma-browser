import hashlib
import http.client
import json
import tempfile
import unittest
from pathlib import Path
from unittest.mock import patch, MagicMock
import plasma_ai as ai

class CorpusTests(unittest.TestCase):
    def setUp(self):
        self.temp=tempfile.TemporaryDirectory()
        self.root=Path(self.temp.name)
        self.file=self.root/"doc.md"
        self.file.write_text("Blood DNA compiler\nRNA runtime\n")
        self.m=self.root/"manifest.json"
        self.item=dict(path="doc.md",kind="synthetic",source="test fixture",license="MIT",
            sha256=hashlib.sha256(self.file.read_bytes()).hexdigest(),approved_for_retrieval=True)
    def tearDown(self):
        self.temp.cleanup()
    def write(self,*entries):
        self.m.write_text(json.dumps({"schema":ai.SCHEMA,"entries":list(entries)}))
    def test_only_manifest_source_and_line_provenance(self):
        (self.root/"unapproved.md").write_text("secret content")
        self.write(self.item)
        docs=ai.load_corpus(self.m)
        self.assertEqual(len(docs),1)
        result=ai.retrieve(docs,"compiler")
        self.assertEqual(result[0]["path"],"doc.md")
        self.assertEqual(result[0]["lines"],[1,2])
        self.assertEqual(result[0]["sha256"],self.item["sha256"])
        self.assertEqual(ai.retrieve(docs,"unrelated"),[])
    def test_reject_unapproved(self):
        self.write(dict(self.item,approved_for_retrieval=False))
        with self.assertRaises(ai.PolicyError): ai.load_corpus(self.m)
    def test_reject_unlicensed(self):
        self.write(dict(self.item,license="UNKNOWN"))
        with self.assertRaises(ai.PolicyError): ai.load_corpus(self.m)
    def test_reject_user_collection_kind(self):
        self.write(dict(self.item,kind="user-chat"))
        with self.assertRaises(ai.PolicyError): ai.load_corpus(self.m)
    def test_reject_tampered_source(self):
        self.write(self.item)
        self.file.write_text("changed")
        with self.assertRaises(ai.PolicyError): ai.load_corpus(self.m)
    def test_reject_paths(self):
        for name in ("../doc.md","/doc.md",".env","sub/../doc.md","a\\doc.md","sub//doc.md"):
            with self.subTest(name=name):
                self.write(dict(self.item,path=name))
                with self.assertRaises(ai.PolicyError): ai.load_corpus(self.m)
    def test_reject_symlink(self):
        (self.root/"alias.md").symlink_to(self.file)
        self.write(dict(self.item,path="alias.md"))
        with self.assertRaises(ai.PolicyError): ai.load_corpus(self.m)
    def test_reject_unknown_and_duplicate_fields(self):
        self.write(dict(self.item,train_on_users=True))
        with self.assertRaises(ai.PolicyError): ai.load_corpus(self.m)
        self.m.write_text('{"schema":"plasma-ai-corpus-v1","schema":"plasma-ai-corpus-v1","entries":[]}')
        with self.assertRaises(ai.PolicyError): ai.load_corpus(self.m)
    def test_reject_oversized(self):
        self.file.write_bytes(b"x"*(ai.MAX_SOURCE+1))
        self.write(dict(self.item,sha256=hashlib.sha256(self.file.read_bytes()).hexdigest()))
        with self.assertRaises(ai.PolicyError): ai.load_corpus(self.m)

class LocalClientTests(unittest.TestCase):
    @patch("plasma_ai.http.client.HTTPConnection")
    def test_loopback_only_request(self, connect):
        c=connect.return_value
        response=c.getresponse.return_value
        response.status=200
        response.read.return_value=b'{"choices":[{"message":{"content":"local response"}}]}'
        self.assertEqual(ai.local_completion("test",[],8080),"local response")
        connect.assert_called_once_with("127.0.0.1",8080,timeout=120)
        method,path=c.request.call_args.args
        self.assertEqual((method,path),("POST","/v1/chat/completions"))
        body=json.loads(c.request.call_args.kwargs["body"])
        self.assertEqual(body["model"],"plasma-local")
        self.assertNotIn("tools",body)
        c.close.assert_called_once()
    @patch("plasma_ai.http.client.HTTPConnection")
    def test_redirect_and_errors_no_fallback(self, connect):
        connect.return_value.getresponse.return_value.status=302
        with self.assertRaises(ai.PolicyError): ai.local_completion("test",[])
        connect.assert_called_once()
    @patch("plasma_ai.http.client.HTTPConnection")
    def test_refuse_model_tool_calls(self, connect):
        r=connect.return_value.getresponse.return_value
        r.status=200
        r.read.return_value=b'{"choices":[{"message":{"content":"x","tool_calls":[{"id":"bad"}]}}]}'
        with self.assertRaises(ai.PolicyError): ai.local_completion("test",[])
    @patch("plasma_ai.http.client.HTTPConnection")
    def test_invalid_port_never_connects(self, connect):
        with self.assertRaises(ai.PolicyError): ai.local_completion("test",[],0)
        connect.assert_not_called()

class SolverTests(unittest.TestCase):
    def test_mirror_2d_exact_ambiguity(self):
        result=ai.mirror_solver(2)
        self.assertFalse(result["unique"])
        self.assertEqual(result["compatible_candidates"],[["3","4"],["3","-4"]])
        self.assertEqual([p["measure"] for p in result["additional_observations"] if p["separates_all_candidates"]],["y"])
    def test_mirror_3d_exact_ambiguity(self):
        result=ai.mirror_solver(3)
        self.assertFalse(result["unique"])
        self.assertEqual(result["compatible_candidates"],[["3","4","12"],["3","4","-12"]])
        self.assertEqual([p["measure"] for p in result["additional_observations"] if p["separates_all_candidates"]],["z"])

if __name__=="__main__":
    unittest.main()
