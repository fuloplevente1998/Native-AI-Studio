#!/usr/bin/env python3
"""FIXES 205 – checks one overlay language table against the English source catalog.

python3 tools/i18n/check_lang.py <table.json> [source_en.json]
Every source text needs a non-empty translation with exactly the same {n} placeholders
(order may change), the same leading/trailing whitespace and the same line-break count.
Fixes205I18nCatalogTest applies the same rules in CI.
"""
import json, re, sys
PH = re.compile(r"\{\d+\}")


def problems(table, source):
    out = []
    for key in source:
        value = table.get(key)
        if not isinstance(value, str) or not value.strip():
            out.append(("missing", key)); continue
        if sorted(PH.findall(value)) != sorted(PH.findall(key)): out.append(("placeholders", key))
        if key[:len(key) - len(key.lstrip())] != value[:len(value) - len(value.lstrip())] or \
                key[len(key.rstrip()):] != value[len(value.rstrip()):]: out.append(("edge-whitespace", key))
        if key.count("\n") != value.count("\n"): out.append(("line-breaks", key))
    for key in table:
        if key not in source: out.append(("unknown-key", key))
    return out


if __name__ == "__main__":
    table = json.load(open(sys.argv[1], encoding="utf-8"))
    source = json.load(open(sys.argv[2] if len(sys.argv) > 2 else "app/src/i18n/source_en.json", encoding="utf-8"))
    found = problems(table, source)
    for kind, key in found[:60]: print(kind, "|", key)
    print("OK" if not found else "%d problems" % len(found), "| translated", sum(1 for k in source if k in table), "of", len(source))
    sys.exit(1 if found else 0)
