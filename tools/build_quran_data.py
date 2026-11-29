#!/usr/bin/env python3
"""Builds app/src/main/assets/quran.tsv and surahs.tsv from fawazahmed0/quran-api data
(Tanzil Uthmani Hafs text + Madani 604-page mapping).

Usage: python3 tools/build_quran_data.py <dir with ara-quranuthmanihaf.json, ara-quransimple.json, info.json>
"""
import json, os, sys

src = sys.argv[1]
out = os.path.join(os.path.dirname(__file__), "..", "app", "src", "main", "assets")
info = json.load(open(os.path.join(src, "info.json"), encoding="utf-8"))
uth = json.load(open(os.path.join(src, "ara-quranuthmanihaf.json"), encoding="utf-8"))["quran"]
smp = json.load(open(os.path.join(src, "ara-quransimple.json"), encoding="utf-8"))["quran"]
assert len(uth) == len(smp) == 6236

NAMES = """الفاتحة البقرة آل_عمران النساء المائدة الأنعام الأعراف الأنفال التوبة يونس هود يوسف الرعد إبراهيم الحجر النحل الإسراء الكهف مريم طه الأنبياء الحج المؤمنون النور الفرقان الشعراء النمل القصص العنكبوت الروم لقمان السجدة الأحزاب سبأ فاطر يس الصافات ص الزمر غافر فصلت الشورى الزخرف الدخان الجاثية الأحقاف محمد الفتح الحجرات ق الذاريات الطور النجم القمر الرحمن الواقعة الحديد المجادلة الحشر الممتحنة الصف الجمعة المنافقون التغابن الطلاق التحريم الملك القلم الحاقة المعارج نوح الجن المزمل المدثر القيامة الإنسان المرسلات النبأ النازعات عبس التكوير الانفطار المطففين الانشقاق البروج الطارق الأعلى الغاشية الفجر البلد الشمس الليل الضحى الشرح التين العلق القدر البينة الزلزلة العاديات القارعة التكاثر العصر الهمزة الفيل قريش الماعون الكوثر الكافرون النصر المسد الإخلاص الفلق الناس""".split()
NAMES = [n.replace("_", " ") for n in NAMES]
assert len(NAMES) == 114

def fix_tanween(text):
    """The source splits open-tanween words before their alef ("حُبࣰّ ا"); join them back."""
    out = []
    for w in text.split(" "):
        if out and out[-1][-1] in "\u08f0\u08f1" and w[0] in "اى":
            out[-1] += w
        else:
            out.append(w)
    return " ".join(out)

meta = {}
for c in info["chapters"]:
    for v in c["verses"]:
        meta[(c["chapter"], v["verse"])] = v

with open(os.path.join(out, "quran.tsv"), "w", encoding="utf-8") as f:
    for u, s in zip(uth, smp):
        k = (u["chapter"], u["verse"])
        m = meta[k]
        clean = lambda t: " ".join(t.replace("\t", " ").split())
        simple = clean(s["text"])
        if k[0] not in (1, 9) and k[1] == 1:
            words = simple.split(" ")
            assert words[0].startswith("بِسْمِ"), k
            simple = " ".join(words[4:])
        f.write(f"{k[0]}\t{k[1]}\t{m['page']}\t{m['juz']}\t{m['maqra']}\t{1 if m['sajda'] else 0}\t{fix_tanween(clean(u['text']))}\t{simple}\n")

with open(os.path.join(out, "surahs.tsv"), "w", encoding="utf-8") as f:
    for c in info["chapters"]:
        name = NAMES[c["chapter"] - 1]
        rev = "مكية" if c["revelation"] == "Mecca" else "مدنية"
        f.write(f"{c['chapter']}\t{name}\t{len(c['verses'])}\t{rev}\n")
print("ok")
