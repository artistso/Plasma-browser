# Plasma IV Preview 0.6.9 — compiler startup proof only

**Cross-link established; Android execution not established.** The full Blood compiler candidate is exactly 43,261,544 bytes, SHA-256 `06e8af92305215997b258593bc3aaa1e49263d726cea8b0314e2b7b2346eea8c`, [bloodtype artifact 18113856904](https://github.com/artistso/bloodtype/actions/runs/52445740658/artifacts/18113856904). It is AArch64 Android PIE using /system/bin/linker64 and only libm.so, libdl.so, libc.so; all PT_LOAD alignments 0x4000, no writable/executable load segment. The package includes all upstream MIT, third-party and Unicode notices. A cross-link is not a working installed compiler.

## Tablet-only proof

1. Install **Plasma IV Preview 0.6.9** as a separate new Android app, package `com.plasmabrowser.app.preview069`. Keep Plasma Browser and Preview 0.6.8 installed; never uninstall or clear them for a signature conflict. Preview 0.6.9 has its own app UID/storage, no restore/shared UID, launcher-only entry point. It is a temporary debug-signed QA app, not a production update.
2. Tools → Forge → **Run bundled hello proof** (existing DNA/RNA synthetic execution).
3. Tools → Forge → **Run compiler version proof**. On each click, the app verifies exact installed bytes, receipt, AArch64 ELF and interpreter; launches only the fixed `--version` argument directly from package nativeLibraryDir (not a writable executable, no shell or dynamic loading). Child environment is limited to Android loader basics and private HOME/TMPDIR/cache; no inherited LD/DYLD/BLOOD overrides. Toolchain auto-download/calls disabled. No user source is read or compiled. The process has a 15-second deadline plus bounded termination/reader cleanup and 4 KiB cap per output stream. A pass requires exit zero, confirmed termination, complete nontruncated UTF-8 output, empty stderr and the exact `blood 0.0.24` version line (optional reported store vintage). A failure is reported explicitly; do not infer that source check/build work.
4. Existing local-only Qwen synthetic proof remains available in Forge after choosing the exact public GGUF from Downloads; a fresh preview requires its own verified private copy, not migration of older app data.
5. Report the actual displayed receipts; no personal browser data. Keep valuable work/real accounts out of debug previews.

## Build-only hook (CI authorization boundary)

Plasma source intentionally has no push APK workflow for this candidate. The authorized, read-only bloodtype Actions workflow downloads the exact same-repository artifact ZIP (23,646,776 bytes, SHA-256 `5e432163381572765e92ebcb83b87a12283dc498037f348e2d4b9f920d3353e8`), checks out the exact public Plasma source commit, sets `COMPILER_ARTIFACT_ZIP` to the downloaded archive, and uses the existing preview build steps. No token or arbitrary binary is embedded in the app/source.

```sh
python3 tools/plasma_iv/stage_compiler_proof.py stage "$COMPILER_ARTIFACT_ZIP" android/app/build/generated/plasmaCompiler
# existing pinned DNA/RNA staging + llama JNI build as before
(cd android && ./gradlew -PplasmaPreviewTests=true testPreviewUnitTest assemblePreview assemblePreviewAndroidTest --stacktrace)
python3 tools/plasma_iv/stage_compiler_proof.py verify-apk android/app/build/outputs/apk/preview/app-preview.apk "$COMPILER_ARTIFACT_ZIP"
```

Only the preview source set packages the full compiler. The strict host test verifies the real staged ELF (does not execute it), receipt, rejected candidates, fixed argument/environment, output caps, malformed output and timeout using synthetic host subprocess fixtures. The optional matched instrumentation APK targets `com.plasmabrowser.app.preview069.test` and contains `ForgeCompilerVersionProofTest`, `BundledBloodProofTest`, `PreviewIsolationTest` and Forge AI tests. Device execution provenance must remain NOT_RUN until actually tested.
