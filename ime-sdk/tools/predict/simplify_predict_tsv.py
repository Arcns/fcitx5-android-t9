#!/usr/bin/env python3

from __future__ import annotations

import argparse
import os
import subprocess
import sys
import tempfile
from collections import OrderedDict
from pathlib import Path


def run_opencc(lines: list[str], opencc_bin: str, config: str) -> list[str]:
    with tempfile.TemporaryDirectory(prefix="predict-opencc-") as tmp_dir:
        input_path = Path(tmp_dir) / "input.txt"
        output_path = Path(tmp_dir) / "output.txt"
        input_path.write_text("\n".join(lines) + "\n", encoding="utf-8")
        subprocess.run(
            [opencc_bin, "-i", str(input_path), "-o", str(output_path), "-c", config],
            check=True,
        )
        return output_path.read_text(encoding="utf-8").splitlines()


def parse_args() -> argparse.Namespace:
    parser = argparse.ArgumentParser(
        description="Convert official predict.tsv triples to simplified Chinese."
    )
    parser.add_argument("input_tsv", type=Path)
    parser.add_argument("output_tsv", type=Path)
    parser.add_argument("--opencc-bin", default=os.environ.get("OPENCC_BIN", "opencc"))
    parser.add_argument("--config", default="t2s.json")
    return parser.parse_args()


def main() -> int:
    args = parse_args()
    if not args.input_tsv.is_file():
        print(f"Input TSV not found: {args.input_tsv}", file=sys.stderr)
        return 1

    rows: list[tuple[str, str, str]] = []
    with args.input_tsv.open("r", encoding="utf-8") as source:
        for line_number, line in enumerate(source, start=1):
            parts = line.rstrip("\n").split("\t")
            if len(parts) != 3:
                print(
                    f"Invalid triple at line {line_number}: expected 3 tab-separated columns",
                    file=sys.stderr,
                )
                return 1
            key, text, weight = parts
            rows.append((key, text, weight))

    simplified_keys = run_opencc([row[0] for row in rows], args.opencc_bin, args.config)
    simplified_texts = run_opencc([row[1] for row in rows], args.opencc_bin, args.config)

    merged: "OrderedDict[tuple[str, str], int]" = OrderedDict()
    for (original_key, original_text, weight_text), key, text in zip(
        rows, simplified_keys, simplified_texts
    ):
        try:
            weight = int(weight_text)
        except ValueError:
            print(
                f"Invalid weight '{weight_text}' for pair ({original_key}, {original_text})",
                file=sys.stderr,
            )
            return 1

        pair = (key, text)
        previous = merged.get(pair)
        if previous is None or weight > previous:
            merged[pair] = weight

    args.output_tsv.parent.mkdir(parents=True, exist_ok=True)
    with args.output_tsv.open("w", encoding="utf-8") as sink:
        for (key, text), weight in merged.items():
            sink.write(f"{key}\t{text}\t{weight}\n")

    return 0


if __name__ == "__main__":
    raise SystemExit(main())
