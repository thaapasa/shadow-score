"""Turn a Verovio SVG into an SVG that Brilliant can import, with the played
notes colored as hits and misses.

Usage: python3 color-notes.py IN.svg INK HIT MISS BAR ONSET OUT.svg

BAR and ONSET give the current position: the notes before the ONSET-th
distinct note start (counted from 0) in bar BAR count as played. Bar 1 and
onset 0 give a score that nobody has played yet. MISSES lists the played notes
that show as misses.

The colors fade as the player moves on, so that the score keeps the look of
black on white. The last HOLD note starts show the full color. Over the next
FADE note starts, the color fades toward the ink and keeps FLOOR of the color,
so that an old hit or miss still shows faintly. Brilliant can't read <use> references or nested <svg>
elements, so the script copies the glyphs in place and writes the whole SVG on
one line.
"""
import copy, re, sys, json
import xml.etree.ElementTree as ET
NS = 'http://www.w3.org/2000/svg'; ET.register_namespace('', NS); q = lambda t: '{%s}%s' % (NS, t)
INK, HIT, MISS = sys.argv[2], sys.argv[3], sys.argv[4]
CUR_MEASURE = int(sys.argv[5]); CUR_INDEX = int(sys.argv[6])  # index of the distinct onset x in the measure that is current
MISSES = {(6,1,2), (11,1,1), (18,1,3), (20,2,0)}  # (measure, staff, note ordinal)
HOLD, FADE, FLOOR = 4, 10, 0.45
root = ET.parse(sys.argv[1]).getroot()
parent = {c: p for p in root.iter() for c in p}
defs = {}
for d in root.iter(q('defs')):
    for g in d: defs[g.get('id')] = g
for e in list(root.iter()):
    if e.tag in (q('style'), q('text'), q('defs')): parent[e].remove(e)
# flatten <use>
for u in list(root.iter(q('use'))):
    ref = u.get('href') or u.get('{http://www.w3.org/1999/xlink}href')
    g = ET.Element(q('g'), {'transform': u.get('transform', '')})
    for c in defs[ref[1:]]: g.append(copy.deepcopy(c))
    p = parent[u]; i = list(p).index(u); p.remove(u); p.insert(i, g)
parent = {c: p for p in root.iter() for c in p}
# nested svg -> g with scale
inner = [e for e in root if e.tag == q('svg')][0]
vb = [float(v) for v in inner.get('viewBox').split()]; ovb = [float(v) for v in root.get('viewBox').split()]
inner.tag = q('g'); k = ovb[2] / vb[2]
for a in list(inner.attrib): del inner.attrib[a]
inner.set('transform', f'scale({k})')
W, H = ovb[2], ovb[3]
root.attrib.clear(); root.set('viewBox', f'0 0 {W:g} {H:g}'); root.set('width', f'{W:g}'); root.set('height', f'{H:g}')
# measures and notes
def notex(n):
    for gg in n.iter(q('g')):
        m = re.match(r'translate\((-?[\d.]+),\s*(-?[\d.]+)\)', gg.get('transform', ''))
        if m: return float(m.group(1)), float(m.group(2))
    return None
def mix(a, b, t):
    a, b = [int(a[i:i+2], 16) for i in (1, 3, 5)], [int(b[i:i+2], 16) for i in (1, 3, 5)]
    return '#%02X%02X%02X' % tuple(round(x + (y - x) * t) for x, y in zip(a, b))
def strength(age):
    if age <= HOLD: return 1.0
    return max(FLOOR, 1 - (age - HOLD) / FADE * (1 - FLOOR))
played = []  # (note, global onset index, color)
info = {}
start = 0  # global index of the first note start of the measure
for mi, meas in enumerate([e for e in root.iter(q('g')) if e.get('class') == 'measure'], start=1):
    staves = [e for e in meas if e.get('class') == 'staff']
    onsets = sorted({round(notex(n)[0]) for st in staves for n in st.iter(q('g')) if n.get('class') == 'note'})
    if mi == CUR_MEASURE: current = start + CUR_INDEX
    for si, st in enumerate(staves, start=1):
        notes = [n for n in st.iter(q('g')) if n.get('class') == 'note']
        for ni, n in enumerate(notes):
            x = round(notex(n)[0])
            if mi < CUR_MEASURE or (mi == CUR_MEASURE and onsets.index(x) < CUR_INDEX):
                played.append((n, start + onsets.index(x), MISS if (mi, si, ni) in MISSES else HIT))
            if mi == CUR_MEASURE and onsets.index(x) == CUR_INDEX: info.setdefault('current', []).append(notex(n))
    start += len(onsets)
color = {n: mix(INK, c, strength(current - idx)) for n, idx, c in played}
def paint(e, c):
    for x in e.iter():
        if x.tag in (q('path'), q('polygon'), q('rect'), q('ellipse'), q('polyline')):
            x.set('fill', c); x.set('stroke', c if x.get('stroke-width') else 'none')
paint(root, INK)
for n, c in color.items(): paint(n, c)
for b in [e for e in root.iter(q('g')) if e.get('class') == 'beam']:
    # A beam takes the color of its oldest note, and only when all its notes
    # are hits or all are misses.
    notes = [n for n in b.iter(q('g')) if n.get('class') == 'note']
    kinds = {c for n, idx, c in played if n in notes}
    if len(kinds) == 1 and all(n in color for n in notes):
        c = color[notes[0]]
        for x in b:
            if x.tag == q('polygon'): x.set('fill', c)
# drop ids/classes to keep it lean
for e in root.iter():
    for a in ('id', 'class', 'color', 'font-family', 'overflow'): e.attrib.pop(a, None)
out = ET.tostring(root, encoding='unicode').replace('ns0:', '').replace(':ns0', '')
out = re.sub(r'<desc>.*?</desc>', '', out)
# The tempo marking leaves two stray dots above the first line.
out = re.sub(r'<ellipse cx="1510" cy="(-540|0)"[^>]*/>', '', out)
out = re.sub(r'>\s+<', '><', out).replace('\n', ' ').strip()
# A transparent rectangle keeps the bounds of the SVG at its view box.
out = re.sub(r'(<svg[^>]*>)', r'\1<rect x="0" y="0" width="%g" height="%g" fill="#FFFFFF" fill-opacity="0" stroke="none"/>' % (W, H), out, count=1)
open(sys.argv[7], 'w').write(out)
print(json.dumps({'W': W, 'H': H, 'k': k, 'current': info.get('current'), 'bytes': len(out)}))
