# Architecture

This document describes the planned parts of Shadow Score and how the follower
works. There is no code yet, so everything here is a plan. For the requirements,
see [specs/README.md](specs/README.md). For the UI design, see
[design/ShadowScore/README.md](design/ShadowScore/README.md).

## Overview

The app is a Kotlin Multiplatform project with Compose Multiplatform. Only the
Android target gets built for now, and an iPad target can follow. The app has a
shell, a score view, and a follower engine:

```
┌──────────────────────────────────────────────────┐
│ App (Kotlin, Compose Multiplatform)              │
│                                                  │
│  Shared code                                     │
│  • Library, player, note inspector, score bar,   │
│    settings                                      │
│  • Session recorder (saves played MIDI)          │
│                                                  │
│  Android code                                    │
│  • MIDI connection (android.media.midi,          │
│    USB and Bluetooth)                            │
│  • File import (open with, file picker)          │
│                                                  │
│  ┌──────────────────────┐  ┌───────────────────┐ │
│  │ Score view           │  │ Follower engine   │ │
│  │ Verovio in a         │◄─┤ Kotlin, common    │ │
│  │ WebView: MusicXML →  │  │ code only, no UI  │ │
│  │ SVG, ID per note for │  │                   │ │
│  │ highlights           │  │                   │ │
│  └──────────────────────┘  └───────────────────┘ │
└──────────────────────────────────────────────────┘
```

- **The app shell** connects to the piano over MIDI, imports score files, shows
  the screens, and records each session as a MIDI file. The screens are shared
  code. The MIDI connection and the file import are Android code. An iPad app
  would add its own versions of these with CoreMIDI and the Files app.
- **The score view** renders the score. The follower tells it which notes to
  mark as hits or misses.
- **The follower engine** matches the notes you play against the score.

## Repository layout

The layout lets an iPad app reuse the engine, the screens, and the test data:

- `engine/`: the follower engine, with its tests. It's a Kotlin Multiplatform
  module with common code only.
- `app/`: the Compose Multiplatform app. The shared code is in `commonMain`, and
  the Android code is in `androidMain`.
- `iosApp/`: the Xcode project of the iPad app, if it gets built.
- `testdata/`: test scores and recorded practice sessions.
- `design/`: the UI design, as a Brilliant project.

Apart from `design/`, none of these directories exist yet.

## Follower engine

The follower engine is a pure module with no UI. Its input is the note events of
the score and the MIDI notes that come in from the piano. Its output is the
current position in the score, a hit or a miss for each note, and tempo data.
Because it has no UI, tests can run it against recorded MIDI files.

The engine is in Kotlin, like the rest of the app. An iPad app can use it
through Kotlin Multiplatform, so the engine doesn't need a second language and a
foreign function interface. Its tests run on the Java virtual machine (JVM),
without a device.

### How the follower works

1. **Forgiving matching.** The engine treats the score as a sequence of note
   events, with each chord as one event. It lines up the notes you play against
   that sequence, and allows skipped notes, extra notes, and wrong notes. The
   candidate methods are an edit-distance alignment on note events, online
   dynamic time warping (DTW), and a hidden Markov model (HMM). The
   edit-distance alignment is good enough to start with, because MIDI gives
   exact pitches.
2. **Relocation after a jump.** The engine keeps a short window of the last 5–8
   notes you played and fuzzy-searches the whole score for it. It scores each
   candidate position and gives a small bonus to the position that continues
   from the current one. It jumps when another position clearly wins.
3. **Repeated passages.** Repeats and near-identical sections are ambiguous. The
   engine tracks several possible positions at once, with a small beam search or
   a particle filter. It commits to one position only when the music tells them
   apart.
4. **Tempo score.** The engine measures tempo against your own local tempo, not
   against a metronome. It estimates your current pace from the last few matched
   notes. Then it scores how closely each gap between two notes fits the written
   note lengths at that pace.
5. **Both hands.** The engine can match the two hands separately or together.
   The choice gets tuned in the follower robustness phase.

## Score view

[Verovio](https://www.verovio.org) turns MusicXML into SVG and gives every note
an element ID. With the IDs, the app can highlight a note and find the note that
the user tapped.

The first version runs the JavaScript build of Verovio inside a WebView, which
is the fastest way to get it working. Compiling the Verovio C++ library into the
app is a cleaner option for later.
[OpenSheetMusicDisplay](https://opensheetmusicdisplay.org) is an alternative to
Verovio.

## Key signature hint

For each note, MusicXML stores the pitch that you play (the step and the
alteration) and whether the score prints an accidental. The app can therefore
compute a hint such as "on the F line, but you play F♯" from the file alone.

## Testing

The app records every practice session as MIDI from the first version on. When
the follower gets lost, the recording of that session and the score become a
regression test for the engine: fix the engine against the recording, and keep
the test in the suite.
