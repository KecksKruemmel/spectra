#!/usr/bin/env bash
# Rebuilds and redeploys Spectra whenever a source or resource file changes, so a playtest instance always runs the
# latest code. Restart the game (or reload resources with F3+T for assets and shaders) to pick up the new jar.
# Usage: tools/playtest-watch.sh <minecraft version> <path to the instance's mods folder>
set -euo pipefail
version="${1:?usage: playtest-watch.sh <minecraft version> <mods folder>}"
mods="${2:?usage: playtest-watch.sh <minecraft version> <mods folder>}"
cd "$(dirname "$0")/.."
stamp() { find src versions access gradle build.gradle gradle.properties -type f -printf '%T@ %p\n' 2>/dev/null | md5sum; }
last=""
while true; do
	current="$(stamp)"
	if [ "$current" != "$last" ]; then
		last="$current"
		echo "[$(date +%T)] change detected, building $version"
		tools/deploy.sh "$version" "$mods" || echo "build failed, waiting for the next change"
	fi
	sleep 4
done
