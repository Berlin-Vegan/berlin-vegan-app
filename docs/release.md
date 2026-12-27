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

- [ ] Turn on R8 in `androidApp/build.gradle.kts`. Without it the release build has 74 MB. A release
  built on a computer is then the same as one from the pipeline.
- [ ] Add a GitHub Actions workflow that builds the signed app bundle for the Play Store. The key and
  its passwords are GitHub secrets.
- [ ] Run the UI tests with the shrunk app. R8 can remove code that is only found at run time, and the
  debug build of the CI does not show that.

### Privacy policy

- [ ] Check the [draft of the privacy policy](privacy-policy-de.md). Fill in the texts in square
  brackets, and let somebody with legal knowledge read it.
- [ ] Publish it as its own page on the website. The current page there is from 2018 and covers only
  the website. [Google Play](https://support.google.com/googleplay/android-developer/answer/10144311)
  asks for a public web page, not a PDF, and the app has to show the policy or link to it. One page
  can do both.
- [ ] Change the ID and the address of the page in `WebsitePageScreen.kt`.
- [ ] Enter the address in the Play Console.

### Tests that are still missing

- [ ] Update from the Play Store version to the new one. The favorites must still be there. This needs
  the real signing key.
- [ ] Add an event to Google Calendar on a phone with an account.
- [ ] Use the app with the screen reader TalkBack.
- [x] Look at the app on a tablet, upright and sideways (done in the emulator on 2026-12-27).
- [ ] Zoom the map and the photos with two fingers.
- [ ] Check the viewing direction on the map outdoors.
- [ ] Look at the themed icon on the home screen.

### Store entry

- [ ] Write the description in German and English and take new screenshots for the store.
- [ ] Change the version from 4.0.0-beta to 4.0.0.

## Before every release

1. Merge or close the open pull requests from Dependabot.
2. Run `make licenses` and commit the list if it has changed.
3. Compare the privacy policy with the app. Each new server, permission or stored file changes it. The
   form about data safety in the Play Console has to say the same.
4. Take new screenshots for the README, see below. Renew those in the store if a screen looks
   different.
5. Raise `versionCode` and set `versionName` in `androidApp/build.gradle.kts`. Every upload needs a
   higher version code, also a beta.
6. Check that the CI is green for the commit that becomes the release.
7. Test the release build by hand on Android 10 and on a phone with a new Android version: map, list,
   search, filters, own location, detail page, favorites, events, magazine, start without a
   connection and dark theme.
8. Write the release notes in German and English.
9. Upload the app bundle to the internal test track and install it from there.
10. Release it to a part of the users first, then to all.

## After every release

1. Tag the commit with the version, for example `v4.0.0`, and create a GitHub release with the notes.
2. Look at the crash reports and reviews in the Play Console during the first days.

## Screenshots for the README

The four images in `docs/images` show the start screen, the map with a selected place, the list and the
events. Each exists twice, in the light theme and as `-dark` in the dark theme. GitHub shows the one that
fits the theme of the reader. All come from an emulator with 1080 x 2400 pixels, in German with a position
in the center of Berlin. They are scaled to a width of 540 pixels.
