#!/usr/bin/env bash
# Runs the client game test for one Minecraft version and lists the screenshots it took.
# Usage: tools/run-gametest.sh 26.3
set -euo pipefail
version="${1:?usage: run-gametest.sh <minecraft version>}"
cd "$(dirname "$0")/.."
./gradlew -Pmc="$version" runClientGameTest --console=plain
ls build/run/clientGameTest/screenshots
