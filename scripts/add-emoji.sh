#!/usr/bin/env bash
# Adds one Fluent UI Emoji to the card art, as app/src/main/assets/emoji/<slug>.webp.
# Android vector drawables cannot render the gradients of the SVGs.
#
#   scripts/add-emoji.sh "Bottle with popping cork"
#   scripts/add-emoji.sh "Cityscape at dusk" city   # with a slug of its own
#
# The name is the one of its folder in the assets of the fluentui-emoji
# repository. Needs curl and ImageMagick built with librsvg.
set -euo pipefail

name="${1:?"usage: $0 NAME [SLUG]"}"
lower="${name,,}"
slug="${2:-${lower// /-}}"
file="${lower//[ -]/_}"
folder="${name// /%20}"
base="https://raw.githubusercontent.com/microsoft/fluentui-emoji/1ffb34c752ecf5d402f04cfb4b392c77f57c54bc/assets/$folder"
output="$(cd "$(dirname "$0")/.." && pwd)/app/src/main/assets/emoji/$slug.webp"

svg="$(mktemp --suffix=.svg)"
trap 'rm -f "$svg"' EXIT
# The emoji with skin tones keep their neutral version one folder deeper.
curl -fsSL "$base/Color/${file}_color.svg" -o "$svg" 2>/dev/null ||
  curl -fsSL "$base/Default/Color/${file}_color_default.svg" -o "$svg"
magick -background none -density 1200 "$svg" -resize 256x256 \
  -define webp:alpha-quality=100 -quality 90 "$output"
echo "Added $slug"
