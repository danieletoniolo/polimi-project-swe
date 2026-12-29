#!/bin/bash
#
# Runner for the local toolchain. Everything it needs lives inside this directory; run ./setup.sh
# once after cloning to populate it.

set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"

# Prefer the toolchain setup.sh vendored into tools/; fall back to whatever is on PATH. The
# fallback is what lets CI run these exact commands after actions/setup-java, instead of
# maintaining a second way to build that can drift from this one.
case "$(uname -s)" in
    Darwin) LOCAL_JDK="${SCRIPT_DIR}/tools/jdk/Contents/Home" ;;
    *)      LOCAL_JDK="${SCRIPT_DIR}/tools/jdk" ;;
esac

if [ -x "${LOCAL_JDK}/bin/java" ]; then
    export JAVA_HOME="${LOCAL_JDK}"
    export PATH="${JAVA_HOME}/bin:${PATH}"
elif ! command -v java >/dev/null 2>&1; then
    echo "No JDK found: run ./setup.sh, or install one and put java on PATH." >&2
    exit 1
fi

if [ -x "${SCRIPT_DIR}/tools/maven/bin/mvn" ]; then
    export PATH="${SCRIPT_DIR}/tools/maven/bin:${PATH}"
elif ! command -v mvn >/dev/null 2>&1; then
    echo "No Maven found: run ./setup.sh, or install one and put mvn on PATH." >&2
    exit 1
fi

cd "${SCRIPT_DIR}"

CLIENT_JAR="${SCRIPT_DIR}/target/libs/Client.jar"
SERVER_JAR="${SCRIPT_DIR}/target/libs/Server.jar"

# Rebuilds when a jar is missing *or* older than anything it was built from. Checking only for
# existence meant that after editing a file and running the tests — which compile classes but do
# not repackage — `server` and `client` silently kept running the previous build.
ensure_jars() {
    if [ ! -f "${CLIENT_JAR}" ] || [ ! -f "${SERVER_JAR}" ] \
        || [ -n "$(find "${SCRIPT_DIR}/src" "${SCRIPT_DIR}/pom.xml" -newer "${CLIENT_JAR}" -print -quit 2>/dev/null)" ]; then
        echo "Building..."
        mvn -q -DskipTests package
    fi
}

# jpackage on Windows is a Windows program: it wants C:/..., and the shell there says /c/...
native() {
    if command -v cygpath >/dev/null 2>&1; then cygpath -m "$1"; else echo "$1"; fi
}

case "$(uname -s)" in
    Darwin)               PLATFORM=macos ;;
    MINGW*|MSYS*|CYGWIN*) PLATFORM=windows ;;
    *)                    PLATFORM=linux ;;
esac

VENDOR="Galaxy Trucker - Wreck on Delivery"
DESCRIPTION="Build a ship out of scrap and see how much of it arrives"
IMAGES="${SCRIPT_DIR}/target/jpackage"

# A jar wrapped with a trimmed runtime, for the machine this runs on: jpackage makes no other kind,
# which is why this lives here and not in the POM. The build stays the same everywhere and only
# this step is platform-shaped.
#   app_image Client|Server NAME VERSION
app_image() {
    local jar="$1" name="$2" version="$3" stage="${SCRIPT_DIR}/target/jpackage-input/$1" icon extra=()
    # Each platform reads its own kind of icon; all three are made from the game's own by
    # tools/icons/Icons.java. Without one, the installed game wore Java's mascot.
    case "${PLATFORM}" in
        macos)
            icon=icon.icns
            extra=(--mac-package-identifier "it.polimi.ingsw.galaxytrucker.$(echo "${jar}" | tr '[:upper:]' '[:lower:]')"
                   --mac-app-category games) ;;
        windows) icon=icon.ico ;;
        *)       icon=icon.png ;;
    esac
    # The client gets a second launcher for the terminal interface. It is what the installable
    # command line launcher calls, and it is the reason the terminal interface is reachable at all
    # now that the app opens a window by default.
    if [ "${jar}" = "Client" ]; then
        # The launchers start the jar by class path, so its manifest's native access permission does
        # not reach them: it has to be said here, for both.
        extra+=(--add-launcher "galaxytrucker-tui=$(native "${SCRIPT_DIR}/packaging/tui.properties")"
                --java-options --enable-native-access=ALL-UNNAMED)
    fi
    # One jar per image. --input takes a whole directory, so pointing it at target/libs put both jars
    # in both images: 30 MB of the other half of the game, never loaded.
    rm -rf "${stage}" "${IMAGES:?}/${name}" "${IMAGES:?}/${name}.app"
    mkdir -p "${stage}" "${IMAGES}"
    cp "${SCRIPT_DIR}/target/libs/${jar}.jar" "${SCRIPT_DIR}/LICENSE" "${stage}/"
    echo "Packaging ${name}..."
    jpackage \
        --input "$(native "${stage}")" \
        --main-jar "${jar}.jar" \
        --main-class "it.polimi.ingsw.${jar}" \
        --type app-image \
        --name "${name}" \
        --app-version "${version}" \
        --vendor "${VENDOR}" \
        --description "${DESCRIPTION}" \
        --dest "$(native "${IMAGES}")" \
        --java-options -Xmx512m \
        --icon "$(native "${SCRIPT_DIR}/packaging/${icon}")" \
        "${extra[@]}"
}

# What the POM says, without its -SNAPSHOT, unless a release says otherwise.
version_or() {
    local version="${1:-$(sed -n 's:^    <version>\(.*\)</version>:\1:p' "${SCRIPT_DIR}/pom.xml" | head -1)}"
    version="${version#v}"
    echo "${version%-SNAPSHOT}"
}

# The same version as an installer can say it: numbers, and not from zero.
numbers() {
    local numbers="${1%%-*}"
    if ! [[ "${numbers}" =~ ^[1-9][0-9]*(\.[0-9]+){0,2}$ ]]; then
        echo "An installer cannot be version '$1': it takes one to three numbers, the first from 1 up." >&2
        return 1
    fi
    echo "${numbers}"
}

COMMAND="${1:-}"
[ $# -gt 0 ] && shift

case "${COMMAND}" in
    build)
        mvn clean package -DskipTests "$@"
        ;;
    test)
        mvn test "$@"
        ;;
    server)
        ensure_jars
        java -jar "${SERVER_JAR}" "$@"
        ;;
    client)
        ensure_jars
        java -jar "${CLIENT_JAR}" "$@"
        ;;
    package)
        ensure_jars
        VERSION="$(version_or "")"
        app_image Client "Galaxy Trucker" "$(numbers "${VERSION}")"
        app_image Server "Galaxy Trucker Server" "$(numbers "${VERSION}")"
        echo "App images in target/jpackage/"
        ;;
    dist)
        # What a player downloads. Continuous integration and a release both run this, so what is
        # released is never made for the first time on the day of the release.
        ensure_jars
        VERSION="$(version_or "${1:-}")"
        NUMBERS="$(numbers "${VERSION}")"
        case "$(uname -m)" in
            arm64|aarch64) ARCH=arm64 ;;
            *)             ARCH=x64 ;;
        esac
        DIST="${SCRIPT_DIR}/target/dist"
        FILE="${DIST}/Galaxy-Trucker-${VERSION}-${PLATFORM}-${ARCH}"
        MADE="${SCRIPT_DIR}/target/jpackage-made"
        rm -rf "${DIST}" "${MADE}"
        mkdir -p "${DIST}" "${MADE}"
        app_image Client "Galaxy Trucker" "${NUMBERS}"
        INSTALLER=(--app-image "$(native "${IMAGES}/Galaxy Trucker")" --name "Galaxy Trucker" --app-version "${NUMBERS}"
                   --vendor "${VENDOR}" --description "${DESCRIPTION}" --dest "$(native "${MADE}")")
        case "${PLATFORM}" in
            macos)
                # Not jpackage's own disk image: it arranges the window by driving the Finder, which
                # asks whoever is at this machine for permission and does nothing on a server.
                ditto "${IMAGES}/Galaxy Trucker.app" "${MADE}/Galaxy Trucker.app"
                ln -s /Applications "${MADE}/Applications"
                for try in 1 2 3; do
                    # On a busy machine the system can still be holding the volume it has just made.
                    hdiutil create -quiet -ov -volname "Galaxy Trucker" -srcfolder "${MADE}" -format UDZO "${FILE}.dmg" && break
                    [ "${try}" -lt 3 ] || exit 1
                    sleep 5
                done
                ;;
            windows)
                # In the player's own folder, so that nobody is asked for a password. The identifier is
                # how a new version finds the old one to replace: it must never change.
                jpackage --type msi "${INSTALLER[@]}" --win-per-user-install --win-menu --win-shortcut \
                    --win-upgrade-uuid 7c0e5a52-6b0e-4f0b-9a35-5d1f0c1e8a64
                mv "${MADE}"/*.msi "${FILE}.msi"
                jar --create --no-manifest --file "$(native "${FILE}.zip")" -C "$(native "${IMAGES}")" "Galaxy Trucker"
                ;;
            linux)
                tar -czf "${FILE}.tar.gz" -C "${IMAGES}" "Galaxy Trucker"
                # The window and the sound come from libraries inside the jar, where jpackage does not
                # look: what those need has to be said. Two names each, from before and after 2024.
                jpackage --type deb "${INSTALLER[@]}" --linux-package-name galaxy-trucker --linux-shortcut \
                    --linux-menu-group "Game" --linux-app-category games \
                    --resource-dir "${SCRIPT_DIR}/packaging/linux" \
                    --linux-package-deps "libgtk-3-0t64 | libgtk-3-0, libasound2t64 | libasound2, libgl1, libxtst6"
                mv "${MADE}"/*.deb "${FILE}.deb"
                # One is enough for every system: a server draws nothing and calls nobody's native code.
                cp "${SERVER_JAR}" "${DIST}/Galaxy-Trucker-Server-${VERSION}.jar"
                ;;
        esac
        rm -rf "${MADE}"
        ls -lh "${DIST}"
        ;;
    preview)
        # JavaFX can photograph a scene without anyone watching, so the look of each screen can
        # be checked from a script instead of by opening the game and describing what you see.
        ensure_jars
        OUT="${1:-${SCRIPT_DIR}/target/preview}"
        [ $# -gt 0 ] && shift
        mkdir -p "${OUT}"
        # A name after the directory renders only that one, for working on a single screen.
        java -cp "${CLIENT_JAR}" "${SCRIPT_DIR}/tools/preview/Preview.java" "${OUT}" "$@"
        echo "Screens in ${OUT}"
        ;;
    tui-preview)
        # The text screens go through the same frame the game draws, at three terminal sizes, into
        # PNGs: a layout that only breaks at 80 columns is found without owning an 80-column window.
        ensure_jars
        OUT="${1:-${SCRIPT_DIR}/target/tui-preview}"
        [ $# -gt 0 ] && shift
        mkdir -p "${OUT}"
        java -Djava.awt.headless=true -cp "${CLIENT_JAR}" "${SCRIPT_DIR}/tools/preview/TuiPreview.java" "${OUT}" "$@"
        echo "Screens in ${OUT}"
        ;;
    clean)
        mvn clean
        ;;
    *)
        cat >&2 <<USAGE
Usage: ./galaxytrucker.sh <command>

  build      compile and package both jars
  test       run the test suite
  server     start a server (asks for the hostname, then listens on TCP 2550 / RMI 2551)
  client     start a client: the window, or the terminal with --tui
  preview    render every screen to a PNG, without opening a window
  tui-preview  the same for the terminal screens, at three terminal sizes
  package    build native app images for this platform
  dist       build what a player downloads for this platform (dist [version])
  clean      remove target/

Run ./setup.sh once after cloning to fetch the JDK and Maven into tools/.
USAGE
        exit 1
        ;;
esac
