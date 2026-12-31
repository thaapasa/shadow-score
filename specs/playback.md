# Playback

Playing the score aloud, so that the player hears what it should sound like.
Playback is a mode of its own: the app controls the position, not the player.

- [x] The player can start and stop playback with a button on the player screen.
- [x] Playback starts from the current position.
- [x] When playback stops, the position returns to where playback started, so
      that the player can listen to a passage and then play it.
- [x] The app plays the notes on the digital piano over MIDI.
- [x] When the app can't play on a piano, it plays the notes on the tablet with
      a piano sound of its own. This is the case when no piano is connected, or
      when another app is using the MIDI connection to the piano.
- [x] The piano sound works without an internet connection.
- [x] When the piano connects or disconnects during playback, playback stops.
      The next playback uses the piano if the app can play on it, and the tablet
      otherwise.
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

## Not required

### Sound settings

The app has no volume control and no choice of instruments. The volume buttons
of the tablet are enough.

### Sound for the player's own notes

The tablet makes no sound for the notes that the player plays. The piano does
that.

### Sound from other apps

Music from another app keeps playing during playback. The player started both,
and can stop either one. This would matter if another app kept disturbing the
playback.

### Unplugged headphones

When the player unplugs the headphones from the tablet, the sound goes on from
the speaker. The player is looking at the screen and can stop it with a tap.
Android can also report an unplugged piano as unplugged headphones, because the
piano is a USB audio device, and the metronome has to stay on then. This would
matter if the sudden sound disturbed others.

### Expression

Playback plays every note at the same loudness and for its written length. It
leaves out staccato, trills and other ornaments, the pedal, and fermatas. This
is enough to start with. If the owner misses something after listening, staccato
is the easiest to add.

## Free choices

- What the play button does while the piano sound of the tablet is loading,
  after the app starts. It's disabled until the sound is ready, so that playback
  never starts silent or late.
- How the highlight looks, as long as it differs from a hit and a miss.
- How loud the notes are, and whether playback follows the dynamics in the
  score.
