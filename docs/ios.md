# Notes for an iOS version

Nothing is built for iOS yet. This list collects what a later version needs, so that no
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

`shared` contains no Compose. These parts stay in `composeApp`, so iOS needs its own version:

- The view models. Their library, AndroidX Lifecycle, has no version for simulators on Macs with an
  Intel processor since 2.11.0.
- `ArticleContent.kt`, which turns the HTML of an article into texts of Compose.
- The texts of the app. They are resources of Compose, which SwiftUI cannot read.

## Code that only exists for Android

These functions are declared with `expect`. Those in `shared` need an `actual` for iOS, the others
belong to the Compose UI, so SwiftUI solves their task in its own way:

| Function | Module | Task |
|---|---|---|
| `recurrences` | `shared` | Dates of recurring events. lib-recur is a Java library, so iOS needs another one. |
| `rememberAddToCalendar` | `composeApp` | Opens a new calendar entry |
| `rememberShareArticle` | `composeApp` | Opens the share sheet. `null` hides the button |
| `mapsUri` and `mapsSearchUri` | `shared` | Links for the route button. iOS does not know `geo:`, so they are for Apple Maps |
| `screenRotation` | `composeApp` | Turns the viewing direction on the map |
| `FullScreenDialog` | `composeApp` | Shows photos on the full screen |

Other parts that need work:

- The app with SwiftUI, and the targets for iOS in `shared/build.gradle.kts`.
- An HTTP engine for Ktor, because OkHttp does not run on iOS, and the map engine for iOS.
- A `FileStore` for the stored files, like `DirectoryStore` for Android. Favorites belong into the
  backup, the downloads do not. See `MainActivity.kt`.
- A text for the question about the location.
- `make licenses` lists the libraries of the Android app. iOS needs its own list.
- UI tests. The current ones use UI Automator, which only exists for Android.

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
