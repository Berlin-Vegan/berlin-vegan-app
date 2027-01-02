# Android 10 and iOS 26 are the oldest versions

Decided on 2026-12-29.

## Context

Each older version needs code and tests of its own.

## Decision

The apps run on Android 10 (API level 29) and iOS 26 or later. Android 10 introduced the dark theme for the whole system.

## Consequences

- The UI tests run on Android 10 and on the newest Android version.
- Somebody with an older phone keeps the current app and gets no update.
