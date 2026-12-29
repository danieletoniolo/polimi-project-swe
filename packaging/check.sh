#!/bin/bash
#
# Tries what `./galaxytrucker.sh dist` has made the way a player would: from the installer, and not
# from the build. The app image once hung on an invisible prompt when it was double-clicked, and the
# only way anybody could have found out was by double-clicking it.
#
#   packaging/check.sh            the launchers, and the terminal interface
#   packaging/check.sh --window   the window as well: it opens one
#
# On a server ($CI) the installer really installs. On your own machine nothing is installed: the
# disk image is opened where it is, and elsewhere the archive is unpacked under target/.

set -euo pipefail
cd "$(dirname "${BASH_SOURCE[0]}")/.."

WORK=target/check
rm -rf "${WORK}"
mkdir -p "${WORK}"
fail() { echo "FAILED: $*" >&2; exit 1; }
# Asked to close, it has to close: what comes next takes the disk image from under it.
close() {
    kill "$1" 2>/dev/null || true
    for _ in $(seq 20); do
        kill -0 "$1" 2>/dev/null || return 0
        sleep 0.5
    done
    kill -9 "$1" 2>/dev/null || true
    fail "it does not close when asked to"
}

case "$(uname -s)" in
    Darwin)
        VOLUME="$(pwd)/${WORK}/volume"
        hdiutil attach -quiet -nobrowse -readonly -mountpoint "${VOLUME}" target/dist/*.dmg
        trap 'hdiutil detach -quiet "${VOLUME}" || hdiutil detach -quiet -force "${VOLUME}"' EXIT
        APP="${VOLUME}/Galaxy Trucker.app"
        # A broken signature is not a warning on a Mac: the game would be "damaged" and never open.
        codesign --verify --deep --strict "${APP}" || fail "the signature is broken"
        BIN="${APP}/Contents/MacOS"
        JARS="${APP}/Contents/app"
        ;;
    MINGW*|MSYS*|CYGWIN*)
        if [ -n "${CI:-}" ]; then
            # The shell would take /i for a path of its own.
            MSYS2_ARG_CONV_EXCL='*' powershell -NoProfile -Command \
                "exit (Start-Process msiexec -Wait -PassThru -ArgumentList '/i $(cygpath -w target/dist/*.msi) /qn').ExitCode" \
                || fail "the installer gave up"
            APP="$(find "$(cygpath -u "${LOCALAPPDATA}")" -maxdepth 4 -name "Galaxy Trucker.exe" -print -quit 2>/dev/null || true)"
            [ -n "${APP}" ] || fail "nothing was installed in ${LOCALAPPDATA}"
            APP="$(dirname "${APP}")"
        else
            "$(cygpath -u "${SYSTEMROOT}")/System32/tar.exe" -xf target/dist/*.zip -C "${WORK}"
            APP="${WORK}/Galaxy Trucker"
        fi
        BIN="${APP}"
        JARS="${APP}/app"
        ;;
    *)
        if [ -n "${CI:-}" ]; then
            sudo apt-get update -qq
            sudo apt-get install -y -qq "./$(echo target/dist/*.deb)" xvfb
            APP=/opt/galaxy-trucker
        else
            tar -xzf target/dist/*.tar.gz -C "${WORK}"
            APP="${WORK}/Galaxy Trucker"
        fi
        BIN="${APP}/bin"
        JARS="${APP}/lib/app"
        ;;
esac

EXE=""
[ -f "${BIN}/Galaxy Trucker.exe" ] && EXE=.exe
for launcher in "Galaxy Trucker" galaxytrucker-tui; do
    [ -x "${BIN}/${launcher}${EXE}" ] || fail "no ${launcher} in $(ls "${BIN}")"
done
[ "$(ls "${JARS}"/*.jar | wc -l)" -eq 1 ] || fail "more than one jar: $(ls "${JARS}")"
[ -f "${JARS}/LICENSE" ] || fail "the licence is not in it"
echo "Both launchers are there, with one jar and the licence."

# With nobody at the keyboard it asks its first question and leaves. The words are the game's own:
# written here as well, they stayed behind when it changed them.
QUESTION="$(sed -n 's/^connect\.heading = //p' src/main/resources/i18n/messages.properties | tr -d '\r')"
[ -n "${QUESTION}" ] || fail "the first question is not in the dictionary"
"${BIN}/galaxytrucker-tui${EXE}" --lang=en < /dev/null > "${WORK}/terminal.txt" 2>&1 &
TERMINAL=$!
for _ in $(seq 60); do
    grep -aqF "${QUESTION}" "${WORK}/terminal.txt" && break
    kill -0 "${TERMINAL}" 2>/dev/null || break
    sleep 0.5
done
close "${TERMINAL}"
grep -aqF "${QUESTION}" "${WORK}/terminal.txt" \
    || { head -30 "${WORK}/terminal.txt"; fail "the terminal interface did not come up"; }
# jline loads a native library; without permission Java warns on every start, and a later Java will
# refuse outright.
! grep -aq "restricted method" "${WORK}/terminal.txt" || fail "the launcher has no native access"
echo "The terminal interface comes up."

[ "${1:-}" = "--window" ] || exit 0

SCREEN=()
[ "$(uname -s)" = Linux ] && [ -z "${DISPLAY:-}" ] && SCREEN=(xvfb-run -a)
${SCREEN[@]+"${SCREEN[@]}"} "${BIN}/Galaxy Trucker${EXE}" --lang=en > "${WORK}/window.txt" 2>&1 &
WINDOW=$!
sleep 15
# What it had to say while it was open: closed from outside, it can still be drawing when the screen
# goes, and complains.
cp "${WORK}/window.txt" "${WORK}/open.txt"
kill -0 "${WINDOW}" 2>/dev/null || { head -40 "${WORK}/open.txt"; fail "the window closed by itself"; }
close "${WINDOW}"
# What the game only warns about it can do without, and so it is for the system's libraries: a server
# has nothing to play the music on, and nobody to read the screen aloud to.
WARNINGS='WARNING\]|-WARNING \*\*'
grep -aE "${WARNINGS}" "${WORK}/open.txt" || true
grep -avE "${WARNINGS}" "${WORK}/open.txt" > "${WORK}/faults.txt" || true
! grep -aqE "Exception|Error" "${WORK}/faults.txt" || { head -40 "${WORK}/open.txt"; fail "the window opened with an error"; }
echo "The window opens and stays open."

# The scripts that run when it comes and when it goes are ours: see packaging/linux.
if [ "$(uname -s)" = Linux ] && [ -n "${CI:-}" ]; then
    sudo apt-get remove -y -qq galaxy-trucker || fail "it does not go away"
    [ ! -e "${APP}" ] || fail "it left something in ${APP}"
    echo "It goes away as it came."
fi
