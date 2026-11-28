#!/usr/bin/env bash
set -euo pipefail

FONT_DIR=app/src/main/res/font
LIC_DIR=third_party/fonts
mkdir -p "$FONT_DIR" "$LIC_DIR"

echo "=== Download JetBrains Mono fonts ==="
curl -fL --retry 3 -o "$FONT_DIR/jetbrains_mono_regular.ttf" \
  "https://github.com/JetBrains/JetBrainsMono/raw/master/fonts/ttf/JetBrainsMono-Regular.ttf"
curl -fL --retry 3 -o "$FONT_DIR/jetbrains_mono_medium.ttf" \
  "https://github.com/JetBrains/JetBrainsMono/raw/master/fonts/ttf/JetBrainsMono-Medium.ttf"

echo "=== Download Manrope fonts from multiple sources ==="
# Try fontsource with different version/structure
curl -fL --retry 2 -o "$FONT_DIR/manrope_regular.ttf" \
  "https://cdn.jsdelivr.net/fontsource/fonts/manrope@latest/latin-400-normal.ttf" || \
curl -fL --retry 2 -o "$FONT_DIR/manrope_regular.ttf" \
  "https://fonts.bunny.net/manrope/files/manrope-latin-400-normal.ttf" || \
curl -fL --retry 2 -o "$FONT_DIR/manrope_regular.ttf" \
  "https://cdn.jsdelivr.net/npm/@fontsource/manrope@4.5.14/files/manrope-latin-400-normal.ttf"

curl -fL --retry 2 -o "$FONT_DIR/manrope_medium.ttf" \
  "https://cdn.jsdelivr.net/fontsource/fonts/manrope@latest/latin-500-normal.ttf" || \
curl -fL --retry 2 -o "$FONT_DIR/manrope_medium.ttf" \
  "https://fonts.bunny.net/manrope/files/manrope-latin-500-normal.ttf" || \
curl -fL --retry 2 -o "$FONT_DIR/manrope_medium.ttf" \
  "https://cdn.jsdelivr.net/npm/@fontsource/manrope@4.5.14/files/manrope-latin-500-normal.ttf"

curl -fL --retry 2 -o "$FONT_DIR/manrope_semibold.ttf" \
  "https://cdn.jsdelivr.net/fontsource/fonts/manrope@latest/latin-600-normal.ttf" || \
curl -fL --retry 2 -o "$FONT_DIR/manrope_semibold.ttf" \
  "https://fonts.bunny.net/manrope/files/manrope-latin-600-normal.ttf" || \
curl -fL --retry 2 -o "$FONT_DIR/manrope_semibold.ttf" \
  "https://cdn.jsdelivr.net/npm/@fontsource/manrope@4.5.14/files/manrope-latin-600-normal.ttf"

echo "=== Download licenses ==="
curl -fL --retry 3 -o "$LIC_DIR/JetBrainsMono-OFL.txt" \
  "https://github.com/JetBrains/JetBrainsMono/raw/master/OFL.txt"
curl -fL --retry 3 -o "$LIC_DIR/Manrope-OFL.txt" \
  "https://github.com/google/fonts/raw/main/ofl/manrope/OFL.txt" || \
curl -fL --retry 3 -o "$LIC_DIR/Manrope-OFL.txt" \
  "https://cdn.jsdelivr.net/npm/@fontsource/manrope@4.5.14/LICENSE"

echo "UNDUH FONT: SELESAI"
