# A native app for each system

Decided on 2026-12-29.

## Context

The current app is built with Qt and Felgo and runs on both systems with the same code. The new one started with Kotlin
and Compose for Android. The app for iOS was first to use the Kotlin module `shared`. But Kotlin 2.5 has no compiler for
iOS that runs on Macs with an Intel processor, and every contributor on a Mac would need the tools of both worlds.

## Decision

Android uses Kotlin with Compose, iOS uses Swift with SwiftUI. Both apps have the same content. They share only the texts
and the test cases in `testdata`.

## Consequences

- A developer for iOS needs only Xcode.
- A change to the logic has to be made twice. The test cases are for both apps, see
  [Bugs in both apps](../../README.md#bugs-in-both-apps).
- The app for iOS uses the bars, lists and controls of the system, so later changes of the design come from iOS.
