# Earlier versions of the app

This app would be the fourth one that Berlin-Vegan has on Android. Each one was written from
scratch with other technology, so this page calls them generations. On iOS there were only two: the
first and the third.

| Generation | Versions | Years | Technology | Platforms |
|---|---|---|---|---|
| 1 | up to 1.9 | 2011 to 2015 | Web app in JavaScript with Sencha Touch and PhoneGap | Android, iOS |
| 2 | 2.0 to 2.0.8 | 2015 to 2017 | Java | Android |
| 3 | 3.0 to 3.7.0, [4.0.0 in development](#the-rebuild-of-generation-3) | since 2016 | QML and C++, with Qt and Felgo (formerly V-Play) | Android, iOS, SailfishOS |
| 4, this app | from 4.0.0 | since December 2026 | Kotlin with Compose, and Swift with SwiftUI for iOS | Android, iOS, both only for testers so far |

On Google Play all generations use the same ID, `org.berlin_vegan.bvapp`. For the users, each one
was therefore an update of the one before.

The dates below were collected on 2026-12-27, those of the rebuild of generation 3 on 2027-01-01.
Unless a store is named, they come from the commits and tags in the source code. They say when
something was developed, not when users got it.

## Generation 1: the web app

<img src="images/history/1-start.jpg" alt="Start screen of generation 1 with five categories" width="180"> <img src="images/history/1-list.jpg" alt="Restaurants of generation 1, sorted by distance" width="180"> <img src="images/history/1-place.jpg" alt="Details of a restaurant in generation 1" width="180">

Version 1.6, from Google Play

- 2011-05-19: first commit
- 2013-12-08: version 1.6 on Google Play
- 2015-03-20: version 1.9 on Google Play, the last one that is known

The same web pages ran on Android and iOS, PhoneGap turned them into an app. The iOS version stayed
in use until generation 3 replaced it in 2017.

Source code: [smeir/berlin-vegan-guide](https://github.com/smeir/berlin-vegan-guide)

## Generation 2: the first native Android app

<img src="images/history/2-list.png" alt="List of generation 2, sorted by distance" width="180"> <img src="images/history/2-place.png" alt="Details of a place with a map in generation 2" width="180"> <img src="images/history/2-filter.png" alt="Filter of generation 2" width="180">

Version 2.0.2, from Google Play

- 2015-05-09: version 0.1
- 2015-10-31: version 2.0
- 2015-11-30: version 2.0.2 on Google Play
- 2017-01-31: version 2.0.8, the last one

Source code:
[Berlin-Vegan/berlin-vegan-guide](https://github.com/Berlin-Vegan/berlin-vegan-guide)

## Generation 3: one app for three systems

<img src="images/history/3-list.jpg" alt="List with search in generation 3" width="180"> <img src="images/history/3-place.png" alt="Details of a restaurant with a photo in generation 3" width="180"> <img src="images/history/3-map.png" alt="Map with colored pins in generation 3" width="180">

The Android version, from Google Play

- November 2016: first version, only for SailfishOS, on the website OpenRepos
- 2017-08-16: version 3.0
- About September 2017: first version in the App Store, it replaces generation 1 on iOS
- 2020-08-17: version 3.6, the last one with files to download on GitHub
- 2024-06-09: version 3.7.0 on Google Play, the last one before this app
- 2026-09-02: last commit on the main branch, it prepares a build for Android

The two dates without a day come from a blog post that the developer of generation 3 wrote on
2017-10-01, see [Sources](#sources). It says that the app had come to the App Store a few weeks
earlier.

The App Store ID is 435371382, the bundle ID is `org.berlin-vegan.bvapp`. On 2026-12-27 the app was
no longer in the German App Store.

Source code: [micuintus/harbour-Berlin-Vegan](https://github.com/micuintus/harbour-Berlin-Vegan)

### The rebuild of generation 3

In 2026 its developer started a larger rebuild in the branch
[feature/application_revamp](https://github.com/micuintus/harbour-Berlin-Vegan/tree/feature/application_revamp).
On 2027-01-01 it was 70 commits ahead of the main branch, the first from 2026-03-22 and the last
from 2026-09-09.

- A rewritten map
- Places from OpenStreetMap in addition to those of Berlin-Vegan
- A second UI with Kirigami, a library of KDE, next to the one with Felgo

Since 2026-04-08 this rebuild has the version 4.0.0, the same number as this app. It is not on
Google Play, and the repository has no release of it.

## What happens to the favorites

Each generation stored the favorites in its own way. After the update to this app, the favorites of
generations 2 and 3 are still there. [concept.md](concept.md) describes how it reads them.

| Generation | Where the favorites are on the device | Kept after the update |
|---|---|---|
| 1 | Not examined | No |
| 2 | Default preferences, key `key_favorites` | Yes |
| 3 | SQLite database of Qt | Yes |

## Sources

- The source code of each generation, linked in its section.
- Google Play: [the current page](https://play.google.com/store/apps/details?id=org.berlin_vegan.bvapp)
  for generation 3, and copies in the Wayback Machine from
  [September 2014](https://web.archive.org/web/20140919051824/https://play.google.com/store/apps/details?id=org.berlin_vegan.bvapp),
  [June 2015](https://web.archive.org/web/20150622060325/https://play.google.com/store/apps/details?id=org.berlin_vegan.bvapp)
  and [December 2015](https://web.archive.org/web/20151203013455/https://play.google.com/store/apps/details?id=org.berlin_vegan.bvapp)
  for the older ones. All pictures on this page are from there.
- The blog post "Cross-platform mobile app development for iOS, SailfishOS and Android with Qt/QML"
  by the developer of generation 3, 2017-10-01. The
  [original address](http://www.micuintus.de/2017/10/01/cross-platform-mobile-app-development-for-ios-sailfishos-and-android-with-qtqml/)
  no longer shows the text, but there is a
  [copy in the Wayback Machine](https://web.archive.org/web/20200810043503/http://www.micuintus.de/2017/10/01/cross-platform-mobile-app-development-for-ios-sailfishos-and-android-with-qtqml/).
