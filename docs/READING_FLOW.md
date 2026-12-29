# Readable flow alpha — 28 December 2026

This is an explicitly limited first native integration in Plasma IV, derived from Arena's offline Circular Adaptive Reading Mode proposal. The external proposal reported 103 checks in synthetic Chromium. Its JavaScript parsed locally, but that entire harness was not independently rerun on the Dot cloud machine: the Chromium wrapper was present and the browser executable absent. The external count is not an Android or real-site result.

## Review and decisions

| Proposal | Decision |
| --- | --- |
| Mark semantic articles in place without moving originals | Keep, narrower eligible set and 64-node cap. |
| Intentional entry and reversible changes | Keep through native Settings; per selected focused document only. |
| Global session switch, reapply on every tab/page | Reject. No persistence, no global applyLook hook, no auto-apply. |
| Stacked rounded rectangular glass cards | Reject. The native Cell is circular. Readable flow adds only conventional line-length, margin and paragraph/heading spacing; no new card/background/outline. |
| Injected fixed control bar and keyboard handlers | Reject. Native Return remains available; original site shortcuts are not intercepted. |
| Initial sensitive check, child-list observer without rechecking | Replace. Conservative URL gate, DOM guards at entry and during active rendering, CSS guard, immediate observer cleanup, pagehide/history cleanup. |
| Fixed IDs, clearing arbitrary existing DOM markers | Replace with random per-entry IDs and exact ownership cleanup. |
| No bridge or network in asset | Keep. Native receives only a constant applied/blocked result, not text or form values. |

## User-visible controls

Open a normal HTTPS document in a focused Cell. Settings → **Adapt selected Cell** attempts the preview. **Return to original page** requests cleanup. Switching Cells, entering overview or studio, changing document, or showing fullscreen video disables the preview. Browser-reported main-frame errors remain the 0.6.3 native failed Cell, not a synthetic Web page.

This is a reading-flow experiment, not an extractor, third-party renderer, login helper, or universal page-to-circle conversion. Existing pages may still contain their own square cards and may override optional CSS. Reading rows stay conventional; the native circular Cell fits a readable inset viewport inside its membrane. No new UI panel borders are drawn in the page.

## Safety and boundaries

- Native gate: HTTPS, no credentials in URL, known authentication/payment/account/challenge URL patterns excluded, loaded focused non-private Cell only. Internal and generated Plasma pages excluded.
- Document gate: ordinary forms, non-search inputs, payment/password/verification autocomplete, editable regions, modal/application roles, all frames/object/embed and opt-out markers block. A narrowly permitted role=search form with type=search fields and no auth/post action is allowed. This intentionally excludes many real feeds and interactive sites.
- CSS :has dynamically stops adaptation when sensitive markup appears. A bounded MutationObserver re-checks the DOM, restores original page state and marks subsequently inserted ordinary articles only while the preview remains active. A small URL poll also notices SPA pushState without patching page JS. Older browser engines without :has or pages blocking inline styles are refused. Native focus/navigation events also clear the instance.
- The browser's existing WebView is the rendering environment. These conservative checks are **not** a security boundary against malicious scripts or arbitrary/custom/shadow-DOM authentication designs. Never rely on the preview as a confidentiality or privacy feature. It has no new bridge, storage, network action, DOM/text export, or input-value reads.
- Existing circular restyle is separate and unchanged. Private Cells remain paused, and RNA proof, engine authorization/hardening and MIT notices are unchanged.

## Evidence and acceptance

The exact two bundled JavaScript assets are used by the dedicated offline Chromium CI regression job. Android unit tests cover the native URL gate, constant result check and script construction; integrated IV CI retains DNA/RNA proof and APK verification. See the actual run rather than treating the external 103-test count as our own.

Physical-device acceptance still required: on Galaxy Tab S10+, normal article entry/return, orientation and DeX, links/selection/accessibility/scrolling, focus changes and back/forward, navigation to auth form, dynamically inserted password/dialog, no new page card/background, no private-cell or engine regression. No real website, native WebView behavior or user preference has been independently validated by browser fixtures alone.

Attribution: adapted design and guard ideas from Arena's synthetic proposal. Upstream Plasma Browser and Context.dev/Blood Browser MIT notices remain in the repository.
