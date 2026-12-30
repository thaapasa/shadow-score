# Scores

Opening score files and showing the sheet music. The player downloads MusicXML
files from a site such as MuseScore or OpenScore, and opens them in the app.

## Importing

- [ ] The player can open a MusicXML file in the app. Each platform uses its own
      ways to open a file:
  - On Android, the player opens the file with the app from another app, such as
    the browser or the file manager, or picks it in the system file picker.
  - On the iPad, the player opens the file from the share sheet or the Files
    app.
- [x] The player can open compressed MusicXML files (MXL), which is the format
      that score sites often download.
- [x] If the app can't read a file, it tells the player, and the other scores
      keep working.

## Showing the score

- [x] The app renders the score as sheet music with Verovio.
- [x] While a score opens, the app shows a loading indicator in the place of the
      sheet music.
- [x] The app marks each note that the player plays as a hit or a miss. See
      [Follower](follower.md).
- [x] The app shows the score as one continuous column of lines, with no pages
      to turn.
- [x] At least two lines of the score fit on the screen at a time. Three lines
      fit when the score allows it.
- [x] The score scrolls on its own as the player moves through it. The line that
      the player is on and the line after it always show in full. The line
      before shows as far as the space allows. At the start of the score, the
      first line is at the top of the screen.
- [x] While the player practices, the score scrolls with the position that the
      [follower](follower.md) gives, not with a timer. [Playback](playback.md)
      is a different mode, where the app controls the position.
- [x] A marker shows the place in the score where the follower thinks the player
      is.
- [x] Tapping the score where there is no note moves the position to the start
      of the tapped bar. For a tap on a note, see
      [Note inspector](note-inspector.md). For a tap during playback, see
      [Playback](playback.md).

## Library

- [x] The app keeps the imported scores in a small library.
- [x] The app opens to the library screen, which lists the imported scores with
      their titles and composers.
- [x] To practice a score, the player taps it in the library. The app opens the
      score in the player screen.
- [x] From the player screen, the player can go back to the library.
- [x] The player can remove any score from the library with a button on its
      score card. The app asks for confirmation first, and names the score in
      the question.
- [x] Removing a score deletes the app's copy of the file and the practice tempo
      of the score. The file that the player imported stays where it is.

## Not required

### MuseScore login

The app doesn't log in to MuseScore or download scores from it. MuseScore has no
public API and no OAuth login for third-party apps, and scraper tools break its
terms. The player downloads the files themselves.

### PDF and photo scores

The app doesn't open PDF files or photos of sheet music. These would need
optical music recognition.

## Free choices

- How the scrolling moves, such as how fast it eases to the next line.
- The size of the notes, as long as the lines fit as the requirements say.
- What else the library shows about each score, such as when the player last
  practiced it and the hit rate, and the order of the scores.

## Technical notes

- The first version runs Verovio inside a WebView. Compiling the Verovio C++
  library into the app is a cleaner option for later.
  [OpenSheetMusicDisplay](https://opensheetmusicdisplay.org) is an alternative
  to Verovio.

## Open questions

- Should the app open MuseScore files (MSCZ) as well as MusicXML?
