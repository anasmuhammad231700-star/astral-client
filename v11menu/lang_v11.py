#!/usr/bin/env python3
"""Adds/updates the v1.1 menu lang keys in one mod's en/it files with targeted line edits
(no JSON re-dump, so concurrent edits elsewhere in the file are preserved).
usage: lang_v11.py <mod dir>"""
import sys, os, json, re
EN = {
 "astralclient.home.title": "Astral Client",
 "astralclient.home.mods": "Mods",
 "astralclient.home.modsSub": "%s of %s enabled",
 "astralclient.home.cosmetics": "Cosmetics",
 "astralclient.home.cosmeticsSub": "Capes, hats, auras, emotes",
 "astralclient.home.settings": "Settings",
 "astralclient.home.settingsSub": "Menu, HUD, keys, memory",
 "astralclient.home.profile": "Profile",
 "astralclient.home.profileSub": "Profile: %s",
 "astralclient.home.welcome": "Welcome back, %s",
 "astralclient.home.memory": "Memory",
 "astralclient.home.allocatedOf": "%s allocated of %s system RAM",
 "astralclient.home.allocated": "%s allocated",
 "astralclient.home.hint": "Esc to close  ·  1-4 to open",
 "astralclient.settings.system": "System",
 "astralclient.settings.resetClient": "Reset settings",
 "astralclient.settings.resetConfirm": "Click again to reset",
 "astralclient.settings.resetDone": "Client settings reset to defaults",
 "astralclient.setting.menuHub": "Menu key opens the home screen first",
 "astralclient.setting.menuScale": "Menu size",
 "astralclient.mode.scaleNormal": "Normal",
 "astralclient.mode.scaleSmall": "Small",
 "astralclient.mode.scaleLarge": "Large",
 "astralclient.setting.chromaAccent": "Chroma accent",
 "astralclient.setting.chromaSpeed": "Chroma speed",
 "astralclient.setting.hudTextShadow": "HUD text shadow",
 "astralclient.setting.toggleKey": "Toggle key",
 "astralclient.setting.memFormat": "Format",
 "astralclient.mode.memFull": "Used / max",
 "astralclient.mode.memUsed": "Used MB",
 "astralclient.mode.memPercent": "Percent",
 "astralclient.setting.showLabel": "Show label",
 "astralclient.setting.memWarnColor": "Warning colours",
 "astralclient.module.memory.desc": "Java memory used / allocated",
}
IT = {
 "astralclient.home.title": "Astral Client",
 "astralclient.home.mods": "Mod",
 "astralclient.home.modsSub": "%s di %s attive",
 "astralclient.home.cosmetics": "Cosmetici",
 "astralclient.home.cosmeticsSub": "Mantelli, cappelli, aure, emote",
 "astralclient.home.settings": "Impostazioni",
 "astralclient.home.settingsSub": "Menu, HUD, tasti, memoria",
 "astralclient.home.profile": "Profilo",
 "astralclient.home.profileSub": "Profilo: %s",
 "astralclient.home.welcome": "Bentornato, %s",
 "astralclient.home.memory": "Memoria",
 "astralclient.home.allocatedOf": "%s allocati su %s di RAM",
 "astralclient.home.allocated": "%s allocati",
 "astralclient.home.hint": "Esc per chiudere  ·  1-4 per aprire",
 "astralclient.settings.system": "Sistema",
 "astralclient.settings.resetClient": "Ripristina impostazioni",
 "astralclient.settings.resetConfirm": "Clicca di nuovo",
 "astralclient.settings.resetDone": "Impostazioni ripristinate",
 "astralclient.setting.menuHub": "Il tasto menu apre prima la schermata home",
 "astralclient.setting.menuScale": "Dimensione menu",
 "astralclient.mode.scaleNormal": "Normale",
 "astralclient.mode.scaleSmall": "Piccolo",
 "astralclient.mode.scaleLarge": "Grande",
 "astralclient.setting.chromaAccent": "Accento cromatico",
 "astralclient.setting.chromaSpeed": "Velocità cromatica",
 "astralclient.setting.hudTextShadow": "Ombra testo HUD",
 "astralclient.setting.toggleKey": "Tasto attiva/disattiva",
 "astralclient.setting.memFormat": "Formato",
 "astralclient.mode.memFull": "Usata / max",
 "astralclient.mode.memUsed": "MB usati",
 "astralclient.mode.memPercent": "Percentuale",
 "astralclient.setting.showLabel": "Mostra etichetta",
 "astralclient.setting.memWarnColor": "Colori di avviso",
 "astralclient.module.memory.desc": "Memoria Java usata / allocata",
}
EXTRA_EN = {}
EXTRA_IT = {}
if len(sys.argv) > 2:
    ex = json.load(open(sys.argv[2]))
    EXTRA_EN, EXTRA_IT = ex.get("en", {}), ex.get("it", {})

def do_json(path, kv):
    s = open(path, encoding='utf-8').read()
    for k, v in kv.items():
        line = '  ' + json.dumps(k) + ': ' + json.dumps(v, ensure_ascii=False)
        pat = re.compile(r'^\s*' + re.escape(json.dumps(k)) + r'\s*:\s*".*?"(?=,?\s*$)', re.M)
        if pat.search(s):
            s = pat.sub(line.replace('\\', '\\\\'), s, count=1)
        else:
            i = s.rstrip().rfind('}')
            body = s[:i].rstrip()
            s = body + ',\n' + line + '\n}\n'
    json.loads(s)
    open(path, 'w', encoding='utf-8').write(s)

def do_lang(path, kv):
    s = open(path, encoding='utf-8').read()
    for k, v in kv.items():
        pat = re.compile(r'^' + re.escape(k) + r'=.*$', re.M)
        if pat.search(s):
            s = pat.sub((k + '=' + v).replace('\\', '\\\\'), s, count=1)
        else:
            if not s.endswith('\n'): s += '\n'
            s += k + '=' + v + '\n'
    open(path, 'w', encoding='utf-8').write(s)

d = os.path.join(sys.argv[1], 'src/main/resources/assets/astralclient/lang')
en = {**EN, **EXTRA_EN}; it = {**IT, **EXTRA_IT}
if os.path.exists(os.path.join(d, 'en_us.json')):
    do_json(os.path.join(d, 'en_us.json'), en)
    do_json(os.path.join(d, 'it_it.json'), it)
else:
    do_lang(os.path.join(d, 'en_US.lang'), en)
    do_lang(os.path.join(d, 'it_IT.lang'), it)
print('ok', d)
