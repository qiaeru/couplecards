#!/usr/bin/env bash
# Records app/src/main/baseline-prof.txt: the methods Android compiles ahead
# when the app is installed, so the first animations run without stutter.
# Run it after a big change to the screens or a Compose upgrade.
#
# Needs a running emulator with root (a "Google APIs" image, not "Google
# Play") of 1080x2400 at 420 dpi, in English. The app's data there is erased.
set -euo pipefail
cd "$(dirname "$0")/.."

package=com.qiaeru.couplecards
apk=app/build/outputs/apk/release/app-release.apk
output=app/src/main/baseline-prof.txt

case "$(adb get-serialno)" in
  emulator-*) ;;
  *) echo "Only runs on an emulator." >&2; exit 1 ;;
esac

# The previous profile must not feed the new one.
rm -f "$output"
./gradlew assembleRelease -Pcouplecards.profileCapture -q
adb root >/dev/null
adb wait-for-device
adb uninstall "$package" >/dev/null 2>&1 || true
adb install "$apk" >/dev/null

tap() { adb shell input tap "$1" "$2"; sleep "${3:-1.2}"; }
swipe() { adb shell input swipe "$@"; sleep 0.8; }
back() { adb shell input keyevent BACK; sleep 1.2; }
save() { adb shell "kill -USR1 \$(pidof $package)"; sleep 1.5; }

launch() {
  adb shell am force-stop "$package"
  adb shell am start -W -n "$package/.IconCouplecards" >/dev/null
  sleep 2
}

launch
back # Closes the guided tour.
launch
for _ in 1 2 3; do
  tap 540 700 4.5   # Home pile, reveal.
  tap 540 2220 4.5  # Draw another.
  swipe 540 1000 1000 1000 250
done
tap 540 1650 4.5    # Outdoor pile.
back
save
tap 530 2220        # Collection.
for _ in 1 2 3; do swipe 540 1800 540 500 200; done
for _ in 1 2 3; do swipe 540 600 540 2000 150; done
tap 660 2220        # History.
tap 500 820         # A card preview.
back
for _ in 1 2; do swipe 540 1800 540 500 200; done
tap 800 2220        # Settings.
for _ in 1 2; do swipe 540 1800 540 500 200; done
save

adb shell pm dump-profiles --dump-classes-and-methods "$package" >/dev/null
dump="$(adb shell "ls /data/misc/profman/$package*.txt" | tr -d '\r' | head -1)"
# The libraries bring their own rules, dumped as HSP. What is left ran in this
# app and nobody covers it: one rule per class keeps the file short, and
# survives small changes in the code.
adb shell cat "$dump" | tr -d '\r' \
  | sed -nE -e "s#^[HSP]*(L${package//.//}/[^;]*;)->.*#\\1#p" -e 's/^(HP|SP|H|S|P)(L[^;]*;)->.*/\2/p' \
  | LC_ALL=C sort -u | sed 's/.*/HSP&->**(**)**/' > "$output"
adb uninstall "$package" >/dev/null
echo "$output: $(wc -l < "$output") rules"
