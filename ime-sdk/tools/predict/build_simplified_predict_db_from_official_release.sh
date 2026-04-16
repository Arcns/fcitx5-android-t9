#!/usr/bin/env bash

set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/../.." && pwd)"
WORK_DIR="${1:-$ROOT_DIR/.codex-host-build/predict-toolchain}"
OUTPUT_DB="${2:-$ROOT_DIR/plugin/rime/src/main/cpp/rime-data/predict.db}"
DATA_DIR="$WORK_DIR/release-data"
OFFICIAL_TSV="$DATA_DIR/predict.txt"
SIMPLIFIED_TSV="$DATA_DIR/predict.zh-hans.txt"

if ! command -v python3 >/dev/null 2>&1; then
  echo "python3 is required." >&2
  exit 1
fi

if ! command -v opencc >/dev/null 2>&1; then
  echo "opencc is required." >&2
  exit 1
fi

"$ROOT_DIR/tools/predict/reproduce_official_release.sh" "$WORK_DIR" >/dev/null

python3 "$ROOT_DIR/tools/predict/simplify_predict_tsv.py" \
  "$OFFICIAL_TSV" \
  "$SIMPLIFIED_TSV"

"$ROOT_DIR/tools/predict/build_predict_db_from_tsv.sh" \
  "$SIMPLIFIED_TSV" \
  "$OUTPUT_DB" \
  "$WORK_DIR" >/dev/null

echo "$OUTPUT_DB"
