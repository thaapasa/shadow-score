# Shadow Score

A native tablet app for piano practice. It shows sheet music, follows the
player's MIDI input, and marks notes as hits or misses without ever waiting for
the player. The project is in planning, and there is no app code yet.

- [README.md](README.md): the concept, the platform decisions, the roadmap, and
  the development setup.
- [ARCHITECTURE.md](ARCHITECTURE.md): the parts of the app, the planned
  repository layout, and how the follower works.
- [specs/README.md](specs/README.md): the requirements.
- [GLOSSARY.md](GLOSSARY.md): the musical terms and the names of the parts of
  the app. Use these terms in the docs, the specs, and the code.
- [design/ShadowScore/README.md](design/ShadowScore/README.md): the UI design.

## Working on the project

- Claude writes the code, and the owner tests it at the piano. Keep each round
  small enough for the owner to test in an evening.
- The iPad is the first planned platform, but an Android app may follow. Keep
  the follower engine free of platform and UI code, so that both apps can share
  it.
- Building the iPad app needs Xcode on macOS. In a Linux environment, you can
  work on the engine and the docs, but you can't build or run the iPad app.
- When the follower gets lost in a recorded session, turn the recording into a
  regression test before you fix the engine.

## Commands

- `mise install`: install the project tools.
- `mise run format`: format the docs and the config files with Prettier.
- `mise run lint`: run the checks that CI runs.

## Specs

Requirements live in `specs/`, one file per app area. See `specs/README.md` for
the format.

- Read the relevant spec before planning or implementing a feature.
- Add new requirements as unchecked items (`- [ ]`).
- Format the specs with Prettier after editing them: `mise run format`.
- Tick a requirement (`- [x]`) in the same commit that implements it.
- Ask before changing or removing an existing requirement.
- The "Not required" sections list what the app skips on purpose. Don't build
  those things, and don't raise them in reviews. The "Free choices" sections,
  and any behavior that no requirement names, are yours to decide.
- Each spec can end with an "Open questions" section. Ask the user before you
  implement anything that depends on an open question.

## Design

The UI design is a Brilliant project in `design/ShadowScore/`. See
`design/ShadowScore/README.md` for its structure and for how it maps to the
code. Code reviews skip `design/`.
