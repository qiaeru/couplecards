// SPDX-License-Identifier: MIT
// Applies the saved theme before the first paint, so a light theme never
// flashes dark. A classic script in <head>: a module would run too late.
// Same key and default as getTheme in js/ui/shell.js.
(() => {
  let theme = 'system';
  try {
    const stored = localStorage.getItem('couplecards.theme');
    if (stored === 'light' || stored === 'dark') theme = stored;
  } catch {}
  const root = document.documentElement;
  root.dataset.theme = theme;

  // The browser bar takes the page color: the meta tag ships dark, the light
  // theme repaints it, and so does a theme change in Settings or the system.
  const light = matchMedia('(prefers-color-scheme: light)');
  const paint = () => {
    const meta = document.querySelector('meta[name="theme-color"]');
    if (!meta) return;
    const current = root.dataset.theme;
    meta.content =
      current === 'light' || (current === 'system' && light.matches) ? '#fff4f7' : '#16121d';
  };
  document.addEventListener('DOMContentLoaded', paint, { once: true });
  light.addEventListener('change', paint);
  new MutationObserver(paint).observe(root, { attributes: true, attributeFilter: ['data-theme'] });
})();
