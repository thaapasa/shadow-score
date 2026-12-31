# Glossary

The words that the docs, the specs, and the app use. The first part explains the
musical terms, and the second part the parts of the app.

## Music

- **Accidental**: a sharp, a flat, or a natural sign printed in front of a
  single note. It changes that note, and the notes of the same pitch after it,
  until the end of the bar.
- **Bar**: a section of the score between two bar lines, also called a
  _measure_. The bars are numbered from the start of the score, such as "bar
  29".
- **Bar line**: the vertical line that separates two bars.
- **Bass clef**: the clef on the lower staff of piano music, usually for the
  left hand. Its two dots sit around the F line, which is the F below middle C.
- **Beam**: the thick line that joins the stems of short notes, such as two
  eighth notes, instead of a flag on each note.
- **Beat**: the steady pulse of the music. The time signature says how many
  beats a bar has.
- **BPM**: beats per minute, the unit of tempo. The BPM counts the note that the
  tempo mark shows, such as a dotted quarter note in 6/8.
- **Chord**: several notes that start at the same time.
- **Clef**: the sign at the start of each staff that tells which line is which
  note. Piano music uses the treble clef and the bass clef.
- **Coda**: an ending section that the score jumps to, marked with a sign like a
  crosshair.
- **D.S.** (dal segno): "from the sign". The player jumps back to the segno sign
  and plays on from there.
- **Flat** (♭): lowers a note by a half step, to the next key on the left. B♭ is
  the black key to the left of B.
- **Grand staff**: the two staves of piano music joined by a brace. The upper
  staff has the treble clef and the lower staff the bass clef.
- **Half step**: the distance from one piano key to the next one, black or
  white. Also called a _semitone_.
- **Inversion**: a chord whose lowest note isn't its root, such as E–G–C for a C
  major chord. In Finnish, _käännös_.
- **Key**: the scale that a piece is built on, such as G major. The key
  signature shows which notes the key changes. In Finnish, _sävellaji_. The word
  also means a piano key, so the docs say "piano key" for that one.
- **Key signature**: the sharps or flats at the start of each line of the score,
  right after the clef. They apply to every note of that name in every octave,
  until the score changes the key signature. For example, the key signature of G
  major has one sharp on the F line, so every F is played as F♯. In Finnish,
  _etumerkintä_.
- **Ledger line**: a short extra line above or below a staff, for a note that
  doesn't fit on the staff.
- **Line**: see _system_. On a staff, a line is also one of its five lines, as
  opposed to the spaces between them.
- **Measure**: see _bar_.
- **Middle C**: the C near the middle of the keyboard. It's C4 in the English
  note names, and c¹ in the Finnish ones.
- **Natural** (♮): cancels a sharp or a flat, so that the white key is played.
- **Note name**: the letter of a note and its octave number, such as A3 or F♯4.
  The octave number goes up by one at each C, so B3 is followed by C4. In
  Finnish and German, the note B is called H, and B♭ is called B. A sharp adds
  the ending -is and a flat the ending -es, so F♯ is Fis and E♭ is Es. Finnish
  shows the octave with the Helmholtz style instead of a number, such as fis¹
  for F♯4. The app uses the names of the language that the player picks. See
  [Note inspector](specs/note-inspector.md).
- **Note head**: the oval part of a note. Its place on the staff tells the
  pitch.
- **Octave**: the distance from one note to the next note of the same name, such
  as from C3 to C4. An octave is 12 half steps.
- **Piano key**: one of the white or black keys of the keyboard. In English,
  musicians often say just "key", and the context tells it apart from the
  musical key. The docs and the app say "piano key", "white key", or "black key"
  when the meaning is not clear. In Finnish, _kosketin_.
- **Repeat**: a pair of signs that tells the player to play the bars between
  them twice.
- **Score**: the written music of a piece, also called _sheet music_. In "Shadow
  Score", the word also means how well the player plays. In training, the score
  is the percentage that a round gives.
- **Root position**: a chord with its root as the lowest note, such as C–E–G for
  a C major chord. The root is the note that names the chord. In Finnish,
  _perusmuoto_.
- **Sharp** (♯): raises a note by a half step, to the next key on the right. F♯
  is the black key to the right of F.
- **Space**: one of the four gaps between the lines of a staff. Notes sit either
  on a line or in a space.
- **Staff**: the five horizontal lines that notes are written on. The plural is
  _staves_.
- **Stem**: the vertical line attached to a note head.
- **System**: one line of music across the page, with both staves of the grand
  staff. The specs and the app call a system a _line_.
- **Tempo**: how fast the music goes, in beats per minute. The score can print a
  tempo, such as ♩ = 104.
- **Time signature**: the two numbers at the start of the score, such as 3/4.
  The upper number tells the beats in a bar, and the lower number which note
  gets one beat.
- **Treble clef**: the clef on the upper staff of piano music, usually for the
  right hand. Its curl circles the G line, which is the G above middle C.
- **Triad**: a chord of three notes that are a third apart when the chord is in
  root position, such as C–E–G. In Finnish, _kolmisointu_.

## The app

- **Fade**: the hit and miss colors fade as the player moves on. The last few
  notes show the full color, and older notes keep a faint tint.
- **Follower**: the engine that matches the notes that the player plays against
  the score, and keeps track of where the player is.
- **Guest profile**: the profile that is in use until the player picks another
  one. It has no name or image of its own, and the player can't remove it.
- **High score**: the best score that the player has got on a level of the
  training. Each profile has its own.
- **Hit**: a note that the player played right. Hits are blue. In training, a
  right note that the player holds is a hit too.
- **Hit rate**: the share of the notes that the player hits, in the score bar.
- **Item**: what the player plays at one time in training: a note, a chord, or
  the notes of both hands.
- **Key signature mark**: the violet mark on a note that the key signature
  changes. The note inspector uses it in its list of notes and on its keyboard.
- **Language switch**: the control on the library screen that switches the app
  between Finnish and English. Each profile has its own language.
- **Level**: one kind of training, such as single notes in the treble clef. Each
  level has its own high score.
- **Library**: the screen that lists the imported scores. The app opens to it.
- **Local tempo**: the player's own current pace, which the follower estimates
  from the last few notes. The tempo score compares the player against it.
- **Mastered**: a level with a high score of at least 90%. It's a hint to move
  on to the next one.
- **Metronome**: the ticking that the player can turn on to keep time. It ticks
  on the digital piano or the tablet at the practice tempo, and it doesn't
  change how the follower works.
- **Miss**: a note that the player skipped or played wrong. Misses are pink. In
  training, the notes that the player still has to play turn pink after a wrong
  note.
- **Note inspector**: the popup that opens when the player taps a note. It shows
  the notes that start at that place and where they are on the keyboard.
- **Piano status**: the chip that shows whether the digital piano is connected.
- **Playback**: the app plays the score on the digital piano or the tablet. The
  app controls the position then, and it doesn't mark hits or misses.
- **Player screen**: the screen that shows the score while the player practices.
- **Position**: the place in the score where the follower thinks the player is.
  Playback has a position of its own. In training, the position is the item to
  play.
- **Position marker**: the amber bar on the score that shows the position.
- **Practice tempo**: the tempo that the player sets for practice. It starts at
  the written tempo, and the player can make it slower or faster. Each profile
  has its own practice tempo for each score.
- **Profile**: the saved data of one player: the name, the image, the high
  scores, the practice tempos, and the language. All profiles share the library.
- **Profile icon**: the round button in the corner of the library screen. It
  shows whose profile is in use, and opens the list of profiles.
- **Relocation**: the follower finding the player again after a jump, such as
  when the player restarts a hard part.
- **Round**: 20 items of one level of the training, with one score at the end.
- **Score bar**: the bar on the player screen that shows the hit rate and how
  evenly in tempo the player plays.
- **Score card**: one score in the library.
- **Session**: one sitting of practice with one score. The app records each
  session as MIDI.
- **Tablet sound**: the piano sound and the ticks that the tablet makes when the
  app can't play on the digital piano.
- **Tempo control**: the part of the player screen that shows the practice
  tempo, with buttons to make it slower or faster and to turn the metronome on.
- **Training**: the mode where the app shows notes to read, waits for the player
  to play them, and scores the time and the mistakes.
- **Written tempo**: the tempo written in the score. If the tempo changes in the
  middle, the written tempo is the first one.
