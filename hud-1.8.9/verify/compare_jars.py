#!/usr/bin/env python3
"""Structural comparison of two mod jars: file set, resources (byte-equal), and per class:
member names+descriptors and every MC/mixin-target string constant. Usage: compare_jars.py A.jar B.jar"""
import sys, zipfile, subprocess, re
JAVAP = '/workspace/projects/ae56835d-bceb-41a7-bcd9-ff1433e71267/work/tools/jdk21/bin/javap'
def load(jar):
    z = zipfile.ZipFile(jar); names = {n for n in z.namelist() if not n.endswith('/')}
    cls = sorted(n[:-6] for n in names if n.endswith('.class'))
    out = subprocess.run([JAVAP, '-cp', jar, '-p', '-s', '-v'] + cls, capture_output=True, text=True).stdout
    per = {}
    for chunk in out.split('Classfile ')[1:]:
        m = re.search(r'^\S*?(com/astralclient/\S+)\.class', chunk); name = m.group(1)
        mem = set(); last = None
        for l in chunk.split('\n'):
            if re.match(r'^  \S.*[;)]\s*$|^  \S.*\);$', l) or re.match(r'^  [^ ].*;$', l): last = l.strip()
            mm = re.match(r'^    descriptor: (.*)', l)
            if mm and last: mem.add((re.sub(r'\(.*', '', last).split()[-1] if '(' in last else last.split()[-1].rstrip(';'), mm.group(1))); last = None
        utf = set(re.findall(r'= Utf8\s+(.*)', chunk))
        utf = {u for u in utf if re.search(r'class_\d+|method_\d+|field_\d+|net/minecraft|com/mojang|org/lwjgl|^(HEAD|RETURN|TAIL|INVOKE|FIELD|CONSTANT)$|^[a-z]\w*$', u)}
        per[name] = (mem, utf)
    return z, names, per
za, na, pa = load(sys.argv[1]); zb, nb, pb = load(sys.argv[2])
print('only in A:', sorted(na - nb)); print('only in B:', sorted(nb - na))
bad = 0
for n in sorted(na & nb):
    if not n.endswith('.class') and za.read(n) != zb.read(n): print('RESOURCE DIFFERS', n); bad += 1
for c in sorted(set(pa) & set(pb)):
    if pa[c][0] != pb[c][0]: bad += 1; print('MEMBERS DIFFER', c, sorted(pa[c][0] ^ pb[c][0])[:8])
    d = pa[c][1] ^ pb[c][1]
    d = {u for u in d if re.search(r'class_\d+|method_\d+|field_\d+|net/minecraft|com/mojang|org/lwjgl', u)}
    if d: bad += 1; print('MC/MIXIN REFS DIFFER', c, 'A-only', sorted(pa[c][1]-pb[c][1])[:6], 'B-only', sorted(pb[c][1]-pa[c][1])[:6])
print(f'classes compared: {len(set(pa)&set(pb))}, problems: {bad}')
