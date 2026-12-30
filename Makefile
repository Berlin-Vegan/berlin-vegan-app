# Short names for the Gradle commands. Run "make" to list them.

GRADLE := ./gradlew
XCODEBUILD := xcodebuild -project ios/BerlinVegan.xcodeproj -scheme BerlinVegan
SIMULATOR ?= iPhone 17 Pro
# More options for the iOS UI tests
TEST_OPTIONS ?=

.DEFAULT_GOAL := help
.PHONY: help install build beta android-play test ui-test lint check web web-test web-package ios-texts ios-test ios-build ios-ui-test ios-testflight licenses clean

help: ## List all commands
	@grep -E '^[a-z-]+:.*## ' $(MAKEFILE_LIST) | awk -F ':.*## ' '{printf "  make %-14s %s\n", $$1, $$2}'

install: ## Build the debug app and install it on all connected devices
	$(GRADLE) :androidApp:installDebug

build: ## Build the debug app
	$(GRADLE) :androidApp:assembleDebug

beta: ## Build the app for testers, as small and fast as the release
	$(GRADLE) :androidApp:assembleBeta

android-play: ## Upload the Android app for testers to Google Play, for example with BUILD=39
	androidApp/play.sh "$(BUILD)"

test: ## Run the unit tests
	$(GRADLE) :shared:testAndroidHostTest :composeApp:testAndroidHostTest

ui-test: ## Run the UI tests on all connected devices and emulators
	$(GRADLE) :composeApp:connectedAndroidDeviceTest

lint: ## Run Android lint
	$(GRADLE) :androidApp:lintDebug

check: ## Run tests and lint, and build the debug app
	$(GRADLE) :shared:testAndroidHostTest :composeApp:testAndroidHostTest :androidApp:lintDebug :androidApp:assembleDebug

web: ## Start the web preview on http://localhost:8080
	$(GRADLE) :composeApp:jsBrowserDevelopmentRun

web-test: ## Run the unit tests in Chrome without a window
	$(GRADLE) :shared:jsBrowserTest :composeApp:jsBrowserTest

web-package: ## Build the web preview as one file for a server
	$(GRADLE) :composeApp:jsBrowserDistribution
	tar --create --gzip --file=composeApp/build/berlin-vegan-web.tar.gz \
		--exclude='*.map' --exclude='*.mjs' --exclude='skiko.wasm' \
		--owner=0 --group=0 --mode=u=rwX,go=rX \
		--directory=$(CURDIR)/composeApp/build/dist/js/productionExecutable . --directory=$(CURDIR)/web .
	@echo "Ready: composeApp/build/berlin-vegan-web.tar.gz"

ios-texts: ## Copy the texts of the app into the iOS app
	$(GRADLE) :composeApp:exportTextsForIos

ios-test: ## Run the tests of the iOS logic (only on a Mac)
	swift test --package-path ios/Core

ios-build: ## Build the iOS app for the simulator (only on a Mac)
	$(XCODEBUILD) -destination "generic/platform=iOS Simulator" build

ios-ui-test: ## Open all pages of the iOS app in a simulator (only on a Mac)
	$(XCODEBUILD) -destination "platform=iOS Simulator,name=$(SIMULATOR)" -parallel-testing-enabled NO $(TEST_OPTIONS) test

ios-testflight: ## Upload the iOS app for testers, for example with BUILD=4 (only on a Mac)
	ios/testflight.sh "$(BUILD)"

licenses: ## Update the list of libraries and licenses in the app
	$(GRADLE) :composeApp:exportLibraryDefinitions

clean: ## Delete the build output
	$(GRADLE) clean
