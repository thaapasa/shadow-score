// Turns a score loaded in a Verovio toolkit into the events that the follower
// matches: the notes that start at the same time, in the order that they are
// played. The score view uses this, and so does
// testdata/tools/score-events.mjs, which writes the events of the test scores
// for the engine tests.

// Returns { events, held }:
//
// - events: [{ beat, bar, notes: [{ id, pitch }] }]. The beat counts quarter
//   notes from the start of the playing, and the bar is the written bar,
//   counted from 1. Rests are left out, and so are notes that a tie continues,
//   because the player doesn't strike them again.
// - held: [{ id, pitch, beat, bar }], the notes that a tie continues, from the
//   first time that each one is played.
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
  const bars = new Map();
  for (const measure of mei.matchAll(/<measure\b[^>]*\bxml:id="([^"]+)"/g))
    bars.set(measure[1], bars.size + 1);
  const events = [];
  const held = new Map();
  let bar = 1;
  for (const entry of timemap) {
    if (entry.measureOn) bar = bars.get(writtenId(entry.measureOn)) || bar;
    const notes = [];
    for (const playedId of entry.on || []) {
      const midi = toolkit.getMIDIValuesForElement(playedId);
      if (!midi || typeof midi.pitch !== "number" || midi.pitch <= 0) continue;
      const note = { id: writtenId(playedId), pitch: midi.pitch };
      if (!tieEnds.has(note.id)) notes.push(note);
      else if (!held.has(note.id))
        held.set(note.id, { ...note, beat: entry.qstamp, bar });
    }
    if (notes.length > 0) events.push({ beat: entry.qstamp, bar, notes });
  }
  return { events, held: [...held.values()] };
}

// From the second pass of a repeat on, the timemap adds an ending such as
// "-rend2" to the IDs. The rendered page has only the ID without the ending.
function writtenId(id) {
  return id.replace(/-rend\d+$/, "");
}
