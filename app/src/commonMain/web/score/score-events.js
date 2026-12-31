// Turns a score loaded in a Verovio toolkit into the events that the follower
// matches: the notes that start at the same time, in the order that they are
// played. The score view uses this, and so does
// testdata/tools/score-events.mjs, which writes the events of the test scores
// for the engine tests.

// Returns { events, held, barBeats, barStarts, tempos, tempoBeat }:
//
// - events: [{ beat, bar, notes: [{ id, pitch, beats }] }]. The beat counts
//   quarter notes from the start of the playing, and the bar is the written
//   bar, counted from 1. The beats of a note tell how long it sounds, with the
//   notes that are tied to it. Rests are left out, and so are notes that a tie
//   continues, because the player doesn't strike them again.
// - held: [{ id, pitch, bar, beats }], the notes that a tie continues, with the
//   beat of each pass.
// - barBeats: a map from the number of each bar to the beats where its passes
//   start.
// - barStarts: the beats where the bars start, in the order that they are
//   played.
// - tempos and tempoBeat: see scoreTempos().
//
// When a repeat plays a bar again, its notes come again as new events with the
// same IDs. So an ID doesn't identify an event, but its index does.
function scoreEvents(toolkit) {
  const timemap = toolkit.renderToTimemap({
    includeMeasures: true,
    includeRests: false,
  });
  const mei = toolkit.getMEI();
  // Verovio keeps each tie as a <tie> element that points to the notes it joins.
  // The timemap lists the note at the end as a new onset. This maps it to the
  // note at the start.
  const tieStarts = new Map();
  for (const [, tie] of mei.matchAll(/<tie\b([^>]*)/g)) {
    const end = attribute(tie, "endid");
    if (end)
      tieStarts.set(end.slice(1), (attribute(tie, "startid") || "").slice(1));
  }
  const barNumbers = new Map();
  for (const measure of mei.matchAll(/<measure\b[^>]*\bxml:id="([^"]+)"/g))
    barNumbers.set(measure[1], barNumbers.size + 1);
  const events = [];
  const held = new Map();
  const barBeats = new Map();
  const measures = [];
  // The latest struck note that sounds at each written note. A tied note shares
  // it with the note at the start of the tie.
  const struck = new Map();
  let bar = 1;
  for (const entry of timemap) {
    if (entry.measureOn) {
      bar = barNumbers.get(writtenId(entry.measureOn)) || bar;
      barBeats.set(bar, [...(barBeats.get(bar) || []), entry.qstamp]);
      measures.push({ id: writtenId(entry.measureOn), beat: entry.qstamp });
    }
    for (const playedId of entry.off || []) {
      const strike = struck.get(writtenId(playedId));
      if (strike) strike.note.beats = roundBeats(entry.qstamp - strike.beat);
    }
    const notes = [];
    for (const playedId of entry.on || []) {
      const midi = toolkit.getMIDIValuesForElement(playedId);
      if (!midi || typeof midi.pitch !== "number" || midi.pitch <= 0) continue;
      const note = { id: writtenId(playedId), pitch: midi.pitch };
      if (!tieStarts.has(note.id)) {
        note.beats = 0;
        notes.push(note);
        struck.set(note.id, { note, beat: entry.qstamp });
        continue;
      }
      if (held.has(note.id)) held.get(note.id).beats.push(entry.qstamp);
      else held.set(note.id, { ...note, bar, beats: [entry.qstamp] });
      // After a jump into the middle of a tie, the note at its start ended long
      // ago, or hasn't sounded at all.
      const strike = struck.get(tieStarts.get(note.id));
      const continues =
        strike && strike.beat + strike.note.beats > entry.qstamp - 0.01;
      if (continues) struck.set(note.id, strike);
      else struck.delete(note.id);
    }
    if (notes.length > 0) events.push({ beat: entry.qstamp, bar, notes });
  }
  return {
    events,
    held: [...held.values()],
    barBeats,
    barStarts: measures.map(({ beat }) => roundBeats(beat)),
    ...scoreTempos(mei, measures),
  };
}

// Returns { tempos, tempoBeat } for the measures in the order that they are
// played, [{ id, beat }]:
//
// - tempos: [{ beat, bpm }], the tempo from each beat on, in quarter notes per
//   minute. The music before the first tempo of the score has that tempo too.
//   The list is empty if the score has no tempo.
// - tempoBeat: how many quarter notes long the beat of the first tempo mark is,
//   such as 1.5 for a dotted quarter note. It's null if the score has no tempo,
//   or prints none.
//
// The timemap has tempos too, but Verovio 6.5.0 applies a change in the middle
// of a bar to the whole bar, keeps the old tempo after a jump back, and uses 120
// when the score has no tempo.
function scoreTempos(mei, measures) {
  const changes = new Map();
  let first = null;
  let current = null;
  let meterUnit = 4;
  let measure = null;
  for (const [, tag, attributes] of mei.matchAll(
    /<(measure|meterSig|tempo)\b([^>]*)/g,
  )) {
    if (tag === "meterSig") {
      meterUnit = Number(attribute(attributes, "unit")) || meterUnit;
    } else if (tag === "measure") {
      // The bar starts with the tempo that is in force here in the written
      // order, so a jump back returns to the tempo of that place.
      measure = [{ at: 0, bpm: current }];
      changes.set(attribute(attributes, "xml:id"), measure);
    } else if (measure) {
      const unit = 4 / Number(attribute(attributes, "mm.unit") || 4);
      const dots = Number(attribute(attributes, "mm.dots") || 0);
      const beat = unit * (2 - 1 / 2 ** dots);
      const printed = Number(attribute(attributes, "mm"));
      const bpm =
        Number(attribute(attributes, "midi.bpm")) || printed * beat || 0;
      if (bpm <= 0) continue;
      if (!first) first = { bpm, beat: printed > 0 ? beat : null };
      const place = Number(attribute(attributes, "tstamp") || 1) - 1;
      measure.push({ at: (Math.max(0, place) * 4) / meterUnit, bpm });
      current = bpm;
    }
  }
  if (!first) return { tempos: [], tempoBeat: null };

  const tempos = [];
  for (const { id, beat } of measures)
    for (const { at, bpm } of changes.get(id).sort((a, b) => a.at - b.at)) {
      const tempo = { beat: roundBeats(beat + at), bpm: bpm || first.bpm };
      if (tempos.length > 0 && tempos[tempos.length - 1].beat === tempo.beat)
        tempos.pop();
      if (tempos.length === 0 || tempos[tempos.length - 1].bpm !== tempo.bpm)
        tempos.push(tempo);
    }
  return { tempos, tempoBeat: first.beat };
}

// Drops the noise of the sums, such as 0.33333299999999916.
function roundBeats(beats) {
  return Math.round(beats * 1e6) / 1e6;
}

function attribute(attributes, name) {
  const match = attributes.match(new RegExp(`(?:^|\\s)${name}="([^"]*)"`));
  return match ? match[1] : null;
}

// From the second pass of a repeat on, the timemap adds an ending such as
// "-rend2" to the IDs. The rendered page has only the ID without the ending.
function writtenId(id) {
  return id.replace(/-rend\d+$/, "");
}

// Returns a map from the ID of each note to { step, key, staff }: the letter
// of the written note, the number of sharps in the key signature at the note,
// with flats as a negative number, and the number of the staff it's drawn on.
//
// It reads the tags of the MEI with a regular expression, because the tool
// that writes the test data runs in Node, which has no XML parser.
function noteDetails(mei) {
  const details = new Map();
  const keys = new Map();
  let keyOfAll = 0;
  let staffDef = null;
  let staff = 1;
  let chordStaff = null;
  const tags = /<(\/?)(staffDef|staff|chord|note|keySig)\b([^>]*?)(\/?)>/g;
  for (const [, closing, name, attributes, empty] of mei.matchAll(tags)) {
    const opens = !closing && !empty;
    if (name === "staffDef")
      staffDef = opens ? Number(attribute(attributes, "n")) : null;
    else if (name === "staff" && opens)
      staff = Number(attribute(attributes, "n"));
    else if (name === "chord")
      chordStaff = opens ? attribute(attributes, "staff") : null;
    else if (name === "keySig" && !closing) {
      const [, count, sign] =
        (attribute(attributes, "sig") || "0").match(/^(\d+)([sf]?)$/) || [];
      const key = Number(count || 0) * (sign === "f" ? -1 : 1);
      if (staffDef !== null) keys.set(staffDef, key);
      else {
        keys.clear();
        keyOfAll = key;
      }
    } else if (name === "note" && !closing) {
      // A note can sit on the other staff than the rest of its voice.
      const own = attribute(attributes, "staff") || chordStaff;
      details.set(attribute(attributes, "xml:id"), {
        step: attribute(attributes, "pname"),
        key: keys.has(staff) ? keys.get(staff) : keyOfAll,
        staff: own ? Number(own) : staff,
      });
    }
  }
  return details;
}
