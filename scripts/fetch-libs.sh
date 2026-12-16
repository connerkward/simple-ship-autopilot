#!/bin/sh
# Fetch the jar this mod compiles against into libs/ (gitignored, never bundled) and check
# their SHA-512 (same pins as docs/playtest-1211/core-pins.json):
#   Small Ships 2.0.2 (All Rights Reserved)  - compile-only
set -eu
DIR="$(cd "$(dirname "$0")/.." && pwd)"
mkdir -p "$DIR/libs"

fetch() { # name url sha512
  OUT="$DIR/libs/$1"
  if [ ! -f "$OUT" ] || [ "$(shasum -a 512 "$OUT" | cut -d' ' -f1)" != "$3" ]; then
    curl -fsSL -o "$OUT.part" "$2"
    if [ "$(shasum -a 512 "$OUT.part" | cut -d' ' -f1)" != "$3" ]; then
      rm -f "$OUT.part"; echo "sha512 mismatch for $2" >&2; exit 1
    fi
    mv "$OUT.part" "$OUT"
  fi
  echo "ok: $OUT (sha512 verified)"
}

fetch smallships-neoforge-1.21.1-2.0.2.jar \
  "https://cdn.modrinth.com/data/rGWEHQrP/versions/2iLK0Wz6/smallships-neoforge-1.21.1-2.0.2.jar" \
  3ca7ec4a9f6800a5e9f90cb273e8495c5919c2d9a0707160a1d4391fa11c5525e3f76038f877023929d3e3104b3df79e8afc1138de0f7df64530649cb3b76d20
