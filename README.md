# Shadow Score

A native tablet app for piano practice. Shadow Score shows sheet music and
follows your playing, instead of making you follow a timer.

- You play from the sheet music on the tablet. The app listens to your digital
  piano through MIDI.
- Notes you play light up as **hit** or **missed**. A wrong or skipped note is a
  miss, and you keep playing.
- A **score bar** shows how accurately and how evenly in tempo you play.
- **No timer or wait mode.** While you practice a score, the app never stops you
  or pushes you along. It follows you.
- **Scrolling score.** The score scrolls as you play, with the line you're on in
  the middle of the screen. There are no pages to turn.
- **Playback.** Hear what the score should sound like: the app plays it on your
  piano from where you are, and highlights the notes. Without a piano, it plays
  on the tablet.
- **Practice tempo.** Slow the tempo down to practice a hard part, or turn on
  the metronome, which ticks on your piano or the tablet. The metronome only
  keeps time for you: the app still follows you.
- **Automatic relocation.** If you restart a hard part or jump somewhere else,
  the app finds where you are and keeps tracking from there.
- **Note inspector.** To see the name of a note and where it is on the keyboard,
  tap the note. The app takes the key signature into account, for example: "This
  note sits on the F line, but you play F♯ because of the key signature."
- **Score reading training.** Play the notes and chords that the app shows, as
  fast as you can read them. The levels go from single notes to chords in both
  hands, and the app keeps your high score for each one. This is the only mode
  that waits for the right notes and measures your time.

The name has a double meaning: the app _shadows_ your playing, and "score" is
both the sheet music and your hit rate.

## Status

The app opens MusicXML files, follows you over USB MIDI, and marks hits and
misses. It isn't complete yet. See [Roadmap](#roadmap) for what works and what
comes later.

## Platform

| Topic         | Decision                                                                                                                                |
| ------------- | --------------------------------------------------------------------------------------------------------------------------------------- |
| App type      | Native app, built with Kotlin Multiplatform and Compose Multiplatform                                                                   |
| Main device   | Samsung Galaxy Tab A11+                                                                                                                 |
| Second device | iPad Pro 11" (2nd generation, 2020), possibly later                                                                                     |
| Input         | MIDI only, from a digital piano. The owner's piano already works over MIDI with Simply Piano. The app has no microphone or audio input. |
| Scores        | MusicXML files that you download yourself and open in the app                                                                           |

The app starts on Android, for two reasons:

- A debug build stays installed on the tablet. On the iPad, a build installed
  with a free Apple ID stops working after 7 days, and the paid Apple Developer
  Program costs about €99 a year.
- An iPad app can only be built on a Mac with Xcode. Claude works in a Linux
  sandbox, where it can compile and test most of the Android app.

The engine and the screens are shared code, so that an iPad app can reuse them
later. See [ARCHITECTURE.md](ARCHITECTURE.md).

## How it compares to other apps

These apps were checked in December 2026:

- **Flowkey, Tomplay, and Piano Marvel:** their practice modes _wait_ for you to
  play the right note, so the app is in charge. That's the opposite of Shadow
  Score.
- **DeepPiano (iOS):** claims almost exactly this idea. It tolerates wrong
  notes, stays with you through repeats, and follows jumps. But it seems to use
  a microphone and PDF scores (its store page doesn't mention MIDI). The Pro
  version costs about $99 a year, and the app has a rating of 2.9/5 with reports
  that it won't open. It's worth trying anyway, for comparison.
- **SheetScroll (Android, iPad, and web):** follows your playing and finds your
  place again after you go back. It supports MIDI, and MuseScore and MusicXML
  files. But it's a page turner, and its store page doesn't mention feedback on
  each note.
- **Metronaut:** the accompaniment adapts to your tempo. The app is built around
  its own catalog.
- **SunScore and midipiano.app:** take your own MusicXML and give feedback over
  MIDI, but in the usual wait-mode style.

No app seems to do the whole combination well: a forgiving follower, visible
hits and misses with a tempo score, your own scores, MIDI input, and a keyboard
view that knows the key signature.

## Getting scores

Shadow Score opens MusicXML files. To get one:

1. Download the score as MusicXML from a site such as
   [MuseScore](https://musescore.com) or [OpenScore](https://openscore.cc).
2. Open the file with Shadow Score from the browser or the file manager, or pick
   it in Shadow Score. On the iPad, use the share sheet or the Files app.

The app doesn't log in to MuseScore or download from it:

- MuseScore.com has no public API. The old API was taken down after people used
  it to get around copyright.
- MuseScore has no OAuth login that a third-party app can use, and scraper tools
  break MuseScore's terms.

MuseScore limits what you can download. A basic account can download
public-domain and original scores. A PRO account can download most of the rest.
Nobody can download the "official" scores.

## Development

Install [mise](https://mise.jdx.dev), then install the project tools, which
include Java:

```sh
mise install
```

The tasks:

- `mise run test`: run the engine tests and the app tests on the Java virtual
  machine (JVM).
- `mise run build`: build the debug app.
- `mise run format`: format the docs, the config files, and the web code with
  Prettier.
- `mise run lint`: run the same checks as the continuous integration (CI)
  workflow: the format check and the tests.
- `mise run testdata`: write the events of the test scores again. See
  [Test scores](#test-scores).

### Project layout

- `engine/`: the follower engine. It's common Kotlin code with no platform or UI
  code, and its tests run on the JVM.
- `app/`: the shared app. The screens are in `commonMain`, the Android code is
  in `androidMain`, and the score view page is in `commonMain/web`.
- `androidApp/`: the Android app, with the activity and the manifest. Its build
  downloads Verovio and the piano samples from npm and bundles them with the
  app.
- `testdata/`: the test scores.

### Android builds

To build the app, you need the Android SDK. Android Studio installs it. To build
from the command line, set `ANDROID_HOME`, or put `sdk.dir` in
`local.properties`. A debug build doesn't need a Google developer account.

To install a build on the tablet:

1. On the tablet, turn on the developer options and USB debugging.
2. Connect the tablet to the computer with a USB cable, or pair it for wireless
   debugging.
3. Run the `androidApp` configuration in Android Studio, or run
   `./gradlew :androidApp:installDebug`.

The tablet has one USB-C port. While the piano is connected over USB, you can't
connect the computer or charge the tablet without a USB-C hub. Wireless
debugging avoids the problem.

The emulator has no MIDI input. To play notes without a piano, use the debug
keyboard: in a debug build, tap the keyboard button in the top bar of the player
screen. **Play next** plays the notes that the app expects next, and a key stays
down as long as you hold it. The training has the keyboard too, but a round that
you play on it doesn't change the high score.

The sandbox that Claude works in runs on ARM Linux. The tests and the debug
build work there, but the emulator doesn't.

### Test scores

The engine tests read the events of the scores in `testdata/`: the notes, their
lengths, and for some scores the tempos. The events come from Verovio, through
the same code that the score view uses, so that the tests match the app. After
you add a score or update Verovio, add the score to the `testdata` task in
`mise.toml`, and run `mise run testdata`.

### Testing with recordings

The app will record every practice session as a MIDI file. When the follower
gets lost, for example in bar 34, the recording of that session becomes a test:
fix the follower against the recording, and keep the recording in the test
suite. See [ARCHITECTURE.md](ARCHITECTURE.md#testing).

## Roadmap

The code is written by Claude, so the slow part is testing at the piano and the
rounds of feedback. The unticked requirements in [specs/](specs/README.md) hold
the details of the work that is left.

Done:

- **Scores:** open MusicXML and MXL files, keep them in a small library, and
  show them with Verovio as a score that scrolls as you play.
- **Piano:** receive notes and play them over USB MIDI.
- **Follower:** mark hits and misses, match both hands together, and follow
  repeats, D.S., and coda. After a jump or a restart, the follower finds you
  again.
- **Note inspector:** tap a note to see its name, its place on the keyboard, and
  what the key signature changes.
- **Playback and practice tempo:** listen to the score on the piano or the
  tablet, at a tempo that the app remembers for each score and each profile.
- **Metronome:** ticks on the piano or the tablet at the practice tempo, and in
  time with the music during playback. See [Tempo](specs/tempo.md).
- **Training:** read notes and chords against the clock, on 13 levels. See
  [Training](specs/training.md).
- **Profiles:** separate high scores, practice tempos, and language for each
  player. See [Profiles](specs/profiles.md).
- **Languages:** Finnish and English.

Later, in no fixed order:

- **Session recording:** record each session as MIDI, and share the recording.
  See [Sessions](specs/sessions.md).
- **Practicing one hand:** choose the right hand, the left hand, or both. See
  [Follower](specs/follower.md#practicing-one-hand).
- **Score bar:** show the hit rate and how evenly in tempo you play. See
  [Score bar](specs/score-bar.md).
- **Bluetooth MIDI:** connect the piano without a cable. See
  [MIDI input](specs/midi.md).

Optional: an iPad app that reuses the engine and the screens, practice
statistics, and Verovio compiled into the app.

### Next steps

1. Test the follower at the piano with jumps, restarts, and repeats. Note the
   bar where it gets lost.
2. Test the note inspector, playback, and the practice tempo on the tablet.
3. Test the training at the piano, and tune the target times and the cost of a
   mistake.
4. Test the profiles on the tablet: the keyboard in the name field, picking an
   image, and switching, clearing, and removing a profile.
5. Test the metronome at the piano. If the piano doesn't play the percussion
   sound over USB MIDI, replace it with a sound clip.
6. Test the tablet sound without a piano: how loud it is, whether it crackles,
   and how soon the play button turns on after the app starts. Then connect and
   disconnect the piano during playback and with the metronome on. To see the
   loading time, run `adb logcat -s TabletSound`.
7. Optional: try DeepPiano and SheetScroll for an evening, to see what works and
   what doesn't.

## Out of scope

- Microphone or audio input for acoustic pianos. That would be a separate and
  much harder project.
- Logging in to MuseScore or downloading from it in the app.
- PDF or photo scores. These would need optical music recognition.

## Credits

The piano sound of the tablet comes from the
[Salamander Grand Piano](https://archive.org/details/SalamanderGrandPianoV3) by
Alexander Holm, licensed under
[CC BY 3.0](https://creativecommons.org/licenses/by/3.0/). The app uses the
[Ogg version](https://www.npmjs.com/package/@audio-samples/piano-velocity8) by
Jan Forst. It shortens the samples, and changes their pitch to play the notes
between them.

## Documentation

- [ARCHITECTURE.md](ARCHITECTURE.md): the parts of the app and how the follower
  works.
- [specs/README.md](specs/README.md): the requirements, one file per area of the
  app.
- [GLOSSARY.md](GLOSSARY.md): the musical terms and the names of the parts of
  the app.
