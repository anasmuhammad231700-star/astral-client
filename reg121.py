import json,sys,re
B='/workspace/projects/ae56835d-bceb-41a7-bcd9-ff1433e71267/work/hud-1.21.11/src/main/'
J=B+'java/com/astralclient/'
spec=json.load(open(sys.argv[1]))
mp=J+'module/Modules.java'; s=open(mp).read()
for m in spec.get('modules',[]):
    cls=m['cls']; pkg=m['pkg']; F=m['field']
    if ('public static final %s '%cls) in s: continue
    s=s.replace('import java.util.ArrayList;','import com.astralclient.modules.%s.%s;\nimport java.util.ArrayList;'%(pkg,cls),1)
    s=s.replace('   public static final List<Module> ALL;','   public static final %s %s = new %s();\n   public static final List<Module> ALL;'%(cls,F,cls),1)
    if F not in s.split('List.of(')[1]:
        # append after last list element
        idx=s.index('\n         )\n      );'); s=s[:idx]+',\n            '+F+s[idx:]
open(mp,'w').write(s)
ip=J+'module/ModuleIcons.java'; s=open(ip).read()
for m in spec.get('modules',[]):
    if '{"%s",'%m['id'] in s: continue
    s=s.replace('{"watermark", "✦"},','{"watermark", "✦"},\n         {"%s", "%s"},'%(m['id'],m['emoji']),1)
open(ip,'w').write(s)
for lang,k in (('en_us','en'),('it_it','it')):
    lp=B+'resources/assets/astralclient/lang/%s.json'%lang; d=json.load(open(lp))
    for key,v in spec.get('lang',{}).items(): d[key]=v[k]
    json.dump(d,open(lp,'w'),indent=2,ensure_ascii=False); open(lp,'a').write('\n')
mx=B+'resources/astralclient.mixins.json'; d=json.load(open(mx))
for x in spec.get('mixins',[]):
    if x not in d['client']: d['client'].append(x)
d['client'].sort(); json.dump(d,open(mx,'w'),indent=2); open(mx,'a').write('\n')
print('ok')
