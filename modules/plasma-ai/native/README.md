# Android-native Plasma AI: bounded synthetic proof

**Scope:** this is the local-only inference substrate, not the full coding assistant. The same small C++ inference core is built for Android (JNI shared library) and ARM64 Linux (CLI). No network calls, cloud endpoint, caller prompt, chat/file collection, browsing, telemetry, history, training or tool execution. The only prompt is a fixed synthetic arithmetic question. This does not prove model correctness, security, quality, or tablet performance.

- llama.cpp b6000, source commit [4762ad7316dcdec20016ab5985fb46a27902204d](https://github.com/ggml-org/llama.cpp/commit/4762ad7316dcdec20016ab5985fb46a27902204d), MIT. CPU baseline ARMv8-A; no RPC, curl or dynamically loaded inference backends. The APK includes its license.
- Qwen2.5-Coder-1.5B-Instruct Q4_K_M [model](https://huggingface.co/Qwen/Qwen2.5-Coder-1.5B-Instruct-GGUF), Apache-2.0, **not bundled**. Expected SHA-256: `cc324af070c2ecbfd324a30884d2f951a7ff756aba85cb811a6ec436933bb046`. No background download.
- NDK r27d, Android API 29+, ARM64. One bounded greedy generation, context 256 tokens, ≤16 new tokens, ≤4 threads, decode abort deadline 90s. Model load is not time-bounded. Model loading + peak RAM + thermal behavior on Galaxy Tab are unproven.

## Device test (explicit developer action only)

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

The next phase is an explicit user-invoked native Cell with model import and bounded prompt generation after device RAM/latency, cancellation, permission boundaries and privacy review. Do not equate a working model with user data collection permission. 
