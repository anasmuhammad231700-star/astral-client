#!/usr/bin/env python3
"""Keeps the Astral HUD language files in step across the three versions.
 * 1.21.11 en_us/it_it.json is the reference; keys missing in 26.4 (json) or 1.8.9 (.lang) are appended there.
 * Checks that en and it have identical key sets in every version (standing rule) and exits 1 if not.
Usage: python3 tools/lang/langsync.py [--check]"""
import json,sys,os,collections
R=os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
L={v:f"{R}/hud-{v}/src/main/resources/assets/astralclient/lang" for v in ("1.21.11","26.4","1.8.9")}
def rj(p): return json.load(open(p,encoding='utf-8'),object_pairs_hook=collections.OrderedDict)
def rl(p):
    d=collections.OrderedDict()
    for line in open(p,encoding='utf-8'):
        line=line.rstrip('\n')
        if '=' in line and not line.startswith('#'):
            k,v=line.split('=',1); d[k]=v
    return d
check='--check' in sys.argv
ref={'en':rj(L['1.21.11']+'/en_us.json'),'it':rj(L['1.21.11']+'/it_it.json')}
added=0; bad=False
for lang,fn in (('en','en_us.json'),('it','it_it.json')):
    p=L['26.4']+'/'+fn; d=rj(p); miss=[k for k in ref[lang] if k not in d]
    if miss and not check:
        for k in miss: d[k]=ref[lang][k]
        json.dump(d,open(p,'w',encoding='utf-8'),ensure_ascii=False,indent=2); open(p,'a').write('\n')
    added+=len(miss)
for lang,fn in (('en','en_US.lang'),('it','it_IT.lang')):
    p=L['1.8.9']+'/'+fn; d=rl(p); miss=[k for k in ref[lang] if k not in d]
    if miss and not check:
        with open(p,'a',encoding='utf-8') as f:
            for k in miss: f.write(f"{k}={ref[lang][k].replace(chr(10),' ')}\n")
    added+=len(miss)
# identical key sets per version
for v,(a,b,reader) in {'1.21.11':('en_us.json','it_it.json',rj),'26.4':('en_us.json','it_it.json',rj),'1.8.9':('en_US.lang','it_IT.lang',rl)}.items():
    ka=set(reader(L[v]+'/'+a)); kb=set(reader(L[v]+'/'+b))
    if ka!=kb:
        bad=True; print(v,'EN-only:',sorted(ka-kb)[:20],'IT-only:',sorted(kb-ka)[:20])
print(('missing' if check else 'added'),added,'keys;','key sets OK' if not bad else 'KEY SET MISMATCH')
sys.exit(1 if bad or (check and added) else 0)
