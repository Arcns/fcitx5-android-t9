#!/usr/bin/env bash

set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/../.." && pwd)"
WORK_DIR="${1:-$ROOT_DIR/.codex-host-build/predict-toolchain}"
mkdir -p "$WORK_DIR"
WORK_DIR="$(cd "$WORK_DIR" && pwd)"
LIBRIME_DIR="$WORK_DIR/librime"
PLUGIN_DIR="$WORK_DIR/librime-predict"
BUILD_DIR="$WORK_DIR/build"

if ! command -v git >/dev/null 2>&1; then
  echo "git is required." >&2
  exit 1
fi

if [[ -x "$ROOT_DIR/.codex-host-build/venvs/cmake/bin/cmake" ]]; then
  CMAKE_BIN="$ROOT_DIR/.codex-host-build/venvs/cmake/bin/cmake"
elif command -v cmake >/dev/null 2>&1; then
  CMAKE_BIN="$(command -v cmake)"
elif [[ -x /opt/homebrew/bin/cmake ]]; then
  CMAKE_BIN="/opt/homebrew/bin/cmake"
else
  echo "cmake is required. Install it first." >&2
  exit 1
fi

CC_BIN="$(xcrun --find clang)"
CXX_BIN="$(xcrun --find clang++)"
GENERATOR=(-G "Unix Makefiles")
BUILD_CMD=("$CMAKE_BIN" --build "$BUILD_DIR" --parallel)

if [[ ! -d "$LIBRIME_DIR/.git" ]]; then
  git clone https://github.com/rime/librime.git "$LIBRIME_DIR" >&2
else
  git -C "$LIBRIME_DIR" fetch --tags origin >&2
  git -C "$LIBRIME_DIR" pull --ff-only >&2
fi

if [[ ! -d "$PLUGIN_DIR/.git" ]]; then
  git clone https://github.com/rime/librime-predict.git "$PLUGIN_DIR" >&2
else
  git -C "$PLUGIN_DIR" fetch --tags origin >&2
  git -C "$PLUGIN_DIR" pull --ff-only >&2
fi

mkdir -p "$LIBRIME_DIR/plugins"
rm -rf "$LIBRIME_DIR/plugins/predict"
ln -s "$PLUGIN_DIR" "$LIBRIME_DIR/plugins/predict"

"$CMAKE_BIN" \
  -S "$LIBRIME_DIR" \
  -B "$BUILD_DIR" \
  "${GENERATOR[@]}" \
  -DCMAKE_C_COMPILER="$CC_BIN" \
  -DCMAKE_CXX_COMPILER="$CXX_BIN" \
  -DBUILD_TEST=OFF >&2
"${BUILD_CMD[@]}" >&2

BUILD_PREDICT_PATH="$BUILD_DIR/plugins/predict/bin/build_predict"
if [[ ! -x "$BUILD_PREDICT_PATH" ]]; then
  echo "build_predict was not produced at $BUILD_PREDICT_PATH" >&2
  exit 1
fi

echo "$BUILD_PREDICT_PATH"
