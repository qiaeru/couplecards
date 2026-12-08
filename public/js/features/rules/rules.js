// SPDX-License-Identifier: MIT
// The Rules screen became the guided tour over Home. The route stays
// registered so an old #/rules bookmark still resolves: it bounces to Home
// and starts the tour there.

let pendingStart = null;

export function mount() {
  location.replace(location.pathname + location.search + '#/home');
  // The router dispatches route:mounted for rules itself right after this
  // mount() returns, so the listener waits for the Home render instead.
  pendingStart = (event) => {
    if (event.detail.route !== 'home') return;
    document.removeEventListener('route:mounted', pendingStart);
    pendingStart = null;
    import('../../ui/tutorial.js').then(({ startTutorial }) => startTutorial());
  };
  document.addEventListener('route:mounted', pendingStart);
}

// Not removed here: the bounce to Home unmounts this screen before Home
// mounts, and the listener removes itself on that very event.
export function unmount() {}
