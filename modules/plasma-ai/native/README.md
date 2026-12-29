# Android-native Plasma AI: bounded synthetic proof

**Scope:** this is the local-only inference substrate, not the full coding assistant. The same small C++ inference core is built for Android (JNI shared library) and ARM64 Linux (CLI). No network calls, cloud endpoint, caller prompt, chat/file collection, browsing, telemetry, history, training or tool execution. The only prompt is a fixed synthetic arithmetic question. This does not prove model correctness, security, quality, or tablet performance.

- llama.cpp b6000, source commit [4762ad7316dcdec20016ab5985fb46a27902204d](https://github.com/ggml-org/llama.cpp/commit/4762ad7316dcdec20016ab5985fb46a27902204d), MIT. CPU baseline ARMv8-A; no RPC, curl or dynamically loaded inference backends. The APK includes its license.
- Qwen2.5-Coder-1.5B-Instruct Q4_K_M [model](https://huggingface.co/Qwen/Qwen2.5-Coder-1.5B-Instruct-GGUF), Apache-2.0, **not bundled**. Expected SHA-256: `cc324af070c2ecbfd324a30884d2f951a7ff756aba85cb811a6ec436933bb046`. No background download.
- NDK r27d, Android API 29+, ARM64. One bounded greedy generation, context 256 tokens, ≤16 new tokens, ≤4 threads, decode abort deadline 90s. Model load is not time-bounded. Model loading + peak RAM + thermal behavior on Galaxy Tab are unproven.

## Run from the tablet — no ADB or computer needed

Install the separate **Plasma IV Preview 0.6.9** APK (or the existing 0.6.8 preview) when you already have Plasma installed; don't uninstall the original or use an incompatible standalone debug update. [Safe side-by-side compiler preview instructions](../../../docs/PREVIEW_069.md). In Plasma, open **Tools → Forge → Plasma IV · AI Proof**. Copy the official model link or download it directly from the [Qwen repository](https://huggingface.co/Qwen/Qwen2.5-Coder-1.5B-Instruct-GGUF/blob/main/qwen2.5-coder-1.5b-instruct-q4_k_m.gguf). The [official pointer](https://huggingface.co/Qwen/Qwen2.5-Coder-1.5B-Instruct-GGUF/raw/main/qwen2.5-coder-1.5b-instruct-q4_k_m.gguf) identifies precisely **1,117,320,768 bytes** and the pinned SHA-256.

1. Save the exact GGUF in local Downloads using your own browser; Plasma does not download it automatically. The system picker requests only local documents (provider behavior can vary).
2. Tap **Choose exact local model** and select that file. The importer checks metadata when present, GGUF magic, exact size, and full SHA-256; copies to a temporary private no-backup file with a 128 MiB storage reserve; publishes only by atomic rename after validation. Reject/cancel leaves the prior private file unchanged. A cancellation may wait for a provider's blocked read to close; it cannot publish after cancellation wins. No persistent URI permission, broad external-storage permission, filename logging, or personal-file ingestion.
3. Tap **Run synthetic AI proof**. Plasma rechecks the model hash and runs only the fixed question "What is 2 + 2?" on its native CPU bridge. The receipt reports actual token count and measured model-load + generation time. Model loading is not interruptible or time-bounded; decode is bounded. The UI refuses to run when Android reports low memory.
4. **Remove private model copy** deletes only the app's own fixed GGUF, not your downloaded original.

The full user-facing import/inference path is **not yet physically device-tested**. On a clean disposable device, the matched test APK can check the Forge controls with `PlasmaAiForgeUiTest#forgeExposesPickerAndDoesNotRunWithoutModel`; after manually importing the exact public weights through the picker, use `PlasmaAiForgeUiTest#runsImportedModelThroughForge`. The latter fails rather than passing/skipping if the exact-size model is absent; it requires a real successful receipt in the visible UI. CI compiles the app and instrumentation and exercises synthetic tiny-file import tests (no model weights captured or bundled).

## Device test (optional developer instrumentation)

Use a clean disposable ARM64 device/profile. Do not clear/uninstall an existing user's Plasma. Take the matched app and test APK pair from the integrated APK artifact. Verify checksums and install both on the device, with USB debugging enabled by owner. Separately obtain the public Qwen file, verify the expected digest, then stream the file straight to the debug app's private no-backup directory (not the browser download folder):

```sh
sha256sum qwen2.5-coder-1.5b-instruct-q4_k_m.gguf
adb install app-debug.apk
adb install -t app-debug-androidTest.apk
adb shell run-as com.plasmabrowser.app mkdir -p no_backup/plasma-ai
adb shell -T 'run-as com.plasmabrowser.app sh -c "cat > no_backup/plasma-ai/qwen2.5-coder-1.5b-instruct-q4_k_m.gguf"' < qwen2.5-coder-1.5b-instruct-q4_k_m.gguf
adb shell am instrument -w -e class com.plasmabrowser.app.PlasmaAiNativeProofTest com.plasmabrowser.app.test/androidx.test.runner.AndroidJUnitRunner
adb logcat -d -s PlasmaAiProof
```

On first test, the native library must actually load, a synthetic non-model file must be rejected, and the exact model must produce nonempty output. Instrumentation logs only the synthetic answer and provenance (device model/API/ABI, pinned model hash, token count and milliseconds). No claim of installed execution is made by CI, and the ARM64 Linux result is explicitly different from Android execution. Use the existing device proof document for the separate bundled Blood test.

The next phase is actual physical device acceptance, then explicitly requested bounded prompt generation after RAM/latency, cancellation, permission boundaries and privacy review. Do not equate a working model with user data collection permission. 
