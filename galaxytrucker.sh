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
        # jpackage wraps a fat jar together with a trimmed runtime. It only ever produces an image
        # for the host platform, which is why this lives here and not in the POM: the build stays
        # the same everywhere and only this step is platform-shaped.
        ensure_jars
        OUT="${SCRIPT_DIR}/target/jpackage"
        rm -rf "${OUT}"
        mkdir -p "${OUT}"
        # Each platform reads its own kind of icon; all three are made from the game's own by
        # tools/icons/Icons.java. Without one, the installed game wore Java's mascot.
        case "$(uname -s)" in
            Darwin)               ICON="${SCRIPT_DIR}/packaging/icon.icns" ;;
            MINGW*|MSYS*|CYGWIN*) ICON="${SCRIPT_DIR}/packaging/icon.ico" ;;
            *)                    ICON="${SCRIPT_DIR}/packaging/icon.png" ;;
        esac
        for app in Client Server; do
            echo "Packaging ${app}..."
            # The client gets a second launcher for the terminal interface. It is what the
            # installable command line launcher calls, and it is the reason the terminal
            # interface is reachable at all now that the app opens a window by default.
            EXTRA=()
            if [ "${app}" = "Client" ]; then
                # The launchers start the jar by class path, so its manifest's native access
                # permission does not reach them: it has to be said here, for both.
                EXTRA=(--add-launcher "galaxytrucker-tui=${SCRIPT_DIR}/packaging/tui.properties"
                       --java-options --enable-native-access=ALL-UNNAMED)
            fi
            # One jar per image. --input takes a whole directory, so pointing it at target/libs
            # put both jars in both images: 30 MB of the other half of the game, never loaded.
            STAGE="${SCRIPT_DIR}/target/jpackage-input/${app}"
            rm -rf "${STAGE}"
            mkdir -p "${STAGE}"
            cp "${SCRIPT_DIR}/target/libs/${app}.jar" "${STAGE}/"
            jpackage \
                --input "${STAGE}" \
                --main-jar "${app}.jar" \
                --main-class "it.polimi.ingsw.${app}" \
                --type app-image \
                --name "Galaxy Trucker${app:+ ${app}}" \
                --app-version 1.0 \
                --dest "${OUT}" \
                --java-options -Xmx512m \
                --icon "${ICON}" \
                ${EXTRA[@]+"${EXTRA[@]}"}
        done
        echo "App images in target/jpackage/"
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
  package    build a native app image for this platform
  clean      remove target/

Run ./setup.sh once after cloning to fetch the JDK and Maven into tools/.
USAGE
        exit 1
        ;;
esac
