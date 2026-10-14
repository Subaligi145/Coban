#!/usr/bin/env bash
# Masaüstündeki Coban_gorseller klasöründeki sahne videolarını/afişlerini uygulamaya kopyalar.
# Kullanım:  bash tools/import_scenes.sh [kaynak_klasör]
# Dosya adları ui/scene/CobanScene.kt içindeki fileName değerleriyle aynı olmalı.
set -euo pipefail

SCENES=(giris odak tamamlandi kurt agil sofra liderlik zihin)
MAX_BYTES=$((4 * 1024 * 1024))

src="${1:-}"
if [[ -z "$src" ]]; then
  for candidate in "$HOME/Desktop/Coban_gorseller" "$HOME/OneDrive/Desktop/Coban_gorseller" "$HOME/OneDrive/Masaüstü/Coban_gorseller"; do
    [[ -d "$candidate" ]] && src="$candidate" && break
  done
fi
if [[ -z "$src" || ! -d "$src" ]]; then
  echo "Coban_gorseller klasörü bulunamadı. Yolu argüman olarak ver: bash tools/import_scenes.sh <klasör>" >&2
  exit 1
fi

dest="$(cd "$(dirname "$0")/.." && pwd)/app/src/main/assets/scenes"
mkdir -p "$dest"
echo "Kaynak: $src"
echo "Hedef:  $dest"
echo

missing=()
for scene in "${SCENES[@]}"; do
  found=0
  for ext in mp4 webp jpg png; do
    # Büyük/küçük harf farkını önemseme (Kurt.MP4 da kabul).
    file="$(find "$src" -maxdepth 1 -type f -iname "$scene.$ext" | head -n 1)"
    [[ -z "$file" ]] && continue
    found=1
    cp "$file" "$dest/$scene.$ext"
    size=$(stat -c %s "$file")
    note=""
    if [[ "$ext" == "mp4" && $size -gt $MAX_BYTES ]]; then
      note="  ⚠ $((size / 1024 / 1024)) MB, büyük; 720x1280 ve kısa tutmayı dene"
    fi
    echo "✓ $scene.$ext ($((size / 1024)) KB)$note"
  done
  [[ $found -eq 0 ]] && missing+=("$scene")
done

unknown="$(find "$src" -maxdepth 1 -type f | while read -r f; do
  base="$(basename "$f")"; name="${base%.*}"; name="${name,,}"
  [[ " ${SCENES[*]} " == *" $name "* ]] || echo "  $base"
done)"

echo
if [[ ${#missing[@]} -gt 0 ]]; then
  echo "Eksik sahneler (degrade ile gösterilecek): ${missing[*]}"
fi
if [[ -n "$unknown" ]]; then
  echo "Tanınmayan dosyalar (adlarını kontrol et):"
  echo "$unknown"
fi
