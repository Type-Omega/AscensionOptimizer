<p align="center">
  <img src="docs/assets/logo.png" width="420" alt="Ascension Optimizer logo" />
</p>

# Ascension Optimizer

**English** · [Português](README.pt-BR.md) · [中文](README.zh-CN.md)

Measured performance fixes for large modpacks, made for [Type Omega](https://github.com/Type-Omega) but usable in any Forge 1.20.1 pack (it needs no other mod).

Every optimization is a separate feature that can be turned off in `config/ascopt-mixins.properties`; a feature whose target mod is missing is skipped. A feature is only added with numbers from before and after, measured with the modpack's `tools/perf_bench.py` (dedicated server, full pack, median of 3 boots).

## Features

| Feature | What it does | Measured gain (Type Omega, 129 mods) |
| --- | --- | --- |
| `gtcovers` (needs GTCEu) | GTCEu's `getCovers()` builds a stream and a list on every call, and machines and addons call it every tick; a plain loop replaces it | 2,000 working LV Electric Furnaces with GTNA 0.6.0: 3.93 ms per tick instead of 8.37 (−53 %) |
| `gtstreams` (needs GTCEu) | `SteamBoilerMachine` builds a `Direction.stream()` pipeline on subscription updates and every 5 ticks in `autoOutput()`; a plain loop over a static `Direction[]` replaces it | 500 working LP Steam Solid Boilers (7 interleaved runs, 1,200 ticks, 4 GB heap): 1.052 ms per tick instead of 1.136 (−7.4 %); worst tick 8.720 ms instead of 11.635 |
| `gtpreviews` (client; needs GTCEu, LDLib, EMI) | EMI built every multiblock preview and every GTCEu recipe page while reloading, only to read their slots; both are now built when a page is opened, and the slots are read straight from the pattern and the recipe with the page's own rules | Type Omega client (141 mods, 4 GB heap, 7 vs 5 runs against 0.2.3): EMI reload 17.2 s instead of 22.7 s (-24 %); world join to EMI ready 15.2 s instead of 20.7 s (-27 %) |
| `gtfluidlookup` (needs GTCEu) | `ChemicalHelper#getMaterial(Fluid)` scanned every material on each call while no fluid tag existed, to return nothing; it now returns at once | Dedicated server (5 interleaved pairs, 4 GB heap): boot 44.2 s instead of 46.2 s (-4 %) |
| `spawnchunks` | The always-loaded spawn area shrinks from 21×21 = 441 chunks to 5×5 = 25 (`spawnChunkRadius` in `config/ascopt-common.toml`, 2–11; vanilla is 11) | Server ready in 31 s instead of 47 s (−34 %); world preparation 5.9 s instead of 21.0 s (−72 %); live heap after a full GC 625 MB instead of 887 MB (−30 %) |

Spawn chunks stay loaded around the spawn point all the time, so a smaller square also means fewer chunks ticking forever. Farms that relied on the vanilla spawn chunks need a chunk loader instead.

## Building

```sh
./gradlew build
```

## License

[LGPL-3.0](LICENSE.MD). Written from scratch.
