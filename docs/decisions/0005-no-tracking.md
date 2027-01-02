# No tracking and no crash reports

Decided on 2026-12-26.

## Context

Statistics and crash reports would help to find mistakes, but they send data about the users to somebody else.

## Decision

For now, the apps have neither of them. They do not send the location of the user anywhere.

## Consequences

- After a release, the crash reports come only from the Play Console and App Store Connect.
- A new server, permission or stored file changes the privacy policy, see [Before every release](../release.md#before-every-release).
