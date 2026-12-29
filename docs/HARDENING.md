# Plasma Browser 0.6.1-alpha hardening candidate

Base: circle-overhaul PR #1, commit `9da77d1d0748212008a2635034871f430c74a2d5`. Review separately; do not merge to main until CI and physical-device acceptance pass.

## Implemented guardrails

- Private Cells are **paused**, not misrepresented as incognito. The durable workspace includes only nonprivate IDs and edges; private source stickies, bookmarks, history, downloads, snapshots and engine exports are blocked in the relevant paths. **Older versions did not mark private Cells in the saved workspace**, so they cannot be reliably distinguished after upgrade. If you used the previous private mode, use Android Settings > Apps > Plasma Browser > Storage > Clear data after saving anything you want to retain; this deletes local history, login sessions and workspaces. Existing devices are not silently wiped.
- Engine export is manual, public HTTPS URL only, with the source and destination shown in a one-time confirmation. No live page HTML, browser cookies, or credentials are included. Fragments and local/literal-IP URLs are rejected/removed. DNS resolution and server-side access policy still require separate isolation; this client check is not a complete SSRF filter.
- Raw remote HTTP and redirects are blocked. Local non-secret lab HTTP is allowed only at 127.0.0.1; tokens require HTTPS and live only in memory. Legacy plaintext tokens are removed on settings load; app backup disabled. Use a valid system-trusted TLS certificate on a remote endpoint.
- Engine requests are serialized; connect/read timeouts and response/deadline limits (512 KiB text, 8 MiB screenshot) apply. Preview image dimensions are capped. No automatic network requests when navigating a Synapse. Thumbnail maximum edge 720 pixels, 8 recent snapshots, 12 newly created live Cells; old larger workspaces remain intact. Actual WebView suspension and process-memory profiling remain future work.
- WebView disallows mixed active content, third-party cookies, content-scheme access and non-user-gesture popup creation. Do not interpret this as an audited browser or true cookie isolation.
- Stroke colors use canonical unsigned 32-bit ARGB; legacy packed sRGB colors decode correctly. Pressure influences rendered width, shape snapping avoids destroying varied pressure, finger-draw-off is filtered. Actual S-Pen, palm rejection and gesture interaction require physical tests.
- Default engine binary installer uses the real Context.dev repo + asset names with upstream checksums, retaining the local alias and all original copyright notices. No modification to the imported Blood compiler/browser source.

## Verification gates

1. `cd android && ./gradlew testDebugUnitTest assembleDebug`
2. S10+ with a fresh test profile: private action is visibly paused, existing public Cells survive app restart, no unexpected remote call on navigation or Synapse.
3. Attempt HTTP LAN endpoint, userinfo/invalid host, redirect, malformed/oversized payload; expect refusal, no bearer transmission over HTTP. Confirm a public URL on an isolated HTTPS engine; inspect server request body for URL-only. Cancel and navigate before confirming; no export.
4. Draw with S-Pen at low/high pressure, lift and restart; color and pressure remain. Finger pans when off, finger draws when on. Verify pinch/rotation/DeX/split-screen.
5. Open/close 12 new Cells; inspect memory. Check crash-free interaction on S10+ and repeat on another supported device where available. Do not claim performance or production privacy until these checks are recorded.

Blood is pre-alpha and its ownership checker and TLS have known gaps: [Anomaly Security Policy](https://github.com/anomalyco/blood/blob/dev/.github/SECURITY.md). [Blood Browser support limitations](https://github.com/context-dot-dev/blood-browser/blob/main/docs/SUPPORT.md). The headless engine remains a separate experiment; Android WebView is the normal page renderer. All MIT and third-party notices retained.
