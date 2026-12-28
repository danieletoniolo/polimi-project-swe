#!/bin/sh
# Paints the pictures of the interface and cuts its typeface, straight into the resources. Needs nothing but the JDK the
# project is built with. The cards, the modules and the icons are drawn by tools/art/cards, which needs a Mac.
set -e
cd "$(dirname "$0")/../.."
JAVA="${JAVA_HOME:+$JAVA_HOME/bin/}java"
IMAGES=src/main/resources/image

paint() {
    tool=$1
    shift
    "$JAVA" -Djava.awt.headless=true "tools/art/$tool.java" "$@"
}

paint Kit "$IMAGES/ui"
paint Typeface src/main/resources/font
paint Blueprint "$IMAGES/cardboard" src/main/resources/font/Lamiera-Regular.ttf
