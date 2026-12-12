#!/usr/bin/env sh
# Lightweight Gradle bootstrapper. The official wrapper JAR is intentionally
# not committed; this script downloads the pinned Gradle distribution.
set -eu
VERSION="9.6.0"
BASE="${GRADLE_USER_HOME:-$HOME/.gradle}/abml"
INSTALL="$BASE/gradle-$VERSION"
ARCHIVE="$BASE/gradle-$VERSION-bin.zip"
if [ ! -x "$INSTALL/bin/gradle" ]; then
    mkdir -p "$BASE"
    if command -v curl >/dev/null 2>&1; then
        curl -fL "https://services.gradle.org/distributions/gradle-$VERSION-bin.zip" -o "$ARCHIVE"
    elif command -v wget >/dev/null 2>&1; then
        wget "https://services.gradle.org/distributions/gradle-$VERSION-bin.zip" -O "$ARCHIVE"
    else
        echo "curl or wget is required to download Gradle $VERSION" >&2
        exit 1
    fi
    unzip -q -o "$ARCHIVE" -d "$BASE"
fi
exec "$INSTALL/bin/gradle" "$@"
