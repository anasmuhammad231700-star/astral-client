# Astral HUD 0.6.0 (Astral Client v1.5.0)

## Italiano
- Shift destro apre sempre la GUI Astral (anche con OneConfig installato) su 1.8.9, 1.21.11, 26.4.
- ClickGUI 1.8.9 ricostruita dal codice 1.21.11; 26.4 già identica.
- Nuovo menu principale con 5 sfondi (Astral Nebula, Voxel Night, Obsidian, Midnight Gradient, panorama vanilla), parallax, pulsanti in vetro: tutte e 3.
- Nuova lista mod con ricerca e dettagli; il pulsante Configura di Mod Menu apre le impostazioni Astral (1.21.11, 26.4).
- Better Chat: ricerca Ctrl+F, copia, cronologia 100–2000, evidenzia il tuo nome + suono, barra arrotondata: tutte e 3.
- FPS Boost anche su 1.8.9; culling dei block entity su tutte e 3. FPS non misurati.
- perf-mods.json reale da Modrinth.
- Correzioni: su 1.8.9 Shift destro apriva e richiudeva il menu nello stesso tick (ora si apre a fine tick); su 26.4 entrare in un mondo con la finestra attiva andava in crash per i tasti non assegnati (-1 invece di 0), ora corretto e i vecchi -1 salvati vengono convertiti.
- Testato: build, audit mixin (192/185/196, 0 errori), ChatLogTest, Shift destro reale (XTest) in un mondo su 1.8.9, 1.21.11 e 26.4 senza OneConfig. Non testato: Windows reale, Mac reale, server veri.

## English
- Right Shift always opens the Astral GUI (even with OneConfig) on 1.8.9, 1.21.11, 26.4.
- 1.8.9 ClickGUI rebuilt from the 1.21.11 code; 26.4 already identical.
- New main menu with 5 backgrounds, parallax, glass buttons on all 3.
- New mod list; Mod Menu Configure opens Astral settings (1.21.11, 26.4).
- Better Chat: Ctrl+F search, copy, 100–2000 history, name highlight + sound, rounded bar, all 3.
- FPS Boost on 1.8.9 too; block-entity culling on all 3. FPS unmeasured.
- Fixes: on 1.8.9 Right Shift opened and closed the menu in the same tick (now opens at end of tick); on 26.4 entering a world with the window focused crashed because unbound keys used -1 instead of 0; fixed, and saved -1 bindings are migrated.
- Tested: builds, mixin audits, ChatLogTest, real XTest Right Shift in a world on 1.8.9, 1.21.11 and 26.4 without OneConfig. Untested: real Windows, real Mac, real servers.

## SHA256
6d5145c927b24a0f6b0fe28930289c7bc0deada760df87ed7d43e96aefaa5d3a  astral-hud-0.6.0-mc1.21.11.jar
cc51fb4d2a02c60c0c72f841f3397b16179352265402eec4a8e1529261c953e6  astral-hud-0.6.0-mc1.8.9.jar
0308b22f700c84be163b3c5359cf4b631815c6553f1259c44f8862a20ccf67ee  astral-hud-0.6.0-mc26.4.jar
