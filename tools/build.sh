#!/usr/bin/env sh
# Builds the jar for a single Minecraft version (default: the one set in gradle.properties).
# Usage: tools/build.sh [minecraft version]
set -e
cd "$(dirname "$0")/.."
java_major=$(java -version 2>&1 | sed -n 's/.*version "\([0-9]*\).*/\1/p' | head -n 1)
if [ -z "$java_major" ] || [ "$java_major" -lt 25 ]; then
	echo "JDK 25 or newer required, found: ${java_major:-none}"
	exit 1
fi
chmod +x ./gradlew
if [ -n "$1" ]; then
	./gradlew -Pmc="$1" build --no-daemon
else
	./gradlew build --no-daemon
fi
ls -1 build/libs/*.jar
