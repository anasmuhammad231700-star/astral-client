# Astral HUD layout share code (format 1) — same on 1.8.9 / 1.21.11 / 26.4

Code = `ASTRAL1:` + Base64 (standard alphabet, with padding) of the GZIP of the UTF-8 JSON below.
Importers strip all whitespace first and also accept the URL-safe alphabet.

```json
{"v":1,"mc":"1.21.11","mods":{
  "fps":{"on":true,"s":{"anchorX":0.0,"anchorY":0.0,"x":2.0,"y":2.0,"scale":1.0,
                        "color":"#FFFFFFFF","background":true,"bgOpacity":55.0,"shadow":true}},
  "...":{}
}}
```
- `mods` key = module id, `on` = enabled, `s` = settings by setting id (HUD position = the hidden
  `anchorX/anchorY/x/y` settings + `scale`).
- Values: BoolSetting -> JSON boolean; NumberSetting -> JSON number; ColorSetting -> "#AARRGGBB"
  (importer also accepts "#RRGGBB" and a JSON number); ModeSetting -> mode id string; StringSetting -> string.
- Never exported: KeySetting (key codes differ between LWJGL2 and GLFW/SDL) and StringSettings marked
  secret (Hypixel API key).
- Import rules: prefix must be exactly `ASTRAL1:`; code <= 48000 chars; gunzipped JSON <= 256 KiB,
  strict JSON, nothing after the root object; `v` must equal 1; <= 512 modules, <= 160 settings/module.
  Unknown module/setting ids are ignored, values of the wrong type are skipped, numbers clamped to the
  setting range, strings filtered (no control chars) and cut to maxLength. Everything is validated before
  anything is applied; modules absent from the code are left untouched. Then config is saved.
- Implemented in `com.astralclient.config.ShareCodes` (hud-1.21.11, hud-26.4). Not yet on 1.8.9.
