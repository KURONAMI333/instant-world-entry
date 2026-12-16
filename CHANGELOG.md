# Changelog

All notable changes to Instant World Entry are recorded here.

## 0.1.0

### Added
- The world-loading screen closes once the loading packets have arrived and the minimum wait has passed, instead of waiting for every compiled section, with a timeout release so it never hangs.
- Dimension changes skip the portal or dirt background so the last frame carries over.
- Config file `config/instantworldentry.json` with `enabled`, `skipInitialWorldJoin`, `fastDimensionTransition`, `minSafeWaitMs`, `maxWaitTimeoutMs`, `suppressCloseDelayMs` and `suppressLoadingBackground`.
- NeoForge builds for Minecraft 1.21.1 and 26.3, and a Forge build for 1.20.1. Client side only.
