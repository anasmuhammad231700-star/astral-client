// Blocco Polyfrost / OneConfig / OneClient (v1.5, fix urgente).
// OneConfig (Modrinth AibBIVmj) e le mod Polyfrost si prendono il tasto Right Shift e mostrano l'interfaccia
// OneClient/OneConfig al posto di quella di Astral. Il launcher quindi:
//   1. non le installa mai (pacchetti, browser mod, FPS Boost, dipendenze), su 1.8.9, 1.21.11 e 26.4;
//   2. a ogni avvio sposta i loro jar dalla cartella mods dell'istanza in mods-disabled-polyfrost/ (backup,
//      niente cancellazioni; le mod dell'utente non Polyfrost restano dove sono).
// Riconoscimento: id progetto (OneConfig, progetti dell'organizzazione Polyfrost su Modrinth e mod che
// richiedono OneConfig), organizzazione Modrinth, slug/titolo/autore, URL GitHub Polyfrost, e dentro i jar
// fabric.mod.json (id, autori, dipendenze oneconfig/polyui).
const fs = require('fs');
const path = require('path');

const ONECONFIG_ID = 'AibBIVmj';
const POLYFROST_ORG = 'ej1CryYY';            // organizzazione "polyfrost" su Modrinth
// Elenco verificato sull'API Modrinth il 2026-12-28 (progetti Polyfrost + progetti del catalogo che li richiedono)
const BLOCKED_IDS = new Set([
  '4Hfmgaef', // animations (Polyfrost)
  'sAFPANmp', // behindyou (Polyfrost)
  'PBbfPJZN', // better-screens (requires OneConfig/Polyfrost)
  'GbTwnB48', // bettergamma (requires OneConfig/Polyfrost)
  'CaQ3SZNi', // betternightvision (requires OneConfig/Polyfrost)
  'aMcWnMHI', // chatblock (requires OneConfig/Polyfrost)
  '8pJYUDNi', // chatting (Polyfrost)
  '8LNT47ZH', // chattweaks (Polyfrost)
  'fLNnSWgM', // colorsaturation (Polyfrost)
  'qyu2y7wG', // confirm-disconnect (requires OneConfig/Polyfrost)
  'y0E9vcbS', // confirmresetkeys (requires OneConfig/Polyfrost)
  'nZ3E8WQz', // crashpatch (Polyfrost)
  'obfJASPU', // crosshair (Polyfrost)
  'Eps2maQC', // custom-block-highlight (requires OneConfig/Polyfrost)
  '6zatK8W5', // damagetint (Polyfrost)
  '8sg2XRWF', // droppeditemtweaks (requires OneConfig/Polyfrost)
  '1yIQcc2b', // evergreenhud (Polyfrost)
  'XLpX6IPW', // favorita (requires OneConfig/Polyfrost)
  'NKspqYSQ', // forgecompat (Polyfrost)
  'JyeqOA7R', // fovchanger (requires OneConfig/Polyfrost)
  'S1v2ASLQ', // freelook-oneconfig (requires OneConfig/Polyfrost)
  'SevsTfWN', // glintcolorizer (Polyfrost)
  'Mptc0jo6', // hitbox (Polyfrost)
  'PpCuCnXh', // hybedwars (requires OneConfig/Polyfrost)
  'TdlcEuAc', // hybridge (requires OneConfig/Polyfrost)
  'Kgbfmh7g', // hychatter (requires OneConfig/Polyfrost)
  '4dNGXeZO', // hyinfo (requires OneConfig/Polyfrost)
  'eyD1lgpB', // hylobby (requires OneConfig/Polyfrost)
  'BngtDh26', // itemphysicliteconfig (requires OneConfig/Polyfrost)
  'DAQQfcTq', // legacy-gui-blur (Polyfrost)
  'rCItxJku', // legacydynamicfps (Polyfrost)
  'Ni3Wk7yd', // legacyskinlayers (Polyfrost)
  '61aTg1r5', // legacyskyblock (requires OneConfig/Polyfrost)
  'krmfSula', // legacytooltipscroll (Polyfrost)
  'Hmd9emlf', // legacywaveycapes (Polyfrost)
  'ranjG9Zq', // mountopacity (requires OneConfig/Polyfrost)
  'HeyHGg62', // numerical-enchantments (requires OneConfig/Polyfrost)
  'AibBIVmj', // oneconfig (Polyfrost)
  '61g97TVF', // overflowparticles (Polyfrost)
  'wql2D9Gj', // overlaytweaks (requires OneConfig/Polyfrost)
  'xT45UG5o', // polyblur (Polyfrost)
  'eHe8QhtD', // polycompose (Polyfrost)
  'hbSfT032', // polydium (Polyfrost)
  'HK3p7LMj', // polynametag (Polyfrost)
  'Iw9mZi4a', // polyplus (Polyfrost)
  'i9xRThb3', // polysprint (Polyfrost)
  'm3kNp1iP', // polytime (Polyfrost)
  'r8Cr8YRg', // polyweather (Polyfrost)
  'KRkUREPv', // polyzoom (Polyfrost)
  'Gapz72zt', // redaction (Polyfrost)
  '1je3wJFn', // rendertweaks (requires OneConfig/Polyfrost)
  'UlfKEvQE', // sciophobia (requires OneConfig/Polyfrost)
  'yzNFLSqx', // screencapper (requires OneConfig/Polyfrost)
  '8MEn1Qsz', // scrolltweaks (requires OneConfig/Polyfrost)
  'plzVz20Z', // shaketweaks (requires OneConfig/Polyfrost)
  'N5EQhK31', // smartsearch (Polyfrost)
  'uvlgIwBD', // smooth-skies (requires OneConfig/Polyfrost)
  '7hJZhArg', // soundtweaks (Polyfrost)
  'FpA7WWnj', // tekst (requires OneConfig/Polyfrost)
  'Uwb6VzvA', // tipper (requires OneConfig/Polyfrost)
  'pQFm0mAJ', // tntcountdown (requires OneConfig/Polyfrost)
  'pWXJaKrX', // vanillahud (Polyfrost)
  'SIRG6coC', // vignettetweaks (requires OneConfig/Polyfrost)
]);
// File (sha1) che richiedono OneConfig nel fabric.mod.json anche se i metadati Modrinth non lo dicono
// (verificato aprendo i jar del catalogo il 2026-12-29)
const BLOCKED_FILE_SHA1 = new Set([
  '54784110a28d29189e03514a8558e628800621b3', // BetterHurtCam 1.15.3+mc1.8.9-ornithe: depends oneconfig >=1.1.12
]);
const NAME_RE = /polyfrost|one-?config|one-?client|onelauncher|polyui/i;
const URL_RE = /^https:\/\/(github\.com|objects\.githubusercontent\.com)\/polyfrost\//i;
// id mod in fabric.mod.json che indicano OneConfig/Polyfrost (o una dipendenza obbligatoria da loro)
const MODID_RE = /^(oneconfig|oneconfig-.*|polyui|polyfrost.*|oneclient.*|onelauncher.*)$/i;

// Progetto Modrinth (o voce di catalogo) da bloccare?
function isBlockedProject(p) {
  if (!p) return false;
  const id = p.project_id || p.id || p.project;
  if (id && (id === ONECONFIG_ID || BLOCKED_IDS.has(id))) return true;
  if (p.organization === POLYFROST_ORG) return true;
  for (const v of [p.slug, p.title, p.name, p.author, p.team_name]) if (v && NAME_RE.test(String(v))) return true;
  if (p.url && URL_RE.test(String(p.url))) return true;
  return false;
}
// Una versione Modrinth che richiede OneConfig/Polyfrost
function requiresBlocked(version) {
  return !!(version && (version.dependencies || []).some((d) => d.dependency_type === 'required' && d.project_id && (d.project_id === ONECONFIG_ID || BLOCKED_IDS.has(d.project_id))));
}
// Voce di un file del catalogo pacchetti ({ project, name, path, url })
function isBlockedBundleFile(f) {
  if (!f) return false;
  const name = String(f.path || f.filename || '').split('/').pop();
  return isBlockedProject({ id: f.project, name: f.name, title: f.title, url: f.url }) || NAME_RE.test(name) || BLOCKED_FILE_SHA1.has(String(f.sha1 || ''));
}

// Legge fabric.mod.json da un jar (Fabric / Legacy Fabric / Ornithe usano lo stesso file)
function readModJson(file) {
  try {
    const AdmZip = require('adm-zip');
    const e = new AdmZip(file).getEntry('fabric.mod.json');
    return e ? JSON.parse(e.getData().toString('utf8').replace(/^\uFEFF/, '')) : null;
  } catch { return null; }
}
const depIds = (o) => (o && typeof o === 'object' ? Object.keys(o) : []);
function isPolyfrostJar(file, meta = readModJson(file)) {
  if (NAME_RE.test(path.basename(file))) return true;
  if (!meta) return false;
  if (MODID_RE.test(String(meta.id || '')) || NAME_RE.test(String(meta.name || ''))) return true;
  const authors = [].concat(meta.authors || [], meta.contributors || []).map((a) => (typeof a === 'string' ? a : a && a.name) || '');
  if (authors.some((a) => /polyfrost/i.test(a))) return true;
  if (meta.contact && Object.values(meta.contact).some((u) => /github\.com\/polyfrost\//i.test(String(u)))) return true;
  return depIds(meta.depends).some((id) => MODID_RE.test(id));
}

// Sposta i jar Polyfrost da <gameDir>/mods in <gameDir>/mods-disabled-polyfrost (mai cancellati)
function quarantine(gameDir) {
  const modsDir = path.join(gameDir, 'mods');
  const backup = path.join(gameDir, 'mods-disabled-polyfrost');
  const moved = [];
  let list = [];
  try { list = fs.readdirSync(modsDir); } catch { return moved; }
  for (const f of list) {
    if (!/\.jar$/i.test(f)) continue;
    const src = path.join(modsDir, f);
    try { if (!fs.statSync(src).isFile() || !isPolyfrostJar(src)) continue; } catch { continue; }
    try {
      fs.mkdirSync(backup, { recursive: true });
      let dest = path.join(backup, f);
      if (fs.existsSync(dest)) dest = path.join(backup, `${Date.now()}-${f}`);
      fs.renameSync(src, dest);
      moved.push(f);
    } catch { /* file in uso: riprova al prossimo avvio */ }
  }
  return moved;
}

module.exports = { ONECONFIG_ID, POLYFROST_ORG, BLOCKED_IDS, isBlockedProject, requiresBlocked, isBlockedBundleFile, isPolyfrostJar, readModJson, quarantine };
