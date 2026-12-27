# Changelog

All notable changes to this project will be documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/), and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [Unreleased]

## [2.0.0] - 2026-12-27

### Added

- Settings offers five color palettes: Couplecards, Sunset, Lagoon, Meadow, and Material You, which follows the phone's wallpaper on Android 12 and later.
- The app icon can be changed in Settings to match a palette, Material You included. Android's themed icons are supported too.

### Changed

- The whole app has a new design built on Material 3 Expressive: solid colors, large rounded type, and shapes that turn and morph. It replaces the ornate look inherited from the web app.
- A pile grows into the draw screen, and a Collection tile into its card. Going back, by swipe or by button, plays the same movement in reverse. Every draw ends in confetti.
- Rare cards have an iridescent finish that moves with the phone.
- The texts of 27 rare cards are toned down in all five languages: suggestive, no longer explicit. History, bans and the Collection are kept.
- A floating bar replaces the bottom navigation, and the screens lose their back button: Android's Back gesture still returns to Home.
- The Language and License lists open in bottom sheets.
- Animations run more smoothly, above all in the first days after an install or an update, when Android has not optimized the app yet.
- New sounds, played on a soft marimba: notes climb while the card shakes, and a chord lands with the confetti. Rare cards get a longer one, with bells.
- Vibrations are short and crisp on phones with a precise motor.
- On Android 15 and later, the reveal uses the full refresh rate of a 90 or 120 Hz screen instead of 60 Hz.
- A swipe counts whatever its speed: letting go once the verdict shows is enough, and flicking the card back cancels it.

### Fixed

- A swiped card follows the finger closely instead of lagging behind it and trembling.
- A double tap on a pile or a card no longer opens it twice.
- The offer to undo a ban and the dialogs of Settings survive a rotation.
- The Collection stays scrollable above the keyboard during a search.
- With the largest system font, texts and buttons fit the draw screen, the piles, the guided tour and the navigation.
- TalkBack no longer reaches the screen behind the guided tour, and no longer says a card was drawn when it is only previewed.
- "Draw another" followed at once by Back, a swipe or a second tap no longer draws twice or records the card twice.
- Opening a card from the banned cards and coming back keeps the filter chosen meanwhile.
- The title of a banned card is easy to read in the Collection, and long titles shrink before they or their words get cut.
- Card titles and buttons no longer break a word in the middle on a narrow phone, and a very large font no longer pushes the text off the card.
- On a tablet, the piles sit side by side in landscape, and History and Settings keep a readable width.
- History moves its entries to Yesterday when the day changes, even if the app stayed open overnight.
- The logo faces the letters of the Couplecards name instead of hanging below them.
- TalkBack says how many cards a pile has left in full words, and reads the Collection count again when a filter changes it.
- Messages stay on screen longer when Android is set to give more time to read.
- The app follows "Remove animations" as soon as it is switched on, without a restart.
- The guided tour works with a keyboard.

### Security

- Android backup includes your bans, history and settings only when the phone encrypts it with your screen lock. Until now, they could reach your Google account without that protection. Android 8 cannot do it, so it no longer backs them up.
- On Android 13 and later, the list of recent apps no longer shows the card on screen. Screenshots still work.
- The Collection search asks the keyboard not to learn what you type.

## [1.2.1] - 2026-12-08

### Changed

- The Collection search ignores accents: "ete" finds "été".
- Home, the draw screen, History and the Collection do less work on each frame, which saves battery.

### Fixed

- With a larger system font, the Couplecards logo mark grows with its name.
- Banning or restoring a card from its preview plays the same sound as on the draw screen.
- Closing a card preview, or going back, takes its Undo message away with it.
- The floating emoji beside the piles no longer jump once an hour.
- The text of a drawn card appears line by line again, as on the web, instead of all at once.
- The sparkles of a rare card turn back as they fade, as on the web.
- "Draw another" on a pile down to its last card replays the reveal and brings the buttons back, instead of leaving none.
- A tap while a card slides back to the center no longer leaves it tilted.
- The draw buttons hide as soon as a swipe sends the card away.
- The chosen pile no longer jumps back into view while the draw screen fades in.
- TalkBack no longer reads the decorative cross of the Collection search clear button or the arrow of the Language row.

## [1.2.0] - 2026-12-08

### Added

- Settings can replay the guided tour, which still opens on the first launch.

### Changed

- The light theme now covers the cards, the piles, the draw screen and the card previews, which stayed dark until now.
- The automatic theme, which follows the system, is the default. It also applies to anyone who had picked Dark in 1.1.0, since the app cannot tell that choice from the old default: Dark can be picked again in Settings.
- Home replaces Rules in the navigation.
- The guided tour is friendlier and describes each pile in a full sentence. The French text says "pioche" for a pile everywhere.
- The launch screen follows the system theme.

### Fixed

- In the light theme, the pile shadows are no longer cut off and the pile cards no longer show square corners.
- The last step of the tour no longer shows a strip of the page above the highlighted navigation bar.
- In the light theme, undiscovered Collection cards are no longer near black.

## [1.1.0] - 2026-12-08

### Added

- A light theme, and an automatic one that follows the system, in Settings. Dark stays the default, and the draw screen stays dark in every theme.
- The Rules tab opens a short guided tour: the screen dims and each part of the app lights up in turn with a word of explanation. It also opens on the first launch.
- A toast can be swiped left or right to dismiss it.
- The language picker shows a flag next to each language, and the source code link the GitHub logo.

### Changed

- Returning a card to the pile no longer offers Undo, since nothing changed that needs undoing. Banning keeps it.
- The language, licenses and reset dialogs match the rest of the app instead of Android's plain grey ones.
- The app version moves to the bottom of Settings as plain text, since it was not a button.
- Held sideways, the phone gets the navigation bar on the left edge and slimmer screen headers, so the content keeps the height.
- The emojis floating beside the piles are bigger, vary more in size, and blur with distance.
- On a tall phone, the two piles share the free height evenly instead of sitting close together in the middle.

### Fixed

- The "Ban" and "Return to the pile" labels no longer bob up and down while a revealed card is held to one side.

## [1.0.0] - 2026-12-07

Initial release.
