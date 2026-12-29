# Tempo

The practice tempo and the metronome. The player screen shows the tempo, and the
player can slow it down to practice a hard part, or speed it up.

- [x] The player screen shows the practice tempo in beats per minute.
- [x] When the player opens a score for the first time, the practice tempo is
      the tempo written in the score.
- [x] The app remembers the practice tempo of each score.
- [x] The player can make the practice tempo slower or faster.
- [x] The player screen also shows the practice tempo as a percentage of the
      tempo written in the score.
- [x] The tempo control always shows the first tempo of the score. When the
      tempo changes later in the score, the percentage applies to every tempo.
- [x] When the score has no tempo, the player screen shows only the beats per
      minute, and no percentage.
- [ ] The player can turn a metronome on and off on the player screen. The
      metronome ticks at the practice tempo.
- [ ] The metronome doesn't change how the [follower](follower.md) works. The
      follower follows the player, even when the player doesn't keep time with
      the metronome.

## Free choices

- The practice tempo when the score doesn't give a tempo.
- The steps in which the tempo changes, and the slowest and the fastest tempo.
- How the metronome sounds, and whether it marks the first beat of each bar.

## Open questions

- Should the app remember the metronome setting of each score?
- When the metronome is on, should the tempo score in the
  [score bar](score-bar.md) compare the player against the metronome instead of
  the player's own local tempo?
