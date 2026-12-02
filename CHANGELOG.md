# Changelog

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
