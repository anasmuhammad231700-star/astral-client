// v1.6 Redazione dei dati personali prima di inviare un crash report.
// Tolti: nome utente e UUID degli account del launcher, qualsiasi UUID, token di accesso (argomenti, JSON, Bearer, JWT),
// email, indirizzi IPv4/IPv6, cartelle utente di Windows/macOS/Linux. Il testo resta leggibile per capire il crash.
// Funzione pura: nessun accesso al disco o alla rete (testata in test/redact.test.js).

const esc = (s) => String(s).replace(/[.*+?^${}()|[\]\\]/g, '\\$&');

// Token: argomenti della riga di comando, chiavi JSON/proprietà e intestazioni HTTP
const TOKEN_KEYS = 'accessToken|access_token|clientToken|client_token|refreshToken|refresh_token|xuid|session|sessionId|session_id|authorization|auth_token|token|password|passwd|secret|api_?key';
const RE_ARG_TOKEN = new RegExp(`(--(?:${TOKEN_KEYS}))(\\s+|=)("[^"]*"|\\S+)`, 'gi');
const RE_KV_TOKEN = new RegExp(`(["']?(?:${TOKEN_KEYS})["']?\\s*[:=]\\s*)("[^"]*"|'[^']*'|[^\\s,;}\\]]+)`, 'gi');
const RE_BEARER = /\b(Bearer|Basic)\s+[A-Za-z0-9\-._~+/]+=*/gi;
const RE_JWT = /\beyJ[A-Za-z0-9_-]{8,}\.[A-Za-z0-9_-]{8,}\.[A-Za-z0-9_-]{8,}\b/g;
// "token:<access>:<uuid>" usato da vecchi launcher in --session
const RE_SESSION_TRIPLE = /\btoken:[A-Za-z0-9._-]{16,}:[0-9a-f]{32}\b/gi;
const RE_EMAIL = /\b[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\.[A-Za-z]{2,24}\b/g;
const RE_UUID_DASH = /\b[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}\b/gi;
const OCTET = '(?:25[0-5]|2[0-4]\\d|1\\d\\d|[1-9]?\\d)';
const RE_IPV4 = new RegExp(`(?<![\\d.])${OCTET}\\.${OCTET}\\.${OCTET}\\.${OCTET}(?![\\d.])`, 'g');
// IPv6 completi o compressi (almeno 3 gruppi esadecimali o "::"), senza toccare orari tipo 12:30:45
const RE_IPV6 = /(?<![\w:])(?:[0-9a-f]{1,4}:){2,7}(?::|[0-9a-f]{1,4})(?![\w:])|(?<![\w:])(?:[0-9a-f]{1,4}:){1,6}:(?:[0-9a-f]{1,4}(?::[0-9a-f]{1,4}){0,5})?(?![\w:])/gi;
// Cartelle utente: C:\Users\Nome\..., C:\\Users\\Nome (JSON), /Users/nome/..., /home/nome/...
const RE_WIN_USER = /([A-Za-z]:(?:\\\\|\\|\/)(?:Users|Documents and Settings)(?:\\\\|\\|\/))([^\\/:*?"<>|\r\n]+)/gi;
const RE_MAC_USER = /(\/Users\/)([^/\s:"'<>]+)/g;
const RE_LINUX_USER = /(\/home\/)([^/\s:"'<>]+)/g;
// argomenti di Minecraft con il nome utente
const RE_USERNAME_ARG = /(--username\s+|"--username",\s*")([^\s"]+)/g;
const RE_SETTING_USER = /(Setting user:\s*)(\S+)/g;
const RE_UUID_ARG = /(--uuid\s+|"--uuid",\s*")([0-9a-fA-F-]{32,36})/g;

function looksLikeTime(s) { return /^\d{1,2}:\d{2}(:\d{2})?$/.test(s); }

/**
 * @param {string} text
 * @param {{ names?: string[], uuids?: string[], extra?: string[] }} known  nomi/uuid degli account del launcher e altre stringhe da togliere
 * @returns {string}
 */
function redact(text, known = {}) {
  let s = String(text == null ? '' : text);
  // 1) token e segreti (prima di tutto: possono contenere uuid o email)
  s = s.replace(RE_ARG_TOKEN, (_m, k, sep) => `${k}${sep}<redacted>`);
  s = s.replace(RE_SESSION_TRIPLE, 'token:<redacted>');
  s = s.replace(RE_BEARER, (_m, k) => `${k} <redacted>`);
  s = s.replace(RE_JWT, '<redacted-token>');
  s = s.replace(RE_KV_TOKEN, (_m, k) => `${k}<redacted>`);
  // 2) stringhe note: uuid e nomi degli account (con e senza trattini, maiuscole/minuscole)
  for (const u of (known.uuids || [])) {
    const plain = String(u || '').replace(/-/g, '').toLowerCase();
    if (!/^[0-9a-f]{32}$/.test(plain)) continue;
    const dashed = `${plain.slice(0, 8)}-${plain.slice(8, 12)}-${plain.slice(12, 16)}-${plain.slice(16, 20)}-${plain.slice(20)}`;
    s = s.replace(new RegExp(`${esc(plain)}|${esc(dashed)}`, 'gi'), '<uuid>');
  }
  s = s.replace(RE_UUID_ARG, (_m, pre) => `${pre}<uuid>`);
  s = s.replace(RE_UUID_DASH, '<uuid>');
  for (const x of (known.extra || [])) if (x && String(x).length >= 4) s = s.split(String(x)).join('<redacted>');
  s = s.replace(RE_EMAIL, '<email>');
  // 3) cartelle utente (prima dei nomi: il nome della cartella può essere diverso dal nome Minecraft)
  s = s.replace(RE_WIN_USER, (_m, pre) => `${pre}<user>`);
  s = s.replace(RE_MAC_USER, (_m, pre) => `${pre}<user>`);
  s = s.replace(RE_LINUX_USER, (_m, pre) => `${pre}<user>`);
  s = s.replace(RE_USERNAME_ARG, (_m, pre) => `${pre}<username>`);
  s = s.replace(RE_SETTING_USER, (_m, pre) => `${pre}<username>`);
  for (const n of (known.names || [])) {
    const name = String(n || '').trim();
    if (!/^[A-Za-z0-9_]{3,16}$/.test(name)) continue;
    s = s.replace(new RegExp(`(?<![A-Za-z0-9_])${esc(name)}(?![A-Za-z0-9_])`, 'gi'), '<username>');
  }
  // 4) indirizzi IP
  s = s.replace(RE_IPV4, '<ip>');
  s = s.replace(RE_IPV6, (m) => (looksLikeTime(m) || !/[a-f]|::/i.test(m) && m.split(':').length < 4 ? m : '<ip>'));
  return s;
}

// Come redact() ma su oggetti (session.json): stringhe redatte, chiavi segrete tolte del tutto
function redactObject(obj, known = {}, depth = 0) {
  if (depth > 6) return null;
  if (typeof obj === 'string') return redact(obj, known).slice(0, 2000);
  if (typeof obj === 'number' || typeof obj === 'boolean' || obj === null) return obj;
  if (Array.isArray(obj)) return obj.slice(0, 200).map((v) => redactObject(v, known, depth + 1));
  if (typeof obj === 'object') {
    const out = {};
    for (const [k, v] of Object.entries(obj).slice(0, 200)) {
      if (new RegExp(`^(?:${TOKEN_KEYS}|uuid|username|email|ip)$`, 'i').test(k)) continue;
      out[k] = redactObject(v, known, depth + 1);
    }
    return out;
  }
  return null;
}

module.exports = { redact, redactObject };
