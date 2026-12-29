# Module drop zone

This directory is the landing area for future Plasma ecosystem modules.

Expected siblings, not yet vendored here:

- `bloodtype/`
- `dna/`
- `rna/`
- `lung/` (final product name still unknown)

Each module should ship a `PlasmaModule` implementation and register it with `PlasmaModuleRegistry`. See [docs/MODULES.md](../docs/MODULES.md).

## Host research modules

- [plasma-ai/](plasma-ai/README.md): local-first coding assistant and Lean verification experiments. Not an Android PlasmaModule yet; no auto-loading from pages.
