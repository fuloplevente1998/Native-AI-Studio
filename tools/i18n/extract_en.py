#!/usr/bin/env python3
"""FIXES 205 – extracts the English source texts that reach I18nOverlay.en(...) at runtime.

Run from the repo root: python3 tools/i18n/extract_en.py [--write]
The result (app/src/i18n/source_en.json) is the input of every overlay language table
(app/src/main/assets/i18n/<code>.json). Fixes205I18nCatalogTest mirrors these rules in Kotlin.

An English text is:
  A) a literal right after `EN ->` or `"en" ->` on the same line;
  B) a literal assigned to `en = ` or to a property ending in `En` (nameEn = ...);
  C) a literal value inside `private val en = LocalizedStrings(` (TrainPilotStrings.kt);
  D) the 2nd literal of a run of exactly four single-literal arguments (hu, en, de, ro) of one call.
Kotlin templates become numbered placeholders: "Set ${i + 1} of $n" -> "Set {0} of {1}".
"""
import json, os, re, sys

ROOTS = ["app/src/main/java", "shared/src/main/java"]
OUT = "app/src/i18n/source_en.json"
EXCLUDED_CALLS = {"setOf", "arrayOf", "mutableListOf", "mutableSetOf", "hashSetOf", "linkedSetOf", "mapOf",
                  "mutableMapOf", "Regex", "require", "check", "error", "println", "listOfNotNull", "Triple", "Pair",
                  "contains", "containsAny", "any", "all", "matches", "startsWith", "endsWith", "equals", "in"}
R_BRANCH = re.compile(r'(\bEN|"en")\s*->\s*$', re.ASCII)
R_NAMED = re.compile(r'\b(en|[a-z][A-Za-z0-9_]*En)\s*=\s*$', re.ASCII)
R_PROP = re.compile(r'\b[a-z][A-Za-z0-9_]*\s*=\s*$', re.ASCII)
R_IDENT = re.compile(r'([A-Za-z_][A-Za-z0-9_]*)\s*$', re.ASCII)
R_SIMPLE_TEMPLATE = re.compile(r'\$[A-Za-z_][A-Za-z0-9_]*', re.ASCII)


def literals(src):
    """(content, start, end) of every regular string literal; comments, raw strings and chars skipped."""
    out = []; i = 0; n = len(src)
    while i < n:
        if src.startswith("//", i):
            j = src.find("\n", i); i = n if j < 0 else j; continue
        if src.startswith("/*", i):
            j = src.find("*/", i + 2); i = n if j < 0 else j + 2; continue
        if src.startswith('"""', i):
            j = src.find('"""', i + 3)
            if j < 0: break
            i = j + 3; continue
        if src[i] == '"':
            j = i + 1; buf = []
            while j < n and src[j] != '"':
                if src[j] == "\\":
                    buf.append(src[j:j + 2]); j += 2; continue
                if src.startswith("${", j):
                    d = 1; k = j + 2
                    while k < n and d > 0:
                        if src[k] == "{": d += 1
                        elif src[k] == "}": d -= 1
                        k += 1
                    buf.append(src[j:k]); j = k; continue
                if src[j] == "\n": break
                buf.append(src[j]); j += 1
            out.append(("".join(buf), i, j + 1)); i = j + 1; continue
        if src[i] == "'":
            j = src.find("'", i + 1)
            if j > i and j - i <= 8: i = j + 1; continue
        i += 1
    return out


def template(raw):
    """Kotlin literal source -> runtime text with {n} placeholders; None if nothing translatable."""
    out = []; i = 0; n = len(raw); k = 0
    esc = {"n": "\n", "t": "\t", '"': '"', "\\": "\\", "$": "$", "'": "'", "r": "\r", "b": "\b"}
    while i < n:
        c = raw[i]
        if c == "\\" and i + 1 < n:
            if raw[i + 1] == "u" and i + 5 < n:
                out.append(chr(int(raw[i + 2:i + 6], 16))); i += 6; continue
            out.append(esc.get(raw[i + 1], raw[i + 1])); i += 2; continue
        if raw.startswith("${", i):
            d = 1; j = i + 2
            while j < n and d > 0:
                if raw[j] == "{": d += 1
                elif raw[j] == "}": d -= 1
                j += 1
            out.append("{%d}" % k); k += 1; i = j; continue
        m = R_SIMPLE_TEMPLATE.match(raw, i)
        if m:
            out.append("{%d}" % k); k += 1; i = m.end(); continue
        out.append(c); i += 1
    text = "".join(out)
    if not re.search(r"[^\W\d_]", re.sub(r"\{\d+\}", "", text)): return None
    return text


def calls(src, lits):
    """Yields (name, [arg spans]) for every (...) group, splitting only at its own top level."""
    spans = {s: e for _, s, e in lits}
    stack = []; i = 0; n = len(src)
    while i < n:
        if i in spans: i = spans[i]; continue
        if src.startswith("//", i):
            j = src.find("\n", i); i = n if j < 0 else j; continue
        if src.startswith("/*", i):
            j = src.find("*/", i + 2); i = n if j < 0 else j + 2; continue
        if src.startswith('"""', i):
            j = src.find('"""', i + 3); i = n if j < 0 else j + 3; continue
        c = src[i]
        if c in "([{":
            stack.append([c, i, [i + 1]])
        elif c in ")]}":
            if stack:
                kind, start, cuts = stack.pop()
                if kind == "(" and c == ")":
                    m = R_IDENT.search(src[max(0, start - 60):start])
                    name = m.group(1) if m else ""
                    bounds = cuts + [i + 1]
                    yield name, [(bounds[a], bounds[a + 1] - 1) for a in range(len(bounds) - 1)]
        elif c == "," and stack and stack[-1][0] == "(":
            stack[-1][2].append(i + 1)
        i += 1


def extract(root="."):
    found = {}
    def add(raw, rel, hu=None):
        text = template(raw)
        if text is None: return
        entry = found.setdefault(text, {"f": os.path.splitext(os.path.basename(rel))[0]})
        if hu is not None and "hu" not in entry:
            h = template(hu)
            if h: entry["hu"] = h
    for base in ROOTS:
        for dp, _, fs in os.walk(os.path.join(root, base)):
            for f in sorted(fs):
                if not f.endswith(".kt"): continue
                path = os.path.join(dp, f); rel = os.path.relpath(path, root)
                src = open(path, encoding="utf-8").read()
                lits = literals(src)
                by_start = {s: (raw, e) for raw, s, e in lits}
                en_block = None
                if f == "TrainPilotStrings.kt":
                    a = src.find("private val en = LocalizedStrings(")
                    b = src.find("private val de = LocalizedStrings(")
                    if a >= 0 and b > a: en_block = (a, b)
                for raw, s, e in lits:
                    before = src[src.rfind("\n", 0, s) + 1:s]
                    if R_BRANCH.search(before) or R_NAMED.search(before): add(raw, rel); continue
                    if en_block and en_block[0] <= s < en_block[1] and R_PROP.search(before): add(raw, rel)
                for name, args in calls(src, lits):
                    if name in EXCLUDED_CALLS: continue
                    if name == "listOf" and f != "NativeStatusRows202.kt": continue
                    single = []
                    for a, b in args:
                        seg = src[a:b]; st = a + len(seg) - len(seg.lstrip())
                        hit = by_start.get(st)
                        single.append(hit[0] if hit and src[hit[1]:b].strip() == "" else None)
                    run = 0
                    for idx in range(len(single) + 1):
                        if idx < len(single) and single[idx] is not None:
                            run += 1; continue
                        if run == 4:
                            hu, en = single[idx - 4], single[idx - 3]
                            if re.search(r"[A-Za-z]", en) and not all(len(x) <= 3 for x in single[idx - 4:idx]):
                                add(en, rel, hu)
                        run = 0
    return dict(sorted(found.items()))


if __name__ == "__main__":
    data = extract(".")
    if "--write" in sys.argv:
        os.makedirs(os.path.dirname(OUT), exist_ok=True)
        with open(OUT, "w", encoding="utf-8") as fh:
            json.dump(data, fh, ensure_ascii=False, indent=1, sort_keys=True); fh.write("\n")
    words = sum(len(re.sub(r"\{\d+\}", "", k).split()) for k in data)
    print("texts", len(data), "templates", sum(1 for k in data if "{0}" in k), "words", words)
