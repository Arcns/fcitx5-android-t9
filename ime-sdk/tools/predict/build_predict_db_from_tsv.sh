#!/usr/bin/env bash

set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/../.." && pwd)"

if [[ $# -lt 2 || $# -gt 3 ]]; then
  echo "Usage: $0 <three-column-tsv> <output-db> [toolchain-dir]" >&2
  exit 1
fi

INPUT_TSV="$1"
OUTPUT_DB="$2"
TOOLCHAIN_DIR="${3:-$ROOT_DIR/.codex-host-build/predict-toolchain}"

if [[ ! -f "$INPUT_TSV" ]]; then
  echo "Input TSV not found: $INPUT_TSV" >&2
  exit 1
fi

BUILD_PREDICT_PATH="$("$ROOT_DIR/tools/predict/bootstrap_official_toolchain.sh" "$TOOLCHAIN_DIR")"
mkdir -p "$(dirname "$OUTPUT_DB")"
cat "$INPUT_TSV" | "$BUILD_PREDICT_PATH" "$OUTPUT_DB"

if [[ ! -f "$OUTPUT_DB" ]]; then
  echo "Failed to create output DB: $OUTPUT_DB" >&2
  exit 1
fi

echo "$OUTPUT_DB"
