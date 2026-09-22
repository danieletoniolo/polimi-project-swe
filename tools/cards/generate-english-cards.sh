#!/bin/bash
#
# Redraws the forty card images with English titles.
#
# The artwork is Italian only in the title plaque at the top; everything else on a card is
# iconography. That plaque is identical and pixel-aligned across all forty, so a clean one can be
# recovered from the cards themselves: the per-pixel maximum over the set erases the dark lettering
# almost everywhere, and a horizontal blur removes what survives in the middle without touching the
# vertical gradient. The English title is then drawn back on.
#
# Reads  src/main/resources/image/card/it/{0..39}.jpg
# Writes src/main/resources/image/card/en/{0..39}.jpg
#
# The card backs carry no text and are shared, so they are not touched.
#
# Requires ImageMagick 7 (`magick`) and python3.

set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
ROOT="$(cd "${SCRIPT_DIR}/../.." && pwd)"
CARDS="${ROOT}/src/main/resources/image/card"
SRC="${CARDS}/it"
OUT="${CARDS}/en"
JSON="${ROOT}/src/main/resources/json/Cards.json"
FONT="${SCRIPT_DIR}/Anton-Regular.ttf"
WORK="$(mktemp -d)"
trap 'rm -rf "${WORK}"' EXIT

# Measured off the originals, not guessed:
#   the plaque interior, clear of the rivets at x=19 and x=309
PATCH_GEOM="268x31+32+20"
#   the cap height of the Italian lettering, identical on every card
CAP=18
#   the ink colour at the core of the glyphs
INK="#2A2A2D"
#   the top of the capitals
TEXT_Y=28
#   what the longest Italian title, STAZIONE ABBANDONATA, occupies
MAXW=252
#   text is rendered large and scaled down, because no whole point size lands on 18px
BIG=120

command -v magick >/dev/null || { echo "ImageMagick 7 (magick) is required." >&2; exit 1; }
[ -f "${FONT}" ] || { echo "Missing ${FONT}" >&2; exit 1; }
[ -d "${SRC}" ] || { echo "Missing ${SRC}" >&2; exit 1; }

mkdir -p "${OUT}"

echo "Recovering a clean plaque from the ${SRC##*/} set..."
magick "${SRC}"/{0..39}.jpg -crop 331x72+0+0 +repage -evaluate-sequence max "${WORK}/plaque_max.png"
magick "${WORK}/plaque_max.png" -crop "${PATCH_GEOM}" +repage \
    -morphology Convolve Blur:0x7,0 "${WORK}/patch.png"

BIGCAP="$(magick -background white -fill black -font "${FONT}" -pointsize "${BIG}" label:"H" -trim -format "%h" info:)"
SCALE="$(python3 -c "print(f'{${CAP}/${BIGCAP}*100:.4f}')")"

# The title comes from the card's own type in Cards.json, so the deck and the artwork cannot
# drift apart. These are the game's official English names.
python3 - "${JSON}" > "${WORK}/titles.txt" <<'PY'
import json, sys
NAMES = {
    "Slavers": "SLAVERS", "Smugglers": "SMUGGLERS", "Pirates": "PIRATES",
    "StarDust": "STARDUST", "OpenSpace": "OPEN SPACE", "MeteorSwarm": "METEOR SWARM",
    "Planets": "PLANETS", "CombatZone": "COMBAT ZONE", "AbandonedShip": "ABANDONED SHIP",
    "AbandonedStation": "ABANDONED STATION", "Epidemic": "EPIDEMIC",
}
for card in json.load(open(sys.argv[1])):
    t = card["type"]
    if t not in NAMES:
        sys.exit(f"No English title known for card type {t!r}")
    print(card["ID"], NAMES[t], sep="\t")
PY

count=0
while IFS=$'\t' read -r id title; do
    [ -f "${SRC}/${id}.jpg" ] || { echo "Missing ${SRC}/${id}.jpg" >&2; exit 1; }
    magick -background none -fill "${INK}" -font "${FONT}" -pointsize "${BIG}" -kerning 8 \
        label:"${title}" -trim +repage \
        -filter Lanczos -resize "${SCALE}%" +repage "${WORK}/text.png"
    w="$(magick identify -format "%w" "${WORK}/text.png")"
    if [ "${w}" -gt "${MAXW}" ]; then
        magick "${WORK}/text.png" -filter Lanczos -resize "${MAXW}x" +repage "${WORK}/text.png"
    fi
    magick "${SRC}/${id}.jpg" \
        "${WORK}/patch.png" -geometry "+32+20" -composite \
        "${WORK}/text.png" -gravity North -geometry "+0+${TEXT_Y}" -composite \
        -quality 95 "${OUT}/${id}.jpg"
    count=$((count + 1))
done < "${WORK}/titles.txt"

echo "Wrote ${count} cards to ${OUT}"
