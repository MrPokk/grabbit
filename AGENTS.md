# Agent guide

Grabbit is an Android media downloader: Kotlin, Compose Material 3, Hilt, Room, Coroutines/Flow. yt-dlp, FFmpeg and a Python runtime run on the device, so no server processes a download. The app downloads media; it does not play, stream or sync it.

## One task per change

- Keep each change to one problem or issue, including every caller it needs to finish it.
- Add every string the change needs and update the matching document. Add tests only where [Tests](docs/development.md#tests) allows them. Leave unrelated refactors, formatting, dependency bumps and opportunistic fixes out of the diff.
- Agree on separate changes for independent goals before implementing. Ask when behavior is unclear; do not invent requirements.
- Check `git status` before editing. Preserve existing work; never stage, revert or reformat unrelated files.
- Do not commit, push, open or close a PR, merge or rewrite history without explicit approval. Never force push to `main`; on other branches use `--force-with-lease`.
- Do not touch `version.properties` outside release work. Releases follow [`RELEASING.md`](RELEASING.md) and the `Release` workflow, never a manual tag, build or upload.

## Where to look

| Read | For |
| --- | --- |
| [`docs/development.md`](docs/development.md) | Area map, build setup, ABI splits, signing, checks, tests |
| [`docs/code-style.md`](docs/code-style.md) | Constants, dimensions, logging, errors, comments, suppressions, detekt limits |
| [`docs/strings.md`](docs/strings.md) | Translation sources, generated resources, keys, plurals, formats |
| [`docs/engines.md`](docs/engines.md) | yt-dlp and NewPipe, routing, fallback, caches, exceptions |
| [`docs/downloads.md`](docs/downloads.md) | Queue, concurrency, foreground service, file naming, saving |
| [`docs/database.md`](docs/database.md) | Room entity, history, migrations, schema export |
| [`docs/ui.md`](docs/ui.md) | Compose structure, routes, theme, dimensions, motion |
| [`RELEASING.md`](RELEASING.md) | Canonical release form and checklist |

Read the document for the area you touch before editing it. When behavior, structure or a command changes, update the matching document in the same change.

## Verify and report

- Run the checks your change affects from [`docs/development.md`](docs/development.md#checks) and format Kotlin with `./gradlew ktlintFormat`. Fix failures you introduce; report unrelated blockers without expanding scope.
- A failing check or CI job is a real result. Fix it, or report the job, the failing step and a log excerpt. Never describe a failing or unfinished job as passing, absent, unrelated or flaky without a log that proves it.
- adb checks (taps, screenshots, UI dumps, `uiautomator`) are slow. Use them only when asked or as a last resort. For UI behavior, ask for a manual check and name the screen, the action and the expected result.
- Review the final diff for unrelated changes, debug code and secrets. Report changes, commands, results, waivers and unverified behavior. Never invent verification.

## Parallel agents

- Delegate independent tasks when subagents are available; the main agent plans, assigns scopes and dependencies, reviews and integrates. If they cannot be started, say so instead of implying they ran.
- Before delegating, read this file, inspect `git status`, split tasks and avoid overlapping files. Shared files (Gradle, `Routes`, `Config`, `Dimens`, database, DI, `i18n`, shared UI) get one owner or are handled sequentially.
- Each worker gets its own worktree and branch `agent/<task>` from the same recorded base commit:

  ```bash
  BASE=$(git rev-parse HEAD)
  git worktree add ../grabbit-worktrees/ui -b agent/ui "$BASE"
  ```

- Workers stay in scope, inspect their diff, build and check when practical, commit to their branch and report the commit hash, files, status, dependencies and blockers. Workers do not merge.
- Merge completed branches one at a time after review, resolving conflicts deliberately. Never blindly pick a conflict side, reset another worker's work or delete unmerged changes. Remove a worktree only after its commits are integrated and the tree is clean.

## Commits and PRs

- Use Conventional Commits, imperative, first line under 72 characters: `feat:`, `fix:`, `refactor:`, `perf:`, `docs:`, `build:`, `chore:`, `test:`, `style:`.
- Write issues, PR bodies, comments and commit messages plainly, then apply [`skills/unslop/SKILL.md`](skills/unslop/SKILL.md) before publishing.
- Name branches `<type>/<short-kebab-case-description>`.
- Keep the PR body to a few factual sentences without lists. Describe what changed and why; omit filler, marketing and claims the diff does not support.
- Reference a fixed issue with `fixes: #<issue>` or `resolves: #<issue>`; use `related to: #<issue>` when the PR does not resolve it.
- Release notes are generated from commits: no `@`-mentions and no invented sections.
