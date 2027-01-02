# Berlin-Vegan app

A proposal for a new Berlin-Vegan app: vegan restaurants, shops,
events and articles from [berlin-vegan.de](https://www.berlin-vegan.de).
Whether it becomes the next official version is not decided yet.
There is one app for [Android](docs/android.md) (phone and tablet) and one for [iOS](docs/ios.md) (iPhone and iPad),
both with the same content.
They would be the fourth generation of the app, see [the earlier versions](docs/history.md).

The app shows restaurants and shops from the live data on a map and in a list, with
search, filters, favorites and a detail page. It shows the events of the next 12 months
as a list and by month, and can add them to the calendar of the phone. The blog
shows all articles except the reviews, and the start screen has a selection from all sections
and one search for all of them. The app also works without a connection, with the last
loaded data.

The app for Android:

<p>
<img src="docs/images/home.png" alt="Start screen with open places nearby, Android" width="200">
<img src="docs/images/map.png" alt="Map of Berlin with search, filters, pins and a selected place, Android" width="200">
<img src="docs/images/events-month.png" alt="Events by month, with more dots and a darker color on days with more events, and the card of the Berlin-Vegan Stammtisch, Android" width="200">
<img src="docs/images/magazine.png" alt="Blog with the latest articles, Android" width="200">
</p>

The app for iOS:

<p>
<img src="docs/images/ios-home.png" alt="Start screen with open places nearby, iOS" width="200">
<img src="docs/images/ios-map.png" alt="Map of Berlin with search, filters, pins and a selected place, iOS" width="200">
<img src="docs/images/ios-events-month.png" alt="Events by month, with more dots and a darker color on days with more events, and the card of the Berlin-Vegan Stammtisch, iOS" width="200">
<img src="docs/images/ios-magazine.png" alt="Blog with the latest articles, iOS" width="200">
</p>

- [Android app](docs/android.md): setup, commands and map style
- [iOS app](docs/ios.md): setup, commands, structure and differences to Android
- [Concept](docs/concept.md): scope, data sources, technology, how the apps work
- [Decisions](docs/decisions/README.md): the basic choices and their reasons
- [Animations](docs/animations.md): all animations and where to find them in the code
- [Release plan](docs/release.md): what to do before a release

## Project structure

| Path | Content |
|---|---|
| `shared` | Kotlin code without a UI, for Android: opening hours, holidays, events, articles, filters, data loading and their tests |
| `composeApp` | The UI with Compose, the map and the view models |
| `androidApp` | Thin Android shell: manifest, application ID, version |
| `ios` | The iOS app, written in Swift |
| `testdata` | Test cases that the unit tests of both apps read |
| `gradle/libs.versions.toml` | All library versions |

## Build and run

| | Android | iOS |
|---|---|---|
| Runs on | Android 10 or later | iOS 26 or later |
| To build it | JDK 21 and the Android SDK, see [requirements](docs/android.md#requirements) | A Mac with Xcode, see [requirements](docs/ios.md#requirements) |
| Start the app | `make install` | Cmd+R in Xcode |
| Run the unit tests | `make test` | `make ios-test` |
| Run the UI tests | `make ui-test` | `make ios-ui-test` |
| All commands | [Build and test](docs/android.md#build-and-test) | [Build and test](docs/ios.md#build-and-test) |

`make` alone lists the commands for both apps.

## Checks on GitHub

| Workflow | Runs | Does |
|---|---|---|
| [CI](.github/workflows/ci.yml) | For every pull request and every push to `main` | `make check`, a shrunk build, checks of scripts and workflows, the UI tests on Android 10 and Android 17, and the unit tests of the iOS app |
| [iOS](.github/workflows/ios.yml) | Every night for `main`, and for pull requests that change the iOS app | The UI tests of the iOS app, and at night a build with Xcode 27 |
| [Data](.github/workflows/data.yml) | Once a week | Reads the real places, events and articles with the code of both apps |
| [Release](.github/workflows/release.yml) | For every tag with a version | Builds the Android app for testers, see the [release plan](docs/release.md#release-for-testers) |
| [TestFlight](.github/workflows/testflight.yml) | By hand | Uploads the iOS app for testers, see [Xcode 27](docs/ios.md#xcode-27) |
| [Dependencies](.github/workflows/dependencies.yml) | After a change of the libraries | Tells GitHub which libraries are in the Android app, so Dependabot can warn about vulnerabilities |

A change that only concerns documentation skips the tests. [Testing and CI](docs/concept.md#testing-and-ci) has the details.

## Bugs in both apps

The apps for Android and iOS share no code, so a bug in one of them is often in the other one too. A fix covers both, or
its pull request says why the other app is not affected.

The files in `testdata` have test cases for logic that exists in both apps:

| File | Logic |
|---|---|
| `opening-hours.json` | Opening hours and the text about them |
| `public-holidays.json` | Holidays in Berlin |
| `calendar.json` | Reading a calendar file |
| `recurrences.json` | Dates of recurring events |
| `event-text.json` | Descriptions of events |
| `article-content.json` | Reading the HTML of an article |
| `search.json` | Search |

Add a case there for a bug in this logic: the unit tests of both apps read it, and a pull request can only be merged after
both pass. For logic without such a file, add a test with the same name to both apps.

## Pins

The pins follow the map on <https://www.berlin-vegan.de/map/>. The color shows the
vegan status:

| Pin | Meaning |
|---|---|
| Green with a white V | Fully vegan |
| Orange | Vegetarian, with vegan options |
| Red | Omnivore, with vegan options |

The Android app draws them in `PinIcon.kt`, the iOS app in `PlacesMap.swift`.

## License

The source code is licensed under the [GNU General Public License, version 3](LICENSE), with an
[additional permission for the App Store](APP-STORE-EXCEPTION.md). Contributions are under the same terms.

The license does not cover these parts:

- The name "Berlin-Vegan" and the logo belong to Berlin-Vegan. A changed app needs its own name
  and logo.
- The places, events, articles and photos that the app loads, and those in the screenshots,
  belong to Berlin-Vegan or their authors. Using them needs a written permission, see the
  [imprint](https://www.berlin-vegan.de/impressum/).
- The icons from Google Material Symbols, the map style and the libraries keep their own
  licenses. The app lists the libraries under "Open source licenses".
