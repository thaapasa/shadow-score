# Profiles

Several players on the same tablet, such as a parent and children. Each player
has a profile with their own scores and settings. Profiles are a plan for later.
Until then, the app works as if it had one profile.

- [ ] The app has a guest profile, which is in use until the player picks
      another one. The app saves the guest's results like those of any other
      profile. The player can't rename or remove the guest profile, or give it
      an image.
- [ ] The player can add a profile with a name, rename it, and remove it. The
      app asks for confirmation before it removes a profile.
- [ ] Removing a profile deletes what the app has saved for it. The imported
      scores stay.
- [ ] The player can clear the data of any profile, also of the guest profile.
      The app asks for confirmation first. Clearing deletes the high scores, the
      practice tempos, and the results of the profile. Its name, image, and
      language stay.
- [ ] Removing the profile in use switches to the guest profile.
- [ ] The player can pick an image from the tablet for a profile, change it, and
      remove it. The app keeps its own copy of the image.
- [ ] The library screen has a round profile icon in its corner. It shows the
      image of the profile in use, or the first letter of its name if it has no
      image. The guest profile shows a placeholder image.
- [ ] The player can switch the profile from the library screen, which shows
      whose profile is in use. The app remembers the last choice.
- [ ] Each profile has its own:
  - high scores in [training](training.md)
  - language. A new profile starts with the language in use.
  - practice tempo of each score. See [Tempo](tempo.md).
  - results from playing scores, when the app has them. See
    [Score bar](score-bar.md).
- [ ] All profiles share the library of imported scores.
- [ ] The high scores, the language, and the practice tempos from before
      profiles go to the guest profile. A new profile starts with no high scores
      and no practice tempos.

## Not required

### Accounts

A profile is a name on one tablet. It has no password and no login, and it
doesn't sync to other devices.

### Editing images

The app crops a profile image to a circle from its center. It has no tool for
cropping or rotating images, and it doesn't take photos.

## Free choices

- How the profile list and its forms look, and the colors behind the letters.
- Whether two profiles can have the same name.
