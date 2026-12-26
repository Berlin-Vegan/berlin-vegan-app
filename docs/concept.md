# Concept

Status: draft for discussion, 2026-12-26. All counts and sizes were measured on
that day.

## Goal

Replace the current Berlin-Vegan app, which is built with Qt and Felgo, with a
new native Android app. It uses the existing data from berlin-vegan.de and the
look of the [Stitch design](design/README.md).

## Decisions

| Topic | Decision |
|---|---|
| Role | Official successor of the current Berlin-Vegan app |
| Platform | Android first, iOS possibly later |
| Oldest Android version | Android 10 (API level 29), which introduced the system-wide dark theme |
| Technology | Kotlin with Compose, structured so that iOS can be added |
| Releases | Several milestones: places first, then events, then magazine and home |
| Map | MapLibre with OpenFreeMap tiles, no account or API key |
| Calendar | Load the complete iCal feeds without an API key. Old events move to an archive calendar later |
| Design | The Stitch export is the template and is adapted to Android |
| Privacy | No tracking and no crash reports for now. The app does not send the user's location anywhere |

Everything below is a proposal until it is listed here.

## Scope

### Milestone 1: places

- Map with restaurants and shops, and a switch between the two
- Own location on the map: a blue dot with a cone in the viewing direction, and a
  button that moves the map there
- List sorted by distance, search and filters
- Detail page: description, opening hours, address, contact, photos, link to the
  review if there is one, route in the installed maps app
- Favorites, stored on the device
- Works offline with the last loaded data. The map background may need a
  connection, see open questions
- German and English, following the system language. Light and dark theme

The map is the start screen until articles exist.

### Milestone 2: events

- List and month view, detail page
- Add a single event to the device calendar

### Milestone 3: magazine and home

- Articles and reviews from the website
- Home screen that combines places, events and articles

### Later: web version

- The app also runs in the browser, so people can try it without installing it. Like
  Android, it gets a thin shell around the shared code.
- All libraries used so far support Kotlin/JS. MapLibre Compose 0.20.0 does not
  support Kotlin/Wasm, so the web version has to use Kotlin/JS for now.
- The servers for the places and the map tiles allow requests from other websites.
- The UI is drawn on a canvas. Search engines cannot read it, so it does not replace
  the website.
- Nothing has been built or tested for the web yet.

### Not planned

- Star ratings, menus and the "I'm in" button with attendee counts. The design
  shows them, but no data source exists.
- User accounts and a backend of our own
- Push notifications. The bell icon in the design is dropped.

## Data sources

| Content | Source | Size |
|---|---|---|
| Restaurants | <https://www.berlin-vegan.de/app/data/GastroLocations.json> | 149 entries, 0.3 MB |
| Shops | <https://www.berlin-vegan.de/app/data/ShoppingLocations.json> | 87 entries, 0.1 MB |
| Events, main calendar | <https://www.google.com/calendar/ical/berlin.vegan%40googlemail.com/public/basic.ics> | 6,480 entries, 7.6 MB, 2.4 MB compressed |
| Events, Facebook import | <https://calendar.google.com/calendar/ical/ep1jalcise1hi3bqses9hk23npgfcuce%40import.calendar.google.com/public/basic.ics> | 5 entries |
| Articles and reviews | <https://www.berlin-vegan.de/wp-json/wp/v2/posts> | paged |

The JSON fields are specified in
[berlin-vegan-data-js](https://github.com/Berlin-Vegan/berlin-vegan-data-js/tree/master/src/main/model/json/native).

### Restaurants and shops

- `vegan` is 5 for fully vegan, 4 for vegetarian and 2 for omnivore, the last two
  with declared vegan options. All restaurants are 5. Shops are split 30, 26
  and 31, so only shops need a vegan filter. Pin colors follow
  the website: green with a V, orange and red. Orange and red differ only in color,
  so the card and the detail page also show the status as text.
- 122 restaurants and 23 shops have photos. Entries without one use the compact
  card from the design.
- Opening hours can be missing completely. The app then shows `openComment` if it is
  set and never claims that the place is closed. If only some days are missing, the
  place is closed on these days.
- The detail page lists only features with the value 1 (yes). 0 (no) and -1
  (unknown) are not shown.
- `district` is "Berlin" for every restaurant and empty for every shop. A
  neighborhood such as Rixdorf has to be added at the source or derived from the
  postal code or coordinates.
- The server sends `Last-Modified`, so the app can ask for changes instead of
  downloading everything again.

### Events

- The app loads both feeds at most once a day and on manual refresh, and only when the
  user opens the events. It reads them line by line in the background and stores only
  the current events and those of the next 12 months.
- Google sends no `ETag` or `Last-Modified`, so every refresh is a full download.
- Archiving events older than two years would cut the main feed to about
  0.35 MB compressed.
- 41 recurring events started in the past and have no end date. They must stay
  in the main calendar as long as they still take place.
- The two feeds overlap. An event with the same start and a title that contains the
  other one is shown once, with the data of the main feed. If both have an address and the
  postal codes differ, the app shows both, so no address is hidden.
- 219 of the 226 current entries have only a link as description. The detail page then
  shows a button instead of the text.
- Some entries have mistakes, for example a cooking class in the year 2042. The limit of
  12 months hides it.
- The feeds have no categories, prices or registration fields. The colored
  category dots are left out until the source provides categories.

## Design changes for Android

- Theme: Material 3 with the Stitch color roles, for example primary `#426600`,
  secondary `#3B692B`, tertiary `#7B5500` and background `#FBF9F1`. The smallest
  label size is 10 px and should be larger.
- Bottom bar: Home, Map, Events, Magazine, More, with the Material indicator on
  the active item. Items appear with their milestone.
- Top bar: name of the current section instead of the logo on every screen
- Language switch: moves from the top bar to the settings
- List and month switch: Material segmented buttons next to the title, which saves a row
- Map: teardrop pins in the colors of the website map. The user's location is a blue
  dot instead of a green one, as in most map apps and easy to tell from the pins.
- List: a sheet that slides over the full-screen map instead of a page with a small map
  above the list. Star ratings, menus and neighborhoods are missing in the data and
  left out.
- Fonts: the system font of the phone instead of Plus Jakarta Sans and Inter.
- App icon: the logo from the icon of the old app, redrawn as a vector on the dark green
  of the new app. Android 13 and newer can color it to match the wallpaper.
- Detail page of a place: route, call, website, email and review are round buttons in one
  row, only those that the place has. The page of an event has the same buttons for route,
  website and calendar entry. The design has no detail page.
- New: dark theme, shopping screens, detail pages, and states for loading,
  errors, no results and missing location permission

## Technology

| Area | Proposal |
|---|---|
| Language and UI | Kotlin, Compose Multiplatform, Material 3 |
| Modules | `composeApp` for shared code, `androidApp` as a thin Android shell. iOS gets its own shell later |
| Structure | UI, logic and data are separate, so iOS can reuse the Compose UI or get a SwiftUI one |
| Map | MapLibre Compose with OpenFreeMap tiles and our own color style |
| Network and JSON | Ktor client, kotlinx.serialization |
| Local storage | SQLite through Room or SQLDelight |
| iCal | A small reader of our own for the file, lib-recur for recurring events |
| Tests | Unit tests for parsing, opening hours, recurring events and duplicates |

Library versions are pinned in a Gradle version catalog.

### State of milestone 1, 2026-12-26

All features of milestone 1 are built. Almost all of it is shared code, only the
start of the app and the screen rotation are Android code. It was tested by hand on
emulators with Android 10 and Android 17 and starts on a Pixel 8. iOS is untested.

The map and the list show the same places. Search, switch and filters above them are
shared, so a choice on the map also applies to the list.

The list is a sheet at the bottom of the map. It opens with a pull, a tap on its heading
or the search key of the keyboard, and closes with a pull down or the back gesture. A tap
on a pin shows the place in the same sheet. A tap there, a swipe up or another tap on the
pin opens the detail page. A swipe down, the back gesture or a tap beside the pin brings
the list back. If the sheet would cover the pin, the map moves the pin to the center.

- The search looks at name, address, category, description and directions. Every word
  has to match. Case and accents do not matter.
- The list is sorted by distance if the location is known, otherwise by name.
- "Open now" uses the time in Berlin. The data has no opening times for public
  holidays except in some comments. On holidays the app uses the times of Sunday, as
  the old app did, and shows a hint that they may differ.
- The app calculates the Berlin holidays, including 8 March and the single holiday on
  17 June 2028. If the law changes, `PublicHolidays.kt` needs an update.
- The places are stored after every download. The app shows the stored places first and
  then asks the server for changes. It uses `If-Modified-Since`, because the server
  ignores its own `ETag` for compressed files.
- Favorites are stored as a list of place IDs. After an update the app takes over the
  favorites of the old app. It finds only those whose ID still exists in the data.
- Places and favorites are two small files, written with kotlinx-io. That library was
  already part of the app through Ktor, a database or DataStore would be a new one.
- Photos and map sections that were already shown also work without a connection.
- The app stays in portrait. In landscape the header and the sheet cover most of
  the map, so rotation needs its own layout first. Android 16 and newer ignore the lock
  on tablets, there the search and the switch are next to each other.
- MapLibre Compose stays at 0.20.0 for now. Later versions need Android SDK
  platform 37.2.
- Coil, which loads the photos, stays at 3.6.3 for the same reason.
- The OpenGL engine is used because it also runs on phones without usable Vulkan
  drivers.
- Nearby pins are grouped into a circle with a number, because they overlap a lot in
  the inner districts. A tap on the circle zooms in until the group splits.
- The app asks for the location permission only after a tap on the location button.
  If the permission is denied for good or location is turned off, a message leads to
  the system settings. The rest of the map works without the permission.
- The viewing direction comes from the compass of the phone and needs no extra
  permission. The cone gets wider when the compass is less accurate. The app adds
  5 degrees, the difference between magnetic and true north in Berlin.
- A tap on a pin selects it right away. The click callbacks of MapLibre Compose wait
  about 300 ms for a double tap, so the app detects taps on pins itself. A double tap
  still zooms in.

### State of milestone 2, 2026-12-26

List, month view, detail page and calendar entry are built. A bar at the bottom switches
between the map and the events.

- lib-recur calculates the dates of recurring events. It is a Java library, so iOS needs
  another one behind the function `recurrences`. A library for both platforms,
  rrule-kmp, exists, but its first version is only a few months old.
- The reader of the calendar file supports what Google Calendar writes, including
  exceptions and moved dates. For the main feed of 2026-12-26 it found the same 1,272
  events as a separate calculation with python-dateutil.
- An event with a mistake is skipped. If a download breaks off, the app keeps the old
  events.
- The button "Calendar" opens the calendar app with a filled entry, so the app needs no
  permission. For a recurring event it adds only the chosen date.
- The user swipes from month to month. Another month selects its first day.
- The list has a row with the days on top. A tap scrolls the list to that day, and the row
  follows the list. The arrows for the month from the design are only in the month view.
- A swipe to the left or right on the events below the month shows the next day or the one
  before. The list does not have this, there it would only scroll.
- A tap on "Events" in the bottom bar goes back to today if the events are already open.
- An icon marks the events with a description, because the page of the others shows little
  more than the list.
- One to four dots and a color show how much happens on a day: 1, 3, 5 and 7 events are the
  limits. The colors differ in lightness by the same step, so they also work with a color
  vision deficiency. A frame marks today.
- There are no links to subscribe to the feeds, because the app shows all events itself.
- Search and filters for events are not planned yet. The feeds have no categories.
- All-day events are passed on at noon in UTC. Android documents midnight in UTC, but
  Google Calendar then added a day.
- The entry was tested with Google Calendar on Android 10.

## Testing and CI

The CI pipeline is a GitHub Actions workflow, `.github/workflows/ci.yml`. It runs for
every pull request and every push to `main`, unless only documentation has changed:

1. Unit tests, Android lint and a debug build
2. UI tests in the emulator on Android 10, the oldest supported version, and on the
   newest Android version

The UI tests cover the main path: the map loads, a tap on a pin shows the place, the
detail page opens, and going back shows the same map section. They use fixed test
data instead of the live data, so a change on the website cannot break them. A second
test searches a place in the list and keeps it as a favorite. A third one opens an event
from the list and finds it in the month view. A fourth one jumps to a day in the list.

The UI tests use UI Automator, which reads and taps the screen from the outside. The test
environment of Compose does not work with MapLibre Compose 0.20.0, because it runs map
code outside the main thread.

On 2026-12-26 the app passed a test by hand on an Android 10 emulator: map, list,
search filters, own location, detail page, favorites, start without a connection and
dark theme. It has to pass again before the first release.

Dependabot (`.github/dependabot.yml`) proposes updates once a month: one pull request
for libraries, plugins and Gradle, and one for the GitHub actions. CI shows whether the
app still builds and passes the tests. Coil from 3.7.0 and MapLibre Compose from 0.21.0
are left out, because they need Android SDK platform 37.2.

## Release

- The application ID stays `org.berlin_vegan.bvapp`, so existing users get the
  new app as an update. The Play Store shows more than 10,000 downloads and the
  last update on 2024-06-09.
- The version code must be higher than the highest one in the Play Store. The old
  repository contains 37 (version 3.7.0). The new app starts at 4.0.0.
- Needed from the current account holder:
  1. The signing key and its passwords, handed over through a password manager
  2. Whether Play App Signing is active
  3. The transfer of the app to the new developer account
- If the signing key is lost and Play App Signing is not active, the existing app
  cannot be updated and a new store entry is needed.
- Development does not depend on the handover. Test builds use a debug key.
- Signing keys and passwords never go into this repository.

## Licenses

- Website content belongs to the project owner. Photos from venues or volunteers
  need permission that covers the app.
- The old apps are licensed under the GPL, the web map under the AGPL. The new
  app is written from scratch and copies no code from them.
- OpenStreetMap requires visible attribution on the map.

## Open questions

1. Is the original signing key available, and is Play App Signing active?
2. Should the map background work offline? That needs a Berlin map file on our own
   web server that the app can download.
3. Which license does the new app get, and will the repository be public?
4. Can districts and event categories be added at the source?
