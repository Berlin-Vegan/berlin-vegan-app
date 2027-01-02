import XCTest

/// The app with the answers from `FixedData.swift`.
@MainActor
private func newApp() -> XCUIApplication {
    let app = XCUIApplication()
    app.launchArguments = ["-fixed-data"]
    return app
}

/// Opens the pages of the app one after the other. The data is always the same, only the map comes from the web. The
/// screenshots are in the report.
final class PagesTests: XCTestCase {
    @MainActor private lazy var app = newApp()

    /// Not `async`. Otherwise a failed test crashes the test runner, and Xcode does not repeat the test.
    override func setUp() {
        continueAfterFailure = false
        MainActor.assumeIsolated { newApp().launch() }
    }

    /// The sections in the order of the bar, with the names of their symbols.
    private enum Tab: String, CaseIterable {
        case home = "house", map, events = "calendar", magazine = "book", more = "ellipsis"
    }

    /// The bar at the top of the iPad is not a `TabBar` for the tests, but its buttons have the names of the symbols.
    @MainActor
    private func button(of tab: Tab) -> XCUIElement {
        if UIDevice.current.userInterfaceIdiom == .pad { return app.buttons[tab.rawValue].firstMatch }
        return app.tabBars.buttons.element(boundBy: Tab.allCases.firstIndex(of: tab)!)
    }

    @MainActor
    private func open(_ tab: Tab) {
        // After scrolling down, the bar at the bottom is small, and the first tap only opens it.
        if app.tabBars.buttons.count == 1 {
            app.tabBars.buttons.firstMatch.tap()
            sleep(1)
        }
        button(of: tab).tap()
    }

    @MainActor
    private func waitFor(_ element: XCUIElement, _ line: UInt = #line) {
        XCTAssert(element.waitForExistence(timeout: 30), "\(element) is missing", line: line)
    }

    @MainActor
    private func takePicture(_ name: String) {
        let picture = XCTAttachment(screenshot: app.screenshot())
        picture.name = name
        picture.lifetime = .keepAlways
        add(picture)
    }

    @MainActor
    func testHomeAndSearch() {
        waitFor(app.buttons["map-card"])
        sleep(3)
        takePicture("home")
        app.swipeUp()
        takePicture("home-events")
        app.swipeUp()
        app.swipeUp()
        takePicture("home-end")
        app.swipeDown(velocity: .fast)
        app.swipeDown(velocity: .fast)

        let field = app.searchFields.firstMatch
        waitFor(field)
        field.tap()
        field.typeText("brunch")
        // The first cell is the heading.
        let result = app.cells.element(boundBy: 1)
        waitFor(result)
        takePicture("search")
        result.tap()
        XCTAssert(field.waitForNonExistence(timeout: 10))
        takePicture("search-result")
    }

    /// The start page explains what the location is good for, before iOS asks its only question.
    @MainActor
    func testLocationCard() {
        app.terminate()
        app.resetAuthorizationStatus(for: .location)
        app.launch()
        let card = app.buttons["nearby-card"]
        waitFor(card)
        takePicture("nearby-card")
        card.tap()
        // The second answer allows the location while the app is used, in every language.
        let answer = XCUIApplication(bundleIdentifier: "com.apple.springboard").alerts.buttons.element(boundBy: 1)
        waitFor(answer)
        takePicture("nearby-question")
        answer.tap()
        sleep(1)
        takePicture("nearby-search")
        // The search takes at least two seconds, and ten without a position. The hidden card is there until it ends.
        XCTAssert(card.waitForNonExistence(timeout: 20))
        sleep(1)
        takePicture("nearby-places")
    }

    @MainActor
    func testMapListAndPlace() {
        open(.map)
        let toggle = app.buttons["map-or-list"]
        waitFor(toggle)
        sleep(4)
        takePicture("map")
        toggle.tap()
        waitFor(app.cells.element(boundBy: 2))
        takePicture("list")
        // The area next to the heart belongs to it, so the page of the place must not open.
        let row = app.cells.element(boundBy: 1)
        let besideHeart = row.coordinate(withNormalizedOffset: .zero)
            .withOffset(CGVector(dx: row.frame.width - 46, dy: 28))
        besideHeart.tap()
        sleep(1)
        XCTAssert(toggle.isHittable)
        takePicture("list-heart")
        besideHeart.tap()
        sleep(1)
        // Not every place has a photo, and which one is the first depends on the location.
        let photo = app.buttons["photo"].firstMatch
        for index in 1...4 {
            app.cells.element(boundBy: index).tap()
            if photo.waitForExistence(timeout: 3) { break }
            app.navigationBars.buttons.firstMatch.tap()
            waitFor(toggle)
        }
        takePicture("place")
        photo.tap()
        sleep(3)
        takePicture("photo")
        app.navigationBars.buttons.firstMatch.tap()
        sleep(1)
        app.swipeUp()
        takePicture("place-end")
    }

    @MainActor
    func testSelectionOnTheMap() {
        open(.map)
        let toggle = app.buttons["map-or-list"]
        waitFor(toggle)
        toggle.tap()
        let place = app.cells.element(boundBy: 1)
        waitFor(place)
        let name = place.staticTexts.firstMatch.label
        app.searchFields.firstMatch.tap()
        app.searchFields.firstMatch.typeText("\(name)\n")
        toggle.tap()
        let pin = app.otherElements[name].firstMatch
        waitFor(pin)
        pin.tap()
        waitFor(app.buttons["selected-place"].firstMatch)
        sleep(2)
        takePicture("map-selected")

        // The map keeps its state while the list is open.
        let position = pin.frame
        toggle.tap()
        waitFor(app.cells.element(boundBy: 1))
        toggle.tap()
        waitFor(app.buttons["selected-place"].firstMatch)
        XCTAssertEqual(pin.frame.midX, position.midX, accuracy: 2)
        XCTAssertEqual(pin.frame.midY, position.midY, accuracy: 2)
        takePicture("map-selected-again")
        app.windows.firstMatch.coordinate(withNormalizedOffset: CGVector(dx: 0.1, dy: 0.35)).tap()
        XCTAssert(app.buttons["selected-place"].firstMatch.waitForNonExistence(timeout: 5))
    }

    @MainActor
    func testFilters() {
        open(.map)
        let filters = app.buttons["filters"]
        waitFor(filters)
        app.segmentedControls.buttons.element(boundBy: 1).tap()
        sleep(1)
        filters.tap()
        let filter = app.buttons["filter-option"].firstMatch
        waitFor(filter)
        filter.tap()
        sleep(1)
        XCTAssert(filter.isSelected)
        takePicture("filters")
    }

    @MainActor
    func testEvents() {
        open(.events)
        waitFor(app.cells.element(boundBy: 1))
        takePicture("events")
        app.segmentedControls.buttons.element(boundBy: 1).tap()
        sleep(1)
        takePicture("month")
        let selected = app.buttons.matching(NSPredicate(format: "selected == true AND identifier BEGINSWITH '20'"))
        let today = selected.firstMatch.identifier
        app.buttons["next-month"].tap()
        sleep(1)
        let nextMonth = selected.firstMatch.identifier
        XCTAssert(nextMonth > today && nextMonth.hasSuffix("-01"), nextMonth)
        takePicture("month-next")
        app.buttons[nextMonth].swipeLeft()
        sleep(1)
        XCTAssertGreaterThan(selected.firstMatch.identifier, nextMonth)
        takePicture("month-swiped")
        app.buttons["previous-month"].tap()
        sleep(1)
        let day = nextMonth.dropLast(2) + "15"
        let dayButton = app.buttons[String(day)]
        // On a slow computer, the month still moves.
        XCTAssert(dayButton.wait(for: \.isHittable, toEqual: true, timeout: 10))
        dayButton.tap()
        XCTAssertEqual(selected.firstMatch.identifier, String(day))

        // A swipe below the month shows the next day or the one before.
        showHeading(String(day)).swipeLeft()
        sleep(1)
        let next = String(nextMonth.dropLast(2) + "16")
        XCTAssertEqual(selected.firstMatch.identifier, next)
        XCTAssert(app.staticTexts["heading-\(next)"].isHittable)
        takePicture("month-day-swiped")
        app.swipeUp()
        sleep(1)
        takePicture("month-day-end")
        // An event opens from here too. The days before and after this one are next to the screen.
        let width = app.windows.firstMatch.frame.width
        app.buttons.matching(NSPredicate(format: "identifier BEGINSWITH 'event-'")).allElementsBoundByIndex
            .first { $0.frame.minX >= 0 && $0.frame.maxX <= width && (250...650).contains($0.frame.midY) }!.tap()
        sleep(1)
        XCTAssertFalse(app.segmentedControls.firstMatch.exists)
        app.navigationBars.buttons.firstMatch.tap()
        sleep(1)
        app.swipeDown()
        sleep(1)
        showHeading(next).swipeRight()
        sleep(1)
        XCTAssertEqual(selected.firstMatch.identifier, String(day))

        // Also into another month.
        app.buttons[nextMonth].tap()
        showHeading(nextMonth).swipeRight()
        sleep(1)
        XCTAssertLessThan(selected.firstMatch.identifier, nextMonth)

        app.swipeDown()
        sleep(1)
        open(.events)
        sleep(1)
        XCTAssertEqual(selected.firstMatch.identifier, today)
        app.segmentedControls.buttons.element(boundBy: 0).tap()
        // The first cell is the heading of the day.
        app.cells.element(boundBy: 1).tap()
        sleep(1)
        takePicture("event")
    }

    /// With large text, the heading of the day is behind the bar at the bottom.
    @MainActor
    private func showHeading(_ day: String) -> XCUIElement {
        let heading = app.staticTexts["heading-\(day)"]
        let bar = app.tabBars.firstMatch
        if bar.exists && heading.frame.maxY > bar.frame.minY - 20 {
            let start = app.windows.firstMatch.coordinate(withNormalizedOffset: CGVector(dx: 0.5, dy: 0.6))
            start.press(forDuration: 0.1, thenDragTo: start.withOffset(CGVector(dx: 0, dy: -150)))
            sleep(1)
        }
        return heading
    }

    @MainActor
    func testDaysAboveTheList() {
        open(.events)
        waitFor(app.cells.element(boundBy: 1))
        sleep(1)
        let isDay = "identifier MATCHES '20..-..-..'"
        let selected = app.buttons.matching(NSPredicate(format: "selected == true AND \(isDay)")).firstMatch
        let today = selected.identifier

        // A tap leads to a day further on, and the row moves with it.
        let days = app.buttons.matching(NSPredicate(format: "enabled == true AND \(isDay)"))
        let screen = app.windows.firstMatch.frame
        let day = days.allElementsBoundByIndex.last { screen.contains($0.frame) }!
        let identifier = day.identifier
        day.tap()
        sleep(1)
        takePicture("days-tapped")
        XCTAssertGreaterThan(identifier, today)
        XCTAssertEqual(selected.identifier, identifier)
        XCTAssert(selected.isHittable)
        // The heading of the day is not behind the row.
        let heading = app.staticTexts["heading-\(identifier)"]
        XCTAssertGreaterThanOrEqual(heading.frame.minY, selected.frame.maxY)
        XCTAssertLessThan(heading.frame.minY, selected.frame.maxY + 60)

        // The row follows the list in both directions. A day with many events can need more than one swipe.
        for _ in 0..<3 {
            if selected.identifier != identifier { break }
            app.swipeUp()
            sleep(2)
        }
        let later = selected.identifier
        XCTAssertGreaterThan(later, identifier)
        XCTAssert(selected.isHittable)
        takePicture("days-scrolled")
        for _ in 0..<3 {
            if selected.identifier != later { break }
            app.swipeDown()
            sleep(2)
        }
        XCTAssertLessThan(selected.identifier, later)
        for _ in 0..<10 {
            if selected.identifier == today { break }
            app.swipeDown(velocity: .fast)
        }
        sleep(2)
        XCTAssertEqual(selected.identifier, today)
    }

    @MainActor
    func testMagazine() {
        open(.magazine)
        waitFor(app.buttons["article"].firstMatch)
        sleep(2)
        takePicture("magazine")
        // The bar at the bottom has to change together with the page.
        for (name, appearance) in [("dark", XCUIDevice.Appearance.dark), ("light", .light)] {
            XCUIDevice.shared.appearance = appearance
            sleep(1)
            takePicture("magazine-\(name)")
        }
        // Every article shows its year, also in the current one.
        XCTAssertNotNil(
            app.buttons["article"].firstMatch.label.range(
                of: #"\d{1,2}\D{2,12}\d{4}"#, options: .regularExpression
            ))
        app.buttons["article"].firstMatch.tap()
        sleep(3)
        takePicture("article")
        app.swipeUp()
        app.swipeUp()
        sleep(1)
        takePicture("article-text")

        // The page stays as it was while another section is open.
        let text = app.staticTexts.allElementsBoundByIndex.first { $0.isHittable && $0.label.count > 40 }!
        let (label, position) = (text.label, text.frame.minY)
        open(.more)
        sleep(1)
        open(.magazine)
        let same = app.staticTexts.matching(NSPredicate(format: "label == %@", label)).firstMatch
        waitFor(same)
        XCTAssertEqual(same.frame.minY, position, accuracy: 80)
    }

    @MainActor
    func testMore() {
        open(.more)
        waitFor(app.cells.firstMatch)
        takePicture("more")
        // With large text, the bar at the bottom covers the last row.
        app.swipeUp()
        app.cells.element(boundBy: app.cells.count - 1).tap()
        sleep(6)
        takePicture("about")
        app.swipeUp()
        app.cells.element(boundBy: app.cells.count - 1).tap()
        sleep(1)
        takePicture("licenses")
    }

    @MainActor
    private func openDeveloperOptions() {
        open(.more)
        let options = app.buttons["developer"]
        waitFor(options)
        options.tap()
    }

    @MainActor
    func testLanguage() {
        let names = [
            ("English", "Home", "Developer options", "More"), ("Deutsch", "Start", "Entwickleroptionen", "Mehr"),
        ]
        for (language, home, title, more) in names {
            openDeveloperOptions()
            app.buttons[language].firstMatch.tap()
            XCTAssert(app.navigationBars[title].waitForExistence(timeout: 5))
            takePicture("options-\(home)")
            XCTAssert(app.buttons[home].firstMatch.waitForExistence(timeout: 5))
            // The page below was already open before the change.
            app.navigationBars.buttons.firstMatch.tap()
            XCTAssert(app.navigationBars[more].waitForExistence(timeout: 5))
            takePicture("more-\(home)")
        }
    }

    @MainActor
    func testWorldVeganDay() {
        openDeveloperOptions()
        app.buttons.matching(NSPredicate(format: "label IN {'World Vegan Day', 'Weltvegantag'}")).firstMatch.tap()
        takePicture("options")
        open(.home)
        sleep(7)
        takePicture("world-vegan-day")
    }

    @MainActor
    func testTitleOfTheStartPage() {
        openDeveloperOptions()
        let labels = "{'Logo only, without lettering', 'Nur Logo ohne Schriftzug'}"
        app.buttons.matching(NSPredicate(format: "label IN \(labels)")).firstMatch.tap()
        takePicture("options-title")
        open(.home)
        // VoiceOver gets the name, also if only the logo is there.
        waitFor(app.descendants(matching: .any).matching(NSPredicate(format: "label == 'Berlin-Vegan'")).firstMatch)
        takePicture("home-logo")
    }
}
