# Astral Client v1.1 — launcher + branding (Dec 22 2026)

Base: v1.0.1 (src1/package.json version NOT bumped; no release built, nothing pushed).
Backup of everything touched: work/bak/branding-pre-v11/ (old logo/icon assets, installer ico/bmp, main.js, preload.js, settings.js, full src/ UI as src-ui/).

## 1. New logo ("Split Apex")
Original mark: a geometric A whose left leg is sliced off by a gap parallel to the right leg (motion / comet cut), with a four-point star in the counter. Two-tone Astral indigo (#4C59E0→#D4D9FF, accent #7C8CFF), dark app tile with hairline edge + soft top glow. Wordmark: "ASTRAL" Inter 680 + "CLIENT" Inter 420 muted, outlined to paths (no font dependency).
Small sizes (16–32 px) use a dedicated cut: heavier legs, wider split, no star (star would be sub-pixel).

All under work/branding/v1.1/:
- SVG masters: astral-mark.svg, astral-mark-white.svg, astral-mark-black.svg, astral-icon.svg (app tile), astral-icon-mid.svg (48–64 px), astral-icon-small.svg (≤32 px), astral-wordmark.svg, astral-wordmark-white.svg
- png/astral-icon-{16,24,32,48,64,128,256,512,1024}.png (app tile)
- png/astral-mark-{16…1024}.png, png/astral-mark-white-{16…1024}.png (transparent)
- png/astral-wordmark{,-white}-{64,128,256}h.png
- astral.ico (16/24/32/48/64/128/256)
- ingame/astral-ingame-{128,256}.png + ingame/astral-ingame-white-{128,256}.png (transparent, for in-game menus; NOT wired into hud-* mods)
- installer/astral.ico, wizard.bmp (164×314), header.bmp (150×57) + *-preview.png
- preview-board.png (overview of all sizes, light/dark, lockups)
- src/ (generator: build.py, mark.py, font.py, installer_art.py, exe-icon/patch.mjs) — rerun `python3 src/build.py` to regenerate

## 2. Logo swapped into the launcher
- src1/assets/icon.png ← new 512 tile; NEW src1/assets/icon.ico (used for window/taskbar on win32)
- src1/assets/logo.svg ← new mark (sidebar brand, home hero, About, hero watermark all use it)
- src1/assets/logo/* same filenames replaced (astral-logo-*.png/.svg/.ico = tile, astral-mark-* = mark) + added astral-mark-white.svg, astral-wordmark(.svg|-white.svg); splash uses astral-logo-256.png
- installer/astral.ico, installer/wizard.bmp, installer/header.bmp replaced (astral.nsi unchanged, same filenames)
- app/Astral Client.exe: embedded icon group replaced with the new .ico via resedit (pure JS, no wine). Old icon recoverable: `node branding/v1.1/src/exe-icon/patch.mjs <exe> bak/branding-pre-v11/installer/astral.ico <out>` (needs `npm i resedit pe-library`).

## 3. RAM system
- main.js: `memInfo()` (os.totalmem; free = os.freemem, or /proc/meminfo MemAvailable on Linux); new IPC `system:memory`; `system:info` now also returns totalBytes/freeBytes (totalMemGB kept). Window + splash icon → APP_ICON (.ico on Windows). Launch: `-Xmx` = chosen RAM, `-Xms` = half of it capped at 2 GB, both passed in MB (so 0.5 GB steps are valid for Java; MCLC memory.max/min). Launch log gets a line "[Astral] RAM: -Xmx… -Xms… (sistema X GB, libera Y GB)".
- preload.js: `systemMemory`.
- src/lib/settings.js: ramMaxGB rounded to 0.5 GB steps (clamp 1–64 unchanged; existing key reused).
- index.html (Settings › Game): RAM row rebuilt: value, slider 1–16 GB (capped to installed RAM, step 0.5, accent fill), live meter bar (system in use / Astral allocation / overflow hatched red), legend with used/free/total, "Recommended for <version>: N GB" + "Use recommended" button, warning when allocation > 75% of total (red) or > free RAM right now (amber). Polls memory every 2 s only while Settings is open and window visible.
- Recommendation: by total RAM and version (1.8.9 lower): ≤4 GB→2, ≤8→3 (1.8.9: 2), ≤16→4 (3), ≤32→6 (4), more→8 (4); never above half of total.
- Profile editor: RAM slider max aligned (16 GB / installed), hint line with recommendation or 75% warning, updates when version changes.
- i18n it/en: 9 new keys + settings.ramHint reworded (389 keys each, identical sets).

## 4. Polish
- Splash: 64 px logo with scale-in, staggered text/bar rise (reduced-motion off).
- Slider thumb hover/press ring, settings rows/groups subtle hover, brand mark hover lift. All 140–320 ms ease, disabled with prefers-reduced-motion.

## Checks done
- node --check: main.js, preload.js, renderer.js, i18n.js, lib/settings.js, splash inline script — OK
- idcheck.js vs pre-pass index.html: missing=0, no id/data-view/data-i18n lost; only new A.* call is A.systemMemory
- memInfo()/toJavaMem() executed under Node: 1→1024M, 2.5→2560M, 16→16384M; Xms 512M-step values
- asar pack of src1 into /tmp OK (icon.ico + logo files inside)
- Headless Chromium harness (shots/harness/shoot_v11.py, mock.js extended with memory): 0 page errors. Screens: shots/v11/00-splash … 07-ram-8gb-en.png

## NOT tested
- No real Windows run: window/taskbar .ico, patched exe icon in Explorer/taskbar, NSIS installer build with new bmp/ico, desktop shortcut icon (Windows icon cache may show the old icon until refreshed).
- Electron itself not launched (no Linux electron binary here); UI checked only in the Chromium harness with mocked IPC.
- No actual Minecraft launch: -Xmx/-Xms in MB through minecraft-launcher-core verified by code reading only (launcher.js: `-Xmx${memory.max}` / `-Xms${memory.min}`).
- os.freemem() on Windows = available physical memory (expected correct); macOS value under-reports (not handled).
- In-game PNGs not integrated into hud-* mods (out of scope).
