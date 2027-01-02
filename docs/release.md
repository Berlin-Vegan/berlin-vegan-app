# Release plan

Status: started on 2026-12-27. The first part is done once, before version 4.0.0. The second part
applies to every release.

## Once, before the first release

### Google Play account and signing

- [ ] Transfer the app from the current account holder to the new developer account.
- [ ] Get the signing key and its passwords through a password manager. They never go into this
  repository.
- [ ] Find out whether Play App Signing is active. If it is not and the key is lost, the existing app
  cannot be updated and a new store entry is needed.
- [ ] Look up the highest version code in the Play Console. The old repository contains 37, so the
  new app starts at 38.

### Release build

- [x] Turn on R8 in `androidApp/build.gradle.kts`. The release build shrinks from 75 to 43 MB.
- [ ] Add a GitHub Actions workflow that builds the signed app bundle for the Play Store. The key and
  its passwords are GitHub secrets.
- [x] Build the shrunk app in the CI, so that a mistake in the rules of R8 shows up there (done on 2027-01-02).
- [ ] Run the UI tests with the shrunk app. R8 can remove code that is only found at run time, and the
  debug build of the CI does not show that.

### App Store

- [x] Allow the App Store in the license, because its terms conflict with the GPL. See the
  [additional permission](../APP-STORE-EXCEPTION.md) (done on 2026-12-30, when all code was by one author).
- [ ] Do the steps in [ios.md](ios.md#before-the-release).
- [ ] Before April 2027: upload the app with Xcode 27, see [ios.md](ios.md#xcode-27). Fill in the environment "testflight"
  and start `testflight.yml` once.

### Privacy policy

- [ ] Check the [draft of the privacy policy](privacy-policy-de.md). Fill in the texts in square
  brackets, and let somebody with legal knowledge read it.
- [ ] Publish it as its own page on the website. The current page there is from 2018 and covers only
  the website. [Google Play](https://support.google.com/googleplay/android-developer/answer/10144311)
  asks for a public web page, not a PDF, and the app has to show the policy or link to it. One page
  can do both.
- [ ] Change the ID and the address of the page in `WebsitePageScreen.kt`, and for iOS in `MoreView.swift`.
- [ ] Enter the address in the Play Console and in App Store Connect.

### Tests that are still missing

- [ ] Update from the Play Store version to the new one. The favorites must still be there. This needs
  the real signing key.
- [ ] Add an event to Google Calendar on a phone with an account.
- [ ] Use the app with the screen readers TalkBack and VoiceOver on a phone. On 2026-12-30, the names of all controls on the
  main pages were checked in an emulator and a simulator, and TalkBack read the start page and the map with its list.
- [x] Look at the app on a tablet, upright and sideways (done in the emulator on 2026-12-27).
- [ ] Zoom the map and the photos with two fingers.
- [ ] Check the viewing direction on the map outdoors.
- [ ] Look at the themed icon on the home screen.

### Store entry

- [ ] Write the description in German and English and take new screenshots for the store.
- [ ] Change the version from the last beta to 4.0.0.

## Release for testers

Until the real signing key is here, testers get the Android app from a GitHub release or from the
[internal test in Google Play](#internal-test-in-google-play). The iOS app comes from [TestFlight](ios.md#testflight).

For the GitHub release, the workflow `release.yml` runs `make beta` for every tag with a version. This builds the same app as
the release, but with its own ID, `org.berlin_vegan.bvapp.beta`. It lives next to the Play Store app and never replaces it.

The app on GitHub has a key of its own. It has to stay the same, otherwise testers have to uninstall the app before an update.
The workflow checks that the certificate has this fingerprint:

```text
SHA-256: 724289487d2a0c33b33962afb3b77d2be3c0a44ec7bcaf4e35d3695f0cf1a4a6
```

On your own computer, `make beta` uses the debug key, so this build cannot update the app from GitHub. `4.0.0-beta.1` had a
debug key too. Testers who have it uninstall it once before they install a newer version.

The key and its password are in `~/.config/berlin-vegan/github-release.p12` and `github-release.env` on the computer of the
person who releases. Keep a copy of both, because GitHub never shows a secret again. Once: create the environment "release" in
the settings of the repository, which only tags with `v*` can use, and store both there:

```bash
( set -euo pipefail; . ~/.config/berlin-vegan/github-release.env
  base64 --wrap=0 "$KEY_FILE" | gh secret set RELEASE_KEYSTORE --env release
  printf '%s' "$KEY_PASSWORD" | gh secret set RELEASE_KEYSTORE_PASSWORD --env release )
```

For every release:

1. Do steps 1 to 6 of the next section. A new version is for example `4.0.0-beta.1`.
2. Create a tag with the version and the notes for the testers, and push it:
   `git tag -a v4.0.0-beta.1`, then `git push origin v4.0.0-beta.1`.
3. Check that the workflow is green, and install the APK from the release.

A version tag and its release cannot be changed or deleted afterwards. To correct a mistake, publish the next version.

Everyone can download the APK from the release. Testers have to allow their browser to install apps.

`gh attestation verify <APK> --repo Berlin-Vegan/berlin-vegan-app` checks that an APK comes from the workflow.

R8 shortens the names in the app, so a crash report is hard to read. The release has the file `mapping-<version>.txt.gz` for
that. Unpack it and use the tool from the Android SDK command line tools:
`~/Android/Sdk/cmdline-tools/latest/bin/retrace mapping-<version>.txt <report>`.

### Internal test in Google Play

`make android-play` builds the same app for testers, signs it with the upload key, checks the signature and uploads it to
the internal test. It asks Google Play for the next free version code, so the number in `build.gradle.kts` stays as it is.

The app for testers has an ID and an entry in the Play Console of its own, so it lives next to the Play Store app and the
one from GitHub. The ID, the key and the passwords are not in this repository, because it is public. They are in
`~/.config/berlin-vegan/play.env`, which only its owner can read (`chmod 600`):

```bash
APPLICATION_ID=    # ID of the app for testers in the Play Console
KEY_FILE=          # Path of the keystore with the upload key
KEY_ALIAS=upload
KEY_PASSWORD=''    # In single quotes, for the keystore and the key
CREDENTIALS_FILE=  # Path of the JSON file of the service account
RELEASE_STATUS=    # DRAFT if Google refuses the upload because the app is still a draft
```

Without `CREDENTIALS_FILE`, the command only builds and signs the bundle. The first one has to be uploaded in the Play
Console. For the service account, once:

1. Create a project in the Google Cloud Console and turn on the "Google Play Android Developer API".
2. Create a service account there without any roles, and download a key for it as JSON.
3. Invite its email address in the Play Console under "Users and permissions", only for the app for testers and only
   with the right to release to test tracks.

## Before every release

1. Merge or close the open pull requests from Dependabot.
2. Run `make licenses` and commit the list if it has changed. For iOS, compare `ios/BerlinVegan/Licenses` with the
   libraries.
3. Compare the privacy policy with the app. Each new server, permission or stored file changes it. The
   form about data safety in the Play Console has to say the same.
4. Take new screenshots for the README, see below. Renew those in the store if a screen looks
   different.
5. Raise `versionCode` and set `versionName` in `androidApp/build.gradle.kts`. Every upload to the
   Play Store needs a higher version code. For iOS, set `MARKETING_VERSION` in the Xcode project.
6. Check that the CI is green for the commit that becomes the release.
7. Test the release build by hand on Android 10 and on a phone with a new Android version: map, list,
   search, filters, own location, detail page, favorites, events, blog, start without a
   connection and dark theme.
8. Write the release notes in German and English.
9. Upload the app bundle to the internal test track and install it from there.
10. Release it to a part of the users first, then to all.

## After every release

1. Tag the commit with the version, for example `v4.0.0`, and create a GitHub release with the notes. Before that,
   change `release.yml`, because it builds the app for testers for every tag.
2. Look at the crash reports and reviews in the Play Console during the first days.

## Screenshots for the README

The images in `docs/images` show four pages of each app: the start screen, the map with a selected place, the
events by month, and the blog. The names of the iOS ones start with `ios-`. All use the light theme, German
and a position in the center of Berlin, and are scaled to a width of 540 pixels. Take them in the afternoon or
set the clock to it, because the start screen shows the places that are open now.

The month view shows a day with the Berlin-Vegan Stammtisch, scrolled until its whole card is visible. The start
screen shows the open places nearby only after the app has found the position.

- Android: an emulator with 1080 x 2400 pixels. Start it with `-gpu host`: the software renderer draws the
  numbers on the map in magenta.
- iOS: a simulator of the iPhone 17 Pro. `xcrun simctl location` sets the position and
  `xcrun simctl status_bar` the clock in the status bar. The app itself uses the clock of the Mac.
