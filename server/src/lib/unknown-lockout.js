// SPDX-License-Identifier: MIT
// Lockout for usernames that do not exist. A real account locks after repeated
// failures from one address and answers 423; if an unknown username kept
// answering 401, the lock itself would reveal which accounts exist. Unknown
// names therefore lock the same way, tracked in memory: there is no user row
// to hang a login_failures entry on, and a restart forgetting them is harmless.

// Bounds memory if many addresses probe many names. The login rate limit
// (5 per minute and per address) keeps real traffic far below it.
const MAX_ENTRIES = 10_000;
const IDLE_MS = 24 * 60 * 60 * 1000;

const entries = new Map();

const keyOf = (username, ip) => `${ip}\n${username}`;

// The unlock time of an active lock, or null. An expired lock is dropped, so
// the address gets a full window of attempts again, as for a real account.
export function unknownLockedUntil(username, ip) {
  const entry = entries.get(keyOf(username, ip));
  if (!entry?.lockedUntil) return null;
  if (entry.lockedUntil > Date.now()) return new Date(entry.lockedUntil);
  entries.delete(keyOf(username, ip));
  return null;
}

export function recordUnknownFailure(username, ip, { threshold, lockoutMs }) {
  const now = Date.now();
  for (const [key, entry] of entries) {
    // Map order is insertion order and every update re-inserts its entry,
    // so the oldest entries come first and the sweep stops at the first fresh one.
    if (entries.size < MAX_ENTRIES && now - entry.updatedAt < IDLE_MS) break;
    if (!entry.lockedUntil || entry.lockedUntil < now || entries.size >= MAX_ENTRIES) {
      entries.delete(key);
    }
  }
  const key = keyOf(username, ip);
  const count = (entries.get(key)?.count ?? 0) + 1;
  entries.delete(key);
  entries.set(key, {
    count,
    updatedAt: now,
    // Whole seconds, like the SQL timestamps of real accounts.
    lockedUntil: count >= threshold ? Math.floor((now + lockoutMs) / 1000) * 1000 : null,
  });
}

export function clearUnknownFailures() {
  entries.clear();
}
