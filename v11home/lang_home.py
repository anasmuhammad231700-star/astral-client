#!/usr/bin/env python3
"""Adds only the v1.1 home keys (lang_home.json) to one mod's en/it files, line by line (reuses lang_v11's editors)."""
import sys, os, json, re
sys.argv = [sys.argv[0], sys.argv[1]]
src = open(os.path.join(os.path.dirname(__file__), '..', 'v11menu', 'lang_v11.py')).read()
# keep the helpers only
helpers = src[src.index('def do_json'):src.index("d = os.path.join")]
exec(helpers)
ex = json.load(open(os.path.join(os.path.dirname(__file__), 'lang_home.json')))
d = os.path.join(sys.argv[1], 'src/main/resources/assets/astralclient/lang')
if os.path.exists(os.path.join(d, 'en_us.json')):
    do_json(os.path.join(d, 'en_us.json'), ex['en']); do_json(os.path.join(d, 'it_it.json'), ex['it'])
else:
    do_lang(os.path.join(d, 'en_US.lang'), ex['en']); do_lang(os.path.join(d, 'it_IT.lang'), ex['it'])
print('ok', d)
