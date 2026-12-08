// SPDX-License-Identifier: MIT
// Parallax of emojis behind the auth card, and in the side margins of the app.
// Single depth value per icon drives size/blur/opacity together.

import { createEmojiImg } from './emoji.js';

const SLUGS = [
  'red-heart',
  'growing-heart',
  'sparkling-heart',
  'two-hearts',
  'heart-arrow',
  'heart-ribbon',
  'kiss-mark',
  'couple-with-heart',
  'love-letter',
  'bottle-with-popping-cork',
  'cocktail-glass',
  'popcorn',
  'shortcake',
  'guitar',
  'musical-notes',
  'soccer-ball',
  'hiking-boot',
  'crystal-ball',
  'game-die',
];

let mounted = false;
let sidesMounted = false;

function createIcon(
  slug,
  left,
  top,
  {
    maxSize,
    minSize,
    nearOpacity,
    farOpacity,
    centered = false,
    depth: givenDepth,
    curve = 1,
    maxBlur = 3.5,
  },
) {
  const item = document.createElement('span');
  item.className = 'floating-icon';

  const depth = givenDepth ?? Math.random();
  const size = Math.round(minSize + Math.pow(1 - depth, curve) * (maxSize - minSize));
  const blur = (depth * maxBlur).toFixed(2);
  const baseOpacity = (nearOpacity - depth * (nearOpacity - farOpacity)).toFixed(2);
  const duration = 14 + depth * 20;
  const delay = -Math.random() * duration;
  const drift = (Math.random() * 40 - 20).toFixed(1);
  const rotate = (Math.random() * 30 - 15).toFixed(1);

  item.style.left = `${left}%`;
  item.style.top = `${top}%`;
  // Centered icons sit on their point, so a narrow band can bound them.
  if (centered) {
    const half = `calc(${-size / 2}px * var(--icon-scale, 1))`;
    item.style.margin = `${half} 0 0 ${half}`;
  }
  item.style.animationDuration = `${duration.toFixed(1)}s`;
  item.style.animationDelay = `${delay.toFixed(1)}s`;
  item.style.setProperty('--drift', `${drift}px`);
  item.style.setProperty('--rotate', `${rotate}deg`);
  item.style.setProperty('--blur', `${blur}px`);
  item.style.setProperty('--base-opacity', baseOpacity);
  item.style.zIndex = String(Math.round((1 - depth) * 10));

  const img = createEmojiImg(slug);
  // --icon-scale lets the stylesheet shrink the side icons on smaller screens.
  img.style.width = `calc(${size}px * var(--icon-scale, 1))`;
  img.style.height = img.style.width;
  item.appendChild(img);
  return item;
}

function repelFromPointer(items) {
  const reduce = window.matchMedia?.('(prefers-reduced-motion: reduce)').matches;
  if (reduce) return;

  const REPEL_RADIUS = 180;
  const REPEL_MAX = 32;
  let rafId = 0;
  let mx = -9999;
  let my = -9999;

  const apply = () => {
    rafId = 0;
    // Read all rects first, then write styles: interleaving the two forces a
    // layout recalculation per item on every frame.
    const rects = items.map((el) => el.getBoundingClientRect());
    items.forEach((el, i) => {
      const r = rects[i];
      const cx = r.left + r.width / 2;
      const cy = r.top + r.height / 2;
      const dx = cx - mx;
      const dy = cy - my;
      const dist = Math.hypot(dx, dy);
      if (dist < REPEL_RADIUS && dist > 0.1) {
        const force = (1 - dist / REPEL_RADIUS) * REPEL_MAX;
        el.style.setProperty('--repel-x', `${((dx / dist) * force).toFixed(1)}px`);
        el.style.setProperty('--repel-y', `${((dy / dist) * force).toFixed(1)}px`);
        el.style.setProperty('--repel-opacity', '0.55');
      } else {
        el.style.setProperty('--repel-x', '0px');
        el.style.setProperty('--repel-y', '0px');
        el.style.setProperty('--repel-opacity', '');
      }
    });
  };

  window.addEventListener('mousemove', (e) => {
    mx = e.clientX;
    my = e.clientY;
    if (!rafId) rafId = requestAnimationFrame(apply);
  });
}

// Best-candidate sampling: each point is, out of a few random candidates, the
// one farthest from the points already placed. Plain random positions clumped
// and fell into rows; this spreads them evenly without looking like a grid,
// and any prefix of the result is spread too.
function spreadPoints(count, sample, gap, tries = 24) {
  const points = [];
  for (let i = 0; i < count; i++) {
    let best = null;
    let bestGap = -1;
    for (let k = 0; k < tries; k++) {
      const candidate = sample(i);
      const g = points.length ? Math.min(...points.map((p) => gap(candidate, p))) : Math.random();
      if (g > bestGap) {
        best = candidate;
        bestGap = g;
      }
    }
    points.push(best);
  }
  return points;
}

export function mountFloatingBackground(count = 18) {
  if (mounted) return;
  mounted = true;

  const wrap = document.createElement('div');
  wrap.className = 'floating-bg';
  wrap.setAttribute('aria-hidden', 'true');

  const sample = () => {
    // Anywhere but the band where the wordmark sits. An icon hangs from its
    // top-left corner, so the far edges stay free or it ends up cut off.
    let x;
    let y;
    do {
      x = Math.random() * 94;
      y = Math.random() * 90;
    } while (y < 22 && x > 12 && x < 88);
    return { x, y };
  };
  const pixels = (a, b) =>
    Math.hypot(((a.x - b.x) / 100) * innerWidth, ((a.y - b.y) / 100) * innerHeight);
  const points = spreadPoints(count, sample, pixels);

  const items = [];
  for (let i = 0; i < count; i++) {
    const item = createIcon(SLUGS[i % SLUGS.length], points[i].x, points[i].y, {
      maxSize: 120,
      minSize: 50,
      nearOpacity: 0.38,
      farOpacity: 0.12,
    });
    wrap.appendChild(item);
    items.push(item);
  }

  document.body.insertBefore(wrap, document.body.firstChild);
  repelFromPointer(items);
}

// The app keeps its screens in a narrow column, so on a tablet or a computer
// the margins on each side stay empty. Fills them with a quieter version of the
// auth background, kept out of the column so it never sits behind text. The
// stylesheet decides where it shows (.floating-sides): every screen when the
// margins are wide enough, the strips beside the piles of home on a phone.
export function mountSideBackground(perSide = 6) {
  if (sidesMounted) return;
  sidesMounted = true;

  const wrap = document.createElement('div');
  wrap.className = 'floating-bg floating-sides';
  wrap.setAttribute('aria-hidden', 'true');

  // Shuffled so the two sides don't show the same icons in the same order.
  const slugs = [...SLUGS].sort(() => Math.random() - 0.5);
  // Both sides are placed together, alternating, so an icon also keeps away
  // from the height of the icons across the column: matching heights on the
  // two sides read as rows. Same widths as .floating-band in style.css.
  const bandWidth = Math.max(60, innerWidth / 2 - (innerWidth < 540 ? 105 : 304));
  const sample = (i) => ({
    side: i % 2 ? 'right' : 'left',
    x: 25 + Math.random() * 50,
    y: 8 + Math.random() * 80,
  });
  const gap = (a, b) => {
    const dy = (Math.abs(a.y - b.y) / 100) * innerHeight;
    if (a.side !== b.side) return dy + 120;
    return Math.hypot(((a.x - b.x) / 100) * bandWidth, dy);
  };
  const points = spreadPoints(perSide * 2, sample, gap);

  // Depths spread on purpose instead of random: every screen keeps some near
  // (large, sharp) icons and some far (small, blurred) ones.
  const depthCount = perSide * 2;
  const depths = Array.from({ length: depthCount }, (_, i) => (i + Math.random()) / depthCount);
  depths.sort(() => Math.random() - 0.5);

  const items = [];
  for (const side of ['left', 'right']) {
    const band = document.createElement('div');
    band.className = `floating-band floating-band-${side}`;
    for (const { x: left, y: top } of points.filter((pt) => pt.side === side)) {
      const item = createIcon(slugs[items.length % slugs.length], left, top, {
        maxSize: 208,
        minSize: 68,
        nearOpacity: 0.24,
        farOpacity: 0.08,
        centered: true,
        depth: depths[items.length],
        curve: 1.6,
        maxBlur: 12,
      });
      band.appendChild(item);
      items.push(item);
    }
    wrap.appendChild(band);
  }

  document.body.insertBefore(wrap, document.body.firstChild);
  repelFromPointer(items);
}
