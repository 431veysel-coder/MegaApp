#!/usr/bin/env bash
# Download and run the pinned Gradle distribution without requiring gradle-wrapper.jar.
set -euo pipefail
GRADLE_VERSION="8.7"
GRADLE_ROOT="${GRADLE_USER_HOME:-$HOME/.gradle}/megaapp-distributions"
GRADLE_HOME="$GRADLE_ROOT/gradle-$GRADLE_VERSION"
if [[ ! -x "$GRADLE_HOME/bin/gradle" ]]; then
  mkdir -p "$GRADLE_ROOT"
  ZIP="$GRADLE_ROOT/gradle-$GRADLE_VERSION-bin.zip"
  if ! command -v curl >/dev/null 2>&1 || ! command -v unzip >/dev/null 2>&1; then
    echo "Install curl and unzip, then run this script again." >&2
    exit 1
  fi
  curl --fail --location --retry 3 "https://services.gradle.org/distributions/gradle-$GRADLE_VERSION-bin.zip" --output "$ZIP"
  unzip -q -o "$ZIP" -d "$GRADLE_ROOT"
  rm -f "$ZIP"
fi
exec "$GRADLE_HOME/bin/gradle" "$@"
