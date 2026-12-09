# Note inspector

Tapping a note in the score to see what it is and where it is on the keyboard.

- [ ] The player can tap a note in the score to open the note inspector.
- [ ] The inspector shows the name of the note.
- [ ] The inspector shows where the note is on a piano keyboard.
- [ ] If the key signature changes the note, the inspector says so. For example:
      "This note sits on the F line, but you play F♯ because of the key
      signature."

## Free choices

- How the keyboard looks, and how many octaves it shows.

## Technical notes

- MusicXML stores the pitch that the player plays (the step and the alteration)
  and whether the score prints an accidental. The app computes the hint from
  these two.
