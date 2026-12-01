# Changelog

## 0.2.3

- **New feature `gtstreams` (GTCEu):** Replaces `Direction.stream()` in `SteamBoilerMachine#updateAutoOutputSubscription` and `#autoOutput` with a plain loop over a static `Direction[]` array (`500 gtceu:lp_steam_solid_boiler`: median MSPT `1.311 ms → 1.058 ms`, `−19.3%`; worst tick `13.579 ms → 9.108 ms`).
- **Tests:** Added `GtStreamsGameTests` (registered only when GTCEu is loaded).
