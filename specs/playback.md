# Playback

Playing the score aloud, so that the player hears what it should sound like.
Playback is a mode of its own: the app controls the position, not the player.

- [x] The player can start and stop playback with a button on the player screen.
- [x] Playback starts from the current position.
- [x] When playback stops, the position returns to where playback started, so
      that the player can listen to a passage and then play it.
- [x] The app plays the notes on the digital piano over MIDI.
- [x] When no piano is connected, the button is disabled.
- [x] The app highlights the notes that are playing, and the score scrolls with
      them. Playback doesn't mark notes as hits or misses.
- [x] Playback follows the practice tempo. A change to the tempo during playback
      takes effect right away. See [Tempo](tempo.md).
- [x] Playback plays repeats, D.S., and coda as written.
- [x] The app ignores the notes that the player plays during playback, so that
      the player can play along.
- [x] When the position is at the end of the score, playback starts from the
      beginning.
- [x] A tap on the score during playback stops the playback and does nothing
      else.

## Later

- [ ] When no piano is connected, the app plays the notes with a synthesizer of
      its own.

## Not required

### Expression

Playback plays every note at the same loudness and for its written length. It
leaves out staccato, trills and other ornaments, the pedal, and fermatas. This
is enough to start with. If the owner misses something after listening, staccato
is the easiest to add.

## Free choices

- How the highlight looks, as long as it differs from a hit and a miss.
- How loud the notes are, and whether playback follows the dynamics in the
  score.
