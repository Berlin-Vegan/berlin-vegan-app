# The apps load the complete calendars

Decided on 2026-12-26.

## Context

The events are in two public calendars of Google. The interface of Google Calendar can return only the coming events, but
it needs an API key. The iCal files need none, but they contain all events since the beginning. The main one has 2.4 MB
compressed.

## Decision

The apps load the two iCal files, at most once a day and on a manual refresh. They read them line by line and store only
the events of the next 12 months.

## Consequences

- Google sends no `ETag` and no `Last-Modified`, so every refresh is a full download.
- Old events should move to an archive calendar later. Without those older than two years, the main file has about 0.35 MB
  compressed. Recurring events that still take place must stay.
- The apps calculate the dates of recurring events themselves.
