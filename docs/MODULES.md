# Plasma modules

Plasma Browser is the first foundation repository in a modular biological-architecture ecosystem. The Android browser core stays small. Future repositories plug in through Kotlin interfaces instead of rewriting Cells, WebView, or the engine bridge. The UI names every tab a Cell; the module seam types remain `TabHost` and `TabSnapshot`.

## Registry

`PlasmaModuleRegistry` is the only registration surface. A module implements `PlasmaModule` and receives:

- `TabHost` — open, close, select, and list Cells (API names stay tab-based)
- `PageHost` — current page context, JavaScript evaluation, navigation
- `NetworkHost` — observe main-frame navigations
- `AutomationHost` — run named automation requests

Built-in modules (`plasma.bookmarks`, `plasma.history`, `plasma.downloads`, `plasma.engine`) register at startup.

## Reserved seams

| Id | Future repo | Intended role |
| --- | --- | --- |
| `bloodtype` | `bloodtype` | Identity, session typing, and profile boundaries across Cells |
| `dna` | `DNA` | Durable page memory, workspace time-capsules, bookmark graph, long-lived extract archives |
| `rna` | `RNA` | Transient page signals, live extract streams along synapse connectors, short-lived workers |
| `lung` | `lung` (name still open) | Reserved until that repository chooses its public name |

Placeholder modules currently occupy these ids so the settings screen and tests can prove the seams exist. Replace a placeholder by calling `registry.register(...)` with a real implementation that uses the same id.

## Rules for future repos

1. Depend on the module interfaces, not on `BrowserViewModel` or `PlasmaWebView`.
2. Keep private-tab data out of durable stores unless the user opts in.
3. Talk to the headless engine through `PlasmaEngineClient` or the documented HTTP routes, not by scraping WebView internals.
4. Do not rename reserved seam ids. The lung repo may change its product name later; the seam id stays `lung` until a coordinated migration.
