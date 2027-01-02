# The UI tests on iOS are not required for a merge

Decided on 2026-12-30. Since 2027-01-02, the tests run at night on `main` instead of after every merge.

## Context

A pull request can only be merged if the job "Required checks" has passed. GitHub does not always have a free Mac, and the
UI tests of the iOS app take long.

## Decision

These tests run for a pull request that changes the iOS app, but they do not block the merge. On `main`, they run at night.
Admins of the repository can merge without the required checks.

## Consequences

- The author of a pull request has to look at the result.
- A missing Mac does not make the CI of a commit on `main` fail.
- If the tests have passed on a Mac of the author, the pull request can skip them, see
  [Build and test](../ios.md#build-and-test).
