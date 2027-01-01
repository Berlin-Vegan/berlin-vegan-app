# Berlin-Vegan app

The [README](README.md) has the project structure. The commands are in [docs/android.md](docs/android.md) and
[docs/ios.md](docs/ios.md).

## A fix concerns both apps

The app for Android (`shared`, `composeApp`, `androidApp`) and the one for iOS (`ios`) share no code. For every bug:

1. Look for the same bug in the other app. The files in `ios/Core` have mostly the same names as those in `shared`.
2. Fix it in both apps in the same pull request. If the other app is not affected, write the reason into the section
   "Other app" of the pull request.
3. For a bug in the logic, add a case to the file in `testdata` that both apps test. If there is none for this part, add a
   test with the same name to both apps.
4. The tests of the iOS app need a Mac. On Linux, first look for one that you can reach over SSH. If you do not know
   its address, not even from your memory, ask for it. [Build and test](docs/ios.md#build-and-test) has the commands. If
   you could not run the tests, say so. CI runs them. If `make ios-ui-test` has passed for the last commit, put the line
   from [Build and test](docs/ios.md#build-and-test) into the pull request, so that CI skips these tests. Never
   write the address or the user of a Mac into this repository, because it is public.
