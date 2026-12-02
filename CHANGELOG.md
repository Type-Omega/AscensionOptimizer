# Changelog

## 0.2.3

- **New feature `gtstreams` (GTCEu):** Replaces `Direction.stream()` in `SteamBoilerMachine#updateAutoOutputSubscription` and `#autoOutput` with a plain loop over a static `Direction[]` array (`500 gtceu:lp_steam_solid_boiler`, 7 interleaved runs, `-Xms4G -Xmx4G`, 1,200 ticks: median MSPT `1.136 ms → 1.052 ms`, `−7.4%`; median worst tick `11.635 ms → 8.720 ms`, `4/7` ON runs below OFF median).
- **Excluded targets (measured, no MSPT gain):** `MetaMachine#getItemHandlerCap` / `#getFluidHandlerCap` (`reference:4242`, 3 runs: median MSPT `67.175 ms → 69.336 ms`) and `TraceabilityPredicate#test` (`128 gtceu:distillation_tower`, 3 runs: median MSPT `4.306 ms → 5.097 ms`).
- **Tests:** Added `GtStreamsGameTests` with dev-only `modRuntimeOnly` GTCEu/LDLib dependencies (`./gradlew runGameTestServer`: `All 2 required tests passed`).
