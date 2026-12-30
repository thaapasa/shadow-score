# Follower

Following the player through the score. The follower matches the notes that the
player plays against the score, and keeps track of where the player is. It
follows the player and never makes the player follow the app. For how it works,
see [ARCHITECTURE.md](../ARCHITECTURE.md#follower-engine).

## Hits and misses

- [x] A note that the player plays lights up as a hit.
- [x] A note that the player skips or plays wrong lights up as a miss. The app
      doesn't stop, and the player keeps playing.
- [x] An extra note that the score doesn't have doesn't throw the follower off.
- [ ] A played note shows as a hit or a miss without a delay that the player
      notices.
- [x] The hit and miss colors fade as the player moves on, so that the score
      keeps the look of black notes on white. The last few notes show the full
      color. Older notes keep a faint tint, so that the player can still tell a
      hit from a miss.
- [x] The follower handles chords. A chord is one event in the score.
- [x] The follower handles both hands. It matches them together.

## Position

- [x] The follower keeps track of where the player is in the score.
- [x] If the player restarts a hard part or jumps somewhere else, the follower
      finds the new position and keeps tracking from there.
- [x] The follower follows repeats, D.S., and coda.
- [x] If the player plays a repeated section again after the follower has moved
      on, the follower returns to that section once the notes show where the
      player is.
- [x] After a jump to a passage that looks like another one, the follower waits
      a few notes for the music to tell them apart. If the notes still fit both,
      it goes to the closest one, and moves to the right one once the music
      shows where the player is. It doesn't leave a passage that fits.

## Practicing one hand

- [ ] The player can choose which hand to practice: right, left, or both. The
      follower then expects only the notes of that hand.
- [ ] The score shows the hand that the player doesn't practice less
      prominently.

## Not required

### Timer and wait mode

While the player practices a score, the app has no timer and no wait mode. It
never waits for the right note, and it never moves on without the player.
[Training](training.md) is a separate mode with its own rules.

## Free choices

- How many notes keep the full color, how fast the color fades, and how strong
  the faint tint is.
- How the score tones down the hand that the player doesn't practice, such as
  translucent notes or a gray background.
- The matching method, such as an edit-distance alignment, online dynamic time
  warping, or a hidden Markov model.
- The size of the window of recent notes that the follower uses to find the
  player after a jump, and how much it prefers to stay where it was.
