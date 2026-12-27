# Couplecards for Android: specification

Couplecards is a native Android app for one couple on one phone. A card drawn from a pile, a decision, and a collection that fills up.

This document is the reference for how the app behaves: when the code and this document disagree, one of the two is a bug. Couplecards began in 2026 as a self-hosted web app; the draw rules come from it, and nothing else depends on it.

## Product rules

- **One device, no account.** The app opens straight on the Home screen. There is no sign-in, no user, no admin.
- **No network.** The manifest declares no `INTERNET` permission. No analytics, no crash reporter, no Google Play Services, no Firebase. Everything the app needs ships in the APK.
- **Free-software friendly.** Every dependency is open source and available on Maven Central or Google Maven, so the app can ship on F-Droid and IzzyOnDroid. Distribution order: GitHub Releases (also installable and updated through Obtainium) and IzzyOnDroid first, F-Droid next, Google Play later.
- **Five languages:** French (source of truth for wording), English (fallback), German, Italian, Spanish.
- **Content.** Rare (foil) cards are suggestive, never explicit: they play on innuendo, kisses and closeness, and name no sexual act and no nudity. The app is meant for adults, and the store listings say so.

## The deck

- Source: `app/src/main/assets/cards/cards.<locale>.json`, one file per locale, each `{ version, cards: [{ id, pile, foil, emoji, title, description }] }`. 158 cards today: `home` 80 (20 foil), `outdoor` 78 (8 foil).
- The deck is read-only in the app and edited by hand in those files. `DeckFilesTest` checks that the five languages hold the same cards, with every text and every image.
- A card's text resolves in the app's language, then English, then any available locale.
- Each card has an `emoji` slug naming a Fluent UI Emoji (Color) image in `app/src/main/assets/emoji/`. A card without one uses `house` (home) or `city` (outdoor). Android cannot render the gradients of the SVGs as vector drawables, so `scripts/add-emoji.sh` rasterizes them to WebP.

## Player state

Stored locally, survives restarts. It leaves the device in two cases only: an Android backup encrypted with the screen lock (Android 9 and later; an unencrypted backup leaves it out), and a direct transfer to a new phone.

- **Bans:** set of card ids, each with the time it was banned.
- **History:** newest first, capped at 500 entries. Entry: `{ id (UUID), cardId, action: "returned" | "banned", drawnAt }`.
- **Settings:** vibrations on/off (default on), sound effects on/off (default on), theme, color palette. The app icon is stored by Android itself, as the enabled launcher alias. Language uses the Android per-app language setting (`AppCompatDelegate.setApplicationLocales`), not a custom store.
- A card id present in state but gone from the deck (removed in an update) is kept in history and shown as "(card removed)".

## Draw rules

Pure Kotlin in `draw/Draw.kt`, covered by unit tests.

1. Pool = cards of the chosen pile that are not banned. Empty pool: no draw, show "No more cards in this pile", stay on Home.
2. Recent exclusion: drop the ids of the last N history entries of that pile (N = 3 for home, 5 for outdoor). If that empties the pool, use the unfiltered pool.
3. Weighted pick: a standard card weighs 1, a foil card 0.3.
4. After the reveal the player chooses:
   - **Return to the pile** (button or swipe right): history entry `returned`, back to Home, plain toast (no Undo: nothing changed worth undoing).
   - **Ban** (button or swipe left): ban the card, history entry `banned`, back to Home, toast with Undo (unbans and removes the entry).
   - **Draw another from the same pile**: history entry `returned` for the current card, then a new draw from the same pile.
5. Inactivity: after 30 minutes without interaction on a revealed card, go back to Home with a toast. The screen stays awake while a card is shown.

## Screens

Home is the root screen. A floating bar leads to Home, Collection, History and Settings; on a phone held sideways, a rail on the left edge takes its place and the screen titles slim down, so the content keeps the height. The screens have no back button of their own: the system Back gesture returns to Home. The Draw screen is full screen, without the bar.

- **Home.** Two piles, "Home" and "Outdoor", each showing `remaining / total` (remaining excludes banned). A pile with 1 or 2 cards left shows "Almost empty". A pile at 0 is disabled, with a notice explaining every card is banned and a "Restore cards" button that opens Collection on the Banned filter. Tapping a pile makes its tile grow into the Draw screen.
- **Draw.** The reveal choreography (see below), the card, then three actions: Ban, Draw another, Return to the pile. Swipe gestures with labels fading in as the card moves. Tilt follows the finger and the phone's orientation. Preview mode (opened from History or Collection) shows a discovered card without the reveal and with Ban or Restore instead of the draw actions.
- **History.** Entries grouped by Today, Yesterday, This week, This month, Older. Stats line: "N draws · M banned" (plural forms). Filters: All, Home, Outdoor, Returned, Banned. Tapping an entry opens the card preview.
- **Collection.** Grid of the whole deck. A card is discovered once it appears in history. Undiscovered tiles show "?". Counter "X / Y cards discovered" with a wavy progress bar, scoped to the active filter. Filters: All, Home, Outdoor, Rare, Banned, Undiscovered. Search over title and description of discovered cards only. Tapping a discovered tile makes it grow into the preview.
- **Settings.** Appearance: theme (Auto, Light, Dark), color palette, app icon, language (5 options, with flags). Sound and vibration: one switch each. Game: Tutorial (replays the guided tour), Reset my data (confirmation, erases history and bans). About: source code link, licenses. The version is the footer.
- **Tutorial.** A guided tour over Home, not a screen: the screen dims, a ring lights each part in turn (each pile, both piles, the navigation) and a bubble explains it. It opens once on the first launch and again from Settings.

## Look and motion

The look is the product. It is built on Material 3 Expressive: solid colors, large rounded type, `MaterialShapes` that turn and morph, and spring motion.

- **Theme.** Auto by default (follows the system), plus Light and Dark.
- **Palettes.** Couplecards (default), Sunset, Lagoon, Meadow, and Material You on Android 12 and later. Home takes the primary color of the palette and Outdoor the tertiary one, so the two hues must stay far apart. The built-in schemes are computed from three hues each in `ui/theme/Color.kt`. With Material You, the two pile containers come from the wallpaper palettes at the same tones.
- **App icon.** One icon per palette, each an `activity-alias` in the manifest. The new one is applied when the app goes to the background, because Android closes an app whose launcher entry gets disabled. The default alias is named `.MainActivity`, like the activity of earlier versions, so that existing home screen shortcuts keep working. Every icon has a monochrome layer for Android's themed icons.
- **Font.** Google Sans Flex (OFL), one variable file: fully rounded and wide for titles, plainer for text.
- **Cards.** Each card keeps one shape, chosen from its id, on every screen. Rare cards are iridescent: an AGSL shader on Android 13 and later, a gradient before that.
- **Reveal.** The card springs in (480 ms), shakes for 1150 ms while the shape on its back swells from a cookie into a burst, flips over with a bounce and throws confetti (hearts only for a rare card). The title and text follow line by line, then the buttons, and the card floats gently.
- Halve the confetti on phones with 4 cores or fewer.
- Reduced motion (system "Remove animations"): short fade and flip only, no confetti, no float, no turning shape.
- Vibrations are listed in `ui/feedback/Haptics.kt`. Phones with a precise motor (Android 11 and later) play short clicks and ticks; the others fall back to plain patterns (ms): pile tap 20, reveal [30, 40, 60], return 25, ban [20, 40, 20], redraw 15, swipe threshold 8.
- Sounds are synthesized in `ui/feedback/SoundSynth.kt`, not shipped as files: marimba notes and bubble pops, all in D major pentatonic. A pop as the card springs in, a run of notes that climbs while it shakes, a chord as it lands (longer and with bells for a rare card), two notes down for a ban, two up for a return, a swish for another draw. Unlike the rules of the game, they are the Android app's own.
- The reveal asks for the screen's highest refresh rate, since Android 15 and later hold animations to 60 Hz by default on some phones. The slow idle loops do not, to save battery.
- Animate with `graphicsLayer` transforms and alpha. Confetti is drawn on a `Canvas`, not as one composable each.
- A screen that opens from a pile or a tile grows out of it, and the Back swipe takes it back there under the finger. The tabs keep the same margins while another screen covers them, so nothing moves underneath.
- A baseline profile (`app/src/main/baseline-prof.txt`) lets Android compile the animated code at install time. `scripts/baseline-profile.sh` records it.

## Accessibility

- Every action reachable without gestures (buttons for ban, return, redraw).
- TalkBack announces the drawn card ("Card drawn: title. description").
- Touch targets at least 48 dp. Text scales with the system font size.
- Texts reach a contrast of 4.5:1 in every built-in palette, light and dark. `ContrastTest` checks it.
- "Remove animations" is followed as soon as it changes, without restarting the app.
- A message stays longer when the user asked Android for more time to read. One with an action stays until it is tapped or closed.
- The guided tour can be followed with a keyboard, which does not reach the screen behind it.

## Tech stack

- Kotlin, Jetpack Compose, Material 3 Expressive (material3 1.5).
- Navigation 3.
- State: one JSON document through DataStore with kotlinx.serialization.
- Per-app language: AppCompat (1.7 or later) `setApplicationLocales` with `autoStoreLocales`.
- minSdk 26, targetSdk 37. R8 enabled on release.
- Tests: JUnit for the draw rules, the state store, the view model and the sounds.

## Milestones

1. **Core.** Deck loading, state store, draw rules, settings, unit tests. No real UI yet.
2. **Screens.** All screens with plain styling, navigation, the five languages, accessibility.
3. **Look and reveal.** Theme, font, emoji art, the cards, the rare finish, the reveal, tilt and swipe, sounds, vibrations.
4. **Release.** App icon, signing, GitHub Actions build, README, CREDITS, privacy note, fastlane metadata for F-Droid and IzzyOnDroid, first GitHub release.

## Releases and updates

GitHub Releases are the primary channel, and they must work with [Obtainium](https://github.com/ImranR98/Obtainium), which installs and updates apps straight from a repository's releases.

- One GitHub Release per version, tagged `vX.Y.Z`, never marked as a pre-release, with exactly one universal APK attached, named `couplecards-X.Y.Z.apk`. No AAB or second APK in the assets, so Obtainium never has to ask which file to pick.
- `versionName` equals the tag without the `v`, and `versionCode` grows with every release (`X * 10000 + Y * 100 + Z`).
- Every release is signed with the same key. A new key would force every user to uninstall the app and lose their history and bans. The key stays off the repo and is backed up by the owner.
- Builds are reproducible (pinned toolchain, no build timestamps in the APK), so F-Droid can publish the developer-signed APK and an install from GitHub, Obtainium, IzzyOnDroid or F-Droid updates from any of the others.
- The README carries an "Add to Obtainium" link next to the release download.
