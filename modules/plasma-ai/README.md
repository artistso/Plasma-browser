# Plasma AI / Lean Plasma 4 — version 0.1 research module

**For Sunshine and the Universe.**

One integrated Plasma IV platform: Browser and Studio for the experience, Blood/DNA for building, RNA for execution, Lean for proof checking, Plasma AI for local coding assistance. This is a host-side prototype for Linux or a suitable Python environment, **not** an Android APK feature yet.

## Data boundary

- No telemetry, user-history ingestion, automatic filesystem scanning, conversation storage, or training pipeline.
- Retrieval reads only explicitly listed, hash-pinned files from the selected manifest's directory. An owner must confirm provenance and rights; public availability alone is not permission to use content. Unapproved, changed, oversized, hidden, traversing, and symlinked inputs are rejected.
- The default corpus contains one synthetic public architecture note, not a copy of any user's conversation or files.
- Questions and citations exist in process memory and stdout; do not redirect private results into persistent logs. Shell command arguments can appear in shell history, so use stdin for private questions. A model server is separately trusted and must run locally with logging disabled. This is a bounded client, not an OS-level privacy sandbox against a malicious local process.
- Inference is not training. Future curated training examples require a separate explicit owner approval process, permission/license evidence and reproducible evaluation. End-user chats, files, browsing activity and behavior are excluded from training by design. No automatic collection or LoRA training exists in this commit.
- No secrets, user pages, or credentials are sent to external inference providers. Internet research is a **future explicit** isolated acquisition feature for public, licensed material, not automatic scraping or transmission of private queries.

## Use

Python 3.10+ standard library only; from this directory:

```sh
python3 plasma_ai.py verify
python3 plasma_ai.py context --query "Blood DNA compiler"
python3 plasma_ai.py solve --dimension 2
python3 plasma_ai.py solve --dimension 3
python3 -m unittest discover -s tests -v
```

No model download occurs on these commands. Retrieval is deterministic lexical search, not embeddings. Exact finite arithmetic detects two mirrored candidates with the same projection and squared norm; signed y/z separates the listed candidates. This demonstrates information loss, not a general algorithm to reconstruct arbitrary signals or a new theorem in physics.

### Optional actual local inference

Candidate: [Qwen2.5-Coder-1.5B-Instruct GGUF](https://huggingface.co/Qwen/Qwen2.5-Coder-1.5B-Instruct-GGUF), Apache-2.0. Its Q4_K_M quantization is listed at 1.12 GB, not total process RAM; hardware speed and thermal load remain to be benchmarked. [Model file and SHA-256](https://huggingface.co/Qwen/Qwen2.5-Coder-1.5B-Instruct-GGUF/blob/main/qwen2.5-coder-1.5b-instruct-q4_k_m.gguf).

Use a trusted [llama.cpp](https://github.com/ggml-org/llama.cpp) (MIT) local server. The versioned smoke uses b6000, not a security or performance recommendation for production.

```sh
llama-server -m /path/to/verified-qwen.gguf --host 127.0.0.1 --port 8080 --alias plasma-local --ctx-size 4096 --log-disable
python3 plasma_ai.py ask --query "What does RNA do?"
```

The client uses direct numeric loopback only, with no proxy, redirect, remote provider fallback, or model tool execution. Errors fail closed. Its output is labeled model-generated and unverified; source excerpts and model output are distinct. This does not independently validate that the chosen server never logs or forwards data: verify the model/server build and settings separately.

### Lean proof

`lean/Mirror.lean` contains an exact finite counterexample showing that a single inverse function cannot simultaneously recover both 4 and -4 from the same observation. It uses Lean 4's kernel, no Mathlib or external theorem assumptions. It does not prove a result about light, entropy, quantum mechanics or arbitrary geometry.

```sh
cd lean
lean Mirror.lean
```

Pinned toolchain: Lean 4.20.0 from its [official release](https://github.com/leanprover/lean4/releases/tag/v4.20.0). The local model and Lean test are separate jobs. Check their results instead of treating a generated answer as proof.

## Integration gates

1. Run a synthetic local inference smoke, validate source provenance and prove finite ambiguity in Lean.
2. Benchmark an owner-controlled Android ARM64 llama.cpp host on the Tab S10+ for RAM, tokens/sec, thermal and latency; compare small quantizations and preserve APK size. No mandatory model download.
3. Add an opt-in native Plasma AI Cell using local/in-process inference. Keep ordinary web pages isolated; no JavaScript bridge to private model context.
4. Add explicit public research capability with citations, per-request permission and no credential forwarding. Corpus updates remain reviewed and hash-pinned.
5. Build a review-only task broker for DNA, RNA and Lean; no automatic shell or repository writes from model text. Approve proposed patches, test and verify independently.
6. Curated owner-authored/licensed examples and LoRA later, after measurable baselines and hardware budget. No end-user training.

Credits: [Anomaly Blood](https://github.com/anomalyco/blood), [Context.dev Blood Browser](https://github.com/context-dot-dev/blood-browser), [Qwen](https://huggingface.co/Qwen), [llama.cpp](https://github.com/ggml-org/llama.cpp), [Lean 4](https://github.com/leanprover/lean4). Existing MIT notices stay with project code; upstream model and runtime terms travel with any future redistribution. No weights are bundled or redistributed here.
