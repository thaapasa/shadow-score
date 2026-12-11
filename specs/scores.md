# Scores

Opening score files and showing the sheet music. The player downloads MusicXML
files from a site such as MuseScore or OpenScore, and opens them in the app.

## Importing

- [ ] The player can open a MusicXML file in the app from the share sheet or the
      Files app.
- [ ] If the app can't read a file, it tells the player, and the other scores
      keep working.

## Showing the score

- [ ] The app renders the score as sheet music with Verovio.
- [ ] The app marks each note that the player plays as a hit or a miss. See
      [Follower](follower.md).
- [ ] The app shows the score as one continuous column of lines, with no pages
      to turn.
- [ ] At least two lines of the score fit on the screen at a time. Three lines
      fit when the score allows it.
- [ ] The score scrolls on its own as the player moves through it. The line that
      the player is on stays in the middle of the screen, so that the player
      sees what came before and what comes next. At the start of the score, the
      first line is at the top of the screen.
- [ ] The score scrolls with the position that the [follower](follower.md)
      gives, not with a timer.
- [ ] A marker shows the place in the score where the follower thinks the player
      is.

## Library

- [ ] The app keeps the imported scores in a small library.
- [ ] The app opens to the library screen, which lists the imported scores with
      their titles and composers.
- [ ] To practice a score, the player taps it in the library. The app opens the
      score in the player screen.
- [ ] From the player screen, the player can go back to the library.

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

- The first version runs Verovio inside a `WKWebView`. Compiling the Verovio C++
  library into the app is a cleaner option for later.
  [OpenSheetMusicDisplay](https://opensheetmusicdisplay.org) is an alternative
  to Verovio.

## Open questions

- Should the app open MuseScore files (MSCZ) as well as MusicXML?
- Should the app open compressed MusicXML files (MXL)?
