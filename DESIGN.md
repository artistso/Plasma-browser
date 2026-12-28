---
version: alpha
name: Artistso Plasma Optical
description: Tablet-first spatial browser whose Cells and instruments are optical bubbles.
colors:
  primary: "#8CBCCF"
  background: "#080C12"
  surface: "#121923"
  raised: "#1D2935"
  secondary: "#BE9B6B"
  text: "#E6EDF3"
  muted: "#A5B3C2"
typography:
  display:
    fontFamily: "Orbitron"
  body:
    fontFamily: "Android system sans-serif"
  mono:
    fontFamily: "Share Tech Mono"
rounded:
  cells: "50%"
  pucks: "50%"
  instrument-panel: "72dp"
spacing:
  touch-minimum: "48dp"
components:
  Cell: { }
  GlassOrb: { }
  InstrumentCapsule: { }
  ReadRail: { }
---

# Plasma optical design contract

**North star:** an optical instrument inside a living, dark plasma field. Thin chromatic refraction at the edge, transparent smoked glass, asymmetric specular glints, isolated soft liquid light. No game UI, cartoony rainbow donuts, grid tiles, neon rotating squares, or decorative scanline overlays.

**Audience:** scientifically curious, experienced adult tablet users; especially Galaxy Tab and S-Pen owners. A browser and drawing workspace first. Calm, readable, stable enough to work in for hours.

**Shape:** browser Cells and app-owned control pucks are true circles, including restored legacy workspaces. Old rectangular frames become centered circles, preserving identifiers, URLs and centers. The selected Cell exposes cardinal actions: east focus, west pin, north close, south drag-to-scale; long press connects. Drag any other rim of an unpinned Cell to move. Touch hit tests match the circle, not its rectangular bounding box. New Cells use offset packing rather than square tiles.

**Product exception:** third-party website content remains functional. The focused reader fits an inscribed, softly clipped viewport inside the circular membrane; ordinary sites retain their own forms/layout instead of forcing corners off-screen. Overview previews are circular, not live square cards. Long scrollable panels use rounded elongated instrument capsules. Native security dialogs and browser permissions remain readable and untampered. No disabling controls for visual purity.

**Readable flow:** the native, true circular Cell remains the only new visual membrane. No stacked rounded-card backgrounds or rectangular frames added to website content. A selected document can optionally use conventional narrower article lines and spacing, not force text onto a circular path. Existing site controls, images, handlers and native security UI remain intact. Readable flow is off by default, returns on demand or leaving focus/navigation, and excludes sensitive or unsupported documents. Do not call this a universal circular website conversion.

**Materials:** the default Chrono palette is smoky blue-black. Other themes, including Sunshine/Pumpkin Patch and The Universe/Fiona's Apples, preserve their dedication and Copic drawing colors. Chromatic colors are small edge highlights or active states, not large solid blocks. Shared optical body, edge and loading arc: `ui/liquid/OpticalGlass.kt`; native membrane and field: `ui/liquid/PlasmaLiquidCore.kt`; controls: `ui/components/GlassOrb.kt`. A loading progress arc represents actual page progress (0–100), not decorative motion.

**Failed navigation:** use a native, dark error Cell that retains the failed destination and offers Retry on HTTP(S). Do not replace the address with a synthetic Chromium error URL or treat it as a successful history/synapse event; never permit certificate exceptions. Only main-frame failures replace the Cell, not failed images or scripts. The reserved internal home alias resolves locally.

**Typography:** Android system sans for ordinary UI and legibility; restrained Orbitron only for branding; Share Tech Mono for technical/utility labels. No constantly moving text. Page reading typography does not apply scanlines or force gradient-colored site headings. Keep user-selectable text sizing and font choices active with optional reading aids; Font Cell is compact and opaque enough for legibility. Retain the standard accessible zoom slider until a rotary replacement is physically tested.

**Motion:** direct gesture-driven movement; no incessant rotating outlines, animated text, thick neon or moving grid. Preview thumbnails and onion comparison only when explicitly useful. No claim of physically accurate GPU refraction; gradients approximate the optical material at a low rendering cost.

**Token ownership:** runtime palette and typography remain canonical in `PlasmaPalette.kt` and `Type.kt`; this document mirrors the default token values. Shared optical renderer owns rim thickness, opacity and progress; no per-screen alternative material. Theme swatches retain original MIT/OFL attribution.

**Safety:** preserve 0.6.1-alpha private-mode fail-closed behavior, per-job public URL consent, engine TLS/limits, and no token persistence. Do not trade safety for appearance.

**Acceptance:** screenshot S10+ in overview and focused reading at portrait/landscape and DeX, inspect all Cells for zero rectangular outlines (including after rotation), verify cardinal actions, pin, scroll, keyboard, touch/S-Pen, and private/export warnings; run all unit tests and debug APK assembly. Do not label production-ready until device validation.
