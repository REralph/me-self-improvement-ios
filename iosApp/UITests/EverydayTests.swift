import XCTest

/// Uses the app as a person would, on a simulated iPhone: what is written down must still be there after the app is closed and opened again.
final class EverydayTests: XCTestCase {
    private let app = XCUIApplication()

    override func setUp() {
        continueAfterFailure = false
        app.launch()
    }

    func testADreamIsKept() {
        press("Dreams")
        press("Add Dream")
        write("lighthouse", in: "Dream title")
        write("quiet stairs", in: "Dream description")
        keep("dream-1-writing")
        press("Save Dream")
        see("ighthouse")
        keep("dream-2-saved")
        reopen()
        press("Dreams")
        see("ighthouse")
        see("uiet stairs")
    }

    func testAnEventIsKept() {
        addToDo("Event", called: "lamp", in: "Event name")
        reopen()
        see("amp")
    }

    func testATaskThatComesBackIsKept() {
        addToDo("Task", called: "plants", in: "Task name")
        reopen()
        see("lants")
    }

    private func addToDo(_ kind: String, called name: String, in field: String) {
        press("✎＋")
        press("Add a task or event")
        press(kind)
        write(name, in: field)
        keep("\(kind)-1-writing")
        press("Save")
        XCTAssert(find("Save").waitForNonExistence(timeout: 10), "the page is still open")
        see(String(name.dropFirst()))
        keep("\(kind)-2-saved")
    }

    func testATickedVitaminStaysTicked() {
        press("Supplements")
        see("0 of")
        press("Vitamin K2")
        see("1 of")
        keep("vitamin-ticked")
        reopen()
        see("1 of")
    }

    /// The iPhone gives a moment to an app that is closed by hand; then it starts from nothing.
    private func reopen() {
        XCUIDevice.shared.press(.home)
        sleep(2)
        app.terminate()
        app.launch()
    }

    private func find(_ words: String) -> XCUIElement {
        let exact = app.descendants(matching: .any).matching(NSPredicate(format: "label == %@", words)).firstMatch
        return exact.exists ? exact : app.descendants(matching: .any).matching(NSPredicate(format: "label CONTAINS %@", words)).firstMatch
    }

    /// Waits for it, and looks further down and up the page when it isn't there.
    private func see(_ words: String) {
        for look in 0..<26 {
            if find(words).exists { return }
            allowIfAsked()
            if look >= 6 { drag(up: look < 16) }
            sleep(1)
        }
        keep("missing")
        XCTFail("\"\(words)\" is not on the screen\n\(app.debugDescription)")
    }

    private func press(_ words: String) {
        see(words)
        for _ in 0..<8 where !find(words).isHittable {
            drag(up: find(words).frame.midY > app.frame.midY / 2)
            sleep(1)
        }
        let thing = find(words)
        if thing.isHittable { thing.tap() } else { thing.coordinate(withNormalizedOffset: CGVector(dx: 0.5, dy: 0.5)).tap() }
        sleep(1)
    }

    /// Moves the page with a finger on its middle. XCTest's own swipe up starts so low that it lands on the keyboard.
    private func drag(up: Bool) {
        let middle = app.coordinate(withNormalizedOffset: CGVector(dx: 0.5, dy: 0.48))
        let high = app.coordinate(withNormalizedOffset: CGVector(dx: 0.5, dy: 0.2))
        up ? middle.press(forDuration: 0.05, thenDragTo: high) : high.press(forDuration: 0.05, thenDragTo: middle)
    }

    /// Presses the keys of the iPhone's own keyboard. It starts a sentence with a capital by itself.
    private func write(_ words: String, in field: String) {
        press(field)
        if !app.keyboards.firstMatch.waitForExistence(timeout: 15) {
            keep("no-keyboard")
            XCTFail("no keyboard\n\(app.debugDescription)")
        }
        // The first time, the keyboard explains that words can be written by sliding over it.
        if app.buttons["Continue"].waitForExistence(timeout: 2) { app.buttons["Continue"].tap() }
        for letter in words {
            let key = letter == " " ? app.keyboards.keys["space"] : app.keyboards.keys[String(letter)]
            (key.exists ? key : app.keyboards.keys[String(letter).uppercased()]).tap()
        }
    }

    /// iOS asks once whether the app may send reminders.
    private func allowIfAsked() {
        let allow = XCUIApplication(bundleIdentifier: "com.apple.springboard").buttons["Allow"]
        if allow.exists { allow.tap() }
    }

    private func keep(_ name: String) {
        let picture = XCTAttachment(screenshot: XCUIScreen.main.screenshot())
        picture.name = name
        picture.lifetime = .keepAlways
        add(picture)
    }
}
