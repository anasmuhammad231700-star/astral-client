// v1.6.2: flag JVM, memoria e opzioni FPS Boost di options.txt in un modulo testabile (prima erano dentro main.js).
// Niente rete, niente Electron: usato da main.js e da test/jvm.test.js.
const fs = require('fs');
const path = require('path');

// GB (anche 0.5) -> stringa per -Xmx/-Xms in MB: Java non accetta "2.5G"
const toJavaMem = (gb) => `${Math.max(512, Math.round(gb * 2) * 512)}M`;

/**
 * -Xmx sensato: la RAM scelta, ma mai tanta da lasciare il sistema senza memoria (il gioco finirebbe nello swap e gli
 * FPS crollerebbero). Tetto = RAM totale - 2 GB (minimo 2 GB). Ritorna { gb, capped }.
 */
function saneHeapGb(requestedGb, totalBytes) {
  const req = Math.max(1, Number(requestedGb) || 4);
  const totalGb = Number(totalBytes) > 0 ? Number(totalBytes) / 1024 ** 3 : 0;
  if (!totalGb) return { gb: req, capped: false };
  const cap = Math.max(2, Math.floor((totalGb - 2) * 2) / 2);
  return req > cap ? { gb: cap, capped: true } : { gb: req, capped: false };
}
// -Xms = metà della massima (al massimo 2 GB): avvio veloce senza riservare subito tutta la memoria
const heapArgs = (gb) => ({ xmx: toJavaMem(gb), xms: toJavaMem(Math.min(gb, Math.max(1, Math.min(2, gb / 2)))) });

/**
 * Flag JVM ottimizzati per il Java che userà davvero il gioco (javaMajor letto dal binario, 0 = sconosciuto).
 * G1 a bassa latenza su tutti i Java (8, 17, 21, 25): con heap da 2-8 GB e un solo thread di rendering dà frame più
 * regolari di ZGC/Shenandoah, che usano più CPU e più memoria. Java 25+: Compact Object Headers (meno RAM, meno GC);
 * su Java più vecchi quel flag farebbe fallire l'avvio, quindi si aggiunge solo con 25+ accertato.
 */
function optimizedJvmArgs(javaMajor = 0) {
  return [
    '-XX:+UnlockExperimentalVMOptions', '-XX:+UseG1GC', '-XX:G1NewSizePercent=20',
    '-XX:G1ReservePercent=20', '-XX:MaxGCPauseMillis=50', '-XX:G1HeapRegionSize=32M',
    '-XX:+ParallelRefProcEnabled', '-XX:+DisableExplicitGC', '-XX:+AlwaysPreTouch',
    '-XX:G1HeapWastePercent=5', '-XX:G1MixedGCCountTarget=4', '-XX:G1MixedGCLiveThresholdPercent=90',
    '-XX:G1RSetUpdatingPauseTimePercent=5', '-XX:SurvivorRatio=32', '-XX:+PerfDisableSharedMem',
    '-XX:MaxTenuringThreshold=1',
    ...(Number(javaMajor) >= 25 ? ['-XX:+UseCompactObjectHeaders'] : []),
    '-Dastral.client=true'
  ];
}

// ---- FPS Boost Mode (options.txt) ----
// Valori che alzano gli FPS senza rovinare la grafica: V-Sync off, FPS illimitati (260 = "Illimitati" dalla 1.8 alla
// 26.x), niente ombre delle entità, particelle ridotte, blend dei biomi 0, nuvole veloci, distanza di simulazione 8.
// La distanza visiva viene solo limitata a 12 se era più alta. Le chiavi sconosciute a una versione vengono ignorate.
const UNLIMITED_FPS = '260';
function fpsBoostWant(mcVersion) {
  const m = /^1\.(\d+)/.exec(String(mcVersion || ''));
  const legacy = !!m && Number(m[1]) < 13;
  return {
    legacy,
    want: {
      enableVsync: 'false',
      maxFps: UNLIMITED_FPS,
      entityShadows: 'false',
      particles: '1',
      biomeBlendRadius: '0',
      renderClouds: legacy ? 'fast' : '"fast"',
      simulationDistance: '8',
      entityDistanceScaling: '0.75',
      mipmapLevels: '2',
      fancyGraphics: 'false',
      ...(legacy ? { useVbo: 'true', fboEnable: 'true' } : { graphicsMode: '0' })
    }
  };
}
// Applica le chiavi a un options.txt (testo) -> { text, applied } | null (file moderno non ancora creato dal gioco).
// applied = valori già messi da noi: se l'utente ne ha cambiato uno a mano, la sua scelta resta.
function applyFpsBoostText(text, applied, mcVersion) {
  const { legacy, want } = fpsBoostWant(mcVersion);
  const lines = String(text || '').split(/\r?\n/).filter(Boolean);
  // versioni moderne: senza "version:" il gioco riconverte il file con il DataFixer; al primo avvio lo crea Minecraft
  if (!legacy && !lines.some((l) => l.startsWith('version:'))) return null;
  const out = { ...(applied || {}) };
  const map = new Map(lines.map((l) => { const i = l.indexOf(':'); return [l.slice(0, i), l.slice(i + 1)]; }));
  for (const [k, v] of Object.entries(want)) {
    if (map.has(k) && out[k] !== undefined && map.get(k) !== out[k]) continue;
    map.set(k, v); out[k] = v;
  }
  if (out.renderDistance === undefined) {
    const rd = Number(map.get('renderDistance'));
    if (!map.has('renderDistance') || rd > 12) map.set('renderDistance', '12');
    out.renderDistance = map.get('renderDistance');
  }
  return { text: [...map.entries()].map(([k, v]) => `${k}:${v}`).join('\n') + '\n', applied: out };
}
function applyFpsBoost(gameDir, mcVersion) {
  const file = path.join(gameDir, 'options.txt');
  const marker = path.join(gameDir, '.astral-fpsboost.json');
  let text = ''; let applied = {};
  try { text = fs.readFileSync(file, 'utf8'); } catch {}
  try { applied = JSON.parse(fs.readFileSync(marker, 'utf8')); } catch {}
  const r = applyFpsBoostText(text, applied, mcVersion);
  if (!r) return false;
  fs.mkdirSync(gameDir, { recursive: true });
  fs.writeFileSync(file, r.text);
  fs.writeFileSync(marker, JSON.stringify(r.applied));
  return true;
}
// FPS Boost Mode (opzioni) attivo: interruttore storico "fps-boost-mode" oppure FPS Boost (pacchetto mod) acceso
const fpsBoostOptionsOn = (profile) => !!(profile && ((profile.mods && profile.mods['fps-boost-mode']) || (profile.fpsBoost && profile.fpsBoost.on === true)));

module.exports = { toJavaMem, saneHeapGb, heapArgs, optimizedJvmArgs, fpsBoostWant, applyFpsBoostText, applyFpsBoost, fpsBoostOptionsOn, UNLIMITED_FPS };
