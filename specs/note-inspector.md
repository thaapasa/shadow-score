# Note inspector

Tapping a note in the score to see what it is and where it is on the keyboard.

- [ ] The player can tap a note in the score to open the note inspector.
- [ ] The inspector shows the name of the note.
- [ ] The inspector shows where the note is on a piano keyboard.
- [ ] If the key signature changes the note, the inspector says so. For example:
      "This note sits on the F line, but you play F♯ because of the key
      signature."
- [ ] If several notes start at the place that the player taps, such as a chord
      or notes in both hands, the inspector shows all of them and marks them all
      on the keyboard.
- [ ] The inspector marks the notes that the key signature changes in a color of
      their own, both in its list of notes and on the keyboard.
- [ ] The keyboard also marks the other piano keys that the key signature
      changes, so that the player learns which piano keys belong to the key.
- [ ] The note names follow the language of the app:
  - In English: C, D, E, F, G, A, and B, with ♯ and ♭, such as F♯ and B♭.
  - In Finnish: C, D, E, F, G, A, and H. A sharp adds the ending -is and a flat
    the ending -es, such as Fis for F♯ and Es for E♭. B♭ is B, and A♭ is As.
- [ ] The inspector names the key signature and what it changes. For example:
      "Key signature: 1 sharp. Every F is played as F♯."

## Free choices

- How the keyboard looks, and how many octaves it shows.
- What else the inspector shows about a note, such as the hand and the line or
  space of the staff.

## Technical notes

- MusicXML stores the pitch that the player plays (the step and the alteration)
  and whether the score prints an accidental. The app computes the hint from
  these two.

## Open questions

- How should the Finnish note names show the octave: with numbers, such as Fis4,
  or with the Finnish octave names, such as fis¹ for the one-line octave?
