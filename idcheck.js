const fs=require('fs');const js=fs.readFileSync(process.argv[2],'utf8');const html=fs.readFileSync(process.argv[3],'utf8');
const ids=new Set([...html.matchAll(/\bid="([^"]+)"/g)].map(m=>m[1]));
const refs=new Set();
for(const m of js.matchAll(/getElementById\(\s*['"`]([^'"`]+)['"`]/g))refs.add(m[1]);
for(const m of js.matchAll(/\$\$?\(\s*['"`]([^'"`]*)['"`]/g))for(const i of m[1].matchAll(/#([\w-]+)/g))refs.add(i[1]);
for(const m of js.matchAll(/querySelector(?:All)?\(\s*['"`]([^'"`]*)['"`]/g))for(const i of m[1].matchAll(/#([\w-]+)/g))refs.add(i[1]);
const created=new Set([...js.matchAll(/\bid:\s*['"`]([^'"`]+)['"`]/g)].map(m=>m[1]));
const missing=[...refs].filter(r=>!ids.has(r)&&!created.has(r));
console.log(`refs=${refs.size} htmlIds=${ids.size} missing=${missing.length}`, missing);
// compare ids/data-view/data-i18n vs original
const orig=fs.readFileSync(process.argv[4],'utf8');
for(const re of [/\bid="([^"]+)"/g,/data-view="([^"]+)"/g,/data-i18n(?:-placeholder)?="([^"]+)"/g]){const a=[...orig.matchAll(re)].map(m=>m[1]),b=new Set([...html.matchAll(re)].map(m=>m[1]));console.log(re.source,'lost:',a.filter(x=>!b.has(x)));}
process.exit(missing.length?1:0);
