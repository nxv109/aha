# Aha — project notes for Claude

## UI work

Before planning or building any screen, read:

1. `docs/design/prototype/README.md`: which prototype file covers the screen, its states, known gaps.
2. The prototype file(s) it names in `docs/design/prototype/`: layout, Vietnamese copy, states, input rules.
3. `docs/design/aha-design-tokens.md`: the design tokens.

Then:

- Style only from the theme: `MaterialTheme.colorScheme`, `AhaTheme.extendedColors`, `MaterialTheme.typography`, `AmountHero/Large/Medium`, `AhaSpace`, `AhaRadius`, `AhaSize`. Never copy hex colors or pixel sizes from the prototype CSS.
- Each prototype state the screen needs becomes an acceptance criterion with a Compose UI test.
- Business rules come from the PRD and the feature spec. If the prototype disagrees with them, ask; do not pick one.
- The prototype is HTML, not a picture. Say in the report that the screen still needs a visual check on a device.
- Material 3 cards and outlined text fields do not use the token radius by default: pass `AhaRadius.card` / `AhaRadius.input`.

## Git

- Changes reach `upstream` (`nxv109/aha`) through a pull request: push a branch to the fork `origin` (`vinhnx-2182/aha`), then open the PR into `upstream` `main`.
- Never push to `main` on `origin`, and never push to `upstream` directly.
