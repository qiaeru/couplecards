# Couplecards

[![Latest release](https://img.shields.io/github/v/release/qiaeru/couplecards?label=release&color=C4124A)](https://github.com/qiaeru/couplecards/releases/latest)
[![Code: GPL-3.0-or-later](https://img.shields.io/badge/code-GPL--3.0--or--later-4A43FF)](./LICENSE)
[![Cards: CC BY-NC-ND 4.0](https://img.shields.io/badge/cards-CC_BY--NC--ND_4.0-4A43FF)](./LICENSING.md)

![Couplecards. The card decides. You deal with it. Three cards fanned out: Plant killer, Staring contest and a rare one.](./docs/assets/banner.png)

"What do you want to do tonight?" "I don't know, what do you want to do?" Couplecards is an Android app that settles the matter: pick a pile, draw a card, do what it says. It works on one phone or two, it's free, and it has no ads, no account and no internet connection.

- **158 cards in two piles.** "Home" is for when the kids are asleep, "Outdoor" is for proving you still own shoes.
- **Rare cards.** They're cheekier, they like to keep you waiting, and they shimmer when they finally show up.
- **A "?" button.** It explains the joke, for those who were too tired to get it.
- **One phone or two.** Sync over Bluetooth and share the same deck. No banning a card behind your partner's back.
- **Five palettes, light or dark.** On Android 12 and later, one of them takes its colors from your wallpaper.
- **Five languages.** English, French, German, Italian and Spanish.

> [!WARNING]
> The rare cards are suggestive, though never explicit. The app is meant for adults.

![The app in action: a card is drawn and revealed, explained in plain words and skipped, then a rare one is played, before the Collection and the sync between two phones](./docs/assets/demo.webp)

![Four screens: the Home and Outdoor piles, a rare card, a card explained in plain words, and the Collection](./docs/assets/screens.png)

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
2. Read it together. Do it now, later, or never. Nobody's checking.
3. Play it, or skip it to draw another one. You can also swipe the card: right to play it, left to skip it. Either way, it stays in the pile and can come back another day.
4. If a card isn't for you, ban it with the button in its corner.

If you missed the joke, the "?" button says in plain words what to do.

A banned card leaves the draws for good, until you restore it from the Collection. The Collection keeps every card you've drawn, with a counter of how many you've found, and the History lists each draw with what you decided. A short guided tour of the app opens on the first launch, and Settings can replay it.

## Sync two phones

With a phone each, you can both draw from the same deck: the cards you find, the history and the bans stay the same on both.

1. Pair the two phones in Android's Bluetooth settings.
2. In Couplecards, open Settings > Sync with your partner on both.
3. On one of them, choose the other phone. Accept the request on the other.

The phones then sync whenever the app is open on both and they are close to each other. Resetting your data on one erases it on the other too.

## Make it yours

The app follows your phone's language, and you can pick another one in Settings or in Android's per-app language settings.

Settings also has a light and a dark theme, five color palettes and a matching app icon for each. On Android 12 and later, the Material You palette and icon take their colors from your wallpaper.

![The home screen in five looks, fanned out: Lagoon in dark, Sunset, Couplecards in dark, Lagoon and Meadow](./docs/assets/palettes.png)

## Privacy

The app has no internet permission, so it can't send anything online: no account, no analytics, no ads, no crash reports. If you sync two phones, it asks for Bluetooth, and your cards go straight from one phone to the other.

Your bans, history and settings live in the app's private storage on the phone. If Android backup is turned on in your system settings, they join it only when your phone encrypts the backup with your screen lock, which takes Android 9 or later. A direct transfer to a new phone includes them too. On Android 13 and later, the list of recent apps doesn't show what's on screen. Uninstalling the app deletes them all; Settings > Reset my data deletes the bans and the history, and keeps your settings. The [privacy policy](./PRIVACY.md) says the same in full.

## Build from source

You need JDK 21 and the Android SDK with platform `android-37.2` and build tools 37.0.0. Then, from the repository root:

```sh
./gradlew assembleDebug
```

The APK lands in `app/build/outputs/apk/debug/`. [CONTRIBUTING.md](./CONTRIBUTING.md) covers the checks, the project layout and how to add a card, and [docs/releasing.md](./docs/releasing.md) covers signed releases.

## Contribute

To report a bug or suggest a card, [open an issue](https://github.com/qiaeru/couplecards/issues/new/choose). The app's version is under Settings > Licenses. For code and translations, start with [CONTRIBUTING.md](./CONTRIBUTING.md).

## Support

Couplecards is free, with no ads, no telemetry and nothing to buy. Keeping it going still costs money, starting with the fees to publish it on an app store. If you enjoy it, a donation on [Ko-fi](https://ko-fi.com/qiaeru) helps pay for its upkeep and for the improvements to come.

## Origin

Couplecards started in 2026 as a self-hosted web app, with accounts and an admin panel. The Android app took its place and carries on its cards and draw rules. The web app is no longer maintained.

## License

Copyright © 2026 Qiaeru. The code is free software under the [GNU General Public License, version 3 or later](./LICENSE): you can use, change and share it, and an app built on it must publish its source code under the same terms. The cards and the visuals are under [Creative Commons BY-NC-ND 4.0](./app/src/main/assets/licenses/Couplecards-Cards-CC-BY-NC-ND-4.0.txt): share them with credit, but don't sell or modify them. The Couplecards name and logo are reserved, so an app built on this code needs its own name, logo and cards.

[LICENSING.md](./LICENSING.md) has the details. The font, emoji and libraries the app ships are listed with their licenses in [CREDITS.md](./CREDITS.md).
