#!/usr/bin/env bash

set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/../.." && pwd)"
WORK_DIR="${1:-$ROOT_DIR/.codex-host-build/predict-toolchain}"
DATA_DIR="$WORK_DIR/release-data"
OUTPUT_DB="$DATA_DIR/rebuilt-predict.db"
RELEASE_DB="$DATA_DIR/release-predict.db"
PREDICT_TXT="$DATA_DIR/predict.txt"
RELEASE_TAG="data-1.0"
BASE_URL="https://github.com/rime/librime-predict/releases/download/$RELEASE_TAG"

mkdir -p "$DATA_DIR"

if command -v curl >/dev/null 2>&1; then
  DOWNLOAD=(curl -L --fail --retry 3 -o)
else
  echo "curl is required." >&2
  exit 1
fi

download_if_missing() {
  local output="$1"
  local url="$2"
  if [[ -s "$output" ]]; then
    return 0
  fi
  "${DOWNLOAD[@]}" "$output" "$url"
}

download_if_missing "$PREDICT_TXT" "$BASE_URL/predict.txt"
download_if_missing "$RELEASE_DB" "$BASE_URL/predict.db"

"$ROOT_DIR/tools/predict/build_predict_db_from_tsv.sh" "$PREDICT_TXT" "$OUTPUT_DB" "$WORK_DIR" >/dev/null

if cmp -s "$OUTPUT_DB" "$RELEASE_DB"; then
  echo "Official predict.db reproduced successfully."
  echo "predict.txt: $PREDICT_TXT"
  echo "release db: $RELEASE_DB"
  echo "rebuilt db: $OUTPUT_DB"
else
  echo "Rebuilt predict.db differs from official release." >&2
  exit 1
fi
