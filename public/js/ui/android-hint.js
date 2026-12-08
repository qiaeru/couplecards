// SPDX-License-Identifier: MIT
// In a browser on Android, mention once that a native app exists. It is a
// separate offline app for one phone: the copy says so, since this account
// and its history do not follow there.

import { t } from '../core/i18n.js';
import { toast } from './shell.js';

const SEEN_KEY = 'couplecards.androidHintSeen';
const RELEASES_URL = 'https://github.com/qiaeru/couplecards-android/releases/latest';
const DELAY_MS = 1200;

export function maybeSuggestAndroidApp() {
  if (!/Android/i.test(navigator.userAgent)) return;
  // Installed as a web app: the person already chose how to run it.
  if (matchMedia('(display-mode: standalone)').matches) return;
  try {
    if (localStorage.getItem(SEEN_KEY) === '1') return;
  } catch {
    return;
  }
  setTimeout(() => {
    // Only on a quiet Home: not over another screen or another toast.
    const route = location.hash.replace(/^#/, '').split('?')[0] || '/home';
    if (route !== '/home' || document.querySelector('.tutorial')) return;
    if (!document.getElementById('toast')?.hidden) return;
    try {
      localStorage.setItem(SEEN_KEY, '1');
    } catch {}
    toast(t('home.androidApp'), {
      action: {
        label: t('home.androidApp.action'),
        onClick: () => window.open(RELEASES_URL, '_blank', 'noopener'),
      },
    });
  }, DELAY_MS);
}
