# Instant World Entry

Client-only mod for NeoForge 1.21.1, NeoForge 26.3 and Forge 1.20.1.

## What it does

The "Downloading terrain" screen stays up until the chunks around the player are ready. This mod closes that screen as soon as the loading packets have arrived and the minimum wait has passed, instead of waiting for every compiled section, and releases on a timeout so the screen never hangs. On dimension changes it also skips the portal/dirt background, so the previous frame carries over.

Safety comes first: the screen is never closed before the player and the level exist. First world entry keeps the vanilla wait by default (`skipInitialWorldJoin` in `config/instantworldentry.json` can turn the fast path on for first entry too). Disconnecting clears all recorded readiness, so a reconnect starts from a clean state.

## Requirements

| Minecraft | Loader |
|---|---|
| 1.21.1 | NeoForge 21.1 or newer |
| 1.20.1 | Forge 47 or newer |
| 26.3 | NeoForge 26.3 or newer |

Client only: servers do not need this mod.

## Configuration

`config/instantworldentry.json` is created with defaults on first run. A broken file is moved to `instantworldentry.json.bak` and replaced with defaults.

- `enabled` (default `true`)
- `skipInitialWorldJoin` (default `false`): fast path also on first entry
- `fastDimensionTransition` (default `true`): fast path on dimension changes
- `minSafeWaitMs` (default `0`, range `0..1500`)
- `maxWaitTimeoutMs` (default `1500`, range `250..10000`)
- `suppressCloseDelayMs` (default `true`, 26.3 only): drops the fixed 500 ms close delay
- `suppressLoadingBackground` (default `true`): skip the loading background on dimension changes

## Reporting a problem

Use the comment section on the CurseForge project page, or send a message to [@kuronami333](https://x.com/kuronami333) on X. Please include the mod list and the log.

## License

[All Rights Reserved](LICENSE) — modpack inclusion welcome, no credit required.

## Credits

- Author: KURONAMI333
