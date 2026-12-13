# Release checklist

Everything here is prepared but **nothing is active**: no CurseForge/Modrinth project, no tokens, no release
workflow. Go through this list when the first public release is decided.

## Decisions still open (author)
- [ ] **License** (`mod_license` in `gradle.properties`, plus a `LICENSE` file). Common choices for mods:
  - `MIT`: anyone can reuse the code, as long as they keep the copyright notice.
  - `LGPL-3.0`: derivatives of the mod itself must stay open, but other mods can still depend on it.
  - `All Rights Reserved` (current): nobody may redistribute it without permission. Modpacks then rely on the
    CurseForge / Modrinth distribution permissions.
- [ ] **Author name** (`mod_authors` in `gradle.properties`, currently `TODO`).
- [ ] **Final mod name**: "Stellar Harvest" is still provisional. Check that it is free on CurseForge and Modrinth.
- [ ] **Version**: `0.1.0` (alpha) or `1.0.0`?

## Assets
- [x] Logo: `docs/publishing/logo.png` (400×400, project avatar), also bundled as the in-game mod list logo
  (`stellarharvest_logo.png`). Regenerate with `python tools/logo.py .`
- [ ] Screenshots (3–5): the four machines, the fleet terminal, the receiver piped into storage, JEI pages.
- [ ] Optional banner for the description (1200×300).

## Project pages
- [ ] CurseForge project (https://authors.curseforge.com/): category *Technology / Processing / Energy*,
  game version 1.21.1, loader NeoForge, Java 21.
- [ ] Modrinth project (https://modrinth.com/dashboard): same metadata, environment client + server.
- [ ] Description: paste `docs/publishing/DESCRIPTION.md`.
- [ ] Relations: JEI and Jade as **optional** dependencies, no required dependency.
- [ ] Source / issues links: https://github.com/Seazs/Stellar-Harvest

## Each release
1. Bump `mod_version` in `gradle.properties` and add a section to `CHANGELOG.md`.
2. `./gradlew runData build runGameTestServer`: everything green.
3. Test the jar in a fresh ATM10 instance and in a world that has an existing fleet.
4. Tag the commit `v<version>` and upload `build/libs/stellarharvest-<version>.jar` with release type alpha,
   beta or release, plus the changelog.

## Automation (later, when asked)
`docs/publishing/release-workflow.yml` is a ready-made GitHub Actions workflow that builds and publishes to
CurseForge and Modrinth when a `v*` tag is pushed. To enable it:
1. Create the two projects and note their IDs.
2. Add repository secrets `CURSEFORGE_TOKEN` and `MODRINTH_TOKEN`.
3. Fill the project IDs in the file and move it to `.github/workflows/release.yml`.
