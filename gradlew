#!/usr/bin/env bash
# Minimal, POSIX-independent Gradle wrapper launcher for Bash.
set -euo pipefail
APP_HOME="$(cd "$(dirname "$0")" && pwd -P)"
CLASSPATH="$APP_HOME/gradle/wrapper/gradle-wrapper.jar"
JAVACMD="${JAVA_HOME:+$JAVA_HOME/bin/}java"
if [[ -n "${JAVA_HOME:-}" && ! -x "$JAVACMD" ]]; then
  echo "ERROR: JAVA_HOME is invalid: $JAVA_HOME" >&2
  exit 1
fi
if ! command -v "$JAVACMD" >/dev/null 2>&1 && [[ ! -x "$JAVACMD" ]]; then
  echo "ERROR: Java was not found. Set JAVA_HOME or add java to PATH." >&2
  exit 1
fi
read -r -a JVM_OPTS <<< "${DEFAULT_JVM_OPTS:-} ${JAVA_OPTS:-} ${GRADLE_OPTS:-}"
exec "$JAVACMD" "${JVM_OPTS[@]}" -classpath "$CLASSPATH" org.gradle.wrapper.GradleWrapperMain "$@"
