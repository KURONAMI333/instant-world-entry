The "Downloading terrain" screen stays up until every section around you is compiled, even after you can already move. This mod closes it once the loading packets have arrived and a minimum wait has passed, and releases on a timeout so it never hangs.

- **Fast dimension changes** — on a dimension change the portal or dirt background is skipped too, so the last frame carries over.
- **Safe by default** — the screen is never closed before the player and the level exist.
- **First entry stays vanilla** unless `skipInitialWorldJoin` turns the fast path on there as well.
- **Clean on disconnect** — recorded readiness is cleared when you disconnect, so a reconnect starts fresh.

Settings live in `config/instantworldentry.json`: `enabled`, `skipInitialWorldJoin`, `fastDimensionTransition`, `minSafeWaitMs` (0, range 0–1500), `maxWaitTimeoutMs` (1500, range 250–10000), `suppressCloseDelayMs` (26.3 only) and `suppressLoadingBackground`. A broken file is moved to `instantworldentry.json.bak` and replaced with the defaults.

<p><a href="https://www.patreon.com/KURONAMI333"><img src="https://media.forgecdn.net/attachments/description/1564253/description_0b5d69f3-bf0d-4a38-8894-6883abaa65e9.png" width="250" height="100" alt="Support my mods on Patreon"></a> <a href="https://x.com/kuronami333"><img src="https://media.forgecdn.net/attachments/description/1564253/description_0ed421f9-f6e1-4334-8e1e-fac25c804fe6.png" width="250" height="100" alt="Follow @kuronami333 on X"></a> <a href="https://www.youtube.com/channel/UCoimycJCVZmxNKyX9Vr7Apg"><img src="https://media.forgecdn.net/attachments/description/1564253/description_b953be14-e0c1-4290-b5d3-5ae75107ce90.png" width="250" height="100" alt="Watch KURONAMI on YouTube"></a></p>

<p><img src="https://media.forgecdn.net/attachments/description/1537959/description_582d8b5a-1840-40ee-b403-c361b7f74006.png" alt="Need a custom mod?" width="776" height="95"></p>

<p align="center" style="text-align: center;">Paid commissions for videos, streams and servers. Send me your idea: <a href="mailto:kuronami.mods@gmail.com">kuronami.mods@gmail.com</a></p>

<p><img src="https://media.forgecdn.net/attachments/description/1537959/description_a7712950-22d2-40cb-94f6-b8edc51870b9.png" alt="" width="776" height="56"></p>

All Rights Reserved. Free to include in any modpack, on any platform, monetised or not; no permission or credit needed. Redistributing this mod on its own or a modified copy needs written permission.
Source code: https://github.com/KURONAMI333/instant-world-entry

Bugs and questions: comment on the CurseForge page, or DM [@kuronami333 on X](https://x.com/kuronami333).
