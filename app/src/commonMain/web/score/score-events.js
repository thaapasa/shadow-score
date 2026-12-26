// Turns a score loaded in a Verovio toolkit into the events that the follower
// matches: the notes that start at the same time, in the order of the score.
// The score view uses this, and so does testdata/tools/score-events.mjs, which
// writes the events of the test scores for the engine tests.

// Returns [{ beat, bar, notes: [{ id, pitch }] }]. The beat counts quarter
// notes from the start, and the bars count from 1. Rests are left out, and so
// are notes that a tie continues, because the player doesn't strike them again.
function scoreEvents(toolkit) {
  const timemap = toolkit.renderToTimemap({
    includeMeasures: true,
    includeRests: false,
  });
  // Verovio keeps each tie as a <tie> element that points to the note it ends
  // on. The timemap lists that note as a new onset.
  const tieEnds = new Set();
  for (const tie of toolkit.getMEI().matchAll(/<tie\b[^>]*\bendid="#([^"]+)"/g))
    tieEnds.add(tie[1]);
  const events = [];
  let bar = 0;
  for (const entry of timemap) {
    if (entry.measureOn) bar++;
    const notes = [];
    for (const id of entry.on || []) {
      if (tieEnds.has(id)) continue;
      const midi = toolkit.getMIDIValuesForElement(id);
      if (!midi || typeof midi.pitch !== "number" || midi.pitch <= 0) continue;
      notes.push({ id, pitch: midi.pitch });
    }
    if (notes.length > 0)
      events.push({ beat: entry.qstamp, bar: Math.max(bar, 1), notes });
  }
  return events;
}
