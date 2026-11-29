#!/usr/bin/env python3
"""Builds app/src/main/assets/layout.tsv: the 15-line Madani mushaf layout mapped onto the app's own words.

Input: mushaf-lines.json (604 pages of word lines with ayah-end numbers, from the quran.com v4 API
`line_number` field, as packaged by github.com/Rhadadi/Zekr assets/mushaf-lines.json).

Output, one row per page:  page \t line;line;...
  hN          surah N header band
  b           basmala
  A:W-B:X     words from (ayah index A, word W) to (ayah index B, word X), inclusive
Usage: python3 tools/build_layout.py mushaf-lines.json
"""
import json, os, sys

WAQF = set("ۖۗۘۙۚۛۜ")
root = os.path.join(os.path.dirname(__file__), "..")
pages = json.load(open(sys.argv[1], encoding="utf-8"))["pages"]
rows = [l.rstrip("\n").split("\t") for l in open(os.path.join(root, "app/src/main/assets/quran.tsv"), encoding="utf-8")]
ayahs = [(int(r[0]), int(r[1]), int(r[2]), len(r[6].split(" "))) for r in rows]

# Zekr tokens grouped per ayah with their (page, line) position.
z_ayahs, cur = [], []
for p, lines in enumerate(pages, 1):
    for li, line in enumerate(lines):
        for t in line:
            if isinstance(t, int):
                z_ayahs.append(cur); cur = []
            elif not all(c in WAQF or c.isspace() for c in t):
                cur.append((p, li))
assert len(z_ayahs) == len(ayahs)

# Position (page, word-line) of each of our words; proportional mapping when segmentation differs.
pos = []
for i, (s, a, page, n) in enumerate(ayahs):
    z = z_ayahs[i]
    assert z[0][0] == page, (s, a)
    pos.append([z[min(len(z) - 1, (w * len(z)) // n)] for w in range(n)])

# Word lines per page: list of (first, last) word coordinates.
word_lines = {}
for i, ws in enumerate(pos):
    for w, (p, li) in enumerate(ws):
        rng = word_lines.setdefault(p, {}).setdefault(li, [(i, w), (i, w)])
        rng[1] = (i, w)

layout = {}
for p in range(1, 605):
    out = []
    for li in sorted(word_lines[p]):
        (a0, w0), (a1, w1) = word_lines[p][li]
        if w0 == 0 and ayahs[a0][1] == 1:
            s = ayahs[a0][0]
            out.append(f"h{s}")
            if s not in (1, 9):
                out.append("b")
        out.append(f"{a0}:{w0}-{a1}:{w1}")
    layout[p] = out

# A surah starting at the top of a page has its header at the bottom of the previous page.
for p in range(3, 605):
    if len(layout[p]) > 15 and layout[p][0].startswith("h") and len(layout[p - 1]) < 15:
        layout[p - 1].append(layout[p].pop(0))

bad = [p for p in range(3, 605) if len(layout[p]) != 15]
assert not bad, bad
with open(os.path.join(root, "app/src/main/assets/layout.tsv"), "w", encoding="utf-8") as f:
    for p in range(1, 605):
        f.write(f"{p}\t{';'.join(layout[p])}\n")
print("ok")
