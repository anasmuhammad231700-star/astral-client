// v1.6 Controllo di compatibilità delle mod PRIMA dell'avvio (Fabric 1.21.11 / 26.4, Legacy Fabric 1.8.9 se i jar hanno metadati).
// Legge fabric.mod.json di ogni jar in mods/ (anche i jar annidati in META-INF/jars) e confronta, con le regole di versione
// di Fabric (semver + range), con la versione vera di Minecraft, il Java che il launcher userà e il Fabric Loader:
//   - breaks dichiarati (es. Sodium "breaks" VulkanMod, Resourcify "breaks" VulkanMod)
//   - incompatibilità note non dichiarate nei metadati (elenco curato KNOWN, es. VulkanMod + Cubes Without Borders / Gnetum)
//   - Minecraft sbagliato (es. MacOS Input Fixes 1.17+26.3 su 1.21.11), Java troppo vecchio (es. C2ME natives-math vuole Java 25)
//   - dipendenze mancanti, doppioni, jar danneggiati
// Niente viene tolto da qui: il risultato sono "gruppi" con scelte e una raccomandazione; il launcher chiede all'utente e
// SPOSTA le mod scelte in <istanza>/mods-disabled-conflicts/ (mai cancellate, ripristinabili).
const fs = require('fs');
const path = require('path');

let AdmZip = null;
try { AdmZip = require('adm-zip'); } catch { AdmZip = null; }

const DISABLED_DIR = 'mods-disabled-conflicts';
const MANIFEST = '.astral-disabled.json';
const BUILTIN = new Set(['minecraft', 'java', 'fabricloader', 'fabric-loader', 'mixinextras']);
const PROTECTED = (f) => /^astral-hud-/i.test(f);
// v1.6.3: API ufficiali (jar multi-versione: Fabric sceglie da solo la variante annidata giusta per la versione di Minecraft)
const OFFICIAL_API = (id) => /^(legacy-fabric-api|fabric-api)/i.test(String(id || ''));
// v1.6.3: file che forniscono una dipendenza obbligatoria (fabric.mod.json "depends") di un jar Astral HUD.
// Regola fissa: questi jar non si disattivano, non si spostano e non si propongono mai da disattivare.
// Se sono davvero sbagliati per la versione vengono SOSTITUITI con quelli giusti (astraldeps: Modrinth, poi inclusi).
function astralDepIds(jars) {
  const deps = new Set();
  for (const j of jars || []) {
    if (!j.mod || !PROTECTED(j.file)) continue;
    for (const d of Object.keys(j.mod.depends || {})) { if (BUILTIN.has(d)) continue; deps.add(d); if (d === 'fabric') deps.add('fabric-api'); }
  }
  return deps;
}
function idsOf(mod) { const ids = new Set(); const walk = (m) => { ids.add(m.id); (m.provides || []).forEach((p) => ids.add(p)); (m.nested || []).forEach(walk); }; walk(mod); return ids; }
function requiredSet(jars) {
  const deps = astralDepIds(jars); const out = new Set();
  if (!deps.size) return out;
  for (const j of jars || []) {
    if (!j.mod || PROTECTED(j.file)) continue;
    if ([...idsOf(j.mod)].some((i) => deps.has(i))) out.add(j.file);
  }
  return out;
}
function requiredFiles(modsDir) { try { return requiredSet(scan(modsDir)); } catch { return new Set(); } }

// =============================== versioni (Fabric SemanticVersion + VersionPredicate) ===============================
function parseVer(s) {
  let v = String(s == null ? '' : s).trim();
  const plus = v.indexOf('+'); if (plus >= 0) v = v.slice(0, plus);          // metadati di build: ignorati (come Fabric)
  let pre = null;
  const dash = v.indexOf('-');
  if (dash >= 0) { pre = v.slice(dash + 1).split('.'); v = v.slice(0, dash); }
  const parts = v.split('.');
  const nums = []; let wild = false; let ok = parts.length > 0;
  for (const p of parts) {
    if (p === 'x' || p === 'X' || p === '*') { nums.push(null); wild = true; continue; }
    if (!/^\d+$/.test(p)) { ok = false; break; }
    nums.push(Number(p));
  }
  return { nums, pre, wild, ok, raw: String(s) };
}
function cmpPre(a, b) {
  if (!a && !b) return 0;
  if (!a) return 1; if (!b) return -1;                                          // 1.0 > 1.0-rc.1
  for (let i = 0; i < Math.max(a.length, b.length); i++) {
    const x = a[i], y = b[i];
    if (x === undefined) return -1; if (y === undefined) return 1;
    const nx = /^\d+$/.test(x), ny = /^\d+$/.test(y);
    if (nx && ny) { if (Number(x) !== Number(y)) return Number(x) > Number(y) ? 1 : -1; }
    else if (nx !== ny) return nx ? -1 : 1;
    else if (x !== y) return x > y ? 1 : -1;
  }
  return 0;
}
function cmpVer(a, b) {
  const x = typeof a === 'object' ? a : parseVer(a); const y = typeof b === 'object' ? b : parseVer(b);
  if (!x.ok || !y.ok) return x.raw === y.raw ? 0 : (x.raw > y.raw ? 1 : -1);    // versioni non semver: solo uguaglianza esatta
  for (let i = 0; i < Math.max(x.nums.length, y.nums.length); i++) {
    const p = x.nums[i] ?? 0, q = y.nums[i] ?? 0;
    if (p !== q) return p > q ? 1 : -1;
  }
  return cmpPre(x.pre, y.pre);
}
function onePred(pred, ver) {
  const p = String(pred).trim();
  if (!p || p === '*') return true;
  const m = /^(>=|<=|>|<|=|~|\^)?\s*(.+)$/.exec(p);
  const op = m[1] || '=';
  const want = parseVer(m[2]); const have = parseVer(ver);
  if (want.wild) return want.nums.every((n, i) => n === null || (have.nums[i] ?? 0) === n);   // 1.21.x
  if (!want.ok || !have.ok) return op === '=' ? String(m[2]).split('+')[0] === String(ver).split('+')[0] : true;
  const c = cmpVer(have, want);
  switch (op) {
    case '=': return c === 0;
    case '>=': return c >= 0;
    case '<=': return c <= 0;
    case '>': return c > 0;
    case '<': return c < 0;
    case '~': { const hi = { ...want, nums: [want.nums[0] || 0, (want.nums[1] || 0) + 1], pre: null }; return c >= 0 && cmpVer(have, hi) < 0; }
    case '^': { const hi = { ...want, nums: [(want.nums[0] || 0) + 1], pre: null }; return c >= 0 && cmpVer(have, hi) < 0; }
    default: return true;
  }
}
// range Fabric: stringa (predicati separati da spazi = AND) o array (OR). ver null = sconosciuto -> non giudichiamo
function satisfies(ver, range) {
  if (ver === null || ver === undefined) return true;
  if (range === undefined || range === null) return true;
  if (Array.isArray(range)) return range.length === 0 || range.some((r) => satisfies(ver, r));
  return String(range).trim().split(/\s+/).every((p) => onePred(p, ver));
}
// testo leggibile di un range: ">=26.1" -> "26.1 o successiva" lo fa l'interfaccia; qui restituiamo la forma compatta
const rangeText = (r) => (Array.isArray(r) ? r.join(' | ') : String(r));

// =============================== lettura dei jar ===============================
function readFmj(buf) {
  let t = buf.toString('utf8').replace(/^\uFEFF/, '');
  try { return JSON.parse(t); } catch {}
  try { return JSON.parse(t.replace(/[\u0000-\u0008\u000b\u000c\u000e-\u001f]+/g, ' ').replace(/,\s*([}\]])/g, '$1')); } catch { return null; }
}
function modOf(j) {
  const obj = (o) => (o && typeof o === 'object' && !Array.isArray(o) ? o : {});
  return {
    id: String(j.id), name: String(j.name || j.id), version: String(j.version || '0'),
    depends: obj(j.depends), breaks: obj(j.breaks), conflicts: obj(j.conflicts),
    provides: Array.isArray(j.provides) ? j.provides.map(String) : []
  };
}
// fmjTree = { fabric.mod.json, nested: [ { path, fabric.mod.json, nested } ] } (stessa forma delle fixture dei test)
function fromTree(tree, depth = 0) {
  const m = modOf(tree['fabric.mod.json']);
  m.nested = depth < 3 ? (tree.nested || []).filter((n) => n && n['fabric.mod.json'] && n['fabric.mod.json'].id).map((n) => ({ ...fromTree(n, depth + 1), path: n.path || '' })) : [];
  return m;
}
function treeFromZip(zip, depth = 0) {
  const e = zip.getEntry('fabric.mod.json');
  if (!e) return null;
  const j = readFmj(e.getData());
  if (!j || !j.id) return null;
  const nested = [];
  if (depth < 3) {
    for (const n of Array.isArray(j.jars) ? j.jars : []) {
      try {
        const sub = n && n.file && zip.getEntry(n.file);
        if (!sub) continue;
        const t = treeFromZip(new AdmZip(sub.getData()), depth + 1);
        if (t) nested.push({ ...t, path: n.file });
      } catch { /* jar annidato non leggibile: ignorato (Fabric lo salterebbe) */ }
    }
  }
  return { 'fabric.mod.json': j, nested };
}
// Elenco dei jar di una cartella mods: [{ file, mod | null, error? }]
function scan(modsDir) {
  const out = [];
  if (!AdmZip) return out;
  let files = [];
  try { files = fs.readdirSync(modsDir).filter((f) => f.toLowerCase().endsWith('.jar')); } catch { return out; }
  for (const file of files.sort()) {
    try {
      const t = treeFromZip(new AdmZip(path.join(modsDir, file)));
      out.push(t ? { file, mod: fromTree(t) } : { file, mod: null, noMeta: true });
    } catch (e) { out.push({ file, mod: null, error: 'corrupt' }); }
  }
  return out;
}

// =============================== regole note (non dichiarate nei metadati) ===============================
// VulkanMod sostituisce l'intero renderer OpenGL: queste mod agganciano il renderer/la finestra OpenGL e fanno crashare
// il gioco con VulkanMod anche se i loro fabric.mod.json non lo dichiarano (crash reale segnalato su 1.21.11).
const KNOWN = [
  { a: 'vulkanmod', b: 'cwb', note: 'window' },            // Cubes Without Borders: finestra borderless OpenGL
  { a: 'vulkanmod', b: 'gnetum', note: 'gui' },            // Gnetum: GUI renderizzata su framebuffer OpenGL
  { a: 'vulkanmod', b: 'iris', note: 'shaders' },          // Iris: shader OpenGL (VulkanMod non supporta Iris)
  { a: 'vulkanmod', b: 'immediatelyfast', note: 'gl' },
  { a: 'vulkanmod', b: 'moreculling', note: 'gl' },
  { a: 'vulkanmod', b: 'cullleaves', note: 'gl' },
  { a: 'vulkanmod', b: 'entityculling', note: 'gl' },
  { a: 'vulkanmod', b: 'badoptimizations', note: 'gl' },
  { a: 'vulkanmod', b: 'sodium-extra', note: 'sodium' },
  { a: 'vulkanmod', b: 'reeses-sodium-options', note: 'sodium' }
];
// mod che un renderer esclude (usate dal cambio di renderer e dai pacchetti FPS Boost)
const SODIUM_FAMILY = ['sodium', 'iris', 'sodium-extra', 'reeses-sodium-options', 'indium'];

// =============================== analisi ===============================
/**
 * env = { minecraft: '1.21.11', java: 21, fabricloader: '0.18.4' | null, renderer: 'sodium' | 'vulkanmod' | null }
 * jars = risultato di scan() (o costruito dalle fixture)
 * Ritorna { issues: [...], groups: [...], mods: [...] }
 */
function analyze(jars, env = {}) {
  const issues = [];
  const tops = jars.filter((j) => j.mod);
  // fornitori: id -> [{ version, file, top, nested }]
  const providers = new Map();
  const addProv = (id, version, file, nested) => { if (!providers.has(id)) providers.set(id, []); providers.get(id).push({ version, file, nested }); };
  for (const j of tops) {
    const walk = (m, nested) => {
      addProv(m.id, m.version, j.file, nested);
      for (const p of m.provides) addProv(p, m.version, j.file, nested);
      for (const n of m.nested) walk(n, true);
    };
    walk(j.mod, false);
  }
  const has = (id) => providers.has(id) || BUILTIN.has(id) || (id === 'fabric' && providers.has('fabric-api'));
  const provOf = (id) => providers.get(id) || (id === 'fabric' ? providers.get('fabric-api') : null) || [];
  const fileOf = (id) => { const p = provOf(id).find((x) => !x.nested) || provOf(id)[0]; return p ? p.file : null; };
  const nameOf = (file) => { const j = jars.find((x) => x.file === file); return j && j.mod ? j.mod.name : file.replace(/\.jar$/i, ''); };
  const topIdOf = (file) => { const j = jars.find((x) => x.file === file); return j && j.mod ? j.mod.id : null; };
  const req = requiredSet(jars);
  const isReq = (f) => PROTECTED(f) || req.has(f);
  // API richiesta da Astral sbagliata per questa versione: si sostituisce (mai disattivata)
  const replace = (j, why, extra = {}) => issues.push({ type: 'replace', file: j.file, name: j.mod.name, id: j.mod.id, dep: j.mod.id, version: j.mod.version, why, protected: true, ...extra });

  // jar danneggiati
  for (const j of jars) if (j.error === 'corrupt' && !PROTECTED(j.file)) issues.push({ type: 'corrupt', file: j.file, name: j.file });

  // doppioni (stesso id in due jar): resta il più nuovo
  const byId = new Map();
  for (const j of tops) { if (!byId.has(j.mod.id)) byId.set(j.mod.id, []); byId.get(j.mod.id).push(j); }
  for (const [id, list] of byId) {
    if (list.length < 2) continue;
    const sorted = [...list].sort((a, b) => cmpVer(b.mod.version, a.mod.version));
    for (const old of sorted.slice(1)) if (!isReq(old.file) && !isReq(sorted[0].file)) issues.push({ type: 'duplicate', file: old.file, name: old.mod.name, id, version: old.mod.version, keep: sorted[0].file, keepVersion: sorted[0].mod.version });
  }

  // requisiti di ambiente (minecraft / java / fabricloader) su mod e jar annidati
  const envReq = (m, file, nestedPath) => {
    for (const k of ['minecraft', 'java', 'fabricloader']) {
      const r = k === 'fabricloader' ? (m.depends.fabricloader ?? m.depends['fabric-loader']) : m.depends[k];
      if (r === undefined) continue;
      const have = k === 'java' ? (env.java != null ? String(env.java) : null) : env[k];
      if (have == null || satisfies(have, r)) continue;
      return { key: k, range: r, have };
    }
    return null;
  };
  for (const j of tops) {
    if (PROTECTED(j.file)) continue;
    const top = envReq(j.mod, j.file);
    if (top && req.has(j.file)) { replace(j, top.key, { range: rangeText(top.range), have: top.have }); continue; }
    if (top) { issues.push({ type: top.key === 'minecraft' ? 'mc' : top.key === 'java' ? 'java' : 'loader', file: j.file, name: j.mod.name, id: j.mod.id, version: j.mod.version, range: rangeText(top.range), have: top.have }); continue; }
    // annidati: per ogni id Fabric carica la versione più alta. Due candidate con la stessa versione (i metadati di build
    // dopo "+" non contano) sono per Fabric la stessa mod e ne resta una sola: l'ultima dichiarata in "jars"
    // (così su 1.21.11 MacOS Input Fixes carica la variante "1.17+26.3" e il gioco si blocca, come nel crash segnalato).
    const groups = new Map();
    const apiTop = OFFICIAL_API(j.mod.id) || req.has(j.file);
    // per le API: un jar annidato dentro una variante per un'altra versione non viene mai caricato (Fabric non apre il genitore)
    const collect = (m) => { for (const n of m.nested) { if (!groups.has(n.id)) groups.set(n.id, []); groups.get(n.id).push(n); if (!apiTop || !envReq(n, j.file)) collect(n); } };
    collect(j.mod);
    for (const [, cands] of groups) {
      // v1.6.3: API ufficiale multi-versione (es. legacy-fabric-api-base 1.2.2+1.7.10 e 1.2.2+1.8.9): se una variante va
      // bene, Fabric carica quella. Falso positivo della 1.6.2 ("Mod per un'altra versione di Minecraft").
      // I jar annidati sono facoltativi per Fabric: una variante senza versione compatibile non viene caricata e basta
      // (es. keybinding-api-v1-common-versioned esiste solo per 1.3-1.6.4). L'API è sbagliata solo se non c'è NESSUNA
      // variante annidata per questa versione (controllato sotto).
      if (apiTop) continue;
      let chosen = cands[0];
      for (const cnd of cands.slice(1)) if (cmpVer(cnd.version, chosen.version) >= 0) chosen = cnd;
      const f = envReq(chosen, j.file);
      if (!f) continue;
      const alt = cands.find((x) => x !== chosen && !envReq(x, j.file));
      issues.push({ type: f.key === 'minecraft' ? 'mc' : f.key === 'java' ? 'java' : 'loader', file: j.file, name: j.mod.name, id: j.mod.id, version: j.mod.version,
        nested: { id: chosen.id, name: chosen.name, version: chosen.version }, range: rangeText(f.range), have: f.have, shadowed: alt ? alt.version : null });
      break;
    }
    if (apiTop && groups.size && env.minecraft) {
      const all = [...groups.values()].flat();
      if (!all.some((x) => !envReq(x, j.file))) {
        const f = envReq(all[0], j.file);
        if (req.has(j.file)) replace(j, 'nested', { nested: { id: all[0].id, name: all[0].name, version: all[0].version }, range: rangeText(f.range), have: f.have });
        else issues.push({ type: f.key === 'minecraft' ? 'mc' : f.key === 'java' ? 'java' : 'loader', file: j.file, name: j.mod.name, id: j.mod.id, version: j.mod.version,
          nested: { id: all[0].id, name: all[0].name, version: all[0].version }, range: rangeText(f.range), have: f.have, shadowed: null });
      }
    }
  }

  // breaks dichiarati (anche dai jar annidati) + regole note
  const seenPair = new Set();
  const addConflict = (fa, fb, source, note) => {
    if (!fa || !fb || fa === fb) return;
    const key = [fa, fb].sort().join('|');
    if (seenPair.has(key)) return; seenPair.add(key);
    issues.push({ type: 'conflict', a: fa, b: fb, aId: topIdOf(fa), bId: topIdOf(fb), aName: nameOf(fa), bName: nameOf(fb), source, note: note || null });
  };
  for (const j of tops) {
    const walk = (m) => {
      for (const [tid, r] of Object.entries(m.breaks)) {
        for (const p of provOf(tid)) if (p.file !== j.file && satisfies(p.version, r)) addConflict(j.file, p.file, 'declared');
      }
      for (const n of m.nested) walk(n);
    };
    walk(j.mod);
  }
  for (const k of KNOWN) if (has(k.a) && has(k.b)) addConflict(fileOf(k.a), fileOf(k.b), 'known', k.note);

  // dipendenze mancanti o di versione sbagliata
  // v1.6.2: anche per i jar Astral HUD (prima saltati): "requires legacy-fabric-api, which is missing" va trovato prima
  // dell'avvio. Astral non si può disattivare: il launcher installa la dipendenza o mostra l'errore astral_deps_missing.
  for (const j of tops) {
    const check = (m) => {
      for (const [dep, r] of Object.entries(m.depends)) {
        if (BUILTIN.has(dep)) continue;
        const ps = provOf(dep);
        if (!ps.length) return { dep, range: r, missing: true };
        if (!ps.some((p) => satisfies(p.version, r))) return { dep, range: r, missing: false, found: ps[0].version };
      }
      return null;
    };
    const miss = check(j.mod);
    if (miss) issues.push({ type: 'missing', file: j.file, name: j.mod.name, id: j.mod.id, dep: miss.dep, range: rangeText(miss.range), found: miss.found || null, ...(isReq(j.file) ? { protected: true } : {}) });
  }
  return { issues, groups: buildGroups(issues, env, jars), mods: tops.map((j) => ({ file: j.file, id: j.mod.id, name: j.mod.name, version: j.mod.version })) };
}

// =============================== gruppi + scelte consigliate ===============================
const MANAGED_JAVA = [21, 25];   // Java di Mojang che il launcher sa scaricare per le versioni moderne
function javaFix(range, mc) {
  if (!mc || /^1\.(\d+)/.test(mc) && Number(/^1\.(\d+)/.exec(mc)[1]) < 20) return null;   // 1.8.9 e vecchie: niente Java moderno
  return MANAGED_JAVA.find((v) => satisfies(String(v), range)) || null;
}
function buildGroups(issues, env, jars) {
  const groups = [];
  const req = requiredSet(jars || []);
  const conflicts = issues.filter((i) => i.type === 'conflict');
  const renderer = env.renderer === 'vulkanmod' ? 'vulkanmod' : 'sodium';
  // 1) renderer: tutte le coppie con VulkanMod in un solo gruppo
  const vk = conflicts.filter((c) => c.aId === 'vulkanmod' || c.bId === 'vulkanmod');
  if (vk.length) {
    const vkFile = vk[0].aId === 'vulkanmod' ? vk[0].a : vk[0].b;
    const others = [...new Map(vk.map((c) => (c.aId === 'vulkanmod' ? [c.b, { file: c.b, name: c.bName, id: c.bId, source: c.source, note: c.note }] : [c.a, { file: c.a, name: c.aName, id: c.aId, source: c.source, note: c.note }]))).values()];
    const sodium = others.find((o) => o.id === 'sodium');
    const keepVk = { id: 'keep-vulkanmod', key: 'compat.choice.keepVulkan', disable: others.map((o) => o.file), renderer: 'vulkanmod' };
    const keepOthers = { id: 'keep-others', key: sodium ? 'compat.choice.keepSodium' : 'compat.choice.disableVulkan', disable: [vkFile], renderer: 'sodium' };
    if (renderer === 'vulkanmod') { keepVk.recommended = true; }
    else keepOthers.recommended = true;
    groups.push({ id: 'renderer', kind: renderer === 'vulkanmod' ? 'renderer-vulkan' : 'renderer-sodium', hub: { file: vkFile, name: 'VulkanMod' }, items: others, sodium: !!sodium,
      choices: renderer === 'vulkanmod' ? [keepVk, keepOthers] : [keepOthers, keepVk] });
  }
  // 2) altri conflitti: "hub" (una mod contro tante) o coppie
  const rest = conflicts.filter((c) => !vk.includes(c));
  const degree = new Map();
  for (const c of rest) for (const f of [c.a, c.b]) degree.set(f, (degree.get(f) || 0) + 1);
  const used = new Set();
  const dependents = (file) => { const j = jars.find((x) => x.file === file); if (!j || !j.mod) return 0; const id = j.mod.id; return jars.filter((x) => x.mod && x.mod.depends && id in x.mod.depends).length; };
  for (const [hub, d] of [...degree].sort((a, b) => b[1] - a[1])) {
    if (d < 2) break;
    const mine = rest.filter((c) => !used.has(c) && (c.a === hub || c.b === hub));
    if (mine.length < 2) continue;
    mine.forEach((c) => used.add(c));
    const hubName = mine[0].a === hub ? mine[0].aName : mine[0].bName;
    const others = mine.map((c) => (c.a === hub ? { file: c.b, name: c.bName, id: c.bId } : { file: c.a, name: c.aName, id: c.aId }));
    groups.push({ id: `hub:${hub}`, kind: 'hub', hub: { file: hub, name: hubName }, items: others,
      choices: [{ id: 'disable-hub', key: 'compat.choice.disableOne', params: { name: hubName }, disable: [hub], recommended: true },
        { id: 'keep-hub', key: 'compat.choice.keepOne', params: { name: hubName }, disable: others.map((o) => o.file) }] });
  }
  for (const c of rest.filter((x) => !used.has(x))) {
    const keepA = dependents(c.a) >= dependents(c.b);
    groups.push({ id: `pair:${c.a}|${c.b}`, kind: 'pair', items: [{ file: c.a, name: c.aName, id: c.aId }, { file: c.b, name: c.bName, id: c.bId }], source: c.source,
      choices: [{ id: 'keep-a', key: 'compat.choice.keep', params: { name: c.aName }, disable: [c.b], recommended: keepA },
        { id: 'keep-b', key: 'compat.choice.keep', params: { name: c.bName }, disable: [c.a], recommended: !keepA }] });
  }
  // 3) Java troppo vecchio: Java gestito dal launcher se basta, altrimenti disattiva
  const java = issues.filter((i) => i.type === 'java');
  if (java.length) {
    const need = java.map((i) => javaFix(i.range, env.minecraft));
    const major = need.every((n) => n) ? Math.max(...need) : null;
    const choices = [];
    if (major) choices.push({ id: 'use-java', key: 'compat.choice.useJava', params: { v: major }, disable: [], javaMajor: major, recommended: true });
    choices.push({ id: 'disable', key: 'compat.choice.disableAll', disable: java.map((i) => i.file), recommended: !major });
    groups.push({ id: 'java', kind: 'java', items: java.map((i) => ({ file: i.file, name: i.name, id: i.id, nested: i.nested || null, range: i.range, have: i.have })), javaMajor: major, choices });
  }
  // 4) Minecraft sbagliato, Fabric Loader, dipendenze mancanti, doppioni, jar rotti: si disattivano (consigliato)
  for (const [type, kind] of [['mc', 'mc'], ['loader', 'loader'], ['missing', 'missing'], ['duplicate', 'duplicate'], ['corrupt', 'corrupt'], ['crash', 'crash']]) {
    // i jar Astral HUD non si disattivano: una loro dipendenza mancante non diventa un gruppo del dialogo (vedi astralMissing)
    const list = issues.filter((i) => i.type === type && !(type === 'missing' && (i.protected || PROTECTED(i.file))) && !req.has(i.file));
    if (!list.length) continue;
    groups.push({ id: kind, kind, items: list.map((i) => ({ file: i.file, name: i.name, id: i.id || null, nested: i.nested || null, range: i.range || null, have: i.have || null, dep: i.dep || null, found: i.found || null, keep: i.keep || null, version: i.version || null, shadowed: i.shadowed || null })),
      choices: [{ id: 'disable', key: 'compat.choice.disableAll', disable: list.map((i) => i.file), recommended: true }] });
  }
  // v1.6.3: nessuna scelta può disattivare un jar Astral HUD o una sua dipendenza obbligatoria
  const out = [];
  for (const g of groups) {
    const choices = [];
    for (const ch of g.choices) {
      const was = ch.disable.length;
      const disable = ch.disable.filter((f) => !PROTECTED(f) && !req.has(f));
      if (was && !disable.length && !ch.javaMajor && !ch.renderer) continue;   // scelta che servirebbe solo a togliere l'API
      choices.push({ ...ch, disable });
    }
    if (!choices.length) continue;
    if (!choices.some((c) => c.recommended)) choices[0] = { ...choices[0], recommended: true };
    if (Array.isArray(g.items)) { const items = g.items.filter((it) => !it.file || !req.has(it.file) || g.kind === 'renderer-vulkan' || g.kind === 'renderer-sodium' || g.kind === 'pair' || g.kind === 'hub'); g.items = items; }
    out.push({ ...g, choices, protect: [...req] });
  }
  return out;
}

// Piano dalle decisioni { groupId: choiceId } (mancante = consigliata). Ritorna { disable: [files], javaMajor, renderer }
function planFrom(groups, decisions = {}) {
  const disable = new Set(); let javaMajor = null; let renderer = null;
  for (const g of groups) {
    const ch = g.choices.find((c) => c.id === decisions[g.id]) || g.choices.find((c) => c.recommended) || g.choices[0];
    for (const f of ch.disable) disable.add(f);
    if (ch.javaMajor) javaMajor = Math.max(javaMajor || 0, ch.javaMajor);
    if (ch.renderer) renderer = ch.renderer;
  }
  const prot = new Set(groups.flatMap((g) => g.protect || []));
  return { disable: [...disable].filter((f) => !PROTECTED(f) && !prot.has(f)), javaMajor, renderer };
}

// "Risolvi automaticamente": applica le scelte consigliate e ripete l'analisi (le mod che dipendevano da una mod
// disattivata cadono a cascata) finché non resta nessun problema. Tutto in memoria: nessun file viene toccato.
// v1.6.2: dipendenze mancanti dei jar Astral HUD (non risolvibili disattivando): [{ file, dep, found }]
function astralMissing(issues) {
  return (issues || []).filter((i) => (i.type === 'missing' && (i.protected || PROTECTED(i.file))) || i.type === 'replace').map((i) => ({ file: i.file, dep: i.dep, found: i.found || null, ...(i.type === 'replace' ? { replace: true } : {}) }));
}

function autoResolve(jars, env) {
  let cur = jars; let e = { ...env }; const all = new Set(); let javaMajor = null; let renderer = null;
  for (let round = 0; round < 6; round++) {
    const r = analyze(cur, e);
    if (!r.groups.length) break;
    const p = planFrom(r.groups);
    if (!p.disable.length && !p.javaMajor && !p.renderer) break;
    p.disable.forEach((f) => all.add(f));
    if (p.javaMajor) { javaMajor = p.javaMajor; e = { ...e, java: p.javaMajor }; }
    if (p.renderer) { renderer = p.renderer; e = { ...e, renderer: p.renderer }; }
    cur = cur.filter((j) => !all.has(j.file));
    if (!p.disable.length && round > 0) break;
  }
  return { disable: [...all], javaMajor, renderer, remaining: analyze(cur, e).groups };
}

// =============================== spostamento (mai cancellare) ===============================
function readManifest(gameDir) { try { const d = JSON.parse(fs.readFileSync(path.join(gameDir, DISABLED_DIR, MANIFEST), 'utf8')); return Array.isArray(d.items) ? d.items : []; } catch { return []; } }
function writeManifest(gameDir, items) {
  const dir = path.join(gameDir, DISABLED_DIR); fs.mkdirSync(dir, { recursive: true });
  fs.writeFileSync(path.join(dir, MANIFEST), JSON.stringify({ schema: 1, items }, null, 1));
}
const safeName = (f) => typeof f === 'string' && f === path.basename(f) && /\.jar$/i.test(f) && !f.includes('..');
// files = [{ file, reason, name? }] -> sposta da mods/ a mods-disabled-conflicts/
function disableMods(gameDir, files, { mcVersion } = {}) {
  const from = path.join(gameDir, 'mods'); const to = path.join(gameDir, DISABLED_DIR);
  fs.mkdirSync(to, { recursive: true });
  const items = readManifest(gameDir); const moved = [];
  const req = requiredFiles(from);
  for (const it of files) {
    if (!safeName(it.file) || PROTECTED(it.file) || req.has(it.file)) continue;
    const src = path.join(from, it.file);
    if (!fs.existsSync(src)) continue;
    let dest = path.join(to, it.file);
    if (fs.existsSync(dest)) dest = path.join(to, `${Date.now()}-${it.file}`);
    fs.renameSync(src, dest);
    const rec = { file: it.file, stored: path.basename(dest), name: it.name || it.file, reason: it.reason || 'conflict', mcVersion: mcVersion || null, at: Date.now() };
    items.push(rec); moved.push(rec);
  }
  writeManifest(gameDir, items);
  return moved;
}
// Ripristina (sposta di nuovo in mods/). which = nomi file oppure { reason } per un gruppo
function restoreMods(gameDir, which) {
  const items = readManifest(gameDir); const keep = []; const restored = [];
  const match = (it) => (Array.isArray(which) ? which.includes(it.file) || which.includes(it.stored) : which && which.reason ? it.reason === which.reason : false);
  for (const it of items) {
    if (!match(it)) { keep.push(it); continue; }
    const src = path.join(gameDir, DISABLED_DIR, it.stored || it.file); const dest = path.join(gameDir, 'mods', it.file);
    try {
      if (fs.existsSync(src)) { fs.mkdirSync(path.dirname(dest), { recursive: true }); if (!fs.existsSync(dest)) fs.renameSync(src, dest); else fs.unlinkSync(src); }
      restored.push(it);
    } catch { keep.push(it); }
  }
  writeManifest(gameDir, keep);
  return restored;
}
// nomi file da non riscaricare all'avvio (syncMods li salta finché restano disattivati)
function blockedFiles(gameDir) { return new Set(readManifest(gameDir).map((i) => i.file)); }

// =============================== output di Fabric: "Incompatible mods found!" ===============================
// Riconosce l'errore di risoluzione di Fabric Loader (FormattedException) e ne ricava i problemi (id delle mod)
function parseFabricError(text) {
  const s = String(text || '');
  if (!/Incompatible mods found|Some of your mods are incompatible|Mod resolution encountered an incompatible mod set|incompatible mod set!/i.test(s)) return null;
  const out = [];
  const seen = new Set();
  const push = (o) => { const k = JSON.stringify(o); if (!seen.has(k)) { seen.add(k); out.push(o); } };
  let m;
  const reBreak = /Mod '([^']+)' \(([\w.\-]+)\) (\S+) is incompatible with (?:any version|version[^']*?) of mod '([^']+)' \(([\w.\-]+)\)/g;
  while ((m = reBreak.exec(s))) push({ type: 'conflict', aId: m[2], aName: m[1], bId: m[5], bName: m[4] });
  const reEnv = /Mod '([^']+)' \(([\w.\-]+)\) (\S+) requires (.+?) of (minecraft|java|fabricloader|Minecraft|Java|Fabric Loader)\b[^\n]*?(?:present: ([^\s!]+))?!?\s*$/gm;
  while ((m = reEnv.exec(s))) {
    const k = m[5].toLowerCase().replace(' ', '');
    push({ type: k === 'minecraft' ? 'mc' : k === 'java' ? 'java' : 'loader', id: m[2], name: m[1], version: m[3], need: m[4].trim(), have: m[6] || null });
  }
  const reMiss = /Mod '([^']+)' \(([\w.\-]+)\) (\S+) requires (?:any version|version [^,\n]*?) of (?:mod )?(?:'([^']+)' \(([\w.\-]+)\)|([\w.\-]+)),? which is missing/g;
  while ((m = reMiss.exec(s))) push({ type: 'missing', id: m[2], name: m[1], dep: m[5] || m[6], depName: m[4] || m[6] });
  return out;
}
// Mod indicate come colpevoli nel log (Mixin che non si applica, mod che lancia l'eccezione durante l'avvio)
function parseCrashBlame(text) {
  const ids = new Set(); const s = String(text || ''); let m;
  for (const re of [/Mixin apply for mod ([\w.\-]+) failed/g, /mixin\.injection\.throwables\.\w+:[^\n]*?from mod ([\w.\-]+)/g, /Could not execute entrypoint stage '[^']+' due to errors, provided by '([\w.\-]+)'/g]) {
    while ((m = re.exec(s))) ids.add(m[1]);
  }
  return [...ids];
}
// Problemi di Fabric -> stessi gruppi del controllo pre-avvio (servono i jar per sapere quali file sono)
function issuesFromFabric(parsed, jars, env) {
  const fileOfId = (id) => {
    for (const j of jars) {
      if (!j.mod) continue;
      const ids = new Set([j.mod.id, ...j.mod.provides]);
      const walk = (m) => { ids.add(m.id); m.provides.forEach((p) => ids.add(p)); m.nested.forEach(walk); };
      walk(j.mod);
      if (ids.has(id)) return j;
    }
    return null;
  };
  const issues = [];
  for (const p of parsed || []) {
    if (p.type === 'conflict') {
      const a = fileOfId(p.aId); const b = fileOfId(p.bId);
      if (a && b && a.file !== b.file) issues.push({ type: 'conflict', a: a.file, b: b.file, aId: a.mod.id, bId: b.mod.id, aName: a.mod.name, bName: b.mod.name, source: 'fabric' });
    } else {
      const j = fileOfId(p.id);
      if (!j) continue;
      const nested = j.mod.id !== p.id ? { id: p.id, name: p.name, version: p.version } : null;
      if (p.type === 'crash') issues.push({ type: 'crash', file: j.file, name: j.mod.name, id: j.mod.id, nested });
      else if (p.type === 'missing') issues.push({ type: 'missing', file: j.file, name: j.mod.name, id: j.mod.id, dep: p.dep, range: '*' });
      else issues.push({ type: p.type, file: j.file, name: j.mod.name, id: j.mod.id, nested, range: p.need, have: p.have });
    }
  }
  return { issues, groups: buildGroups(issues, env, jars) };
}

// Una mod che si vuole installare (dal browser): conflitti con quelle già presenti, Java richiesto
function checkCandidate(candidateTree, jars, env) {
  const cand = fromTree(candidateTree);
  const fake = { file: `__candidate__:${cand.id}`, mod: cand };
  const r = analyze([...jars.filter((j) => !(j.mod && j.mod.id === cand.id)), fake], env);
  const mine = r.issues.filter((i) => (i.type === 'conflict' && (i.a === fake.file || i.b === fake.file)) || ((i.type === 'java' || i.type === 'mc') && i.file === fake.file));
  return {
    conflicts: mine.filter((i) => i.type === 'conflict').map((i) => (i.a === fake.file ? { file: i.b, name: i.bName, id: i.bId, source: i.source } : { file: i.a, name: i.aName, id: i.aId, source: i.source })),
    java: mine.find((i) => i.type === 'java') || null,
    mc: mine.find((i) => i.type === 'mc') || null
  };
}

module.exports = { requiredSet, requiredFiles, astralDepIds, OFFICIAL_API, MANIFEST, astralMissing, parseVer, cmpVer, satisfies, scan, treeFromZip, fromTree, analyze, buildGroups, planFrom, autoResolve, disableMods, restoreMods, readManifest, blockedFiles,
  parseFabricError, parseCrashBlame, issuesFromFabric, checkCandidate, javaFix, KNOWN, SODIUM_FAMILY, DISABLED_DIR };
