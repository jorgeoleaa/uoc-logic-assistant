"""Builds public/examples.json from bank/public (original exercises only, never bank/uoc).

Run from the repository root: python frontend/scripts/examples.py
The bank uses a small YAML subset (see bank/README.md), read here without dependencies.
"""
import json
import pathlib
import re

ROOT = pathlib.Path(__file__).resolve().parents[2]
OUT = ROOT / "frontend" / "public" / "examples.json"
KEYS = ("id", "type", "input", "left", "right", "mode", "form", "strategy")


def scalar(text):
    text = text.strip()
    if text.startswith('"') and text.endswith('"'):
        return json.loads(text)
    return text


def read(path):
    entry, lines, solution, block = {}, path.read_text(encoding="utf-8").splitlines(), [], False
    for line in lines:
        if block:
            if line.startswith("  ") or not line.strip():
                solution.append(line[2:])
                continue
            block = False
        m = re.match(r"^([a-z]+):\s*(.*)$", line)
        if not m:
            continue
        key, value = m.groups()
        if key == "solution" and value.strip() == "|":
            block = True
        elif key in KEYS:
            entry[key] = scalar(value)
    # solutions are not exported: the examples page only fills in the exercise
    return entry


examples = [read(p) for p in sorted((ROOT / "bank" / "public").glob("*.yaml"))]
OUT.write_text(json.dumps(examples, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")
print(f"{len(examples)} ejemplos en {OUT.relative_to(ROOT)}")
