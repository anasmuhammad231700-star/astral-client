// v1.6 Crash reporting: riconosce un crash del gioco, raccoglie i file utili e prepara un report REDATTO.
// Un crash = exit code diverso da 0, oppure un crash-reports/*.txt o un hs_err_pid*.log nuovo dopo l'avvio.
// Niente viene inviato da qui: il report va al Worker solo dopo il consenso (main.js -> astralApi.sendCrash).
const fs = require('fs');
const path = require('path');
const { redact, redactObject } = require('./redact');

const MAX_CRASH = 200 * 1024;     // crash report di Minecraft
const MAX_HSERR = 64 * 1024;      // hs_err della JVM (inizio del file: è la parte con il motivo)
const MAX_TAIL_LINES = 300;       // ultime righe del log di avvio

function newest(dir, re, sinceMs) {
  try {
    return fs.readdirSync(dir).filter((f) => re.test(f))
      .map((f) => { const p = path.join(dir, f); try { const st = fs.statSync(p); return st.isFile() ? { path: p, name: f, mtime: st.mtimeMs, size: st.size } : null; } catch { return null; } })
      .filter((x) => x && x.mtime >= sinceMs - 2000)
      .sort((a, b) => b.mtime - a.mtime)[0] || null;
  } catch { return null; }
}

// File di crash nati dopo l'avvio (sinceMs). La JVM scrive hs_err nella cartella di lavoro: istanza o radice.
function findArtifacts({ gameDir, root, sinceMs }) {
  const crashReport = newest(path.join(gameDir, 'crash-reports'), /^crash-.*\.txt$/i, sinceMs);
  const dirs = [...new Set([gameDir, root].filter(Boolean))];
  let hsErr = null;
  for (const d of dirs) { const f = newest(d, /^hs_err_pid\d+\.log$/i, sinceMs); if (f && (!hsErr || f.mtime > hsErr.mtime)) hsErr = f; }
  return { crashReport, hsErr };
}

// exit code: 0 = chiuso normalmente; null = processo terminato dall'esterno (non è un crash del gioco)
function isCrash(code, artifacts = {}) {
  if (artifacts.crashReport || artifacts.hsErr) return true;
  return code !== 0 && code !== null && code !== undefined;
}

function readHead(p, max) {
  try {
    const fd = fs.openSync(p, 'r');
    try { const buf = Buffer.alloc(max); const n = fs.readSync(fd, buf, 0, max, 0); return buf.subarray(0, n).toString('utf8'); }
    finally { fs.closeSync(fd); }
  } catch { return ''; }
}

function readJson(p) { try { return JSON.parse(fs.readFileSync(p, 'utf8')); } catch { return null; } }

// Prima riga utile del crash report ("Description: ..." + eccezione) per il titolo della finestra
function summarize(crashText, hsErrText, logTail) {
  const d = /^Description:\s*(.+)$/m.exec(crashText || '');
  const ex = /^([a-zA-Z_$][\w$.]*(?:Exception|Error)[^\n]*)$/m.exec(crashText || '') || /^([a-zA-Z_$][\w$.]*(?:Exception|Error):[^\n]*)$/m.exec(logTail || '');
  const hs = /^#\s+(EXCEPTION_\w+|SIG\w+)[^\n]*$/m.exec(hsErrText || '');
  return {
    description: d ? d[1].trim().slice(0, 160) : (hs ? 'JVM crash' : ''),
    exception: ex ? ex[1].trim().slice(0, 240) : (hs ? hs[0].replace(/^#\s+/, '').trim().slice(0, 240) : '')
  };
}

/**
 * Report pronto per l'invio, già redatto. `known` = nomi/uuid degli account del launcher.
 * @returns {{ payload: object, preview: string, summary: object }}
 */
function buildReport({ code, gameDir, root, sinceMs, logTail = [], mcVersion, launcherVersion, platform, arch, javaPath, known = {}, artifacts }) {
  const a = artifacts || findArtifacts({ gameDir, root, sinceMs });
  const crashRaw = a.crashReport ? readHead(a.crashReport.path, MAX_CRASH) : '';
  const hsRaw = a.hsErr ? readHead(a.hsErr.path, MAX_HSERR) : '';
  const tailRaw = (Array.isArray(logTail) ? logTail : String(logTail || '').split(/\r?\n/)).slice(-MAX_TAIL_LINES).join('\n');
  const session = readJson(path.join(gameDir, 'astral', 'session.json'));
  const r = (s) => redact(s, known);
  const payload = {
    schema: 1,
    exitCode: typeof code === 'number' ? code : null,
    mcVersion: String(mcVersion || '').slice(0, 16),
    launcherVersion: String(launcherVersion || '').slice(0, 16),
    os: { platform: String(platform || process.platform).slice(0, 16), arch: String(arch || process.arch).slice(0, 16) },
    java: javaPath ? r(String(javaPath)).slice(0, 300) : null,
    session: session ? redactObject(session, known) : null,
    crashReport: crashRaw ? { name: a.crashReport.name, text: r(crashRaw) } : null,
    hsErr: hsRaw ? { name: a.hsErr.name, text: r(hsRaw) } : null,
    logTail: r(tailRaw),
    createdAt: new Date().toISOString()
  };
  payload.summary = summarize(payload.crashReport && payload.crashReport.text, payload.hsErr && payload.hsErr.text, payload.logTail);
  return { payload, preview: previewText(payload), summary: payload.summary, files: { crashReport: a.crashReport && a.crashReport.path, hsErr: a.hsErr && a.hsErr.path } };
}

// Testo mostrato all'utente in "Cosa viene inviato": esattamente i campi del payload
function previewText(p) {
  const parts = [
    `exitCode: ${p.exitCode}`, `mcVersion: ${p.mcVersion}`, `launcherVersion: ${p.launcherVersion}`,
    `os: ${p.os.platform} ${p.os.arch}`, p.java ? `java: ${p.java}` : null,
    p.session ? `session.json: ${JSON.stringify(p.session)}` : 'session.json: -',
    p.crashReport ? `\n===== ${p.crashReport.name} =====\n${p.crashReport.text}` : null,
    p.hsErr ? `\n===== ${p.hsErr.name} =====\n${p.hsErr.text}` : null,
    `\n===== latest log (tail) =====\n${p.logTail}`
  ];
  return parts.filter((x) => x !== null).join('\n');
}

module.exports = { findArtifacts, isCrash, buildReport, previewText, summarize, MAX_CRASH, MAX_HSERR };
