// v1.6 Discord Rich Presence: piccolo client IPC in JavaScript puro (nessun modulo nativo).
// Discord ascolta su una named pipe (Windows: \\?\pipe\discord-ipc-N) o un socket unix
// ($XDG_RUNTIME_DIR | $TMPDIR | $TMP | $TEMP | /tmp, anche nelle sottocartelle di Flatpak/Snap) con N = 0..9.
// Ogni messaggio: opcode (int32 LE) + lunghezza (int32 LE) + JSON. 0 = HANDSHAKE, 1 = FRAME, 2 = CLOSE, 3 = PING, 4 = PONG.
const net = require('net');
const path = require('path');

const OP = { HANDSHAKE: 0, FRAME: 1, CLOSE: 2, PING: 3, PONG: 4 };

function socketPaths(env = process.env, platform = process.platform) {
  if (platform === 'win32') return Array.from({ length: 10 }, (_, i) => `\\\\?\\pipe\\discord-ipc-${i}`);
  const base = env.XDG_RUNTIME_DIR || env.TMPDIR || env.TMP || env.TEMP || '/tmp';
  const dirs = [base, path.join(base, 'app', 'com.discordapp.Discord'), path.join(base, 'snap.discord'), path.join(base, 'app', 'dev.vencord.Vesktop')];
  const out = [];
  for (let i = 0; i < 10; i++) for (const d of dirs) out.push(path.join(d, `discord-ipc-${i}`));
  return out;
}

function encode(op, data) {
  const json = Buffer.from(JSON.stringify(data), 'utf8');
  const head = Buffer.alloc(8);
  head.writeInt32LE(op, 0); head.writeInt32LE(json.length, 4);
  return Buffer.concat([head, json]);
}

// Decodifica i pacchetti completi dal buffer; ritorna { packets, rest }
function decode(buf) {
  const packets = [];
  let off = 0;
  while (buf.length - off >= 8) {
    const op = buf.readInt32LE(off); const len = buf.readInt32LE(off + 4);
    if (len < 0 || len > 1 << 20) throw new Error('bad_frame');
    if (buf.length - off - 8 < len) break;
    let data = null;
    try { data = JSON.parse(buf.subarray(off + 8, off + 8 + len).toString('utf8')); } catch { data = null; }
    packets.push({ op, data });
    off += 8 + len;
  }
  return { packets, rest: buf.subarray(off) };
}

function tryConnect(p, timeoutMs) {
  return new Promise((resolve) => {
    const s = net.createConnection(p);
    const done = (ok) => { clearTimeout(t); s.removeAllListeners('error'); s.removeAllListeners('connect'); if (!ok) s.destroy(); resolve(ok ? s : null); };
    const t = setTimeout(() => done(false), timeoutMs);
    s.once('connect', () => done(true));
    s.once('error', () => done(false));
  });
}

/**
 * Client RPC. create({ clientId }) -> { connect, setActivity, clearActivity, close, isConnected, on }
 * Nessuna eccezione verso l'esterno: se Discord non è aperto, connect() ritorna false.
 */
function create({ clientId, pid = process.pid, paths, connectTimeoutMs = 800 }) {
  let sock = null; let buf = Buffer.alloc(0); let ready = false; let nonce = 0;
  const waiting = new Map(); const listeners = { ready: [], close: [] };
  const emit = (ev, d) => (listeners[ev] || []).forEach((f) => { try { f(d); } catch {} });

  function onData(chunk) {
    buf = Buffer.concat([buf, chunk]);
    let r;
    try { r = decode(buf); } catch { return teardown(); }
    buf = r.rest;
    for (const { op, data } of r.packets) {
      if (op === OP.PING) { try { sock.write(encode(OP.PONG, data)); } catch {} continue; }
      if (op === OP.CLOSE) { teardown(); continue; }
      if (op !== OP.FRAME || !data) continue;
      if (data.cmd === 'DISPATCH' && data.evt === 'READY') { ready = true; emit('ready', data.data && data.data.user ? { user: data.data.user.username } : {}); }
      if (data.nonce && waiting.has(data.nonce)) { const w = waiting.get(data.nonce); waiting.delete(data.nonce); data.evt === 'ERROR' ? w.reject(new Error((data.data && data.data.message) || 'rpc_error')) : w.resolve(data.data); }
    }
  }
  function teardown() {
    const was = !!sock;
    if (sock) { try { sock.destroy(); } catch {} }
    sock = null; ready = false; buf = Buffer.alloc(0);
    for (const w of waiting.values()) w.reject(new Error('closed'));
    waiting.clear();
    if (was) emit('close');
  }

  async function connect() {
    if (sock && ready) return true;
    for (const p of (paths || socketPaths())) {
      const s = await tryConnect(p, connectTimeoutMs);
      if (!s) continue;
      sock = s; buf = Buffer.alloc(0);
      s.on('data', onData); s.on('error', () => teardown()); s.on('close', () => teardown());
      const ok = await new Promise((resolve) => {
        const t = setTimeout(() => { off(); resolve(false); }, 3000);
        const onReady = () => { off(); resolve(true); };
        const onClose = () => { off(); resolve(false); };
        const off = () => { clearTimeout(t); listeners.ready = listeners.ready.filter((f) => f !== onReady); listeners.close = listeners.close.filter((f) => f !== onClose); };
        listeners.ready.push(onReady); listeners.close.push(onClose);
        try { s.write(encode(OP.HANDSHAKE, { v: 1, client_id: String(clientId) })); } catch { resolve(false); }
      });
      if (ok) return true;
      teardown();
    }
    return false;
  }

  function request(cmd, args) {
    if (!sock || !ready) return Promise.reject(new Error('not_connected'));
    const n = `${Date.now()}-${++nonce}`;
    return new Promise((resolve, reject) => {
      const t = setTimeout(() => { waiting.delete(n); reject(new Error('timeout')); }, 5000);
      waiting.set(n, { resolve: (d) => { clearTimeout(t); resolve(d); }, reject: (e) => { clearTimeout(t); reject(e); } });
      try { sock.write(encode(OP.FRAME, { cmd, args, nonce: n })); } catch (e) { clearTimeout(t); waiting.delete(n); reject(e); }
    });
  }

  return {
    connect,
    isConnected: () => !!(sock && ready),
    setActivity: (activity) => request('SET_ACTIVITY', { pid, activity }),
    clearActivity: () => request('SET_ACTIVITY', { pid }),
    close: () => { if (sock) { try { sock.write(encode(OP.CLOSE, {})); } catch {} } teardown(); },
    on: (ev, fn) => { (listeners[ev] = listeners[ev] || []).push(fn); }
  };
}

module.exports = { create, encode, decode, socketPaths, OP };
