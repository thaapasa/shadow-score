# Training

Training the player to read sheet music. The app shows notes, the player plays
them on the digital piano, and the app scores how fast and how correctly the
player reads them. Training has levels, from single notes to chords in both
hands.

Training works differently from practicing a score. The app picks the notes, it
waits until the player plays the right ones, and it measures time. The
[follower](follower.md) isn't used.

## Rounds

- [x] The player can open the training screen from the library. It lists the
      levels with the high score of each one.
- [x] The player can start any level. A low score on one level doesn't lock the
      next one.
- [x] A round has 20 items. An item is what the player plays at one time: a
      note, a chord, or the notes of both hands.
- [x] The app picks the items of each round at random, within the rules of the
      level. The same item doesn't come twice in a row.
- [x] The app shows the items of a round as sheet music, and marks the one to
      play next. The player can read ahead.
- [x] A round has one key signature. On the levels with key signatures, the app
      picks a key at random for each round.
- [x] The round moves to the next item when the player has played all the notes
      of the item. The octave has to be right too.
- [x] To finish an item with several notes, the player has to hold all of them
      down together. The player can press them one at a time, in any order.
- [x] While the player holds a right note of the item, the note shows as right.
      This tells the player which parts of a chord are correct. When the player
      lets go of the piano key before the item is finished, the note goes back
      to how it was.
- [x] A piano key that the player still holds from the item before doesn't
      count. The player has to press it again.
- [x] A wrong note shows at once as a mistake, and the item stays until the
      player gets it right. The notes of the item that the player doesn't hold
      turn to the miss color until the player presses a right note after the
      mistake. A right note pressed at nearly the same time as the wrong ones
      doesn't clear the color. The app doesn't draw the note that the player
      pressed.
- [x] The player sees how far the round is and how many mistakes it has.
- [x] The screen of the tablet stays on during a round.
- [x] If the player is stuck, the player can tap a note to open the
      [note inspector](note-inspector.md), which shows the answer. In training,
      the tap doesn't move the position. An item that the player hasn't finished
      gives no points after the player has opened it in the inspector.
- [x] The player can stop a round before its end. A stopped round gives no
      score.

## Levels

- [x] Training has these levels:

  | Level | What the player reads                                   | Key signatures         | Target time |
  | ----- | ------------------------------------------------------- | ---------------------- | ----------- |
  | 1     | One note, treble clef, from middle C to G5              | None                   | 2 s         |
  | 2     | One note, bass clef, from F2 to middle C                | None                   | 2 s         |
  | 3     | One note, in either clef                                | None                   | 2 s         |
  | 4     | One note, in either clef, with up to 3 ledger lines     | None                   | 2.5 s       |
  | 5     | Two notes in one hand                                   | None                   | 3 s         |
  | 6     | Three-note chords in root position                      | None                   | 4 s         |
  | 7     | Three-note chords in root position and in inversions    | None                   | 4 s         |
  | 8     | One note, in either clef                                | 1 or 2 sharps or flats | 2.5 s       |
  | 9     | One note, in either clef                                | 3 or 4 sharps or flats | 2.5 s       |
  | 10    | One note, in either clef, some with an accidental       | 1 to 4 sharps or flats | 3 s         |
  | 11    | Three-note chords, with inversions                      | 1 to 4 sharps or flats | 4 s         |
  | 12    | Both hands, one note in each                            | 1 or 2 sharps or flats | 4 s         |
  | 13    | Both hands, a chord in the right and a note in the left | 1 to 4 sharps or flats | 5 s         |

- [x] All levels except level 4 use the note ranges of levels 1 and 2. On the
      levels with one hand, except levels 1 and 2, the items are in either clef.
- [x] The three-note chords are the triads of the key. Two notes in one hand are
      from a second to an octave apart.
- [x] With both hands, every note of the left hand is below the notes of the
      right hand.
- [x] On the levels with key signatures, at least a third of the items have a
      note that the key signature changes.
- [x] On level 10, 6 of the 20 items have an accidental. A note that the key
      signature changes gets a natural. Another note gets a sharp in a key with
      sharps, and a flat in a key with flats. There are no double accidentals,
      and no E♯, B♯, C♭, or F♭.

## Score

- [x] At the end of a round, the app shows the score as a percentage, with the
      number of mistakes and the average time for an item.
- [x] The score is the average of the points of the items, rounded down. The
      points of an item are its accuracy multiplied by its speed:
  - The accuracy is 100% with no wrong notes, 50% with one, 25% with two, and 0%
    with three or more, or if the player looked at the answer in the note
    inspector.
  - Wrong notes that the player presses at nearly the same time count as one, so
    that a misread chord is one mistake.
  - The speed is 100% up to the target time of the level. It then falls evenly,
    to 50% at four times the target time, and stays there. A slow player who
    makes no mistakes gets at least 50%.
- [x] The time of an item runs from the moment that the player finished the item
      before it. The first item isn't timed, so the round starts when the player
      is ready. Its speed is 100%, and the average time leaves it out.
- [x] The app saves the high score of each level, and tells the player about a
      new one.
- [x] A round where the player used the debug keyboard shows its score, but it
      doesn't change the high score.
- [x] A level with a high score of 90% or more shows as mastered. This is only a
      hint about when to move on.

## Later

- [ ] Each profile has its own high scores. See [Profiles](profiles.md).

## Not required

### Rhythm

Training is about reading pitches. The items have no rhythm to follow, and the
app doesn't score note lengths.

### Checking the hands

MIDI doesn't tell which hand plays a note, so the app doesn't check it.

## Free choices

- How the training screen, the round, and the result look.
- How many items fit on a line.
- The exact numbers of the levels and the scoring, such as the target times and
  the cost of a wrong note. The draft values are a guess, and the owner tunes
  them after trying them at the piano.
