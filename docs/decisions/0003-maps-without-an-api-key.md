# Maps without an API key

Decided on 2026-12-29.

## Context

The map is the main part of the app. It should cost nothing, also with many users, and give away as little data about them as
possible. The code is public, so a key for a map service would be public too.

## Decision

The Android app uses MapLibre with OpenFreeMap, the iOS app uses Apple Maps. Neither needs a key.

## Consequences

- The Android app has a map style of its own, see [Map style](../android.md#map-style).
- It has to name OpenStreetMap and OpenMapTiles on the map.
- OpenFreeMap sees the IP address of the phone, so the privacy policy names it.
