# Release v1.4.0 — rank badges (27 Dec 2026)

Base: launcher source synced to the shipped v1.3.1 app.asar (commit "Launcher: sync src1 with shipped v1.3.1 app.asar");
mods unchanged since v1.1.0 (identical jar sizes in v1.1.0 and v1.3.1), so `source` = current.

## Feature
* Mods (all 3): `network/AstralBadges.java` (identical plain-Java file in each version): rank -> colour; sources:
  Worker `rank` field in /v1/cosmetics -> ranks.json (GitHub Pages) -> `config/astralclient/ranks-cache.json` -> built-in founder -> USER (white).
  Badge shown only for `AstralNetwork.isAstralUser` (Mojang-verified publish) or the founder account.
  * 1.21.11 / 26.4: icon font glyphs \ue002 (badge.png, tinted via Style colour) and \ue003 (badge_glow.png, founder);
    `NametagModule.decorate` (nametag) + `decorateTab` (PlayerTabOverlayMixin.getNameForDisplay).
  * 1.8.9: tinted texture quad in `NametagModule.drawBadge`; tab list: `tabName` pads 3 spaces in V5PlayerListHudMixin,
    `PlayerListHudMixin.astral$tabBadge` redirects `TextRenderer.drawWithShadow` in `PlayerListHud.render` to draw the badge.
  * Setting: existing `astralLogo` toggle, relabelled "Show Astral badges" / "Mostra badge Astral".
  * Founder: the crown glyph is replaced by the animated accent badge; gold shimmer name kept.
* Launcher: `src/lib/badges.js` (main) + IPC `badges:resolve`; own badge on the account card (+ rank label), friends page badges,
  setting `showBadges`. Verified = own Microsoft account, or friends with a verified presence / worker-confirmed rank.
* Worker: see `worker/DEPLOY_v1.4_badges.md` (NOT deployed: no Cloudflare token).
* Ranks: single config `ranks.json` on branch `main` (GitHub Pages). Source copy: `site/ranks.json`.

## Verification
* Gradle builds: 1.21.11 + 26.4 (JDK 25, Gradle 9.9.4), 1.8.9 (JDK 21, Gradle 9.4.0) — BUILD SUCCESSFUL.
* Mixin audits: 1.21.11 checks=170 errors=0 warnings=0; 26.4 checks=162 errors=0 warnings=0; 1.8.9 ok=188 (was 186) FAIL=0.
* `tools/test/AstralBadgesTest.java`, `worker/test/badges.test.mjs`, `src1/test/badges.test.js` pass.
* Launcher rendered in headless Chromium with mocked IPC (friends page, account card, settings toggle).
* NOT tested in a real game or on real Windows (same as every previous release).

## Assets (sha256)
```
7f2ef1faf3bad4690d0ff8da3f71958171981ca20c39fb86f68860de7128b9b1  AstralClient-Setup-1.4.0.exe
c88480e5fbcc902146d2592716d98fb51601f7785ea72adec473964c72defb06  AstralClient-Windows-1.4.0.zip
8a21cf9d5929e2fb07bca95aefd9661505d7dd9d9ae05944342e3e24acadbb5e  app.asar
e92130cc3e45969ca7f8eeff40f328e944b57c60aafc13debc42f5e2ef049965  astral-hud-0.5.0-mc1.21.11.jar
33eac6e4f79681eaae34ac9cf215cb5910de189a6460258c0d236be383fa3eb9  astral-hud-0.5.0-mc1.8.9.jar
f819bf4cc8010103f9d3c69a11b5c2bd0bf64aeb081d0d92ee70d446eb25b99d  astral-hud-0.5.0-mc26.4.jar
fa356524c74528c7940b59381c185e05c711f77e5176831a2a82b6888fe66fd7  update.json
```
AstralClient-Setup.exe = AstralClient-Setup-1.4.0.exe, AstralClient-Windows.zip = AstralClient-Windows-1.4.0.zip.
Electron runtime `app/` taken from AstralClient-Windows-1.1.0.zip (Electron 33.4.11, unchanged).

## Release notes
## 🇮🇹 Astral Client 1.4.0 — Badge di grado

Il logo Astral accanto al nome ora ha il colore del grado del giocatore, come nei client premium.

- **In gioco** (1.8.9, 1.21.11, 26.4): badge accanto al nametag e nella lista giocatori (Tab) per chi usa Astral Client con un account Microsoft verificato.
- **Colori:** Utente bianco · Staff rosso · Founder accento #7C8CFF animato con alone · Astral+ oro · Creator rosa · Beta tester ciano.
- **Launcher:** il tuo badge nella scheda account, e i badge degli amici nella pagina Amici.
- **Impostazioni:** "Mostra badge Astral" nel launcher (Impostazioni) e in gioco (modulo NameTags).
- Funziona anche senza connessione al servizio: gradi in cache, altrimenti badge bianco.

## 🇬🇧 Astral Client 1.4.0 — Rank badges

The Astral logo next to player names now shows each player's rank colour, like premium clients.

- **In game** (1.8.9, 1.21.11, 26.4): badge next to the nametag and in the tab list for Astral Client players with a verified Microsoft account.
- **Colours:** User white · Staff red · Founder accent #7C8CFF, animated with a soft glow · Astral+ gold · Creator pink · Beta tester cyan.
- **Launcher:** your own badge on the account card, and your friends' badges on the Friends page.
- **Settings:** "Show Astral badges" in the launcher (Settings) and in game (NameTags module).
- Works even when the rank service is unreachable: cached ranks, otherwise a white badge.

Il launcher si aggiorna da solo: premi Riavvia quando compare l'avviso. / The launcher updates itself: press Restart when prompted.
