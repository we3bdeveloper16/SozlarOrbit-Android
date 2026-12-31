#!/usr/bin/env sh
set -eu
ROOT_DIR="$(CDPATH= cd -- "$(dirname -- "$0")" && pwd)"
cd "$ROOT_DIR"
exec java -jar "$ROOT_DIR/gradle/wrapper/gradle-bootstrap.jar" "$@"
