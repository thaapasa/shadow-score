# General

The requirements and the decisions that apply to the whole app.

Shadow Score is a native tablet app for one player at a time. Several players
can share a tablet, each with a [profile](profiles.md). The app has no server,
no user accounts, and no sharing between users.

- [x] The app runs on a Samsung Galaxy Tab A11+.
- [x] The app runs in landscape only.
- [ ] The layout adapts to the size of the screen, so that the same screens fit
      the Galaxy Tab A11+ and the iPad Pro 11".
- [x] The app takes its input only from a digital piano over MIDI. See
      [MIDI input](midi.md).
- [x] While the player practices, the app never waits for the player and never
      pushes the player along with a timer. It follows the player. See
      [Follower](follower.md). [Playback](playback.md) is a different mode,
      where the app controls the position. [Training](training.md) is the only
      mode that waits for the right notes and scores the time that the player
      takes.
- [x] The screen of the tablet stays on while the player screen is open, because
      the player doesn't touch the tablet while playing.
- [x] The follower engine has no platform or UI code, so that an iPad app can
      use it later.

## Language

- [x] The app has a Finnish and an English version of all its texts.
- [x] The player can switch the language in the app. The app remembers the
      choice.
- [x] The note names follow the language. See
      [Note inspector](note-inspector.md).

## Saved data

The app saves the scores that the player imports and the recorded practice
sessions. The format of the saved data changes while the app is being developed,
and the scores and recordings that the player has already saved must keep
working. Until the owner starts to practice with the app, the format can change
without upgrading the saved data.

- [ ] Scores and recordings saved with an older version of the app work in the
      latest version. The app upgrades them to the latest format on its own.
- [ ] If the app can't upgrade one score or recording to the latest format, it
      shows that item as broken. The other items work as before.
- [ ] Tests cover the upgrades of the saved data, because a bug there breaks the
      scores and recordings that the player has saved.

## Later

- [ ] An iPad app runs on an iPad Pro 11" (2nd generation, 2020), and uses the
      same follower engine and screens as the Android app.

## Not required

The app is a hobby project for the owner and the owner's children. The items
here are decisions, not gaps. Agents don't build guards for them, and reviews
don't raise them. If one becomes a real problem, the owner fixes it then.

### Other input

The app has no microphone or audio input for acoustic pianos. That would be a
separate and much harder project.

### Bugs

A bug gets fixed when someone finds it. The app doesn't need crash reporting,
analytics, or code that guards against such bugs.

### Other screens

The app is for the owner's two tablets. Its layout adapts to the size of the
screen, so it may work on other devices too, but agents don't check how it looks
on other screen sizes or devices. The app has no portrait layout and no layouts
for phones or small tablets.

### Speed

The app has no targets for speed, such as a load time, beyond what the
[Follower](follower.md) spec says about following the player. If the app works
well on the owner's devices, it's fast enough. Agents don't optimize before a
slow case shows up.

## Free choices

- The language that the app starts with before the player picks one, such as the
  language of the device.

- The code's internals, such as the API between the engine and the app shell,
  the format of the saved data, and the split into modules. They follow good
  practices of software architecture, and they keep to the rules of
  [Saved data](#saved-data). The owner asks for changes when needed.
- How much of the code the tests cover, beyond the tests of the saved data
  upgrades and the recorded sessions in [Sessions](sessions.md).
