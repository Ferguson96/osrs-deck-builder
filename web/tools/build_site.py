#!/usr/bin/env python3
"""
Assembles the playable web version in build/site, ready for GitHub Pages or any static host.

Inputs (run `./gradlew webAssets webAudio` first):
  web/                        page, styles and JavaScript
  build/web-assets/           creature sprites, UI icons and app icons rendered by the desktop code
  build/web-audio/            music and sound effects rendered by the desktop synthesiser (WAV)
  src/main/resources/...      emoji images

Audio is compressed to MP3 with ffmpeg. Usage: python3 web/tools/build_site.py [--out DIR]
"""
import hashlib
import json
import os
import shutil
import subprocess
import sys

ROOT = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
WEB = os.path.join(ROOT, "web")
ASSETS = os.path.join(ROOT, "build", "web-assets")
AUDIO = os.path.join(ROOT, "build", "web-audio")
AUDIO_CACHE = os.path.join(ROOT, "build", "web-audio-mp3")
RES = os.path.join(ROOT, "src", "main", "resources", "com", "wildbound")


def copytree(src, dst):
    shutil.copytree(src, dst, dirs_exist_ok=True)


def encode(src_dir, dst_dir, kbps):
    """WAV -> MP3, reusing earlier encodes whose source has not changed."""
    os.makedirs(dst_dir, exist_ok=True)
    for name in sorted(os.listdir(src_dir)):
        if not name.endswith(".wav"):
            continue
        src = os.path.join(src_dir, name)
        dst = os.path.join(dst_dir, name[:-4] + ".mp3")
        if os.path.exists(dst) and os.path.getmtime(dst) >= os.path.getmtime(src):
            continue
        subprocess.run(["ffmpeg", "-loglevel", "error", "-y", "-i", src, "-codec:a", "libmp3lame", "-b:a", f"{kbps}k", dst], check=True)


def main():
    out = os.path.join(ROOT, "build", "site")
    if "--out" in sys.argv:
        out = os.path.abspath(sys.argv[sys.argv.index("--out") + 1])
    for need in (ASSETS, AUDIO):
        if not os.path.isdir(need):
            raise SystemExit(f"missing {need}: run ./gradlew webAssets webAudio first")
    if os.path.isdir(out):
        shutil.rmtree(out)
    os.makedirs(out)
    for f in ("index.html", "style.css", "manifest.webmanifest"):
        shutil.copy2(os.path.join(WEB, f), out)
    copytree(os.path.join(WEB, "src"), os.path.join(out, "src"))
    a = os.path.join(out, "assets")
    copytree(os.path.join(RES, "emoji"), os.path.join(a, "emoji"))
    shutil.copy2(os.path.join(RES, "emoji_index.json"), os.path.join(a, "emoji_index.json"))
    for d in ("sprites", "ui", "icons"):
        copytree(os.path.join(ASSETS, d), os.path.join(a, d))
    shutil.copy2(os.path.join(ASSETS, "icons", "icon-192.png"), os.path.join(out, "favicon.png"))
    encode(os.path.join(AUDIO, "music"), os.path.join(AUDIO_CACHE, "music"), 96)
    encode(os.path.join(AUDIO, "sfx"), os.path.join(AUDIO_CACHE, "sfx"), 128)
    copytree(AUDIO_CACHE, os.path.join(a, "audio"))
    shutil.copy2(os.path.join(AUDIO, "index.json"), os.path.join(a, "audio", "index.json"))
    open(os.path.join(out, ".nojekyll"), "w").close()

    # service worker: precache everything except the music (cached when first played)
    files, h = [], hashlib.sha256()
    for dp, _, fns in os.walk(out):
        for fn in sorted(fns):
            p = os.path.join(dp, fn)
            rel = os.path.relpath(p, out).replace(os.sep, "/")
            with open(p, "rb") as fh:
                h.update(rel.encode())
                h.update(fh.read())
            if rel.startswith("assets/audio/music/") or rel == ".nojekyll":
                continue
            files.append(rel)
    files.sort()
    precache = ["./"] + files
    version = h.hexdigest()[:12]
    sw = open(os.path.join(WEB, "sw.js"), encoding="utf-8").read()
    sw = sw.replace("\"__VERSION__\"", json.dumps(version)).replace("__PRECACHE__", json.dumps(precache, indent=0))
    with open(os.path.join(out, "sw.js"), "w", encoding="utf-8") as fh:
        fh.write(sw)
    size = sum(os.path.getsize(os.path.join(dp, fn)) for dp, _, fns in os.walk(out) for fn in fns)
    print(f"site built in {out}: {len(files)} files, {size / 1e6:.1f} MB, version {version}")


if __name__ == "__main__":
    main()
