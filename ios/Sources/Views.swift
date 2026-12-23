import SwiftUI

struct CheckTab: View {
    @EnvironmentObject private var model: AppModel

    var body: some View {
        Screen {
            Title(L("home_title"))
            Words(L("home_lede"))
            Panel(gap: 14) {
                HStack(spacing: 14) {
                    Glyph(icon: "gauge.with.dots.needle.33percent")
                    VStack(alignment: .leading, spacing: 2) {
                        Text(L("meter_name")).font(.title3.weight(.semibold))
                        Ticking { now in Words(state(now)) }
                    }
                }
                Main(L(model.test == nil ? "meter_start" : "meter_open")) { model.openMeter(shut: false) }
            }
            Rows { Line(icon: "exclamationmark.triangle.fill", name: L("now_name"), text: L("now_body"), first: true) { model.open(.now) } }
            Text(L("more_ways")).font(.title3.weight(.semibold)).accessibilityAddTraits(.isHeader)
            Rows {
                Line(icon: "house", name: L("where_name"), text: L("where_body"), first: true) { model.open(.place) }
                Ticking { now in Line(icon: "toilet", name: L("toilet_name"), text: toilet(now)) { model.open(.toilet) } }
                Line(icon: "drop", name: L("drip_name"), text: L("drip_body")) { model.open(.drip) }
                Line(icon: "ear", name: L("listen_name"), text: L("listen_body")) { model.open(.listen) }
            }
        }
        .navigationTitle(L("app_name")).navigationBarTitleDisplayMode(.inline)
        .toolbar { ToolbarItem(placement: .navigationBarTrailing) { Button { model.open(.about) } label: { Image(systemName: "info.circle") }.accessibilityLabel(L("about")) } }
    }

    private func left(_ ends: Date, _ now: Date) -> String? {
        let s = ends.timeIntervalSince(now)
        return s > 0 ? L("meter_left", span((s / 60).rounded(.up))) : nil
    }
    private func state(_ now: Date) -> String { model.test.map { left($0.ends, now) ?? L("meter_due") } ?? L("meter_body") }
    private func toilet(_ now: Date) -> String { model.toiletEnds.map { left($0, now) ?? L("t_look") } ?? L("toilet_body") }
}

struct WherePage: View {
    @EnvironmentObject private var model: AppModel
    var body: some View {
        Screen {
            Words(L("w_body"), strong: true)
            Panel {
                Words(L("w_moves"), strong: true)
                Divider()
                Words(L("w_still"), strong: true)
                Divider()
                Words(L("w_indoor"))
            }
            Main(L("w_button")) { model.openMeter(shut: true) }
            Text(L("w_inside")).font(.title3.weight(.semibold)).accessibilityAddTraits(.isHeader)
            Rows {
                Line(icon: "toilet", name: L("w_i1"), text: L("w_i1b"), first: true) { model.open(.toilet) }
                Line(icon: "drop", name: L("w_i2"), text: L("w_i2b")) { model.open(.drip) }
                Line(icon: "flame", name: L("w_i3"), text: L("w_i3b"))
                Line(icon: "square.3.layers.3d.down.right", name: L("w_i4"), text: L("w_i4b")) { model.open(.listen) }
            }
            Second(L("r_fix")) { model.go(.fix) }
        }
        .navigationTitle(L("w_title")).navigationBarTitleDisplayMode(.inline)
    }
}

struct Steps: View {
    let steps: [String]
    var body: some View {
        Panel(gap: 16) {
            ForEach(Array(steps.enumerated()), id: \.offset) { i, step in
                HStack(alignment: .top, spacing: 14) {
                    Text("\(i + 1)").font(.footnote.weight(.semibold)).frame(width: 28, height: 28).background(Color(.tertiarySystemFill), in: Circle())
                    Words(L(step), strong: true).padding(.top, 3)
                }
                .accessibilityElement(children: .combine)
            }
        }
    }
}

struct ToiletPage: View {
    @EnvironmentObject private var model: AppModel
    @State private var answer = 0

    var body: some View {
        Screen {
            if answer != 0 {
                Title(L(answer == 1 ? "t_yes" : "t_no"))
                Words(L(answer == 1 ? "t_yes_body" : "t_no_body"))
                if answer == 1 { Main(L("r_fix")) { model.go(.fix) } }
                Second(L("t_again")) { answer = 0 }
            } else if let ends = model.toiletEnds {
                Ticking { now in
                    let left = ends.timeIntervalSince(now)
                    VStack(alignment: .leading, spacing: 16) {
                        Title(L(left > 0 ? "t_wait" : "t_look"))
                        if left > 0 {
                            Panel { Ring(left: left, whole: 600) }
                            Quiet(L("run_stop")) { model.stopToilet() }
                        } else {
                            Main(L("yes")) { model.finishToilet(leaks: true); answer = 1 }
                            Second(L("no")) { model.finishToilet(leaks: false); answer = 2 }
                        }
                    }
                }
            } else {
                Words(L("toilet_body"))
                Steps(steps: ["t_1", "t_2", "t_3"])
                Main(L("t_start")) { model.startToilet() }
                Small(L("t_epa"))
            }
        }
        .navigationTitle(L("toilet_name")).navigationBarTitleDisplayMode(.inline)
    }
}

struct DripPage: View {
    @EnvironmentObject private var model: AppModel
    @State private var saved = false

    var body: some View {
        Screen {
            Words(L("d_lede"))
            Button { model.taps.append(ProcessInfo.processInfo.systemUptime); saved = false } label: {
                Text(L("d_tap")).font(.title.weight(.semibold)).foregroundStyle(.white).frame(width: 156, height: 156).background(Brand.blue, in: Circle())
            }
            .frame(maxWidth: .infinity)
            Words(L("d_count", "\(model.taps.count)")).frame(maxWidth: .infinity)
            if let rate = Water.dropsPerMinute(model.taps) {
                let day = Water.gallonsPerDay(rate)
                Panel {
                    Figure(number: Say.amount(day), unit: L("d_day"), large: true)
                    Divider()
                    HStack(alignment: .top, spacing: 16) {
                        Figure(number: Say.amount(rate), unit: L("d_minute"))
                        Figure(number: Say.amount(day * 365), unit: L("d_year"))
                    }
                    Small(L("d_basis"))
                }
                if saved { Second(L("d_saved")) { model.go(.results) } } else { Main(L("d_save")) { model.keepDrip(rate); saved = true } }
                Quiet(L("d_reset")) { model.taps = []; saved = false }
            }
        }
        .navigationTitle(L("drip_name")).navigationBarTitleDisplayMode(.inline)
    }
}

struct ListenPage: View {
    @EnvironmentObject private var model: AppModel
    @StateObject private var ears = Ears()
    @State private var holding = false

    var body: some View {
        Screen {
            Words(L("l_lede"))
            if ears.denied { Panel { Words(L("l_denied"), strong: true) } }
            if ears.on {
                Panel {
                    Words(L(holding ? "l_hold" : "l_level"), strong: true)
                    Bar(level: ears.level, color: Brand.blue, height: 22)
                    Main(L("l_save")) { holding = true }.disabled(holding)
                    Quiet(L("l_stop")) { ears.stop() }
                }
            } else {
                Main(L("l_start")) { ears.start() }
            }
            if model.spots.isEmpty { Small(L("l_how")) } else {
                // A spot is called the loudest only when it stands out from the next one, not when all are as quiet.
                let top = ([0, 0] + model.spots).sorted().suffix(2), most = top.last ?? 0, next = top.first ?? 0
                Panel(gap: 14) {
                    ForEach(Array(model.spots.enumerated()), id: \.offset) { i, spot in
                        let loudest = model.spots.count > 1 && spot == most && most - next >= 5
                        VStack(spacing: 6) {
                            HStack { Words(L("l_spot", "\(i + 1)"), strong: true); Spacer(); Words(loudest ? L("l_loudest") : "\(Int(spot.rounded()))") }
                            Bar(level: spot, color: loudest ? Brand.blue : Color(.systemGray2), height: 10)
                        }
                        .accessibilityElement(children: .combine)
                    }
                }
                Quiet(L("l_clear")) { model.spots = [] }
            }
            Small(L("l_limit"))
        }
        .navigationTitle(L("listen_name")).navigationBarTitleDisplayMode(.inline)
        .onDisappear { ears.stop() }
        .onChange(of: ears.on) { UIApplication.shared.isIdleTimerDisabled = $0; if !$0 { holding = false } }
        .task(id: holding) {
            // A spot is the average of three seconds, so one knock does not decide it.
            guard holding else { return }
            var sum = 0.0
            for _ in 0..<30 {
                try? await Task.sleep(nanoseconds: 100_000_000)
                if Task.isCancelled { return }
                sum += ears.level
            }
            model.spots.append(sum / 30)
            holding = false
        }
    }
}

private struct Bar: View {
    let level: Double
    let color: Color
    let height: CGFloat
    var body: some View {
        GeometryReader { g in
            Capsule().fill(Color(.tertiarySystemFill))
            Capsule().fill(color).frame(width: max(height, g.size.width * min(1, level / 100))).animation(.easeOut(duration: 0.15), value: level)
        }
        .frame(height: height).accessibilityHidden(true)
    }
}

struct NowPage: View {
    @Environment(\.openURL) private var openURL
    var body: some View {
        Screen {
            Steps(steps: (1...6).map { "n_\($0)" })
            Words(L("n_danger"), strong: true)
            Main(L("n_help")) { openURL(Brand.page(.plumber, "water-now")) }
        }
        .navigationTitle(L("now_name")).navigationBarTitleDisplayMode(.inline)
    }
}

struct FixTab: View {
    @Environment(\.openURL) private var openURL
    var body: some View {
        Screen {
            Words(L("f_lede"))
            Rows {
                away("wrench.adjustable", .plumber, "f_plumber", first: true)
                away("dollarsign.circle", .bill, "f_bill")
                away("road.lanes", .street, "f_street")
                away("square.3.layers.3d.down.right", .cost, "f_cost")
                away("umbrella", .insurance, "f_insurance")
            }
        }
        .navigationTitle(L("tab_fix"))
    }
    private func away(_ icon: String, _ link: Links, _ name: String, first: Bool = false) -> some View {
        let english = link.spanish == nil && Brand.spanish ? " · " + L("f_english") : ""
        return Line(icon: icon, name: L(name), text: L(name + "_b") + english, away: true, first: first) { openURL(Brand.page(link, "fix-\(link)")) }
    }
}

struct ResultsTab: View {
    @EnvironmentObject private var model: AppModel
    @State private var deleting = false

    var body: some View {
        Screen {
            if model.entries.isEmpty {
                Panel {
                    Text(L("h_empty_title")).font(.headline)
                    Words(L("h_empty"))
                }
                if model.test == nil { Main(L("meter_start")) { model.go(.check); model.openMeter(shut: false) } }
            } else {
                Rows {
                    ForEach(Array(model.entries.enumerated()), id: \.element.id) { i, e in
                        let words = say(e)
                        Line(icon: e.leaks ? "drop.fill" : "checkmark.circle.fill", name: words.0, text: words.1, first: i == 0)
                    }
                }
                ShareLink(item: shared, subject: Text(L("share_title"))) { Text(L("h_share")).font(.body.weight(.semibold)).frame(maxWidth: .infinity, minHeight: 34) }
                    .buttonStyle(.borderedProminent).buttonBorderShape(.roundedRectangle(radius: 14)).controlSize(.large)
                Quiet(L("h_delete")) { deleting = true }
            }
        }
        .navigationTitle(L("tab_results"))
        .alert(L("h_delete_ask"), isPresented: $deleting) {
            Button(L("yes"), role: .destructive) { model.forget() }
            Button(L("no"), role: .cancel) {}
        }
    }

    private var shared: String {
        ([L("share_title")] + model.entries.map { let w = say($0); return w.0 + "\n" + w.1 } + [L("share_foot")]).joined(separator: "\n\n")
    }

    private func say(_ e: Entry) -> (String, String) {
        let f = DateFormatter()
        f.locale = Locale(identifier: Brand.spanish ? "es_US" : "en_US")
        f.dateStyle = .medium
        f.timeStyle = .short
        let day = f.string(from: e.at)
        switch e.kind {
        case .meter:
            return (e.leaks ? L("h_meter_leak", Say.amount(e.perDay)) : L("h_meter_none", span(e.minutes)),
                    [L(e.mainShut ? "h_shut" : "meter_name"), L("share_readings", e.first, e.second, unitName(e.unit).lowercased(), span(e.minutes)), day].joined(separator: "\n"))
        case .toilet: return (L(e.leaks ? "h_toilet_leak" : "h_toilet_none"), L("toilet_name") + "\n" + day)
        case .drip: return (L("h_drip", Say.amount(e.dropsPerMinute), Say.amount(e.perDay)), L("drip_name") + "\n" + day)
        }
    }
}

struct AboutPage: View {
    @Environment(\.openURL) private var openURL
    var body: some View {
        Screen {
            ForEach(1..<5) { Words(L("a_\($0)"), strong: true) }
            Rows {
                Line(icon: "envelope", name: L("a_write"), text: Brand.email, away: true, first: true) { openURL(URL(string: "mailto:\(Brand.email)?subject=Leak%20Detector%20\(Brand.version)")!) }
                Line(icon: "lock", name: L("a_privacy"), away: true) { openURL(Brand.page(.privacy, "about")) }
            }
            Small(L("app_name") + " " + Brand.version)
        }
        .navigationTitle(L("about")).navigationBarTitleDisplayMode(.inline)
    }
}
