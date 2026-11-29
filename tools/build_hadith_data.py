#!/usr/bin/env python3
"""Builds app/src/main/assets/hadith.json: daily hadiths to memorize, in the order of Sahih al-Bukhari.

Source: HadeethEnc.com (موسوعة الأحاديث النبوية), Arabic v1.8.0, as mirrored unchanged at
github.com/Younes12345698/hadeethenc-mirror (data/v1/hadeeths/ar-1.8.0.json.gz).

Only hadiths whose own reference field cites "صحيح البخاري (...) (N)" are kept, ordered by that number N.
Texts are copied exactly (the source's terms forbid editing); the source's version block is kept.
Usage: python3 tools/build_hadith_data.py ar-1.8.0.json.gz
"""
import gzip, json, os, re, sys

d = json.load(gzip.open(sys.argv[1]))
fields = d["fields"]
rows = [dict(zip(fields, r)) for r in d["rows"]]
extra = d["extra"]
cats = {c[0]: c[1] for c in (d.get("categories") or [])}  # [id, title, count]
REF = re.compile(r"صحيح البخاري[^\n]*?\(([\d\s\-–،,]+)\)\s*\.?\s*$", re.M)

items = {}
for r in rows:
    e = extra.get(r["id"])
    ref = (e[0] if e else "") or ""
    m = REF.search(ref)
    if not m:
        continue
    nums = [int(x) for x in re.findall(r"\d+", m.group(1))]
    n = nums[0]
    cat_titles = [cats.get(str(c), "") for c in (e[2] if e and len(e) > 2 else [])]
    item = {
        "id": r["id"], "bukhari": n, "bukhariNums": nums, "title": r["title"], "text": r["hadith_text"],
        "explanation": r["explanation"], "meanings": r["word_meanings"], "benefits": r["benefits"],
        "grade": r["grade"], "takhrij": r["takhrij"], "reference": ref, "link": r["link"],
        "categories": [c for c in cat_titles if c],
    }
    # The same Bukhari hadith can appear twice (e.g. once from an-Nawawi's forty): keep the first entry.
    if n not in items:
        items[n] = item

ordered = [items[k] for k in sorted(items)]
out = {
    "source": "HadeethEnc.com — موسوعة الأحاديث النبوية",
    "sourceUrl": "https://hadeethenc.com/ar",
    "version": d["version"],
    "updated": d["updated"],
    "info": d["info"],
    "hadiths": ordered,
}
path = os.path.join(os.path.dirname(__file__), "..", "app", "src", "main", "assets", "hadith.json")
json.dump(out, open(path, "w", encoding="utf-8"), ensure_ascii=False)
print(len(ordered), "hadiths")
