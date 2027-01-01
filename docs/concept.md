# Concept

Status: draft for discussion. All counts and sizes were measured on 2026-12-26.

## Goal

Show what new native apps for Android and iOS could look like for Berlin-Vegan. They use the
existing data from berlin-vegan.de and the look of the Google Stitch design. If
Berlin-Vegan decides for them, they replace the current app, which is built with Qt
and Felgo.

## Decisions

| Topic | Decision |
|---|---|
| Role | Proposal for the successor of the current Berlin-Vegan app, not decided yet |
| Platforms | Android and iOS, with the same content |
| Oldest versions | Android 10 (API level 29), which introduced the system-wide dark theme, and iOS 26 |
| Technology | Kotlin with Compose for Android, Swift with SwiftUI for iOS. The two share only the texts and some test cases |
| Milestones | Places first, then events, then blog and home. All three are built |
| Map | MapLibre with OpenFreeMap tiles on Android, Apple Maps on iOS. Both need no API key |
| Calendar | Load the complete iCal feeds without an API key. Old events move to an archive calendar later |
| Design | The Stitch export is the template and is adapted to each system |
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

### Milestone 2: events

- List and month view, detail page
- Add a single event to the device calendar

### Milestone 3: blog and home

The blog comes first, because the home screen shows its latest articles.

- Blog: a list of all articles except the reviews, with its own item in the bottom bar.
  Articles open in the app, with a button to share the link to the website. The review button
  of a restaurant opens the review in the app too.
- Home screen, which becomes the start screen. From top to bottom:
  1. Search for places, events and articles, on Android on a page of its own, on iOS in the navigation bar
  2. The green card for the map, as in the design, with the number of all places and of
     those added in the last six months
  3. Up to four places nearby that are open now. As long as the user has not decided about the location, a card
     explains what it is good for, and its button asks for the permission. After a "no" this part is missing.
     After a "yes", a short animation shows that the app searches for places. It also says if nothing is open or if
     the position is not found. The design does not have it.
  4. The next three events
  5. The latest two articles, one large and one small
  6. A small card about donations. Its button opens the donation page of the website in
     the browser.
- More: links for taking part, the city map and the list for Google Maps, the contact page, and the page about
  the app with the version, feedback, privacy policy, imprint and licenses

### Later: layout for tablets

For now, tablets show the pages of the phone with a limited width. A layout of its own comes after
the first release, as Material 3 recommends for wide screens:

- A navigation rail at the side instead of the bottom bar.
- Two columns, for example the list of the places next to the map, or a list next to the details.
- Tablets held upright and foldable phones need a decision of their own about when to use two columns.

### Later: web version

The app also runs in the browser, so people can try it without installing it. A first preview exists.
It is made for a computer and shows the app at the size of a phone, 412 x 900 px, in the middle of
the window. In a narrow window it fills the window. It is not published yet. See
[web preview](web-preview.md) for the commands.

How it works:

- The thin shell is in `composeApp/src/jsMain`. It uses Kotlin/JS, because MapLibre Compose 0.20.0
  does not support Kotlin/Wasm.
- The map draws into the same canvas as the app. Dialogs and photos stay inside the frame.
- A pressed mouse counts as a finger, so it can swipe. The back button of the browser and Escape go
  back.
- Downloads and favorites are kept in the local storage of the browser, about 0.8 MB.
- [ical.js](https://github.com/kewisch/ical.js) calculates recurring events. On 2026-12-27 it gave the
  same 1,272 events as the Android app. The calendar button downloads an `.ics` file.
- The route button opens OpenStreetMap.
- The font for emojis is in `composeApp/src/jsMain/composeResources`. The app has it from its own server, not from
  Google.

It has to be on the server of the website. Browsers do not load the photos for a page on another server, so the app asks
the server it comes from. Google does not allow browsers to load the calendars, so the server needs a copy. For local
tests, `composeApp/webpack.config.d/local-server.js` passes both on. See [web-preview.md](web-preview.md) for the
installation.

Open points:

- Tested on Linux with Chromium and Firefox. With WebKit, the engine of Safari, only the start
  screen and the map were tested. Safari on a Mac, Edge and phones are not tested.
- The UI is drawn on a canvas. Search engines cannot read it, so it does not replace the website.
  Whether screen readers can use it is not tested.
- There is no cone for the viewing direction on the map, and the share button is missing in browsers without a share
  menu, for example Firefox on a computer.
- The page with the licenses lists the libraries of the Android app, not ical.js, js-joda and the others
  that only the web version uses. This has to change before it is published, and the privacy policy has to
  cover the web version.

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
| Events, main calendar | <https://calendar.google.com/calendar/ical/berlin.vegan%40googlemail.com/public/basic.ics> | 6,480 entries, 7.6 MB, 2.4 MB compressed |
| Events, Facebook import | <https://calendar.google.com/calendar/ical/ep1jalcise1hi3bqses9hk23npgfcuce%40import.calendar.google.com/public/basic.ics> | 5 entries |
| Articles and reviews | <https://www.berlin-vegan.de/wp-json/wp/v2/posts> | paged |

The JSON fields are specified in
[berlin-vegan-data-js](https://github.com/Berlin-Vegan/berlin-vegan-data-js/tree/master/src/main/model/json/native).

### Restaurants and shops

- `vegan` is 5 for fully vegan, 4 for vegetarian and 2 for omnivore, the last two
  with declared vegan options. All restaurants are 5. Shops are split 30, 26
  and 31, so only shops need a vegan filter. Pin colors follow
  the website: green with a V, orange and red. Orange and red differ only in color,
  so the card and the detail page also show the status as text. On the card of a restaurant it is missing,
  because it would be the same for all.
- 122 restaurants and 23 shops have photos. The card of an entry without one only has the text.
- The list on the map, the start screen and the search show the photo small next to the text. They use the same font for
  the name as events and articles, so all cards look alike and stay low.
- Opening hours can be missing completely. The app then shows `openComment` if it is
  set and never claims that the place is closed. If only some days are missing, the
  place is closed on these days.
- The detail page lists features with the value 1 (yes). 0 (no) and -1 (unknown) are not
  shown, except that the app says if a place is not wheelchair accessible, because this
  matters before a visit. If only the toilet is not accessible, it says that instead. On Android, all this
  has a section of its own. iOS shows it in one card with the seats.
- `seatsIndoor` and `seatsOutdoor` are 0 for places without seats and also if nobody has
  entered a number, so the app shows only numbers above 0. The page names them, so it has no extra label for
  seats outside.
- `created` is the day of the entry and only restaurants have it. The app marks a place as new
  for six months, has a filter for new places and shows their number on the start screen.
- `district` is "Berlin" for every restaurant and empty for every shop. A
  neighborhood such as Rixdorf has to be added at the source or derived from the
  postal code or coordinates.
- The server sends `Last-Modified`, so the app can ask for changes instead of
  downloading everything again.

### Events

- The app loads both feeds at most once a day and on manual refresh. This happens at the
  start of the app, because the start screen shows the next events. It reads them line by
  line in the background and stores only the current events and those of the next 12 months.
- Google sends no `ETag` or `Last-Modified`, so every refresh is a full download.
- Archiving events older than two years would cut the main feed to about
  0.35 MB compressed.
- 41 recurring events started in the past and have no end date. They must stay
  in the main calendar as long as they still take place.
- The two feeds overlap. An event with the same start and a title that contains the
  other one is shown once, with the data of the main feed. If both have an address and the
  postal codes differ, the app shows both, so no address is hidden.
- 219 of the 226 current entries have only a link as description. The detail page then
  shows it under "Details from the organizer" and has no text.
- Some entries have mistakes, for example a cooking class in the year 2042. The limit of
  12 months hides it.
- The feeds have no categories, prices or registration fields. The colored
  category dots are left out until the source provides categories.

### Articles and reviews

- The 179 posts from 2011 to 2026 have the categories Blog (153) and Rezension (26). The
  app does not show the category, because it is almost always the same. The RSS feed is not
  used, because the WordPress interface returns all posts and their images.
- The date of an article always has its year, also in the current one. Dates of events only have it in other years.
- The page of an article shows the public name of its author next to the date. For 159 posts
  this name consists only of initials. It can be changed in WordPress.
- Most posts consist of paragraphs, headings, lists, links and images, about 70 have a
  gallery. The app draws them itself instead of using a web view.
- 5 posts contain a YouTube video. The app shows a link instead, so it loads nothing from
  Google.
- 28 posts have no main image and get a card without one. All others show it at the top of the
  article. 94 of them repeat it in the text, where the app leaves it out. The picture behind the
  title on the website is another one. Only some posts have it, and the interface lacks it.
- The app loads the list of all posts at most once a day and on manual refresh, about 48 KB.
  If only the photos or the authors fail, it shows the known ones and loads the list again on the next visit.
  It asks for the addresses of the images only once, because that answer is larger, 209 KB
  for 100 images. It loads the text of a post, about 6 KB, when the user opens it.
- The rows of the blog show the size "thumbnail" of an image, on average 43 KB, instead of the size "medium" with
  118 KB. The sizes were measured with 12 images.
- The blog and the start screen leave out the reviews, which have `/rezension/` in their links. The search still finds
  them.
- 15 restaurants have a review, and all 15 are among the posts. The other 11 reviews only open from the search or a link.

### Donations

- Berlin-Vegan is a network of volunteers and not an association, so donations are not tax
  deductible. The design says "Gemeinnützig" and "Transparenzbericht", which the app must
  not claim.
- Google Play restricts links to other ways to pay. Voluntary contributions without
  anything in return can be an exception, but the rules do not name this case. If the
  review rejects the card, it has to go.

## Design changes for Android

- Theme: Material 3 with the Stitch color roles, for example primary `#426600`,
  secondary `#3B692B`, tertiary `#7B5500` and background `#FBF9F1`. The smallest
  label size is 10 px and should be larger.
- Bottom bar: Home, Map, Events, Blog, More, with the Material indicator and
  a filled icon on the active item. The other icons are outlined.
- Top bar: name of the current section. Only the start screen also has the logo, next to its title. On Android, the map
  and "More" have no title.
- Language switch: left out, because the app follows the language of the phone. Android 13
  and newer can also set the language for a single app. Only the developer options have one, for tests.
- List and month switch: next to the title, which saves a row. All switches are connected
  button groups, which replace the segmented buttons in Material 3 (`ConnectedButtons.kt`).
- Map: teardrop pins in the colors of the website map, with the name of the place below if
  there is space. The user's location is a blue dot instead of a green one, as in most map
  apps and easy to tell from the pins.
- List: a button changes between the full-screen map and the list, instead of a page with a
  small map above the list. This leaves more space for the map than a sheet at its bottom.
  Star ratings, menus and neighborhoods are missing in the data and
  left out.
- Fonts: the system font of the phone instead of Plus Jakarta Sans and Inter.
- Rows with links: a segmented list from Material 3 with small gaps and no arrows, as in the
  settings of Android. iOS has its own look, see [ios.md](ios.md).
- App icon: the logo from the icon of the old app, redrawn as a vector on the dark green
  of the new app. Android 13 and newer can color it to match the wallpaper.
- Home: the tiles for calendar and Stammtisch are left out, because the events already lead
  there. The tiles for the city map and Google Maps are links in the section "More". The filters next to the search are left out too.
- Detail page of a place: route, call, website, email and review are round buttons in one
  row, only those that the place has. The page of an event has the same buttons for route
  and calendar entry, right below its title. The address of its website is
  below the time and the location. The design has no detail page.
- New: dark theme, shopping screens, detail pages, and states for loading,
  errors, no results and missing location permission

## Technology

This is about the Android app and the web preview. [ios.md](ios.md) describes the iOS app.

| Area | Used |
|---|---|
| Language and UI | Kotlin, Compose Multiplatform, Material 3 |
| Modules | `shared` for data and logic without a UI, `composeApp` for the UI of Android and the web preview, `androidApp` as a thin Android shell |
| Structure | UI, logic and data are separate. The iOS app in `ios` has code of its own, see [ios.md](ios.md) |
| Map | MapLibre Compose with OpenFreeMap tiles and our own color style |
| Network and JSON | Ktor client, kotlinx.serialization. Coil loads the photos, on Android directly with OkHttp |
| Local storage | Small files of our own, without a database |
| iCal | A small reader of our own for the file, lib-recur for recurring events |
| Tests | Unit tests, also in the browser, and UI tests in the emulator, see [Testing and CI](#testing-and-ci) |

Library versions are pinned in a Gradle version catalog.

## How the app works

This describes the Android app. The iOS app has the same content, and [ios.md](ios.md#look-and-behavior) lists what
looks or works differently there.

### Places and map

The map and the list show the same places. Switch, search and filters above them are
shared, so a choice on the map also applies to the list. The features in the filter sheet are in alphabetical order.

A button at the bottom left changes between the map and the list. It always shows the
number of places, and its icon shows the view that a tap opens. The back gesture closes the
list. The search key only closes the keyboard, because the map already shows the results
while the user types. The list and the map keep
their position. A tap on a pin shows the place in a panel at the bottom. A tap there, a
swipe up or another tap on the pin opens the detail page. A swipe down, the back gesture
or a tap beside the pin closes the panel. If the panel or the buttons would cover the pin,
the map moves the pin to the center.

- The search looks at name, address, category, description and directions. Every word
  has to match. Case and accents do not matter.
- The list is sorted by distance if the location is known, otherwise by name.
- The card of a place follows the design: name, category and heart on top, below them the street with the
  distance. The last line is the opening status with a dot, green for an open place and brown for a closed one. In the
  design the status is next to the street, but on a phone there is no space for both. In its own line on the left, it
  is in the same place on every card. If the category does not fit next to the name, it is below. For a shop it is
  always there, because the vegan status follows it.
- Below the last restaurant, also after a search, a tile asks for missing places. Its button opens the form of the
  website, which only takes places to eat and drink. So the list of the shops does not have the tile.
- "Open now" uses the time in Berlin. The data has no opening times for public
  holidays except in some comments. On holidays the app uses the times of the
  weekday and shows a hint that they may differ. The old app used the times of Sunday.
- The app calculates the Berlin holidays, including 8 March and the single holiday on
  17 June 2028. If the law changes, `PublicHolidays.kt` needs an update.
- The places are stored after every download. The app shows the stored places first and
  then asks the server for changes. It uses `If-Modified-Since`, because the server
  ignores its own `ETag` for compressed files.
- Favorites are stored as a list of place IDs. After an update the app takes over the
  favorites of versions 2 and 3, see [history.md](history.md). It finds only those whose ID
  still exists in the data.
- Version 3 kept them in `files/QML/OfflineStorage/Databases/a8549d5a3c6d3773f50b581a528f7587.sqlite`,
  table `BerlinVegan`, column `favorite_id`. Qt uses the MD5 hash of the database name
  `BerlinVeganDB` as the file name. On 2026-12-27 an update from version 3.6 to this app kept both
  test favorites on Android 10. Version 3.7.0 from the Play Store was not tested, because
  there is no file to download. Its source code uses the same database.
- Places and favorites are small files. A database or DataStore would be a new library. The app writes a file under
  another name first and waits until it is on the storage, so it survives if the phone turns off.
- Photos and map sections that were already shown also work without a connection.
  If the server does not have a photo, the app asks for it again the next time.
- A few animations show what belongs together, for example the photo of an article that grows from its card into the
  page. See [animations.md](animations.md) for all of them.
- A long press on a button that has only an icon shows its name (`TooltipIconButton.kt`).
- The app follows the font size of the phone, up to 200 %. Only the labels of the bottom bar stop at 130 %, because five
  of them share the width. The switch between list and month gets its own row if large text leaves no space for it.
- The app stays in portrait. In landscape the header and the panel cover most of
  the map, so rotation needs its own layout first. Android 16 and newer ignore the lock
  on tablets, there the switch and the search are next to each other.
- On wide screens, the content of a page is at most 608 dp wide and in the middle, like the list above
  the map. Only the space on both sides grows (`SidePadding`), so the user can also scroll there.
- The app is built with Android SDK platform 37.2, because Compose 1.13.0 needs at least
  37.1. The target version stays 37.
- The OpenGL engine is used because it also runs on phones without usable Vulkan
  drivers.
- Nearby pins are grouped into a circle with a number, because they overlap a lot in
  the inner districts. A tap on the circle zooms in until the group splits.
- The app asks for the location permission only after a tap on the location button, on "Near me" above the list
  or on the card of the home screen, never on its own. iOS shows its question only once, and Android at most twice.
  If the permission is denied for good or location is turned off, a message leads to
  the system settings. The rest of the map works without the permission.
- The viewing direction comes from the compass of the phone and needs no extra
  permission. The cone gets wider when the compass is less accurate. The app adds
  5 degrees, the difference between magnetic and true north in Berlin.
  Turns of less than 3 degrees do not count. A compass is never quite still, so the map would draw all the time.
- A tap on a pin selects it right away. The click callbacks of MapLibre Compose wait
  about 300 ms for a double tap, so the app detects taps on pins itself. A double tap
  still zooms in.

### Events

- lib-recur calculates the dates of recurring events. It is a Java library, so the web
  preview uses ical.js behind the function `recurrences`.
- The reader of the calendar file supports what Google Calendar writes, including
  exceptions and moved dates. For the main feed of 2026-12-26 it found the same 1,272
  events as a separate calculation with python-dateutil.
- An event with a mistake is skipped. If a download breaks off, the app keeps the old
  events.
- The "Berlin-Vegan Stammtisch" is an event of Berlin-Vegan itself, so it has a card of its own in the list and
  below the month, with a photo from the website and a fixed text. The app knows it by its exact title,
  because the calendars announce in the title if an event is canceled. The start screen
  and the search show it like any other event. Its page has the photo on top, which grows out of the card. "Details
  from the organizer" has the link to the page about the Stammtisch on the website, and the link from the calendar has the button "FB event".
- The button "Calendar" opens the calendar app with a filled entry, so the app needs no
  permission. For a recurring event it adds only the chosen date.
- The user swipes from month to month, anywhere on the card of the month. Another month selects its first day.
- The list has a row with the days on top. A tap scrolls the list to that day, and the row
  follows the list. The arrows for the month from the design are only in the month view.
- A swipe to the left or right on the events below the month shows the next day or the one
  before. The days follow the finger, like the months. A tap in the month shows its day at once.
  The list does not have this, there it would only scroll.
- A tap on "Events" in the bottom bar goes back to today if the events are already open.
- An icon marks the events with a description, because the page of the others shows little
  more than the list.
- One to four dots and a color show how much happens on a day: 1, 3, 5 and 7 events are the
  limits. The colors differ in lightness by the same step, so they also work with a color
  vision deficiency. A frame marks today.
- There are no links to subscribe to the feeds, because the app shows all events itself.
- The search looks at title, location and description of the upcoming events. Filters are not
  planned yet, because the feeds have no categories.
- All-day events are passed on at noon in UTC. Android documents midnight in UTC, but
  Google Calendar then added a day.
- The entry was tested with Google Calendar on Android 10.

### Blog, start screen and More

- Ksoup reads the HTML of the articles. It works on Android and in the browser. The app
  turns the HTML into its own list of headings, paragraphs, list items, quotes, images and
  video links. This was tested once with the text of all 179 posts.
- The text of every article that was open before stays on the device and also works without a
  connection. The app loads it again only after somebody has edited the article.
- Links to articles of the website open in the app, also from an event or the review button.
  All other links open in the browser. The app opens only addresses of websites, email addresses, phone numbers and
  places, because many people can write into the calendars.
- The page of a place starts with one large photo, like an article. The other photos are in a row at the end.
- The panel of the selected place on the map shows a small photo next to the text, so the panel stays low.
- A tap on a photo of an article or a place shows it on the full screen, where the user can
  zoom in, swipe to the other photos and pull the photo down to close it. The app loads the larger version only then.
- The link for a new place opens the form itself, not the page about it.
- The search on the start screen has its own page. It first shows up to five results each for
  places, events and articles. The search button of the events opens the same page for events
  only. The search above the map only filters the places there. The search looks at title and
  author of an article, not at its text, which the app does not have yet.
- The search of the start screen and the one of the events offer their last four searches while the field is empty.
  Without one, nothing is there. The search on the map offers none, because the list would cover the map.
  The app keeps a search when the user presses the search key or opens a result. The searches
  stay on the device, are not part of the backup, and the user can clear them.
- AboutLibraries collects the licenses. `make licenses` writes them to a file in the
  repository, so a normal build needs no connection for them. Run it after adding or removing
  a library. `composeApp/licenses` adds the map style, which is not a library. JavaCPP can be used under Apache 2.0 or the GPL, the app uses Apache 2.0.
  The list shows only the name and the license. A tap shows the author and the text of the
  license without a connection. If Google and JetBrains publish a library with the same name,
  the list shows the one from Google, because on Android the other one only leads to it.
- "Suggest an event" and the feedback open the mail app with the address that the website
  names for it. An envelope at the end of the row announces this.
- The part "Open now near you" shows restaurants within 5 km, but not shops.
- The app shows the privacy policy and the imprint itself. It loads the text from WordPress each
  time and does not store it, so nobody reads an old version. Without a connection the page
  names the address of the website.
- The splash screen stays until the stored data and the position are ready, at most one second,
  so all parts appear at once. The app then looks for changes without showing that. If this
  fails, a short message says that the data may be old.
- On the very first start, placeholders of about the same size stand in for the parts that are
  still loading.
- "About the app" starts with the skyline of Berlin and the logo, after the picture on the website. It draws itself
  when the page opens and after a tap. Then only the sun shimmers. After sunset in Berlin, the moon and some stars
  take its place. The app calculates this from the date and the time (`BerlinNight.kt`), without a connection or the
  position of the phone. If animations are switched off in Android, the finished picture appears at once. It is drawn
  in code (`Skyline.kt`), without another library.
- The app for testers has the entry "Developer options" under "More", above "About the app". The app in the store does not
  have it, because users have no need for it. With these options, the app can be set to 1
  November of the current year (World Vegan Day), the animations to day or night, the design to light or dark, and the
  language to German or English. The title of the start page can show the name, the logo or both, the logo with
  or without its lettering, or the logo between "Berlin" and "Vegan". It is centered if it does not start with the full
  name. A preview below the choice shows the result.
  This changes only what the screens show, not when the app loads data. Nothing is stored, so a restart resets it.
- On World Vegan Day (1 November), a card with a greeting takes the place of the map card. By day, animals walk on a
  blooming earth. After sunset, vegetables light up as fireworks above the skyline from "About the app". A tap starts
  it again.
  If animations are switched off in Android, it is a still picture. It is drawn in code (`WorldVeganDayCard.kt`).
- "About the app" leads to a page about the map data. It names everything that the map consists of, sorted by where
  the app gets it. The provider is OpenFreeMap. From there, the app loads the data (OpenStreetMap, Natural Earth and
  Wikidata) in the format OpenMapTiles, the symbols (OSM Bright) and the font (Noto Sans). The style (Positron) and
  the software (MapLibre) are part of the app.
- The map starts when the user opens it for the first time, so the start screen appears
  without waiting for it. The app then keeps it in the background. Its search, filters and list are ready one second
  after the start screen, so the section opens at once.
- The map fades in with its first frame, and the places and streets follow as they load. Before that, its area has the
  color of the background.
- Going back from the map, the events or the blog leads to the start screen.

## Testing and CI

The CI pipeline is a GitHub Actions workflow, `.github/workflows/ci.yml`. It runs for
every pull request and every push to `main`. The tests are skipped if only documentation has changed:

1. Unit tests on Android and in the browser, Android lint, a debug build, and a check that the texts of the iOS app are
   up to date
2. UI tests in the emulator on Android 10, the oldest supported version, and on the
   newest Android version
3. The unit tests of the iOS app, for a pull request only if it needs them, see
   [ios.md](ios.md#build-and-test)
4. The UI tests of the iOS app, under the conditions described there

A pull request can be merged after the job "Required checks", which passes if 1 to 3 have passed or were skipped. The UI
tests on iOS are not required, because they take long and load the real data. GitHub does not always have a free Mac, so
a pull request that needs one can wait for it. Admins of the repository can merge and push without it.

The Android UI tests cover the main path: the map loads, a tap on a pin shows the place, the
detail page opens, and going back shows the same map section. They use fixed test
data instead of the live data, so a change on the website cannot break them. A second
test searches a place in the list and keeps it as a favorite. A third one opens an event
from the list and finds it in the month view. A fourth one jumps to a day in the list. A fifth
one opens an article and follows a link in it to another one. The others use both searches,
open the page with the licenses and try the developer options. A test of its own reads the favorites from the
database of the old app.

The UI tests use UI Automator, which reads and taps the screen from the outside. The test
environment of Compose does not work with MapLibre Compose 0.20.0, because it runs map
code outside the main thread.

On 2026-12-26 the app passed a test by hand on an Android 10 emulator: map, list,
search filters, own location, detail page, favorites, start without a connection and
dark theme. It has to pass again before the first release.

Dependabot (`.github/dependabot.yml`) proposes updates once a month: one pull request
for libraries, plugins and Gradle, and one for the GitHub actions. CI shows whether the
app still builds and passes the tests.

## Release

- The application ID stays `org.berlin_vegan.bvapp`, so existing users get the
  new app as an update. The Play Store shows more than 10,000 downloads and the
  last update on 2024-06-09.
- The version code must be higher than the highest one in the Play Store. The old
  repository contains 37 (version 3.7.0). The new app is 4.0.0-beta.1 and so on until it is
  finished, and the first release is 4.0.0. Every upload to the Play Store needs a higher version code.
  The app for testers has an ID of its own there, so it uses up none of the real app.
- Development does not depend on the handover of the account and the key. The test
  builds on GitHub use a debug key. Those in Google Play and TestFlight have a key of their own, see
  [release.md](release.md#internal-test-in-google-play) and [ios.md](ios.md#testflight).

[The release plan](release.md) lists what has to be done before the first release and before every later one.

## Licenses

- Website content belongs to the project owner. Photos from venues or volunteers
  need permission that covers the app.
- The app is licensed under the GPL, version 3, and the repository is public. The old apps are
  licensed under the GPL too, the web map under the AGPL. The new app is written from scratch and
  copies no code from them. Version 2 of the GPL would not fit, because most libraries use Apache 2.0.
- The name, the logo and the content are not part of that license. Berlin-Vegan has the rights to the logo.
  The imprint of the website allows the use of texts, images and videos only with a written permission.
  It says nothing about the name and the logo.
- The terms of the App Store put restrictions on the users that the GPL does not allow. So the license has an
  [additional permission](../APP-STORE-EXCEPTION.md) under section 7 of the GPL. Code under the GPL
  from other projects does not have this permission and must not get into the iOS app.
- OpenStreetMap requires attribution that is visible at first. Under its
  [guidelines](https://osmfoundation.org/wiki/Licence/Attribution_Guidelines) it may collapse after
  five seconds or when the user moves the map. The app does both, and a button shows it again.
  OpenMapTiles must be named too. OpenFreeMap is optional, so only the page "Map data" names it.
- MapLibre does [not require](https://maplibre.org/maplibre-gl-js/docs/API/type-aliases/MapOptions/) its logo on the map,
  so the app does not show it.
- The Android app draws the map into a texture (`BlurredTop.android.kt`), so it can blur the map behind the search. With
  the default of MapLibre, Compose cannot reach the pixels of the map. Android 11 and older show a tint without a blur.

## Open questions

1. Is the original signing key available, and is Play App Signing active?
2. Should the map background work offline? That needs a Berlin map file on our own
   web server that the app can download.
3. Can districts and event categories be added at the source?
