# Couplecards

[![License: GPL-3.0-or-later](https://img.shields.io/badge/license-GPL--3.0--or--later-blue.svg)](./LICENSE)
[![Release](https://img.shields.io/github/v/release/qiaeru/couplecards)](https://github.com/qiaeru/couplecards/releases/latest)

Couplecards is a deck of activity cards for couples who want to break the routine. Pick a pile, draw a card, and do what it says, or put it back. It's an Android app for couples, on one phone or two, free, with no ads, no account and no internet connection.

The deck has two piles. "Home" holds things to do at home, "Outdoor" things to do outside. Some cards are rare: they're spicier, come up less often, and shimmer when they're revealed.

> [!WARNING]
> The rare cards are suggestive, though never explicit. The app is meant for adults.

| Home | Draw | Collection |
| :--: | :--: | :--: |
| <img src="./docs/assets/home.png" width="260" alt="The home screen with the Home and Outdoor piles"> | <img src="./docs/assets/reveal.webp" width="260" alt="The Outdoor pile growing to fill the screen, then a card shaking, flipping over and revealing its activity in a burst of confetti"> | <img src="./docs/assets/collection.png" width="260" alt="The Collection showing discovered cards as small colored tiles, one rare and one banned"> |
| *Two piles, one tap* | *The reveal* | *Every card found so far* |

## Install

Couplecards runs on Android 8.0 and later.

Download `couplecards-X.Y.Z.apk` from the [latest release](https://github.com/qiaeru/couplecards/releases/latest) and open it on your phone. Android asks once for permission to install apps from your browser or file manager.

To get each new version as soon as it's published, [add Couplecards to Obtainium](https://apps.obtainium.imranr.dev/redirect?r=obtainium://add/https://github.com/qiaeru/couplecards) instead. Listings on IzzyOnDroid and F-Droid are planned.

Every release is signed with the same key, so an update installs over the previous version and keeps your history and bans. The certificate's SHA-256 fingerprint is:

```text
D9:82:71:2F:72:56:73:86:59:0D:D2:05:CC:F1:CD:B2:E6:12:9F:05:22:12:A3:8E:09:EE:FE:D7:AF:74:F2:42
```

[AppVerifier](https://github.com/soupslurpr/AppVerifier) can check a downloaded APK against it.

## How to play

1. Tap the Home or Outdoor pile. A card springs out, shakes and flips over.
2. Read it together. Do it now, later, or never.
3. Play it, or skip it to draw another one. You can also swipe the card: right to play it, left to skip it. Either way, it stays in the pile and can come back another day.
4. If a card isn't for you, ban it with the button in its corner.

If a card leaves you puzzled, its "?" button says in plain words what to do.

A banned card leaves the draws for good, until you restore it from the Collection. The Collection keeps every card you've drawn, with a counter of how many you've found, and the History lists each draw with what you decided. A short guided tour of the app opens on the first launch, and Settings can replay it.

Couplecards speaks French, English, German, Italian and Spanish. It follows your phone's language, and you can pick another one in Settings or in Android's per-app language settings.

Settings also has a light and a dark theme, five color palettes and a matching app icon for each. On Android 12 and later, the Material You palette and icon take their colors from your wallpaper.

<img src="./docs/assets/palettes.png" width="700" alt="The home screen in the Sunset, Lagoon and Meadow palettes, then in the dark theme">

## Sync two phones

With a phone each, you can both draw from the same deck: the cards you find, the history and the bans stay the same on both.

1. Pair the two phones in Android's Bluetooth settings.
2. In Couplecards, open Settings > Sync with your partner on both.
3. On one of them, choose the other phone. Accept the request on the other.

The phones then sync whenever the app is open on both and they are close to each other. Resetting your data on one erases it on the other too.

## Privacy

The app has no internet permission, so it can't send anything online: no account, no analytics, no ads, no crash reports. If you sync two phones, it asks for Bluetooth, and your cards go straight from one phone to the other.

Your bans, history and settings live in the app's private storage on the phone. If Android backup is turned on in your system settings, they join it only when your phone encrypts the backup with your screen lock, which takes Android 9 or later. A direct transfer to a new phone includes them too. On Android 13 and later, the list of recent apps doesn't show what's on screen. Uninstalling the app deletes them all; Settings > Reset my data deletes the bans and the history, and keeps your settings. The [privacy policy](./PRIVACY.md) says the same in full.

## Build from source

You need JDK 21 and the Android SDK with platform `android-37.2` and build tools 37.0.0. Then, from the repository root:

```sh
./gradlew assembleDebug
```

The APK lands in `app/build/outputs/apk/debug/`. [CONTRIBUTING.md](./CONTRIBUTING.md) covers the checks, the project layout and how to add a card, and [docs/releasing.md](./docs/releasing.md) covers signed releases.

## Report a problem

To report a bug or suggest a card, [open an issue](https://github.com/qiaeru/couplecards/issues/new/choose). The app's version is under Settings > Licenses.

## Support

Couplecards is free, with no ads, no telemetry and nothing to buy. Keeping it going still costs money, starting with the fees to publish it on an app store. If you enjoy it, a donation on [Ko-fi](https://ko-fi.com/qiaeru) helps pay for its upkeep and for the improvements to come.

## Origin

Couplecards started in 2026 as a self-hosted web app, with accounts and an admin panel. The Android app took its place and carries on its cards and draw rules. The web app is no longer maintained.

## License

Copyright © 2026 Qiaeru. Couplecards is free software under the GNU General Public License, version 3 or any later version; see [LICENSE](./LICENSE). You can use, change and share it, and an app built on it must stay free software, with its source code available. The font, emoji and libraries the app ships are listed with their licenses in [CREDITS.md](./CREDITS.md).
