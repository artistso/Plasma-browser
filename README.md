# Plasma Browser

Plasma Browser is a tablet-first Android browser plus a rebranded import of the Blood Browser headless engine. It is the first foundation repository in a modular biological-architecture ecosystem that will grow into `bloodtype`, `DNA`, `RNA`, and a future `lung` repository.

The installable deliverable is the Android APK. The engine tree is included so the tablet app can talk to a running `plasma-browser` HTTP/CDP server.

**0.6.3-cytoplasmic-alpha:** native network failure Cells and compact Font Cell layered on the 0.6.2 optical glass design and 0.6.1 security hardening. Ordinary pages still use Android WebView. Private Cells are paused until isolated ephemeral profiles are proven. The separate Blood Browser engine is experimental and unaudited; never use it for logins, secrets or sensitive pages. See [hardening and hardware acceptance](docs/HARDENING.md).

**Plasma IV 0.6.6 candidate:** DNA and RNA now meet in one APK build with the full circular browser. The integrated build contains a host-cross-compiled hello proof, not the on-device compiler. Tools → Forge → Run bundled hello proof is the explicit local device test. See [integration and acceptance](docs/PLASMA_IV.md).

**0.6.6 Readable flow preview:** an explicit, native Settings action adapts semantic article line length and spacing in the selected, focused HTTPS Cell. It does not draw new cards, change controls, or persist across navigation. Sensitive or unsupported documents retain original rendering. See [scope, external review and acceptance](docs/READING_FLOW.md).

**Plasma AI / Lean Plasma 4 (research module):** an explicit approved-source corpus, local-only model client, finite exact ambiguity solver and Lean proof. No user-data ingestion or training. [Module and verification plan](modules/plasma-ai/README.md).

**Plasma IV 0.6.7 integrated native-proof candidate:** adds explicit native WebView renderer-loss recovery and holder disposal, and a built-in local llama.cpp ARM64 JNI substrate for a fixed synthetic proof. No model weights are bundled; no public AI prompt UI or on-device compiler is claimed. See [renderer recovery](docs/RENDERER_RECOVERY.md), [native AI proof and model prerequisites](modules/plasma-ai/native/README.md), and [device acceptance](docs/DEVICE_PROOF.md). Physical Android execution of all three device tests remains unverified.

**Plasma IV Preview 0.6.9 (temporary isolated compiler-version proof):** exact full cross-linked compiler candidate staged under a separate preview069 app ID; explicit --version only, no source compilation claim. [Preview 0.6.9 instructions and receipt](docs/PREVIEW_069.md).

**Side-by-side Plasma IV Preview 0.6.8:** temporary QA package `com.plasmabrowser.app.preview068`; install separately without replacing your normal Plasma. [Safe preview instructions](docs/PREVIEW_068.md). No production signing or migration.

**Plasma IV 0.6.8 Forge AI proof candidate:** no ADB required. Tools → Forge → Plasma IV · AI Proof → Choose exact local model → Run synthetic AI proof. Explicit local SAF pick, exact pinned size and SHA-256, private no-backup atomic install with cancellation/free-space reserve, fixed CPU-only question, actual receipt. No weights or general query UI. Physical device acceptance still pending. [Tablet-only setup](modules/plasma-ai/native/README.md).

**Local model catalog (host research):** [Qwen and DeepSeek-R1-Distill-Qwen-1.5B](modules/plasma-ai/MODEL_CATALOG.md) are independently selectable for offline host inference with pinned model files. The [21-test and CPU comparison run](https://github.com/artistso/Plasma-browser/actions/runs/52443188720) verifies actual generation, not answer quality: both models scored 0/3 on the strict synthetic task suite. The catalog does not provide on-device model selection; Android remains a fixed Qwen proof substrate. Neither model's weights are bundled.

## Repository layout

| Path | Role |
| --- | --- |
| `engine/` | Blood Browser source imported from [context-dot-dev/blood-browser](https://github.com/context-dot-dev/blood-browser), with user-facing branding renamed to Plasma Browser. Blood workspace files (`workspace.blood`, `pkg/`, `.blood` sources) stay intact. Original `LICENSE`, `THIRD-PARTY.md`, and `UNICODE-LICENSE.txt` are preserved. |
| `android/` | Kotlin + Jetpack Compose (Material 3) browser, `applicationId = com.plasmabrowser.app`. |
| `docs/MODULES.md` | Plugin interfaces and reserved seams for `bloodtype`, `DNA`, `RNA`, and `lung`. |
| `modules/` | Drop zone for those future repositories. |

## Android app

- **Targets:** Samsung Galaxy Tab S10+ and Galaxy Tab S12+
- **ABI:** `arm64-v8a`
- **SDK:** `minSdk 29`, `targetSdk 35`, `compileSdk 35`
- **Large screen:** landscape and portrait, split-screen, Samsung DeX (`resizeableActivity = true`)
- **UI:** plasma cytoplasm canvas (`#080C12`) with restrained optical rings, Copic marker themes, and readable system sans with technical display type. Every page is a circular Cell with a biological color ring: cyan web, magenta media/read-aloud, amber Google, emerald Plasma Engine, violet studio. Control pucks are concave frosted glass orbs with subsurface-style depth, thin bubble rims, and specular shine. Every orb, Cell, address bubble, panel, radar, layers control, and timeline starts **unpinned**: drag an orb or an unpinned Cell rim to move it. Pin an orb to lock it; pin state persists. Each orb and tab uses a `2π` quadrant map: the **bottom quadrant scales**, and the other three quadrants run distinct labeled actions. Pinch to zoom and drag empty space to pan. Cells stay circular. Status stays on the canvas; the browser does not raise toaster pop-ups.
- **Layers and timeline:** canvas layers cover cytoplasm, studio ink, synapses, web Cells, annotation, onion skin, and HUD orbs. The timeline orb scrubs a Cell's navigation history. Onion skin shows a translucent snapshot while dragging or comparing.
- **Dock and rotation:** a compact circular dock keeps Back, Address, New Cell, and Tools close. Expand the dock to fan the remaining orbs. Two-finger twist rotates the canvas to any angle; Settings or the dock's Upright action resets it. New and restored Cells use true circular membranes.
- **Readable flow (preview):** Settings → Adapt selected Cell, for narrowly eligible reading pages. Use Return to original page, leave focus, or navigate to restore original rendering. It is separate from circular restyle; no arbitrary page-to-circle conversion.
- **Circular restyle:** optional, off by default. When enabled, eligible page buttons, inputs, cards, avatars, and badges get a gentle pill/circle restyle. Canvas, video, WebGL, iframes, and blocked pages are left alone, and the restyle reverses without a reload.
- **Themes:** Chrono Plasma, Pumpkin Patch, Fiona's Apples, Earth Bugs, Glass Horizon, and Copic Bench. Changing a theme recolors the cytoplasm, puck rings, and the drawing Copic bench.
- **Failed navigation:** network failures in the main frame show a native dark Cell with the failed destination and Retry for HTTP(S); failed loads are not added to successful page history. TLS exceptions are never offered. The internal home alias resolves to the local page.
- **Nerd type:** page text can use restrained reading typography, underlined links and a quiet reading rail without scanlines or square overlays. Toggle it from the Font puck.
- **Studio:** S-Pen draws on the background with Jetpack Ink. Drawing puck colors follow the active Copic theme. Finger pans unless finger-draw is on. Two-finger tap undoes, three-finger tap redoes.
- **Synapses:** connect Cells so opening a child Cell or running an Engine extract can stream Markdown downstream (RNA seam). Workspaces persist locally as a DNA time-capsule.
- **Engine bridge:** a puck panel that connects to a `plasma-browser` HTTP/CDP server (host, port, optional bearer token) and runs Markdown, HTML, structured extract, and full-page screenshot jobs

### Build the APK

JDK 17+ and Android SDK platform 35 are required.

```sh
cd android
./gradlew assembleDebug
./gradlew testDebugUnitTest
```

The debug APK is written to `android/app/build/outputs/apk/debug/app-debug.apk`.

### Sideload on Galaxy Tab S10+ or S12+

1. Copy `plasma-browser-debug.apk` to the tablet.
2. On the tablet, open **Settings → Security and privacy → Install unknown apps** (wording varies by One UI version) and allow the file manager or browser you will use to install the APK.
3. Open the APK and install **Plasma Browser**.
4. Launch it in landscape or portrait. Split-screen and DeX are supported.
5. Pinch to zoom the canvas. Every Cell is a true circle; the focused page has a safe inset reading viewport. Drag glass orbs to place them. Drag the bottom quadrant of an orb or Cell to scale. Pin an orb when you want it locked. Use Back, Reload, Address, Overview, Studio, Tools, Layers, Timeline, Restyle, and Desktop orbs for browser actions.
6. Optional keyboard shortcuts with a DeX or folio keyboard: `Ctrl+T` new Cell, `Ctrl+W` dissolve Cell, `Ctrl+L` address, `Ctrl+R` reload.
7. GitHub Actions builds the debug APK on every push to `main`. Open the **Android APK** workflow run and download the `plasma-browser-debug` artifact.

The debug build is signed with the Android debug keystore. It is meant for sideloading and development, not Play Store distribution.

## Plasma Engine backend

The imported engine is a headless browser written in Blood. Building it from source needs about 20 GB of memory and is optional for the APK. When you do run it:

```sh
cd engine
./install.sh build
plasma-browser serve
```

HTTP API default: `http://127.0.0.1:9222`. CDP: `plasma-browser serve --cdp`. The source build uses the imported Plasma engine; the default binary installer fetches checksum-verified **upstream Blood Browser** release assets and installs the local `plasma-browser` alias, not an Artistso-built release.

On the tablet:

1. Run the engine on a computer the tablet can reach, or on the tablet itself if you later ship an on-device build.
2. Remote engines must be exposed through an HTTPS endpoint with a valid system-trusted certificate and optional bearer token. Never expose the raw HTTP/CDP port to the internet. Cleartext is only allowed at literal `127.0.0.1` without a token for local lab tests.
3. Open the tools puck, then **Engine**.
4. Enter host, port, HTTPS setting and optional session-only bearer token, then **Save and test connection**. Tokens are not persisted.
5. Select **Markdown**, **HTML**, **Extract**, or **Screenshot**, review the exact public HTTPS URL and engine endpoint, and explicitly confirm the job. The live WebView DOM and cookies are not exported. Successful extracts spawn a connected emerald Engine Cell. Synapses remain visual links; automatic downstream remote extraction is disabled.

Example HTTP call:

```sh
curl http://127.0.0.1:9222/v1/markdown \
  -H 'Content-Type: application/json' \
  -d '{"url":"https://example.com"}'
```

## Roadmap

1. **Plasma Browser** (this repo) — tablet browser shell, engine import, module registry.
2. **bloodtype** — identity and session typing across Cells and engine jobs.
3. **DNA** — durable page memory and extract archives.
4. **RNA** — transient page signals and live extract streams.
5. **lung** — reserved. The product name is still unknown; the module seam id is already `lung`.

## Attribution

The `engine/` tree is derived from Blood Browser by Context.dev and Blood Browser contributors, MIT licensed. See `engine/LICENSE`, `engine/THIRD-PARTY.md`, and `engine/UNICODE-LICENSE.txt`.

Plasma Browser is dedicated to two kitty cats: the sonshine, Pumpkin Patch, and the universe, Fiona's Apples. It also credits Kit Langton and Anomaly for the Blood language, Yahia Bakour and Context.dev for Blood Browser, the bugs called Earth, Arena AI, Grok Bot, and GitHub. Studio socials: [github.com/artistso](https://github.com/artistso), [soquarky.com](https://www.soquarky.com), and [x.com/soquarky](https://x.com/soquarky).

Orbitron and Share Tech Mono are bundled under the SIL Open Font License. See `android/app/src/main/assets/fonts/OFL.txt`.
