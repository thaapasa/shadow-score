# Tempo

The practice tempo and the metronome. The player screen shows the tempo, and the
player can slow it down to practice a hard part, or speed it up.

- [x] The player screen shows the practice tempo in beats per minute.
- [x] When the player opens a score for the first time, the practice tempo is
      the tempo written in the score.
- [x] The app remembers the practice tempo of each score for each profile. See
      [Profiles](profiles.md).
- [x] The player can make the practice tempo slower or faster.
- [x] The player screen also shows the practice tempo as a percentage of the
      tempo written in the score.
- [x] The tempo control always shows the first tempo of the score. When the
      tempo changes later in the score, the percentage applies to every tempo.
- [x] When the score has no tempo, the player screen shows only the beats per
      minute, and no percentage.
- [x] The player can turn a metronome on and off on the player screen. The
      metronome ticks at the practice tempo.
- [x] The metronome ticks on the digital piano over MIDI, with a percussion
      sound, so that the player hears it in the headphones of the piano.
- [x] When the app can't play on a piano, the metronome ticks on the tablet with
      a click sound. It stays on when the piano connects or disconnects.
- [x] The metronome keeps a steady beat, and never shifts to match what the
      player plays. When the tempo changes later in the score, the metronome
      ticks at the tempo of the current position. A change to the practice tempo
      takes effect right away.
- [x] During [playback](playback.md), the metronome ticks in time with the
      music. Starting or stopping playback doesn't turn the metronome on or off.
- [x] The metronome is off when the player opens a score, and stays on until the
      player turns it off or leaves the score.
- [x] The metronome doesn't change how the [follower](follower.md) works. The
      follower follows the player, even when the player doesn't keep time with
      the metronome.

## Not required

### Marking the first beat

All ticks sound the same. The metronome runs freely while the player practices,
so it doesn't know where in the bar the player is.

### Scoring against the metronome

The tempo score in the [score bar](score-bar.md) compares the player with the
player's own local tempo, also when the metronome is on. The owner may change
this after trying the metronome and the score bar together.

## Free choices

- The practice tempo when the score doesn't give a tempo.
- The steps in which the tempo changes, and the slowest and the fastest tempo.
- Which percussion sound the metronome uses, and how loud it is.
