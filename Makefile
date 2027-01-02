# Short names for the Gradle commands. Run "make" to list them.

GRADLE := ./gradlew
# The lint of androidApp does not look into the other modules.
LINT := :shared:lintAndroidMain :composeApp:lintAndroidMain :androidApp:lintDebug
XCODEBUILD := xcodebuild -project ios/BerlinVegan.xcodeproj -scheme BerlinVegan
SIMULATOR ?= iPhone 17 Pro
# Version 1.7.12. It also runs ShellCheck on the scripts in the workflows.
ACTIONLINT := rhysd/actionlint@sha256:b1934ee5f1c509618f2508e6eb47ee0d3520686341fec936f3b79331f9315667
SWIFT_CODE := ios/BerlinVegan ios/BerlinVeganUITests ios/Core/Package.swift ios/Core/Sources ios/Core/Tests
# More options for the iOS UI tests
TEST_OPTIONS ?=

.DEFAULT_GOAL := help
.PHONY: help install build beta android-play test data-test ui-test lint format lint-scripts check ios-texts ios-test ios-data-test ios-build ios-format ios-lint ios-release-build ios-ui-test ios-testflight licenses clean

help: ## List all commands
	@grep -E '^[a-z-]+:.*## ' $(MAKEFILE_LIST) | awk -F ':.*## ' '{printf "  make %-14s %s\n", $$1, $$2}'

install: ## Build the debug app and install it on all connected devices
	$(GRADLE) :androidApp:installDebug

build: ## Build the debug app
	$(GRADLE) :androidApp:assembleDebug

beta: ## Build the app for testers, as small and fast as the release
	$(GRADLE) :androidApp:assembleBeta

android-play: ## Upload the Android app for testers to Google Play
	androidApp/play.sh

test: ## Run the unit tests
	$(GRADLE) :shared:testAndroidHostTest :composeApp:testAndroidHostTest

data-test: ## Read the real data of the website with the code of the Android app
	REAL_DATA=1 $(GRADLE) :shared:testAndroidHostTest --tests '*RealDataTest' --rerun

ui-test: ## Run the UI tests on all connected devices and emulators
	$(GRADLE) :composeApp:connectedAndroidDeviceTest

lint: ## Run Android lint
	$(GRADLE) $(LINT)

format: ## Format the Kotlin code
	$(GRADLE) ktlintFormat

lint-scripts: ## Check the shell scripts and the GitHub workflows (needs ShellCheck and Docker)
	shellcheck $$(git ls-files '*.sh')
	docker run --rm --volume "$(CURDIR):/repo:ro" --workdir /repo $(ACTIONLINT)

check: ## Check the format, run tests and lint, and build the debug app
	$(GRADLE) ktlintCheck :shared:testAndroidHostTest :composeApp:testAndroidHostTest $(LINT) :androidApp:assembleDebug

ios-texts: ## Copy the texts of the app into the iOS app
	$(GRADLE) :composeApp:exportTextsForIos

ios-test: ## Run the tests of the iOS logic (only on a Mac)
	swift test --package-path ios/Core

ios-data-test: ## Read the real data of the website with the code of the iOS app (only on a Mac)
	REAL_DATA=1 swift test --package-path ios/Core --filter RealDataTests

ios-build: ## Build the iOS app for the simulator (only on a Mac)
	$(XCODEBUILD) -destination "generic/platform=iOS Simulator" build

ios-format: ## Format the Swift code (only on a Mac)
	xcrun swift-format format --in-place --parallel --recursive $(SWIFT_CODE)

ios-lint: ## Check the format of the Swift code (only on a Mac)
	xcrun swift-format lint --strict --parallel --recursive $(SWIFT_CODE)

ios-release-build: ## Build the iOS app as for the App Store, but without signing it (only on a Mac)
	$(XCODEBUILD) -configuration Release -destination "generic/platform=iOS" CODE_SIGNING_ALLOWED=NO build

ios-ui-test: ## Open all pages of the iOS app in a simulator (only on a Mac)
	$(XCODEBUILD) -destination "platform=iOS Simulator,name=$(SIMULATOR)" -parallel-testing-enabled NO $(TEST_OPTIONS) test

ios-testflight: ## Upload the iOS app for testers to TestFlight (only on a Mac)
	ios/testflight.sh

licenses: ## Update the list of libraries and licenses in the app
	$(GRADLE) :composeApp:exportLibraryDefinitions

clean: ## Delete the build output
	$(GRADLE) clean
