# Note inspector

Tapping a note in the score to see what it is and where it is on the keyboard.

- [x] The player can tap a note in the score to open the note inspector. For a
      tap during playback, see [Playback](playback.md).
- [x] Tapping a note also moves the position to that note, so that the player
      can start from the middle of a bar. In [training](training.md), a tap
      doesn't move the position.
- [x] Tapping a note that a tie holds moves the position to the next note to
      play, at the tapped note or after it.
- [x] The inspector says when a tie holds the tapped note, so that the player
      doesn't play it again.
- [x] While the inspector is open, the player can tap another note to see that
      note instead. The position moves to it.
- [x] While the inspector is open, a tap on the score that isn't on a note only
      closes the inspector. The position stays.
- [x] The inspector shows the name of the note.
- [x] The inspector shows where the note is on a piano keyboard.
- [x] If the key signature changes the note, the inspector says so. For example:
      "This note sits on the F line, but you play F♯ because of the key
      signature."
- [x] If several notes start at the place that the player taps, such as a chord
      or notes in both hands, the inspector shows all of them and marks them all
      on the keyboard.
- [x] The inspector marks the notes that the key signature changes in a color of
      their own, both in its list of notes and on the keyboard.
- [x] The keyboard also marks the other piano keys that the key signature
      changes, so that the player learns which piano keys belong to the key.
- [x] The note names follow the language of the app, and show the octave in the
      way that is usual in that language:
  - In English: C, D, E, F, G, A, and B, with ♯ and ♭, such as F♯ and B♭. The
    octave is a number that goes up by one at each C, so middle C is C4 and the
    F♯ above it is F♯4.
  - In Finnish: C, D, E, F, G, A, and H. A sharp adds the ending -is and a flat
    the ending -es, such as Fis for F♯ and Es for E♭. B♭ is B, and A♭ is As. The
    octave follows the Finnish octave names. The letter is a capital in the low
    octaves and a small letter from the small octave up, and the higher octaves
    add a number after the letter:

    | Octave                 | English | Finnish |
    | ---------------------- | ------- | ------- |
    | subkontraoktaavi       | A0      | A₂      |
    | kontraoktaavi          | C1      | C₁      |
    | suuri oktaavi          | C2      | C       |
    | pieni oktaavi          | C3      | c       |
    | yksiviivainen oktaavi  | C4      | c¹      |
    | kaksiviivainen oktaavi | C5      | c²      |
    | kolmiviivainen oktaavi | C6      | c³      |
    | neliviivainen oktaavi  | C7      | c⁴      |
    | viisiviivainen oktaavi | C8      | c⁵      |

    So middle C is c¹, and the F♯ above it is fis¹.

- [x] The inspector names the octave of the note, such as "yksiviivainen
      oktaavi" in Finnish.
- [x] The inspector names the key signature and what it changes. For example:
      "Key signature: 1 sharp. Every F is played as F♯."

## Free choices

- How the keyboard looks, and how many octaves it shows.
- What else the inspector shows about a note, such as the hand and the line or
  space of the staff.

## Technical notes

- The score view page reads the letter of the written note and the key signature
  from Verovio, and the pitch that the player plays from its MIDI values. The
  app computes the accidental, the octave, and the hint from these, so it
  doesn't need a MusicXML parser of its own.
