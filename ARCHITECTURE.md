# Architecture

This document describes the parts of Shadow Score and how the follower works.
Some parts, such as the session recorder, aren't built yet. The
[roadmap](README.md#roadmap) lists them. For the requirements, see
[specs/README.md](specs/README.md). For the UI design, see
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
│  • Playback (plays the score)                    │
│  • Metronome (ticks at the practice tempo)       │
│  • Piano mixer (makes the sound of the tablet)   │
│  • Training (rounds of notes to read)            │
│                                                  │
│  Android code                                    │
│  • MIDI connection (android.media.midi,          │
│    USB and Bluetooth)                            │
│  • Tablet sound (decoder and audio output)       │
│  • File import (open with, file picker)          │
│  • Image picker (profile images)                 │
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

- **The app shell** connects to the piano over MIDI in both directions, imports
  score files, shows the screens, and records each session as a MIDI file. The
  screens are shared code. The MIDI connection, the audio output, the file
  import, and the image picker are Android code. An iPad app would add its own
  versions of these, such as with CoreMIDI and the Files app.
- **The score view** renders the score. The follower tells it which notes to
  mark as hits or misses.
- **The follower engine** matches the notes you play against the score.
- **Training** makes its own sheet music and shows it in the score view. It has
  rules of its own, and doesn't use the follower.

## Repository layout

The layout lets an iPad app reuse the engine, the screens, and the test data:

- `engine/`: the follower engine, with its tests. It's a Kotlin Multiplatform
  module with common code only. It also parses the raw MIDI bytes, so that an
  iPad app can reuse that too.
- `app/`: the shared part of the app, a Kotlin Multiplatform library. The
  screens are in `commonMain`, and the Android code is in `androidMain`. The
  score view page is in `commonMain/web`.
- `androidApp/`: the Android app, which holds the activity and the manifest. The
  Android Gradle plugin doesn't allow an Android app in a Kotlin Multiplatform
  module, so the app needs a module of its own.
- `iosApp/`: the Xcode project of the iPad app, if it gets built.
- `testdata/`: test scores and recorded practice sessions.
- `design/`: the UI design, as a Brilliant project.
- `assets/`: the source of the app icon, and the link preview images. See
  [assets/README.md](assets/README.md).

`iosApp/` doesn't exist yet.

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

The engine treats the score as a sequence of events. An event is all the notes
that start at the same time, in both hands. Two parts look at each played note:

- The **follower** keeps the position as the next event to play, and gives the
  verdicts. It looks only at the next few events, so it can color a note at
  once.
- The **locator** compares the latest notes with the whole score, and tells the
  follower when the player has jumped.

**Following.** The follower allows skipped, extra, and wrong notes. When a
played note belongs to one of the next few events, the follower skips ahead at
once if the player has already played part of the current chord, or if wrong
notes before it explain the skip. Otherwise it waits for one more note to
confirm the skip, so that a wrong note that happens to be in the next events
doesn't move the position.

**Relocation after a jump.** The locator keeps a score for every event, which
tells how well the latest notes fit if the player is there. A right note raises
the score, and a wrong note or a skipped event lowers it. Old notes fade out.
The follower moves when another place has a clearly higher score than its own.
In simulated playing, that takes about 8 notes in a place that sounds like no
other. A quicker reaction would cause more false jumps when the player makes
mistakes.

After a jump, the follower takes back the verdicts that it gave while it was
lost, and judges all the notes since the jump at the new place. It finds the
first of them by looking back until the notes stop fitting the new place without
many skips. If the player started the score again from the beginning, all the
old verdicts go away.

After the end of the score, three notes in a row that match its beginning start
it again, without the wait for a jump. One note isn't enough, because a later
part that the player goes back to often shares a note with the first chord.

**Repeated passages.** The passes of a repeat are the same written notes, so the
follower goes to the closest pass. If that is the wrong one, the notes after the
repeat show it. Passages that are written in different places but sound alike
are harder. The follower waits a few more notes for a difference. If there is
none, it goes to the passage that fits best, or to the closest one of those that
fit equally well. The locator keeps the scores of the other passages, so the
follower moves to the right one after the music differs. The wait is on trial,
and `Locator.findJump` has the whole rule.

**Limits.** The engine doesn't know which hand a note belongs to. When the
player practices one hand, the follower gets lost more often. The constants of
the locator come from simulated mistakes. Recorded sessions can give better
ones.

A later addition is a **tempo score**. The engine measures tempo against your
own local tempo, not against a metronome. It estimates your current pace from
the last few matched notes. Then it scores how closely each gap between two
notes fits the written note lengths at that pace.

## Score view

[Verovio](https://www.verovio.org) turns MusicXML into SVG and gives every note
an element ID. With the IDs, the app can highlight a note and find the note that
the user tapped.

The first version runs the JavaScript build of Verovio inside a WebView, which
is the fastest way to get it working. The page renders the score as one tall
SVG, places a card behind each line, colors the notes, moves the position
marker, and scrolls. The app and the page talk through JSON messages.

Starting the WebView and Verovio takes long, so the app keeps one WebView for
all scores and training rounds. It creates the WebView after the library is on
the screen, and the other screens only attach and detach it. The shared
`ScoreWebView` holds the rules for this, and each platform adds its own web
view:

- Each load has a number, and the page puts it in its messages. The app ignores
  the messages of earlier loads, such as a late tap on the previous score.
- The page learns its size with a delay after the WebView is attached. The app
  sends the size with the score, and the page waits for that size before it lays
  out the score.
- If Android ends the process that runs the page, the app creates a new WebView
  and loads the open score again. After a score that fails to load, the page
  starts again, because a crash in Verovio would break the scores after it too.

The page loads the score into Verovio once. To fit the lines to the screen, it
lays out the score at one scale, measures the lines, and lays it out again at
the final scale. The IDs of the notes stay the same.

The page has two layouts. A score breaks its lines where they fit, and about
three lines fit on the screen. A training round has the line breaks in its file,
and its notes are larger. Verovio keeps its options from one score to the next,
so each layout has to set every option that the other one changes.

A debug build logs how long each step of opening a score takes. To see the
times, run `adb logcat -s ScoreTiming`.

The follower gets its note events from Verovio too: the page reads the onsets
from Verovio's timemap and the pitch of each note from its MIDI values. The IDs
of the events are then the IDs of the rendered notes, and the app doesn't need a
MusicXML parser of its own. Verovio plays out the repeats, so the notes of a
repeated bar are in several events with the same IDs. The index of an event is
unique, but a note ID is not. Verovio also plays the D.S., D.C., and coda jumps,
if the file has them as `<sound>` data. If the file only prints the words,
Verovio plays straight through. The engine tests use events that
`testdata/tools/score-events.mjs` writes with the same code. Compiling the
Verovio C++ library into the app is a cleaner option for later.
[OpenSheetMusicDisplay](https://opensheetmusicdisplay.org) is an alternative to
Verovio.

The page also reads how long each note sounds, and the tempos of the score. The
length runs from the start of a note to its end in the timemap, over the ties.
The tempos come from the `<tempo>` elements of the MEI, which is Verovio's own
score format, and not from the timemap. Verovio 6.5.0 uses 120 in the timemap
when the score has no tempo, applies a change in the middle of a bar to the
whole bar, and keeps the old tempo after a jump back.

## Playback

`playbackSchedule` in the engine turns the events and the tempos of a score into
steps: which piano keys go up and down, and when. It lifts a key a moment before
the same key goes down again, because the piano wouldn't play the note
otherwise. `Playback` in the shared code walks through the steps and sends each
note to the piano or the tablet when it's due. See
[Tablet sound](#tablet-sound).

Three decisions shape it:

- Playback has a position of its own, and it never touches the follower. When it
  stops, the position, the colors, and the follower are as they were.
- It sends no notes ahead of time. A stop or a new tempo then takes effect right
  away, and there is nothing to take back. It runs on a thread of its own, so
  that drawing the score doesn't delay the notes.
- The code that plays also releases the keys, whatever ends it. It picks the
  output once, at the start, so the releases go where the presses went. When the
  piano connects or disconnects, playback stops. The app stops playback when it
  goes to the background, which is before it closes the connection to the piano.
  A release that comes too late would leave a note ringing.

The practice tempo is a percentage, which the library saves for each score and
each [profile](#profiles). The steps have the times of the written tempo, and
playback divides them by the percentage.

### Metronome

`Metronome` ticks in two ways:

- **While the player practices**, it ticks freely. It knows only the tempo of
  the place where the player is, so a new position can't shift the beat. When
  the tempo changes, the part of the beat that has passed stays passed.
- **During playback**, the beats are part of the steps of `playbackSchedule`,
  and `Playback` tells the metronome when to tick. The ticks and the notes then
  share one clock and can't drift apart. After playback, the free ticks go on
  one beat after the last tick.

Both run on the thread of the playback, so they never tick at the same time.

The beat is the one that the shown beats per minute count, such as a dotted
quarter note in 6/8. During playback, the beats count from the start of each
bar. The page tells the app where the bars start, because a bar can start with a
rest, which is in no event. A pickup bar is shorter than the bar after it, so
its beats count back from its end.

On the piano, a tick is a percussion sound on MIDI channel 10. The app ignores
the notes that come in on that channel. If a piano sends the ticks back, the
follower doesn't take them as played notes.

Each tick asks where to sound, so the beat goes on when the piano connects or
disconnects. When the app goes to the background, the metronome goes silent but
stays turned on. It ticks again when the app is back.

### Tablet sound

When the app can't play on the piano, it plays on the tablet. The code is in the
`sound` package. `soundOutput` picks between the two from the status of the
piano. While the app opens the connection to a piano that is already plugged in,
it picks neither. Otherwise, the metronome would tick on the tablet for a moment
each time the player returns to the app.

The sound comes from recordings of every third piano key. The build downloads
them from npm. `PianoMixer` is shared code: it plays the closest recording at
another speed, adds up the notes, fades out the released ones, and makes the
tick. The Android code only decodes the recordings and plays the result.

- The app loads the recordings when it starts, also when a piano is connected,
  so that they are ready when the player unplugs it. They take about 40 MB of
  memory. The play button is disabled until they are ready. If loading fails, it
  stays disabled, and the log tells why.
- The recordings stay in stereo. Averaging the two channels cancels a part of
  the sound that differs from note to note, up to 8 dB.
- The recording of the highest piano key, C8, is a half step too high, so the
  build leaves it out. The recording of A7 plays the top three piano keys.
- The tablet plays silence between the notes for as long as the player screen is
  open. Starting the audio output for each note would delay the note.
- A lock guards the mixer, and the audio thread holds it only while it mixes a
  few milliseconds of sound. A queue without a lock could drop a release when
  it's full.

## Training

A training round is a small score that the app writes itself. The code is in the
`training` package of the shared code:

1. The generator lists every item that the level can have in the key of the
   round, and picks 20 of them at random.
2. The app writes the items as MusicXML, and the score view renders it like any
   other score. Each item becomes one event of the score.
3. The judge takes these events and the piano keys that go down and up. It waits
   until the player holds all the notes of an item, and counts the mistakes and
   the time.

The judge compares the keys with the events that Verovio reads, and not with the
items of the generator, so it always expects the notes that are on the screen.
The colors of the notes are the same verdicts that the follower gives. A note
that the player lets go of loses its verdict.

The time of a key is the time when it reaches the judge, and not the time in the
MIDI message, because the debug keyboard has no MIDI messages. The difference is
a few milliseconds.

All the numbers to tune, such as the target times, are in `TrainingRules.kt`.
The high scores are in `training.json` of each [profile](#profiles), by the ID
of the level, so the levels can change places without losing them.

## Profiles

The code is in the `profiles` package of the shared code. The app saves its data
in the files folder that Android gives it:

```
settings.json          the guest's language
training.json          the guest's high scores
profiles.json          the profiles, and which one is in use
profiles/<id>/         one profile
  settings.json        its language
  training.json        its high scores
  image-<random>.png   its image, if it has one
scores/
  library.json         the imported scores, with the practice tempos
  <id>.musicxml        one score
```

- The guest's files are not in a folder of their own, because the app saved them
  there before it had profiles. They need no upgrade this way.
- The practice tempos of all profiles are in `library.json`, as a map from the
  ID of the profile to the tempo. When the player removes a score, its tempos go
  away with it.
- An image is a small square PNG that the Android code cuts from the picture
  that the player picks. A changed image gets a new file name, so the screens
  can remember the drawn image by its name.

The rest of the app doesn't know about profiles. `App` picks the settings, the
high scores, and the tempos of the profile in use, and gives them to the
screens. The player can switch the profile only on the library screen, so no
score or round is open when it changes.

## Note inspector

When the player taps the score, the page finds the note head closest to the tap
and tells the app which notes start there. If no note is close enough, it gives
the first event of the tapped bar. In a repeat, it picks the pass closest to the
current position. For each note, the page sends the letter of the written note,
the key signature, the staff, and the pitch that the player plays. Verovio knows
all of these.

While the inspector is open, a tap on another note shows that note instead. Any
other tap on the score only closes the inspector. The page doesn't know whether
the inspector is open, so the app decides what to do with each tap. In training,
a tap doesn't move the position, and an unfinished item that it opens gives no
points.

The app computes the rest in shared code. The difference between the letter and
the pitch gives the accidental and the octave. If the key signature alters the
letter in the same way, the app shows a hint such as "on the F line, but you
play F♯".

The texts of the app are Kotlin code, with one object per language, so the hints
and the note names can follow the grammar of each language.

## Testing

The app will record every practice session as MIDI. When the follower gets lost,
the recording of that session and the score become a regression test for the
engine: fix the engine against the recording, and keep the test in the suite.
