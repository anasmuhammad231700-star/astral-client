// Astral Client v1.6 - interfaccia delle novità: crash report, benchmark FPS, amici & chat, Discord, Hypixel.
// Caricato dopo renderer.js: usa i suoi helper (A, t, h, $, $$, icon, ICON, toast, openModal, settings, profile...).
// Tutti i dati vengono dal processo principale: niente valori inventati, il Worker non raggiungibile è mostrato come tale.

const SVGNS = 'http://www.w3.org/2000/svg';
function svgEl(tag, attrs = {}, ...kids) {
  const el = document.createElementNS(SVGNS, tag);
  for (const [k, v] of Object.entries(attrs)) if (v !== null && v !== undefined) el.setAttribute(k, v);
  for (const c of kids.flat()) if (c) el.append(c.nodeType ? c : document.createTextNode(String(c)));
  return el;
}
const nf = (n, d = 0) => (n === null || n === undefined ? '–' : new Intl.NumberFormat(window.i18n.lang === 'it' ? 'it-IT' : 'en-US', { maximumFractionDigits: d, minimumFractionDigits: 0 }).format(n));
const signedPct = (p) => (p === null || p === undefined ? '' : `${p > 0 ? '+' : ''}${nf(p, 1)}%`);
const fmtDate = (ms) => new Intl.DateTimeFormat(window.i18n.lang === 'it' ? 'it-IT' : 'en-GB', { day: '2-digit', month: 'short', hour: '2-digit', minute: '2-digit' }).format(new Date(ms));
// stessi codici del processo principale -> testo nella lingua scelta
function apiErr(code) {
  const k = `api.err.${code}`;
  const v = t(k);
  if (v !== k) return v;
  const f = `friends.err.${code}`;
  return t(f) !== f ? t(f) : t('api.err.generic');
}
const OFFLINE_CODES = ['worker_offline', 'worker_unavailable'];

// =====================================================================================
// 1) CRASH REPORT: consenso, cosa viene inviato, invio, ID del report
// =====================================================================================
const Crash = (() => {
  let current = null;   // { report, sentId, el }
  function open({ code, tail, report }) {
    playing = false; updatePlay(); setStatus('status.crashed', { code: code ?? '?' }, 0);
    current = { report, sentId: null };
    const auto = !!(settings && settings.crashAutoSend);
    const sum = report && report.summary && (report.summary.exception || report.summary.description);
    const consent = h('div', { class: 'cr-consent' });
    const result = h('div', { class: 'cr-result', hidden: true });
    current.result = result; current.consent = consent;
    const body = [
      sum ? h('div', { class: 'cr-sum' }, h('span', { class: 'cr-sum-lbl', text: t('crash.cause') }), h('code', { text: sum })) : null,
      h('p', { class: 'muted small', text: t('crash.hint') }),
      h('pre', { class: 'crash-log', text: tail || t('crash.noLog') })
    ];
    if (report) {
      const always = h('input', { type: 'checkbox', id: 'cr-always' });
      const details = h('details', { class: 'cr-details' },
        h('summary', {}, icon('chev'), h('span', { text: t('crash.whatSent') }), h('small', { class: 'muted', text: t('crash.size', { kb: nf(Math.max(1, Math.round(report.bytes / 1024))) }) })),
        h('pre', { class: 'crash-log cr-preview', text: report.preview }));
      consent.append(
        h('div', { class: 'cr-c-head' }, h('span', { class: 'cr-c-ico', html: ICON.lock }),
          h('div', {}, h('b', { text: t(auto ? 'crash.autoTitle' : 'crash.askTitle') }), h('small', { text: t('crash.redacted') }))),
        details,
        auto ? null : h('label', { class: 'cr-always' }, h('span', { class: 'switch' }, always, h('span')), h('span', { text: t('crash.always') })),
        auto ? null : h('div', { class: 'cr-c-actions' },
          h('button', { class: 'btn ghost small', text: t('crash.dontSend'), onclick: () => { consent.classList.add('done'); showResult('skipped'); } }),
          h('button', { class: 'btn primary small', id: 'cr-send' }, icon('check'), h('span', { text: t('crash.send') }))));
      body.push(consent, result);
      if (!auto) setTimeout(() => { const b = $('#cr-send'); if (b) b.onclick = () => send(b, always.checked); }, 0);
      else showResult('sending');
    } else body.push(h('p', { class: 'muted small', text: t('crash.noReport') }));
    openModal({
      wide: true,
      head: h('div', { class: 'crash-head' }, h('div', { class: 'crash-ico', html: ICON.alert }),
        h('div', {}, h('h2', { text: t('crash.title') }), h('p', { class: 'muted small', text: code === null || code === undefined ? t('crash.codeNone') : t('crash.code', { code }) }))),
      body: body.filter(Boolean),
      actions: [
        { label: t('crash.copyLog'), keep: true, run: async () => {
          if (report) { const r = await A.crash.copy(report.id); toast(r && r.ok ? t('crash.copied') : t('api.err.generic'), !(r && r.ok)); }
          else { await A.copy(tail || ''); toast(t('crash.copied')); }
        } },
        { label: t('crash.openFolder'), keep: true, run: () => (report ? A.crash.openFolder(report.id) : A.openLogsFolder()) },
        { label: t('common.close') },
        { label: t('crash.repair'), cls: 'primary', run: repair }
      ]
    });
  }
  async function send(btn, always) {
    if (!current || !current.report) return;
    btn.disabled = true; btn.lastChild.textContent = t('crash.sending');
    const r = await A.crash.send({ id: current.report.id, always });
    if (always && r && r.ok) settings = await A.getSettings();
    if (r && r.ok) { current.consent.classList.add('done'); showResult('sent', r.data.reportId); }
    else { btn.disabled = false; btn.lastChild.textContent = t('crash.retry'); showResult('error', null, r && r.error); }
  }
  function showResult(kind, id, err) {
    const box = current && current.result;
    if (!box) return;
    box.hidden = false; box.className = `cr-result ${kind}`; box.innerHTML = '';
    if (kind === 'sent') {
      current.sentId = id;
      box.append(h('span', { class: 'cr-r-ico', html: ICON.check }), h('div', {}, h('b', { text: t('crash.sentTitle') }), h('small', { text: t('crash.sentText') })),
        h('code', { class: 'cr-id', text: id }), h('button', { class: 'btn ghost small', text: t('crash.copyId'), onclick: async () => { await A.copy(id); toast(t('crash.idCopied')); } }));
    } else if (kind === 'error') {
      box.append(h('span', { class: 'cr-r-ico', html: ICON.alert }), h('div', {}, h('b', { text: t('crash.notSent') }), h('small', { text: apiErr(err) })));
    } else if (kind === 'sending') {
      box.append(h('span', { class: 'spin' }), h('div', {}, h('b', { text: t('crash.sending') })));
    } else {
      box.append(h('div', {}, h('small', { text: t('crash.skipped') })));
    }
  }
  A.crash.onSent((r) => { if (current && current.report && r && r.id === current.report.id) showResult('sent', r.reportId); });
  return { open, showResult };
})();
A.onCrash((d) => {
  if (d && d.bench) return;   // durante il benchmark lo gestisce la pagina Benchmark (poi si vede comunque la finestra)
  Crash.open(d || {});
});

// =====================================================================================
// 2) BENCHMARK FPS
// =====================================================================================
const Bench = (() => {
  const st = { items: [], seconds: 30, running: null, selected: null, loaded: false };
  const body = () => $('#bench-body');
  const verLabel = (id) => (SUPPORTED_VERSIONS.find((v) => v.id === id) || { id }).id;

  async function load() {
    const r = await A.bench.history();
    if (r && r.ok) { st.items = r.data.items; st.seconds = r.data.seconds; }
    st.loaded = true;
    if (!st.selected && st.items[0]) st.selected = st.items[0].id;
  }
  async function render() {
    if (!st.loaded) { body().replaceChildren(skeletons(3)); await load(); }
    draw();
  }
  const lastFor = (v) => st.items.find((x) => x.mcVersion === v);
  const avgOf = (it) => (it.mode === 'modcompare' ? ((it.b.result || it.a.result || {}).avgFps ?? null) : it.mode === 'compare' ? it.on.avgFps : it.result.avgFps);
  function versionCard(v) {
    const last = lastFor(v.id);
    const busy = !!st.running;
    const runningHere = st.running && st.running.version === v.id;
    const canRun = !busy && !playing && profile().useFabric;
    return h('div', { class: 'bn-card' + (runningHere ? ' running' : '') },
      h('div', { class: 'bn-card-top' },
        h('div', {}, h('b', { class: 'bn-ver', text: `Minecraft ${v.id}` }), h('small', { class: 'muted', text: loaderLabel(loaderOf(v.id)) })),
        v.tag ? h('span', { class: 'tag latest', text: t(`version.tag.${v.tag}`) }) : null),
      last ? h('div', { class: 'bn-last' },
        h('div', { class: 'bn-big' }, h('b', { text: nf(avgOf(last)) }), h('span', { text: 'FPS' })),
        h('small', { class: 'muted', text: `${t('bench.lastRun')} · ${fmtDate(last.at)}` }))
        : h('div', { class: 'bn-last empty' }, h('small', { class: 'muted', text: t('bench.never') })),
      runningHere ? h('div', { class: 'bn-run' }, h('span', { class: 'spin' }), h('span', { text: runText() })) : null,
      h('div', { class: 'bn-actions' },
        h('button', { class: 'btn primary small', disabled: !canRun, onclick: () => run(v.id, 'single') }, ICON_GAUGE(), h('span', { text: t('bench.measure') })),
        h('button', { class: 'btn ghost small', disabled: !canRun, title: t('bench.compareHint'), onclick: () => run(v.id, 'compare') }, h('span', { text: t('bench.compare') })),
        h('button', { class: 'btn ghost small', disabled: !canRun, title: t('bench.mc.hint'), onclick: () => ModCmp.open(v.id) }, h('span', { text: t('bench.mc.open') }))));
  }
  function runText() {
    const r = st.running; if (!r) return '';
    const which = r.test ? ` · ${t('bench.mc.test', { x: r.test.toUpperCase() })}${r.label ? ` (${r.label})` : ''}` : (r.fpsOn === null || r.fpsOn === undefined ? '' : ` · ${t(r.fpsOn ? 'bench.withBoost' : 'bench.withoutBoost')}`);
    const step = r.steps > 1 ? ` (${r.step}/${r.steps})` : '';
    return (r.phase === 'measuring' ? t('bench.measuring', { s: r.seconds || st.seconds }) : t('bench.launching')) + which + step;
  }
  function draw() {
    const root = body(); if (!root) return;
    const parts = [];
    if (!profile().useFabric) parts.push(h('div', { class: 'bn-note warn' }, icon('alert'), h('span', { text: t('bench.needsFabric') })));
    parts.push(h('div', { class: 'bn-grid' }, SUPPORTED_VERSIONS.map(versionCard)));
    parts.push(h('p', { class: 'muted small bn-how', text: t('bench.how', { s: st.seconds }) }));
    const sel = st.items.find((x) => x.id === st.selected) || st.items[0];
    if (sel) parts.push(resultPanel(sel));
    if (st.items.length) {
      parts.push(h('h3', { text: t('bench.history') }));
      parts.push(h('div', { class: 'bn-hist' }, st.items.slice(0, 30).map((it) => h('div', { class: 'bn-h-row' + (sel && it.id === sel.id ? ' on' : ''), tabindex: '0', onclick: () => { st.selected = it.id; draw(); } },
        h('span', { class: 'bn-h-date', text: fmtDate(it.at) }),
        h('span', { class: 'tag', text: it.mcVersion }),
        h('span', { class: 'bn-h-mode', text: it.mode === 'modcompare' ? t('bench.mc.mode') : it.mode === 'compare' ? t('bench.modeCompare') : t(it.fpsBoost ? 'bench.withBoost' : 'bench.withoutBoost') }),
        h('b', { class: 'bn-h-avg', text: it.mode === 'modcompare' ? `${it.a.result ? nf(it.a.result.avgFps) : '✕'} → ${it.b.result ? nf(it.b.result.avgFps) : '✕'} FPS` : it.mode === 'compare' ? `${nf(it.off.avgFps)} → ${nf(it.on.avgFps)} FPS` : `${nf(it.result.avgFps)} FPS` }),
        h('button', { class: 'icon-btn', title: t('bench.delete'), html: ICON.trash, onclick: async (e) => {
          e.stopPropagation(); const r = await A.bench.remove(it.id); if (r && r.ok) { st.items = r.data.items; if (st.selected === it.id) st.selected = st.items[0] && st.items[0].id; draw(); }
        } })))));
    } else parts.push(h('div', { class: 'empty-state bn-empty', text: t('bench.empty') }));
    root.replaceChildren(...parts);
  }
  // ---- pannello risultato + grafico ----
  const METRICS = [['avgFps', 'bench.m.avg'], ['low1', 'bench.m.low1'], ['low01', 'bench.m.low01'], ['min', 'bench.m.min']];
  function resultPanel(it) {
    if (it.mode === 'modcompare') return modCompareResult(it);
    const cmp = it.mode === 'compare';
    const series = cmp ? [{ key: 'off', label: t('bench.withoutBoost'), data: it.off }, { key: 'on', label: t('bench.withBoost'), data: it.on }]
      : [{ key: it.fpsBoost ? 'on' : 'single', label: t(it.fpsBoost ? 'bench.withBoost' : 'bench.withoutBoost'), data: it.result }];
    const stats = h('div', { class: 'bn-stats' }, METRICS.map(([k, lbl]) => {
      const last = series[series.length - 1].data[k];
      const d = cmp && it.compare && it.compare[k];
      return h('div', { class: 'bn-stat' }, h('small', { text: t(lbl) }), h('b', { text: nf(last) }),
        d && d.pct !== null ? h('span', { class: 'bn-delta ' + (d.pct >= 0 ? 'up' : 'down'), text: signedPct(d.pct) }) : null);
    }));
    const ft = series.map((s) => s.data.frameTimes).some(Boolean) ? frameTimeChart(series) : null;
    const meta = series[series.length - 1].data;
    return h('div', { class: 'bn-result' },
      h('div', { class: 'bn-r-head' },
        h('div', {}, h('b', { text: cmp ? t('bench.resultCompare', { v: it.mcVersion }) : t('bench.result', { v: it.mcVersion }) }),
          h('small', { class: 'muted', text: [fmtDate(it.at), it.profileName, meta.modVersion ? `Astral ${meta.modVersion}` : null].filter(Boolean).join(' · ') })),
        h('div', { class: 'row-gap' },
          h('button', { class: 'btn ghost small', onclick: () => copyText(it) }, icon('link'), h('span', { text: t('bench.copy') })),
          h('button', { class: 'btn ghost small', onclick: () => exportPng(it, 'copy') }, icon('image'), h('span', { text: t('bench.copyImage') })),
          h('button', { class: 'btn primary small', onclick: () => exportPng(it, 'save') }, icon('download'), h('span', { text: t('bench.saveImage') })))),
      stats,
      barChart(series),
      ft,
      meta.perfMods && meta.perfMods.length ? h('p', { class: 'muted small bn-mods', text: `${t('bench.perfMods')}: ${meta.perfMods.join(', ')}` }) : null);
  }
  function barChart(series) {
    const W = 640, H = 220, padL = 44, padB = 34, padT = 14;
    const max = Math.max(30, ...series.flatMap((s) => METRICS.map(([k]) => s.data[k] || 0)));
    const top = Math.ceil(max / 50) * 50 || 50;
    const svg = svgEl('svg', { viewBox: `0 0 ${W} ${H}`, class: 'bn-chart', role: 'img', 'aria-label': t('bench.chart') });
    for (let i = 0; i <= 4; i++) {
      const y = padT + (H - padT - padB) * (1 - i / 4);
      svg.append(svgEl('line', { x1: padL, x2: W - 8, y1: y, y2: y, class: 'grid' }), svgEl('text', { x: padL - 8, y: y + 4, 'text-anchor': 'end', class: 'ax' }, nf((top * i) / 4)));
    }
    const groupW = (W - padL - 8) / METRICS.length;
    const barW = Math.min(46, (groupW - 24) / series.length);
    METRICS.forEach(([k, lbl], gi) => {
      const gx = padL + gi * groupW + (groupW - barW * series.length - 6 * (series.length - 1)) / 2;
      series.forEach((s, si) => {
        const v = s.data[k];
        const hgt = v ? (H - padT - padB) * (v / top) : 0;
        const x = gx + si * (barW + 6); const y = H - padB - hgt;
        svg.append(svgEl('rect', { x, y, width: barW, height: Math.max(0, hgt), rx: 4, class: `bar ${s.key}` }));
        svg.append(svgEl('text', { x: x + barW / 2, y: v ? y - 5 : H - padB - 5, 'text-anchor': 'middle', class: 'val' }, v ? nf(v) : '–'));
      });
      svg.append(svgEl('text', { x: padL + gi * groupW + groupW / 2, y: H - 12, 'text-anchor': 'middle', class: 'ax lbl' }, t(lbl)));
    });
    const legend = h('div', { class: 'bn-legend' }, series.map((s) => h('span', {}, h('i', { class: `sw ${s.key}` }), s.label)));
    return h('div', { class: 'bn-chart-wrap' }, legend, svg);
  }
  function frameTimeChart(series) {
    const W = 640, H = 120, pad = 8;
    const all = series.flatMap((s) => s.data.frameTimes || []);
    const max = Math.max(5, ...all) * 1.1;
    const svg = svgEl('svg', { viewBox: `0 0 ${W} ${H}`, class: 'bn-chart ft', role: 'img', 'aria-label': t('bench.frametimes') });
    for (const s of series) {
      const d = s.data.frameTimes; if (!d || d.length < 2) continue;
      const pts = d.map((v, i) => `${(pad + (i / (d.length - 1)) * (W - 2 * pad)).toFixed(1)},${(H - pad - (v / max) * (H - 2 * pad)).toFixed(1)}`).join(' ');
      svg.append(svgEl('polyline', { points: pts, class: `line ${s.key}` }));
    }
    svg.append(svgEl('text', { x: W - pad, y: 14, 'text-anchor': 'end', class: 'ax' }, `${nf(max, 1)} ms`));
    return h('div', { class: 'bn-chart-wrap' }, h('small', { class: 'muted', text: t('bench.frametimes') }), svg);
  }
  // ---- v1.6.1 Confronto mod: risultato A vs B (solo numeri dei file della mod di questi due avvii) ----
  const MC_METRICS = [['avgFps', 'bench.m.avg'], ['low1', 'bench.m.low1'], ['low01', 'bench.m.low01'], ['min', 'bench.m.min'], ['max', 'bench.m.max'], ['frameTimeMs', 'bench.m.frametime']];
  const testName = (it, k) => `${t('bench.mc.test', { x: k.toUpperCase() })} · ${it[k].label}`;
  function recText(it) {
    const r = it.recommendation;
    if (!r) return '';
    if (!r.winner) return t('bench.mc.tooSmall');
    return t(r.by === 'low1' ? 'bench.mc.winLow' : 'bench.mc.winAvg', { name: testName(it, r.winner), pct: signedPct(Math.abs(r.pct)) });
  }
  const errText = (code) => {
    const c = String(code || '');
    const key = `bench.mc.err.${c.replace(/^modcompare_/, '')}`;
    if (t(key) !== key) return t(key);
    return c === 'bench_no_result' ? t('bench.noResult') : errorText(c);
  };
  function modCompareResult(it) {
    const fmt = (k, v) => (v === null || v === undefined ? '–' : k === 'frameTimeMs' ? `${nf(v, 2)} ms` : nf(v));
    const both = !!(it.a.result && it.b.result);
    const table = h('table', { class: 'bn-mc-table' },
      h('thead', {}, h('tr', {}, h('th', { text: '' }), h('th', { text: testName(it, 'a') }), h('th', { text: testName(it, 'b') }), h('th', { text: t('bench.mc.delta') }), h('th', { text: '%' }))),
      h('tbody', {}, MC_METRICS.map(([k, lbl]) => {
        const c = both && it.compare ? it.compare[k] : null;
        // frame time: meno è meglio
        const good = c && c.pct !== null ? (k === 'frameTimeMs' ? c.pct <= 0 : c.pct >= 0) : null;
        return h('tr', {}, h('td', { text: t(lbl) }),
          h('td', { text: it.a.result ? fmt(k, it.a.result[k]) : '–' }), h('td', { text: it.b.result ? fmt(k, it.b.result[k]) : '–' }),
          h('td', { text: c && c.delta !== null ? `${c.delta > 0 ? '+' : ''}${k === 'frameTimeMs' ? nf(c.delta, 2) : nf(c.delta, 1)}` : '–' }),
          h('td', { class: good === null ? '' : 'bn-delta ' + (good ? 'up' : 'down'), text: c && c.pct !== null ? signedPct(c.pct) : '–' }));
      })));
    const errs = ['a', 'b'].filter((k) => it[k].error).map((k) => h('div', { class: 'bn-note warn' }, icon('alert'), h('span', { text: `${testName(it, k)}: ${errText(it[k].error)}` })));
    const rec = it.recommendation;
    const recBox = rec ? h('div', { class: 'bn-mc-rec' }, h('b', { text: t('bench.mc.recTitle') }), h('p', { text: recText(it) }),
      rec.winner ? h('button', { class: 'btn primary small', onclick: () => applyWinner(it, rec.winner) }, h('span', { text: t('bench.mc.use') })) : null)
      : h('div', { class: 'bn-mc-rec none' }, h('p', { class: 'muted', text: t('bench.mc.noRec') }));
    const modsCol = (k) => h('details', { class: 'bn-mc-mods' }, h('summary', { text: `${testName(it, k)} · ${t('bench.mc.modsCount', { n: it[k].mods.length })}` }),
      h('p', { class: 'muted small', text: [t(`bench.mc.renderer.${it[k].renderer}`), t(it[k].fpsBoost ? 'bench.withBoost' : 'bench.withoutBoost')].join(' · ') }),
      it[k].mods.length ? h('ul', {}, it[k].mods.map((m) => h('li', { text: m }))) : h('p', { class: 'muted small', text: t('bench.mc.noMods') }));
    const series = ['a', 'b'].filter((k) => it[k].result).map((k) => ({ key: k === 'a' ? 'off' : 'on', label: testName(it, k), data: it[k].result }));
    return h('div', { class: 'bn-result' },
      h('div', { class: 'bn-r-head' },
        h('div', {}, h('b', { text: t('bench.mc.resultTitle', { v: it.mcVersion }) }),
          h('small', { class: 'muted', text: [fmtDate(it.at), it.profileName].filter(Boolean).join(' · ') })),
        h('div', { class: 'row-gap' }, h('button', { class: 'btn ghost small', onclick: () => copyText(it) }, icon('link'), h('span', { text: t('bench.copy') })))),
      ...errs,
      it.restored === false ? h('div', { class: 'bn-note warn' }, icon('alert'), h('span', { text: t('bench.mc.restoreFailed') })) : null,
      table,
      series.length ? barChart(series) : null,
      series.some((x) => x.data.frameTimes) ? frameTimeChart(series) : null,
      recBox,
      h('div', { class: 'bn-mc-modlists' }, modsCol('a'), modsCol('b')));
  }
  async function applyWinner(it, which) {
    openModal({ title: t('bench.mc.useTitle'), text: t('bench.mc.useText', { name: testName(it, which) }),
      actions: [{ label: t('common.cancel') }, { label: t('bench.mc.use'), cls: 'primary', run: async () => {
        const r = await A.bench.applyConfig({ id: it.id, which });
        if (r && r.ok) { settings = r.data.settings; try { renderAll(); } catch {} toast(t('bench.mc.applied')); }
        else toast(errText(r && r.error), true);
      } }] });
  }
  // ---- v1.6.1 Confronto mod: scelta di Test A e Test B ----
  const ModCmp = (() => {
    const modName = (slug) => { const k = `mod.${slug}`; const v = t(k); return v === k ? slug : v.split(':')[0]; };
    async function open(version) {
      if (st.running || playing) return toast(t('error.already_running'), true);
      const r = await A.bench.modcompareInfo({ profileId: profile().id, version });
      if (!r || !r.ok) return toast(errText(r && r.error), true);
      const info = r.data;
      const ui = { preset: info.presets.includes('sodium-vs-vulkan') ? 'sodium-vs-vulkan' : 'fpsboost' };
      let cfg = JSON.parse(JSON.stringify(info.configs[ui.preset]));
      const labels = () => (ui.preset === 'sodium-vs-vulkan' ? ['Sodium', 'VulkanMod'] : ui.preset === 'fpsboost' ? [t('bench.withoutBoost'), t('bench.withBoost')] : [t('bench.mc.test', { x: 'A' }), t('bench.mc.test', { x: 'B' })]);
      const wrap = h('div', { class: 'bn-mc-edit' });
      const fabric = info.loader === 'fabric';
      const vkOk = !!(info.vulkan && info.vulkan.available);
      function check(k, key, label, sub, disabled, dflt = false) {
        const cb = h('input', { type: 'checkbox' });
        const get = () => (sub ? (key in cfg[k][sub] ? !!cfg[k][sub][key] : dflt) : !!cfg[k][key]);
        cb.checked = get(); cb.disabled = !!disabled;
        cb.onchange = () => { if (sub) cfg[k][sub][key] = cb.checked; else cfg[k][key] = cb.checked; ui.preset = 'custom'; draw(); };
        return h('label', { class: 'bn-mc-check' }, cb, h('span', { text: label }));
      }
      function col(k, label) {
        const c = cfg[k];
        const items = [];
        if (fabric) items.push(check(k, 'sodium', t('bench.mc.sodium')));
        if (vkOk) items.push(check(k, 'vulkanmod', t('bench.mc.vulkan')));
        items.push(check(k, 'fpsBoost', t('bench.mc.fpsBoost')));
        if (c.fpsBoost) for (const m of info.perf) items.push(check(k, m.id, m.name, 'perf', false, !!m.enabled));
        for (const slug of info.catalog) items.push(check(k, slug, modName(slug), 'mods'));
        for (const m of info.extra) items.push(check(k, m.id, m.name, 'extra'));
        const warn = c.sodium && c.vulkanmod ? h('small', { class: 'bn-note warn', text: t('bench.mc.conflictNote') }) : null;
        return h('div', { class: 'bn-mc-col' }, h('b', { text: `${t('bench.mc.test', { x: k.toUpperCase() })} · ${label}` }), warn, h('div', { class: 'bn-mc-list' }, items));
      }
      function draw() {
        const [la, lb] = labels();
        const chips = h('div', { class: 'row-gap bn-mc-presets' }, info.presets.map((p) => h('button', { class: 'btn small ' + (ui.preset === p ? 'primary' : 'ghost'), onclick: () => {
          ui.preset = p; cfg = JSON.parse(JSON.stringify(info.configs[p])); draw();
        } }, h('span', { text: t(`bench.mc.preset.${p}`) }))));
        wrap.replaceChildren(chips, h('div', { class: 'bn-mc-cols' }, col('a', la), col('b', lb)), h('p', { class: 'muted small', text: t('bench.mc.howTo') }));
      }
      draw();
      openModal({ wide: true, title: t('bench.mc.title', { v: version }), body: [wrap], actions: [{ label: t('common.cancel') }, { label: t('bench.mc.start'), cls: 'primary', run: () => {
        const [la, lb] = labels();
        start(version, cfg, la, lb);
      } }] });
    }
    function start(version, cfg, la, lb) {
      const conflict = (c) => c.sodium && c.vulkanmod;
      if (!conflict(cfg.a) && !conflict(cfg.b)) return go(version, cfg, la, lb, null);
      // Sodium (o Iris) e VulkanMod insieme: quale provare per primo? L'altro viene spento solo per quell'avvio.
      openModal({ title: t('bench.mc.firstTitle'), text: t('bench.mc.firstText'), actions: [
        { label: t('common.cancel') },
        { label: 'Sodium', cls: 'ghost', run: () => go(version, cfg, la, lb, 'sodium') },
        { label: 'VulkanMod', cls: 'primary', run: () => go(version, cfg, la, lb, 'vulkanmod') }] });
    }
    async function go(version, cfg, la, lb, first) {
      if (st.running || playing) return toast(t('error.already_running'), true);
      if (!activeAccount()) { toast(t('error.no_account'), true); return login(); }
      if (first) { la = first === 'sodium' ? 'Sodium' : 'VulkanMod'; lb = first === 'sodium' ? 'VulkanMod' : 'Sodium'; }
      st.running = { version, mode: 'modcompare', phase: 'launch', step: 1, steps: 2, test: 'a', label: la };
      playing = true; updatePlay(); draw();
      const r = await A.bench.modcompare({ profileId: profile().id, version, a: cfg.a, b: cfg.b, labelA: la, labelB: lb, first });
      st.running = null; playing = false; updatePlay(); setStatus('status.ready', {}, 0);
      if (r && r.ok) {
        const it = r.data.item;
        st.items = [it, ...st.items.filter((x) => x.id !== it.id)]; st.selected = it.id;
        if (!r.data.restore.ok) toast(t('bench.mc.restoreFailed'), true);
        else toast(it.recommendation ? t('bench.mc.done') : t('bench.mc.doneErr'), !it.recommendation);
      } else toast(errText(r && r.error), true);
      if (currentView === 'bench') draw();
    }
    return { open };
  })();
  // ---- avvio ----
  async function run(version, mode) {
    if (st.running || playing) return toast(t('error.already_running'), true);
    if (!activeAccount()) { toast(t('error.no_account'), true); return login(); }
    st.running = { version, mode, phase: 'launch', step: 1, steps: mode === 'compare' ? 2 : 1 };
    playing = true; updatePlay(); draw();
    const r = await A.bench.run({ profileId: profile().id, version, mode });
    st.running = null; playing = false; updatePlay(); setStatus('status.ready', {}, 0);
    if (r && r.ok) {
      st.items = [r.data.item, ...st.items.filter((x) => x.id !== r.data.item.id)]; st.selected = r.data.item.id;
      toast(t('bench.done', { fps: nf(avgOf(r.data.item)) }));
    } else {
      const code = r && r.error;
      toast(code === 'bench_no_result' ? t('bench.noResult') : code === 'bench_needs_fabric' ? t('bench.needsFabric') : errorText(code), true);
    }
    if (currentView === 'bench') draw();
  }
  A.bench.onProgress((p) => {
    if (!p || p.phase === 'done') return;
    if (st.running) Object.assign(st.running, p);
    if (currentView === 'bench') draw();
  });
  // ---- testo e immagine da condividere ----
  function shareText(it) {
    const L = [];
    if (it.mode === 'modcompare') {
      L.push(t('bench.mc.shareTitle', { v: it.mcVersion, a: it.a.label, b: it.b.label }));
      for (const [k, lbl] of MC_METRICS) {
        const c = it.compare && it.compare[k];
        L.push(`${t(lbl)}: ${it.a.result ? nf(it.a.result[k], k === 'frameTimeMs' ? 2 : 0) : '✕'} → ${it.b.result ? nf(it.b.result[k], k === 'frameTimeMs' ? 2 : 0) : '✕'}${c && c.pct !== null ? ` (${signedPct(c.pct)})` : ''}`);
      }
      const rec = recText(it); if (rec) L.push(rec);
      L.push(t('bench.shareFoot', { v: sys.version || '' }));
      return L.join('\n');
    }
    const row = (lbl, d) => `${t(lbl)}: ${nf(d)}`;
    if (it.mode === 'compare') {
      L.push(t('bench.shareTitleCompare', { v: it.mcVersion }));
      for (const [k, lbl] of METRICS) { const c = it.compare[k]; L.push(`${t(lbl)}: ${nf(c.off)} → ${nf(c.on)}${c.pct !== null ? ` (${signedPct(c.pct)})` : ''}`); }
    } else {
      L.push(t('bench.shareTitle', { v: it.mcVersion, boost: t(it.fpsBoost ? 'bench.withBoost' : 'bench.withoutBoost') }));
      for (const [k, lbl] of METRICS) L.push(row(lbl, it.result[k]));
    }
    L.push(t('bench.shareFoot', { v: sys.version || '' }));
    return L.join('\n');
  }
  async function copyText(it) { await A.copy(shareText(it)); toast(t('bench.copied')); }
  function drawCard(it) {
    const W = 1200, H = 630;
    const c = document.createElement('canvas'); c.width = W; c.height = H;
    const g = c.getContext('2d');
    const css = getComputedStyle(document.documentElement);
    const accent = `rgb(${css.getPropertyValue('--accent-rgb').trim() || '124, 140, 255'})`;
    const accentA = (a) => `rgba(${css.getPropertyValue('--accent-rgb').trim() || '124, 140, 255'}, ${a})`;
    // sfondo
    const bg = g.createLinearGradient(0, 0, W, H); bg.addColorStop(0, '#0B0C10'); bg.addColorStop(1, '#14162050');
    g.fillStyle = '#0B0C10'; g.fillRect(0, 0, W, H); g.fillStyle = bg; g.fillRect(0, 0, W, H);
    const glow = g.createRadialGradient(W * 0.85, -60, 10, W * 0.85, -60, 700); glow.addColorStop(0, accentA(0.35)); glow.addColorStop(1, accentA(0));
    g.fillStyle = glow; g.fillRect(0, 0, W, H);
    // stelle (posizioni fisse: l'immagine è sempre uguale per lo stesso risultato)
    let seed = 7; const rnd = () => ((seed = (seed * 16807) % 2147483647) / 2147483647);
    for (let i = 0; i < 90; i++) { g.fillStyle = `rgba(255,255,255,${0.08 + rnd() * 0.35})`; g.beginPath(); g.arc(rnd() * W, rnd() * H, rnd() * 1.6 + 0.3, 0, Math.PI * 2); g.fill(); }
    // marchio Astral (stesso tracciato del logo)
    g.save(); g.translate(64, 52); g.scale(0.11, 0.11); g.fillStyle = accent;
    g.fill(new Path2D('M256 48 468 464H360L202 153.96Z')); g.fill(new Path2D('M189 179.47 243 285.43 152 464H44Z')); g.restore();
    const font = (w, s) => `${w} ${s}px Inter, "Segoe UI", system-ui, sans-serif`;
    g.fillStyle = '#ECEDF1'; g.font = font(700, 34); g.fillText('Astral Client', 132, 92);
    g.fillStyle = '#9A9FAD'; g.font = font(500, 20); g.fillText(`FPS Benchmark · Minecraft ${it.mcVersion}`, 132, 122);
    g.textAlign = 'right'; g.fillStyle = '#6B7080'; g.font = font(500, 18); g.fillText(fmtDate(it.at), W - 64, 92); g.textAlign = 'left';
    const cmp = it.mode === 'compare';
    const main = cmp ? it.on : it.result;
    // numero grande
    g.fillStyle = '#ECEDF1'; g.font = font(800, 150); g.fillText(nf(main.avgFps), 64, 330);
    const bigW = g.measureText(nf(main.avgFps)).width;
    g.fillStyle = accent; g.font = font(700, 40); g.fillText('FPS', 64 + bigW + 18, 330);
    g.fillStyle = '#9A9FAD'; g.font = font(500, 22);
    g.fillText(cmp ? t('bench.cardCompare', { off: nf(it.off.avgFps), pct: signedPct(it.compare.avgFps.pct) }) : t(it.fpsBoost ? 'bench.withBoost' : 'bench.withoutBoost'), 68, 372);
    // tessere
    const tiles = [['low1', 'bench.m.low1'], ['low01', 'bench.m.low01'], ['min', 'bench.m.min'], ['frameTimeMs', 'bench.m.frametime']];
    tiles.forEach(([k, lbl], i) => {
      const x = 64 + i * 270, y = 430, w = 250, hh = 120;
      g.fillStyle = 'rgba(255,255,255,0.04)'; g.strokeStyle = 'rgba(255,255,255,0.09)'; g.lineWidth = 2;
      g.beginPath(); g.roundRect(x, y, w, hh, 18); g.fill(); g.stroke();
      g.fillStyle = '#9A9FAD'; g.font = font(600, 18); g.fillText(t(lbl).toUpperCase(), x + 22, y + 38);
      g.fillStyle = '#ECEDF1'; g.font = font(750, 44); g.fillText(k === 'frameTimeMs' ? `${nf(main[k], 1)} ms` : nf(main[k]), x + 22, y + 92);
      const d = cmp && it.compare[k];
      if (d && d.pct !== null && k !== 'frameTimeMs') { g.textAlign = 'right'; g.fillStyle = d.pct >= 0 ? '#3DD68C' : '#F06272'; g.font = font(700, 20); g.fillText(signedPct(d.pct), x + w - 20, y + 38); g.textAlign = 'left'; }
    });
    // mini grafico a barre (destra)
    const bx = 700, by = 170, bw = 436, bh = 210;
    const ser = cmp ? [['off', it.off, 'rgba(255,255,255,0.28)'], ['on', it.on, accent]] : [['x', it.result, accent]];
    const keys = ['avgFps', 'low1', 'min'];
    const top = Math.max(30, ...ser.flatMap(([, d]) => keys.map((k) => d[k] || 0)));
    const gw = bw / keys.length; const barW = cmp ? 44 : 70;
    keys.forEach((k, gi) => {
      ser.forEach(([, d, col], si) => {
        const v = d[k] || 0; const hh = (bh - 30) * (v / top);
        const x = bx + gi * gw + (gw - barW * ser.length - 8 * (ser.length - 1)) / 2 + si * (barW + 8);
        g.fillStyle = col; g.beginPath(); g.roundRect(x, by + bh - 30 - hh, barW, hh, 8); g.fill();
      });
      g.fillStyle = '#6B7080'; g.font = font(600, 16); g.textAlign = 'center'; g.fillText(t(METRICS.find((m) => m[0] === k)[1]), bx + gi * gw + gw / 2, by + bh); g.textAlign = 'left';
    });
    if (cmp) {
      g.font = font(600, 16);
      g.fillStyle = 'rgba(255,255,255,0.28)'; g.fillRect(bx, by - 30, 14, 14); g.fillStyle = '#9A9FAD'; g.fillText(t('bench.withoutBoost'), bx + 22, by - 18);
      const off2 = bx + 40 + g.measureText(t('bench.withoutBoost')).width;
      g.fillStyle = accent; g.fillRect(off2, by - 30, 14, 14); g.fillStyle = '#9A9FAD'; g.fillText(t('bench.withBoost'), off2 + 22, by - 18);
    }
    g.fillStyle = '#6B7080'; g.font = font(500, 16); g.fillText(`astralclient · ${t('bench.cardFoot')}`, 64, H - 30);
    return c.toDataURL('image/png');
  }
  async function exportPng(it, how) {
    const url = drawCard(it);
    if (how === 'copy') { const r = await A.bench.copyPng(url); toast(r && r.ok ? t('bench.imageCopied') : t('api.err.generic'), !(r && r.ok)); return; }
    const r = await A.bench.savePng(url, `astral-benchmark-${it.mcVersion}-${new Date(it.at).toISOString().slice(0, 10)}`);
    if (r && r.ok && r.data.saved) toast(t('bench.imageSaved', { file: r.data.file }));
    else if (r && !r.ok) toast(t('api.err.generic'), true);
  }
  return { render, draw, drawCard, shareText, get running() { return st.running; } };
})();
function ICON_GAUGE() { return h('span', { html: '<svg viewBox="0 0 24 24"><path d="M4.5 18.5a8 8 0 1 1 15 0"/><path d="m12 13.5 3.5-4"/><circle cx="12" cy="14" r="1.25"/></svg>' }).firstChild; }

// =====================================================================================
// 3) AMICI & CHAT
// =====================================================================================
const Social = (() => {
  const st = { status: null, data: null, error: null, chat: null, msgs: {}, lastId: {}, polling: null, seenInv: new Set(), busy: false };
  const bodyEl = () => $('#friends-body');
  async function refreshStatus() {
    const r = await A.friends.status();
    st.status = r && r.ok ? r.data : { signedIn: false, account: null };
    return st.status;
  }
  async function load() {
    const r = await A.friends.list();
    if (r && r.ok) { st.data = r.data; st.error = null; }
    else { st.error = r && r.error; if (st.error === 'unauthorized' || st.error === 'premium_required' || st.error === 'no_account') st.data = null; }
    updateBadge();
  }
  async function render(showSkeleton) {
    const root = bodyEl(); if (!root) return;
    if (showSkeleton && !st.data) root.replaceChildren(skeletons(3));
    await refreshStatus();
    $('#friend-add').hidden = !st.status.signedIn;
    if (!st.status.signedIn) return drawGate(root);
    await load();
    draw();
  }
  // ---- accesso ----
  function drawGate(root) {
    const acc = st.status && st.status.account;
    const parts = [];
    if (!acc || acc.type === 'offline') {
      parts.push(h('div', { class: 'fr-gate' },
        h('div', { class: 'fr-gate-ico', html: ICON.users }),
        // account offline: le funzioni online (amici, chat, presenza, cosmetici) restano spente
        h('b', { text: t(acc && acc.type === 'offline' ? 'account.needsVerified' : 'friends.gate.msTitle') }), h('p', { text: t('friends.gate.msText') }),
        h('button', { class: 'btn primary', onclick: () => login() }, icon('user'), h('span', { text: t('friends.gate.msBtn') }))));
    } else {
      const btn = h('button', { class: 'btn primary' }, icon('lock'), h('span', { text: t('friends.gate.signIn') }));
      const err = h('p', { class: 'fr-gate-err', hidden: true });
      btn.onclick = async () => {
        btn.disabled = true; btn.lastChild.textContent = t('friends.gate.signingIn'); err.hidden = true;
        const r = await A.friends.signIn();
        btn.disabled = false; btn.lastChild.textContent = t('friends.gate.signIn');
        if (r && r.ok) { toast(t('friends.gate.ok', { name: r.data.name })); render(true); }
        else { err.hidden = false; err.textContent = apiErr(r && r.error); }
      };
      parts.push(h('div', { class: 'fr-gate' },
        h('img', { class: 'fr-gate-head', src: avatar(acc.uuid, 96), alt: '' }),
        h('b', { text: t('friends.gate.title', { name: acc.name }) }),
        h('p', { text: t('friends.gate.text') }),
        h('ul', { class: 'fr-gate-list' }, ['friends.gate.p1', 'friends.gate.p2', 'friends.gate.p3'].map((k) => h('li', {}, icon('check'), h('span', { text: t(k) })))),
        btn, err));
    }
    root.replaceChildren(...parts);
  }
  function offlineCard() {
    return h('div', { class: 'fr-offline' }, h('span', { class: 'fr-off-ico', html: ICON.alert }),
      h('div', {}, h('b', { text: t(st.error === 'worker_offline' ? 'friends.offlineTitle' : 'friends.unavailTitle') }), h('small', { text: t('friends.offlineText') })),
      h('button', { class: 'btn ghost small', onclick: () => render(true) }, icon('refresh'), h('span', { text: t('friends.retry') })));
  }
  // ---- elenco + chat ----
  function stateText(f) {
    if (!f.online) return [t('friends.offline'), 'off'];
    const v = f.version ? ` · ${f.version}` : '';
    if (f.state === 'multiplayer') return [f.server ? t('friends.onServer', { server: f.server }) + v : t('friends.inMultiplayer') + v, 'game'];
    if (f.state === 'singleplayer') return [t('friends.inSingleplayer') + v, 'game'];
    if (f.state === 'menu') return [t('friends.inMenu') + v, 'game'];
    return [t('friends.inLauncher'), 'on'];
  }
  function row(f, actions = [], { selectable = false } = {}) {
    const [txt, cls] = stateText(f);
    const el = h('div', { class: 'f-row' + (selectable ? ' sel' : '') + (st.chat === f.uuid ? ' active' : ''), ...(selectable ? { tabindex: '0', role: 'button' } : {}) },
      h('div', { class: 'f-av' }, h('img', { class: 'f-head', src: avatar(f.uuid, 40), alt: '', loading: 'lazy' }), h('i', { class: `f-dot ${cls}` })),
      h('div', { class: 'f-main' }, h('div', { class: 'f-name' }, h('b', { text: f.name }), ...friendBadge(f)), h('span', { class: `f-status ${cls}`, text: txt })),
      f.unread ? h('span', { class: 'f-unread', text: f.unread > 99 ? '99+' : String(f.unread) }) : null,
      actions.length ? h('div', { class: 'f-actions' }, ...actions) : null);
    if (selectable) { el.onclick = (e) => { if (e.target.closest('button')) return; openChat(f.uuid); }; el.onkeydown = (e) => { if (e.key === 'Enter') openChat(f.uuid); }; }
    return el;
  }
  const btn = (label, cls, fn, ico) => h('button', { class: `btn small ${cls}`, onclick: async (e) => { e.stopPropagation(); const b = e.currentTarget; b.disabled = true; try { await fn(); } finally { b.disabled = false; } } }, ico ? icon(ico) : null, h('span', { text: t(label) }));
  async function act(fn, ...a) {
    const r = await fn(...a);
    if (!r || !r.ok) { toast(apiErr(r && r.error), true); return null; }
    return r.data || true;
  }
  function draw() {
    const root = bodyEl(); if (!root) return;
    if (!st.data) {
      if (OFFLINE_CODES.includes(st.error) || !st.error) return root.replaceChildren(offlineCard());
      if (st.error === 'unauthorized' || st.error === 'session_expired') return render(false);
      return root.replaceChildren(h('div', { class: 'empty-state', text: apiErr(st.error) }));
    }
    const d = st.data;
    const left = h('div', { class: 'fr-list' });
    if (OFFLINE_CODES.includes(st.error)) left.append(offlineCard());
    if (d.invites.length) {
      left.append(h('h3', { text: t('friends.invites') }),
        ...d.invites.map((inv) => h('div', { class: 'f-row invite' },
          h('div', { class: 'f-av' }, h('img', { class: 'f-head', src: avatar(inv.from, 40), alt: '' })),
          h('div', { class: 'f-main' }, h('b', { text: t('friends.inviteFrom', { name: inv.name, server: inv.server }) }), h('span', { class: 'f-status game', text: inv.version ? `Minecraft ${inv.version}` : '' })),
          h('div', { class: 'f-actions' },
            btn('friends.join', 'primary', async () => { await act(A.friends.dismiss, inv.id); await joinFriend(inv.server, inv.version); }, 'play'),
            btn('friends.decline', 'ghost', async () => { await act(A.friends.dismiss, inv.id); await reload(); })))));
    }
    if (d.incoming.length) {
      left.append(h('h3', { text: t('friends.requests') }), ...d.incoming.map((f) => row(f, [
        btn('friends.accept', 'primary', async () => { if (await act(A.friends.accept, f.uuid)) { toast(t('friends.nowFriends')); await reload(); } }),
        btn('friends.decline', 'ghost', async () => { if (await act(A.friends.decline, f.uuid)) await reload(); })])));
    }
    const sorted = [...d.friends].sort((a, b) => (b.online - a.online) || ((b.state && b.state !== 'launcher') - (a.state && a.state !== 'launcher')) || (b.unread - a.unread) || a.name.localeCompare(b.name));
    left.append(h('h3', { text: `${t('friends.list')} · ${sorted.filter((f) => f.online).length}/${sorted.length}` }));
    if (!sorted.length) left.append(h('div', { class: 'empty-state', text: t('friends.empty') }));
    left.append(...sorted.map((f) => row(f, [], { selectable: true })));
    if (d.outgoing.length) left.append(h('h3', { text: t('friends.sent') }), ...d.outgoing.map((f) => row(f, [btn('friends.cancel', 'ghost', async () => { if (await act(A.friends.remove, f.uuid)) await reload(); })])));
    left.append(h('button', { class: 'link-btn fr-privacy-link', onclick: () => { showView('settings'); $('#set-social').scrollIntoView({ behavior: 'smooth', block: 'start' }); } }, icon('lock'), t('friends.privacyLink')));
    const right = h('div', { class: 'fr-chat' }, chatPane());
    root.replaceChildren(h('div', { class: 'fr-layout' }, left, right));
    const list = $('.fr-msgs', root); if (list) list.scrollTop = list.scrollHeight;
  }
  function friendBy(uuid) { return st.data && st.data.friends.find((f) => f.uuid === uuid); }
  function chatPane() {
    const f = st.chat && friendBy(st.chat);
    if (!f) return h('div', { class: 'fr-chat-empty' }, h('div', { class: 'fr-gate-ico', html: ICON_CHAT }), h('b', { text: t('chat.pickTitle') }), h('small', { class: 'muted', text: t('chat.pickText') }));
    const [txt, cls] = stateText(f);
    const canJoin = f.online && f.state === 'multiplayer' && f.server;
    const head = h('div', { class: 'fr-chat-head' },
      h('div', { class: 'f-av' }, h('img', { class: 'f-head', src: avatar(f.uuid, 40), alt: '' }), h('i', { class: `f-dot ${cls}` })),
      h('div', { class: 'f-main' }, h('div', { class: 'f-name' }, h('b', { text: f.name }), ...friendBadge(f)), h('span', { class: `f-status ${cls}`, text: txt })),
      h('div', { class: 'f-actions' },
        canJoin ? btn('friends.join', 'primary', () => joinFriend(f.server, f.version), 'play') : null,
        btn('friends.inviteMine', 'ghost', async () => { if (await act(A.friends.invite, f.uuid)) toast(t('friends.inviteSent')); }, 'server'),
        h('button', { class: 'icon-btn', title: t('friends.remove'), html: ICON.trash, onclick: () => confirmRemove(f) })));
    const msgs = st.msgs[f.uuid];
    const list = h('div', { class: 'fr-msgs' });
    if (!msgs) list.append(h('div', { class: 'fr-msgs-state' }, h('span', { class: 'spin' })));
    else if (msgs.error) list.append(h('div', { class: 'fr-msgs-state muted small', text: apiErr(msgs.error) }));
    else if (!msgs.list.length) list.append(h('div', { class: 'fr-msgs-state muted small', text: t('chat.empty', { name: f.name }) }));
    else {
      let lastDay = '';
      for (const m of msgs.list) {
        const day = new Date(m.at).toDateString();
        if (day !== lastDay) { lastDay = day; list.append(h('div', { class: 'fr-day', text: new Intl.DateTimeFormat(window.i18n.lang === 'it' ? 'it-IT' : 'en-GB', { weekday: 'short', day: 'numeric', month: 'short' }).format(new Date(m.at)) })); }
        list.append(h('div', { class: 'fr-msg' + (m.mine ? ' mine' : '') + (m.pending ? ' pending' : '') }, h('span', { class: 'fr-bubble', text: m.body }),
          h('small', { text: new Intl.DateTimeFormat(window.i18n.lang === 'it' ? 'it-IT' : 'en-GB', { hour: '2-digit', minute: '2-digit' }).format(new Date(m.at)) })));
      }
    }
    const input = h('input', { type: 'text', maxlength: '500', placeholder: t('chat.placeholder', { name: f.name }), spellcheck: 'true' });
    const sendBtn = h('button', { class: 'btn primary', type: 'submit', 'aria-label': t('chat.send') }, h('span', { html: '<svg viewBox="0 0 24 24"><path d="M4.5 12 19.5 4.5 15 19.5l-3-6.5z"/><path d="m12 13 7.5-8.5"/></svg>' }).firstChild);
    const form = h('form', { class: 'fr-compose' }, input, sendBtn);
    form.onsubmit = async (e) => { e.preventDefault(); const text = input.value.trim(); if (!text) return; input.value = ''; await sendMsg(f.uuid, text); };
    setTimeout(() => { if (document.activeElement === document.body) input.focus(); }, 0);
    return h('div', { class: 'fr-chat-box' }, head, list, form);
  }
  const ICON_CHAT = '<svg viewBox="0 0 24 24"><path d="M5.5 6.5h13a1.5 1.5 0 0 1 1.5 1.5v7.5a1.5 1.5 0 0 1-1.5 1.5H12l-4 3v-3H5.5A1.5 1.5 0 0 1 4 15.5V8a1.5 1.5 0 0 1 1.5-1.5z"/></svg>';
  function confirmRemove(f) {
    openModal({ title: t('friends.removeTitle', { name: f.name }), text: t('friends.removeText'), actions: [
      { label: t('common.cancel') },
      { label: t('friends.remove'), cls: 'danger', run: async () => { if (await act(A.friends.remove, f.uuid)) { if (st.chat === f.uuid) st.chat = null; await reload(); } } }] });
  }
  async function openChat(uuid) {
    st.chat = uuid; draw();
    await pollChat(true);
  }
  async function pollChat(initial = false) {
    const uuid = st.chat; if (!uuid) return;
    const cur = st.msgs[uuid];
    const after = initial || !cur || cur.error ? 0 : (st.lastId[uuid] || 0);
    const r = await A.chat.messages(uuid, after);
    if (st.chat !== uuid) return;
    if (!r || !r.ok) { if (initial || !cur) st.msgs[uuid] = { error: r && r.error, list: [] }; if (currentView === 'friends') redrawChat(); return; }
    const list = after && cur && !cur.error ? cur.list.filter((m) => !m.pending).concat(r.data.messages.filter((m) => !cur.list.some((x) => x.id === m.id))) : r.data.messages;
    const changed = !cur || cur.error || list.length !== cur.list.filter((m) => !m.pending).length;
    st.msgs[uuid] = { list: list.slice(-200) };
    const maxId = list.reduce((a, m) => Math.max(a, m.id || 0), 0);
    if (maxId > (st.lastId[uuid] || 0) || initial) {
      st.lastId[uuid] = maxId;
      if (maxId) A.chat.read(uuid, maxId).catch(() => {});
      const f = friendBy(uuid); if (f && f.unread) { f.unread = 0; updateBadge(); }
    }
    if ((changed || initial) && currentView === 'friends') redrawChat();
  }
  function redrawChat() {
    const box = $('.fr-chat'); if (!box) return draw();
    const input = $('.fr-compose input', box); const val = input ? input.value : ''; const focused = input && document.activeElement === input;
    box.replaceChildren(chatPane());
    const ni = $('.fr-compose input', box); if (ni) { ni.value = val; if (focused) ni.focus(); }
    const list = $('.fr-msgs', box); if (list) list.scrollTop = list.scrollHeight;
    $$('.fr-list .f-row.sel').forEach((r) => r.classList.toggle('active', false));
  }
  async function sendMsg(uuid, text) {
    const cur = st.msgs[uuid] && !st.msgs[uuid].error ? st.msgs[uuid] : { list: [] };
    const tmp = { id: 0, mine: true, body: text, at: Date.now(), pending: true };
    st.msgs[uuid] = { list: [...cur.list, tmp] }; redrawChat();
    const r = await A.chat.send(uuid, text);
    const now = st.msgs[uuid] ? st.msgs[uuid].list.filter((m) => m !== tmp) : [];
    if (r && r.ok && r.data) { now.push({ ...r.data, mine: true }); st.lastId[uuid] = Math.max(st.lastId[uuid] || 0, r.data.id || 0); }
    else toast(apiErr(r && r.error), true);
    st.msgs[uuid] = { list: now }; redrawChat();
  }
  async function reload() { await load(); if (currentView === 'friends') draw(); }
  // Un click: imposta il server come destinazione e avvia il gioco (1.21.11/26.4 quickPlay, 1.8.9 --server)
  async function joinFriend(server, version) {
    const r = await A.friends.join(server, version);
    if (!r || !r.ok) return toast(apiErr(r && r.error), true);
    settings = r.data.settings;
    const go = async () => { renderHome(); showView('home'); launch(); };
    if (r.data.versionMismatch) {
      return openModal({ title: t('friends.verTitle', { v: r.data.versionMismatch }), text: t('friends.verText', { v: r.data.versionMismatch, mine: profile().version }), actions: [
        { label: t('friends.verKeep'), run: go },
        { label: t('friends.verSwitch', { v: r.data.versionMismatch }), cls: 'primary', run: async () => { await setProfileVersion(r.data.versionMismatch); await go(); } }] });
    }
    await go();
  }
  function totalUnread() { return st.data ? st.data.friends.reduce((a, f) => a + (f.unread || 0), 0) : 0; }
  function updateBadge() {
    const d = st.data; const b = $('#friends-badge'); if (!b) return;
    const n = d ? d.incoming.length + d.invites.length + totalUnread() : 0;
    b.hidden = !n; b.textContent = n > 99 ? '99+' : n;
    for (const inv of (d && d.invites) || []) {
      if (!st.seenInv.has(inv.id)) { st.seenInv.add(inv.id); if (currentView !== 'friends') toast(t('friends.inviteFrom', { name: inv.name, server: inv.server })); }
    }
  }
  // polling: elenco ogni 20 s (pagina aperta) o 45 s; chat aperta ogni 4 s
  setInterval(async () => {
    if (document.visibilityState !== 'visible' || !(st.status && st.status.signedIn)) return;
    if (currentView === 'friends') { await load(); if (!document.querySelector('.fr-compose input:focus') || !st.chat) draw(); else redrawList(); }
  }, 20000);
  setInterval(async () => { if (st.status && st.status.signedIn && currentView !== 'friends') await load(); }, 45000);
  setInterval(() => { if (currentView === 'friends' && st.chat && document.visibilityState === 'visible') pollChat(false); }, 4000);
  function redrawList() { const left = $('.fr-list'); if (!left) return draw(); const keep = $('.fr-chat'); draw(); if (keep && $('.fr-chat')) { /* ridisegnato insieme */ } }
  setTimeout(async () => { await refreshStatus(); if (st.status.signedIn) { await load(); } }, 5000);
  return { render, reload, updateBadge, joinFriend, get state() { return st; } };
})();
// compatibilità con il codice v1.4/1.5 (renderer.js chiama renderFriends)
function renderFriends(showSkeleton) { return Social.render(showSkeleton); }
$('#friend-add')?.addEventListener('submit', async (e) => {
  e.preventDefault();
  const inp = $('#friend-name'); const name = inp.value.trim();
  if (!/^[A-Za-z0-9_]{2,16}$/.test(name)) { toast(t('friends.err.player_not_found'), true); return; }
  const r = await A.friends.request(name);
  if (!r || !r.ok) return toast(apiErr(r && r.error), true);
  inp.value = ''; toast(t(r.data.friend ? 'friends.nowFriends' : 'friends.requestSent')); Social.reload();
});

// =====================================================================================
// 4) HYPIXEL: badge nel browser mod e nelle mod installate
// =====================================================================================
const Hypixel = (() => {
  let db = null;
  const norm = (s) => String(s || '').toLowerCase().normalize('NFKD').replace(/[^a-z0-9]/g, '');
  A.hypixel.list().then((d) => { db = d; if (currentView === 'mods') { try { renderMods(); } catch {} } }).catch(() => {});
  function lookup({ source, id, slug, title }) {
    if (!db) return null;
    const src = source === 'curseforge' ? 'curseforge' : 'modrinth';
    return (id && db.ids[`${src}:${id}`]) || (src === 'modrinth' && slug && db.slugs[norm(slug)]) || (title && db.titles[norm(title)]) || null;
  }
  // stato: allowed | disallowed | unverified (default). Mai "ammessa" senza voce con fonte nell'elenco.
  function badge(mod, { compact = false } = {}) {
    const e = lookup(mod);
    const s = e ? e.s : 'unverified';
    const tip = e ? `${t(e.b === 'named' ? 'hypixel.basisNamed' : 'hypixel.basisCategory')}\n“${e.q}”${e.x ? `\n${e.x}` : ''}` : t('hypixel.unverifiedTip');
    const el = h('span', { class: `hx-badge ${s}${compact ? ' compact' : ''}`, 'data-tip': tip, tabindex: '0' },
      h('span', { html: s === 'allowed' ? ICON.check : s === 'disallowed' ? ICON.x : '<svg viewBox="0 0 24 24"><circle cx="12" cy="12" r="7.5"/><path d="M12 8.5v.01M12 11v4.5"/></svg>' }).firstChild,
      h('span', { text: t(`hypixel.${s}`) }));
    if (e && e.u) el.onclick = (ev) => { ev.stopPropagation(); A.openExternal(e.u); };
    return el;
  }
  return { badge, lookup, get policy() { return db && db.policy; } };
})();
function hypixelBadge(mod, opts) { try { return Hypixel.badge(mod, opts); } catch { return null; } }

// =====================================================================================
// 5) IMPOSTAZIONI: crash report, Discord, privacy amici, stato CurseForge
// =====================================================================================
const V16Settings = (() => {
  async function bind() {
    const map = { '#set-crash-auto': 'crashAutoSend', '#set-rpc': 'discordRpc', '#set-rpc-server': 'discordRpcShowServer',
      '#set-fr-online': 'friendsShowOnline', '#set-fr-server': 'friendsShowServer', '#set-fr-invites': 'friendsAllowInvites' };
    const defOn = ['discordRpc', 'discordRpcShowServer', 'friendsShowOnline', 'friendsShowServer', 'friendsAllowInvites'];
    for (const [sel, key] of Object.entries(map)) {
      const el = $(sel); if (!el) continue;
      el.checked = defOn.includes(key) ? settings[key] !== false : settings[key] === true;
      el.onchange = async (e) => {
        await save({ [key]: e.target.checked });
        if (key.startsWith('discordRpc')) { const r = await A.rpc.apply(); drawRpc(r); }
        if (key.startsWith('friends')) { A.friends.applyPrivacy(); if (key === 'friendsAllowInvites') Social.reload(); }
        bind();
      };
    }
    $('#set-rpc-server').disabled = settings.discordRpc === false;
    $('#set-rpc-server').closest('.set-row').classList.toggle('off', settings.discordRpc === false);
    $('#set-fr-server').disabled = settings.friendsShowOnline === false;
    $('#set-fr-server').closest('.set-row').classList.toggle('off', settings.friendsShowOnline === false);
    A.rpc.state().then(drawRpc).catch(() => {});
    drawAccount();
    drawCurseForge();
  }
  function drawRpc(r) {
    const el = $('#rpc-state'); if (!el || !r) return;
    const k = !r.enabled ? 'off' : r.state === 'connected' ? 'connected' : r.state === 'connecting' ? 'connecting' : 'notFound';
    el.className = `st-line ${k}`; el.textContent = t(`rpc.state.${k}`);
  }
  async function drawAccount() {
    const el = $('#social-account'); if (!el) return;
    const r = await A.friends.status();
    const s = r && r.ok ? r.data : null;
    el.innerHTML = '';
    if (s && s.signedIn && s.account) {
      el.append(h('small', { class: 'st-line connected', text: t('social.signedInAs', { name: s.account.name }) }),
        h('button', { class: 'btn ghost small', text: t('social.signOut'), onclick: async () => { await A.friends.signOut(); toast(t('social.signedOut')); drawAccount(); Social.render(false); } }));
    } else el.append(h('small', { class: 'st-line off', text: t('social.notSignedIn') }), h('button', { class: 'btn ghost small', text: t('social.goFriends'), onclick: () => showView('friends') }));
  }
  async function drawCurseForge() {
    const el = $('#cf-status'); if (!el) return;
    el.className = 'st-line connecting'; el.textContent = t('about.cf.checking');
    const r = await A.modSources();
    const ok = !!(r && r.ok && r.curseforge);
    el.className = `st-line ${ok ? 'connected' : 'off'}`;
    el.textContent = ok ? t('about.cf.ok') : t('about.cf.unavailable');
  }
  A.rpc.onState(() => A.rpc.state().then(drawRpc).catch(() => {}));
  return { bind };
})();

// =====================================================================================
// 6) COMPATIBILITÀ DELLE MOD: dialogo prima dell'avvio (e dopo un crash di Fabric), ripristino, scelta all'installazione
// =====================================================================================
const Compat = (() => {
  const ICON_SHIELD = '<svg viewBox="0 0 24 24"><path d="M12 3.5 5 6.5v5c0 4.3 3 7.6 7 9 4-1.4 7-4.7 7-9v-5z"/><path d="M12 9v3.5M12 15.5h.01"/></svg>';
  const names = (items) => items.map((i) => i.name).join(', ');
  const chip = (it) => h('span', { class: 'cp-chip' }, h('b', { text: it.name }), it.nested ? h('small', { text: it.nested.version }) : null);
  function groupTitle(g) {
    switch (g.kind) {
      case 'renderer-sodium': return g.sodium ? t('compat.g.sodiumVulkan') : t('compat.g.vulkanWith', { list: names(g.items) });
      case 'renderer-vulkan': return t('compat.g.vulkanChosen');
      case 'hub': return t('compat.g.hub', { name: g.hub.name, list: names(g.items) });
      case 'pair': return t('compat.g.pair', { a: g.items[0].name, b: g.items[1].name });
      case 'java': return t('compat.g.java', { v: g.javaMajor || g.items[0].range.replace(/[^\d]/g, '') || '?' });
      default: return t(`compat.g.${g.kind}`);
    }
  }
  function itemDetail(g, it) {
    if (g.kind === 'mc') return it.nested ? t('compat.d.mcNested', { v: it.nested.version, range: it.range, have: it.have }) : t('compat.d.mc', { range: it.range, have: it.have });
    if (g.kind === 'java') return it.nested ? t('compat.d.javaNested', { part: it.nested.id, range: it.range, have: it.have }) : t('compat.d.java', { range: it.range, have: it.have });
    if (g.kind === 'loader') return t('compat.d.loader', { range: it.range, have: it.have || '?' });
    if (g.kind === 'missing') return it.found ? t('compat.d.depVersion', { dep: it.dep, range: it.range, found: it.found }) : t('compat.d.missing', { dep: it.dep });
    if (g.kind === 'duplicate') return t('compat.d.duplicate', { v: it.version || '' });
    if (g.kind === 'corrupt') return t('compat.d.corrupt');
    if (g.kind === 'crash') return t('compat.d.crash');
    return '';
  }
  function choiceText(g, c) {
    if (g.kind === 'renderer-sodium' || g.kind === 'renderer-vulkan') {
      if (c.id === 'keep-vulkanmod') return [t('compat.c.keepVulkan'), t('compat.c.keepVulkanSub', { list: names(g.items) })];
      return [g.sodium || g.kind === 'renderer-vulkan' ? t('compat.c.keepSodium') : t('compat.c.dropVulkan'), t('compat.c.keepSodiumSub')];
    }
    if (c.id === 'use-java') return [t('compat.c.useJava', { v: c.javaMajor }), t('compat.c.useJavaSub')];
    if (g.kind === 'java') return [t('compat.c.disableJava', { list: names(g.items) }), t('compat.c.disableSub')];
    if (g.kind === 'pair') { const keep = c.id === 'keep-a' ? g.items[0] : g.items[1]; const drop = c.id === 'keep-a' ? g.items[1] : g.items[0]; return [t('compat.c.keep', { name: keep.name }), t('compat.c.disables', { list: drop.name })]; }
    if (g.kind === 'hub') return c.id === 'disable-hub' ? [t('compat.c.keep', { name: names(g.items) }), t('compat.c.disables', { list: g.hub.name })] : [t('compat.c.keep', { name: g.hub.name }), t('compat.c.disables', { list: names(g.items) })];
    return [t('compat.c.disableAll'), t('compat.c.disableSub')];
  }
  function groupCard(g, decisions) {
    const single = g.choices.length === 1;
    const card = h('div', { class: `cp-group ${g.kind}` });
    card.append(h('div', { class: 'cp-g-head' }, h('span', { class: 'cp-g-ico', html: g.kind === 'java' ? ICON.gear : g.kind.startsWith('renderer') ? ICON_GAUGE().outerHTML : ICON.alert }),
      h('b', { text: groupTitle(g) })));
    if (g.kind === 'renderer-sodium' && !decisions.__seenVkNote) card.append(h('p', { class: 'cp-note', text: t('compat.vulkanNote') }));
    if (!['pair', 'renderer-sodium', 'renderer-vulkan', 'hub'].includes(g.kind) || g.kind === 'renderer-vulkan') {
      card.append(h('div', { class: 'cp-items' }, g.items.map((it) => h('div', { class: 'cp-item' }, h('b', { text: it.name }), h('small', { text: itemDetail(g, it) || '' })))));
    } else if (g.kind !== 'pair') card.append(h('div', { class: 'cp-chips' }, g.items.map(chip)));
    if (single) { card.append(h('div', { class: 'cp-single' }, icon('check'), h('span', { text: t('compat.willDisable') }))); return card; }
    const opts = h('div', { class: 'cp-choices', role: 'radiogroup' });
    for (const c of g.choices) {
      const [title, sub] = choiceText(g, c);
      const sel = (decisions[g.id] || (g.choices.find((x) => x.recommended) || g.choices[0]).id) === c.id;
      const b = h('button', { type: 'button', class: 'cp-choice' + (sel ? ' on' : ''), role: 'radio', 'aria-checked': sel ? 'true' : 'false' },
        h('i', { class: 'cp-radio' }), h('div', {}, h('b', {}, title, c.recommended ? h('span', { class: 'tag latest', text: t('compat.recommended') }) : null), h('small', { text: sub })));
      b.onclick = () => { decisions[g.id] = c.id; $$('.cp-choice', opts).forEach((x) => { x.classList.toggle('on', x === b); x.setAttribute('aria-checked', x === b ? 'true' : 'false'); }); };
      opts.append(b);
    }
    card.append(opts);
    return card;
  }
  // data = { profileId, mcVersion, java, renderer, groups, fromCrash }
  function open(data, { onDone } = {}) {
    if (!data || !data.groups || !data.groups.length) return;
    const decisions = {};
    const total = data.groups.reduce((a, g) => a + (g.kind === 'pair' ? 2 : g.items.length + (g.hub ? 1 : 0)), 0);
    const run = async (auto) => {
      const r = await A.compat.apply({ profileId: data.profileId, decisions, auto });
      if (!r || !r.ok) return toast(apiErr(r && r.error), true);
      settings = r.data.settings;
      const parts = [];
      if (r.data.moved.length) parts.push(t('compat.doneMoved', { n: r.data.moved.length }));
      if (r.data.javaMajor) parts.push(t('compat.doneJava', { v: r.data.javaMajor }));
      if (r.data.renderer) parts.push(t('compat.doneRenderer', { r: r.data.renderer === 'vulkanmod' ? 'VulkanMod' : 'Sodium' }));
      toast(parts.join(' · ') || t('compat.doneNone'));
      renderHome(); if (currentView === 'mods') renderMods();
      if (onDone) onDone();
      else if (data.fromCrash) setStatus('compat.fixedRelaunch', {}, 0);
    };
    openModal({
      wide: true,
      head: h('div', { class: 'crash-head cp-head' }, h('div', { class: 'crash-ico cp-ico', html: ICON_SHIELD }),
        h('div', {}, h('h2', { text: t(data.fromCrash ? 'compat.titleCrash' : 'compat.title') }),
          h('p', { class: 'muted small', text: t('compat.sub', { mc: data.mcVersion, java: data.java || '?', n: total }) }))),
      body: [h('div', { class: 'cp-list' }, data.groups.map((g) => groupCard(g, decisions))),
        h('p', { class: 'muted small cp-foot' }, icon('lock'), h('span', { text: t('compat.foot') }))],
      actions: [
        { label: t('common.cancel') },
        { label: t(data.fromCrash ? 'compat.applyOnly' : 'compat.applyLaunch'), run: () => run(false) },
        { label: t('compat.auto'), cls: 'primary', run: () => run(true) }
      ]
    });
  }
  A.compat.onIssues((d) => { playing = false; updatePlay(); setStatus('compat.crashStatus', {}, 0); open(d, { onDone: () => launch() }); });

  // ---- Mod > Installate: mod disattivate con "Ripristina" ----
  async function renderDisabled(box) {
    if (!box) return;
    const r = await A.compat.disabled({ profileId: profile().id });
    box.innerHTML = '';
    const items = r && r.ok ? r.data.items : [];
    if (!items.length) return;
    box.append(h('div', { class: 'view-head sub cp-dis-head' }, h('h3', { text: t('compat.disabledTitle', { n: items.length }) }),
      h('button', { class: 'btn ghost small', onclick: () => restore(items.map((i) => i.file)) }, icon('refresh'), h('span', { text: t('compat.restoreAll') }))));
    box.append(h('p', { class: 'muted small', text: t('compat.disabledHint') }));
    box.append(h('div', { class: 'mod-cols' }, items.map((i) => h('div', { class: 'mod-item cp-dis' },
      h('div', { class: 'txt' }, h('b', { text: i.name || i.file }), h('small', { text: `${t(`compat.reason.${String(i.reason).split('-')[0]}`) || ''} · ${fmtDate(i.at)}` })),
      h('button', { class: 'btn ghost small', text: t('compat.restore'), onclick: () => restore([i.file]) })))));
  }
  async function restore(files) {
    const r = await A.compat.restore({ profileId: profile().id, files });
    if (!r || !r.ok) return toast(apiErr(r && r.error), true);
    toast(t('compat.restored', { n: r.data.restored.length }));
    renderInstalled();
  }

  // ---- Browser: la mod da installare non va con una già presente ----
  function installChoice(c, title, retry) {
    if (c.mc) return openModal({ title: t('compat.inst.mcTitle', { name: title }), text: t('compat.inst.mcText', { range: c.mc.range, v: profile().version }), actions: [{ label: t('common.close') }] });
    const body = [];
    if (c.conflicts.length) body.push(h('div', { class: 'cp-items' }, c.conflicts.map((x) => h('div', { class: 'cp-item' }, h('b', { text: x.name }), h('small', { text: t('compat.inst.breaks', { name: title }) })))));
    if (c.rendererClash) body.push(h('p', { class: 'cp-note', text: t(c.renderer === 'vulkanmod' ? 'compat.inst.rendererToSodium' : 'compat.inst.rendererToVulkan') }));
    if (c.java) body.push(h('p', { class: 'cp-note', text: c.java.fix ? t('compat.inst.java', { range: c.java.range, have: c.java.have, v: c.java.fix }) : t('compat.inst.javaNo', { range: c.java.range }) }));
    const canJava = !c.java || c.java.fix;
    openModal({
      title: c.conflicts.length ? t('compat.inst.title', { name: title, list: c.conflicts.map((x) => x.name).join(', ') }) : t('compat.inst.titleOther', { name: title }),
      text: t('compat.inst.text'),
      body,
      actions: [
        { label: c.conflicts.length ? t('compat.inst.keepInstalled') : t('common.cancel') },
        ...(canJava ? [{ label: c.conflicts.length ? t('compat.inst.keepNew', { name: title }) : t('compat.inst.go'), cls: 'primary', run: () => retry({ resolve: 'replace', useJava: !!(c.java && c.java.fix) }) }] : [])
      ]
    });
  }
  return { open, renderDisabled, installChoice };
})();

// =====================================================================================
// 7) RENDERER (FPS Boost): Sodium (consigliato) o VulkanMod (sperimentale) — solo 1.21.11 / 26.4
// =====================================================================================
const Renderer = (() => {
  let info = null; let busy = false; let loadingFor = null;
  function card() {
    const pr = profile();
    const box = h('div', { class: 'rn-card' });
    if (!info || info.version !== pr.version) { box.append(h('div', { class: 'rn-loading' }, h('span', { class: 'spin' }), t('renderer.checking'))); load(pr); return box; }
    const cur = pr.renderer === 'vulkanmod' ? 'vulkanmod' : 'sodium';
    const vk = info.vulkan || {};
    const opt = (id, title, sub, notes, disabled, reason) => {
      const on = cur === id;
      const b = h('button', { type: 'button', class: 'rn-opt' + (on ? ' on' : '') + (disabled ? ' off' : ''), disabled: disabled || busy, role: 'radio', 'aria-checked': on ? 'true' : 'false' },
        h('i', { class: 'cp-radio' }),
        h('div', { class: 'rn-txt' }, h('b', {}, title), h('small', { text: sub }),
          notes.length ? h('div', { class: 'rn-notes' }, notes.map((n) => h('span', { class: 'rn-note' }, icon('alert'), n))) : null,
          disabled && reason ? h('div', { class: 'rn-reason', text: reason }) : null));
      if (!disabled && !on) b.onclick = () => choose(id);
      return b;
    };
    box.append(h('div', { class: 'rn-head' }, h('h3', { text: t('renderer.title') }), h('small', { class: 'muted', text: t('renderer.sub') })),
      h('div', { class: 'rn-opts', role: 'radiogroup' },
        opt('sodium', [t('renderer.sodium'), h('span', { class: 'tag latest', text: t('compat.recommended') })], t('renderer.sodiumSub'), [], false),
        opt('vulkanmod', [t('renderer.vulkan'), h('span', { class: 'tag pvp', text: t('renderer.experimental') })], t('renderer.vulkanSub'),
          [t('renderer.vkGpu'), t('renderer.vkIris')], !vk.available,
          vk.reason === 'no_build' ? t('renderer.vkNoBuild', { v: pr.version }) : vk.reason === 'offline' ? t('renderer.vkOffline') : '')));
    return box;
  }
  async function load(pr) {
    if (loadingFor === pr.version) return;
    loadingFor = pr.version;
    const r = await A.fpsBoost.renderers({ profileId: pr.id });
    loadingFor = null;
    info = r && r.ok ? r.data : { version: pr.version, vulkan: { available: false, reason: 'offline' } };
    if (currentView === 'mods' && modTab === 'fps') FpsBoost.draw();
  }
  async function choose(id) {
    if (busy) return; busy = true;
    const r = await A.fpsBoost.setRenderer({ profileId: profile().id, renderer: id });
    busy = false;
    if (!r || !r.ok) { toast(r && /^vulkan_/.test(r.error || '') ? t('renderer.vkNoBuild', { v: profile().version }) : apiErr(r && r.error), true); return; }
    settings = r.data.settings;
    const d = r.data;
    toast([t(id === 'vulkanmod' ? 'renderer.nowVulkan' : 'renderer.nowSodium'), d.moved.length ? t('renderer.moved', { n: d.moved.length }) : null, d.restored.length ? t('renderer.restored', { n: d.restored.length }) : null].filter(Boolean).join(' · '));
    if (currentView === 'mods') { FpsBoost.draw(); }
  }
  return { card };
})();
