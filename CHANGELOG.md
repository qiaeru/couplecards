# Changelog

All notable changes to this project will be documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/2.0.0/), and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [Unreleased]

## [1.3.0] - 2026-12-30

### Changed

- The messages after a card you play, the empty screens and the notices now joke like the cards do.
- Settings says where the sync stands: looking for your partner's phone, no longer paired, or Bluetooth off.
- In the Collection, the Banned and Undiscovered filters each have their own message when there is nothing to show, and the counter no longer reads "0 / 0".
- Notices stay on screen long enough to be read.
- Seventy card texts read more naturally, among them German, Spanish and Italian expressions that meant something else.
- The cards and the visuals are now under Creative Commons BY-NC-ND 4.0, and the Couplecards name and logo are reserved. The code stays under the GPL, and versions up to 1.2.0 keep their license.

### Fixed

- A card you have drawn is still there when you come back, even if Android closed the app in the meantime.
- Searching the Collection for "oeufs" finds "Œufs", and curly apostrophes no longer hide a card.
- Home no longer flashes behind the celebration of a card you play.

## [1.2.0] - 2026-12-30

### Added

- Every card has a small "?" button that says in plain words what to do, for when the joke gets in the way.

### Changed

- The card leans against the movement of the phone, as if you were looking at it through a window, instead of following it.

### Removed

- The Ko-fi link in Settings, so that the app is the same on every store. The README still has it.

### Fixed

- In the History, a restored card leaves the Banned filter and its count. The draw itself stays listed, marked as restored.
- The "Play" badge stands out from the card during a swipe, in every palette.

## [1.1.0] - 2026-12-30

### Added

- Sync with your partner's phone over Bluetooth, from Settings: the cards you find, the history and the bans stay the same on both. The phones talk directly to each other while the app is open on both, with no account and no internet.
- Playing, skipping and banning a card each have their own animation, sound and vibration, with a small celebration for a card you play.

### Changed

- A drawn card now has two choices: play it (swipe right) or skip it for another one (swipe left). A swipe no longer bans a card: that is a button in its corner.
- The History shows which cards you played and which you skipped. Cards returned to the pile before this version count as skipped.

### Fixed

- Cards stay in the Collection after 500 draws. The oldest ones went back to "?", and a banned card among them could no longer be restored.
- The card tilts the right way when the phone is held sideways, and no longer jumps when it is held upright.
- History dates are in English, like the rest of the app, on a phone set to a language the app doesn't speak.
- On Google Play, the app comes with all five languages, whatever the language of the phone.
- On Android 12 and later, the app opens in the theme chosen in Settings, without a flash of the other one.
- Two German cards and a Spanish title say what the card asks for.

## [1.0.0] - 2026-12-27

First release of Couplecards for Android. It replaces the self-hosted web app of the same name.

### Added

- A deck of 158 activity cards in two piles, "Home" and "Outdoor", 28 of them rare.
- Return a drawn card to its pile, ban it, or draw another, with buttons or a swipe.
- A Collection of the cards found so far, with search and filters, and a History of every draw.
- Five color palettes with matching app icons, Material You included, in light and dark themes.
- French, English, German, Italian, and Spanish.
- Sounds and vibrations, which can be turned off in Settings.
- A guided tour on the first launch.
- No account, no ads, no tracking, and no internet permission. Android backup includes your data only when it is encrypted.

[Unreleased]: https://github.com/qiaeru/couplecards/compare/v1.3.0...HEAD
[1.3.0]: https://github.com/qiaeru/couplecards/compare/v1.2.0...v1.3.0
[1.2.0]: https://github.com/qiaeru/couplecards/compare/v1.1.0...v1.2.0
[1.1.0]: https://github.com/qiaeru/couplecards/compare/v1.0.0...v1.1.0
[1.0.0]: https://github.com/qiaeru/couplecards/releases/tag/v1.0.0
