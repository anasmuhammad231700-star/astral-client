# Astral HUD 0.7.0 (v1.6 mods) - 1.21.11 / 26.4 / 1.8.9

- JVM-flag benchmark (-Dastral.benchmark=<s>): avg FPS, 1%/0.1% low, min, frame times -> astral/benchmarks/*.json; result screen. With -Dastral.benchmark.quit=true (passed by the launcher) the game closes 8 s after saving; default: stays open.
- astral/status.json + session.json for the launcher (Discord presence / friends); "show server" setting.
- Hypixel safe profile: pauses non-allowed modules on Hypixel, toast, restores on leave. Details: HYPIXEL.md.
- Crosshair editor preview + presets, Keystrokes/CPS live preview, Tools card (benchmark, Replay Viewer via ReplayMod when installed; see pvp-mods.json).
- Offline sessions: menu (Right Shift), modules, HUD, FPS Boost and benchmark never depend on the session type, the player UUID or the Worker. Online upload of your own cosmetics runs only with a verified Microsoft session (JWT access token; launcher flag -Dastral.account=offline forces off). Cosmetics tab shows "Requires a verified Microsoft account" / "Serve un account Microsoft verificato" otherwise.
- 1.8.9: Java 8 port of the v1.6 test driver and menu additions; showServerStatus / hypixelSafe settings.
- Module counts differ per version (see HYPIXEL.md).

Testing: all three versions compiled; mixin audits and ChatLogTest run (see report). NOT tested in game in this round (in-game runs skipped on request).
