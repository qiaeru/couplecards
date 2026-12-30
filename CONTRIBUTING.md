# Contributing

Bug reports and pull requests are welcome. For anything bigger than a fix, open an issue first so we can agree on the change before you spend time on it.

## Ground rules

These keep the app installable from F-Droid and IzzyOnDroid, and they aren't negotiable:

- No `INTERNET` permission, and no other permission beyond vibration and Bluetooth without a discussion first.
- No Google Play Services, Firebase, analytics, ads or crash reporter, and no dependency that isn't open source and published on Maven Central or Google Maven.
- Every card, font and image ships inside the APK.

The design is built on Material 3 Expressive, and the shapes, the colors and the reveal matter as much as any feature. Take colors from `MaterialTheme.colorScheme` or `pileColors()` so that every palette works, and check a screen in light, in dark and with the Material You palette when you touch it.

[docs/spec.md](./docs/spec.md) describes every product rule. Update it along with the code when you change how the game behaves.

## Setup

You need:

- JDK 21. Gradle picks it up from `JAVA_HOME` or from `org.gradle.java.home` in `~/.gradle/gradle.properties`.
- The Android SDK with platform `android-37.2` and build tools 37.0.0, located by `ANDROID_HOME` or by `sdk.dir` in a `local.properties` file at the repository root.
- An emulator or a phone on Android 8.0 or later to try the app.

Then `./gradlew installDebug` builds the debug app and installs it on the connected device.

## Checks

Run this before opening a pull request. CI runs the same tasks plus a release build:

```sh
./gradlew testDebugUnitTest lintDebug assembleDebug
```

## Project layout

The code lives under `app/src/main/kotlin/com/qiaeru/couplecards/`:

- `deck/` loads the cards from `assets/cards/` and resolves their text in the app's language.
- `draw/` picks the next card from a pile.
- `state/` stores bans, history and settings with DataStore.
- `sync/` keeps two phones alike over Bluetooth.
- `ui/` holds the screens, one package per screen, plus `card/` (the card faces), `common/` (shared components), `theme/` (palettes, type and shapes), `feedback/` (sounds, vibration, reduced motion) and `navigation/`.

Unit tests mirror that layout in `app/src/test/`.

## The deck

The cards live in `app/src/main/assets/cards/`, one JSON file per language. A card has the same `id`, `pile`, `foil`, `emoji` and position in all five files; only its `title`, `description` and `explanation` change. The `explanation` is what the "?" button shows: what to do and how it ends, in one to three plain sentences and at most 180 characters. Never reuse or rename the `id` of a published card, since bans and history refer to it.

A card's `emoji` names an image in `app/src/main/assets/emoji/`. To add one, give its name in [Fluent UI Emoji](https://github.com/microsoft/fluentui-emoji/tree/main/assets) to:

```sh
scripts/add-emoji.sh "Bottle with popping cork"
```

The script needs `curl` and ImageMagick built with librsvg. When a card stops using an image, delete the file. `DeckFilesTest` fails if a language misses a card or a text, or if an image is missing or unused.

## Translations

Interface strings live in `app/src/main/res/values*/strings.xml`: English in `values/`, the others in `values-fr/`, `values-de/`, `values-it/` and `values-es/`. French is the reference wording, and every string must exist in all five files. The store listings in `fastlane/metadata/android/` follow the same five languages; [docs/store-listing.md](./docs/store-listing.md) describes them.

## License

The code is under the [GNU General Public License, version 3 or later](./LICENSE), and so is the code you contribute.

The cards and the visuals are under Creative Commons BY-NC-ND 4.0 (see [LICENSING.md](./LICENSING.md)). When you contribute or suggest a card, a translation of one or an image, you confirm that it is your own work, and you let Qiaeru publish, adapt and relicense it as part of Couplecards, for free and for good.

## Commits

Commit messages follow [Conventional Commits](https://www.conventionalcommits.org/) (`feat:`, `fix:`, `docs:` and so on), in English, with one concern per commit. Changes that users will notice get a line under `[Unreleased]` in [CHANGELOG.md](./CHANGELOG.md).
