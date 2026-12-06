-- SPDX-License-Identifier: MIT
-- Record when each user last used the app. A session slides for 30 days, so a
-- player can use the app daily for months without signing in again: the last
-- sign-in alone made such an account look idle to the inactive-account sweep.
-- Set at sign-in and when the session renews (at most once a day). NULL until
-- then; the sweep falls back to last_login_at, then created_at.

ALTER TABLE users ADD COLUMN last_seen_at TEXT;
