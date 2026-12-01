#!/usr/bin/env bash
# Builds one jar per supported Minecraft version and collects them in dist/.
# Needs JDK 25 (Loom 1.19 runs on it even for the 1.21.11 build, which still targets Java 21).
set -euo pipefail
cd "$(dirname "$0")/.."
chmod +x ./gradlew
rm -rf dist
mkdir -p dist
for file in versions/*.properties; do
	version="$(basename "$file" .properties)"
	echo "== Minecraft $version"
	./gradlew -Pmc="$version" clean build --console=plain
	cp build/libs/spectra-*+"$version".jar dist/
	cp build/libs/spectra-*+"$version"-sources.jar dist/
done
ls -1 dist
