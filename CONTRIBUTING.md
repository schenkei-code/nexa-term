# Contributing to NexaTerm

Thanks for wanting to improve this project. This document is short on ceremony
and long on what will actually get your patch merged.

## Ground rules

- Be kind. See [`CODE_OF_CONDUCT.md`](CODE_OF_CONDUCT.md).
- One change per PR. Drive-by refactors belong in their own PR.
- Explain the *why*, not just the *what*, in the PR description.
- Security issues go through [`SECURITY.md`](SECURITY.md), not public issues.

## Workflow

1. Fork the repo and create a feature branch off `main`.
   - Branch names: `feat/...`, `fix/...`, `docs/...`, `refactor/...`, `chore/...`.
2. Make your changes and commit with [Conventional Commits](https://www.conventionalcommits.org/).
3. Sign off every commit using `git commit -s` (Developer Certificate of Origin).
4. Run the platform-specific checks below.
5. Open a PR against `main` and fill in the template.

### Commit messages

```
feat(ios): add Liquid Glass tab bar
fix(android): prevent IME flicker on rotation
docs(readme): clarify Mosh requirements
```

Keep the subject under 72 characters. Wrap the body at 100.

## Issues

- **Bug report** — use the [bug report template](.github/ISSUE_TEMPLATE/bug_report.md).
  Include OS, device, app version, reproduction steps and logs.
- **Feature request** — use the [feature request template](.github/ISSUE_TEMPLATE/feature_request.md).
  Explain the user problem before proposing a solution.
- **Question** — prefer GitHub Discussions.

## Coding standards

### iOS / Swift

- Format with `swift-format` (Apple) using the project config.
- Lint with [SwiftLint](https://github.com/realm/SwiftLint). Default rules plus
  the overrides in `.swiftlint.yml`.
- Tests live in `apps/ios/MobileTerminalTests/`. Run with `tuist test` or ⌘U.

### Android / Kotlin

- Format and lint with [ktlint](https://github.com/pinterest/ktlint) — run
  `./gradlew ktlintCheck` locally, CI runs the same.
- Tests live in `apps/android/app/src/test/`. Run with
  `./gradlew :app:testDebugUnitTest`.

### Backend / Python

- Format + lint with [Ruff](https://docs.astral.sh/ruff/).
  `ruff check .` and `ruff format .` must both be clean.
- Type-check with `mypy backend/`.

### Shared / TypeScript

- Format with [Prettier](https://prettier.io/).
- Lint with [ESLint](https://eslint.org/).
- Tests use `vitest`.

## Tests

Please add or update tests for any behaviour change. A PR that touches the
stream-json parser without a parser test will not be merged.

## Review

Maintainers try to respond within a week. If your PR has been sitting for
longer than that, ping it politely.

## License

By contributing you agree that your contributions are licensed under the
[MIT license](LICENSE) of this project.
