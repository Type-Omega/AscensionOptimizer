# Changelog

## 0.3.0

- **Improved `gtpreviews` (GTCEu, LDLib, EMI):**
  - `FactoryBlockPatternMixin` + `MultiblockIngredients`: skips 3D `BlockPattern` (`TraceabilityPredicate[][][]`) allocation during EMI reload by reading unique predicates directly from `symbolMap` and aborting `build()` via `CaptureDoneException` (so memoized pattern suppliers never cache `null`).
  - `GTEmiRecipeMixin` + `ModularEmiRecipeMixin` + `GTRecipeIngredients`: defers `GTRecipeWidget` construction for all GTCEu recipes until EMI opens the recipe page, extracting size, inputs, outputs, and catalysts directly from `GTRecipe`.
  - Measured on full pack (141 mods, headless `client_bench.py`, 4 GB heap, 5 ON vs 5 OFF): live heap `2,211 MB → 1,703 MB` (`−23.0%`, zero overlap; `2,472 MB → 1,703 MB` vs full EMI reload); GTCEu EMI plugin `100.1 s → 3.73 s` (`−96.3%`), EMI reload `112.4 s → 16.18 s` (`−85.6%`).
- **New feature `gtfluidlookup` (GTCEu):** Skips the full material/tag scan in `ChemicalHelper#getMaterial(Fluid)` when fluid tags are not bound yet, and clears `ItemMaterialData.FLUID_MATERIAL` on `TagsUpdatedEvent` so `/reload` rebuilds it. Measured with `perf_bench.py` (5 interleaved ON/OFF pairs, `-Xms4G -Xmx4G`): server boot median `46.2 s → 44.2 s` (`−4.3%`).
- **Tests:** Added `GtFluidLookupGameTests` and `GtPreviewsGameTests` (`./gradlew runGameTestServer`: `All 5 required tests passed`).

## 0.2.3

- **New feature `gtstreams` (GTCEu):** Replaces `Direction.stream()` in `SteamBoilerMachine#updateAutoOutputSubscription` and `#autoOutput` with a plain loop over a static `Direction[]` array (`500 gtceu:lp_steam_solid_boiler`, 7 interleaved runs, `-Xms4G -Xmx4G`, 1,200 ticks: median MSPT `1.136 ms → 1.052 ms`, `−7.4%`; median worst tick `11.635 ms → 8.720 ms`, `4/7` ON runs below OFF median).
- **Excluded targets (measured, no MSPT gain):** `MetaMachine#getItemHandlerCap` / `#getFluidHandlerCap` (`reference:4242`, 3 runs: median MSPT `67.175 ms → 69.336 ms`) and `TraceabilityPredicate#test` (`128 gtceu:distillation_tower`, 3 runs: median MSPT `4.306 ms → 5.097 ms`).
- **Tests:** Added `GtStreamsGameTests` with dev-only `modRuntimeOnly` GTCEu/LDLib dependencies (`./gradlew runGameTestServer`: `All 2 required tests passed`).
