#!/usr/bin/env python3
"""Builds app/src/main/assets/hadith.json: daily hadiths to memorize, in the order of Sahih al-Bukhari,
with the text taken from Sahih al-Bukhari itself.

Inputs
  1. HadeethEnc.com Arabic v1.8.0 (github.com/Younes12345698/hadeethenc-mirror, data/v1/hadeeths/ar-1.8.0.json.gz):
     explanation, word meanings, benefits, grade, takhrij — copied unedited.
  2. Sahih al-Bukhari, Arabic, standard (Fath al-Bari) numbering
     (github.com/fawazahmed0/hadith-api, editions/ara-bukhari.min.json): the text to memorize.

A hadith is kept only when Bukhari's own text is verified to be the same hadith:
  - at the number the encyclopedia cites, if >= 60% of the encyclopedia's quoted words are in Bukhari's text, or
  - otherwise at the best match found by searching all of Bukhari, if >= 80% of the words match.
Usage: python3 tools/build_hadith_data.py ar-1.8.0.json.gz ara-bukhari.min.json
"""
import collections, gzip, json, os, re, sys

sys.path.insert(0, os.path.dirname(__file__))
from hadith_matn import matn_start  # noqa: E402

enc = json.load(gzip.open(sys.argv[1]))
bukhari = json.load(open(sys.argv[2], encoding="utf-8"))["hadiths"]
fields = enc["fields"]
rows = [dict(zip(fields, r)) for r in enc["rows"]]
extra = enc["extra"]
cats = {c[0]: c[1] for c in (enc.get("categories") or [])}
REF = re.compile(r"صحيح البخاري[^\n]*?\(([\d\s\-–،,]+)\)\s*\.?\s*$", re.M)
DIAC = re.compile(r"[ؐ-ًؚ-ٰٟۖ-ۭـ‌-‏]")


def words(t):
    t = DIAC.sub("", t)
    t = re.sub("[إأآٱ]", "ا", t).replace("ى", "ي").replace("ة", "ه")
    return set(re.sub(r"[^ء-ي\s]", " ", t).split())


def quoted(t):
    q = re.findall(r"«([^»]+)»", t)
    return " ".join(q) if q else t


by_number = collections.defaultdict(list)
for h in bukhari:
    by_number[int(h["arabicnumber"])].append(h)
all_sets = [(int(h["arabicnumber"]), h, words(h["text"])) for h in bukhari]

items, stats = {}, collections.Counter()
for r in rows:
    e = extra.get(r["id"])
    ref = (e[0] if e else "") or ""
    m = REF.search(ref)
    if not m:
        continue
    cited = [int(x) for x in re.findall(r"\d+", m.group(1))]
    target = words(quoted(r["hadith_text"]))
    if len(target) < 5:
        stats["too short"] += 1
        continue
    best = max(((len(target & words(h["text"])) / len(target), n, h) for n in cited for h in by_number.get(n, [])),
               default=(0, None, None), key=lambda x: x[0])
    how = "cited"
    if best[0] < 0.6:
        best = max(((len(target & s) / len(target), n, h) for n, h, s in all_sets), key=lambda x: x[0])
        how = "search"
        if best[0] < 0.8:
            stats["not verified"] += 1
            continue
    score, number, bh = best
    stats[how] += 1
    if number in items:
        continue
    text = bh["text"].strip()
    start = matn_start(text)
    # Title: the Prophet's words (text after the first quotation mark) when long enough, else the narration start.
    clean = text.replace("‏", "")
    quote = clean.split('"', 2)[1].split() if '"' in clean else []
    if len(quote) >= 4:
        title = " ".join(quote[:18]) + (" …" if len(quote) > 18 else "")
    else:
        rest = text[start or 0:].split()
        title = " ".join(rest[:18]) + (" …" if len(rest) > 18 else "")
    items[number] = {
        "id": r["id"], "bukhari": number, "citedNums": cited, "numberVerifiedBy": how, "match": round(score, 2),
        "bukhariText": text, "matnStart": start, "title": title,
        "encText": r["hadith_text"], "explanation": r["explanation"], "meanings": r["word_meanings"],
        "benefits": r["benefits"], "grade": r["grade"], "takhrij": r["takhrij"], "reference": ref, "link": r["link"],
        "categories": [c for c in (cats.get(str(x), "") for x in (e[2] if e and len(e) > 2 else [])) if c],
    }

ordered = [items[k] for k in sorted(items)]
out = {
    "source": "HadeethEnc.com — موسوعة الأحاديث النبوية",
    "sourceUrl": "https://hadeethenc.com/ar",
    "version": enc["version"],
    "updated": enc["updated"],
    "info": enc["info"],
    "textSource": "صحيح البخاري (ترقيم فتح الباري) — github.com/fawazahmed0/hadith-api",
    "hadiths": ordered,
}
path = os.path.join(os.path.dirname(__file__), "..", "app", "src", "main", "assets", "hadith.json")
json.dump(out, open(path, "w", encoding="utf-8"), ensure_ascii=False)
print(len(ordered), "hadiths", dict(stats), "with companion start:", sum(1 for h in ordered if h["matnStart"] is not None))
