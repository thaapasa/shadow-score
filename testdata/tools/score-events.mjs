// Writes the follower events of a score, for the engine tests.
// Usage: node score-events.mjs SCORE.musicxml OUT...
//
// The ending of each output file tells what to write:
//
// - .events.txt: each line is one event: the beat, the bar, and the notes as
//   pitch:id:beats. The beats tell how long the note sounds. The IDs come from
//   Verovio, seeded so that they stay the same from run to run.
// - .notes.txt: each line is one note of the events: the pitch, the letter, the
//   number of sharps in the key signature, and the staff. The tests of the note
//   inspector read it.
// - .tempos.txt: the first line is the length of the beat that the first tempo
//   mark counts, in quarter notes. Each line after it is one tempo: the beat
//   that it starts from, and the quarter notes per minute.
import createVerovioModule from "verovio/wasm";
import { VerovioToolkit } from "verovio/esm";
import fs from "fs";
import path from "path";
import { fileURLToPath } from "url";

const [, , input, ...outputs] = process.argv;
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
const { events, tempos, tempoBeat } = scoreEvents(toolkit);
const writers = {
  ".events.txt": () =>
    events.map(({ beat, bar, notes }) =>
      [beat, bar, ...notes.map((n) => `${n.pitch}:${n.id}:${n.beats}`)].join(
        " ",
      ),
    ),
  ".notes.txt": () => {
    const details = noteDetails(toolkit.getMEI());
    return events
      .flatMap((event) => event.notes)
      .map(({ id, pitch }) => {
        const { step, key, staff } = details.get(id);
        return `${pitch} ${step} ${key} ${staff}`;
      });
  },
  ".tempos.txt": () => [
    tempoBeat,
    ...tempos.map(({ beat, bpm }) => `${beat} ${bpm}`),
  ],
};
for (const output of outputs) {
  const ending = Object.keys(writers).find((e) => output.endsWith(e));
  if (!ending) throw new Error(`Unknown output ${output}`);
  fs.writeFileSync(output, `${writers[ending]().join("\n")}\n`);
}
