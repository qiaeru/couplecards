// SPDX-License-Identifier: MIT
// Applies the saved theme before the first paint, so a light theme never
// flashes dark. A classic script in <head>: a module would run too late.
// Same key and default as getTheme in js/ui/shell.js.
(() => {
  let theme = 'dark';
  try {
    const stored = localStorage.getItem('couplecards.theme');
    if (stored === 'light' || stored === 'system') theme = stored;
  } catch {}
  document.documentElement.dataset.theme = theme;
})();
