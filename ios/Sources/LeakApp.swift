import SwiftUI

@main
struct LeakApp: App {
    @StateObject private var model = AppModel()
    var body: some Scene {
        WindowGroup { RootView().environmentObject(model).tint(Brand.blue) }
    }
}

struct RootView: View {
    @EnvironmentObject private var model: AppModel
    @Environment(\.scenePhase) private var phase

    var body: some View {
        TabView(selection: Binding(get: { model.tab }, set: { model.go($0) })) {
            NavigationStack(path: $model.path) {
                CheckTab()
                    .navigationDestination(for: Page.self) { page in
                        switch page {
                        case .meter: MeterPage()
                        case .place: WherePage()
                        case .toilet: ToiletPage()
                        case .drip: DripPage()
                        case .listen: ListenPage()
                        case .now: NowPage()
                        case .about: AboutPage()
                        }
                    }
            }
            .tabItem { Label(L("tab_check"), systemImage: "drop.fill") }.tag(AppTab.check)
            NavigationStack { ResultsTab() }
                .tabItem { Label(L("tab_results"), systemImage: "list.bullet.rectangle") }.tag(AppTab.results)
            NavigationStack { FixTab() }
                .tabItem { Label(L("tab_fix"), systemImage: "wrench.and.screwdriver.fill") }.tag(AppTab.fix)
        }
        .onChange(of: phase) { if $0 == .active { model.askSettings() } }
    }
}

/// The words of one line, in the language of the phone (words/words.py).
func L(_ key: String, _ arguments: String...) -> String {
    let words = NSLocalizedString(key, comment: "")
    return arguments.isEmpty ? words : String(format: words, arguments: arguments.map { $0 as NSString })
}

/// The pages of our site the app opens: in Spanish where the site has that page in Spanish.
enum Links: String {
    case plumber = "/plumbing", bill = "/water-bill-leak-adjustment", street = "/sewer-water-line-responsibility"
    case cost = "/cost/slab-leak", insurance = "/insurance", privacy = "/legal/privacy"
    var spanish: String? { self == .plumber ? "/es/plomero-emergencia" : self == .insurance ? "/es/seguro-dano-por-agua" : nil }
}

enum Brand {
    /// The brand blue (#0A78C2): buttons, the selected tab and the clocks. Every word stays in the system's own ink.
    static let blue = Color(red: 0x0A / 255, green: 0x78 / 255, blue: 0xC2 / 255)
    static let email = "hello@waterdamagerepair.now"
    static var spanish: Bool { Bundle.main.preferredLocalizations.first?.hasPrefix("es") ?? false }
    static var version: String { Bundle.main.object(forInfoDictionaryKey: "CFBundleShortVersionString") as? String ?? "1" }

    /// A page of waterdamagerepair.now, marked as opened from this app.
    static func page(_ link: Links, _ place: String) -> URL {
        var parts = URLComponents(string: "https://waterdamagerepair.now" + ((spanish ? link.spanish : nil) ?? link.rawValue))!
        parts.queryItems = [("utm_source", "ios_leak_app"), ("utm_medium", "app"), ("utm_campaign", place)].map { URLQueryItem(name: $0, value: $1) }
        return parts.url!
    }
}

/// Launch arguments for the App Store pictures and the robot: -demo.
enum Launch { static let demo = ProcessInfo.processInfo.arguments.contains("-demo") }

/// 45 min, 2 h, 2 h 14 min.
func span(_ minutes: Double) -> String {
    let m = max(1, Int(minutes.rounded()))
    if m < 60 { return L("u_min", "\(m)") }
    return m % 60 == 0 ? L("u_hour", "\(m / 60)") : L("u_hour_min", "\(m / 60)", "\(m % 60)")
}

func clock(_ left: TimeInterval) -> String {
    let s = Int(max(0, left).rounded(.up))
    return s >= 3600 ? String(format: "%d:%02d:%02d", s / 3600, s / 60 % 60, s % 60) : String(format: "%d:%02d", s / 60, s % 60)
}

// MARK: The look

struct Screen<Content: View>: View {
    @ViewBuilder let content: Content
    var body: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: 16) { content }
                .frame(maxWidth: 600, alignment: .leading)
                .padding(.horizontal, 16).padding(.top, 8).padding(.bottom, 28)
                .frame(maxWidth: .infinity)
        }
        .background(Color(.systemGroupedBackground))
        .scrollDismissesKeyboard(.interactively)
    }
}

struct Panel<Content: View>: View {
    var gap: CGFloat = 12
    @ViewBuilder let content: Content
    var body: some View {
        VStack(alignment: .leading, spacing: gap) { content }
            .padding(18).frame(maxWidth: .infinity, alignment: .leading)
            .background(Color(.secondarySystemGroupedBackground), in: RoundedRectangle(cornerRadius: 20, style: .continuous))
    }
}

/// Rows in one panel.
struct Rows<Content: View>: View {
    @ViewBuilder let content: Content
    var body: some View {
        VStack(spacing: 0) { content }
            .background(Color(.secondarySystemGroupedBackground), in: RoundedRectangle(cornerRadius: 20, style: .continuous))
            .clipShape(RoundedRectangle(cornerRadius: 20, style: .continuous))
    }
}

struct Glyph: View {
    let icon: String
    var body: some View {
        Image(systemName: icon).font(.system(size: 17)).foregroundStyle(.primary)
            .frame(width: 38, height: 38).background(Color(.tertiarySystemFill), in: Circle()).accessibilityHidden(true)
    }
}

struct Line: View {
    let icon: String
    let name: String
    var text: String?
    var away = false
    var first = false
    var onTap: (() -> Void)?

    var body: some View {
        VStack(spacing: 0) {
            if !first { Divider().padding(.leading, 68) }
            if let onTap { Button(action: onTap) { row }.buttonStyle(.plain) } else { row.accessibilityElement(children: .combine) }
        }
    }
    private var row: some View {
        HStack(spacing: 14) {
            Glyph(icon: icon)
            VStack(alignment: .leading, spacing: 2) {
                Text(name).font(.body.weight(.medium)).foregroundStyle(.primary)
                if let text { Text(text).font(.subheadline).foregroundStyle(.secondary) }
            }
            .multilineTextAlignment(.leading)
            Spacer(minLength: 0)
            if onTap != nil { Image(systemName: away ? "arrow.up.right" : "chevron.right").font(.footnote.weight(.semibold)).foregroundStyle(.tertiary) }
        }
        .padding(.horizontal, 16).padding(.vertical, 13).contentShape(Rectangle())
    }
}

struct Title: View {
    let text: String
    init(_ text: String) { self.text = text }
    var body: some View { Text(text).font(.title.weight(.semibold)).fixedSize(horizontal: false, vertical: true).accessibilityAddTraits(.isHeader) }
}

struct Words: View {
    let text: String
    var strong = false
    init(_ text: String, strong: Bool = false) { self.text = text; self.strong = strong }
    var body: some View { Text(text).font(.body).foregroundStyle(strong ? .primary : .secondary).fixedSize(horizontal: false, vertical: true) }
}

struct Small: View {
    let text: String
    init(_ text: String) { self.text = text }
    var body: some View { Text(text).font(.footnote).foregroundStyle(.secondary).fixedSize(horizontal: false, vertical: true) }
}

struct Main: View {
    let text: String
    let onTap: () -> Void
    init(_ text: String, _ onTap: @escaping () -> Void) { self.text = text; self.onTap = onTap }
    var body: some View {
        Button(action: onTap) { Text(text).font(.body.weight(.semibold)).frame(maxWidth: .infinity, minHeight: 34) }
            .buttonStyle(.borderedProminent).buttonBorderShape(.roundedRectangle(radius: 14)).controlSize(.large)
    }
}

struct Second: View {
    let text: String
    let onTap: () -> Void
    init(_ text: String, _ onTap: @escaping () -> Void) { self.text = text; self.onTap = onTap }
    var body: some View {
        Button(action: onTap) { Text(text).font(.body).frame(maxWidth: .infinity, minHeight: 30) }
            .buttonStyle(.bordered).buttonBorderShape(.roundedRectangle(radius: 14)).controlSize(.large)
    }
}

struct Quiet: View {
    let text: String
    let onTap: () -> Void
    init(_ text: String, _ onTap: @escaping () -> Void) { self.text = text; self.onTap = onTap }
    var body: some View { Button(text, action: onTap).font(.subheadline).frame(maxWidth: .infinity, minHeight: 44) }
}

struct Choice: View {
    let text: String
    let on: Bool
    let onTap: () -> Void
    var body: some View {
        Button(action: onTap) {
            HStack(spacing: 12) {
                Image(systemName: on ? "largecircle.fill.circle" : "circle").font(.title3).foregroundStyle(on ? Brand.blue : Color(.tertiaryLabel))
                Text(text).font(.body).foregroundStyle(.primary).multilineTextAlignment(.leading)
                Spacer(minLength: 0)
            }
            .frame(minHeight: 44).contentShape(Rectangle())
        }
        .buttonStyle(.plain).accessibilityAddTraits(on ? .isSelected : [])
    }
}

struct Digits: View {
    let label: String
    @Binding var value: String
    let wrong: String?
    @FocusState private var typing: Bool
    var body: some View {
        VStack(alignment: .leading, spacing: 8) {
            Text(label).font(.subheadline).foregroundStyle(.secondary)
            TextField("12345.67", text: $value)
                .font(.title2.monospacedDigit()).keyboardType(.decimalPad).focused($typing).accessibilityLabel(label)
                .padding(12).background(Color(.tertiarySystemFill), in: RoundedRectangle(cornerRadius: 12, style: .continuous))
                .toolbar { if typing { ToolbarItemGroup(placement: .keyboard) { Spacer(); Button(L("done")) { typing = false } } } }
            if let wrong { Text(wrong).font(.footnote).foregroundStyle(.red).fixedSize(horizontal: false, vertical: true) }
        }
        .onChange(of: value) { new in value = String(new.filter { $0.isNumber || $0 == "." || $0 == "," }.prefix(16)) }
    }
}

struct Figure: View {
    let number: String
    let unit: String
    var large = false
    var body: some View {
        VStack(alignment: .leading, spacing: 0) {
            Text(number).font(large ? .system(size: 48, weight: .semibold) : .title2.weight(.semibold))
            Text(unit).font(.footnote).foregroundStyle(.secondary)
        }
        .frame(maxWidth: .infinity, alignment: .leading).accessibilityElement(children: .combine)
    }
}

/// The time that is left, in a ring that fills.
struct Ring: View {
    let left: TimeInterval
    let whole: TimeInterval
    var body: some View {
        ZStack {
            Circle().stroke(Color(.tertiarySystemFill), lineWidth: 12)
            Circle().trim(from: 0, to: min(1, max(0, 1 - left / whole))).stroke(Brand.blue, style: StrokeStyle(lineWidth: 12, lineCap: .round)).rotationEffect(.degrees(-90))
            Text(clock(left)).font(.system(size: 40, weight: .semibold).monospacedDigit())
        }
        .frame(width: 200, height: 200).padding(6).frame(maxWidth: .infinity)
    }
}

/// Draws its content again every second.
struct Ticking<Content: View>: View {
    @ViewBuilder let content: (Date) -> Content
    var body: some View { TimelineView(.periodic(from: .now, by: 1)) { content($0.date) } }
}
