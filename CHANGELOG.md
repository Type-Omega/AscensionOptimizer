# Changelog

## [Unreleased]

### Added
- GameTest `recipe_db_matches_plain_scan`: GTCEu RecipeDB must return the same recipe set as a plain scan for real LV–HV recipes (exact, permuted and one-input-missing inputs, plus empty input). This is the parity gate for any future recipe lookup work.

## 0.4.0

- **Package renamed** from `com.gtinfinityascension.ascopt` to `com.typeomega.ascopt`, and the Maven group to `com.typeomega`. The mod id (`ascopt`), its config file and every feature are unchanged; only code that referenced the old package needs updating.

## 0.3.3

- **New feature `ldlsync` (LDLib, server).** LDLib marks each synced field clean after every sync with `BitSet.set(i, false)`, which rescans the BitSet even when the bit is already clear; that was 4 % of the server thread on the reference factory (JFR). A bit is now cleared only when it is set; the BitSet and `onSyncChanged` calls are unchanged.
- **Tests:** `LdlSyncGameTests` checks 100,000 random set/clear steps against `BitSet.set`; `runGameTestServer`: all 17 required tests passed.

## 0.3.2

- **New feature `ldlmeta` (LDLib, client).** LDLib's connected models built a new `textures/<path>.png` `ResourceLocation` for every quad of every GTCEu machine they re-baked, only to look up a metadata map keyed by it; each one also went through `ResourceLocation`'s path check. A sprite's name never changes and that map only changes through `LDLMetadataSection.clearCache()`, so the answer is now kept on the sprite and dropped when `clearCache()` runs. `getMetadata(TextureAtlasSprite)`, `isEmissive` and `getConnection` are overwritten (a cancellable inject would allocate a `CallbackInfoReturnable` per call); their results are the same.
- **Measured** on the Type Omega client (Java 21, 4 GB, no shader, reference factory, JFR for 90 s after joining, 3 runs each, median and range): memory allocated under `spriteToAbsolute` 17.1 GB (10.2-18.0) → 0.002 GB (0-0.009); allocation on the chunk-meshing threads per CPU sample of those threads 12.1 MB (11.0-12.7) → 8.2 MB (6.7-9.1), -32 %. FPS was not measured.
- **Tests:** `LdlMetaGameTests` (one lookup per sprite, a new lookup after `clearCache()`, a `null` answer is kept).

## 0.3.1

- **`gtfluidlookup` also skips repeated empty scans.** During GTCEu's recipe generation the fluid registry already has tag names but no material fluid tag, so the 0.3.0 check (no tags at all) did not fire and every `inputFluids()` call scanned all materials for nothing. The result of that scan depends only on the fluid tag names, which only grow; when a scan comes back empty, calls with the same number of names now return `NULL` at once, exactly what the scan would return. Dedicated server (Type Omega, Java 21, Shenandoah, 4 GB, 3 boots each): JFR samples inside the scan 113 of 2,084 before, 0 of 1,960 after; boot 34.8 s vs 33.1 s, within noise; live heap unchanged (607 MB).
- **Tests:** `GtFluidLookupGameTests` gains the memo rule and a check that a scan with bound tags is never memoized; `runGameTestServer`: all 14 required tests passed.

## 0.3.0

- **`gtpreviews` now also defers GTCEu's recipe pages (GTCEu, LDLib, EMI).** EMI used to build the full `GTRecipeWidget` of every GTCEu recipe while reloading, only to read its slots. The page is now built when it is opened; the slots EMI indexes are read straight from the `GTRecipe` with the page's own rules: the boosted chance at the recipe's tier, non-consumed inputs and programmed circuits as catalysts, the research data item of assembly-line recipes, dimension markers, and no more contents than the page has slots (the research slot shows the extra input when there is one). A dump of every EMI recipe (175 categories, 109,930 recipes) is identical with and without the feature, apart from recycling and ore-diagram entries that already differ between two runs without it.
- **Multiblock ingredients skip building the 3D pattern.** While EMI reloads, a multiblock's ingredients are read from the symbols its aisles use instead of a built `BlockPattern`; `build()` is aborted with an exception so memoized pattern suppliers never cache `null`.
- **Measured** on the Type Omega client (141 mods, GPU, 4 GB heap, new world with a fixed seed, 7 runs against 5 of 0.2.3, interleaved): EMI reload 17.2 s instead of 22.7 s (-24 %; ranges 16.5-18.0 s and 21.7-23.7 s); from joining the world to EMI ready 15.2 s instead of 20.7 s (-27 %). Live heap does not change (2,816 MB and 2,811 MB).
- **New feature `gtfluidlookup` (GTCEu):** `ChemicalHelper#getMaterial(Fluid)` returns `NULL` at once while no fluid tag exists, which is what its full material scan returned anyway; `FLUID_MATERIAL` is rebuilt after `/reload`. Dedicated server, 5 interleaved pairs, 4 GB heap: boot 44.2 s instead of 46.2 s (-4 %, one overlap).
- **Tests:** `GtFluidLookupGameTests`, `GtPreviewsGameTests` and `GtRecipeIngredientsGameTests` (chances, catalysts and slot limits); `runGameTestServer`: all 6 required tests passed.

## 0.2.3

- **New feature `gtstreams` (GTCEu):** Replaces `Direction.stream()` in `SteamBoilerMachine#updateAutoOutputSubscription` and `#autoOutput` with a plain loop over a static `Direction[]` array (`500 gtceu:lp_steam_solid_boiler`, 7 interleaved runs, `-Xms4G -Xmx4G`, 1,200 ticks: median MSPT `1.136 ms → 1.052 ms`, `−7.4%`; median worst tick `11.635 ms → 8.720 ms`, `4/7` ON runs below OFF median).
- **Excluded targets (measured, no MSPT gain):** `MetaMachine#getItemHandlerCap` / `#getFluidHandlerCap` (`reference:4242`, 3 runs: median MSPT `67.175 ms → 69.336 ms`) and `TraceabilityPredicate#test` (`128 gtceu:distillation_tower`, 3 runs: median MSPT `4.306 ms → 5.097 ms`).
- **Tests:** Added `GtStreamsGameTests` with dev-only `modRuntimeOnly` GTCEu/LDLib dependencies (`./gradlew runGameTestServer`: `All 2 required tests passed`).
