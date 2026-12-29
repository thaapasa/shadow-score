// Writes the follower events of a score, for the engine tests.
// Usage: node score-events.mjs SCORE.musicxml OUT.events.txt [OUT.notes.txt]
//
// Each line of the output is one event: the beat, the bar, and the notes as
// pitch:id pairs. The IDs come from Verovio, seeded so that they stay the same
// from run to run.
//
// Each line of the optional notes file is one note of the events: the pitch,
// the letter, the number of sharps in the key signature, and the staff. The
// tests of the note inspector read it.
import createVerovioModule from "verovio/wasm";
import { VerovioToolkit } from "verovio/esm";
import fs from "fs";
import path from "path";
import { fileURLToPath } from "url";

const [, , input, output, notesOutput] = process.argv;
const here = path.dirname(fileURLToPath(import.meta.url));
const source = fs.readFileSync(
  path.join(here, "../../app/src/commonMain/web/score/score-events.js"),
  "utf8",
);
const { scoreEvents, noteDetails } = new Function(
  `${source}; return { scoreEvents, noteDetails };`,
)();

const toolkit = new VerovioToolkit(await createVerovioModule());
toolkit.setOptions({ xmlIdSeed: 1 });
if (!toolkit.loadData(fs.readFileSync(input, "utf8")))
  throw new Error(`Verovio can't read ${input}`);
const { events } = scoreEvents(toolkit);
const lines = events.map(
  (event) =>
    `${event.beat} ${event.bar} ${event.notes.map((n) => `${n.pitch}:${n.id}`).join(" ")}`,
);
fs.writeFileSync(output, `${lines.join("\n")}\n`);

if (notesOutput) {
  const details = noteDetails(toolkit.getMEI());
  const notes = events
    .flatMap((event) => event.notes)
    .map(({ id, pitch }) => {
      const { step, key, staff } = details.get(id);
      return `${pitch} ${step} ${key} ${staff}`;
    });
  fs.writeFileSync(notesOutput, `${notes.join("\n")}\n`);
}
