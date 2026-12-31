# MIDI input

Connecting the digital piano. MIDI is the only input of the app. The app also
plays notes on the piano over MIDI, and on the tablet when it can't use a piano.
See [Playback](playback.md).

- [x] The app connects to a digital piano over USB MIDI.
- [ ] The app connects to a digital piano over Bluetooth MIDI.
- [x] The app receives the notes that the player plays, with their timing, and
      passes them to the [follower](follower.md).
- [x] The app notices when the player lets go of a piano key.
      [Training](training.md) needs this to know which keys the player holds.
- [x] The app works with the owner's digital piano, which already works over
      MIDI with Simply Piano.

## Not required

### Audio input

The app doesn't listen through a microphone, so it doesn't work with acoustic
pianos.
