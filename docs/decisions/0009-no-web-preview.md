# The web preview is removed

Decided on 2027-01-02.

## Context

The Android app also ran in the browser, as a preview for testers that was never published. Nobody needed it, and it had
code, libraries and tests of its own.

## Decision

The preview is removed. Commit `3984d1c` is the last one on `main` that has it. There, `docs/web-preview.md` and the section
"Later: web version" in `docs/concept.md` describe how it worked and what was still open.

## Consequences

The Android modules keep their source sets `commonMain` and `androidMain`, although there is only one platform now. Merging
them would move almost every file.

Two things to know before it comes back:

- The preview had to be on the server of the website, because browsers do not load the photos and calendars from
  elsewhere. The code of the app then runs on the same domain as the login of WordPress. An address of its own, which
  passes the requests on, would keep the two apart.
- Kotlin/Wasm was not possible, because MapLibre Compose 0.20.0 does not support it.
