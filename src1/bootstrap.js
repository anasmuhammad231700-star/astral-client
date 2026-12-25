// Avvio di Astral Client con aggiornamenti automatici (come Lunar Client):
// si installa una volta sola; le versioni nuove scaricate dal launcher stanno in
// <userData>/updates e partono da qui al posto di quella inclusa nell'exe.
// Se una versione nuova non riesce ad avviarsi due volte di fila, si torna da soli
// alla versione inclusa: il launcher non resta mai rotto.
const { app } = require('electron');
const path = require('path');
const ofs = require('original-fs');

const own = require('./package.json').version;
const num = (v) => String(v).split(/[.\-+]/).map((x) => (/^\d+$/.test(x) ? Number(x) : -1));
function newer(a, b) {
  const x = num(a), y = num(b);
  for (let i = 0; i < Math.max(x.length, y.length); i++) {
    const p = x[i] ?? 0, q = y[i] ?? 0;
    if (p !== q) return p > q;
  }
  return false;
}
const readJson = (f) => { try { return JSON.parse(ofs.readFileSync(f, 'utf8')); } catch { return null; } };

let entry = path.join(__dirname, 'main.js');
global.astralBoot = { bundledVersion: own, version: own, base: __dirname, bundledBase: __dirname, updated: false };
try {
  const dir = path.join(app.getPath('userData'), 'updates');
  const cur = readJson(path.join(dir, 'current.json'));
  const failed = readJson(path.join(dir, 'boot-failed.json')) || {};
  if (cur && cur.version && cur.file && /^[\w.\-]+\.asar$/.test(cur.file) && newer(cur.version, own) && failed.version !== cur.version) {
    const asar = path.join(dir, cur.file);
    if (ofs.existsSync(asar)) {
      const guardFile = path.join(dir, 'booting.json');
      const g = readJson(guardFile);
      const count = g && g.version === cur.version ? (g.count || 0) + 1 : 1;
      if (count > 2) {
        ofs.writeFileSync(path.join(dir, 'boot-failed.json'), JSON.stringify({ version: cur.version, at: Date.now() }));
        ofs.rmSync(guardFile, { force: true });
      } else {
        ofs.writeFileSync(guardFile, JSON.stringify({ version: cur.version, count }));
        entry = path.join(asar, 'main.js');
        global.astralBoot = { ...global.astralBoot, version: cur.version, base: asar, updated: true };
      }
    }
  }
} catch (e) { console.warn('bootstrap', e); }

try { require(entry); }
catch (e) {
  console.error('versione aggiornata non avviabile, uso quella inclusa', e);
  if (entry !== path.join(__dirname, 'main.js')) {
    try { ofs.writeFileSync(path.join(app.getPath('userData'), 'updates', 'boot-failed.json'), JSON.stringify({ version: global.astralBoot.version, at: Date.now() })); } catch {}
    global.astralBoot = { ...global.astralBoot, version: own, base: __dirname, updated: false };
    require(path.join(__dirname, 'main.js'));
  } else throw e;
}
