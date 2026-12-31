# Brilliant design

This folder is a [Brilliant](https://brilliant.design) project. To edit it, open the folder in the
Brilliant app. Each `.bl` file is one canvas. Edit the canvases in the app, not as text, because the
app overwrites the files.

## Fonts

Before you open the project, install the font files in `design/fonts/` on your Mac. If you don't,
Brilliant draws the text with a fallback font or at the wrong weights. The app uses two fonts:

- Inter for the interface.
- Source Serif 4 for the titles of the scores, like the titles of printed sheet music.

## Structure

- `Styles/default.ds`: the theme. It holds the design tokens of the app. The app has a light theme
  only.
- `Components/`: the master components. Each canvas matches a group of composables in the app
  in `app/`:
  - `Primitives` holds the buttons, the icon buttons, the piano status chip, the language
    switch, the loading indicator, the profile icon, and the dialog that asks before the app
    deletes something.
  - `Player` holds the parts of the player screen: the play button, the tempo control, the score
    bar, the position marker, and the line card.
  - `Library` holds the score card of the library screen.
  - `Profiles` holds the profile row, the list of profiles that is made of them, and the form that
    adds or edits a profile. The guest has a form of its own, which only clears the data.
  - `Inspector` holds the note inspector, its note rows, and the piano key that its keyboard is
    made of.
  - `Training` holds the level card of the training screen, the result of a round, and a sample
    round, as Verovio renders it. The sample round is on level 7. Its three states are the middle of
    the round, a wrong note, and the end.
  - `Score` holds a sample score sheet, as Verovio renders it. See [Sample score](#sample-score).
- `Screens/`: one canvas per screen of the app. Each screen is a master component. Its other
  states are instances of it, so they stay in sync with it.
  - `Library` lists the imported scores, and has the button that opens the training. The second frame
    shows the dialog that asks before the app removes a score. The third frame shows the list of
    profiles, which opens from the profile icon in the corner. The fourth frame shows the form that
    adds a profile, in the space above the keyboard.
  - `Player` shows the score while the player practices. Each line of the score sits on a white card
    on a cool gray page, and the card of the current line has an amber edge. The top bar spans the
    full width, and the cards scroll under it. The score scrolls so that the current line and the
    next line show in full, and the line before them shows as far as the space allows.

    The second frame shows the start of the score. The third frame shows the note inspector open
    over the score. The fourth frame shows another way to show the results: the notes turn back to
    black right after they are played, and a strip above each line shows the hits and misses of each
    bar. The fifth frame shows the playback: the play button shows a stop icon, the notes that sound
    are dark orange, and the position marker is on them. The other notes keep their hit and miss
    colors. The sixth frame shows a score that is still opening: the loading indicator is in the
    place of the sheet music, and the top bar has no play button or tempo control yet.

    The metronome button is in the tempo control. It's filled when the metronome is on.

    The score bar is a plan, and the strip is an alternative. The app has neither of them yet.
  - `Training` holds the two screens of the training. The first frame lists the levels with their high
    scores. The second frame shows a round: the player holds one right note of a chord. In the third
    frame, the player has pressed a wrong note, so the notes that are still to play are pink. The
    fourth frame shows the result over the dimmed sheet music.
- `Assets/`: the images that the canvases use. `profile-sample.png` is a drawing that stands for the
  image of a profile.
- `Marketing/`: images that present the project outside the app. `SocialPreview` has the link preview
  images for GitHub and LinkedIn, one frame each. They show the note of the app icon and the current
  line of the player screen, which is made of the master components. The exported images are in
  `assets/social/`. See [the assets README](../../assets/README.md) for how to update them.
- `Explorations/`: design explorations, such as alternatives for a new feature. They are not kept in
  sync with the code and aren't a source for it. The `Character` canvas compares styles for the
  player screen. Its `Character · Plain` variant shows the score on a plain page, without the cards. The
  `AppIcon` canvas compares app icons. The app uses idea A1 in treatment B1. The `RemoveScore` canvas
  compares buttons for removing a score. The app uses `A · Trash button`.

## Screen sizes

The app runs in landscape only, on two tablets. Each screen canvas shows both:

- The first row is the iPad Pro 11", at 1194 × 834.
- The row below, named `· Galaxy Tab`, is the Samsung Galaxy Tab A11+, at
  1280 × 800 dp. Its screen is 1920 × 1200 pixels, and the owner's tablet reports
  a density of 240 dpi, which is 1.5 pixels per dp.

The Galaxy Tab frames are instances of the same masters, resized. The masters
show how the layout adapts:

- The top bar and the library header stretch to the width of the screen. The
  score cards in the library share the width of each row.
- The score view reaches the bottom of the screen and continues under the top
  bar.
- The sheet and the position marker stay centered, and keep their distance from
  the bottom of the score view, so that the current line and the next line
  still show in full. The line before shows less on the Galaxy Tab, because its
  screen is shorter.
- The sample sheet keeps the width it was rendered at, so it has wider margins
  on the Galaxy Tab.

## Images

To replace an image in `Assets/`, save it under a new name. Brilliant caches images by path, so a
new file under an old name keeps showing the old image.

## Sample score

The score sheet in `Components/Score` is Christian Petzold's Minuet in G, rendered with Verovio, the
same renderer that the app uses. Its sources are in `design/sample-score/`:

- `minuet.musicxml`: the score.
- `render.mjs`: renders the score to one tall SVG page.
- `color-notes.py`: colors the played notes as hits and misses, fades the older ones, and makes
  the SVG ready for Brilliant.

To render the sheet again, install the `verovio` npm package in an empty folder, and run the two
scripts from there:

```sh
node render.mjs minuet.musicxml minuet.svg 2300
python3 color-notes.py minuet.svg '#1C1B19' '#1F8BFF' '#F0479B' 21 1 playing.svg
```

The arguments of `color-notes.py` are the colors of the ink, the hits, and the misses, and the
current position. Add `strip` at the end for the sheet of the `strip` variant. Then replace the
SVG in the variant of the `Score sheet` component. For the `style(cards)` variants, use the indigo
ink and draw the staff lines in a lighter color of their own:

```sh
python3 color-notes.py minuet.svg '#1D2440' '#1F8BFF' '#F0479B' 21 1 playing.svg --staff '#A3AEC8'
python3 color-notes.py minuet.svg '#1D2440' '#1F8BFF' '#F0479B' 21 1 strip.svg strip \
  --staff '#A3AEC8' --track '#DCE1EC'
```

The player screen moves the sheet to show the current line, and places the position marker on the
current note. In the cards style, each card spans from 50 px above the top line of its grand staff
and is 227 px tall. If the layout of the sheet changes, move the sheet, the cards, and the marker
to match.

## Keeping the design and the code in sync

The design follows the code by name:

- The token `color.X` is the color `X` of the app, with the same value. The token `spacing.X`
  is the spacing step `X` in the code. The token `color.playing` is the exception: it is the
  `--playing` color of the score page.
- A master component has the same name as its composable in the code. Its variant axes match the
  properties or the states that change how it looks.
- The sample texts are the texts of the app.

When you change a color, a component, or a screen in the code, change the design to match, and the
other way round.
