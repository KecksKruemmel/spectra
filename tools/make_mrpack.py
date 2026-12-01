"""Builds a Modrinth modpack (.mrpack) for playtesting Spectra.

Usage:  python tools/make_mrpack.py 26.3

The pack lists Fabric API from the Modrinth CDN and carries the Spectra jar from dist/ as an override, so importing
it in the Modrinth App (Add instance > From file) gives a ready to play instance. Run tools/build-all.sh first.
Extra mods for the pack go into tools/playtest-mods.txt, one Modrinth project slug per line.
"""
import hashlib
import json
import sys
import urllib.parse
import urllib.request
import zipfile
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
API = "https://api.modrinth.com/v2"
AGENT = {"User-Agent": "spectra-playtest-pack/1.0"}
LOADER = "0.20.1"


def get(url):
    with urllib.request.urlopen(urllib.request.Request(url, headers=AGENT)) as response:
        return json.load(response)


def project_file(slug, minecraft):
    query = urllib.parse.urlencode({"game_versions": json.dumps([minecraft]), "loaders": json.dumps(["fabric"])})
    versions = get(f"{API}/project/{slug}/version?{query}")
    if not versions:
        raise SystemExit(f"{slug} has no Fabric build for {minecraft}")
    file = next((f for f in versions[0]["files"] if f.get("primary")), versions[0]["files"][0])
    return {
        "path": f"mods/{file['filename']}",
        "hashes": {"sha1": file["hashes"]["sha1"], "sha512": file["hashes"]["sha512"]},
        "env": {"client": "required", "server": "required"},
        "downloads": [file["url"]],
        "fileSize": file["size"],
    }


def main():
    minecraft = sys.argv[1] if len(sys.argv) > 1 else "26.3"
    jars = sorted((ROOT / "dist").glob(f"spectra-*+{minecraft}.jar"))
    if not jars:
        raise SystemExit(f"no jar for {minecraft} in dist/, run tools/build-all.sh first")
    jar = jars[-1]
    version = jar.name.split("+")[0].removeprefix("spectra-")

    slugs = ["fabric-api"]
    extra = ROOT / "tools/playtest-mods.txt"
    if extra.exists():
        slugs += [line.strip() for line in extra.read_text(encoding="utf-8").splitlines() if line.strip() and not line.startswith("#")]
    files = [project_file(slug, minecraft) for slug in slugs]

    index = {
        "formatVersion": 1,
        "game": "minecraft",
        "versionId": f"{version}-{minecraft}",
        "name": f"Spectra playtest {minecraft}",
        "summary": "Spectra with the mods it needs, for testing",
        "files": files,
        "dependencies": {"minecraft": minecraft, "fabric-loader": LOADER},
    }
    out = ROOT / "dist" / f"Spectra-playtest-{minecraft}.mrpack"
    with zipfile.ZipFile(out, "w", zipfile.ZIP_DEFLATED) as pack:
        pack.writestr("modrinth.index.json", json.dumps(index, indent=2))
        pack.write(jar, f"overrides/mods/{jar.name}")
    print(out)
    print("sha1", hashlib.sha1(out.read_bytes()).hexdigest())


if __name__ == "__main__":
    main()
