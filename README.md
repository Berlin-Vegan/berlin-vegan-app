# Berlin-Vegan app

A proposal for a new Berlin-Vegan app: vegan restaurants, shops,
events and articles from [berlin-vegan.de](https://www.berlin-vegan.de).
Whether it becomes the next official version is not decided yet.
Android comes first. An [app for iOS](docs/ios.md) is in development.
It would be the fourth generation of the app, see [the earlier versions](docs/history.md).

The app shows restaurants and shops from the live data on a map and in a list, with
search, filters, favorites and a detail page. It shows the events of the next 12 months
as a list and by month, and can add them to the calendar of the phone. The magazine
shows all articles and reviews, and the start screen has a selection from all sections
and one search for all of them. The app also works without a connection, with the last
loaded data.

<p>
<img src="docs/images/home.png" alt="Start screen with open places nearby" width="200">
<img src="docs/images/map.png" alt="Map of Berlin with search, filters, pins and a selected place" width="200">
<img src="docs/images/events.png" alt="List of events by day" width="200">
<img src="docs/images/events-month.png" alt="Events by month, with more dots and a darker color on days with more events, and the card of the Berlin-Vegan Stammtisch" width="200">
<img src="docs/images/magazine.png" alt="Magazine with the latest articles" width="200">
</p>

<details>
<summary>Screenshots in the dark theme</summary>
<br>
<p>
<img src="docs/images/home-dark.png" alt="Start screen with open places nearby, dark theme" width="200">
<img src="docs/images/map-dark.png" alt="Map of Berlin with search, filters, pins and a selected place, dark theme" width="200">
<img src="docs/images/events-dark.png" alt="List of events by day, dark theme" width="200">
<img src="docs/images/events-month-dark.png" alt="Events by month, with more dots and a darker color on days with more events, and the card of the Berlin-Vegan Stammtisch, dark theme" width="200">
<img src="docs/images/magazine-dark.png" alt="Magazine with the latest articles, dark theme" width="200">
</p>
</details>

- [Concept](docs/concept.md): scope, data sources, technology, open questions
- [Animations](docs/animations.md): all animations and where to find them in the code
- [Release plan](docs/release.md): what to do before a release
- [Web preview](docs/web-preview.md): how to put it on a server

## Project structure

| Path | Content |
|---|---|
| `shared` | Kotlin code without a UI, for Android and the web preview: opening hours, holidays, events, articles, filters, data loading and their tests |
| `composeApp` | The UI with Compose, the map and the view models. The web preview is in `src/jsMain` |
| `androidApp` | Thin Android shell: manifest, application ID, version |
| `ios` | The app for iPhone and iPad, written in Swift |
| `testdata` | Test cases that the unit tests of both apps read |
| `web` | Files for the server of the web preview |
| `gradle/libs.versions.toml` | All library versions |

## Requirements

These steps are for the Android app on Ubuntu 24.04. Android Studio is optional, the command line is
enough. The iOS app needs a Mac with Xcode instead, see [how to set it up](docs/ios.md#requirements).

| What | Version | Needed for |
|---|---|---|
| JDK | 21 (17 is the minimum) | Gradle and the Kotlin compiler |
| Android SDK platform | `android-37.2` | Building |
| Android SDK build tools | 36.0.0 | Building |
| Android SDK platform tools | 37.0.0 or later | `adb`, installs the app on a device |
| `android-sdk-platform-tools-common` | from Ubuntu | Access to a phone over USB |
| Android emulator and system image | optional | Testing without a phone |

Gradle itself and all libraries are downloaded by `./gradlew`.

1. Install the Ubuntu packages:

   ```bash
   sudo apt install openjdk-21-jdk android-sdk-platform-tools-common
   ```

2. Download the
   [Android command line tools](https://developer.android.com/studio#command-line-tools-only)
   and unpack them to `~/Android/Sdk/cmdline-tools/latest`. Android Studio can
   install the SDK as well.
3. Install the SDK packages:

   ```bash
   ~/Android/Sdk/cmdline-tools/latest/bin/sdkmanager "platforms;android-37.2" "build-tools;36.0.0" "platform-tools"
   ```

4. Create `local.properties` in the project root with the path to the SDK. Git
   ignores this file.

   ```properties
   sdk.dir=/home/<user>/Android/Sdk
   ```

### Phone

1. Tap the build number under "About phone" seven times. This unlocks the
   developer options.
2. Turn on "USB debugging" under "System" > "Developer options".
3. Connect the phone and allow USB debugging for this computer.
4. Check the connection. The phone must be listed as `device`.

   ```bash
   ~/Android/Sdk/platform-tools/adb devices
   ```

| `adb devices` shows | Solution |
|---|---|
| `no permissions` | Install `android-sdk-platform-tools-common`, then unplug the phone and connect it again |
| `unauthorized` | Confirm the question on the phone |
| nothing | Turn on USB debugging, or try another cable |

### Emulator

The emulator needs access to `/dev/kvm`. Install it together with a system image
and create a virtual device:

```bash
~/Android/Sdk/cmdline-tools/latest/bin/sdkmanager "emulator" "system-images;android-37.0;google_apis;x86_64"
```

```bash
~/Android/Sdk/cmdline-tools/latest/bin/avdmanager create avd -n berlin-vegan -d pixel_8 -k "system-images;android-37.0;google_apis;x86_64"
```

```bash
~/Android/Sdk/emulator/emulator -avd berlin-vegan -no-snapshot -gpu host -feature Minigbm,VirtioGpuNext
```

With emulator 36.6.11 and this image, the Android system crashes when the screen
is read. The `-feature` option avoids it. `-gpu swiftshader` also starts, but draws
white map text in pink. That is a fault of the software renderer, not of the app.

To test on Android 10, the oldest supported version, use the image
`system-images;android-29;google_apis;x86_64` and leave out the `-feature` option.

## Build and run

Run these commands in the project root. They need `make` (`sudo apt install make`).

| Task | Command |
|---|---|
| Install on all connected devices | `make install` |
| Build the debug app only | `make build` |
| Run the unit tests | `make test` |
| Run the UI tests on all connected devices | `make ui-test` |
| Run Android lint | `make lint` |
| Run unit tests, lint and build | `make check` |
| Build the small and fast app for testers | `make beta` |
| Start the web preview on <http://localhost:8080> | `make web` |
| Run the unit tests in the browser | `make web-test` |
| Build the web preview as one file for a server | `make web-package` |
| Update the texts of the iOS app after a change in `strings.xml` | `make ios-texts` |
| Update the list of licenses after adding or removing a library | `make licenses` |
| Delete the build output | `make clean` |

`make` alone lists all commands. The Gradle commands behind them are in the
[Makefile](Makefile). From another folder, add `-C` and the path, for example
`make -C ~/dev/berlin-vegan-app install`.

The [web preview](docs/concept.md#later-web-version) shows the app in a browser at the size of
a phone. `make web` runs until you stop it with Ctrl+C. `make web-test` needs Chrome, or another
Chromium with its path in `CHROME_BIN`.

The commands for the iOS app need a Mac, see [build and test](docs/ios.md#build-and-test).

The debug app has its own ID, `org.berlin_vegan.bvapp.debug`, and can be installed
next to the Play Store app. The UI tests are a separate app with fixed data and do not
touch the installed one. Unlock the phone before you start them.

[CI](.github/workflows/ci.yml) runs `make check`, `make web-test`, the UI tests on Android 10 and Android 17, and the tests
of the iOS app for every pull request and every push to `main`. A pull request that changes neither the iOS app nor
`testdata` skips the tests on iOS. CI also checks that the texts of the iOS app are up to date.
[Another workflow](.github/workflows/release.yml) builds the app for testers for every tag with a
version, see the [release plan](docs/release.md#release-for-testers).
A [third one](.github/workflows/dependencies.yml) tells GitHub which libraries are in the app, so
Dependabot can warn about vulnerabilities in them.

## Bugs in both apps

The apps for Android and iOS share no code, so a bug in one of them is often in the other one too. A fix covers both, or
its pull request says why the other app is not affected.

The files in `testdata` have test cases for logic that exists in both apps. So far, this is `opening-hours.json`. Add a
case there for a bug in this logic: the unit tests of both apps read it, and a pull request can only be merged after both
pass. For logic without such a file, add a test with the same name to both apps.

## Pins

The pins follow the map on <https://www.berlin-vegan.de/map/>. The color shows the
vegan status:

| Pin | Meaning |
|---|---|
| Green with a white V | Fully vegan |
| Orange | Vegetarian, with vegan options |
| Red | Omnivore, with vegan options |

They are drawn as vectors in `PinIcon.kt`.

## Map style

`composeApp/src/commonMain/composeResources/files/map-style-light.json` is the
OpenFreeMap style "positron" with changed colors, its license is in
`composeApp/licenses`. `map-style-dark.json` next to it has
the same layers in dark colors, so a change to the layers belongs in both files. The
map must keep showing the attribution for OpenMapTiles and OpenStreetMap.

## License

The source code is licensed under the [GNU General Public License, version 3](LICENSE).

The license does not cover these parts:

- The name "Berlin-Vegan" and the logo belong to Berlin-Vegan. A changed app needs its own name
  and logo.
- The places, events, articles and photos that the app loads, and those in the screenshots,
  belong to Berlin-Vegan or their authors. Using them needs a written permission, see the
  [imprint](https://www.berlin-vegan.de/impressum/).
- The icons from Google Material Symbols, the map style and the libraries keep their own
  licenses. The app lists the libraries under "Open source licenses".
- The emojis of the web preview are from Noto Color Emoji, under the
  [SIL Open Font License](composeApp/src/jsMain/composeResources/files/emoji-license.txt).
