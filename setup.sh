#!/bin/bash
#
# One-shot setup for a fresh clone.
#
# Downloads a JDK and Maven into tools/, then resolves every dependency into the project itself
# (.mvn/repo). Nothing is installed system-wide and the user's ~/.m2 is never touched, so the
# checkout is self-contained and safe to delete.
#
# Re-running is cheap: anything already present is left alone.

set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
TOOLS_DIR="${SCRIPT_DIR}/tools"
JDK_DIR="${TOOLS_DIR}/jdk"
MAVEN_DIR="${TOOLS_DIR}/maven"

# JDK 25: the source uses unnamed variables (`catch (Exception _)`), final in Java 22, so the
# 21 LTS this project's sibling uses is not an option. 25 is the next LTS and JavaFX 25 is built
# against it.
JDK_FEATURE=25
MAVEN_VERSION=3.9.9

echo "=== Galaxy Trucker setup ==="

# --- 1. Identify the platform -------------------------------------------------------------------

OS="$(uname -s)"
ARCH="$(uname -m)"

case "${OS}" in
    Darwin) JDK_OS=mac;     JDK_HOME_SUFFIX="/Contents/Home" ;;
    Linux)  JDK_OS=linux;   JDK_HOME_SUFFIX="" ;;
    MINGW*|MSYS*|CYGWIN*) JDK_OS=windows; JDK_HOME_SUFFIX="" ;;
    *) echo "Unsupported operating system: ${OS}" >&2; exit 1 ;;
esac

case "${ARCH}" in
    arm64|aarch64)  JDK_ARCH=aarch64 ;;
    x86_64|amd64)   JDK_ARCH=x64 ;;
    *) echo "Unsupported architecture: ${ARCH}" >&2; exit 1 ;;
esac

echo "Platform: ${JDK_OS}/${JDK_ARCH}"

# Asked by many at once, a server can say "too many requests": it is worth asking again.
download() {
    curl -fL --progress-bar --retry 5 --retry-max-time 300 -o "$1" "$2"
}

JAVA_HOME="${JDK_DIR}${JDK_HOME_SUFFIX}"
MVN="${MAVEN_DIR}/bin/mvn"

# --- 2. JDK -------------------------------------------------------------------------------------

if [ -x "${JAVA_HOME}/bin/java" ] && "${JAVA_HOME}/bin/java" -version 2>&1 | grep -q "\"${JDK_FEATURE}\."; then
    echo "JDK ${JDK_FEATURE} already present in tools/jdk."
else
    echo "Downloading JDK ${JDK_FEATURE} (${JDK_OS}/${JDK_ARCH})..."
    rm -rf "${JDK_DIR}"
    mkdir -p "${JDK_DIR}"
    URL="https://api.adoptium.net/v3/binary/latest/${JDK_FEATURE}/ga/${JDK_OS}/${JDK_ARCH}/jdk/hotspot/normal/eclipse"
    if [ "${JDK_OS}" = "windows" ]; then
        # For Windows it comes as a zip. The tar in Git Bash cannot open one and there may be no
        # unzip, but the tar that Windows itself comes with can.
        download "${TOOLS_DIR}/jdk.zip" "${URL}"
        rm -rf "${TOOLS_DIR}/jdk.unpacked"
        mkdir -p "${TOOLS_DIR}/jdk.unpacked"
        (cd "${TOOLS_DIR}" && "$(cygpath -u "${SYSTEMROOT}")/System32/tar.exe" -xf jdk.zip -C jdk.unpacked)
        mv "${TOOLS_DIR}/jdk.unpacked"/*/* "${JDK_DIR}/"
        rm -rf "${TOOLS_DIR}/jdk.zip" "${TOOLS_DIR}/jdk.unpacked"
    else
        download "${TOOLS_DIR}/jdk.tar.gz" "${URL}"
        tar -xzf "${TOOLS_DIR}/jdk.tar.gz" -C "${JDK_DIR}" --strip-components=1
        rm -f "${TOOLS_DIR}/jdk.tar.gz"
    fi
    echo "JDK ${JDK_FEATURE} installed."
fi

# --- 3. Maven -----------------------------------------------------------------------------------

if [ -x "${MVN}" ]; then
    echo "Maven already present in tools/maven."
else
    echo "Downloading Apache Maven ${MAVEN_VERSION}..."
    rm -rf "${MAVEN_DIR}"
    mkdir -p "${MAVEN_DIR}"
    # Maven Central rather than archive.apache.org: it is the better-mirrored of the two, and
    # it is where the Maven wrapper this replaces was already pointing.
    download "${TOOLS_DIR}/maven.tar.gz" \
        "https://repo1.maven.org/maven2/org/apache/maven/apache-maven/${MAVEN_VERSION}/apache-maven-${MAVEN_VERSION}-bin.tar.gz"
    tar -xzf "${TOOLS_DIR}/maven.tar.gz" -C "${MAVEN_DIR}" --strip-components=1
    rm -f "${TOOLS_DIR}/maven.tar.gz"
    echo "Maven ${MAVEN_VERSION} installed."
fi

chmod +x "${JAVA_HOME}/bin/"* 2>/dev/null || true
chmod +x "${MAVEN_DIR}/bin/"* 2>/dev/null || true
chmod +x "${SCRIPT_DIR}/galaxytrucker.sh"

# --- 4. Dependencies ----------------------------------------------------------------------------
#
# .mvn/maven.config points the repository at .mvn/repo, so this populates the project rather than
# ~/.m2.

echo "Resolving dependencies into .mvn/repo ..."
export JAVA_HOME
cd "${SCRIPT_DIR}"
"${MVN}" -q -DskipTests package

echo ""
echo "=== Ready ==="
echo "  ./galaxytrucker.sh server         run a server"
echo "  ./galaxytrucker.sh client         run the game (add --tui for the terminal)"
echo "  ./galaxytrucker.sh test           run the test suite"
echo "  ./galaxytrucker.sh build          rebuild both jars"
echo "  ./galaxytrucker.sh package        build a native app image for this platform"
echo ""
echo "Everything lives in this directory: tools/ (JDK, Maven), .mvn/repo (dependencies)."
