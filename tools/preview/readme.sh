#!/bin/bash
#
# Makes every picture in the README again, from the game as it is now: docs/readme/.
#
#   ./galaxytrucker.sh build && tools/preview/readme.sh
#
# Needs ffmpeg, ImageMagick and libwebp. It takes a minute, and opens no window.

set -euo pipefail
cd "$(dirname "${BASH_SOURCE[0]}")/../.."

WORK=target/readme
OUT=docs/readme
rm -rf "${WORK}"
mkdir -p "${WORK}/photo" "${WORK}/film" "${WORK}/still" "${OUT}"

game() { java -Duser.language=en -Duser.country=US -cp target/libs/Client.jar "$@" > /dev/null 2>&1; }

# Two at a time: each of these is a whole game running.
game tools/preview/Film.java "${WORK}/film" cantiere & P=$!
game tools/preview/Film.java "${WORK}/film" cannoni; wait "${P}"
game tools/preview/Film.java "${WORK}/film" macigno & P=$!
game tools/preview/Preview.java "${WORK}/photo" cardsGame
game -Djava.awt.headless=true -Dlang=en -Dsize=30 tools/preview/TuiPreview.java "${WORK}/photo" flight; wait "${P}"
mv "${WORK}/photo/flight-120x40.png" "${WORK}/photo/terminal.png"
game tools/preview/Showcase.java "${WORK}/photo" "${WORK}/still"

for still in "${WORK}"/still/*.png; do
    cwebp -quiet -q 86 -m 6 "${still}" -o "${OUT}/$(basename "${still}" .png).webp"
done

# moving NAME WIDTH HEIGHT QUALITY FILTER FILM...: twelve pictures a second, with the corners taken off.
moving() {
    local name="$1" wide="$2" high="$3" quality="$4" cut="$5" frames="${WORK}/$1" inputs=()
    shift 5
    mkdir -p "${frames}"
    for film in "$@"; do inputs+=(-i "${WORK}/film/${film}.mp4"); done
    magick -size "${wide}x${high}" xc:black -fill white -draw "roundrectangle 0,0 $((wide - 1)),$((high - 1)) $((wide / 64)),$((wide / 64))" "${frames}.png"
    ffmpeg -y -loglevel error "${inputs[@]}" -loop 1 -i "${frames}.png" -filter_complex \
        "${cut},fps=12,scale=${wide}:${high}:flags=lanczos[film];[$#:v]format=gray[edge];[film][edge]alphamerge=shortest=1[out]" \
        -map "[out]" "${frames}/%04d.png"
    img2webp -loop 0 -lossy -q "${quality}" -m 4 -d 83 "${frames}"/*.png -o "${OUT}/${name}.webp" > /dev/null
}
moving build 1050 590 66 "[0:v]trim=0.2,setpts=PTS-STARTPTS" cantiere & P=$!
moving fly 1000 560 46 "[0:v]trim=0.9:3.6,setpts=PTS-STARTPTS[a];[1:v]trim=0.2:4.3,setpts=PTS-STARTPTS[b];[a][b]concat=n=2:v=1" cannoni macigno
wait "${P}"
ls -lh "${OUT}"
