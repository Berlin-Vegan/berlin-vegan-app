# Short names for the Gradle commands. Run "make" to list them.

GRADLE := ./gradlew

.DEFAULT_GOAL := help
.PHONY: help install build beta test ui-test lint check web web-test licenses clean

help: ## List all commands
	@grep -E '^[a-z-]+:.*## ' $(MAKEFILE_LIST) | awk -F ':.*## ' '{printf "  make %-9s %s\n", $$1, $$2}'

install: ## Build the debug app and install it on all connected devices
	$(GRADLE) :androidApp:installDebug

build: ## Build the debug app
	$(GRADLE) :androidApp:assembleDebug

beta: ## Build the app for testers, as small and fast as the release
	$(GRADLE) :androidApp:assembleBeta

test: ## Run the unit tests
	$(GRADLE) :composeApp:testAndroidHostTest

ui-test: ## Run the UI tests on all connected devices and emulators
	$(GRADLE) :composeApp:connectedAndroidDeviceTest

lint: ## Run Android lint
	$(GRADLE) :androidApp:lintDebug

check: ## Run tests and lint, and build the debug app
	$(GRADLE) :composeApp:testAndroidHostTest :androidApp:lintDebug :androidApp:assembleDebug

web: ## Start the web preview on http://localhost:8080
	$(GRADLE) :composeApp:jsBrowserDevelopmentRun

web-test: ## Run the unit tests in Chrome without a window
	$(GRADLE) :composeApp:jsBrowserTest

licenses: ## Update the list of libraries and licenses in the app
	$(GRADLE) :composeApp:exportLibraryDefinitions

clean: ## Delete the build output
	$(GRADLE) clean
