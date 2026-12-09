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
- [ ] The score turns pages or scrolls as the player moves through it.

## Library

- [ ] The app keeps the imported scores in a small library, and the player can
      open a score from it.

## Not required

### MuseScore login

The app doesn't log in to MuseScore or download scores from it. MuseScore has no
public API and no OAuth login for third-party apps, and scraper tools break its
terms. The player downloads the files themselves.

### PDF and photo scores

The app doesn't open PDF files or photos of sheet music. These would need
optical music recognition.

## Free choices

- Whether the score turns pages or scrolls, and how.

## Technical notes

- The first version runs Verovio inside a `WKWebView`. Compiling the Verovio C++
  library into the app is a cleaner option for later.
  [OpenSheetMusicDisplay](https://opensheetmusicdisplay.org) is an alternative
  to Verovio.

## Open questions

- Should the app open MuseScore files (MSCZ) as well as MusicXML?
- Should the app open compressed MusicXML files (MXL)?
