#!/usr/bin/env bash
set -u
FONT_DIR=app/src/main/res/font
ok=1
for f in manrope_regular manrope_medium manrope_semibold jetbrains_mono_regular jetbrains_mono_medium; do
  p="$FONT_DIR/$f.ttf"
  if [ ! -s "$p" ]; then echo "$f: HILANG/KOSONG"; ok=0; continue; fi
  size=$(wc -c < "$p" | tr -d ' \r\n')
  magic=$(head -c 4 "$p" | od -An -tx1 | tr -d ' \r\n')
  fv=$(head -c 1024 "$p" | grep -ac 'fvar' || true)
  status=OK
  [ "$size" -gt 40960 ]       || status="TERLALU KECIL"
  [ "$magic" = "00010000" ]   || status="MAGIC SALAH"
  [ "${fv:-0}" -eq 0 ]        || status="VARIABLE (fvar)"
  echo "$f: ${size} byte | magic=$magic | fvar=${fv:-0} | $status"
  [ "$status" = "OK" ] || ok=0
done
ls -lh "$FONT_DIR" third_party/fonts
if [ "$ok" = 1 ]; then echo "VERIFIKASI FONT: OK"; else echo "VERIFIKASI FONT: GAGAL"; exit 1; fi
