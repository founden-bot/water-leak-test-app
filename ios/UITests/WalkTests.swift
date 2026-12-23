import XCTest

/// Taps through the tests the way a homeowner does, and takes the App Store pictures on the way (names 01 to 06, in both languages).
final class WalkTests: XCTestCase {
    private var app: XCUIApplication!

    private func open(_ language: String = "en", demo: Bool = false) {
        continueAfterFailure = false
        app = XCUIApplication()
        app.launchArguments = (demo ? ["-demo"] : []) + ["-AppleLanguages", "(\(language))", "-AppleLocale", language + "_US"]
        app.launch()
    }
    private func keep(_ name: String) {
        usleep(700_000)
        let shot = XCTAttachment(screenshot: XCUIScreen.main.screenshot())
        shot.name = name
        shot.lifetime = .keepAlways
        add(shot)
    }
    private func text(_ words: String, _ seconds: TimeInterval = 12) {
        let exact = app.staticTexts[words], any = app.descendants(matching: .any).matching(NSPredicate(format: "label CONTAINS %@", words)).firstMatch
        XCTAssertTrue(exact.waitForExistence(timeout: 2) || any.waitForExistence(timeout: seconds), "not on the screen: \(words)")
    }
    private func tap(_ words: String) {
        let button = app.buttons.matching(NSPredicate(format: "label == %@ OR label BEGINSWITH %@", words, words + ",")).firstMatch
        XCTAssertTrue(button.waitForExistence(timeout: 12), "no button: \(words)")
        for _ in 0..<6 where !button.isHittable { app.swipeUp() }
        button.tap()
    }
    private func allow(_ words: [String]) {
        let springboard = XCUIApplication(bundleIdentifier: "com.apple.springboard")
        for _ in 0..<10 {
            for w in words where springboard.buttons[w].exists { springboard.buttons[w].tap(); return }
            sleep(1)
        }
    }
    private func type(_ field: String, _ digits: String) {
        let box = app.textFields[field]
        XCTAssertTrue(box.waitForExistence(timeout: 12), "no field: \(field)")
        for _ in 0..<4 where !box.isHittable { app.swipeUp() }
        box.tap()
        box.typeText(digits)
        app.buttons["Done"].firstMatch.tap()
    }

    func test1MeterFromTheFirstTap() {
        open()
        text("Is there a water leak?")
        keep("10-home")
        tap("Start the test")
        text("Turn off everything that uses water")
        keep("11-off")
        tap("Everything is off")
        text("Find your water meter")
        keep("12-meter")
        tap("It is moving")
        tap("Next")
        text("Type the first reading")
        tap("Start the clock")
        text("Type the digits you see")
        app.swipeDown()
        type("First reading", "48210.4")
        keep("13-first")
        tap("Start the clock")
        allow(["Allow"])
        text("Use no water until the clock stops")
        text("You can close the app. It reminds you when it is time.")
        keep("14-running")
        type("Second reading", "48210.2")
        tap("See the result")
        text("This is lower than the first reading, 48210.4")
        // Closed and opened again, the clock is still running.
        app.terminate()
        app.launch()
        text("left")
        tap("Open the running test")
        tap("Stop this test")
        app.alerts.buttons["Yes"].tap()
        text("Turn off everything that uses water")
    }

    func test2ResultAndWhere() {
        open(demo: true)
        text("Time for the second reading")
        tap("Open the running test")
        text("Read the meter again")
        type("Second reading", "48211.6")
        keep("20-second")
        tap("See the result")
        text("Water is leaking")
        text("14.4")
        keep("en-01-leak")
        tap("Use my own price")
        keep("21-price")
        app.alerts.buttons["Cancel"].tap()
        tap("Find where it is")
        text("Shut the main valve where")
        keep("22-where")
        tap("Test with the main valve shut")
        tap("Everything is off")
        tap("Next")
        tap("Cubic feet")
        tap("30 minutes")
        app.swipeDown()
        type("First reading", "731.25")
        tap("Start the clock")
        text("Use no water until the clock stops")
        keep("en-02-clock")
        type("Second reading", "731.25")
        tap("See the result")
        text("The pipe outside holds")
        keep("23-inside")
        app.tabBars.buttons["Results"].tap()
        text("Leak: 14.4 gallons a day")
        keep("en-05-results")
        app.tabBars.buttons["Get it fixed"].tap()
        text("Money off your water bill")
        keep("en-06-fix")
    }

    func test3TheOtherTests() {
        open(demo: true)
        tap("Toilet test")
        text("Take the lid off the tank.")
        keep("30-toilet")
        tap("Start 10 minutes")
        allow(["Allow"])
        text("Don't flush yet")
        keep("31-toilet-running")
        app.navigationBars.buttons.firstMatch.tap()
        tap("Dripping faucet")
        for _ in 0..<8 { app.buttons["Drop"].tap() }
        text("8 drops counted")
        keep("en-03-drip")
        tap("Save the result")
        text("Saved in Results")
        app.navigationBars.buttons.firstMatch.tap()
        tap("Listen for the leak")
        text("Loudest")
        tap("Start listening")
        allow(["Allow", "OK"])
        sleep(3)
        keep("en-04-listen")
        app.navigationBars.buttons.firstMatch.tap()
        app.swipeDown()
        tap("Water coming out right now?")
        text("Shut off the main water valve")
        keep("32-now")
        app.navigationBars.buttons.firstMatch.tap()
        app.buttons["About this app"].tap()
        text("It is not a measuring instrument")
        keep("33-about")
    }

    func test4Spanish() {
        open("es", demo: true)
        text("¿Hay una fuga de agua?")
        keep("40-home")
        tap("Ver la prueba en marcha")
        let box = app.textFields["Segunda lectura"]
        XCTAssertTrue(box.waitForExistence(timeout: 12))
        box.tap()
        box.typeText("48211.6")
        app.buttons["Listo"].firstMatch.tap()
        tap("Ver el resultado")
        text("Hay una fuga de agua")
        keep("es-01-leak")
        tap("Repetir la prueba")
        tap("Todo está cerrado")
        keep("41-meter")
        tap("Siguiente")
        type2("Primera lectura", "48211.6")
        tap("Iniciar el reloj")
        text("No uses agua hasta que pare el reloj")
        keep("es-02-clock")
        app.navigationBars.buttons.firstMatch.tap()
        tap("Llave que gotea")
        for _ in 0..<8 { app.buttons["Gota"].tap() }
        keep("es-03-drip")
        app.navigationBars.buttons.firstMatch.tap()
        tap("Escuchar la fuga")
        text("El más fuerte")
        keep("es-04-listen")
        app.tabBars.buttons["Resultados"].tap()
        keep("es-05-results")
        app.tabBars.buttons["Reparar"].tap()
        text("Ayuda con la reparación")
        keep("es-06-fix")
    }
    private func type2(_ field: String, _ digits: String) {
        let box = app.textFields[field]
        XCTAssertTrue(box.waitForExistence(timeout: 12))
        box.tap()
        box.typeText(digits)
        app.buttons["Listo"].firstMatch.tap()
    }

    func test5LargestLetters() {
        app = XCUIApplication()
        app.launchArguments = ["-demo", "-UIPreferredContentSizeCategoryName", "UICTContentSizeCategoryAccessibilityL"]
        app.launch()
        text("Is there a water leak?")
        keep("50-large-home")
        app.tabBars.buttons["Results"].tap()
        keep("51-large-results")
    }
}
