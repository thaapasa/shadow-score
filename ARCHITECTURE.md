# Architecture

This document describes the planned parts of Shadow Score and how the follower
works. There is no code yet, so everything here is a plan. For the requirements,
see [specs/README.md](specs/README.md). For the UI design, see
[design/ShadowScore/README.md](design/ShadowScore/README.md).

## Overview

The app has a native shell for each platform, a score view, and a follower
engine. The first shell is the iPad app:

```
┌──────────────────────────────────────────────┐
│ iPad app (Swift + SwiftUI)                   │
│  • MIDI connection (CoreMIDI, USB/Bluetooth) │
│  • File import (share sheet / Files app)     │
│  • Keyboard popup, score bar, settings       │
│  • Session recorder (saves played MIDI)      │
│                                              │
│  ┌────────────────────┐  ┌─────────────────┐ │
│  │ Score view         │  │ Follower engine │ │
│  │ Verovio in a       │◄─┤ (pure module,   │ │
│  │ WKWebView: Music-  │  │ no UI; Rust via │ │
│  │ XML → SVG, ID per  │  │ UniFFI, or      │ │
│  │ note for highlights│  │ Swift)          │ │
│  └────────────────────┘  └─────────────────┘ │
└──────────────────────────────────────────────┘
```

- **The app shell** connects to the piano over MIDI, imports score files, shows
  the keyboard popup, the score bar, and the settings, and records each session
  as a MIDI file. On the iPad, it uses Swift, SwiftUI, and CoreMIDI. An Android
  app would have its own shell.
- **The score view** renders the score. The follower tells it which notes to
  mark as hits or misses.
- **The follower engine** matches the notes you play against the score.

## Repository layout

The layout lets an iPad app and an Android app share the engine and the test
data:

- `engine/`: the follower engine, with its tests.
- `apps/ios/`: the iPad app.
- `apps/android/`: the Android app, if it gets built.
- `testdata/`: test scores and recorded practice sessions.
- `design/`: the UI design, as a Brilliant project.

Apart from `design/`, none of these directories exist yet.

## Follower engine

The follower engine is a pure module with no UI. Its input is the note events of
the score and the MIDI notes that come in from the piano. Its output is the
current position in the score, a hit or a miss for each note, and tempo data.
Because it has no UI, tests can run it against recorded MIDI files.

There are two options for the language:

- **Rust with UniFFI**, the preferred option. An Android app could use the same
  engine later, and the owner already uses Rust.
- **Plain Swift**, which is simpler if the app only ever targets the iPad.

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

The first version runs Verovio inside a `WKWebView`, which is the fastest way to
get it working. Compiling the Verovio C++ library into the app is a cleaner
option for later. [OpenSheetMusicDisplay](https://opensheetmusicdisplay.org) is
an alternative to Verovio.

## Key signature hint

For each note, MusicXML stores the pitch that you play (the step and the
alteration) and whether the score prints an accidental. The app can therefore
compute a hint such as "on the F line, but you play F♯" from the file alone.

## Testing

The app records every practice session as MIDI from the first version on. When
the follower gets lost, the recording of that session and the score become a
regression test for the engine: fix the engine against the recording, and keep
the test in the suite.
