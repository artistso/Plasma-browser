# Plasma IV — integrated proof

**For Sunshine and the Universe.**

Plasma IV is one installable Android workspace for web Cells, drawing, and eventually development and games. DNA and RNA are modular implementation components, not things a user should have to install separately.

## First executable slice

- DNA is a reproducible host cross-compilation pipeline around upstream Blood 0.0.24, not a separate self-hosting compiler. NDK r27d is pinned.
- RNA validates the package manifest and SHA-256 and runs *only* the known packaged Android PIE from nativeLibraryDir. It never loads an executable from browser content or a writable editor workspace.
- Plasma supplies the explicit UI in Puck Forge. The optional Plasma IV build includes the native hello binary, manifest, provenance report, and upstream notices. Ordinary Plasma builds without that package report it unavailable.
- Main-thread work is limited to Compose state. Execution happens off main thread. No native executable is fetched, created, or launched by visiting a page.

The build pipeline checks the binary digest **after** APK assembly; Android packaging must not strip or alter it. APK assembly does not establish physical tablet execution. First device acceptance: install the integrated debug APK, open Tools → Forge, tap Run bundled hello proof, and record the stdout, exit status, Android API/ABI, and whether S-Pen/browser controls continue working.

## Next gates

1. Prove this signed-APK packaged executable path on a Tab S10+; report failures, not success by implication.
2. Cross-compile the actual upstream compiler for Android. Then prove `blood --version` and `blood check` on the tablet; no dynamic executable downloads.
3. Define a separate sandboxed execution model for untrusted user programs (e.g. bounded interpreter or WebAssembly); do not let arbitrary code inherit Plasma's browser privileges.
4. Developer Cell: compile/check diagnostics and local source editing. Game and browser engine APIs can follow a versioned capability interface.
5. Preserve the original web page, offer reversible circular adaptation and opt-in reading mode, and benchmark usability/latency rather than assuming circles improve every task.

Renderer/API boundary: ordinary sites use Android WebView. The separately imported Blood Browser engine remains experimental and unaudited; existing URL-only public job consent and private-mode fail-closed policies remain unchanged.

Credit: [Anomaly/Blood](https://github.com/anomalyco/blood), [Context.dev/Blood Browser](https://github.com/context-dot-dev/blood-browser), [Blood-DNA](https://github.com/artistso/Blood-DNA), [Blood-RNA](https://github.com/artistso/Blood-RNA). MIT and third-party notices travel in both source and the integrated APK. No paid service required, no distribution promises until device validation.

Pinned source: DNA `868f97de728c09816c1563de6e7eca8052763163`; RNA `4e7deb308896fcaf5f4f59b63d909a589856f9b1`. CI compares the vendored runtime source with that pinned checkout before assembly.

Verifier parity update: the producer and consumer now enforce a common 16 MiB, 1,024-program-header v1 bound, bounded segments and file-backed executable entry. The earlier proof binary is reproduced byte-identically.
