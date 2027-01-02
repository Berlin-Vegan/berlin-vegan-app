# The new Android app replaces the current one

Decided on 2026-12-26.

## Context

The Play Store shows more than 10,000 downloads of the current app. With another application ID, all these users would have
to find and install the new app themselves.

## Decision

The application ID stays `org.berlin_vegan.bvapp`, so existing users get the new app as an update. The new app takes over
their favorites.

## Consequences

- The release needs the signing key of the current app, and its version code must be higher than 37.
- The apps for testers have IDs of their own, so they live next to the one from the store.
- Whether the new app replaces the current one is up to Berlin-Vegan and not decided yet.
