// Sistema i18n: t('chiave', {param}) + aggiornamento istantaneo di tutta l'interfaccia
(function () {
  const dict = window.astral.translations;
  let lang = 'en';
  const listeners = [];

  function t(key, params = {}) {
    const s = (dict[lang] && dict[lang][key]) ?? (dict.en && dict.en[key]) ?? key;
    return s.replace(/\{(\w+)\}/g, (_, k) => (params[k] ?? ''));
  }

  function apply(root = document) {
    root.querySelectorAll('[data-i18n]').forEach((el) => { el.textContent = t(el.dataset.i18n); });
    root.querySelectorAll('[data-i18n-placeholder]').forEach((el) => { el.placeholder = t(el.dataset.i18nPlaceholder); });
    document.documentElement.lang = lang;
  }

  function setLanguage(next) {
    lang = dict[next] ? next : 'en';
    apply();
    listeners.forEach((fn) => fn(lang));
  }

  window.i18n = {
    t, apply, setLanguage,
    get lang() { return lang; },
    available: Object.keys(dict),
    onChange: (fn) => listeners.push(fn)
  };
})();
