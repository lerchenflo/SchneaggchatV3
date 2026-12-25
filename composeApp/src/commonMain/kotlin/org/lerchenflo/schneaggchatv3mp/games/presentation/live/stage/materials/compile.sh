#!/usr/bin/env bash
# Only needed after changing a .mat file here: writes the compiled materials into the app's resources.
# matc has to be the one of the Filament release that filament-kmp is built on (its docs/guide/modules.md),
# from https://github.com/google/filament/releases (1.80.1 for filament-kmp 0.10.1).
# Usage: compile.sh <path to matc> [target folder]
set -euo pipefail
here="$(cd "$(dirname "$0")" && pwd)"
target="${2:-$(git -C "$here" rev-parse --show-toplevel)/composeApp/src/commonMain/composeResources/files/games/runner}"
for source in "$here"/*.mat; do
  "$1" --platform all --api opengl --api vulkan --api metal --optimize-size \
    --output "$target/$(basename "${source%.mat}").filamat" "$source"
done
