# Notes for an iOS version

There is no app yet, but the module `shared` already compiles for iOS. This list collects what a later version needs, so that no
decision from the Android app gets lost. Add to it whenever the Android app gets something
that iOS has to solve in another way. The basics are in [concept.md](concept.md).

## Look and behavior

| Part | Android | iOS |
|---|---|---|
| Rows with links ("More", "About the app") | Segmented list from Material 3 with small gaps, no arrow (`SegmentedRow` in `ListItems.kt`) | Grouped list with thin lines and a chevron at the end of rows that lead to another page |
| Bar at the bottom | Navigation bar of Material 3, filled icon on the active item, color only behind the icon | Tab bar of iOS, see [Liquid Glass](#liquid-glass). Apple prefers filled icons there |
| Change between sections | The pages fade softly (`SectionFade` in `App.kt`) | To check: what is usual on iOS, and whether the bar of the system already does it |
| Way back | Button, or the back gesture of the system | Button at the top left and swipe from the left edge |
| Share button | Share sheet of Android | Share sheet of iOS with its own icon |
| Switches such as list and month | Segmented buttons of Material 3 | Segmented control of iOS |
| Font and icons | Roboto and Material Symbols | San Francisco, and SF Symbols where the meaning is the same |

The Apple Human Interface Guidelines decide where this table has no answer. Check the table
against them before the work starts.

## Liquid Glass

Since iOS 26, bars and controls are made of a material that Apple calls Liquid Glass. The tab bar
floats above the content, and the content shines through.

- The bars, sheets and controls of SwiftUI and UIKit get this look on their own. The bar of Material 3
  does not, because Compose draws it itself. So the tab bar should be the one of the system, even if
  the pages stayed in Compose.
- The content has to continue below the bar. Our pages end above it on Android.
- The tab bar can become smaller while the user scrolls. This is optional.
- A search tab gets its own place at the end of the bar. We have no such tab, the search is on the pages.
- The bars should have no background color of their own, because it covers the effect.

Sources: [Tab bars](https://developer.apple.com/design/human-interface-guidelines/tab-bars) and
[Adopting Liquid Glass](https://developer.apple.com/documentation/technologyoverviews/adopting-liquid-glass)
from Apple.

## Decision of 2026-12-29

iOS gets its own UI with SwiftUI and uses the data and logic from the module `shared`. It looks right
from the beginning and gets Liquid Glass from the system, but every new page has to be built twice.
The shared Compose UI would save work, but lists, bars and gestures would have to be adapted one by one.

`shared` contains no Compose. The view models stay in `composeApp`, so iOS needs its own. Their library,
AndroidX Lifecycle, has no version for simulators on Macs with an Intel processor since 2.11.0.
`PlacesUiState` is in `shared` all the same, because it contains the logic of the filters.

`shared` reads the HTML of the articles too. A `FormattedText` is a list of parts that are bold, italic,
struck through or a link. Compose turns it into an `AnnotatedString`, SwiftUI can use an `AttributedString`.

## Code that differs by platform

These functions are declared with `expect`. Those in `shared` have an `actual` for iOS. The others
belong to the Compose UI, so SwiftUI solves their task in its own way:

| Function | Module | Task |
|---|---|---|
| `recurrences` | `shared` | Dates of recurring events. iOS uses rrule-kmp, see below |
| `rememberAddToCalendar` | `composeApp` | Opens a new calendar entry |
| `rememberShareArticle` | `composeApp` | Opens the share sheet. `null` hides the button |
| `mapsUri` and `mapsSearchUri` | `shared` | Links for the route button. iOS does not know `geo:`, so they open Apple Maps |
| `screenRotation` | `composeApp` | Turns the viewing direction on the map |
| `FullScreenDialog` | `composeApp` | Shows photos on the full screen |

Other parts that need work:

- The app with SwiftUI, and the framework that it gets from `shared`.
- An HTTP engine for Ktor, because OkHttp does not run on iOS, and the map engine for iOS.
- The directories for `DirectoryStore`, which already exists for iOS. Favorites belong into the backup,
  the downloads do not. See `MainActivity.kt`.
- A text for the question about the location.
- `make licenses` lists the libraries of the Android app. iOS needs its own list.
- UI tests. The current ones use UI Automator, which only exists for Android.

## Texts

SwiftUI cannot read the texts of Compose, but each text should exist only once. So
`./gradlew :composeApp:exportTextsForIos` turns `strings.xml` in both languages into
`composeApp/build/ios/Localizable.xcstrings`, a string catalog for Xcode. The build of the iOS app has to
run it first.

- The names stay the same. Items of a list get their index, so `months_0` is January.
- `%1$s` becomes `%1$@` and `%1$d` becomes `%1$lld`. The export fails if a translation has other placeholders.
- A text that exists only in English, such as a name, is the same in German.
- To check in Xcode: `vegan_full` contains a percent sign without a placeholder.

## Recurring events

lib-recur is a Java library, so iOS uses [rrule-kmp](https://github.com/yannallain/rrule-kmp). Android keeps
lib-recur, because it has proven itself for years and rrule-kmp has only one version, from one person. It is
only on JitPack, so `settings.gradle.kts` allows that repository for this library alone.

On 2026-12-29, both gave the same dates for all 355 rules in the two calendars, also until 2040. This was a
comparison on a computer. The tests still have to run in a simulator. The two differ in cases that the
calendars do not have:

- rrule-kmp rejects invalid rules. lib-recur calculates dates for some of them.
- A time such as 02:30 does not exist in the night when summer time begins. rrule-kmp leaves out that date.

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
  `BerlinVegan`, column `favorite_id`. The new app would have to read them once.

## Before the release

- A Mac with Xcode, also for the CI, and an account in the Apple Developer Program
- The details about privacy in the App Store. The privacy policy has to cover the app.
