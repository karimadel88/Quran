import re
DIAC = re.compile(r'[ؐ-ًؚ-ٰٟۖ-ۭـ‌-‏]')
CONNECT = r'(?:عن|سمعت|سمع|ان|انه|حدثني|حدثتني|اخبرني|اخبرتني|حدثنا|اخبرنا)'
HONOR = r'رض[يى]\s*الله\s*عن(?:ه|ها|هما|هم)'
PROPHET = r'(?:عن النبي|عن رسول الله|سمعت رسول الله|سمعت النبي|ان رسول الله|ان النبي|قال رسول الله|قال النبي|كان النبي|كان رسول الله|قال لي رسول الله|قال لي النبي|رسول الله صلى الله عليه وسلم|النبي صلى الله عليه وسلم)'

def _strip(text):
    """Text without diacritics plus a map from each kept char to its index in the original."""
    out, idx = [], []
    for i, c in enumerate(text):
        if DIAC.match(c):
            continue
        c = {'أ': 'ا', 'إ': 'ا', 'آ': 'ا', 'ٱ': 'ا'}.get(c, c)
        out.append(c); idx.append(i)
    return ''.join(out), idx

def matn_start(text):
    """Index in `text` where the narration from the companion begins (at its connector word), or None."""
    s, idx = _strip(text)
    anchors = [m.start() for m in (re.search(HONOR, s), re.search(PROPHET, s)) if m]
    if not anchors:
        return None
    p = min(anchors)
    starts = [m.start(1) for m in re.finditer(r'(?:^|[\s،,:])(' + CONNECT + r')\s', s[:p])]
    if not starts:
        return None
    return idx[starts[-1]]
