"""Plasma AI model lab: verified local model files, bounded CPU evaluation, no cloud fallback."""
from __future__ import annotations

import argparse
import contextlib
import hashlib
import http.client
import json
import os
import re
import secrets
import socket
import stat
import subprocess
import sys
import time
from dataclasses import asdict, dataclass
from pathlib import Path

from plasma_ai import (MAX_QUERY, PolicyError, SYSTEM, load_corpus, query_text, retrieve)


@dataclass(frozen=True)
class Model:
    id: str
    display_name: str
    base_repo: str
    base_card_revision: str
    gguf_repo: str
    revision: str
    filename: str
    sha256: str
    size_bytes: int
    license: str
    ancestry: str
    quantizer: str

    @property
    def download_url(self) -> str:
        return f"https://huggingface.co/{self.gguf_repo}/resolve/{self.revision}/{self.filename}"

    def receipt(self) -> dict:
        return {**asdict(self), "download_url": self.download_url, "quantization": "Q4_K_M",
                "redistributed_by_plasma": False}


MODELS = {
    m.id: m for m in (
        Model(
            "qwen-coder-1.5b", "Qwen2.5-Coder-1.5B-Instruct",
            "Qwen/Qwen2.5-Coder-1.5B-Instruct", "2e1fd397ee46e1388853d2af2c993145b0f1098a",
            "Qwen/Qwen2.5-Coder-1.5B-Instruct-GGUF", "f86cb2c1fa58255f8052cc32aeede1b7482d4361",
            "qwen2.5-coder-1.5b-instruct-q4_k_m.gguf",
            "cc324af070c2ecbfd324a30884d2f951a7ff756aba85cb811a6ec436933bb046",
            1117320768, "Apache-2.0", "Qwen2.5-Coder (Apache-2.0)", "Qwen"),
        Model(
            "deepseek-r1-distill-1.5b", "DeepSeek-R1-Distill-Qwen-1.5B",
            "deepseek-ai/DeepSeek-R1-Distill-Qwen-1.5B", "ad9f0ae0864d7fbcd1cd905e3c6c5b069cc8b562",
            "bartowski/DeepSeek-R1-Distill-Qwen-1.5B-GGUF", "9cc28b17e86fa2415fcb070f8ee5ec27c965aa61",
            "DeepSeek-R1-Distill-Qwen-1.5B-Q4_K_M.gguf",
            "1741e5b2d062b07acf048bf0d2c514dadf2a48f94e2b4aa0cfe069af3838ee2f",
            1117320800, "MIT", "Qwen2.5 series (Apache-2.0); preserve underlying notices", "bartowski"),
    )
}
MAX_GENERATION = 384
MAX_HTTP = 128 * 1024
TESTS = (
    ("arithmetic", "Compute 6 times 7. End with exactly FINAL: followed by the integer.", "42"),
    ("code-trace", "Python code:\n total = 0\n for i in range(4):\n     total += i*i\n What is total after the loop? End with exactly FINAL: followed by the integer.", "14"),
    ("plasma-context", "Reference: DNA compiles Blood programs; RNA executes compiled programs; Lean checks proofs. Which one executes compiled programs? End with exactly FINAL: followed by its acronym.", "RNA"),
)


def verify_file(model: Model, path: Path) -> None:
    if path.is_symlink():
        raise PolicyError("model symlink rejected; supply the regular GGUF file")
    with path.open("rb") as f:
        st = os.fstat(f.fileno())
        if not stat.S_ISREG(st.st_mode) or st.st_size != model.size_bytes:
            raise PolicyError("model file size does not match selected catalog entry")
        if f.read(4) != b"GGUF":
            raise PolicyError("model file is not GGUF")
        f.seek(0)
        sha = hashlib.sha256()
        for chunk in iter(lambda: f.read(1024 * 1024), b""):
            sha.update(chunk)
        if sha.hexdigest() != model.sha256:
            raise PolicyError("model SHA-256 mismatch")


def rpc(port: int, key: str, method: str, path: str, payload=None) -> dict:
    """Numeric loopback only; no environment proxy, URL redirects or fallback."""
    if method not in ("GET", "POST") or path not in ("/health", "/v1/models", "/v1/chat/completions"):
        raise PolicyError("unapproved model endpoint")
    conn = http.client.HTTPConnection("127.0.0.1", port, timeout=120 if method == "POST" else 2)
    try:
        data = json.dumps(payload, ensure_ascii=False).encode("utf-8") if payload is not None else None
        conn.request(method, path, body=data, headers={"Authorization": "Bearer " + key, "Content-Type": "application/json"})
        response = conn.getresponse()
        if response.status != 200:
            raise PolicyError(f"local server HTTP {response.status}; no fallback")
        raw = response.read(MAX_HTTP + 1)
        if len(raw) > MAX_HTTP:
            raise PolicyError("oversized local server response")
        value = json.loads(raw)
        if not isinstance(value, dict):
            raise PolicyError("invalid local server response")
        return value
    finally:
        conn.close()


@contextlib.contextmanager
def launch(model: Model, weights: Path, server: Path):
    """Start only the explicitly selected trusted local llama-server; no downloader."""
    weights = weights.absolute()
    verify_file(model, weights)
    server = server.resolve(strict=True)
    if not server.is_file() or not os.access(server, os.X_OK):
        raise PolicyError("expected trusted executable llama-server")
    with socket.socket(socket.AF_INET, socket.SOCK_STREAM) as sock:
        sock.bind(("127.0.0.1", 0))
        port = sock.getsockname()[1]
    key = secrets.token_hex(24)
    alias = f"{model.id}-{secrets.token_hex(8)}"
    args = [str(server), "-m", str(weights), "--host", "127.0.0.1",
            "--port", str(port), "--alias", alias, "--api-key", key,
            "--ctx-size", "4096", "--threads", "2", "--parallel", "1",
            "--jinja", "--reasoning-format", "deepseek", "--log-disable", "-ngl", "0"]
    # Omit inherited LLAMA_ARG_* and proxy/token variables. This launcher is not a
    # sandbox against a malicious binary or a process with the same OS privileges.
    env = {k: v for k, v in os.environ.items() if k in ("PATH", "LD_LIBRARY_PATH", "LANG", "LC_ALL", "SYSTEMROOT")}
    start = time.monotonic()
    proc = subprocess.Popen(args, env=env, stdin=subprocess.DEVNULL,
                            stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL)
    try:
        end = start + 90
        while time.monotonic() < end:
            if proc.poll() is not None:
                raise PolicyError("local llama-server exited; verify trusted build and model compatibility")
            try:
                rpc(port, key, "GET", "/health")
                ids = [m["id"] for m in rpc(port, key, "GET", "/v1/models")["data"]]
                if alias not in ids:
                    raise PolicyError("unexpected local model identity")
                break
            except (OSError, http.client.HTTPException, PolicyError, KeyError, TypeError, json.JSONDecodeError):
                time.sleep(0.5)
        else:
            raise PolicyError("local llama-server startup timed out")
        yield port, key, alias, round(time.monotonic() - start, 3)
    finally:
        if proc.poll() is None:
            proc.terminate()
            try:
                proc.wait(timeout=5)
            except subprocess.TimeoutExpired:
                proc.kill()
                proc.wait(timeout=5)


def completion(port: int, key: str, alias: str, prompt: str) -> dict:
    start = time.monotonic()
    result = rpc(port, key, "POST", "/v1/chat/completions",
                 {"model": alias, "messages": [{"role": "user", "content": prompt}],
                  "max_tokens": MAX_GENERATION, "temperature": 0.6, "top_p": 0.95,
                  "seed": 42, "stream": False})
    elapsed = round(time.monotonic() - start, 3)
    choice = result["choices"][0]
    message = choice["message"]
    if message.get("tool_calls"):
        raise PolicyError("tool calls are not supported")
    final = message.get("content") or ""
    if not isinstance(final, str):
        raise PolicyError("invalid model text")
    # b6000 separates reasoning_content under --reasoning-format deepseek.
    # If an unexpected raw thinking tag remains, retain only text after closure;
    # unfinished thinking produces no final answer, not a false success.
    if "</think>" in final:
        final = final.rsplit("</think>", 1)[1]
    elif "<think>" in final:
        final = ""
    final = final.strip()
    usage = result.get("usage") or {}
    count = usage.get("completion_tokens")
    if type(count) is not int or count < 0:
        count = None
    prompt_count = usage.get("prompt_tokens")
    if type(prompt_count) is not int or prompt_count < 0:
        prompt_count = None
    return {"answer": final, "elapsed_seconds": elapsed, "completion_tokens": count,
            "prompt_tokens": prompt_count,
            "tokens_per_wall_second": round(count / max(elapsed, 0.001), 2) if count is not None else None,
            "finish_reason": choice.get("finish_reason"), "status": "model-generated; unverified"}


def score(answer: str, expected: str) -> bool:
    """Strict exact last line, excludes reasoning and answers in the question."""
    lines = [line.strip() for line in answer.splitlines() if line.strip()]
    return bool(lines and re.fullmatch(r"FINAL:\s*" + re.escape(expected), lines[-1], flags=re.I))


def main() -> int:
    ap = argparse.ArgumentParser(description=__doc__)
    sub = ap.add_subparsers(dest="command", required=True)
    sub.add_parser("catalog")
    for cmd in ("url", "verify", "evaluate", "ask"):
        p = sub.add_parser(cmd)
        p.add_argument("--model", required=True, choices=tuple(MODELS))
        if cmd != "url":
            p.add_argument("--weights", type=Path, required=True)
        if cmd in ("evaluate", "ask"):
            p.add_argument("--server", type=Path, required=True)
        if cmd == "ask":
            p.add_argument("--manifest", type=Path, default=Path(__file__).parent / "corpus" / "manifest.json")
    args = ap.parse_args()
    try:
        if args.command == "catalog":
            print(json.dumps([m.receipt() for m in MODELS.values()], indent=2))
            return 0
        model = MODELS[args.model]
        if args.command == "url":
            print(model.download_url)
            return 0
        if args.command == "verify":
            verify_file(model, args.weights)
            print(json.dumps({"model": model.receipt(), "file_hash_verified": True}, indent=2))
            return 0
        if args.command == "ask":
            question = query_text(sys.stdin.read(MAX_QUERY + 1))
            sources = retrieve(load_corpus(args.manifest), question)
            prompt = SYSTEM + "\n" + json.dumps({"question": question, "references": sources}, ensure_ascii=False)
            with launch(model, args.weights, args.server) as (port, key, alias, setup):
                answer = completion(port, key, alias, prompt)
            if not answer["answer"]:
                raise PolicyError("no final text within generation limit; no fallback")
            out = {"model": model.receipt(), "sources": sources, **answer}
        else:
            results = []
            with launch(model, args.weights, args.server) as (port, key, alias, setup):
                for name, question, expected in TESTS:
                    result = completion(port, key, alias, question)
                    results.append({"case": name, "expected_final": expected, **result,
                                    "strict_pass": score(result["answer"], expected)})
            out = {"model": model.receipt(), "file_hash_verified": True, "server_start_seconds": setup,
                   "settings": {"threads": 2, "max_tokens": MAX_GENERATION, "temperature": 0.6,
                                "top_p": 0.95, "seed": 42, "context": 4096, "cpu_only": True},
                   "results": results, "strict_passes": sum(r["strict_pass"] for r in results),
                   "scope": "Three synthetic single-run checks; not a general model-quality or hardware benchmark."}
        print(json.dumps(out, indent=2, ensure_ascii=False))
        return 0
    except (PolicyError, OSError, UnicodeError, json.JSONDecodeError, http.client.HTTPException, KeyError, IndexError, TypeError, ValueError) as exc:
        print("Plasma AI model lab: " + str(exc), file=sys.stderr)
        return 2


if __name__ == "__main__":
    raise SystemExit(main())
