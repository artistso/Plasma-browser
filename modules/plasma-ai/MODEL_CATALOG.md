# Plasma AI model catalog / lab

For Sunshine and the Universe.

**Host research feature; Android integration/physical benchmarks remain separate.** We keep upstream model identity visible. Plasma AI is our integration and tooling, not ownership of the original weights.

Catalog as checked 2026-12-28 (Pacific):

| Model ID | Actual model | Quantization | Size | License/provenance |
|---|---|---|---:|---|
| qwen-coder-1.5b | [Qwen2.5-Coder-1.5B-Instruct](https://huggingface.co/Qwen/Qwen2.5-Coder-1.5B-Instruct) | Official Qwen Q4_K_M | 1,117,320,768 B | [Apache-2.0](https://huggingface.co/Qwen/Qwen2.5-Coder-1.5B-Instruct-GGUF/blob/main/LICENSE) |
| deepseek-r1-distill-1.5b | [DeepSeek-R1-Distill-Qwen-1.5B](https://huggingface.co/deepseek-ai/DeepSeek-R1-Distill-Qwen-1.5B) | [Bartowski Q4_K_M](https://huggingface.co/bartowski/DeepSeek-R1-Distill-Qwen-1.5B-GGUF) | 1,117,320,800 B | [MIT](https://huggingface.co/deepseek-ai/DeepSeek-R1-Distill-Qwen-1.5B/blob/main/LICENSE) with upstream Qwen 2.5 Apache-2.0 ancestry; retain original notices |

The DeepSeek entry is the small distilled model, not full R1. File sizes are on disk, not process RAM or tablet performance. Model metadata includes immutable GGUF repository revisions, exact filenames, byte lengths and SHA-256 from Hugging Face's pointer/API metadata. The base-card revision records the official card consulted, not a verified claim about which precise base revision the third party quantizer used. No model weights, checkpoints or proprietary data are committed or redistributed. Download separately and retain original license/notice files if redistributing in the future. No new training is performed. Upstream licenses and credit remain necessary, including Anomaly, Context.dev, Qwen, DeepSeek, Bartowski and MIT llama.cpp.

## Offline use after explicit acquisition

```sh
cd modules/plasma-ai
python3 model_catalog.py catalog
python3 model_catalog.py url --model deepseek-r1-distill-1.5b
# Review that pinned public download URL. Download the GGUF separately.
python3 model_catalog.py verify --model deepseek-r1-distill-1.5b --weights /path/to/model.gguf
# Use a trusted llama-server executable; CI verifies the b6000 CPU release archive.
python3 model_catalog.py evaluate --model deepseek-r1-distill-1.5b --weights /path/to/model.gguf --server /path/to/llama-server
# Ask against the approved local corpus. Input via stdin, not shell history:
python3 model_catalog.py ask --model deepseek-r1-distill-1.5b --weights /path/to/model.gguf --server /path/to/llama-server
```

Enter one bounded question and terminate stdin with Ctrl-D. Substitute `qwen-coder-1.5b` and the matching GGUF to select Qwen instead. The original `plasma_ai.py ask` external local-server option remains unchanged.

The lab launches a single local CPU model per invocation, verifies the selected file's exact length and SHA-256, binds to numeric loopback on a temporary port with ephemeral API key, rejects unexpected server IDs and disables logs. Explicitly supply a trusted runtime executable, including its library dependencies. Neither the launcher nor the local client downloads models, uses an external inference service, reads user history, trains weights or executes generated text. No output is persisted by the CLI; stdout contains unverified model text and may be visible to the shell. A malicious executable or other same-user process is outside the guarantee; this is not an operating-system sandbox. Keep model files immutable while launching. A failed or incomplete answer is not routed to another model. Use of the user's question and approved corpus is explicit and local. Reasoning content is excluded from reports.

## Synthetic evaluation

The public CI jobs compare three authored tasks (integer arithmetic, Python trace and simple supplied context) at matching two-CPU-thread settings, context limit 4096, maximum generation 384, temperature 0.6, top-p 0.95 and seed 42. Each evaluates the required last line (`FINAL: value`), includes final text, completion token counts, wall seconds, approximate tokens/wall-second and exact score. If DeepSeek keeps reasoning until the cap and emits no final line it is a failed task, not an inference crash. A single pass over three prompts is **not** a robust model ranking; different CI hardware also confounds performance comparisons. Time includes local HTTP/request sampling overhead and is not pure decoder throughput. The DeepSeek model card recommends user-only instructions, temperature around 0.6, and repeated tests for a real evaluation. We use user-only prompts for both models and no generated actions. No user data in CI.

Before approving any wider distribution, test physical ARM64 hardware (RAM, thermal, latency, ability to finish), compare multiple trials and a larger licensed benchmark corpus, and preserve all upstream licensing and attribution.
