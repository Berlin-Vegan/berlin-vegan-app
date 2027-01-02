# The iOS app

The app is written in Swift with SwiftUI and has the same content as the one for Android. It needs iOS 26. The
basics are in [concept.md](concept.md).

## Requirements

| What | Version | Needed for |
|---|---|---|
| Mac | macOS Sequoia 15.6 or later | Xcode 26.3 |
| Xcode | 26.3 or later, about 30 GB with the simulator | Building, the simulator and all tests |
| iPhone or iPad | iOS 26 or later, optional | Trying the app on a device |

Java and the Android SDK are not needed on the Mac. On first opening, Xcode downloads SwiftSoup, the only library.
`ios/BerlinVegan/Licenses` has the texts for the page with the licenses. A library can contain code of others with a
license of its own, such as LRUCache in SwiftSoup, which then needs a file too.

1. Download Xcode from the App Store, or from [Apple Developer](https://developer.apple.com/download/all/)
   with a free Apple account. **A Mac with an Intel processor** needs the download that is called "Universal".
2. Start Xcode once and accept the license.
3. Install the simulator. On a Mac with an Apple processor, Xcode offers it at the first start. On a Mac with an
   Intel processor, this command loads the variant that runs there:

   ```bash
   xcodebuild -downloadPlatform iOS -architectureVariant universal
   ```

4. Open `ios/BerlinVegan.xcodeproj`, select a simulator and press Cmd+R.

To run the app on a device, select your own team under "Signing & Capabilities". A free account is enough for that,
but not for the App Store.

A Mac that is too old for macOS Sequoia can often run it with
[OpenCore Legacy Patcher](https://dortania.github.io/OpenCore-Legacy-Patcher/), without any support from Apple.

## Build and test

These commands work without the window of Xcode. `make` lists them too.

| Task | Command | Runs on |
|---|---|---|
| Update the texts after a change in `strings.xml` | `make ios-texts` | Linux and Mac, needs Java |
| Run the tests of the logic, without a simulator | `make ios-test` | Mac |
| Build the app for the simulator | `make ios-build` | Mac |
| Open all pages in a simulator and take screenshots | `make ios-ui-test` | Mac |
| Format the Swift code | `make ios-format` | Mac |
| Check the format, as CI does | `make ios-lint` | Mac |
| Read the real data of the website with the code of the app | `make ios-data-test` | Mac |
| Build the app as for the App Store, without signing it | `make ios-release-build` | Mac |
| Upload the app for testers to TestFlight | `make ios-testflight` | Mac, see [TestFlight](#testflight) |

CI runs both kinds of tests on a Mac of GitHub, with the version of Xcode above. The UI tests start the app with
`-fixed-data`, so it shows the places, events and articles from `FixedData.swift` and only the map comes from the web. The
runners are slow, so a test that fails gets up to two more attempts there. If it still fails, the report with the
screenshots is attached to the run. A pull request skips the UI tests if it changes nothing in `ios`, the `Makefile` or the
workflows for them. A change in `testdata` starts only the tests of the logic.

On `main`, the tests of the logic run after every merge, unless only documentation has changed. The UI tests run there at
night. `gh workflow run ios.yml` starts them at once.

A pull request can only be merged if the tests of the logic have passed or were skipped. The UI tests are
[not required](decisions/0008-ios-ui-tests-are-not-required.md).

GitHub does not always have a free Mac. If the UI tests have already passed on your own Mac, the pull request can skip
them. Commit everything, run `make ios-ui-test` on that commit, and add this line to the description of the pull request,
with the full ID from `git rev-parse HEAD`:

```text
iOS UI tests passed on a Mac: <commit ID>
```

CI reads the line when it starts, so add it before you push the commit or open the pull request. It counts only for this
commit: after another one, the tests run on GitHub again until the line has the new ID.

If `xcodebuild` reports that it needs Xcode, only the command line tools are active. This selects Xcode for one
terminal:

```bash
export DEVELOPER_DIR=/Applications/Xcode.app/Contents/Developer
```

### From a computer with Linux

The code can be written on Linux and built on a Mac over SSH. Turn on "Remote Login" in the settings of the Mac under
"General" > "Sharing". Copy the folders and start the tests:

```bash
rsync --archive --exclude .build ios testdata <user>@<mac>:berlin-vegan/
```

```bash
ssh <user>@<mac> 'cd berlin-vegan/ios/Core && caffeinate -is swift test'
```

`caffeinate` keeps the Mac awake during a long command.

### TestFlight

`make ios-testflight` builds the app, checks its ID, signs it and uploads it to TestFlight for internal testers. Xcode gives
it the next free build number.

The app for testers has an ID and an entry in App Store Connect of its own, so it does not touch the app in the
App Store. The IDs and the key are not in this repository, because it is public. They are on the Mac in
`~/.config/berlin-vegan/testflight.env`, which only its owner can read (`chmod 600`):

```bash
BUNDLE_ID=     # ID of the app for testers
TEAM_ID=       # Membership details in the Apple Developer account
KEY_FILE=      # Path of the .p8 file, from App Store Connect > Users and Access > Integrations
KEY_ID=        # From the same page
ISSUER_ID=     # From the same page
```

Apple signs with this key, so the Mac needs no certificate and no account in Xcode.

### Xcode 27

From April 2027, Apple only accepts apps that were built with Xcode 27. It needs a Mac with an Apple processor. Without one,
GitHub can do it: `ios.yml` tests and builds the app with Xcode 27 every night, and `testflight.yml` uploads it to TestFlight. Start
the upload with `gh workflow run testflight.yml`.

The upload needs an environment "testflight" in the settings of the repository, which only the branch `main` can use and
which asks for an approval. It has the same values as the file above, as secrets: `TESTFLIGHT_BUNDLE_ID`,
`TESTFLIGHT_TEAM_ID`, `TESTFLIGHT_KEY_ID`, `TESTFLIGHT_ISSUER_ID`, and the content of the .p8 file as `TESTFLIGHT_KEY`.

### Update of SwiftSoup

Dependabot changes `ios/Core/Package.swift` and `ios/Core/Package.resolved`. Xcode has a list of its own, and CI fails if
the two differ. Copy the block `pins` from the first list into
`ios/BerlinVegan.xcodeproj/project.xcworkspace/xcshareddata/swiftpm/Package.resolved`.

## Structure

| Path | Content |
|---|---|
| `ios/Core` | Swift package with data and logic without a UI, and its tests |
| `ios/BerlinVegan` | The app with SwiftUI |
| `ios/BerlinVeganUITests` | Opens the pages with the fixed data from `FixedData.swift` |

Xcode reads the folders as they are, so a new file needs no change to the project file.

### Shared logic

The app shares no code with Android, see [the decision](decisions/0001-native-app-for-each-system.md).

`ios/Core` was written after `shared` and compared with it on 2026-12-29. With the data of that day, both read the same
places, opening hours and 22,042 dates of events. Two differences are known,
and neither matters: some addresses of links in articles are written in another way, but lead to the same page. In
the descriptions of 8 old events, the blank lines differ.

### Recurring events

`Recurrence.swift` calculates the dates itself. `Calendar.RecurrenceRule` from Apple gave wrong days for rules such as
"every third Sunday" and crashed with some rules of the real calendars.

## Look and behavior

The app uses the bars, lists, sheets and controls of the system, so Liquid Glass and later changes come from iOS.

| Part | Android | iOS |
|---|---|---|
| Search on the start page and for events | A page of its own | Search field of the navigation bar. It scrolls away on the start page and stays for the events |
| Title of a section | Same size all the time | Large title of the system, which becomes small while the user scrolls. For the events, it shares a line with the switch between list and month. The logo on the start page is only next to the large title |
| Map | MapLibre with OpenFreeMap | Apple Maps, so there is no page "Map data" |
| Pins | Drops drawn like on the website | Balloons of the system with the V of the website for fully vegan places. In both apps, the name is below if there is space |
| Own location | Blue dot with a cone in the viewing direction | The same. The dot is the one of the system, and the app draws the cone (`UserLocationView.swift`), because the system shows the direction only while it also turns the map |
| More filters | Chips in a sheet | The same, but without glass, because the sheet is already made of it |
| Selected place | Panel at the bottom | Card of glass above the tab bar. It shows all places if several share one address |
| Seats, accessibility and features of a place | Three sections without cards | One card, because three cards with a heading each need much more space |
| Rows with links | Segmented list of Material 3 | Grouped list, with a chevron if a page of the app opens, an arrow for a website, or an envelope for the email app. The link of the organizer of an event has no symbol. For a place, the chevron is below the heart. The article with the large image has none |
| Route | Android asks which app opens it, unless the user has chosen one | iOS does not ask. The app that is set under "Settings", "Apps", "Default Apps", "Navigation" opens, which is Apple Maps at first. Without such an app, the browser shows the way |
| Website | Browser | Berlin-Vegan opens in a browser inside the app, donations and other pages in Safari |
| Font and icons | Roboto and Material Symbols | San Francisco and SF Symbols |

The colors are those of the Android app, see `Theme.kt`. They are in `Assets.xcassets`, each for light and dark mode.
A new page uses `PageList` instead of `List`, or `pageBackground()` and `pageCard()`, to get the colors. The bars and
the sheet with the filters have no background of their own, because it would cover the effect of the glass.

With "Reduce Transparency", the bar at the bottom and the one of the map kept the old colors after a change between light
and dark (seen on iOS 26.3). On an iPhone, the same happened in Low Power Mode. So `BarColors.swift` sets the colors of
these bars in both cases. The selected tab is then black or white instead of green. To see the bug again, turn on "Reduce
Transparency" in the simulator, remove `keepsColorsCurrent` and run the UI test `testMagazine`.

The start page has its own view as the large title. iOS 26.3 does not offer such a view to VoiceOver, so the page also has
an invisible heading with the name.

The app was checked against the [Human Interface Guidelines](https://developer.apple.com/design/human-interface-guidelines)
on 2026-12-29. Keep to these points in new pages:

- Text uses the text styles of the system, so it grows with the setting of the user. With very large text
  (`dynamicTypeSize.isAccessibilitySize`), parts of a row move below each other instead of being cut off.
- Text has a contrast of at least 4.5:1, the letters on the pins of the map at least 3:1. So do the chevrons: the one of
  the system only has 1.7:1 on a white card, so a row that opens a page uses `PageLink` instead of `NavigationLink`.
- The calendar of the events is an own drawing as on Android, with the same limits for the colors and dots. The calendar
  of the system is much higher and shows only one dot. The days below it are pages for a swipe, so
  they do not use the rows of `List`.
- Small icons react to touches in an area of 44 x 44 points.
- Nothing of our own moves if the user has turned on "Reduce Motion", see
  [animations.md](animations.md#animations-switched-off). Otherwise, the drawings limit their pictures per second.
- VoiceOver also reads what a horizontal `ScrollView` has ready next to the screen. Pages in it that are out of sight need
  `accessibilityHidden`, as in `MonthCalendar.swift`. The UI tests cannot check it, because XCUITest also finds hidden
  elements.
- After a tap on a pin, VoiceOver goes on to the card of the place.

These points come from the [App Review Guidelines](https://developer.apple.com/app-store/review/guidelines), checked on
2026-12-30:

- Donations are only possible outside of the app, so the page for them opens in Safari.
- The app in the App Store must not have functions for tests, so it has no developer options. They are only in debug builds
  and in the app for testers in TestFlight, which has an ID of its own.
- The privacy policy is in the app, under "More" and "About the app".

See [Adopting Liquid Glass](https://developer.apple.com/documentation/technologyoverviews/adopting-liquid-glass).

## Texts

Each text should exist only once, in `strings.xml` of the Android app. `make ios-texts` turns both languages into
`ios/BerlinVegan/Localizable.xcstrings`. That file is in the repository, so the Mac needs no Java. CI fails if it is
out of date.

- Xcode creates a name in Swift for each text, for example `.openingHours` for `opening_hours`. A missing text or
  a wrong placeholder is an error in the build.
- The export fails if a translation has other placeholders.
- iOS writes dates itself. The question about the location is in `InfoPlist.xcstrings`.

## Data on the device

Favorites and the last searches are in "Application Support/user", which is part of the backup. Downloads are next to
it in "downloads" and are not. Photos are in the cache of the system, up to 200 MB.

## The old iOS app

- There is an older iOS app with the bundle ID `org.berlin-vegan.bvapp`, last version in the
  source code 3.7.0. Its code is in
  [harbour-Berlin-Vegan](https://github.com/micuintus/harbour-Berlin-Vegan), a Qt app under the
  GPL for iOS, Android and SailfishOS.
- On 2026-12-27, a lookup of its [App Store entry](https://apps.apple.com/de/app/berlin-vegan-guide/id435371382)
  in the German store found nothing. Check with the account holder whether it was removed.
- To reach its users as an update, the new app needs the same bundle ID and the transfer of the
  app to the new developer account.
- See [history.md](history.md) for all earlier versions.
- It keeps the favorites in a SQLite database of Qt with the name `BerlinVeganDB`, table
  `BerlinVegan`, column `favorite_id`. The new app reads them until the user changes a favorite for the first time,
  see `FavoritesOfOldApp.swift`. Qt puts the file into "Application Support", in folders with the names of the
  organization and the app. The source code does not say which names the versions in the store had, so the
  app looks for the name of the file. This was tested only with a database made for the test, because there is
  no old iOS app to install.

## Before the release

- An account in the Apple Developer Program
- The details about privacy in the App Store. The privacy policy has to cover the app, see the
  [draft](privacy-policy-de.md). `PrivacyInfo.xcprivacy` names the
  functions of iOS for which Apple wants a reason. So far, this is only the date of a file, see `FavoritesOfOldApp.swift`.
- A systematic test on a real device. So far, the app for testers has only been tried on an iPhone.
- If somebody still has the old app on a device: update it to this one and check that the favorites are still there
