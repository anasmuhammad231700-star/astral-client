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
const MAX_LOG_BYTES = 204800;     // limite del Worker per "log" (byte UTF-8, non caratteri)

// Coda del testo entro maxBytes UTF-8 (il Worker vuole la fine del log se è più lungo), senza spezzare un carattere
function tailBytes(text, maxBytes = MAX_LOG_BYTES) {
  const buf = Buffer.from(String(text || ''), 'utf8');
  if (buf.length <= maxBytes) return String(text || '');
  let start = buf.length - maxBytes;
  while (start < buf.length && (buf[start] & 0xc0) === 0x80) start++;   // salta i byte di continuazione
  return buf.subarray(start).toString('utf8');
}

// Versione di Java: data dal chiamante, oppure letta da crash report / hs_err / percorso
function guessJava(javaVersion, crashText, hsText, javaPath) {
  if (javaVersion) return String(javaVersion);
  const m = /^\s*Java Version:\s*([0-9][\w.+-]*)/m.exec(crashText || '') || /JRE version:[^(]*\(([0-9][\w.+-]*)/.exec(hsText || '')
    || /(?:jdk|jre|java|zulu|temurin)[-_]?(\d{1,2}(?:\.\d+)*(?:\+\d+)?)/i.exec(String(javaPath || ''));
  return m ? m[1] : 'unknown';
}

function buildReport({ code, gameDir, root, sinceMs, logTail = [], mcVersion, launcherVersion, platform, arch, osRelease, javaPath, javaVersion, modVersion, known = {}, artifacts }) {
  const a = artifacts || findArtifacts({ gameDir, root, sinceMs });
  const crashRaw = a.crashReport ? readHead(a.crashReport.path, MAX_CRASH) : '';
  const hsRaw = a.hsErr ? readHead(a.hsErr.path, MAX_HSERR) : '';
  const tailRaw = (Array.isArray(logTail) ? logTail : String(logTail || '').split(/\r?\n/)).slice(-MAX_TAIL_LINES).join('\n');
  const session = readJson(path.join(gameDir, 'astral', 'session.json'));
  const r = (s) => redact(s, known);
  const sess = session ? redactObject(session, known) : null;
  const crashText = crashRaw ? r(crashRaw) : ''; const hsText = hsRaw ? r(hsRaw) : ''; const tailText = r(tailRaw);
  const summary = summarize(crashText, hsText, tailText);
  // "log" = un unico testo: intestazione, session.json, crash report, hs_err, coda del log di avvio (tagliato dalla fine a 200 KB)
  const log = tailBytes([
    `exitCode: ${typeof code === 'number' ? code : null}`,
    sess ? `session.json: ${JSON.stringify(sess)}` : 'session.json: -',
    crashText ? `\n===== ${a.crashReport.name} =====\n${crashText}` : null,
    hsText ? `\n===== ${a.hsErr.name} =====\n${hsText}` : null,
    `\n===== latest log (tail) =====\n${tailText}`
  ].filter((x) => x !== null).join('\n'));
  const mv = modVersion || (sess && typeof sess.modVersion === 'string' ? sess.modVersion : null);
  // payload esattamente nel formato del Worker (POST /v1/crash, work/ASTRAL_API_v1.6.md §3); consent lo aggiunge l'invio
  const payload = {
    launcherVersion: String(launcherVersion || 'unknown').slice(0, 32),
    mcVersion: String(mcVersion || 'unknown').slice(0, 32),
    modVersion: mv ? String(mv).slice(0, 64) : null,
    os: r(`${platform || process.platform} ${osRelease || require('os').release()} ${arch || process.arch}`).slice(0, 64),
    javaVersion: r(guessJava(javaVersion, crashText, hsText, javaPath)).slice(0, 64),
    log
  };
  return { payload, preview: previewText(payload), summary, hasCrashReport: !!crashText, hasHsErr: !!hsText,
    files: { crashReport: a.crashReport && a.crashReport.path, hsErr: a.hsErr && a.hsErr.path } };
}

// Testo mostrato all'utente in "Cosa viene inviato": esattamente i campi del payload
function previewText(p) {
  return [`launcherVersion: ${p.launcherVersion}`, `mcVersion: ${p.mcVersion}`, `modVersion: ${p.modVersion || '-'}`,
    `os: ${p.os}`, `javaVersion: ${p.javaVersion}`, '', p.log].join('\n');
}

module.exports = { findArtifacts, isCrash, buildReport, previewText, summarize, tailBytes, MAX_CRASH, MAX_HSERR, MAX_LOG_BYTES };
