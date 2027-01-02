# The Android app

The app is written in Kotlin with Compose. It runs on Android 10 and later. The basics are in [concept.md](concept.md), and
the steps before a release are in [release.md](release.md).

## Requirements

These steps are for Ubuntu 24.04. Android Studio is optional, the command line is enough.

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

## Build and test

Run these commands in the project root. They need `make` (`sudo apt install make`).

| Task | Command |
|---|---|
| Install on all connected devices | `make install` |
| Build the debug app only | `make build` |
| Run the unit tests | `make test` |
| Run the UI tests on all connected devices | `make ui-test` |
| Run Android lint | `make lint` |
| Format the Kotlin code, with the rules in `.editorconfig` | `make format` |
| Check the format, run unit tests and lint, and build | `make check` |
| Check the shell scripts and workflows, needs `shellcheck` and Docker | `make lint-scripts` |
| Read the real data of the website with the code of the app | `make data-test` |
| Build the small and fast app for testers | `make beta` |
| Upload the app for testers to Google Play, see [release.md](release.md#internal-test-in-google-play) | `make android-play` |
| Update the texts of the iOS app after a change in `strings.xml` | `make ios-texts` |
| Update the list of licenses after adding or removing a library | `make licenses` |
| Delete the build output | `make clean` |

`make` alone lists all commands. The Gradle commands behind them are in the [Makefile](../Makefile). From another
folder, add `-C` and the path, for example `make -C ~/dev/berlin-vegan-app install`.

The debug app has its own ID, `org.berlin_vegan.bvapp.debug`, and can be installed
next to the Play Store app. The UI tests are a separate app with fixed data and do not
touch the installed one. Unlock the phone before you start them.

## Map style

`composeApp/src/commonMain/composeResources/files/map-style-light.json` is the
OpenFreeMap style "positron" with changed colors, its license is in
`composeApp/licenses`. `map-style-dark.json` next to it has
the same layers in dark colors, so a change to the layers belongs in both files. The
map must keep showing the attribution for OpenMapTiles and OpenStreetMap.
