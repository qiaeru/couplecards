# Releasing

This page is for the maintainer. It covers the signing key, the one-time GitHub setup, cutting a release, and the store listings.

## The signing key

Every release is signed with one key, created on 2026-12-07:

- Keystore: `~/.config/couplecards-android/couplecards-release.jks` (PKCS12, alias `couplecards`, RSA 4096, valid until 2126).
- Passwords: in `keystore.properties` at the repository root, which Git ignores. The store and key passwords are the same.
- Certificate SHA-256: `D9:82:71:2F:72:56:73:86:59:0D:D2:05:CC:F1:CD:B2:E6:12:9F:05:22:12:A3:8E:09:EE:FE:D7:AF:74:F2:42`.

If the key is lost, no update can ever install over the existing app again: every user would have to uninstall Couplecards, losing their history and bans, and reinstall it. Keep a copy of the keystore file and its password in a password manager, and never commit either.

With `keystore.properties` in place, `./gradlew assembleRelease` gives a signed APK in `app/build/outputs/apk/release/app-release.apk`. Without it, the release build comes out unsigned.

## One-time GitHub setup

The release workflow signs the APK with two repository secrets. Create them under Settings > Secrets and variables > Actions:

- `KEYSTORE_BASE64`: the keystore file encoded in base64, from `base64 -w0 ~/.config/couplecards-android/couplecards-release.jks`.
- `KEYSTORE_PASSWORD`: the password from `keystore.properties`.

The workflow also checks the APK's certificate against the SHA-256 written in `.github/workflows/release.yml`, so a release signed with any other key fails before it's published.

## Cutting a release

1. If the screens or the animations changed since the last release, record the baseline profile again (see below).
2. Set the new version in `gradle.properties` (`couplecards.version=X.Y.Z`). The build derives `versionName` (`X.Y.Z`) and `versionCode` (`X * 10000 + Y * 100 + Z`) from it.
3. In `CHANGELOG.md`, rename `[Unreleased]` to `[X.Y.Z] - YYYY-MM-DD` and open a new empty `[Unreleased]` above it. At the bottom of the file, point the `[Unreleased]` link at the new tag and add a comparison link for the new version.
4. Add the store changelogs: `fastlane/metadata/android/<locale>/changelogs/<versionCode>.txt`, at most 500 characters, in each of the five languages.
5. Commit, tag `vX.Y.Z`, and push the commit and the tag.

The tag starts `.github/workflows/release.yml`. It refuses a tag that doesn't match `couplecards.version`, runs the unit tests, builds and signs the APK, checks the certificate, and publishes a GitHub Release named "Couplecards X.Y.Z" with `couplecards-X.Y.Z.apk` attached and the CHANGELOG section as notes.

Obtainium and IzzyOnDroid read that Release, so keep it to this one APK, never mark it as a pre-release, and never move or reuse a tag.

## The baseline profile

`app/src/main/baseline-prof.txt` lists the code that Android compiles when the app is installed. Without it, the first animations after an install stutter. An outdated profile breaks nothing, it only helps less.

To record it again, start an English emulator of 1080 by 2400 pixels at 420 dpi, with a Google APIs image (a Google Play one doesn't allow the root access it needs), and run:

```sh
scripts/baseline-profile.sh
```

The script uninstalls Couplecards from that emulator, installs a release build, plays through the screens and writes the file. Commit the result.

## Reproducible builds

Building the same commit twice gives byte-identical APKs: the release build leaves out the commit hash (`vcsInfo`) and the encrypted dependency block (`dependenciesInfo`), and Gradle, AGP and every dependency are pinned. To check a published release, build its tag with the keystore in place and compare checksums:

```sh
git checkout vX.Y.Z
./gradlew clean assembleRelease --no-build-cache
sha256sum app/build/outputs/apk/release/app-release.apk couplecards-X.Y.Z.apk
```

Because of this, F-Droid can publish the APK signed with this key instead of signing with its own, and an install from any source updates from any other.

## Store listings

The store texts and images live in `fastlane/metadata/android/`, one folder per locale (`en-US`, `fr-FR`, `de-DE`, `it-IT`, `es-ES`). Both F-Droid and IzzyOnDroid read that layout from the repository.

- `title.txt`, `short_description.txt` (80 characters at most) and `full_description.txt`.
- `images/icon.png` (512 by 512), `images/featureGraphic.png` (1024 by 500) and `images/phoneScreenshots/`, in `en-US` only; the other languages fall back to it.
- `changelogs/<versionCode>.txt`, one per release.

The descriptions say that the rare cards are cheekier and that the app is meant for adults. Declare the same in each store's content rating.

IzzyOnDroid takes apps that publish APKs on GitHub. Ask for inclusion by opening an issue on its [data repository](https://gitlab.com/IzzyOnDroid/repo), with the link to this repository and a mention of the rare cards. After that, new Releases are picked up on their own.

F-Droid builds the app itself from a recipe in [fdroiddata](https://gitlab.com/fdroid/fdroiddata). The recipe points to this repository, builds each tag, and lists the certificate above under `AllowedAPKSigningKeys` so F-Droid ships the developer-signed APK once its own build matches it.

### Google Play

Google Play takes an app bundle, built without the Ko-fi link because its payments policy forbids links to other ways to pay:

```sh
./gradlew bundleRelease -Pcouplecards.play
```

The file is `app/build/outputs/bundle/release/app-release.aab`. Upload it in Play Console and never attach it to a GitHub Release, which must hold one APK. Before the first open test or production release, give Play App Signing a copy of the key above instead of letting Google create one, so that an install from Play and one from GitHub update each other.
