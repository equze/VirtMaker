#!/usr/bin/env sh
set -eu
GRADLE_VERSION="8.13"
BOOTSTRAP_ROOT="${HOME}/.gradle/virtmaker-bootstrap"
GRADLE_HOME="${BOOTSTRAP_ROOT}/gradle-${GRADLE_VERSION}"
ZIP_PATH="${BOOTSTRAP_ROOT}/gradle-${GRADLE_VERSION}-bin.zip"

if [ ! -x "${GRADLE_HOME}/bin/gradle" ]; then
  echo "[VirtMaker] Downloading Gradle ${GRADLE_VERSION}..."
  mkdir -p "${BOOTSTRAP_ROOT}"
  if command -v curl >/dev/null 2>&1; then
    curl -fL "https://services.gradle.org/distributions/gradle-${GRADLE_VERSION}-bin.zip" -o "${ZIP_PATH}"
  else
    wget "https://services.gradle.org/distributions/gradle-${GRADLE_VERSION}-bin.zip" -O "${ZIP_PATH}"
  fi
  unzip -q -o "${ZIP_PATH}" -d "${BOOTSTRAP_ROOT}"
fi
exec "${GRADLE_HOME}/bin/gradle" "$@"
