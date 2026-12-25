// Windows: collegamenti "Astral Client.lnk" sul desktop e nel menu Start.
// Creati al primo avvio (e se mancano); aggiornati se l'exe è stato spostato. Mai bloccanti.
const fs = require('fs');
const path = require('path');

function ensureShortcuts(app, shell, { desktop = true, appId } = {}) {
  const result = { desktop: null, startMenu: null };
  try {
    if (process.platform !== 'win32' || !app.isPackaged) return result;
    const target = process.env.PORTABLE_EXECUTABLE_FILE || process.execPath;
    const opts = {
      target, cwd: path.dirname(target), icon: target, iconIndex: 0,
      appUserModelId: appId, description: 'Astral Client'
    };
    const links = [];
    if (desktop) links.push(['desktop', path.join(app.getPath('desktop'), 'Astral Client.lnk')]);
    if (process.env.APPDATA) {
      links.push(['startMenu', path.join(process.env.APPDATA, 'Microsoft', 'Windows', 'Start Menu', 'Programs', 'Astral Client.lnk')]);
    }
    for (const [key, lnk] of links) {
      try {
        let op = 'create';
        if (fs.existsSync(lnk)) {
          let current = null;
          try { current = shell.readShortcutLink(lnk).target; } catch {}
          if (current && path.resolve(current).toLowerCase() === path.resolve(target).toLowerCase()) {
            result[key] = 'ok'; continue;
          }
          op = 'replace';
        }
        fs.mkdirSync(path.dirname(lnk), { recursive: true });
        result[key] = shell.writeShortcutLink(lnk, op, opts) ? op : 'failed';
      } catch (e) { result[key] = 'failed'; console.warn('shortcut', key, e.message); }
    }
  } catch (e) { console.warn('shortcuts', e.message); }
  return result;
}

module.exports = { ensureShortcuts };
