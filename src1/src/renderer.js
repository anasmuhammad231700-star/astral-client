// Astral Client - interfaccia (renderer isolato: tutto passa da window.astral)
const A = window.astral;
const { t } = window.i18n;
const $ = (s, r = document) => r.querySelector(s);
const $$ = (s, r = document) => [...r.querySelectorAll(s)];

// Crea elementi DOM in modo sicuro (testo sempre come textContent)
function h(tag, attrs = {}, ...kids) {
  const el = document.createElement(tag);
  for (const [k, v] of Object.entries(attrs || {})) {
    if (v === null || v === undefined || v === false) continue;
    if (k === 'class') el.className = v;
    else if (k === 'text') el.textContent = v;
    else if (k === 'html') el.innerHTML = v;          // solo markup statico interno (icone)
    else if (k === 'style') el.style.cssText = v;
    else if (k.startsWith('on')) el.addEventListener(k.slice(2), v);
    else el.setAttribute(k, v === true ? '' : v);
  }
  for (const c of kids.flat()) if (c !== null && c !== undefined && c !== false) el.append(c.nodeType ? c : document.createTextNode(String(c)));
  return el;
}
const ICON = {
  star: '<svg viewBox="0 0 24 24"><path d="m12 4 2.4 4.9 5.4.8-3.9 3.8.9 5.4L12 16.4l-4.8 2.5.9-5.4-3.9-3.8 5.4-.8z"/></svg>',
  play: '<svg viewBox="0 0 24 24"><path d="M8 5.5v13l10.5-6.5z"/></svg>',
  trash: '<svg viewBox="0 0 24 24"><path d="M4.5 7h15M10 11v5.5M14 11v5.5M6.5 7l.8 12a1.5 1.5 0 0 0 1.5 1.5h6.4a1.5 1.5 0 0 0 1.5-1.5l.8-12M9.5 7V4.5h5V7"/></svg>',
  open: '<svg viewBox="0 0 24 24"><path d="M14 4.5h5.5V10M19.5 4.5 11 13M17.5 14v4.5a1.5 1.5 0 0 1-1.5 1.5H6a1.5 1.5 0 0 1-1.5-1.5V8A1.5 1.5 0 0 1 6 6.5h4.5"/></svg>',
  chev: '<svg viewBox="0 0 24 24" class="chev"><path d="m7 10 5 5 5-5"/></svg>',
  x: '<svg viewBox="0 0 24 24"><path d="m6.5 6.5 11 11M17.5 6.5l-11 11"/></svg>',
  page: '<svg viewBox="0 0 24 24"><path d="M5 12h14M13.5 6.5 19 12l-5.5 5.5"/></svg>',
  cube: '<svg viewBox="0 0 24 24"><path d="M12 3.5 4.5 7.75v8.5L12 20.5l7.5-4.25v-8.5z"/><path d="M4.5 7.75 12 12l7.5-4.25M12 12v8.5"/></svg>',
  server: '<svg viewBox="0 0 24 24"><rect x="4" y="4.5" width="16" height="6" rx="1.5"/><rect x="4" y="13.5" width="16" height="6" rx="1.5"/><path d="M7.5 7.5h.01M7.5 16.5h.01"/></svg>',
  gear: '<svg viewBox="0 0 24 24"><path d="M10.3 4.3a1.75 1.75 0 0 1 3.4 0l.2.9a1.75 1.75 0 0 0 2.5 1.1l.8-.5a1.75 1.75 0 0 1 2.4 2.4l-.5.8a1.75 1.75 0 0 0 1.1 2.5l.9.2a1.75 1.75 0 0 1 0 3.4l-.9.2a1.75 1.75 0 0 0-1.1 2.5l.5.8a1.75 1.75 0 0 1-2.4 2.4l-.8-.5a1.75 1.75 0 0 0-2.5 1.1l-.2.9a1.75 1.75 0 0 1-3.4 0l-.2-.9a1.75 1.75 0 0 0-2.5-1.1l-.8.5a1.75 1.75 0 0 1-2.4-2.4l.5-.8a1.75 1.75 0 0 0-1.1-2.5l-.9-.2a1.75 1.75 0 0 1 0-3.4l.9-.2a1.75 1.75 0 0 0 1.1-2.5l-.5-.8a1.75 1.75 0 0 1 2.4-2.4l.8.5a1.75 1.75 0 0 0 2.5-1.1z"/><circle cx="12" cy="12" r="2.75"/></svg>',
  user: '<svg viewBox="0 0 24 24"><circle cx="12" cy="8.5" r="3.75"/><path d="M5 20c.9-3.6 3.6-5.5 7-5.5s6.1 1.9 7 5.5"/></svg>',
  refresh: '<svg viewBox="0 0 24 24"><path d="M19.5 12a7.5 7.5 0 1 1-2.2-5.3M19.5 4.5v4h-4"/></svg>',
  plus: '<svg viewBox="0 0 24 24"><path d="M12 5v14M5 12h14"/></svg>',
  lock: '<svg viewBox="0 0 24 24"><rect x="5" y="10.5" width="14" height="9.5" rx="2"/><path d="M8.5 10.5V8a3.5 3.5 0 0 1 7 0v2.5"/></svg>',
  brush: '<svg viewBox="0 0 24 24"><path d="M14.5 4.5 19.5 9.5 11 18l-5-5z"/><path d="M6 13 4.5 19.5 11 18"/></svg>',
  link: '<svg viewBox="0 0 24 24"><path d="M10 14a4 4 0 0 0 5.7 0l3-3a4 4 0 0 0-5.7-5.7l-1 1M14 10a4 4 0 0 0-5.7 0l-3 3a4 4 0 0 0 5.7 5.7l1-1"/></svg>',
  download: '<svg viewBox="0 0 24 24"><path d="M12 4.5v10M7.5 10.5 12 15l4.5-4.5M5 19.5h14"/></svg>',
  alert: '<svg viewBox="0 0 24 24"><path d="M12 4 3.5 19h17z"/><path d="M12 10v4M12 16.75h.01"/></svg>',
  check: '<svg viewBox="0 0 24 24"><path d="m5.5 12.5 4 4 9-9"/></svg>'
};
const ICON_NAV = {
  home: '<svg viewBox="0 0 24 24"><path d="M4 10.5 12 4l8 6.5V19a1 1 0 0 1-1 1h-4.5v-5.5h-5V20H5a1 1 0 0 1-1-1z"/></svg>',
  grid: '<svg viewBox="0 0 24 24"><rect x="4" y="4" width="6.5" height="6.5" rx="1.5"/><rect x="13.5" y="4" width="6.5" height="6.5" rx="1.5"/><rect x="4" y="13.5" width="6.5" height="6.5" rx="1.5"/><rect x="13.5" y="13.5" width="6.5" height="6.5" rx="1.5"/></svg>',
  image: '<svg viewBox="0 0 24 24"><rect x="3.5" y="5" width="17" height="14" rx="2"/><circle cx="9" cy="10" r="1.75"/><path d="m20.5 15.5-4.5-4.5-8.5 8"/></svg>',
  users: '<svg viewBox="0 0 24 24"><circle cx="9" cy="8.5" r="3.25"/><path d="M3.5 19.5c.7-3.1 2.9-4.75 5.5-4.75s4.8 1.65 5.5 4.75"/><circle cx="16.75" cy="9.25" r="2.5"/><path d="M16.5 14.75c2 .2 3.5 1.5 4 4.25"/></svg>'
};
Object.assign(ICON, ICON_NAV);
const icon = (name) => { const s = h('span', { html: ICON[name] }); return s.firstChild; };

// ---------- Dati statici ----------
const FEATURED = [
  { name: 'Hypixel', host: 'mc.hypixel.net', tag: 'servers.tag.minigames' },
  { name: 'CoralMC', host: 'play.coralmc.it', tag: 'servers.tag.italian' },
  { name: 'CubeCraft', host: 'play.cubecraft.net', tag: 'servers.tag.minigames' },
  { name: 'Minemen Club', host: 'na.minemen.club', tag: 'servers.tag.pvp' }
];
const MOD_CATS = {
  performance: ['sodium', 'lithium', 'ferrite-core', 'entityculling', 'immediatelyfast', 'dynamic-fps', 'moreculling', 'badoptimizations', 'modernfix', 'sodium-extra', 'reeses-sodium-options', 'cull-leaves', 'clumps', 'krypton', 'c2me-fabric', 'scalablelux', 'vulkanmod', 'fps-boost-mode', 'ksyxis', 'phosphor-legacy', 'menufpsunlocker'],
  pvp: ['astral-hud', 'zoomify', 'appleskin'],
  utility: ['fabric-api', 'legacy-fabric-api', 'modmenu'],
  visual: ['iris']
};
const ALL_MODS = Object.values(MOD_CATS).flat();
const LEGACY_ONLY = ['legacy-fabric-api', 'ksyxis', 'phosphor-legacy', 'menufpsunlocker'];
// Le sole versioni supportate dal launcher (vedi src/lib/versions.js)
const SUPPORTED_VERSIONS = [
  { id: '1.8.9', tag: 'pvp', loader: 'legacy-fabric', pvp: true },
  { id: '1.21.11', tag: 'recommended', loader: 'fabric' },
  { id: '26.4', tag: 'latest', loader: 'fabric' }
];
const DEFAULT_VERSION = '1.21.11';
const HUD_VERSIONS = SUPPORTED_VERSIONS.map((v) => v.id);
const NEWS = [1, 2, 3, 4];
const COLORS = ['#7c5cff', '#22d3ee', '#5b8cff', '#f472b6', '#34d399', '#fbbf24'];
const VIEWS = ['home', 'profiles', 'mods', 'servers', 'screens', 'friends', 'settings'];

// ---------- Stato ----------
let settings = null;
let sys = { totalMemGB: 8, version: '' };
let versions = { latest: '26.4', list: SUPPORTED_VERSIONS };
let accounts = { selected: null, list: [] };
let lastStatus = { key: 'status.ready', params: {} };
let playing = false;
let currentView = 'home';
let modTab = 'bundles';
const statusCache = {};

const profile = () => settings.profiles.find((p) => p.id === settings.selectedProfile) || settings.profiles[0];
const loaderOf = (id) => versions.list.find((v) => v.id === id)?.loader || (/^1\.(\d+)/.test(id) && Number(/^1\.(\d+)/.exec(id)[1]) < 14 ? 'legacy-fabric' : 'fabric');
const initial = (s) => (String(s || '?').trim()[0] || '?').toUpperCase();
const modName = (slug) => t(`mod.${slug}`).split(':')[0];
const modDesc = (slug) => t(`mod.${slug}`).split(':').slice(1).join(':').trim();
const avatar = (uuid, size = 64) => `https://mc-heads.net/avatar/${encodeURIComponent(uuid)}/${size}`;
// Testa Minecraft; se offline mostra l'iniziale del nome
function headImg(acc) {
  const img = h('img', { alt: '', src: avatar(acc.uuid) });
  img.addEventListener('error', () => {
    const d = h('div', { class: 'avatar-fallback', text: initial(acc.name) });
    d.style.cssText = 'width:34px;height:34px;border-radius:8px;flex-shrink:0';
    img.replaceWith(d);
  }, { once: true });
  return img;
}
const fmtNum = (n) => new Intl.NumberFormat(window.i18n.lang === 'it' ? 'it-IT' : 'en-US', { notation: 'compact', maximumFractionDigits: 1 }).format(n || 0);

// ---------- Messaggi ----------
function setStatus(key, params = {}, percent = null) {
  lastStatus = { key, params, percent: percent ?? lastStatus.percent };
  $('#status-text').textContent = t(key, params);
  if (percent !== null) $('#progress-bar').style.transform = `scaleX(${Math.max(0, Math.min(100, percent)) / 100})`;
  $('#status-pct').textContent = playing && percent !== null && percent > 0 && percent < 100 ? `${percent}%` : '';
}
function toast(msg, bad = false) {
  const el = $('#toast');
  el.classList.remove('show'); void el.offsetWidth; // riavvia l'animazione d'ingresso
  el.textContent = msg; el.classList.toggle('bad', bad); el.classList.add('show');
  clearTimeout(toast._t); toast._t = setTimeout(() => el.classList.remove('show'), 4200);
}
function errorText(code) {
  const c = String(code || '');
  if (c.startsWith('dependency_unavailable:')) return t('error.dependency_unavailable', { name: c.split(':').slice(1).join(':') });
  const key = `error.${c}`;
  return t(key) === key ? t('error.generic', { msg: c }) : t(key);
}
async function save(patch) {
  settings = await A.setSettings(patch);
  const m = $('#saved-msg'); m.classList.add('show');
  clearTimeout(save._t); save._t = setTimeout(() => m.classList.remove('show'), 1200);
  return settings;
}
async function saveProfile(patch) {
  settings = await A.saveProfile({ id: profile().id, ...patch });
  return settings;
}

// ---------- Navigazione ----------
// Pillola dell'elemento attivo che scorre tra le voci della sidebar
function moveNavPill() {
  const pill = $('.nav-pill'); const a = $('.nav-item.active');
  if (!pill || !a) return;
  pill.style.transform = `translateY(${a.offsetTop}px)`; pill.style.height = `${a.offsetHeight}px`; pill.classList.add('ready');
}
window.addEventListener('resize', moveNavPill);
requestAnimationFrame(moveNavPill);
// Scheletri di caricamento al posto dello spinner
function skeletons(n = 6) {
  const f = document.createDocumentFragment();
  for (let i = 0; i < n; i++) f.append(h('div', { class: 'skel-card', 'aria-hidden': 'true' },
    h('div', { class: 'skel skel-ico' }), h('div', { class: 'skel-lines' }, h('div', { class: 'skel skel-l1' }), h('div', { class: 'skel skel-l2' }), h('div', { class: 'skel skel-l3' }))));
  return f;
}
$$('.nav-item').forEach((btn) => btn.addEventListener('click', () => showView(btn.dataset.view)));
function showView(name) {
  if (!VIEWS.includes(name)) return;
  currentView = name;
  $$('.nav-item').forEach((b) => b.classList.toggle('active', b.dataset.view === name));
  $$('.view').forEach((v) => v.classList.toggle('active', v.id === `view-${name}`));
  moveNavPill();
  $('#page-title').textContent = t(`nav.${name}`);
  $('#content').scrollTop = 0;
  closePopover();
  if (name === 'servers') renderServers(true);
  if (name === 'screens') renderScreens();
  if (name === 'mods') renderMods();
  if (name === 'profiles') renderProfiles();
  if (name === 'friends') renderFriends(true);
  if (name === 'settings') RamMeter.start();
  Stars.toggle(name === 'home');
}
$('#btn-min').onclick = () => A.minimize();
$('#btn-max').onclick = () => A.maximize();
$('#btn-close').onclick = () => A.close();
$('#kbd-hint').textContent = A.platform === 'darwin' ? '⌘ K' : 'Ctrl K';

// ---------- Lingua (cambio istantaneo) ----------
$$('[data-lang]').forEach((b) => b.addEventListener('click', () => changeLanguage(b.dataset.lang)));
async function changeLanguage(lang) {
  window.i18n.setLanguage(lang);
  await save({ language: lang });
}
window.i18n.onChange((lang) => {
  $$('[data-lang]').forEach((b) => b.classList.toggle('on', b.dataset.lang === lang));
  renderAll();
  $('#page-title').textContent = t(`nav.${currentView}`);
  $('#status-text').textContent = t(lastStatus.key, lastStatus.params);
});

// ---------- Badge di grado Astral (v1.4) ----------
// Logo Astral colorato per grado: bianco utente, rosso staff, accento animato founder, oro Astral+,
// rosa creator, ciano beta tester. Solo per account verificati (deciso nel processo principale / dal Worker).
const RANK_SVG = '<svg viewBox="0 0 512 512" aria-hidden="true"><path d="M256 48 468 464H360L202 153.96Z"/><path d="M189 179.47 243 285.43 152 464H44Z"/></svg>';
const Badges = { ranks: {}, asked: new Set() };
const uuidKey = (u) => String(u || '').replace(/-/g, '').toLowerCase();
const badgesOn = () => !settings || settings.showBadges !== false;
function rankBadge(rank) {
  if (!rank || !badgesOn()) return null;
  return h('span', { class: `rank-badge rank-${rank}`, title: t(`rank.${rank}`), html: RANK_SVG });
}
// items: [{ uuid, online }] - chiede i gradi una volta sola per uuid, poi ridisegna
async function askBadges(items, redraw) {
  const fresh = items.filter((i) => i && i.uuid && !Badges.asked.has(uuidKey(i.uuid)));
  if (!fresh.length || !A.badges) return;
  for (const i of fresh) Badges.asked.add(uuidKey(i.uuid));
  const r = await A.badges.resolve(fresh.map((i) => ({ uuid: uuidKey(i.uuid), online: !!i.online }))).catch(() => null);
  if (!r || !r.ok || !r.data) { for (const i of fresh) Badges.asked.delete(uuidKey(i.uuid)); return; }
  let changed = false;
  for (const [k, v] of Object.entries(r.data)) if (Badges.ranks[k] !== v) { Badges.ranks[k] = v; changed = true; }
  if (changed && redraw) redraw();
}
setInterval(() => { Badges.asked.clear(); }, 15 * 60e3); // i gradi cambiano di rado: ricontrolla ogni 15 minuti
// ---------- Account (in basso nella sidebar) ----------
function linkedAccount(p = profile()) {
  return (p.accountUuid && accounts.list.find((a) => a.uuid === p.accountUuid)) || null;
}
function activeAccount() {
  return linkedAccount() || accounts.list.find((a) => a.uuid === accounts.selected) || null;
}
function renderAccounts() {
  const sw = $('#acc-switch');
  sw.innerHTML = '';
  const cur = accounts.list.find((a) => a.uuid === accounts.selected);
  if (!cur) {
    sw.className = 'acc-switch empty';
    sw.textContent = t('account.add');
  } else {
    sw.className = 'acc-switch';
    const premium = cur.type !== 'offline';
    const rank = premium ? Badges.ranks[uuidKey(cur.uuid)] : null;
    if (premium && !rank) askBadges([{ uuid: cur.uuid }], renderAccounts);
    const shown = premium && badgesOn() ? (rank || 'user') : null;
    sw.classList.toggle('has-rank', !!shown);
    if (shown) sw.dataset.rank = shown; else delete sw.dataset.rank;
    sw.append(headImg(cur),
      h('div', { class: 'acc-meta' },
        h('div', { class: 'acc-name' }, h('b', { text: cur.name }), ...(shown ? [rankBadge(shown)] : [])),
        h('small', { text: !premium ? t('account.offline') : (shown && shown !== 'user' ? `${t(`rank.${shown}`)} · Microsoft` : `${t('account.premium')} · Microsoft`) })),
      icon('chev'));
  }
  renderAccountPop();
}
function renderAccountPop() {
  const pop = $('#acc-pop'); pop.innerHTML = '';
  for (const acc of accounts.list) {
    const row = h('div', { class: 'acc-row' + (acc.uuid === accounts.selected ? ' on' : '') },
      headImg(acc),
      h('div', { class: 'acc-meta' },
        h('div', { class: 'acc-name' }, h('b', { text: acc.name }), ...(acc.uuid === accounts.selected && acc.type !== 'offline' && badgesOn() ? [rankBadge(Badges.ranks[uuidKey(acc.uuid)] || 'user')] : [])),
        h('small', { text: acc.uuid === accounts.selected ? t('account.active') : (acc.type === 'offline' ? t('account.offline') : 'Microsoft') })));
    const x = h('button', { class: 'x', title: t('account.remove'), html: ICON.x });
    x.onclick = (e) => { e.stopPropagation(); confirmRemoveAccount(acc); };
    row.append(x);
    row.onclick = async () => {
      pop.hidden = true;
      const pick = async () => { accounts = await A.selectAccount(acc.uuid); renderAccounts(); renderHome(); };
      await pick();
    };
    pop.append(row);
  }
  pop.append(h('button', { class: 'acc-add', onclick: () => { pop.hidden = true; login(); } }, icon('plus'), h('span', { text: accounts.list.length ? t('account.addAnother') : t('account.add') })));
  pop.append(h('button', { class: 'acc-add' + (accounts.offlineUnlocked ? '' : ' locked'),
    title: accounts.offlineUnlocked ? '' : t('account.offlineLocked'),
    onclick: () => { pop.hidden = true; if (!accounts.offlineUnlocked) return toast(t('account.offlineLocked'), true); addOffline(); } },
    icon(accounts.offlineUnlocked ? 'plus' : 'lock'), h('span', { text: t('account.addOffline') })),
    h('button', { class: 'acc-add', onclick: () => { pop.hidden = true; openSkinDialog(); } }, icon('brush'), h('span', { text: t('skin.change') })),
    h('div', { class: 'acc-note', text: t('account.secureNote') }));
}
// ---------- Cambia skin (API ufficiale Mojang, solo premium) ----------
function drawSkinPreview(canvas, img, slim) {
  const S = 8, ctx = canvas.getContext('2d');
  canvas.width = 16 * S; canvas.height = 32 * S;
  ctx.imageSmoothingEnabled = false;
  ctx.clearRect(0, 0, canvas.width, canvas.height);
  const tall = img.height >= 64, aw = slim ? 3 : 4;
  const part = (sx, sy, w, hh, dx, dy, mirror) => {
    ctx.save();
    if (mirror) { ctx.translate((dx + w) * S, dy * S); ctx.scale(-1, 1); ctx.drawImage(img, sx, sy, w, hh, 0, 0, w * S, hh * S); }
    else ctx.drawImage(img, sx, sy, w, hh, dx * S, dy * S, w * S, hh * S);
    ctx.restore();
  };
  part(8, 8, 8, 8, 4, 0); part(40, 8, 8, 8, 4, 0);
  part(20, 20, 8, 12, 4, 8);
  part(44, 20, aw, 12, 4 - aw, 8);
  if (tall) part(36, 52, aw, 12, 12, 8); else part(44, 20, aw, 12, 12, 8, true);
  part(4, 20, 4, 12, 4, 20);
  if (tall) part(20, 52, 4, 12, 8, 20); else part(4, 20, 4, 12, 8, 20, true);
  if (tall) { part(20, 36, 8, 12, 4, 8); part(44, 36, aw, 12, 4 - aw, 8); part(52, 52, aw, 12, 12, 8); part(4, 36, 4, 12, 4, 20); part(4, 52, 4, 12, 8, 20); }
}
function openSkinDialog() {
  const acc = accounts.list.find((a) => a.uuid === accounts.selected);
  if (!acc) return toast(t('skin.noaccount'), true);
  if (acc.type === 'offline') {
    return openModal({ title: t('skin.change'), text: t('skin.offline'), actions: [{ label: t('common.ok') }] });
  }
  let img = null;
  const canvas = h('canvas', { class: 'skin-preview' });
  const fileLbl = h('small', { class: 'muted', text: t('skin.nofile') });
  const variant = h('select', {}, h('option', { value: 'classic', text: t('skin.classic') }), h('option', { value: 'slim', text: t('skin.slim') }));
  const redraw = () => { if (img) drawSkinPreview(canvas, img, variant.value === 'slim'); };
  variant.onchange = redraw;
  const pickBtn = h('button', { class: 'btn ghost', text: t('skin.pick'), onclick: async () => {
    const r = await A.pickSkin();
    if (!r.ok) { if (r.error !== 'cancelled') toast(t('skin.' + r.error, { w: r.w, h: r.h }), true); return; }
    const im = new Image();
    im.onload = () => { img = im; fileLbl.textContent = `${r.name} · ${r.w}×${r.h}`; redraw(); };
    im.src = r.dataUrl;
  } });
  const row = h('div', { class: 'skin-row' }, canvas, h('div', { class: 'skin-side' }, pickBtn, fileLbl, h('label', { text: t('skin.model') }), variant));
  const err = (e) => toast(e === 'session_expired' ? errorText('session_expired') : t('skin.' + e), true);
  openModal({
    title: t('skin.change'), text: t('skin.text', { name: acc.name }), body: [row],
    actions: [
      { label: t('common.cancel') },
      { label: t('skin.reset'), run: async () => {
        const r = await A.resetSkin(acc.uuid);
        if (!r.ok) return err(r.error);
        toast(t('skin.resetDone'));
      } },
      { label: t('skin.upload'), cls: 'primary', keep: true, run: async () => {
        if (!img) return toast(t('skin.skin_nofile'), true);
        closeModal();
        toast(t('skin.uploading'));
        const r = await A.uploadSkin(acc.uuid, variant.value);
        if (!r.ok) return err(r.error);
        toast(t('skin.done'));
      } }
    ]
  });
}
$('#acc-switch').onclick = (e) => {
  e.stopPropagation();
  if (!accounts.list.length) return login();
  $('#acc-pop').hidden = !$('#acc-pop').hidden;
};
document.addEventListener('click', (e) => {
  if (!e.target.closest('.sidebar-foot')) $('#acc-pop').hidden = true;
  if (!e.target.closest('#popover') && !e.target.closest('.pick-btn')) closePopover();
});
function confirmRemoveAccount(acc) {
  openModal({
    title: t('account.removeTitle'), text: t('account.removeText', { name: acc.name }),
    actions: [{ label: t('common.cancel') }, { label: t('account.remove'), cls: 'danger', run: async () => {
      accounts = await A.removeAccount(acc.uuid); renderAccounts(); renderHome();
    } }]
  });
}
function askOfflinePassword(acc, then) {
  const pw = h('input', { type: 'password', placeholder: t('account.offlinePw'), maxlength: '64' });
  const go = async () => {
    const r = await A.unlockOfflineAccount(acc.uuid, pw.value);
    if (!r.ok) return toast(t('account.offline_wrongpw'), true);
    if (then) await then();
  };
  pw.addEventListener('keydown', (e) => { if (e.key === 'Enter') { closeModal(); go(); } });
  openModal({ title: t('account.offlineUnlockTitle', { name: acc.name }), body: [pw],
    actions: [{ label: t('common.cancel') }, { label: t('account.offlineUnlockBtn'), run: go }] });
  setTimeout(() => pw.focus(), 50);
}
function addOffline() {
  const inp = h('input', { placeholder: t('account.offlineName'), maxlength: '16' });
  const pw = h('input', { type: 'password', placeholder: t('account.offlinePw'), maxlength: '64' });
  pw.style.marginTop = '10px';
  openModal({
    title: t('account.addOffline'), text: t('account.offlineText'), body: [inp, pw],
    actions: [{ label: t('common.cancel') }, { label: t('account.addOfflineBtn'), run: async () => {
      const res = await A.addOfflineAccount(inp.value, pw.value);
      if (!res.ok) return toast(t('account.' + res.error), true);
      accounts = await A.listAccounts(); renderAccounts(); renderHome(); toast(t('account.welcome', { name: res.account.name }));
    } }]
  });
  setTimeout(() => inp.focus(), 50);
}
async function login() {
  setStatus('status.auth');
  const res = await A.loginMicrosoft();
  if (res.ok) { accounts = await A.listAccounts(); renderAccounts(); renderHome(); setStatus('status.ready', {}, 0); toast(t('account.welcome', { name: res.account.name })); }
  else { setStatus('status.ready'); toast(errorText(res.error), true); }
}

// ---------- Popover (versioni / profili) ----------
function closePopover() { $('#popover').hidden = true; }
function openPopover(anchor, items, { search = false, placeholder = '' } = {}) {
  const pop = $('#popover');
  pop.innerHTML = '';
  const list = h('div', { class: 'pop-list' });
  const draw = (q = '') => {
    list.innerHTML = '';
    const ql = q.trim().toLowerCase();
    const shown = items.filter((it) => !ql || it.label.toLowerCase().includes(ql));
    if (!shown.length) list.append(h('div', { class: 'empty', text: t('common.noResults') }));
    for (const it of shown) {
      const b = h('button', { class: 'pop-item' + (it.on ? ' on' : '') }, it.pre || null, h('span', { class: 'lbl', text: it.label }), ...(it.tags || []));
      b.onclick = () => { closePopover(); it.run(); };
      list.append(b);
    }
  };
  if (search) {
    const inp = h('input', { type: 'search', placeholder });
    inp.oninput = () => draw(inp.value);
    pop.append(inp);
    setTimeout(() => inp.focus(), 0);
  }
  pop.append(list); draw();
  pop.hidden = false;
  const r = anchor.getBoundingClientRect();
  const height = Math.min(380, pop.offsetHeight);
  const top = r.top - height - 8 > 8 ? r.top - height - 8 : r.bottom + 8;
  pop.style.left = `${Math.min(r.left, window.innerWidth - 290)}px`;
  pop.style.top = `${top}px`;
  list.querySelector('.on')?.scrollIntoView({ block: 'center' });
}
function versionTags(v) {
  const tags = [];
  if (v.id === versions.latest) tags.push(h('span', { class: 'tag latest', text: t('home.latest') }));
  if (v.pvp) tags.push(h('span', { class: 'tag pvp', text: t('home.pvp') }));
  if (v.loader === 'legacy-fabric') tags.push(h('span', { class: 'tag legacy', text: 'Legacy' }));
  return tags;
}
// Selettore versione: tre schede (numero + etichetta), usato in Home e nell'editor profilo
function versionSeg(current, onPick, { compact = false } = {}) {
  const seg = h('div', { class: 'version-seg' + (compact ? ' compact' : ''), role: 'radiogroup', 'aria-label': t('home.version') });
  const draw = (cur) => {
    seg.innerHTML = '';
    for (const v of versions.list) {
      const on = v.id === cur;
      const b = h('button', { type: 'button', class: 'ver-card' + (on ? ' on' : '') + (v.tag ? ` t-${v.tag}` : ''), role: 'radio', 'aria-checked': on ? 'true' : 'false' },
        h('span', { class: 'ver-id', text: v.id }),
        h('span', { class: 'ver-tag', text: v.tag ? t(`version.tag.${v.tag}`) : '' }),
        h('span', { class: 'ver-loader', text: v.loader === 'legacy-fabric' ? 'Legacy Fabric' : 'Fabric' }));
      b.onclick = () => { if (v.id !== cur) { draw(v.id); onPick(v.id); } };
      seg.append(b);
    }
  };
  draw(current);
  seg.setValue = draw;
  return seg;
}
async function setProfileVersion(id) {
  await saveProfile({ version: id });
  renderHome(); renderMods(); renderProfiles();
  toast(t('home.versionSet', { v: id, p: profile().name }));
}

// ---------- HOME ----------
function renderHome() {
  if (!settings) return;
  const p = profile();
  const pb = $('#profile-btn'); pb.innerHTML = '';
  pb.append(h('span', { class: 'dot', style: `background:${p.color}` }), h('span', { class: 'lbl', text: p.name }), icon('chev'));
  pb.onclick = (e) => {
    e.stopPropagation();
    openPopover(pb, settings.profiles.map((x) => ({
      label: x.name, on: x.id === p.id, pre: h('span', { class: 'dot', style: `background:${x.color}` }),
      tags: [h('small', { text: x.version })], run: () => selectProfile(x.id)
    })).concat([{ label: `+ ${t('profiles.new')}`, run: () => openProfileEditor(null) }]));
  };
  $('#version-seg').replaceWith(Object.assign(versionSeg(p.version, setProfileVersion), { id: 'version-seg' }));

  const chip = $('#server-chip'); chip.innerHTML = '';
  if (settings.server) {
    const st = statusCache[settings.server.host];
    chip.append(h('span', { class: 'status-dot' + (st ? (st.online ? ' on' : ' off') : '') }),
      h('span', { class: 'lbl', text: settings.server.name }), h('small', { text: settings.server.host }));
    const x = h('button', { class: 'x', title: t('servers.clear'), html: ICON.x });
    x.onclick = async (e) => { e.stopPropagation(); await save({ server: null }); renderHome(); };
    chip.append(x);
  } else {
    chip.append(h('span', { class: 'lbl', text: t('home.singleplayer') }), icon('chev'));
  }
  chip.onclick = () => showView('servers');

  const acc = activeAccount();
  $('#play-sub').replaceChildren(acc ? t('home.as', { name: acc.name }) : t('home.noAccount'));
  if (acc && linkedAccount()) $('#play-sub').append(icon('link'));
  updatePlay();
  FpsBoost.load(); GameBoost.drawChip();
  renderNews();
  renderQuick();
  $('#log-drawer').hidden = !settings.showLogs;
}
function renderNews() {
  const box = $('#news'); box.innerHTML = '';
  for (const n of NEWS) {
    box.append(h('div', { class: 'news-card' }, h('span', { class: 'when', text: t(`news.${n}.when`) }),
      h('b', { text: t(`news.${n}.title`) }), h('p', { text: t(`news.${n}.body`) })));
  }
}
function renderQuick() {
  const box = $('#quick-servers'); box.innerHTML = '';
  const favs = allServers().filter((s) => (settings.favorites || []).includes(s.host));
  const recent = (settings.recentServers || []).filter((r) => !favs.some((f) => f.host === r.host));
  const list = [...favs, ...recent, ...FEATURED.filter((f) => !favs.some((x) => x.host === f.host) && !recent.some((x) => x.host === f.host))].slice(0, 4);
  for (const s of list) {
    const st = statusCache[s.host];
    const row = h('div', { class: 'quick-row' }, serverIcon(s),
      h('div', { class: 'meta' }, h('b', { text: s.name }),
        st ? liveLabel(st) : h('small', { text: s.host })));
    row.append(h('button', { class: 'btn small primary', text: t('servers.join'), onclick: () => joinServer(s) }));
    box.append(row);
  }
}
function updatePlay() {
  const b = $('#play-btn');
  b.disabled = playing;
  b.classList.toggle('is-playing', playing);
  $('.status')?.classList.toggle('busy', playing);
  $('.play-label', b).textContent = playing ? t('home.playing') : t('home.play');
}
$('#play-btn').addEventListener('click', () => launch());

async function launch() {
  if (playing) return toast(t('error.already_running'));
  if (!activeAccount()) { toast(t('error.no_account'), true); return login(); }
  playing = true; updatePlay();
  if (currentView !== 'home') showView('home');
  // Game Boost (Windows, opt-in): l'utente sceglie quali app chiudere prima che parta il gioco
  if (GameBoost.supported && settings.gameBoost) { setStatus('gameboost.status', {}, 0); await GameBoost.beforeLaunch(); }
  $('#log-lines').textContent = '';
  setStatus('status.preparing', {}, 0);
  const res = await A.launch({ profileId: profile().id });
  if (!res.ok && res.error === 'offline_password') { playing = false; updatePlay(); setStatus('status.ready', {}, 0); return askOfflinePassword({ uuid: res.uuid, name: res.name }, launch); }
  if (!res.ok) { playing = false; updatePlay(); setStatus('status.ready', {}, 0); toast(errorText(res.error), true); }
  else if (res.offline) toast(t('status.offline'));
}
A.onProgress(({ key, percent, extra }) => {
  playing = true; updatePlay();
  setStatus(`status.${key}`, { p: percent, extra: extra || '' }, percent);
});
A.onClosed(async () => {
  playing = false; updatePlay(); setStatus('status.closed', {}, 0);
  settings = await A.getSettings(); renderHome();
});
A.onLog((line) => {
  const pre = $('#log-lines');
  pre.textContent += line + '\n';
  if (pre.textContent.length > 60000) pre.textContent = pre.textContent.slice(-40000);
  pre.scrollTop = pre.scrollHeight;
});
$('#log-clear').onclick = () => { $('#log-lines').textContent = ''; };

// ---------- Anti-crash: mod incompatibili tolte da sole ----------
if (A.onModsFixed) A.onModsFixed(({ removed = [], relaunch } = {}) => {
  const names = removed.map((r) => String(r.file || '').replace(/\.jar$/i, '')).slice(0, 3).join(', ');
  if (removed.some((r) => r.reason === 'polyfrost')) return toast(t('modfix.polyfrost', { n: removed.length, names }));
  toast(t(relaunch ? 'modfix.relaunch' : 'modfix.removed', { n: removed.length, names }));
});

// ---------- Crash ----------
A.onCrash(({ code, tail }) => {
  playing = false; updatePlay(); setStatus('status.crashed', { code }, 0);
  const pre = h('pre', { class: 'crash-log', text: tail || t('crash.noLog') });
  openModal({
    wide: true,
    head: h('div', { class: 'crash-head' }, h('div', { class: 'crash-ico', html: ICON.alert }),
      h('div', {}, h('h2', { text: t('crash.title') }), h('p', { class: 'muted small', text: t('crash.code', { code }) }))),
    body: [h('p', { class: 'muted small', text: t('crash.hint') }), pre],
    actions: [
      { label: t('crash.copy'), keep: true, run: async () => { await A.copy(tail || ''); toast(t('crash.copied')); } },
      { label: t('crash.openLog'), keep: true, run: () => A.openLog() },
      { label: t('common.close') },
      { label: t('crash.repair'), cls: 'primary', run: repair }
    ]
  });
});
async function repair() {
  if (playing) return;
  playing = true; updatePlay(); showView('home');
  setStatus('status.repair', { p: 0 }, 0);
  const res = await A.repair();
  if (!res.ok) { playing = false; updatePlay(); setStatus('status.ready', {}, 0); toast(errorText(res.error), true); }
}

// ---------- PROFILI ----------
async function selectProfile(id) {
  settings = await A.setSettings({ selectedProfile: id });
  renderHome(); renderProfiles(); renderMods();
}
function renderProfiles() {
  const grid = $('#profile-grid'); grid.innerHTML = '';
  for (const p of settings.profiles) {
    const on = p.id === settings.selectedProfile;
    const enabled = ALL_MODS.filter((s) => p.mods[s]).length + (p.extraMods || []).length;
    const acc = p.accountUuid && accounts.list.find((a) => a.uuid === p.accountUuid);
    const card = h('div', { class: 'profile-card' + (on ? ' on' : '') },
      on ? h('span', { class: 'active-pill', text: t('profiles.active') }) : null,
      h('div', { class: 'top' }, h('div', { class: 'p-ico', style: `--pc:${p.color}`, text: initial(p.name) }),
        h('div', { class: 'meta' }, h('b', { text: p.name }), h('small', { text: `Minecraft ${p.version} · ${p.useFabric ? (loaderOf(p.version) === 'legacy-fabric' ? 'Legacy Fabric' : 'Fabric') : 'Vanilla'}` }))),
      h('div', { class: 'p-stats' },
        h('span', { text: `${p.ramMaxGB || settings.ramMaxGB} GB RAM` }),
        h('span', { text: t('profiles.modsCount', { n: p.useFabric ? enabled : 0 }) }),
        ((p.bundles || {})[p.version] || []).length ? h('span', { text: t('profiles.bundlesCount', { n: new Set(((p.bundles || {})[p.version] || []).map((k) => k.split('|')[0])).size }) }) : null,
        acc ? h('span', {}, icon('link'), acc.name) : h('span', { text: t('profiles.anyAccount') })),
      h('div', { class: 'actions' },
        h('button', { class: 'btn ghost', text: t('profiles.edit'), onclick: () => openProfileEditor(p) }),
        on ? h('button', { class: 'btn primary', text: t('home.play'), onclick: () => launch() })
          : h('button', { class: 'btn primary', text: t('profiles.select'), onclick: () => selectProfile(p.id) })));
    grid.append(card);
  }
  grid.append(h('button', { class: 'profile-new', onclick: () => openProfileEditor(null) }, icon('plus'), h('span', { text: t('profiles.new') })));
}
$('#profile-new').onclick = () => openProfileEditor(null);

function openProfileEditor(p) {
  const isNew = !p;
  const draft = p ? JSON.parse(JSON.stringify(p)) : {
    name: '', version: DEFAULT_VERSION, color: COLORS[settings.profiles.length % COLORS.length],
    ramMaxGB: null, useFabric: true, mods: { ...profile().mods }, accountUuid: null
  };
  const name = h('input', { maxlength: 32, value: draft.name, placeholder: t('profiles.namePh') });
  if (!versions.list.some((v) => v.id === draft.version)) draft.version = DEFAULT_VERSION;
  const ver = versionSeg(draft.version, (id) => { draft.version = id; drawRec(); }, { compact: true });
  const sw = h('div', { class: 'swatches' });
  const drawSw = () => { sw.innerHTML = ''; COLORS.forEach((c) => sw.append(h('button', { class: 'swatch' + (c === draft.color ? ' on' : ''), style: `background:${c}`, onclick: () => { draft.color = c; drawSw(); } }))); };
  drawSw();
  const maxRam = Math.max(ramMax(), Math.ceil(draft.ramMaxGB || 0));
  const ramVal = h('b', { text: draft.ramMaxGB ? `${draft.ramMaxGB} GB` : t('profiles.ramGlobal', { n: settings.ramMaxGB }) });
  const ram = h('input', { type: 'range', min: 0, max: maxRam, step: 1, value: draft.ramMaxGB || 0 });
  const recHint = h('small', { class: 'muted small ram-hint' });
  const drawRec = () => {
    const v = draft.ramMaxGB || settings.ramMaxGB, rec = recommendedRam(draft.version);
    recHint.textContent = v > totalGB() * 0.75 ? t('settings.ramWarnHigh') : t('settings.ramRec', { v: draft.version, n: rec });
    recHint.classList.toggle('warn', v > totalGB() * 0.75);
  };
  ram.oninput = () => { draft.ramMaxGB = Number(ram.value) || null; ramVal.textContent = draft.ramMaxGB ? `${draft.ramMaxGB} GB` : t('profiles.ramGlobal', { n: settings.ramMaxGB }); drawRec(); };
  drawRec();
  const accSel = h('select', {}, h('option', { value: '', text: t('profiles.anyAccount') }), accounts.list.map((a) => h('option', { value: a.uuid, text: a.name })));
  accSel.value = draft.accountUuid || '';
  const fabric = h('input', { type: 'checkbox' }); fabric.checked = draft.useFabric !== false;
  const mods = h('div', { class: 'm-mods' }, ALL_MODS.map((slug) => {
    const cb = h('input', { type: 'checkbox' }); cb.checked = !!draft.mods[slug];
    cb.onchange = () => { draft.mods[slug] = cb.checked; };
    return h('label', {}, cb, modName(slug));
  }));
  const actions = [{ label: t('common.cancel') }];
  if (!isNew && settings.profiles.length > 1) actions.unshift({ label: t('profiles.delete'), cls: 'danger', run: () => confirmDeleteProfile(p) });
  actions.push({ label: isNew ? t('profiles.create') : t('common.save'), cls: 'primary', run: async () => {
    const payload = { id: p?.id, name: name.value.trim() || `Profilo ${settings.profiles.length + 1}`, version: draft.version, color: draft.color,
      ramMaxGB: draft.ramMaxGB, useFabric: fabric.checked, mods: draft.mods, accountUuid: accSel.value || null };
    settings = await A.saveProfile(payload);
    renderAll(); toast(isNew ? t('profiles.created') : t('settings.saved'));
  } });
  openModal({
    wide: true, title: isNew ? t('profiles.new') : t('profiles.editTitle'),
    body: [
      h('div', { class: 'm-field' }, h('label', { text: t('profiles.name') }), name),
      h('div', { class: 'm-field' }, h('label', { text: t('home.version') }), ver),
      h('div', { class: 'm-row' }, h('div', { class: 'm-field' }, h('label', { text: t('profiles.color') }), sw),
        h('div', { class: 'm-field' }, h('label', {}, t('settings.ram'), ': ', ramVal), ram, recHint)),
      h('div', { class: 'm-row' }, h('div', { class: 'm-field' }, h('label', { text: t('profiles.account') }), accSel,
        h('small', { class: 'muted small', text: t('profiles.accountHint') })),
        h('div', { class: 'm-field' }, h('label', { text: t('profiles.loader') }), h('label', { class: 'row-gap', style: 'text-transform:none;letter-spacing:0;font-size:13px;color:var(--text);font-weight:500' }, fabric, t('settings.loader')))),
      h('div', { class: 'm-field' }, h('label', { text: t('profiles.mods') }), mods)
    ],
    actions
  });
  setTimeout(() => name.focus(), 30);
}
function confirmDeleteProfile(p) {
  openModal({
    title: t('profiles.deleteTitle'), text: t('profiles.deleteText', { name: p.name }),
    actions: [{ label: t('common.cancel') }, { label: t('profiles.delete'), cls: 'danger', run: async () => {
      settings = await A.deleteProfile(p.id); renderAll();
    } }]
  });
}

// ---------- MOD ----------
$$('#mod-tabs button').forEach((b) => b.addEventListener('click', () => { modTab = b.dataset.tab; renderMods(); }));
function renderMods() {
  if (!settings) return;
  const p = profile();
  $('#mods-for').textContent = t('mods.for', { p: p.name, v: p.version });
  $$('#mod-tabs button').forEach((b) => b.classList.toggle('on', b.dataset.tab === modTab));
  $('#pane-bundles').hidden = modTab !== 'bundles';
  $('#pane-installed').hidden = modTab !== 'installed';
  $('#pane-explore').hidden = modTab !== 'explore';
  $('#pane-packs').hidden = modTab !== 'packs';
  $('#pane-fps').hidden = modTab !== 'fps';
  if (modTab === 'bundles') renderBundles();
  if (modTab === 'fps') FpsBoost.render();
  if (modTab === 'installed') { renderInstalled(); ModBrowser.checkUpdates(); }
  if (modTab === 'explore') explore.run();
  if (modTab === 'packs') { renderPacksInstalled(); packs.run(); }
}
// ---------- Pacchetti Astral ----------
const bundleCache = {};          // versione -> catalogo per l'interfaccia
const bundleOpen = new Set();    // card espanse
let bundleSeq = 0;
function stateToggle(on, { small = false, disabled = false, onClick } = {}) {
  const b = h('button', { class: `state-toggle ${on ? 'on' : 'off'}${small ? ' sm' : ''}`, text: on ? t('bundles.on') : t('bundles.off'),
    title: on ? t('bundles.turnOff') : t('bundles.turnOn'), 'aria-pressed': on ? 'true' : 'false' });
  b.disabled = disabled;
  if (onClick) b.onclick = (e) => { e.stopPropagation(); onClick(); };
  return b;
}
function modIcon(src, title, cls = '') {
  if (!src) return h('div', { class: `noimg ${cls}`.trim(), text: initial(title) });
  const img = h('img', { src, alt: '', loading: 'lazy', class: cls || null });
  img.addEventListener('error', () => img.replaceWith(h('div', { class: `noimg ${cls}`.trim(), text: initial(title) })), { once: true });
  return img;
}
const bundleTitle = (b) => { const k = `bundles.cat.${b.category}`; return t(k) === k ? (b.category || b.name) : t(k); };
const bundleText = (b) => { const k = `bundles.desc.${b.category}`; return t(k) === k ? t('bundles.desc.generic') : t(k); };
async function renderBundles(force = false) {
  const p = profile();
  const grid = $('#bundle-grid');
  if (!p.useFabric) { $('#bundles-sub').textContent = ''; grid.innerHTML = ''; grid.append(h('div', { class: 'empty', text: t('mods.vanillaNote') })); return; }
  let data = !force && bundleCache[p.version];
  if (!data) {
    const my = ++bundleSeq;
    $('#bundles-sub').textContent = t('bundles.loading', { v: p.version });
    grid.innerHTML = ''; grid.append(skeletons(4));
    const r = await A.listBundles({ profileId: p.id, force });
    if (my !== bundleSeq) return;
    if (!r.ok) { grid.innerHTML = ''; grid.append(h('div', { class: 'empty', text: t('bundles.error') })); return; }
    data = bundleCache[r.version] = r;
    if (r.version !== profile().version) return;
  }
  drawBundles(data);
}
function drawBundles(data) {
  const p = profile();
  const loaderName = data.loader === 'legacy-fabric' ? 'Legacy Fabric' : 'Fabric';
  const srcLoader = data.sourceLoader === 'ornithe' ? 'Ornithe' : data.sourceLoader === 'legacy-fabric' ? 'Legacy Fabric' : 'Fabric';
  $('#bundles-sub').textContent = data.exact ? t('bundles.subtitleExact', { v: p.version })
    : srcLoader !== loaderName ? t('bundles.subtitleOtherLoader', { src: data.source || '-', sl: srcLoader, v: p.version, l: loaderName })
    : t('bundles.subtitleMapped', { src: data.source || '-', v: p.version, l: loaderName });
  const selected = new Set(((p.bundles || {})[p.version]) || []);
  const grid = $('#bundle-grid'); grid.innerHTML = '';
  if (!data.bundles.length) { grid.append(h('div', { class: 'empty', text: t('bundles.none', { v: p.version }) })); return; }
  for (const b of data.bundles) {
    const isOn = (f) => selected.has(`${b.key}|${f.pkg}`);
    const taken = b.files.some(isOn);
    const active = b.files.filter(isOn).length;
    const card = h('div', { class: `bundle-card${taken ? ' on' : ''}${b.files.length ? '' : ' empty-b'}${bundleOpen.has(b.key) ? ' open' : ''}` });
    const count = !b.files.length ? t('bundles.noneShort', { v: p.version })
      : taken ? t('bundles.countPartial', { a: active, n: b.files.length }) : t('bundles.count', { n: b.files.length });
    card.append(h('div', { class: 'bundle-head' },
      modIcon(b.icon, bundleTitle(b), 'bundle-ico'),
      h('div', { class: 'bundle-meta' }, h('b', {}, bundleTitle(b), b.enabled ? null : h('span', { class: 'tag legacy', style: 'margin-left:8px;vertical-align:2px', text: t('bundles.optIn') })),
        h('p', { text: bundleText(b) }),
        h('span', { class: 'bundle-count', text: count })),
      stateToggle(taken, { disabled: !b.files.length, onClick: () => setBundle({ type: 'bundle', bundle: b.key, on: !taken }, b) })));
    if (b.files.length) {
      const exp = h('button', { class: 'bundle-expand' }, h('span', { text: bundleOpen.has(b.key) ? t('bundles.hideMods') : t('bundles.showMods', { n: b.files.length }) }), icon('chev'));
      exp.onclick = () => { bundleOpen.has(b.key) ? bundleOpen.delete(b.key) : bundleOpen.add(b.key); drawBundles(data); };
      card.append(exp);
      if (bundleOpen.has(b.key)) {
        const list = h('div', { class: 'bundle-mods' }, b.files.map((f) => h('div', { class: 'bmod' + (isOn(f) ? '' : ' dis') }, modIcon(f.icon, f.title),
          h('div', { class: 'txt' }, h('b', { text: f.title }), h('small', { text: f.description || f.pkg })),
          stateToggle(isOn(f), { small: true, onClick: () => setBundle({ type: 'mod', bundle: b.key, pkg: f.pkg }, b) }))));
        if (b.hiddenCount) list.append(h('div', { class: 'muted small', style: 'padding:8px', text: t('bundles.hidden', { n: b.hiddenCount }) }));
        card.append(list);
      }
    }
    grid.append(card);
  }
}
async function setBundle(action, b) {
  const p = profile();
  const r = await A.setBundle({ profileId: p.id, ...action });
  if (!r.ok) return toast(errorText(r.error), true);
  settings = r.settings;
  const data = bundleCache[profile().version];
  if (data) drawBundles(data);
  if (action.type === 'bundle') toast(t(action.on ? 'bundles.enabledToast' : 'bundles.disabledToast', { name: bundleTitle(b) }));
  renderProfiles();
}
$('#bundles-refresh').onclick = () => { delete bundleCache[profile().version]; renderBundles(true); };

function renderInstalled() {
  const p = profile();
  const box = $('#mods-list'); box.innerHTML = '';
  const legacy = loaderOf(p.version) === 'legacy-fabric';
  if (!p.useFabric) box.append(h('div', { class: 'empty', text: t('mods.vanillaNote') }));
  for (const [cat, slugs] of Object.entries(MOD_CATS)) {
    box.append(h('h3', { text: t(`mods.cat.${cat}`) }));
    const cols = h('div', { class: 'mod-cols' });
    for (const slug of slugs) {
      let available = legacy ? LEGACY_ONLY.includes(slug) : !LEGACY_ONLY.includes(slug);
      if (slug === 'astral-hud') available = HUD_VERSIONS.includes(p.version);
      if (slug === 'fps-boost-mode') available = true;   // vale per tutte le versioni (impostazioni di gioco)
      const cb = h('input', { type: 'checkbox' }); cb.checked = !!p.mods[slug]; cb.disabled = !p.useFabric;
      cb.onchange = () => saveProfile({ mods: { [slug]: cb.checked } });
      cols.append(h('div', { class: 'mod-item' + (available ? '' : ' na') },
        h('div', { class: 'txt' }, h('b', { text: modName(slug) }), h('small', { text: available ? modDesc(slug) : t('mods.notForVersion', { v: p.version }) })),
        h('label', { class: 'switch' }, cb, h('span'))));
    }
    box.append(cols);
  }
  const ex = $('#extra-list'); ex.innerHTML = '';
  const extra = p.extraMods || [];
  if (!extra.length) ex.append(h('div', { class: 'empty' }, t('mods.noExtra'), ' ', h('button', { class: 'link-btn', text: t('mods.tab.explore'), onclick: () => { modTab = 'explore'; renderMods(); } })));
  const cols = h('div', { class: 'mod-cols' });
  for (const m of extra) {
    const src = m.source === 'curseforge' || /^cf:/.test(m.projectId) ? 'curseforge' : 'modrinth';
    const pinnedElsewhere = src === 'curseforge' && m.mcVersion && m.mcVersion !== p.version;
    const up = ModBrowser.updateFor(m.projectId);
    const sub = pinnedElsewhere ? t('mb.pinnedOther', { v: m.mcVersion }) : m.dependency ? t('mods.isDependency') : (m.filename || m.slug);
    cols.append(h('div', { class: 'mod-item extra-item' + (pinnedElsewhere ? ' na' : '') },
      modIcon(m.icon, m.title || m.slug, 'ex-ico'),
      h('div', { class: 'txt' }, h('b', {}, m.title || m.slug, up ? h('span', { class: 'tag latest', text: t('mb.updateTag') }) : null), h('small', { text: sub })),
      ModBrowser.srcBadge(src),
      up ? h('button', { class: 'btn small primary', text: t('mb.update'), onclick: (e) => ModBrowser.install({ id: m.projectId, source: src, title: m.title || m.slug }, e.currentTarget, true) }) : null,
      h('button', { class: 'icon-btn', title: t('mods.uninstall'), html: ICON.trash, onclick: async () => {
        const r = await A.modUninstall({ profileId: p.id, projectId: m.projectId });
        if (r.ok) { settings = r.settings; renderInstalled(); renderProfiles(); toast(t('mods.removed', { name: m.title })); } else toast(errorText(r.error), true);
      } })));
  }
  ex.append(cols);
}

// Ricerca Modrinth riutilizzabile per mod e resource pack
function makeSearch({ input, results, type }) {
  let timer = null; let seq = 0; let lastKey = '';
  const run = async (force = false) => {
    const p = profile();
    const key = `${p.id}|${p.version}|${input.value.trim()}|${window.i18n.lang}`;
    if (!force && key === lastKey && results.childElementCount) return;
    lastKey = key;
    const my = ++seq;
    results.innerHTML = ''; results.append(skeletons(6));
    const r = await A.searchModrinth({ profileId: p.id, query: input.value.trim(), type });
    if (my !== seq) return;
    results.innerHTML = '';
    if (!r.ok) { results.append(h('div', { class: 'empty', text: t('mods.searchError') })); return; }
    if (!r.hits.length) { results.append(h('div', { class: 'empty', text: t('common.noResults') })); return; }
    const installed = new Set((profile().extraMods || []).map((m) => m.projectId));
    for (const hit of r.hits) {
      const already = type === 'mod' && installed.has(hit.id);
      const btn = h('button', { class: 'btn small ' + (already ? 'ghost' : 'primary'), text: already ? t('mods.installed') : t('mods.install') });
      btn.disabled = already;
      btn.onclick = () => askInstall(hit, type, btn);
      results.append(h('div', { class: 'result' },
        hit.icon ? h('img', { src: hit.icon, alt: '', loading: 'lazy' }) : h('div', { class: 'noimg', text: initial(hit.title) }),
        h('div', { class: 'body' }, h('b', { text: hit.title }), h('span', { class: 'by', text: t('mods.by', { a: hit.author }) }),
          h('p', { text: hit.description }),
          h('div', { class: 'foot' }, h('small', { class: 'dl' }, icon('download'), fmtNum(hit.downloads)), btn))));
    }
  };
  input.addEventListener('input', () => { clearTimeout(timer); timer = setTimeout(() => run(true), 350); });
  return { run };
}
const packs = makeSearch({ input: $('#packs-q'), results: $('#packs-results'), type: 'resourcepack' });

// ---------- Browser mod v1.5: Modrinth / CurseForge, filtri, dettagli, aggiornamenti ----------
const DISCORD_URL = 'https://discord.gg/xtnah3SAXJ';
const MB_CATS = ['optimization', 'utility', 'library', 'decoration', 'equipment', 'social', 'storage', 'technology', 'worldgen', 'adventure', 'game-mechanics'];
const SRC_NAME = { modrinth: 'Modrinth', curseforge: 'CurseForge' };
const loaderLabel = (l) => (l === 'legacy-fabric' ? 'Legacy Fabric' : 'Fabric');
function relTime(iso) {
  const d = Date.parse(iso || ''); if (!d) return '';
  const days = Math.round((d - Date.now()) / 86400e3);
  const rtf = new Intl.RelativeTimeFormat(window.i18n.lang === 'it' ? 'it' : 'en', { numeric: 'auto' });
  if (Math.abs(days) < 1) return rtf.format(0, 'day');
  if (Math.abs(days) < 30) return rtf.format(days, 'day');
  if (Math.abs(days) < 365) return rtf.format(Math.round(days / 30), 'month');
  return rtf.format(Math.round(days / 365), 'year');
}
const catLabel = (c) => { const k = `mb.cat.${c}`; return t(k) === k ? String(c).replace(/-/g, ' ') : t(k); };
function srcBadge(src) { return h('span', { class: `src-badge ${src === 'curseforge' ? 'cf' : 'mr'}` }, h('i', { class: `src-dot ${src === 'curseforge' ? 'cf' : 'mr'}` }), SRC_NAME[src] || 'Modrinth'); }
// Selettore versione compatto (3 versioni) per il browser e FPS Boost: cambia la versione del profilo come in Home
function miniVersionSeg(current, onPick) {
  const seg = h('div', { class: 'seg mini-ver', role: 'radiogroup', 'aria-label': t('home.version') });
  for (const v of versions.list) {
    const b = h('button', { type: 'button', class: v.id === current ? 'on' : null, role: 'radio', 'aria-checked': v.id === current ? 'true' : 'false', text: v.id });
    b.onclick = () => { if (v.id !== current) onPick(v.id); };
    seg.append(b);
  }
  return seg;
}
const ModBrowser = (() => {
  const st = { source: 'modrinth', sort: 'relevance', cat: '', offset: 0, total: 0, seq: 0, key: '', avail: { modrinth: true, curseforge: null }, updates: [], hits: [] };
  const input = $('#explore-q'); const results = $('#explore-results');
  let timer = null;
  const p = () => profile();
  const installedMap = () => new Map((p().extraMods || []).map((m) => [m.projectId, m]));
  const updateFor = (id) => st.updates.find((u) => u.projectId === id);

  async function checkSources() {
    const r = await A.modSources();
    st.avail = { modrinth: true, curseforge: !!(r && r.ok && r.curseforge) };
    drawSourceSeg();
  }
  function drawSourceSeg() {
    $$('#src-seg button').forEach((b) => { b.classList.toggle('on', b.dataset.src === st.source); b.setAttribute('aria-selected', b.dataset.src === st.source ? 'true' : 'false'); });
    const soon = $('#cf-soon'); soon.hidden = st.avail.curseforge !== false; soon.textContent = t('mb.soon');
    const cat = $('#explore-cat');
    cat.hidden = st.source !== 'modrinth';
  }
  function drawTarget() {
    const pr = p(); const box = $('#mb-target'); box.innerHTML = '';
    box.append(h('span', { class: 'mb-target-lbl' }, h('span', { class: 'dot', style: `background:${pr.color}` }), h('b', { text: pr.name }), h('small', { text: loaderLabel(loaderOf(pr.version)) })),
      miniVersionSeg(pr.version, async (id) => { await setProfileVersion(id); }));
  }
  function drawCats() {
    const sel = $('#explore-cat'); const cur = st.cat;
    sel.innerHTML = '';
    sel.append(h('option', { value: '', text: t('mb.cat.all') }), ...MB_CATS.map((c) => h('option', { value: c, text: catLabel(c) })));
    sel.value = cur;
  }
  function cfUnavailable() {
    results.innerHTML = '';
    results.append(h('div', { class: 'mb-state' },
      h('div', { class: 'mb-state-ico', html: ICON.cube }),
      h('b', { text: t('mb.cfSoonTitle') }), h('p', { text: t('mb.cfSoonText') }),
      h('button', { class: 'btn primary small', text: t('mb.useModrinth'), onclick: () => setSource('modrinth') })));
    $('#explore-more-wrap').hidden = true;
  }
  function actionBtn(hit) {
    const inst = installedMap().get(hit.id); const up = inst && updateFor(hit.id);
    if (up) return h('button', { class: 'btn small primary', text: t('mb.update'), onclick: (e) => { e.stopPropagation(); install(hit, e.currentTarget, true); } });
    if (inst) {
      const b = h('button', { class: 'btn small ghost mb-installed', title: t('mods.uninstall') }, h('span', { class: 'when-idle' }, icon('check'), t('mods.installed')), h('span', { class: 'when-hover', text: t('mods.uninstall') }));
      b.onclick = (e) => { e.stopPropagation(); uninstall(hit); };
      return b;
    }
    return h('button', { class: 'btn small primary', text: t('mods.install'), onclick: (e) => { e.stopPropagation(); install(hit, e.currentTarget); } });
  }
  function card(hit) {
    const inst = installedMap().get(hit.id);
    const el = h('div', { class: 'result mb-card' + (inst ? ' is-installed' : ''), tabindex: '0', role: 'button', 'aria-label': hit.title },
      modIcon(hit.icon, hit.title),
      h('div', { class: 'body' },
        h('div', { class: 'mb-title' }, h('b', { text: hit.title }), updateFor(hit.id) ? h('span', { class: 'tag latest', text: t('mb.updateTag') }) : null),
        h('span', { class: 'by', text: hit.author ? t('mods.by', { a: hit.author }) : SRC_NAME[hit.source] }),
        h('p', { text: hit.description }),
        h('div', { class: 'mb-chips' }, (hit.categories || []).slice(0, 2).map((c) => h('span', { class: 'mb-chip', text: catLabel(c) }))),
        h('div', { class: 'foot' },
          h('div', { class: 'mb-meta' }, h('small', { class: 'dl', title: t('mb.downloads') }, icon('download'), fmtNum(hit.downloads)),
            hit.updated ? h('small', { class: 'dl', title: t('mb.updated') }, icon('refresh'), relTime(hit.updated)) : null),
          actionBtn(hit))));
    el.onclick = () => openDetail(hit);
    el.onkeydown = (e) => { if (e.key === 'Enter' && e.target === el) openDetail(hit); };
    return el;
  }
  async function run(force = false, append = false) {
    if (!settings) return;
    const pr = p();
    drawSourceSeg(); drawTarget();
    if (!$('#explore-cat').options.length) drawCats();
    const key = `${pr.id}|${pr.version}|${st.source}|${st.sort}|${st.cat}|${input.value.trim()}|${window.i18n.lang}`;
    if (!force && !append && key === st.key && results.childElementCount) return;
    st.key = key;
    if (!pr.useFabric) { results.innerHTML = ''; results.append(h('div', { class: 'empty', text: t('mods.vanillaNote') })); return; }
    if (st.source === 'curseforge' && st.avail.curseforge === null) await checkSources();
    if (st.source === 'curseforge' && st.avail.curseforge === false) return cfUnavailable();
    const my = ++st.seq;
    if (!append) { st.offset = 0; st.hits = []; results.innerHTML = ''; results.append(skeletons(6)); }
    const more = $('#explore-more'); more.disabled = true;
    const r = await A.modSearch({ profileId: pr.id, source: st.source, query: input.value.trim(), type: 'mod', sort: st.sort === 'relevance' && !input.value.trim() ? 'downloads' : st.sort, category: st.cat, offset: st.offset });
    if (my !== st.seq) return;
    more.disabled = false;
    if (!append) results.innerHTML = '';
    if (!r.ok) {
      if (st.source === 'curseforge' && /cf_unavailable/.test(r.error || '')) { st.avail.curseforge = false; drawSourceSeg(); return cfUnavailable(); }
      results.append(h('div', { class: 'empty', text: t(st.source === 'curseforge' ? 'mb.cfError' : 'mods.searchError') })); return;
    }
    if (st.source === 'curseforge') { st.avail.curseforge = true; drawSourceSeg(); }
    if (!r.hits.length && !append) { results.append(h('div', { class: 'empty', text: t('common.noResults') })); $('#explore-more-wrap').hidden = true; return; }
    st.total = r.total; st.offset += r.hits.length; st.hits.push(...r.hits);
    for (const hit of r.hits) results.append(card(hit));
    $('#explore-more-wrap').hidden = !(st.offset < st.total && r.hits.length > 0);
  }
  function redraw() { results.innerHTML = ''; for (const hit of st.hits) results.append(card(hit)); }
  function setSource(src) {
    if (src === st.source) return;
    st.source = src; st.cat = src === 'modrinth' ? st.cat : '';
    drawSourceSeg(); run(true);
  }
  // Aggiornamenti delle mod installate dal browser (per il profilo/versione attivi)
  async function checkUpdates() {
    const pr = p();
    if (!(pr.extraMods || []).some((m) => !m.dependency && m.filename)) { st.updates = []; drawUpdates(); return; }
    const r = await A.modUpdates({ profileId: pr.id });
    st.updates = r && r.ok && r.version === profile().version ? r.updates : [];
    drawUpdates();
    if (modTab === 'explore') redraw();
    if (modTab === 'installed') renderInstalled();
  }
  function drawUpdates() {
    const box = $('#mb-updates'); box.innerHTML = '';
    box.hidden = !st.updates.length;
    if (!st.updates.length) return;
    box.append(h('span', { class: 'mb-up-ico', html: ICON.refresh }), h('div', { class: 'mb-up-txt' }, h('b', { text: t('mb.updatesTitle', { n: st.updates.length }) }),
      h('small', { text: st.updates.slice(0, 3).map((u) => (installedMap().get(u.projectId) || {}).title || u.to).join(', ') })),
    h('button', { class: 'btn small primary', text: t('mb.updateAll'), onclick: (e) => updateAll(e.currentTarget) }));
  }
  async function updateAll(btn) {
    btn.disabled = true; btn.textContent = t('mods.installing');
    let n = 0;
    for (const u of [...st.updates]) {
      const m = installedMap().get(u.projectId);
      const r = await A.modInstall({ profileId: p().id, source: u.source, projectId: u.projectId, type: 'mod' });
      if (r.ok) { n++; if (r.settings) settings = r.settings; st.updates = st.updates.filter((x) => x.projectId !== u.projectId); }
      else toast(`${m ? m.title : u.to}: ${errorText(r.error)}`, true);
    }
    drawUpdates(); redraw(); if (modTab === 'installed') renderInstalled();
    if (n) toast(t('mb.updatedToast', { n }));
  }
  async function uninstall(hit) {
    const r = await A.modUninstall({ profileId: p().id, projectId: hit.id });
    if (!r.ok) return toast(errorText(r.error), true);
    settings = r.settings; st.updates = st.updates.filter((u) => u.projectId !== hit.id);
    redraw(); drawUpdates(); renderProfiles(); toast(t('mods.removed', { name: hit.title }));
  }
  function planList(items, src) {
    return h('div', { class: 'dep-list' }, items.map((i) => h('div', { class: 'dep' },
      h('span', { class: 'tag ' + (i.dependency ? 'legacy' : 'latest'), text: i.provided ? t('mb.provided') : i.dependency ? t('mods.dep') : 'Mod' }),
      h('span', { class: 'lbl', text: i.title }), h('small', { text: i.provided ? t('mb.providedHint') : (i.filename || '') }),
      i.source && i.source !== src ? srcBadge(i.source) : null)));
  }
  async function install(hit, btn, isUpdate = false) {
    const pr = p();
    const old = btn ? btn.innerHTML : '';
    if (btn) { btn.disabled = true; btn.textContent = '…'; }
    const plan = await A.modPlan({ profileId: pr.id, source: hit.source, projectId: hit.id, type: 'mod' });
    if (btn) { btn.disabled = false; btn.innerHTML = old; }
    if (!plan.ok) return toast(errorText(plan.error), true);
    const deps = plan.items.filter((i) => i.dependency && !i.provided);
    const doInstall = async () => {
      if (btn) { btn.disabled = true; btn.textContent = t('mods.installing'); }
      const r = await A.modInstall({ profileId: pr.id, source: hit.source, projectId: hit.id, type: 'mod' });
      if (!r.ok) { if (btn) { btn.disabled = false; btn.innerHTML = old; } return toast(errorText(r.error), true); }
      if (r.settings) settings = r.settings;
      st.updates = st.updates.filter((u) => u.projectId !== hit.id);
      redraw(); drawUpdates(); renderProfiles(); if (modTab === 'installed') renderInstalled();
      toast(isUpdate ? t('mb.updatedOne', { name: hit.title }) : t('mods.installedToast', { name: hit.title, n: r.items.filter((i) => !i.provided).length - 1 }));
    };
    if (isUpdate && !deps.length) return doInstall();
    openModal({
      title: t(isUpdate ? 'mb.updateTitle' : 'mods.confirmTitle', { name: hit.title }),
      text: deps.length ? t('mods.depsText', { n: deps.length, v: plan.version }) : t('mods.noDepsText', { v: plan.version, p: pr.name }),
      body: [planList(plan.items, hit.source)],
      actions: [{ label: t('common.cancel') }, { label: deps.length ? t('mods.installAll', { n: deps.length + 1 }) : (isUpdate ? t('mb.update') : t('mods.install')), cls: 'primary', run: doInstall }]
    });
  }
  async function openDetail(hit) {
    const pr = p();
    const actions = h('div', { class: 'mb-d-actions' });
    const depsBox = h('div', { class: 'mb-d-deps' }, h('div', { class: 'skel skel-l2', style: 'width:60%' }));
    const drawActions = () => {
      actions.innerHTML = '';
      if (hit.url) actions.append(h('button', { class: 'btn ghost', onclick: () => A.openExternal(hit.url) }, icon('open'), h('span', { text: t('mb.openPage', { s: SRC_NAME[hit.source] }) })));
      const inst = installedMap().get(hit.id); const up = inst && updateFor(hit.id);
      if (inst) actions.append(h('button', { class: 'btn ghost danger-text', text: t('mods.uninstall'), onclick: async () => { closeModal(); await uninstall(hit); } }));
      if (up || !inst) actions.append(h('button', { class: 'btn primary', text: up ? t('mb.update') : t('mods.install'), onclick: () => { closeModal(); install(hit, null, !!up); } }));
    };
    drawActions();
    const inst = installedMap().get(hit.id);
    const head = h('div', { class: 'mb-d-head' }, modIcon(hit.icon, hit.title, 'mb-d-ico'),
      h('div', { class: 'mb-d-meta' }, h('div', { class: 'mb-d-titlerow' }, h('h2', { text: hit.title }), srcBadge(hit.source)),
        h('span', { class: 'by', text: hit.author ? t('mods.by', { a: hit.author }) : '' }),
        h('div', { class: 'mb-d-stats' },
          h('span', {}, icon('download'), h('b', { text: fmtNum(hit.downloads) }), ' ', t('mb.downloadsShort')),
          hit.updated ? h('span', {}, icon('refresh'), relTime(hit.updated)) : null,
          inst ? h('span', { class: 'ok' }, icon('check'), t('mods.installed')) : null)));
    const compat = h('div', { class: 'mb-d-compat' }, icon('check'), h('span', { text: t('mb.compat', { v: pr.version, l: loaderLabel(loaderOf(pr.version)), p: pr.name }) }));
    openModal({ wide: true, head,
      body: [h('p', { class: 'mb-d-desc', text: hit.description || '' }),
        (hit.categories || []).length ? h('div', { class: 'mb-chips' }, hit.categories.map((c) => h('span', { class: 'mb-chip', text: catLabel(c) }))) : null,
        compat, h('h3', { class: 'mb-d-h', text: t('mb.filesTitle') }), depsBox, actions].filter(Boolean),
      actions: [] });
    $('#modal-box .m-actions').remove();
    const plan = await A.modPlan({ profileId: pr.id, source: hit.source, projectId: hit.id, type: 'mod' });
    depsBox.innerHTML = '';
    if (!plan.ok) depsBox.append(h('div', { class: 'mb-d-err' }, icon('alert'), h('span', { text: errorText(plan.error) })));
    else {
      const main = plan.items.find((i) => !i.dependency);
      if (main && main.versionNumber) compat.append(h('small', { text: main.versionNumber }));
      depsBox.append(planList(plan.items, hit.source));
      if (!plan.items.some((i) => i.dependency)) depsBox.append(h('small', { class: 'muted small', text: t('mb.noDeps') }));
    }
  }
  // eventi
  $$('#src-seg button').forEach((b) => b.addEventListener('click', () => setSource(b.dataset.src)));
  input.addEventListener('input', () => { clearTimeout(timer); timer = setTimeout(() => run(true), 350); });
  $('#explore-sort').onchange = (e) => { st.sort = e.target.value; run(true); };
  $('#explore-cat').onchange = (e) => { st.cat = e.target.value; run(true); };
  $('#explore-more').onclick = () => run(false, true);
  window.i18n.onChange(() => { drawCats(); drawSourceSeg(); drawUpdates(); });
  return { run: (force) => { run(force); checkUpdates(); if (st.avail.curseforge === null) checkSources(); }, checkUpdates, updateFor, get updates() { return st.updates; }, install, srcBadge };
})();
const explore = ModBrowser;

// ---------- FPS Boost: mod di performance (perf-mods.json) per la versione del profilo ----------
const FpsBoost = (() => {
  let data = null; let seq = 0;
  async function load() {
    const my = ++seq;
    const r = await A.fpsBoost.get({ profileId: profile().id });
    if (my !== seq) return data;
    data = r && r.ok ? r : null;
    drawChip();
    return data;
  }
  function drawChip() {
    const chip = $('#fps-chip'); if (!chip) return;
    const on = !!(data && data.on && data.available);
    chip.classList.toggle('on', on); chip.setAttribute('aria-pressed', on ? 'true' : 'false');
    chip.disabled = !!(data && !data.available) || !profile().useFabric;
    $('#fps-chip-state').textContent = data && !data.available ? t('fps.na') : on ? t('bundles.on') : t('bundles.off');
    chip.title = data && !data.available ? t('fps.naHint', { v: profile().version }) : t('fps.chipHint');
  }
  async function set(patch) {
    const r = await A.fpsBoost.set({ profileId: profile().id, ...patch });
    if (!r.ok) { toast(errorText(r.error), true); return; }
    settings = r.settings; data = { ...data, ...r }; drawChip();
    if (modTab === 'fps' && currentView === 'mods') draw();
    if (typeof patch.on === 'boolean') toast(t(patch.on ? 'fps.onToast' : 'fps.offToast', { v: profile().version }));
  }
  async function render() {
    const box = $('#fps-body');
    box.innerHTML = ''; box.append(skeletons(2));
    await load(); draw();
  }
  function draw() {
    const box = $('#fps-body'); box.innerHTML = '';
    const pr = profile();
    if (!pr.useFabric) { box.append(h('div', { class: 'empty', text: t('mods.vanillaNote') })); return; }
    const d = data || { available: false, mods: [], on: false };
    const on = d.on && d.available;
    const sw = h('label', { class: 'switch big' }, Object.assign(h('input', { type: 'checkbox', 'aria-label': t('fps.title') }), { checked: on, disabled: !d.available,
      onchange: (e) => set({ on: e.target.checked }) }), h('span'));
    const req = d.mods.filter((m) => !m.optional); const opt = d.mods.filter((m) => m.optional);
    box.append(h('div', { class: 'fps-hero' + (on ? ' on' : '') },
      h('div', { class: 'fps-hero-ico', html: '<svg viewBox="0 0 24 24"><path d="M13 3.5 5.5 13.5H12l-1 7 7.5-10H12z"/></svg>' }),
      h('div', { class: 'fps-hero-txt' }, h('div', { class: 'fps-hero-title' }, h('h3', { text: t('fps.title') }), h('span', { class: 'tag ' + (on ? 'latest' : 'legacy'), text: on ? t('fps.active') : t('fps.inactive') })),
        h('p', { text: d.available ? t('fps.text', { v: pr.version, l: loaderLabel(d.loader || loaderOf(pr.version)) }) : t('fps.naHint', { v: pr.version }) }),
        h('div', { class: 'fps-facts' },
          h('span', {}, icon('cube'), t('fps.countMods', { n: d.mods.filter((m) => m.enabled).length })),
          h('span', {}, icon('check'), t('fps.verified')),
          h('span', {}, icon('download'), 'Modrinth'))),
      h('div', { class: 'fps-hero-side' }, miniVersionSeg(pr.version, async (id) => { await setProfileVersion(id); render(); }), sw)));
    if (d.vulkan && on) box.append(h('div', { class: 'fps-note' }, icon('alert'), h('span', { text: t('fps.vulkanNote') })));
    if (d.available) {
      const row = (m) => {
        const cb = h('input', { type: 'checkbox', 'aria-label': m.name }); cb.checked = m.enabled; cb.disabled = !m.optional || !on;
        cb.onchange = () => set({ mod: m.modrinthId, value: cb.checked });
        return h('div', { class: 'mod-item fps-mod' + (on ? '' : ' dim') }, modIcon(m.icon, m.name, 'ex-ico'),
          h('div', { class: 'txt' }, h('b', {}, m.name, m.optional ? null : h('span', { class: 'tag legacy', text: t('fps.core') })),
            h('small', { text: modDescFor(m) })),
          m.optional ? h('label', { class: 'switch' }, cb, h('span')) : h('span', { class: 'fps-lock', title: t('fps.coreHint'), html: ICON.lock }));
      };
      const rec = opt.filter((m) => m.defaultOn); const other = opt.filter((m) => !m.defaultOn);
      if (req.length) { box.append(h('h3', { text: t('fps.coreTitle') })); box.append(h('div', { class: 'mod-cols' }, req.map(row))); }
      if (rec.length) { box.append(h('h3', { text: t('fps.recTitle') })); box.append(h('div', { class: 'mod-cols' }, rec.map(row))); }
      if (other.length) { box.append(h('h3', { text: t('fps.optTitle') })); box.append(h('div', { class: 'mod-cols' }, other.map(row))); }
    }
    // impostazioni grafiche consigliate (la vecchia "FPS Boost Mode", chiave profilo fps-boost-mode)
    const gcb = h('input', { type: 'checkbox' }); gcb.checked = !!pr.mods['fps-boost-mode'];
    gcb.onchange = async () => { await saveProfile({ mods: { 'fps-boost-mode': gcb.checked } }); };
    box.append(h('h3', { text: t('fps.settingsTitle') }),
      h('div', { class: 'mod-item' }, h('div', { class: 'txt' }, h('b', { text: modName('fps-boost-mode') }), h('small', { text: modDesc('fps-boost-mode') })), h('label', { class: 'switch' }, gcb, h('span'))));
    box.append(h('p', { class: 'muted small fps-foot', text: t('fps.foot') }));
  }
  // descrizione: quella di perf-mods.json nella lingua dell'interfaccia, poi il testo del launcher, poi quella vera di Modrinth
  const modDescFor = (m) => {
    const lang = window.i18n.lang === 'it' ? 'it' : 'en';
    if (m.description && typeof m.description === 'object' && (m.description[lang] || m.description.en)) return m.description[lang] || m.description.en;
    const k = `fps.mod.${m.modrinthId}`; if (t(k) !== k) return t(k);
    return m.liveDescription || (m.optional ? t('fps.optionalDesc') : t('fps.coreDesc'));
  };
  $('#fps-chip').onclick = async () => { if (!data) await load(); if (data && data.available) set({ on: !data.on }); };
  return { load, render, drawChip };
})();

// ---------- Game Boost (Windows): dialogo all'avvio del gioco ----------
const GameBoost = (() => {
  const supported = A.platform === 'win32' && !!A.gameBoost;
  const catIco = { browser: 'link', media: 'play', launcher: 'cube', chat: 'users', voice: 'users', office: 'page', dev: 'gear', creative: 'brush', download: 'download', sync: 'refresh', other: 'grid' };
  const fmtMem = (b) => (b >= 1e9 ? `${(b / 1024 ** 3).toFixed(1)} GB` : `${Math.max(1, Math.round(b / 1024 ** 2))} MB`);
  function drawChip() {
    const chip = $('#gb-chip'); if (!chip) return;
    chip.hidden = !supported;
    const on = !!(settings && settings.gameBoost);
    chip.classList.toggle('on', on); chip.setAttribute('aria-pressed', on ? 'true' : 'false');
    $('#gb-chip-state').textContent = on ? t('bundles.on') : t('bundles.off');
    chip.title = t('gameboost.chipHint');
  }
  // Prima di lanciare: se attivo, mostra le app da chiudere. Ritorna sempre (anche se l'utente salta o chiude).
  function beforeLaunch() {
    return new Promise(async (resolve) => {
      if (!supported || !settings.gameBoost) return resolve();
      let r; try { r = await A.gameBoost.scan(); } catch { r = null; }
      if (!r || !r.ok || !r.apps || !r.apps.length) return resolve();
      const picked = new Set();
      const total = h('b', { class: 'gb-total' });
      const go = h('button', { class: 'btn primary', type: 'button' });
      const refresh = () => {
        const mem = r.apps.filter((a) => picked.has(a.key)).reduce((s, a) => s + a.memBytes, 0);
        total.textContent = picked.size ? t('gameboost.freed', { m: fmtMem(mem) }) : t('gameboost.none');
        go.textContent = picked.size ? t('gameboost.closeAndPlay', { n: picked.size }) : t('gameboost.playOnly');
        $$('.gb-app', list).forEach((el) => el.classList.toggle('on', picked.has(el.dataset.key)));
      };
      const list = h('div', { class: 'gb-list' }, r.apps.map((a) => {
        const cb = h('input', { type: 'checkbox', 'aria-label': a.label });
        cb.onchange = () => { cb.checked ? picked.add(a.key) : picked.delete(a.key); refresh(); };
        return h('label', { class: 'gb-app', 'data-key': a.key }, cb,
          h('span', { class: 'gb-ico', html: ICON[catIco[a.category]] || ICON.grid }),
          h('span', { class: 'gb-txt' }, h('b', { text: a.label }), h('small', { text: [t(`gameboost.cat.${a.category}`), a.title && a.title !== a.label ? a.title : ''].filter(Boolean).join(' · ') })),
          h('span', { class: 'gb-mem', text: fmtMem(a.memBytes) }));
      }));
      let done = false;
      const finish = () => { if (!done) { done = true; resolve(); } };
      const box = $('#modal-box');
      openModal({ wide: true,
        head: h('div', { class: 'gb-head' }, h('div', { class: 'gb-head-ico', html: '<svg viewBox="0 0 24 24"><path d="M4.5 18.5a8 8 0 1 1 15 0"/><path d="m12 13.5 3.5-4"/><circle cx="12" cy="14" r="1.25"/></svg>' }),
          h('div', {}, h('h2', { text: t('gameboost.title') }), h('p', { class: 'muted small', text: t('gameboost.sub') }))),
        body: [list, h('div', { class: 'gb-foot' }, h('span', { class: 'gb-shield', html: '<svg viewBox="0 0 24 24"><path d="M12 3.5 5 6.5v5c0 4.3 3 7.6 7 9 4-1.4 7-4.7 7-9v-5z"/><path d="m9 12 2 2 4-4"/></svg>' }),
          h('small', { text: t('gameboost.safe') }), total)],
        actions: [{ label: t('gameboost.skip'), run: finish }] });
      const acts = $('.m-actions', box);
      go.onclick = async () => {
        if (!picked.size) { closeModal(); return finish(); }
        go.disabled = true; go.textContent = t('gameboost.closing');
        const c = await A.gameBoost.close({ keys: [...picked] });
        if (c && c.ok && c.still && c.still.length) return askForce(c, finish);
        closeModal();
        if (c && c.ok && c.closed.length) toast(t('gameboost.closedToast', { n: c.closed.length }));
        finish();
      };
      acts.append(go);
      // chiudere il dialogo (Esc / clic fuori) = lancia senza chiudere nulla
      const obs = new MutationObserver(() => { if ($('#modal').hidden) { obs.disconnect(); finish(); } });
      obs.observe($('#modal'), { attributes: true, attributeFilter: ['hidden'] });
      refresh();
    });
  }
  // App che non si sono chiuse (es. restano nell'area di notifica): seconda conferma esplicita per forzare
  function askForce(c, finish) {
    const names = c.still.map((k) => k).join(', ');
    openModal({ title: t('gameboost.stillTitle'), text: t('gameboost.stillText', { names }),
      actions: [{ label: t('gameboost.leaveOpen'), run: finish },
        { label: t('gameboost.force'), cls: 'danger', run: async () => { const f = await A.gameBoost.close({ keys: c.still, force: true }); if (f && f.ok) toast(t('gameboost.closedToast', { n: c.closed.length + f.closed.length })); finish(); } }] });
    const obs = new MutationObserver(() => { if ($('#modal').hidden) { obs.disconnect(); finish(); } });
    obs.observe($('#modal'), { attributes: true, attributeFilter: ['hidden'] });
  }
  if (A.gameBoost && A.gameBoost.onNotice) A.gameBoost.onNotice(({ key }) => toast(t(key)));
  $('#gb-chip').onclick = async () => { await save({ gameBoost: !settings.gameBoost }); drawChip(); bindSettings(); toast(t(settings.gameBoost ? 'gameboost.onToast' : 'gameboost.offToast')); };
  return { supported, beforeLaunch, drawChip };
})();

// ---------- Discord ----------
const openDiscord = () => A.openExternal(DISCORD_URL);
['#discord-side', '#discord-join', '#discord-about'].forEach((s) => { const el = $(s); if (el) el.onclick = openDiscord; });

async function askInstall(hit, type, btn) {
  const p = profile();
  btn.disabled = true; const old = btn.textContent; btn.textContent = '…';
  const plan = await A.planInstall({ profileId: p.id, projectId: hit.id, type });
  btn.disabled = false; btn.textContent = old;
  if (!plan.ok) return toast(errorText(plan.error), true);
  const deps = plan.items.filter((i) => i.dependency);
  openModal({
    title: t(type === 'mod' ? 'mods.confirmTitle' : 'packs.confirmTitle', { name: hit.title }),
    text: deps.length ? t('mods.depsText', { n: deps.length, v: plan.version }) : t('mods.noDepsText', { v: plan.version, p: p.name }),
    body: [h('div', { class: 'dep-list' }, plan.items.map((i) => h('div', { class: 'dep' },
      h('span', { class: 'tag ' + (i.dependency ? 'legacy' : 'latest'), text: i.dependency ? t('mods.dep') : (type === 'mod' ? 'Mod' : 'Pack') }),
      h('span', { class: 'lbl', text: i.title }), h('small', { text: i.filename }))))],
    actions: [{ label: t('common.cancel') }, { label: deps.length ? t('mods.installAll', { n: plan.items.length }) : t('mods.install'), cls: 'primary', run: async () => {
      btn.disabled = true; btn.textContent = t('mods.installing');
      const r = await A.install({ profileId: p.id, projectId: hit.id, type });
      if (!r.ok) { btn.disabled = false; btn.textContent = old; return toast(errorText(r.error), true); }
      if (r.settings) settings = r.settings;
      btn.textContent = t('mods.installed'); btn.className = 'btn small ghost';
      toast(t('mods.installedToast', { name: hit.title, n: r.items.length - 1 }));
      if (type === 'resourcepack') renderPacksInstalled();
    } }]
  });
}
async function renderPacksInstalled() {
  const p = profile();
  const box = $('#packs-installed'); box.innerHTML = '';
  const r = await A.listPacks(p.id);
  if (!r.ok || !r.items.length) { box.append(h('div', { class: 'empty', text: t('packs.none') })); return; }
  for (const name of r.items) {
    box.append(h('div', { class: 'mod-item' }, h('div', { class: 'txt' }, h('b', { text: name.replace(/\.zip$/i, '') }), h('small', { text: name })),
      h('button', { class: 'icon-btn', title: t('screens.delete'), html: ICON.trash, onclick: async () => {
        const d = await A.deletePack(p.id, name); if (!d.ok) toast(errorText(d.error), true); renderPacksInstalled();
      } })));
  }
}
$('#packs-folder').onclick = () => A.openPacksFolder(profile().id);

// ---------- SERVER ----------
const allServers = () => [...FEATURED, ...(settings.servers || [])];
function serverIcon(s) {
  const st = statusCache[s.host];
  if (st && st.icon) return h('img', { class: 'srv-ico srv-img', src: st.icon, alt: '' });
  const hue = [...s.host].reduce((a, c) => a + c.charCodeAt(0), 0) % COLORS.length;
  return h('div', { class: 'srv-ico', style: `--pc:${COLORS[hue]}`, text: initial(s.name) });
}
function liveLabel(st) {
  if (!st) return null;
  return h('span', { class: 'live ' + (st.online ? 'on' : 'off') }, h('i'),
    st.online ? t('servers.liveCount', { n: fmtNum(st.players), max: st.max ? fmtNum(st.max) : '?' }) : t('servers.offline'));
}
async function joinServer(s) {
  await save({ server: { name: s.name, host: s.host, port: s.port || 25565 } });
  renderHome(); launch();
}
async function toggleFav(host) {
  const fav = new Set(settings.favorites || []);
  fav.has(host) ? fav.delete(host) : fav.add(host);
  await save({ favorites: [...fav] }); renderServers(); renderQuick();
}
function serverCard(srv, deletable) {
  const chosen = settings.server && settings.server.host === srv.host;
  const st = statusCache[srv.host];
  const isFav = (settings.favorites || []).includes(srv.host);
  const stat = h('div', { class: 'stat' }, st ? liveLabel(st) : h('span', { text: t('servers.checking') }),
    srv.tag ? ` · ${t(srv.tag)}` : '');
  const acts = h('div', { class: 'acts' },
    h('button', { class: 'icon-btn' + (isFav ? ' fav' : ''), title: t('servers.favorite'), html: ICON.star, onclick: () => toggleFav(srv.host) }),
    h('button', { class: 'btn small ghost', text: chosen ? t('servers.selected') : t('servers.select'), onclick: async () => { await save({ server: { name: srv.name, host: srv.host, port: srv.port || 25565 } }); renderServers(); renderHome(); } }),
    h('button', { class: 'btn small primary', text: t('servers.join'), onclick: () => joinServer(srv) }));
  if (deletable) acts.append(h('button', { class: 'icon-btn', title: t('servers.delete'), html: ICON.trash, onclick: async () => {
    const patch = { servers: settings.servers.filter((s) => s.host !== srv.host), favorites: (settings.favorites || []).filter((f) => f !== srv.host) };
    if (chosen) patch.server = null;
    await save(patch); renderServers(); renderHome();
  } }));
  return h('div', { class: 'server-card' + (chosen ? ' on' : '') }, serverIcon(srv),
    h('div', { class: 'meta' }, h('b', { text: srv.name }), h('span', { class: 'host', text: srv.host + (srv.port && srv.port !== 25565 ? `:${srv.port}` : '') }), stat), acts);
}
function renderServers(refreshStatus = false) {
  if (!settings) return;
  const none = $('#server-none'); none.innerHTML = '';
  none.className = 'dest-none' + (!settings.server ? ' on' : '');
  none.append(h('div', { class: 'srv-ico neutral', html: ICON.cube }),
    h('div', { class: 'meta' }, h('b', { text: t('servers.none') }), h('div', { class: 'muted small', text: t('servers.noneHint') })),
    h('button', { class: 'btn small ' + (!settings.server ? 'ghost' : 'primary'), text: !settings.server ? t('servers.selected') : t('servers.select'),
      onclick: async () => { await save({ server: null }); renderServers(); renderHome(); } }));

  const box = $('#srv-sections'); box.innerHTML = '';
  const favs = allServers().filter((s) => (settings.favorites || []).includes(s.host));
  const recent = (settings.recentServers || []).slice(0, 4);
  const section = (title, list, deletable) => {
    if (!list.length) return;
    box.append(h('h3', { text: title }), h('div', { class: 'server-list' }, list.map((s) => serverCard(s, deletable(s)))));
  };
  const mine = (s) => (settings.servers || []).some((x) => x.host === s.host);
  section(t('servers.favorites'), favs, () => false);
  section(t('servers.recent'), recent, () => false);
  section(t('servers.featured'), FEATURED, () => false);
  box.append(h('h3', { text: t('servers.mine') }));
  if (!(settings.servers || []).length) box.append(h('div', { class: 'empty', text: t('servers.mineEmpty') }));
  else box.append(h('div', { class: 'server-list' }, settings.servers.map((s) => serverCard(s, mine(s)))));

  if (refreshStatus) {
    const hosts = [...new Set([...allServers(), ...recent].map((s) => s.host + (s.port && s.port !== 25565 ? `:${s.port}` : '')))];
    hosts.forEach(async (host) => {
      const st = await A.serverStatus(host);
      statusCache[host.split(':')[0]] = st;
      clearTimeout(renderServers._t);
      renderServers._t = setTimeout(() => { if (currentView === 'servers') renderServers(false); renderQuick(); if (settings.server) renderHome(); }, 120);
    });
  }
}
$('#srv-refresh').onclick = () => renderServers(true);
$('#add-server').addEventListener('submit', async (e) => {
  e.preventDefault();
  const name = $('#srv-name').value.trim();
  const raw = $('#srv-host').value.trim().toLowerCase();
  if (!/^[a-z0-9.-]+(:\d{1,5})?$/.test(raw)) return toast(t('servers.badAddress'), true);
  const [host, port] = raw.split(':');
  const servers = (settings.servers || []).filter((s) => s.host !== host).concat({ name, host, port: port ? Number(port) : 25565 });
  await save({ servers });
  e.target.reset(); renderServers(true); toast(t('servers.added', { name }));
});

// ---------- SCREENSHOT ----------
async function renderScreens() {
  const p = profile();
  const grid = $('#shot-grid'); grid.innerHTML = '';
  $('#screens-sub').textContent = t('screens.for', { p: p.name, v: p.version });
  const r = await A.listScreens(p.id);
  if (!r.ok) { grid.append(h('div', { class: 'empty', text: errorText(r.error) })); return; }
  $('#screens-sub').textContent = t('screens.count', { n: r.items.length, p: p.name, v: p.version });
  if (!r.items.length) { grid.style.display = 'block'; grid.append(h('div', { class: 'empty', text: t('screens.empty') })); return; }
  grid.style.display = '';
  for (const s of r.items) {
    const when = new Date(s.mtime).toLocaleString(window.i18n.lang === 'it' ? 'it-IT' : 'en-US', { dateStyle: 'medium', timeStyle: 'short' });
    const card = h('div', { class: 'shot', title: s.name, onclick: () => A.openScreen(p.id, s.name) },
      h('img', { src: s.url, alt: '', loading: 'lazy' }),
      h('div', { class: 'bar2' }, h('small', { text: when }),
        h('button', { class: 'icon-btn', title: t('screens.open'), html: ICON.open, onclick: (e) => { e.stopPropagation(); A.openScreen(p.id, s.name); } }),
        h('button', { class: 'icon-btn', title: t('screens.delete'), html: ICON.trash, onclick: (e) => {
          e.stopPropagation();
          openModal({ title: t('screens.deleteTitle'), text: s.name, actions: [{ label: t('common.cancel') }, { label: t('screens.delete'), cls: 'danger', run: async () => {
            const d = await A.deleteScreen(p.id, s.name); if (!d.ok) toast(errorText(d.error), true); renderScreens();
          } }] });
        } })));
    grid.append(card);
  }
}
$('#screens-folder').onclick = () => A.openScreensFolder(profile().id);
$('#screens-refresh').onclick = () => renderScreens();

// ---------- IMPOSTAZIONI ----------
// ---------- RAM: memoria di sistema live, consiglio e avvisi ----------
const GB = 1024 ** 3;
const fmtGB = (n) => (Math.round(n * 10) / 10).toLocaleString(window.i18n.lang === 'en' ? 'en' : 'it', { maximumFractionDigits: 1 });
const totalGB = () => (sys.totalBytes ? sys.totalBytes / GB : sys.totalMemGB || 8);
// massimo dello slider: 16 GB, mai oltre la RAM installata (ma non nasconde un valore salvato più alto)
const ramMax = () => Math.max(2, Math.min(16, Math.round(totalGB())));
function recommendedRam(version = profile().version) {
  const t = totalGB(), legacy = /^1\.8/.test(version || '');
  const r = t <= 4.5 ? 2 : t <= 8.5 ? (legacy ? 2 : 3) : t <= 16.5 ? (legacy ? 3 : 4) : t <= 32.5 ? (legacy ? 4 : 6) : (legacy ? 4 : 8);
  return Math.max(1, Math.min(r, Math.floor(t / 2)));
}
const RamMeter = (() => {
  let timer = 0;
  function paint() {
    const el = $('#ram-row'); if (!el || !settings) return;
    const total = totalGB(), free = sys.freeBytes != null ? sys.freeBytes / GB : null;
    const alloc = Number($('#set-ram').value) || settings.ramMaxGB;
    const used = free != null ? Math.max(0, total - free) : 0;
    const pct = (n) => `${Math.max(0, Math.min(100, (n / total) * 100)).toFixed(2)}%`;
    const fit = Math.max(0, Math.min(alloc, total - used));
    $('#ram-seg-used').style.width = pct(used);
    $('#ram-seg-alloc').style.width = pct(fit);
    $('#ram-seg-over').style.width = pct(Math.min(alloc - fit, total));
    $('#ram-l-used').textContent = t('settings.ramUsed', { n: fmtGB(used) });
    $('#ram-l-alloc').textContent = t('settings.ramAlloc', { n: fmtGB(alloc) });
    $('#ram-l-free').textContent = free != null ? t('settings.ramFree', { n: fmtGB(free) }) : '';
    $('#ram-l-total').textContent = t('settings.ramTotal', { n: fmtGB(total) });
    const ver = profile().version, rec = recommendedRam(ver);
    $('#ram-rec').textContent = alloc === rec ? t('settings.ramRecOk', { v: ver }) : t('settings.ramRec', { v: ver, n: rec });
    $('#ram-rec').classList.toggle('ok', alloc === rec);
    $('#ram-apply-rec').hidden = alloc === rec;
    $('#ram-apply-rec').onclick = () => { $('#set-ram').value = rec; $('#ram-value').textContent = fmtGB(rec); paint(); save({ ramMaxGB: rec }); };
    let warn = '', lvl = '';
    if (alloc > total * 0.75) { warn = t('settings.ramWarnHigh'); lvl = 'danger'; }
    else if (free != null && alloc > free) { warn = t('settings.ramWarnFree', { n: fmtGB(free) }); lvl = 'warn'; }
    const w = $('#ram-warn'); w.hidden = !warn; w.className = 'ram-warn ' + lvl; $('#ram-warn-t').textContent = warn;
    el.classList.toggle('over', !!warn);
  }
  async function poll() {
    timer = 0;
    if (currentView !== 'settings' || document.hidden) return;
    try { const m = await A.systemMemory(); if (m && m.totalBytes) { sys.totalBytes = m.totalBytes; sys.freeBytes = m.freeBytes; } } catch {}
    paint();
    timer = setTimeout(poll, 2000);   // aggiornamento live solo mentre Impostazioni è aperta
  }
  const start = () => { if (!timer) poll(); };
  document.addEventListener('visibilitychange', () => { if (!document.hidden) start(); });
  return { paint, start };
})();

function bindSettings() {
  const ram = $('#set-ram');
  ram.max = Math.max(ramMax(), Math.ceil(settings.ramMaxGB));
  ram.value = settings.ramMaxGB; $('#ram-value').textContent = fmtGB(settings.ramMaxGB);
  $('#ram-max-l').textContent = `${ram.max} GB`;
  const fill = () => ram.style.setProperty('--fill', `${((ram.value - ram.min) / (ram.max - ram.min)) * 100}%`);
  fill();
  ram.oninput = () => { $('#ram-value').textContent = fmtGB(Number(ram.value)); fill(); RamMeter.paint(); };
  ram.onchange = () => save({ ramMaxGB: Number(ram.value) });
  RamMeter.paint();
  $('#set-width').value = settings.width; $('#set-height').value = settings.height;
  $('#set-width').onchange = (e) => save({ width: Number(e.target.value) || 1280 }).then(() => { e.target.value = settings.width; });
  $('#set-height').onchange = (e) => save({ height: Number(e.target.value) || 720 }).then(() => { e.target.value = settings.height; });
  const toggles = {
    '#set-fullscreen': 'fullscreen', '#set-maximized': 'startMaximized', '#set-jvm': 'optimizedJvm',
    '#set-gpu': 'disableLauncherGpu', '#set-logs': 'showLogs', '#set-shortcut': 'desktopShortcut', '#set-badges': 'showBadges'
  };
  for (const [sel, key] of Object.entries(toggles)) {
    $(sel).checked = !!settings[key];
    $(sel).onchange = async (e) => {
      const patch = { [key]: e.target.checked };
      if (key === 'fullscreen' && e.target.checked) patch.startMaximized = false;
      if (key === 'startMaximized' && e.target.checked) patch.fullscreen = false;
      await save(patch); bindSettings(); renderHome();
      if (key === 'showBadges') { renderAccounts(); renderFriends(false).catch(() => {}); }
    };
  }
  $('#row-shortcut').hidden = A.platform !== 'win32';
  // Game Boost: solo Windows (nascosto altrove)
  $('#set-gameboost').hidden = !GameBoost.supported;
  const gbMap = { '#set-gameboost-on': 'gameBoost', '#set-gameboost-power': 'gameBoostPowerPlan', '#set-gameboost-discord': 'gameBoostDiscord' };
  for (const [sel, key] of Object.entries(gbMap)) {
    $(sel).checked = !!settings[key];
    $(sel).onchange = async (e) => { await save({ [key]: e.target.checked }); bindSettings(); GameBoost.drawChip(); };
  }
  $$('#set-gameboost .gb-sub').forEach((r) => r.classList.toggle('off', !settings.gameBoost));
  $('#set-gameboost-power').disabled = !settings.gameBoost; $('#set-gameboost-discord').disabled = !settings.gameBoost;
  $('#set-after').value = settings.afterLaunch;
  $('#set-after').onchange = (e) => save({ afterLaunch: e.target.value });
  $('#set-jvm-args').value = settings.customJvmArgs || '';
  $('#set-jvm-args').onchange = (e) => save({ customJvmArgs: e.target.value });
  $('#java-path-val').textContent = settings.javaPath || t('settings.javaAuto');
  $('#game-dir-val').textContent = settings.gameDir || t('settings.gameDirDefault');
  $('#about-version').textContent = sys.version ? `v${sys.version}` : '';
  $('#bg-state').textContent = settings.background ? t('settings.backgroundCustom') : t('settings.backgroundDefault');
  $('#bg-reset').disabled = !settings.background;
  applyBackground();
}
// ---------- Sfondo personalizzato ----------
// Percorso locale -> URL file:// (consentito dalla CSP img-src)
function fileUrl(p) {
  const parts = String(p).replace(/\\/g, '/').split('/').filter((x, i) => x || i === 0);
  const enc = parts.map((seg, i) => (i === 0 && /^[A-Za-z]:$/.test(seg) ? seg : encodeURIComponent(seg)));
  const joined = enc.join('/');
  return 'file://' + (joined.startsWith('/') ? '' : '/') + joined;
}
function applyBackground() {
  const el = $('#bg-custom'); const thumb = $('#bg-thumb');
  const bg = settings && settings.background;
  if (bg) {
    const url = `url("${fileUrl(bg).replace(/"/g, '%22')}")`;
    el.style.backgroundImage = url; thumb.style.backgroundImage = url;
  } else { el.style.backgroundImage = ''; thumb.style.backgroundImage = ''; }
  document.documentElement.classList.toggle('has-custom-bg', !!bg);
}
$('#bg-pick').onclick = async () => {
  const r = await A.pickBackground();
  if (r && r.settings) settings = r.settings;
  bindSettings();
  if (r && r.ok) toast(t('settings.backgroundSet'));
  else if (r && r.error && r.error !== 'cancelled') toast(errorText(r.error), true);
};
$('#bg-reset').onclick = async () => {
  settings = await A.resetBackground(); bindSettings(); toast(t('settings.backgroundResetDone'));
};
$('#java-pick').onclick = async () => { settings = await A.pickJava(); bindSettings(); };
$('#java-reset').onclick = async () => { settings = await A.resetPath('javaPath'); bindSettings(); };
$('#dir-pick').onclick = async () => { settings = await A.pickGameDir(); bindSettings(); };
$('#dir-reset').onclick = async () => { settings = await A.resetPath('gameDir'); bindSettings(); };
$('#logs-folder').onclick = () => A.openLogsFolder();

// ---------- Modale ----------
function openModal({ title, text, head, body = [], actions = [], wide = false }) {
  const box = $('#modal-box');
  box.className = 'modal' + (wide ? ' wide' : '');
  box.innerHTML = '';
  if (head) box.append(head);
  if (title) box.append(h('h2', { text: title }));
  const b = h('div', { class: 'm-body' });
  if (text) b.append(h('p', { class: 'muted', text }));
  b.append(...body);
  box.append(b);
  const acts = h('div', { class: 'm-actions' });
  for (const a of actions) {
    acts.append(h('button', { class: `btn ${a.cls || 'ghost'}`, text: a.label, onclick: async () => {
      if (!a.keep) closeModal();
      if (a.run) await a.run();
    } }));
  }
  box.append(acts);
  $('#modal').hidden = false;
}
function closeModal() { $('#modal').hidden = true; }
$('#modal').addEventListener('mousedown', (e) => { if (e.target.id === 'modal') closeModal(); });

// ---------- Palette Ctrl/Cmd+K ----------
const Palette = (() => {
  let items = []; let hl = 0;
  const input = $('#palette-q'); const list = $('#palette-list');
  function build() {
    const out = [];
    const navIco = { home: 'home', profiles: 'grid', mods: 'cube', servers: 'server', screens: 'image', friends: 'users', settings: 'gear' };
    VIEWS.forEach((v) => out.push({ group: t('palette.pages'), label: t(`nav.${v}`), ico: navIco[v], run: () => showView(v) }));
    out.push({ group: t('palette.actions'), label: t('home.play'), hint: profile().name, ico: 'play', run: () => launch() });
    out.push({ group: t('palette.actions'), label: t('account.addAnother'), ico: 'user', run: () => login() });
    out.push({ group: t('palette.actions'), label: t('profiles.new'), ico: 'plus', run: () => openProfileEditor(null) });
    out.push({ group: t('palette.actions'), label: t('mods.tab.explore'), ico: 'cube', run: () => { modTab = 'explore'; showView('mods'); setTimeout(() => $('#explore-q').focus(), 50); } });
    out.push({ group: t('palette.actions'), label: t('mods.tab.packs'), ico: 'cube', run: () => { modTab = 'packs'; showView('mods'); } });
    out.push({ group: t('palette.actions'), label: t('mods.tab.fps'), hint: profile().version, ico: 'cube', run: () => { modTab = 'fps'; showView('mods'); } });
    out.push({ group: t('palette.actions'), label: t('discord.join'), hint: 'discord.gg', ico: 'users', run: () => openDiscord() });
    if (GameBoost.supported) out.push({ group: t('nav.settings'), label: t('settings.group.gameboost'), ico: 'gear', run: () => { showView('settings'); $('#set-gameboost').scrollIntoView({ behavior: 'smooth', block: 'start' }); } });
    out.push({ group: t('palette.actions'), label: t('mods.tab.bundles'), ico: 'cube', run: () => { modTab = 'bundles'; showView('mods'); } });
    out.push({ group: t('palette.actions'), label: t('screens.openFolder'), ico: 'open', run: () => A.openScreensFolder(profile().id) });
    settings.profiles.forEach((p) => out.push({ group: t('nav.profiles'), label: p.name, hint: p.version, ico: 'grid', run: () => selectProfile(p.id) }));
    allServers().forEach((s) => out.push({ group: t('nav.servers'), label: `${t('servers.join')} ${s.name}`, hint: s.host, ico: 'server', run: () => joinServer(s) }));
    const sets = [
      ['settings.language', '#set-general'], ['settings.background', '#set-general'], ['settings.afterLaunch', '#set-general'], ['settings.ram', '#set-game'],
      ['settings.resolution', '#set-game'], ['settings.maximized', '#set-game'], ['settings.fullscreen', '#set-game'],
      ['settings.jvm', '#set-java'], ['settings.customJvm', '#set-java'], ['settings.javaPath', '#set-java'],
      ['settings.gameDir', '#set-folders'], ['settings.showLogs', '#set-folders']
    ];
    sets.forEach(([k, sel]) => out.push({ group: t('nav.settings'), label: t(k), ico: 'gear', run: () => { showView('settings'); $(sel).scrollIntoView({ behavior: 'smooth', block: 'start' }); } }));
    out.push({ group: t('nav.settings'), label: window.i18n.lang === 'it' ? 'English' : 'Italiano', hint: t('settings.language'), ico: 'gear', run: () => changeLanguage(window.i18n.lang === 'it' ? 'en' : 'it') });
    versions.list.forEach((v) => out.push({ group: t('palette.versions'), label: `Minecraft ${v.id}`, hint: v.tag ? t(`version.tag.${v.tag}`) : '', ico: 'cube', run: () => setProfileVersion(v.id), version: true }));
    return out;
  }
  function draw() {
    const q = input.value.trim().toLowerCase();
    let shown = items.filter((i) => !q || `${i.label} ${i.hint || ''} ${i.group}`.toLowerCase().includes(q));
    shown = shown.slice(0, 60);
    hl = Math.min(hl, Math.max(0, shown.length - 1));
    list.innerHTML = '';
    if (!shown.length) list.append(h('div', { class: 'empty', text: t('common.noResults') }));
    let g = null;
    shown.forEach((it, idx) => {
      if (it.group !== g) { g = it.group; list.append(h('div', { class: 'pal-group', text: g })); }
      const row = h('div', { class: 'pal-item' + (idx === hl ? ' hl' : '') }, icon(it.ico || 'page'), h('span', { class: 'lbl', text: it.label }), it.hint ? h('small', { text: it.hint }) : null);
      row.onmouseenter = () => { hl = idx; $$('.pal-item', list).forEach((r, i) => r.classList.toggle('hl', i === hl)); };
      row.onclick = () => choose(it);
      list.append(row);
    });
    list._shown = shown;
    $$('.pal-item', list)[hl]?.scrollIntoView({ block: 'nearest' });
  }
  function choose(it) { close(); it.run(); }
  function open() { items = build(); hl = 0; input.value = ''; $('#palette').hidden = false; draw(); setTimeout(() => input.focus(), 0); }
  function close() { $('#palette').hidden = true; }
  input.addEventListener('input', () => { hl = 0; draw(); });
  input.addEventListener('keydown', (e) => {
    const shown = list._shown || [];
    if (e.key === 'ArrowDown') { hl = Math.min(shown.length - 1, hl + 1); draw(); e.preventDefault(); }
    if (e.key === 'ArrowUp') { hl = Math.max(0, hl - 1); draw(); e.preventDefault(); }
    if (e.key === 'Enter' && shown[hl]) choose(shown[hl]);
  });
  $('#palette').addEventListener('mousedown', (e) => { if (e.target.id === 'palette') close(); });
  return { open, close, get isOpen() { return !$('#palette').hidden; } };
})();
$('#search-btn').onclick = () => Palette.open();
document.addEventListener('keydown', (e) => {
  if ((e.ctrlKey || e.metaKey) && e.key.toLowerCase() === 'k') { e.preventDefault(); Palette.isOpen ? Palette.close() : Palette.open(); }
  if (e.key === 'Escape') { Palette.close(); closeModal(); closePopover(); $('#acc-pop').hidden = true; }
});

// ---------- Stelle animate (canvas leggero, in pausa se non visibile) ----------
const Stars = (() => {
  const canvas = $('#stars'); const ctx = canvas.getContext('2d');
  const reduce = window.matchMedia('(prefers-reduced-motion: reduce)').matches;
  let stars = []; let shooting = null; let raf = 0; let active = true; let winVisible = true; let last = 0;
  const COLS = ['#ffffff', '#e4e7f5', '#c9cfee', '#b9c1f5'];
  function resize() {
    const dpr = Math.min(window.devicePixelRatio || 1, 2);
    const w = canvas.clientWidth; const hh = canvas.clientHeight;
    if (!w || !hh) return;
    canvas.width = w * dpr; canvas.height = hh * dpr; ctx.setTransform(dpr, 0, 0, dpr, 0, 0);
    const n = Math.min(260, Math.round((w * hh) / 3200));
    stars = Array.from({ length: n }, () => ({
      x: Math.random() * w, y: Math.random() * hh, r: Math.random() * 1.3 + 0.25,
      c: COLS[(Math.random() * COLS.length) | 0], p: Math.random() * Math.PI * 2, s: 0.4 + Math.random() * 1.4, v: 0.02 + Math.random() * 0.08
    }));
    draw(0);
  }
  function draw(time) {
    const w = canvas.clientWidth; const hh = canvas.clientHeight;
    ctx.clearRect(0, 0, w, hh);
    for (const s of stars) {
      const a = 0.35 + 0.65 * Math.abs(Math.sin(s.p + time * 0.001 * s.s));
      ctx.globalAlpha = a; ctx.fillStyle = s.c;
      ctx.beginPath(); ctx.arc(s.x, s.y, s.r, 0, Math.PI * 2); ctx.fill();
      if (!reduce) { s.x -= s.v; if (s.x < -2) s.x = w + 2; }
    }
    if (!reduce) {
      if (!shooting && Math.random() < 0.004) shooting = { x: Math.random() * w * 0.8 + w * 0.2, y: Math.random() * hh * 0.4, life: 1 };
      if (shooting) {
        const g = ctx.createLinearGradient(shooting.x, shooting.y, shooting.x + 90, shooting.y - 30);
        g.addColorStop(0, 'rgba(236,237,241,0.75)'); g.addColorStop(1, 'rgba(236,237,241,0)');
        ctx.globalAlpha = shooting.life; ctx.strokeStyle = g; ctx.lineWidth = 1.4;
        ctx.beginPath(); ctx.moveTo(shooting.x, shooting.y); ctx.lineTo(shooting.x + 90, shooting.y - 30); ctx.stroke();
        shooting.x -= 7; shooting.y += 2.3; shooting.life -= 0.02;
        if (shooting.life <= 0) shooting = null;
      }
    }
    ctx.globalAlpha = 1;
  }
  function loop(time) {
    raf = 0;
    if (!running()) return;
    if (time - last > 50) { draw(time); last = time; }   // ~20 fps: leggero, nessun lag
    raf = requestAnimationFrame(loop);
  }
  const running = () => active && winVisible && !document.hidden && !reduce;
  function kick() { if (running() && !raf) raf = requestAnimationFrame(loop); }
  document.addEventListener('visibilitychange', kick);
  A.onVisibility((v) => { winVisible = v; kick(); });
  new ResizeObserver(resize).observe(canvas);
  return { toggle(on) { active = on; kick(); }, start() { resize(); kick(); } };
})();

function renderAll() {
  if (!settings) return;
  renderAccounts(); renderHome(); renderServers(); renderProfiles(); bindSettings();
  if (currentView === 'mods') renderMods();
  if (currentView === 'screens') renderScreens();
}

// ---------- Avvio ----------
(async function init() {
  settings = await A.getSettings();
  sys = await A.systemInfo();
  accounts = await A.listAccounts();
  try {
    const r = await A.listVersions();
    // l'elenco fisso decide ordine ed etichette; dal processo principale si prendono solo i dati extra
    const got = r && Array.isArray(r.list) ? r.list : [];
    versions = { latest: '26.4', list: SUPPORTED_VERSIONS.map((v) => ({ ...(got.find((x) => x.id === v.id) || {}), ...v })) };
  } catch { versions = { latest: '26.4', list: SUPPORTED_VERSIONS }; }
  applyBackground();
  const lang = settings.language || 'it';   // italiano predefinito
  window.i18n.setLanguage(lang);   // applica i testi e chiama renderAll
  setStatus('status.ready', {}, 0);
  $('#page-title').textContent = t('nav.home');
  Stars.start();
  renderServers(true);   // stato live dei server (per la home)
})();

// ---------- Aggiornamenti automatici (come Lunar: installi una volta, poi si aggiorna da solo) ----------
(() => {
  if (!A.onUpdate) return;
  let bar = null;
  const show = (st) => {
    if (st.state === 'downloading') { setStatus('update.downloading', {}, null); return; }
    if (st.modsUpdated && st.state !== 'ready') toast(t('update.mods'));
    if (st.state !== 'ready' || !st.version) return;
    if (!bar) {
      bar = h('div', { class: 'update-bar' },
        icon('download'), h('b', { text: t('update.ready', { v: st.version }) }),
        h('button', { class: 'btn small primary', text: t('update.restart'), onclick: async () => {
          const ok = await A.restartToUpdate(); if (!ok) toast(errorText('already_running'), true);
        } }));
      const foot = $('.sidebar-foot');
      if (foot) foot.before(bar); else document.body.append(bar);
    }
  };
  A.onUpdate(show);
  A.updateState().then(show).catch(() => {});
})();


// ---------- Amici, stato online e party ----------
const Friends = { data: null, seenInvites: new Set(), timer: null };
function friendErr(code) {
  const k = `friends.err.${code}`;
  const v = t(k);
  return v && v !== k ? v : (code === 'premium_required' || code === 'offline' ? t('friends.premiumOnly') : t('friends.err.generic'));
}
async function friendsCall(fn, ...a) {
  const r = await fn(...a);
  if (!r || !r.ok) { toast(friendErr(r && r.error), true); return null; }
  return r.data;
}
function friendStatus(f) {
  if (!f.online) return h('span', { class: 'f-status off', text: t('friends.offline') });
  const where = f.state === 'game' ? `${t('friends.inGame')}${f.version ? ' · ' + f.version : ''}${f.server ? ' · ' + f.server : ''}` : t('friends.inLauncher');
  return h('span', { class: `f-status ${f.state === 'game' ? 'game' : 'on'}`, text: where });
}
// rank dal Worker (v1.4) oppure, con il Worker precedente, dal launcher per gli amici online (presenza verificata)
function friendBadge(f) {
  const rank = f.rank || Badges.ranks[uuidKey(f.uuid)] || (f.online ? 'user' : null);
  const b = rankBadge(rank);
  return b ? [b] : [];
}
function friendRow(f, ...actions) {
  return h('div', { class: 'f-row' },
    h('img', { class: 'f-head', src: `https://mc-heads.net/avatar/${f.uuid}/40`, alt: '', loading: 'lazy' }),
    h('div', { class: 'f-main' }, h('div', { class: 'f-name' }, h('b', { text: f.name }), ...friendBadge(f)), friendStatus(f)),
    h('div', { class: 'f-actions' }, ...actions));
}
function fBtn(label, cls, fn) {
  return h('button', { class: `btn small ${cls}`, text: t(label), onclick: async (e) => { e.currentTarget.disabled = true; await fn(); renderFriends(false); } });
}
async function renderFriends(showSkeleton) {
  const body = $('#friends-body');
  if (!body) return;
  if (showSkeleton && !Friends.data) { body.replaceChildren(skeletons(3)); }
  const r = await A.friends.list();
  if (!r || !r.ok) {
    body.replaceChildren(h('div', { class: 'empty-state', text: friendErr(r && r.error) }));
    return;
  }
  const d = Friends.data = r.data;
  askBadges((d.friends || []).filter((f) => !f.rank && f.online).map((f) => ({ uuid: f.uuid, online: true })), () => renderFriends(false));
  updateFriendsBadge();
  const sections = [];
  if (d.invites && d.invites.length) {
    sections.push(h('h3', { text: t('friends.invites') }),
      ...d.invites.map((inv) => h('div', { class: 'f-row invite' },
        h('img', { class: 'f-head', src: `https://mc-heads.net/avatar/${inv.from}/40`, alt: '' }),
        h('div', { class: 'f-main' }, h('b', { text: t('friends.inviteFrom', { name: inv.name, server: inv.server }) }), h('span', { class: 'f-status game', text: inv.version || '' })),
        h('div', { class: 'f-actions' },
          fBtn('friends.join', 'primary', async () => {
            const ok = await friendsCall(A.friends.join, inv.server);
            if (!ok) return;
            await A.friends.dismiss(inv.from);
            settings = await A.getSettings(); renderHome(); showView('home'); launch();
          }),
          fBtn('friends.decline', 'ghost', () => A.friends.dismiss(inv.from))))));
  }
  if (d.incoming.length) {
    sections.push(h('h3', { text: t('friends.requests') }),
      ...d.incoming.map((f) => friendRow(f,
        fBtn('friends.accept', 'primary', async () => { if (await friendsCall(A.friends.accept, f.uuid)) toast(t('friends.nowFriends')); }),
        fBtn('friends.decline', 'ghost', () => friendsCall(A.friends.decline, f.uuid)))));
  }
  const sorted = [...d.friends].sort((a, b) => (b.online - a.online) || ((b.state === 'game') - (a.state === 'game')) || a.name.localeCompare(b.name));
  sections.push(h('h3', { text: `${t('friends.list')} · ${sorted.filter((f) => f.online).length}/${sorted.length}` }));
  if (!sorted.length) sections.push(h('div', { class: 'empty-state', text: t('friends.empty') }));
  sections.push(...sorted.map((f) => friendRow(f,
    ...(f.online && f.state === 'game' && f.server ? [fBtn('friends.join', 'primary', async () => {
      if (!(await friendsCall(A.friends.join, f.server))) return;
      settings = await A.getSettings(); renderHome(); showView('home'); launch();
    })] : []),
    fBtn('friends.invite', 'ghost', async () => { if (await friendsCall(A.friends.invite, f.uuid)) toast(t('friends.inviteSent')); }),
    fBtn('friends.remove', 'danger', () => friendsCall(A.friends.remove, f.uuid)))));
  if (d.outgoing.length) {
    sections.push(h('h3', { text: t('friends.sent') }),
      ...d.outgoing.map((f) => friendRow(f, fBtn('friends.cancel', 'ghost', () => friendsCall(A.friends.remove, f.uuid)))));
  }
  body.replaceChildren(...sections);
}
function updateFriendsBadge() {
  const d = Friends.data; const b = $('#friends-badge');
  if (!d || !b) return;
  const n = (d.incoming || []).length + (d.invites || []).length;
  b.hidden = !n; b.textContent = n;
  for (const inv of d.invites || []) {
    const key = inv.from + inv.t;
    if (!Friends.seenInvites.has(key)) { Friends.seenInvites.add(key); if (currentView !== 'friends') toast(t('friends.inviteFrom', { name: inv.name, server: inv.server })); }
  }
}
$('#friend-add')?.addEventListener('submit', async (e) => {
  e.preventDefault();
  const inp = $('#friend-name'); const name = inp.value.trim();
  if (!/^[A-Za-z0-9_]{2,16}$/.test(name)) { toast(t('friends.err.player_not_found'), true); return; }
  const r = await friendsCall(A.friends.request, name);
  if (r) { inp.value = ''; toast(t(r.friend ? 'friends.nowFriends' : 'friends.requestSent')); renderFriends(false); }
});
// controllo leggero in background: inviti e richieste nuove (ogni 30 s, 10 s se la pagina è aperta)
setInterval(() => { if (currentView === 'friends' || document.visibilityState === 'visible') renderFriends(false).catch(() => {}); }, 30000);
setTimeout(() => renderFriends(false).catch(() => {}), 5000);


// ---------- Tema del launcher ----------
function applyTheme(id) {
  document.documentElement.dataset.theme = id || 'astral';
  $$('#theme-seg .theme-sw').forEach((b) => b.classList.toggle('active', b.dataset.themeId === (id || 'astral')));
}
$$('#theme-seg .theme-sw').forEach((b) => b.addEventListener('click', async () => { applyTheme(b.dataset.themeId); await save({ theme: b.dataset.themeId }); }));
A.getSettings().then((s) => applyTheme(s.theme)).catch(() => applyTheme('astral'));


// ---------- Stato live: server in home + giocatori Astral online (numeri veri, aggiornati ogni 60 s) ----------
async function refreshLive() {
  try {
    if (!settings) return;
    const favs = allServers().filter((x) => (settings.favorites || []).includes(x.host));
    const hosts = [...new Set([...favs, ...(settings.recentServers || []), ...FEATURED].slice(0, 8)
      .map((x) => x.host + (x.port && x.port !== 25565 ? `:${x.port}` : '')))];
    await Promise.all(hosts.map(async (host) => { const st = await A.serverStatus(host); if (st) statusCache[host.split(':')[0]] = st; }));
    renderQuick();
    if (currentView === 'servers') renderServers(false);
    const a = await A.astralStats();
    const el = $('#astral-live');
    if (el && a && typeof a.online === 'number') {
      el.hidden = false;
      el.replaceChildren(h('i'), t('home.astralLive', { n: fmtNum(a.online), g: fmtNum(a.playing || 0) }));
    }
  } catch {}
}
setTimeout(refreshLive, 1500);
setInterval(() => { if (document.visibilityState === 'visible') refreshLive(); }, 60000);

// ---------- Rifiniture visive (solo presentazione) ----------
// Teste dei giocatori non raggiungibili: iniziale del nome al posto dell'icona "immagine rotta"
document.addEventListener('error', (e) => {
  const img = e.target;
  if (!(img instanceof HTMLImageElement) || !img.classList.contains('f-head')) return;
  const name = img.closest('.f-row')?.querySelector('.f-main b')?.textContent || '?';
  img.replaceWith(h('div', { class: 'f-head avatar-fallback', 'aria-hidden': 'true', text: initial(name) }));
}, true);
// Tooltip leggeri al posto di quelli nativi (stesso testo del title)
(() => {
  const tip = h('div', { class: 'tip', id: 'tip', role: 'tooltip' });
  document.body.append(tip);
  let cur = null, timer = null;
  const hide = () => { clearTimeout(timer); tip.classList.remove('show'); cur = null; };
  document.addEventListener('mouseover', (e) => {
    const el = e.target.closest?.('[title], [data-tip]');
    if (!el || el === cur) return;
    if (el.hasAttribute('title')) {
      const v = el.getAttribute('title');
      el.removeAttribute('title');
      if (!v) return;
      el.dataset.tip = v;
      if (!el.hasAttribute('aria-label') && !el.textContent.trim()) el.setAttribute('aria-label', v);
    }
    if (!el.dataset.tip) return;
    hide(); cur = el;
    timer = setTimeout(() => {
      if (cur !== el || !el.isConnected) return;
      tip.textContent = el.dataset.tip;
      const r = el.getBoundingClientRect(); const w = tip.offsetWidth; const th = tip.offsetHeight;
      const x = Math.max(8, Math.min(innerWidth - w - 8, r.left + r.width / 2 - w / 2));
      const above = r.top - th - 8 > 8;
      tip.style.left = `${x}px`; tip.style.top = `${above ? r.top - th - 8 : r.bottom + 8}px`;
      tip.classList.toggle('below', !above); tip.classList.add('show');
    }, 350);
  });
  document.addEventListener('mouseout', (e) => { if (cur && !cur.contains(e.relatedTarget)) hide(); });
  document.addEventListener('mousedown', hide, true);
  document.addEventListener('scroll', hide, true);
})();
