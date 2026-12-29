// Writes the follower events of a score, for the engine tests.
// Usage: node score-events.mjs SCORE.musicxml OUT.events.txt
//
// Each line of the output is one event: the beat, the bar, and the notes as
// pitch:id pairs. The IDs come from Verovio, seeded so that they stay the same
// from run to run.
import createVerovioModule from "verovio/wasm";
import { VerovioToolkit } from "verovio/esm";
import fs from "fs";
import path from "path";
import { fileURLToPath } from "url";

const [, , input, output] = process.argv;
const here = path.dirname(fileURLToPath(import.meta.url));
const source = fs.readFileSync(
  path.join(here, "../../app/src/commonMain/web/score/score-events.js"),
  "utf8",
);
const scoreEvents = new Function(`${source}; return scoreEvents;`)();

const toolkit = new VerovioToolkit(await createVerovioModule());
toolkit.setOptions({ xmlIdSeed: 1 });
if (!toolkit.loadData(fs.readFileSync(input, "utf8")))
  throw new Error(`Verovio can't read ${input}`);
const lines = scoreEvents(toolkit).events.map(
  (event) =>
    `${event.beat} ${event.bar} ${event.notes.map((n) => `${n.pitch}:${n.id}`).join(" ")}`,
);
fs.writeFileSync(output, `${lines.join("\n")}\n`);
