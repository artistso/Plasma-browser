# Plasma IV Preview 0.6.8 — side-by-side QA only

The original standalone 0.6.7 and 0.6.8 APKs share package `com.plasmabrowser.app` but were signed with different debug keys, so Android rejects them as in-place updates. **Never uninstall or clear the existing app to resolve that.** This isolated preview build avoids the conflict entirely: the installed package is `com.plasmabrowser.app.preview068`, labeled **Plasma IV Preview 0.6.8**. The regular debug/release package remains unchanged.

## Tablet-only install and proof

1. Download the **plasma-iv-preview-068** CI artifact, extract `app-preview.apk`, install it as a new app. If Android offers to update/uninstall the original app, stop. Do not set Preview as a default browser; Preview does not register a default-browser intent filter.
2. Open the separate **Plasma IV Preview 0.6.8** launcher entry. Its data, WebView profile, Cells, model storage, and preferences start fresh in a separate Android app sandbox. It does not share UID, use backup restore, access the original app's private files, or import its accounts. The shortcut targets Preview only. Keep real accounts, credentials and valuable work out of this disposable preview.
3. In Tools → Forge, test **Run bundled hello proof**. The expected receipt is `Exit 0\nhello from hello`.
4. Manually download the official [Qwen Q4_K_M GGUF](https://huggingface.co/Qwen/Qwen2.5-Coder-1.5B-Instruct-GGUF/resolve/main/qwen2.5-coder-1.5b-instruct-q4_k_m.gguf) (1,117,320,768 bytes; prefer Wi-Fi). Open **Plasma IV · AI Proof → Choose exact local model**. Select that public model file and let app-private verified import finish, then tap **Run synthetic AI proof**. No ADB is required. The app needs about 1.26 GB extra free storage for its verified copy. [Native proof details](../modules/plasma-ai/native/README.md).
5. Share actual on-device proof receipts and issue descriptions. Do not share personal browser data.

This APK is a debug-signed temporary QA candidate only. A later preview signed with another fresh CI debug key may not upgrade this preview package either. Do not delete any original app data; even the preview's own disposable data must not be removed without your decision. No production signing keys are involved.

## Optional developer test (matched pair only)

Use the matching artifact **plasma-iv-preview-068-device-proof-pair** and its SHA-256 receipt. It contains a preview app APK and an instrumentation APK targeting `com.plasmabrowser.app.preview068`.

```sh
sha256sum -c device-proof-sha256.txt
adb install app/build/outputs/apk/preview/app-preview.apk
adb install -t app/build/outputs/apk/androidTest/preview/app-preview-androidTest.apk
adb shell am instrument -w -e class com.plasmabrowser.app.PreviewIsolationTest com.plasmabrowser.app.preview068.test/androidx.test.runner.AndroidJUnitRunner
adb shell am instrument -w -e class com.plasmabrowser.app.BundledBloodProofTest com.plasmabrowser.app.preview068.test/androidx.test.runner.AndroidJUnitRunner
# After manually importing the exact model through Preview's Forge:
adb shell am instrument -w -e class 'com.plasmabrowser.app.PlasmaAiForgeUiTest#runsImportedModelThroughForge' com.plasmabrowser.app.preview068.test/androidx.test.runner.AndroidJUnitRunner
```

CI verifies actual APK package IDs, label, launcher/shortcut targeting, absence of shared UID/browser registration, disabled backup, compiled tests, pinned native bytes/licensing, and a same-certificate matched app/test APK pair. CI does not run these APKs on a physical Android device: the provenance explicitly says `execution=NOT_RUN`.
