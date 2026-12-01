#!/usr/bin/env bash
# Builds Spectra for one Minecraft version and copies the jar into an instance's mods folder, replacing the old one.
# Usage: tools/deploy.sh <minecraft version> <path to the instance's mods folder>
# In the Modrinth App the folder is  %APPDATA%\ModrinthApp\profiles\<instance>\mods
set -euo pipefail
version="${1:?usage: deploy.sh <minecraft version> <mods folder>}"
mods="${2:?usage: deploy.sh <minecraft version> <mods folder>}"
cd "$(dirname "$0")/.."
./gradlew -Pmc="$version" build --console=plain -q
mkdir -p "$mods"
rm -f "$mods"/spectra-*.jar
cp build/libs/spectra-*+"$version".jar "$mods"/
echo "deployed to $mods"
