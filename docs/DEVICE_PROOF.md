# Plasma IV — installed ARM64 proof gate (review branch)

This adds one Android instrumentation smoke test to the 0.6.6 integrated candidate. It exercises the actual native UI: Tools → Forge → Run bundled hello proof. The test checks both exit status and exact expected stdout; it does not execute arbitrary user-supplied code, access a live website, or read private browser data.

**Build vs run:** GitHub CI builds and verifies a matched app/test APK pair with the same signing certificate and records checksums and commit. The artifact explicitly says `execution=NOT_RUN`. A successful build is not installed-device execution.

## Run on a clean, disposable ARM64 Android device

Use Android 29+ with arm64-v8a support. Do not uninstall, clear, or replace any existing user's data to run this test. Use a separate test device/profile or a fresh test install where appropriate. Unpack the matched artifact and from its root:

```sh
sha256sum -c device-proof-sha256.txt
adb shell getprop ro.product.model
adb shell getprop ro.build.version.sdk
adb shell getprop ro.product.cpu.abilist
adb install app/build/outputs/apk/debug/app-debug.apk
adb install -t app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk
adb shell am instrument -w -e class com.plasmabrowser.app.BundledBloodProofTest com.plasmabrowser.app.test/androidx.test.runner.AndroidJUnitRunner
adb logcat -d -s PlasmaDeviceProof
```

Check the test's actual JUnit result, not installation alone. A successful assertion produces an explicit PASS log. If installing into a disposable device fails due to an existing signature, use a new disposable test environment rather than deleting existing app data. A real device result must identify model, ABI/API, commit, APK digest, and test status; a virtual ARM64 result must be labeled virtual.

Optional physical test service: the matched pair may be used for a one-off Android instrumentation run if an existing no-cost project/device has verified suitable availability and the owner approves the upload. Do not start paid usage or change billing. Firebase Test Lab is deprecated; do not make it a permanent dependency.

Samsung-specific S Pen, DeX, gestures and device rendering still require the reference Galaxy Tab. This test proves only the installed application’s packaged Blood hello path, not an on-device compiler.

Existing Plasma, DNA, RNA and upstream notices remain unchanged.
