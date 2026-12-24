#!/bin/sh
# Fetch the jars this mod compiles against into libs/ (gitignored, never committed, never bundled), SHA-512 checked:
#   Create 6.0.10 (MIT), Sable 2.0.6 (PolyForm Shield 1.0.0), Create Aeronautics bundled 1.3.3 (code MIT, assets All Rights Reserved;
#   it carries Create Simulated, which holds the Navigation Table and Steering Wheel). Nested jars (flywheel, ponder, registrate,
#   sable companion, veil, simulated) are unpacked next to them so javac can resolve every signature. Compile-only.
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

fetch create-1.21.1-6.0.10.jar \
  "https://cdn.modrinth.com/data/LNytGWDc/versions/UjX6dr61/create-1.21.1-6.0.10.jar" \
  11cc8fc049d2f67f6548c7abfada6b82a3adb5c7ca410a742de04bbca76e03862c518721b88d806f6e6d768a4d68531fdb903a85859b25d1484d550cc7bafd4b
fetch sable-neoforge-1.21.1-2.0.6.jar \
  "https://cdn.modrinth.com/data/T9PomCSv/versions/fg9dTRz9/sable-neoforge-1.21.1-2.0.6.jar" \
  76d293ce751a01cb9c095a3659b0a41e03e005480bc9d76dfdc73ec7c2eabf7923740c7b077921d42616673c496cd5143569f2085ddcebe174fd91d81e2a04b8
fetch create-aeronautics-bundled-1.21.1-1.3.3.jar \
  "https://cdn.modrinth.com/data/oWaK0Q19/versions/demX2roU/create-aeronautics-bundled-1.21.1-1.3.3.jar" \
  e28026fd6447b997f2c9b81c1d939094cf26c5c8572c6194b65282106f17257729efaecec670d0f2c84c6d7b2160102b08abb4e5822cf0fc01a4f4c74e5640a8

# Unpack nested jars (jar-in-jar) once.
NEST="$DIR/libs/nested"
if [ ! -f "$NEST/.done" ]; then
  rm -rf "$NEST"; mkdir -p "$NEST"
  for J in create-1.21.1-6.0.10 sable-neoforge-1.21.1-2.0.6 create-aeronautics-bundled-1.21.1-1.3.3; do
    unzip -qjo "$DIR/libs/$J.jar" 'META-INF/jarjar/*.jar' -d "$NEST" || true
  done
  # the Aeronautics bundle nests simulated/aeronautics/offroad; they hold only what we touch (simulated)
  touch "$NEST/.done"
fi
echo "ok: nested jars in $NEST"
