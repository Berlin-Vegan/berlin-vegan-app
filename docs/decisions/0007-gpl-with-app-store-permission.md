# GPL 3 with a permission for the App Store

Decided on 2026-12-30.

## Context

The old apps are licensed under the GPL. Version 2 does not fit, because most libraries use Apache 2.0. The terms of the
App Store put restrictions on the users that the GPL does not allow.

## Decision

The code is licensed under the GPL, version 3, with an [additional permission](../../APP-STORE-EXCEPTION.md) for the App
Store under section 7.

## Consequences

- Code under the GPL from other projects does not have this permission and must not get into the iOS app.
- The name, the logo and the content of Berlin-Vegan are not part of the license.
- The new app is written from scratch and copies no code from the old ones.
