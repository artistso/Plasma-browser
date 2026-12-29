# Renderer recovery and native holder lifetime (2026-12-28)

**Established in the previous source:** the Compose browser kept every native WebView in a map. Closing a Cell disposed its entry; leaving the BrowserScreen composition did not dispose the map entries. The WebView client did not override Android's renderer-exit callback.

**Change:** a WebView's renderer exit now marks only that holder dead, detaches/destroys it, drops its map reference and prior snapshot, retains the original destination (or an existing TLS error), and displays the native Cell failure view. Explicit Retry creates a fresh holder; other Cell changes do not silently retry. Home retry stays local. Unsaved document/form state is not recoverable. No TLS bypass or remote content export is introduced. Composition disposal clears and destroys every owned holder. Explicit URL/HTML loads no longer perform a second initial load when creating a missing holder.

Platform reference: [Android WebViewClient.onRenderProcessGone](https://developer.android.com/reference/android/webkit/WebViewClient#onRenderProcessGone(android.webkit.WebView,%20android.webkit.RenderProcessGoneDetail), accessed 2026-12-28. A shared renderer can affect several WebViews, so each affected holder handles its own callback rather than assuming only one Cell is impacted.

## Verification

- JVM regression tests exercise failed-renderer URL preservation, explicit retry eligibility, local home recovery, existing TLS failure preservation, and suppression of success callbacks.
- The installed-app instrumentation test intentionally terminates the renderer for the synthetic local Home page via Android's WebViewRenderProcess API, requires the native Retry control, and checks the replacement holder is distinct and the old WebView is detached. It requires a **clean throwaway installation** on Android 29+ with multiprocess WebView. Do not run it on an active browsing workspace or with real accounts. It changes no system configuration.
- The matched debug APK/test APK workflow builds the instrumentation test. A built test is not hardware execution. On a suitable isolated ARM64 tablet/emulator after installing the matching pair, run:

```sh
adb shell am instrument -w -e class com.plasmabrowser.app.RendererRecoveryTest com.plasmabrowser.app.test/androidx.test.runner.AndroidJUnitRunner
```

- Still outstanding: actual tablet and repeated multi-Cell renderer-loss measurements. This patch is not a claim about WebView memory ceilings, a general renderer sandbox audit, or automatic restoration of page forms.
