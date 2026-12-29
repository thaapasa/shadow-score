// Turns a score loaded in a Verovio toolkit into the events that the follower
// matches: the notes that start at the same time, in the order that they are
// played. The score view uses this, and so does
// testdata/tools/score-events.mjs, which writes the events of the test scores
// for the engine tests.

// Returns { events, held, barBeats }:
//
// - events: [{ beat, bar, notes: [{ id, pitch }] }]. The beat counts quarter
//   notes from the start of the playing, and the bar is the written bar,
//   counted from 1. Rests are left out, and so are notes that a tie continues,
//   because the player doesn't strike them again.
// - held: [{ id, pitch, bar, beats }], the notes that a tie continues, with the
//   beat of each pass.
// - barBeats: a map from the number of each bar to the beats where its passes
//   start.
//
// When a repeat plays a bar again, its notes come again as new events with the
// same IDs. So an ID doesn't identify an event, but its index does.
function scoreEvents(toolkit) {
  const timemap = toolkit.renderToTimemap({
    includeMeasures: true,
    includeRests: false,
  });
  const mei = toolkit.getMEI();
  // Verovio keeps each tie as a <tie> element that points to the note it ends
  // on. The timemap lists that note as a new onset.
  const tieEnds = new Set();
  for (const tie of mei.matchAll(/<tie\b[^>]*\bendid="#([^"]+)"/g))
    tieEnds.add(tie[1]);
  const barNumbers = new Map();
  for (const measure of mei.matchAll(/<measure\b[^>]*\bxml:id="([^"]+)"/g))
    barNumbers.set(measure[1], barNumbers.size + 1);
  const events = [];
  const held = new Map();
  const barBeats = new Map();
  let bar = 1;
  for (const entry of timemap) {
    if (entry.measureOn) {
      bar = barNumbers.get(writtenId(entry.measureOn)) || bar;
      barBeats.set(bar, [...(barBeats.get(bar) || []), entry.qstamp]);
    }
    const notes = [];
    for (const playedId of entry.on || []) {
      const midi = toolkit.getMIDIValuesForElement(playedId);
      if (!midi || typeof midi.pitch !== "number" || midi.pitch <= 0) continue;
      const note = { id: writtenId(playedId), pitch: midi.pitch };
      if (!tieEnds.has(note.id)) notes.push(note);
      else if (held.has(note.id)) held.get(note.id).beats.push(entry.qstamp);
      else held.set(note.id, { ...note, bar, beats: [entry.qstamp] });
    }
    if (notes.length > 0) events.push({ beat: entry.qstamp, bar, notes });
  }
  return { events, held: [...held.values()], barBeats };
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
  const attribute = (attributes, name) => {
    const match = attributes.match(new RegExp(`(?:^|\\s)${name}="([^"]*)"`));
    return match ? match[1] : null;
  };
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
