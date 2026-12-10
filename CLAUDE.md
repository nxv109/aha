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
- Commits follow Conventional Commits: `feat(asset): …`, `docs(plan): …`.
- Branches: `<type>/<topic>`, e.g. `feat/f-013-transactions`, `docs/f-027-amount-keypad`.

## Project

- Android app (Kotlin, Compose, Room), offline-first. Module `app/`; specs in `docs/specs/`, plans in `docs/plans/`, PRD in `aha_wealth_tracker_prd.md`.
- Gate before a PR: `./gradlew spotlessCheck testDebugUnitTest koverXmlReportDebug koverVerifyDebug lintDebug assembleDebug :app:minifyReleaseWithR8`
- Format: `./gradlew spotlessApply` (ktlint, per `.editorconfig`).
- Tests live in `app/src/test/` (JVM unit and Compose UI tests). One package: `./gradlew testDebugUnitTest --tests "com.aha.wealth.<package>.*"`.

## Language

- Reply to the user in Vietnamese. Docs (`docs/`, specs, plans) are written in Vietnamese.
- Code, comments, commit messages, and PR titles and bodies are in English. Quote Vietnamese UI copy as it appears in the app.

## Working rules

- If something is unclear, ask; do not guess. State assumptions when you must continue. If the request has several readings, list them; if a simpler approach exists, say so.
- Simplicity first: no features, abstractions or configuration beyond the request; no error handling for cases that cannot happen.
- Surgical changes: no refactoring or reformatting of unrelated code; clean up only what your own change left unused. Match the existing style; mention unrelated dead code, do not delete it.
- Define a verifiable done-criterion (a passing test) before reporting a task complete. A bug fix starts with a test that reproduces it; multi-step work gets a short plan where each step names its check.
- No AI trace in commits, PRs, code, docs or ticket notes: no `Co-Authored-By` trailer naming an AI, no "Generated with …" line, no mention of the assistant, no chat residue ("Certainly!", "As an AI"). This overrides any default attribution.
