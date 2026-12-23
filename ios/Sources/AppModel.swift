import SwiftUI
import UserNotifications

enum AppTab: Hashable { case check, results, fix }
enum Page: Hashable { case meter, place, toilet, drip, listen, now, about }

/// What the app shows and remembers. Everything it keeps is in this phone's own settings of the app.
@MainActor
final class AppModel: NSObject, ObservableObject, UNUserNotificationCenterDelegate {
    private struct Kept: Codable {
        var test: MeterTest?
        var toiletEnds: Date?
        var price = Water.price
        var entries: [Entry] = []
    }
    @Published private var kept = Kept() { didSet { save() } }
    @Published var tab = AppTab.check
    @Published var path: [Page] = []
    @Published var result: MeterResult?
    /// The next meter test is made with the house's main valve shut.
    @Published var mainShut = false
    /// The drops tapped and the spots listened to: working notes, gone when the app is closed.
    @Published var taps: [TimeInterval] = []
    @Published var spots: [Double] = []
    @Published var remindersAllowed = true

    var test: MeterTest? { kept.test }
    var toiletEnds: Date? { kept.toiletEnds }
    var entries: [Entry] { kept.entries }
    /// The leak the last test with the main valve open found, in gallons a day.
    var openLeak: Double? { kept.entries.first { $0.kind == .meter && !$0.mainShut }.flatMap { $0.leaks ? $0.perDay : nil } }
    var price: Double { get { kept.price } set { kept.price = newValue } }

    override init() {
        super.init()
        if let data = UserDefaults.standard.data(forKey: "kept"), let read = try? JSONDecoder().decode(Kept.self, from: data) { kept = read }
        if Launch.demo { demo() }
        UNUserNotificationCenter.current().delegate = self
        askSettings()
    }

    func go(_ to: AppTab) { path = []; tab = to }
    func open(_ page: Page) { if path.last != page { path.append(page) } }

    func openMeter(shut: Bool) {
        if test == nil { mainShut = shut; result = nil }
        tab = .check
        path = path.filter { $0 != .meter } + [.meter]
    }

    func startMeter(_ unit: MeterUnit, _ first: Reading, minutes: Int) {
        let made = MeterTest(unit: unit, first: first.text, started: Date(), minutes: minutes, mainShut: mainShut)
        kept.test = made
        result = nil
        remind("meter", at: made.ends, title: L("note_meter_title"), body: L("note_meter_body"))
    }

    func stopMeter() {
        kept.test = nil
        forgetReminder("meter")
    }

    func finishMeter(_ second: Reading) {
        guard let test, let made = MeterResult(test, second, at: Date()) else { return }
        stopMeter()
        result = made
        keep(Entry(at: Date(), kind: .meter, leaks: made.leaks, perDay: made.perDay, minutes: made.minutes, mainShut: test.mainShut, first: test.first, second: second.text, unit: test.unit))
    }

    func startToilet() {
        let ends = Date().addingTimeInterval(600)
        kept.toiletEnds = ends
        remind("toilet", at: ends, title: L("note_toilet_title"), body: L("note_toilet_body"))
    }
    func stopToilet() {
        kept.toiletEnds = nil
        forgetReminder("toilet")
    }
    func finishToilet(leaks: Bool) {
        stopToilet()
        keep(Entry(at: Date(), kind: .toilet, leaks: leaks))
    }
    func keepDrip(_ perMinute: Double) {
        keep(Entry(at: Date(), kind: .drip, leaks: true, perDay: Water.gallonsPerDay(perMinute), dropsPerMinute: perMinute))
    }
    func forget() { kept.entries = [] }

    private func keep(_ entry: Entry) { kept.entries = Array(([entry] + kept.entries).prefix(100)) }
    private func save() { if let data = try? JSONEncoder().encode(kept) { UserDefaults.standard.set(data, forKey: "kept") } }

    // The reminders: asked for when a clock starts, never before.
    func askSettings() {
        UNUserNotificationCenter.current().getNotificationSettings { s in
            Task { @MainActor in self.remindersAllowed = s.authorizationStatus != .denied }
        }
    }
    private func remind(_ id: String, at: Date, title: String, body: String) {
        let center = UNUserNotificationCenter.current()
        let words = UNMutableNotificationContent()
        words.title = title
        words.body = body
        words.sound = .default
        let wait = max(1, at.timeIntervalSinceNow)
        center.requestAuthorization(options: [.alert, .sound]) { yes, _ in
            if yes { center.add(UNNotificationRequest(identifier: id, content: words, trigger: UNTimeIntervalNotificationTrigger(timeInterval: wait, repeats: false))) }
            Task { @MainActor in self.remindersAllowed = yes }
        }
    }
    private func forgetReminder(_ id: String) {
        UNUserNotificationCenter.current().removePendingNotificationRequests(withIdentifiers: [id])
        UNUserNotificationCenter.current().removeDeliveredNotifications(withIdentifiers: [id])
    }

    /// A reminder opens its own test; while the app is open its own clock already says that the time is up.
    nonisolated func userNotificationCenter(_ center: UNUserNotificationCenter, didReceive response: UNNotificationResponse, withCompletionHandler done: @escaping () -> Void) {
        let id = response.notification.request.identifier
        Task { @MainActor in
            if id == "meter" { self.openMeter(shut: false) } else { self.tab = .check; self.path = [.toilet] }
            done()
        }
    }
    nonisolated func userNotificationCenter(_ center: UNUserNotificationCenter, willPresent notification: UNNotification, withCompletionHandler done: @escaping (UNNotificationPresentationOptions) -> Void) { done([]) }

    /// For the App Store pictures and the robot: a test that began two hours ago and results of the days before.
    private func demo() {
        let now = Date(), day = 86_400.0
        kept = Kept(test: MeterTest(unit: .gallons, first: "48210.4", started: now.addingTimeInterval(-7200), minutes: 120, mainShut: false))
        keep(Entry(at: now.addingTimeInterval(-2 * day), kind: .drip, leaks: true, perDay: Water.gallonsPerDay(42), dropsPerMinute: 42))
        keep(Entry(at: now.addingTimeInterval(-day - 5400), kind: .toilet, leaks: false))
        keep(Entry(at: now.addingTimeInterval(-day), kind: .toilet, leaks: true))
        spots = [31, 46, 78, 52]
    }
}
