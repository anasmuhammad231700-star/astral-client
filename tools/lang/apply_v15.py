#!/usr/bin/env python3
"""Adds/updates the v1.5 strings (tools/lang/v15_keys.json, EN + IT) in the 1.21.11 reference files, then run langsync.py."""
import json,os,collections
R=os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
K=json.load(open(os.path.join(R,'tools/lang/v15_keys.json'),encoding='utf-8'))
for lang,fn in (('en','en_us.json'),('it','it_it.json')):
    p=f"{R}/hud-1.21.11/src/main/resources/assets/astralclient/lang/{fn}"
    d=json.load(open(p,encoding='utf-8'),object_pairs_hook=collections.OrderedDict)
    for k,v in K.items(): d[k]=v[lang]
    with open(p,'w',encoding='utf-8') as f: json.dump(d,f,ensure_ascii=False,indent=2); f.write('\n')
print('applied',len(K))
