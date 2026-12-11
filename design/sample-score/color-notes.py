"""Turn a Verovio SVG into an SVG that Brilliant can import, with the played
notes colored as hits and misses.

Usage: python3 color-notes.py IN.svg INK HIT MISS BAR ONSET OUT.svg [strip]
       [--staff COLOR] [--track COLOR]

BAR and ONSET give the current position: the notes before the ONSET-th
distinct note start (counted from 0) in bar BAR count as played. Bar 1 and
onset 0 give a score that nobody has played yet. MISSES lists the played notes
that show as misses.

The colors fade as the player moves on, so that the score keeps the look of
black on white. The last HOLD note starts show the full color. Over the next
FADE note starts, the color fades toward the ink and keeps FLOOR of the color,
so that an old hit or miss still shows faintly.

With "strip", the notes turn back to ink right after they are played, and a
strip above each line shows the result instead: the played part of each bar in
the hit color, with a tick in the miss color above each missed note.

--staff draws the staff lines and the bar lines in a color of their own,
lighter than the ink. The ledger lines stay in the ink, with the notes.
--track sets the color of the strip for the bars not played yet.

Brilliant can't read <use> references or nested <svg> elements, so the script
copies the glyphs in place and writes the whole SVG on one line.
"""
import argparse, copy, re, json
import xml.etree.ElementTree as ET
NS = 'http://www.w3.org/2000/svg'; ET.register_namespace('', NS); q = lambda t: '{%s}%s' % (NS, t)
ap = argparse.ArgumentParser()
for a in ('src', 'ink', 'hit', 'miss'): ap.add_argument(a)
ap.add_argument('bar', type=int); ap.add_argument('onset', type=int); ap.add_argument('out')
ap.add_argument('mode', nargs='?', choices=['strip'])
ap.add_argument('--staff', help='color of the staff lines and the bar lines')
ap.add_argument('--track', default='#E4E2DD', help='color of the strip of the bars not played yet')
args = ap.parse_args()
INK, HIT, MISS = args.ink, args.hit, args.miss
CUR_MEASURE, CUR_INDEX = args.bar, args.onset  # index of the distinct onset x in the measure that is current
MISSES = {(6,1,2), (11,1,1), (18,1,3), (20,2,0)}  # (measure, staff, note ordinal)
HOLD, FADE, FLOOR = 4, 10, 0.45
STRIP = args.mode == 'strip'
if STRIP: HOLD, FADE, FLOOR = 1, 2, 0.0
TRACK = args.track
root = ET.parse(args.src).getroot()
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
bars = []  # (bar number, measure element, note starts)
miss_x = []
info = {}
start = 0  # global index of the first note start of the measure
for mi, meas in enumerate([e for e in root.iter(q('g')) if e.get('class') == 'measure'], start=1):
    staves = [e for e in meas if e.get('class') == 'staff']
    onsets = sorted({round(notex(n)[0]) for st in staves for n in st.iter(q('g')) if n.get('class') == 'note'})
    if mi == CUR_MEASURE: current = start + CUR_INDEX
    bars.append((mi, meas, onsets))
    for si, st in enumerate(staves, start=1):
        notes = [n for n in st.iter(q('g')) if n.get('class') == 'note']
        for ni, n in enumerate(notes):
            x = round(notex(n)[0])
            if mi < CUR_MEASURE or (mi == CUR_MEASURE and onsets.index(x) < CUR_INDEX):
                played.append((n, start + onsets.index(x), MISS if (mi, si, ni) in MISSES else HIT))
                if (mi, si, ni) in MISSES: miss_x.append((mi, x))
            if mi == CUR_MEASURE and onsets.index(x) == CUR_INDEX: info.setdefault('current', []).append(notex(n))
    start += len(onsets)
color = {n: mix(INK, c, strength(current - idx)) for n, idx, c in played}
def paint(e, c):
    for x in e.iter():
        if x.tag in (q('path'), q('polygon'), q('rect'), q('ellipse'), q('polyline')):
            x.set('fill', c); x.set('stroke', c if x.get('stroke-width') else 'none')
paint(root, INK)
if args.staff:
    for g in root.iter(q('g')):
        # The staff lines, and the line that joins the staves at the start of each line.
        if g.get('class') in ('staff', 'system'): lines = [p for p in g if p.tag == q('path')]
        elif g.get('class') == 'barLine': lines = list(g.iter(q('path')))
        else: continue
        for p in lines: p.set('fill', args.staff); p.set('stroke', args.staff)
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
if STRIP:
    U = 1 / k  # SVG units per pixel
    margin = [e for e in root.iter(q('g')) if e.get('class') == 'page-margin'][0]
    def rect(x, y, w, h, c):
        ET.SubElement(margin, q('rect'), {'x': f'{x:g}', 'y': f'{y:g}', 'width': f'{w:g}', 'height': f'{h:g}',
                                          'rx': f'{h / 2:g}', 'fill': c, 'stroke': 'none'})
    systems = [e for e in root.iter(q('g')) if e.get('class') == 'system']
    first_bars = {[m for m in sy.iter(q('g')) if m.get('class') == 'measure'][0] for sy in systems}
    SH, GAP = 6 * U, 3 * U
    for mi, meas, onsets in bars:
        staff = [e for e in meas if e.get('class') == 'staff'][0]
        line = [p for p in staff if p.tag == q('path')][0].get('d')
        x0, top, x1 = [float(v) for v in re.match(r'M(-?[\d.]+) (-?[\d.]+) L(-?[\d.]+)', line).groups()]
        if meas in first_bars: x0 = onsets[0] - 6 * U
        y = top - 28 * U
        left, right = x0 + GAP, x1 - GAP
        rect(left, y, right - left, SH, TRACK)
        if mi < CUR_MEASURE: rect(left, y, right - left, SH, HIT)
        elif mi == CUR_MEASURE and CUR_INDEX > 0: rect(left, y, onsets[CUR_INDEX] - 4 * U - left, SH, HIT)
        for m, x in miss_x:
            if m == mi: rect(x + 6 * U - 3 * U, y - 3 * U, 6 * U, SH + 6 * U, MISS)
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
open(args.out, 'w').write(out)
print(json.dumps({'W': W, 'H': H, 'k': k, 'current': info.get('current'), 'bytes': len(out)}))
