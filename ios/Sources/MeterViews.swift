import SwiftUI

struct MeterPage: View {
    @EnvironmentObject private var model: AppModel
    var body: some View {
        Group {
            if let result = model.result { ResultView(result: result) }
            else if let test = model.test { RunningView(test: test) }
            else { SetupView() }
        }
        .navigationTitle(L((model.result?.test.mainShut ?? model.test?.mainShut ?? model.mainShut) ? "h_shut" : "meter_name"))
        .navigationBarTitleDisplayMode(.inline)
    }
}

private struct SetupView: View {
    @EnvironmentObject private var model: AppModel
    @State private var step = 1
    @State private var seen = 0

    var body: some View {
        Screen {
            HStack(spacing: 6) { ForEach(1..<4) { i in Capsule().fill(i <= step ? Brand.blue : Color(.systemFill)).frame(height: 5) } }.accessibilityHidden(true)
            if step == 1 {
                Title(L("m1_title"))
                if model.mainShut { Panel { Words(L("w_body"), strong: true) } }
                Rows {
                    Line(icon: "shower", name: L("m1_a"), first: true)
                    Line(icon: "washer", name: L("m1_b"))
                    Line(icon: "sprinkler.and.droplets", name: L("m1_c"))
                    Line(icon: "refrigerator", name: L("m1_d"))
                    Line(icon: "toilet", name: L("m1_e"))
                }
                Main(L("m1_button")) { step = 2 }
            } else if step == 2 {
                Title(L("m2_title"))
                Panel {
                    MeterFace(turning: seen != 2)
                    Words(L("m2_body"))
                }
                Panel(gap: 4) {
                    Words(L("m2_dial"), strong: true).padding(.bottom, 6)
                    ForEach(Array(["m2_moving", "m2_still", "m2_none"].enumerated()), id: \.offset) { i, name in
                        Choice(text: L(name), on: seen == i + 1) { seen = i + 1 }
                    }
                    if seen > 0 { Words(L(["m2_moving_note", "m2_still_note", "m2_none_note"][seen - 1])) }
                }
                Main(L("next")) { step = 3 }
                Quiet(L("back")) { step = 1 }
            } else {
                FirstReading { step = 2 }
            }
        }
        .id(step)
    }
}

private struct FirstReading: View {
    @EnvironmentObject private var model: AppModel
    let back: () -> Void
    @State private var typed = ""
    @State private var wrong = false
    @State private var unit = MeterUnit.gallons
    @State private var minutes = 120

    var body: some View {
        Title(L("m3_title"))
        Words(L("m3_body"))
        Panel {
            Digits(label: L("m3_field"), value: $typed, wrong: wrong ? L("m3_error") : nil).onChange(of: typed) { _ in wrong = false }
            Words(L("m3_unit"), strong: true).padding(.top, 4)
            ForEach(MeterUnit.allCases, id: \.self) { u in Choice(text: unitName(u), on: unit == u) { unit = u } }
        }
        Panel(gap: 4) {
            Words(L("m3_wait"), strong: true)
            ForEach([30, 60, 120], id: \.self) { m in Choice(text: L("t_\(m)"), on: minutes == m) { minutes = m } }
            Small(L("m3_epa")).padding(.top, 6)
        }
        Main(L("m3_button")) {
            if let first = Reading(typed) { model.startMeter(unit, first, minutes: minutes) } else { wrong = true }
        }
        if wrong { Text(L("m3_error")).font(.footnote).foregroundStyle(.red) }
        Quiet(L("back"), back)
    }
}

func unitName(_ unit: MeterUnit) -> String { L(unit == .gallons ? "unit_gal" : unit == .cubicFeet ? "unit_cf" : "unit_ccf") }

/// A water meter's face: the counter, the sweep hand, and the small triangle that turns with the least flow.
private struct MeterFace: View {
    let turning: Bool
    @State private var angle = 0.0
    @Environment(\.accessibilityReduceMotion) private var still

    var body: some View {
        ZStack {
            Circle().fill(Color(.tertiarySystemFill))
            Circle().stroke(Color(.systemGray2), lineWidth: 3).padding(2)
            ForEach(0..<50) { i in
                Rectangle().fill(.primary).frame(width: i % 5 == 0 ? 2 : 1, height: i % 5 == 0 ? 11 : 6)
                    .frame(height: 172, alignment: .top).rotationEffect(.degrees(Double(i) * 7.2))
            }
            HStack(spacing: 2) {
                ForEach(Array("482104".enumerated()), id: \.offset) { i, digit in
                    Text(String(digit)).font(.system(size: 15, weight: .medium, design: .monospaced))
                        .foregroundStyle(i == 5 ? Color.white : Color.primary).frame(width: 15, height: 25)
                        .background(i == 5 ? Brand.blue : Color(.systemBackground), in: RoundedRectangle(cornerRadius: 3))
                }
            }
            .offset(y: -34)
            Capsule().fill(.primary).frame(width: 2.5, height: 68).offset(y: -34).rotationEffect(.degrees(312))
            Circle().fill(.primary).frame(width: 10, height: 10)
            ZStack {
                Circle().stroke(Color(.systemGray2), lineWidth: 1).frame(width: 40, height: 40)
                Triangle().fill(Brand.blue).frame(width: 23, height: 20).offset(y: -3).rotationEffect(.degrees(turning ? angle : 0))
            }
            .offset(y: 42)
        }
        .frame(width: 190, height: 190).frame(maxWidth: .infinity).accessibilityHidden(true)
        .onAppear { if !still { withAnimation(.linear(duration: 5).repeatForever(autoreverses: false)) { angle = 360 } } }
    }
}

private struct Triangle: Shape {
    func path(in r: CGRect) -> Path {
        Path { p in
            p.move(to: CGPoint(x: r.midX, y: r.minY))
            p.addLine(to: CGPoint(x: r.maxX, y: r.maxY))
            p.addLine(to: CGPoint(x: r.minX, y: r.maxY))
            p.closeSubpath()
        }
    }
}

private struct RunningView: View {
    @EnvironmentObject private var model: AppModel
    let test: MeterTest
    @State private var typed = ""
    @State private var wrong: String?
    @State private var stopping = false

    var body: some View {
        Screen {
            Ticking { now in
                let left = test.ends.timeIntervalSince(now)
                VStack(alignment: .leading, spacing: 16) {
                    Title(L(left > 0 ? "run_title" : "run_due"))
                    if left > 0 {
                        Panel {
                            Ring(left: left, whole: Double(test.minutes) * 60)
                            if model.remindersAllowed { Words(L("run_reminded")).multilineTextAlignment(.center).frame(maxWidth: .infinity) }
                            else { Quiet(L("run_remind")) { UIApplication.shared.open(URL(string: UIApplication.openSettingsURLString)!) } }
                        }
                    }
                }
            }
            Panel {
                Words(L("run_first", test.first), strong: true)
                Digits(label: L("run_second"), value: $typed, wrong: wrong).onChange(of: typed) { _ in wrong = nil }
                Main(L("run_result"), read).disabled(typed.isEmpty)
                Small(L("run_early"))
            }
            Quiet(L("run_stop")) { stopping = true }
        }
        .alert(L("run_stop_ask"), isPresented: $stopping) {
            Button(L("yes"), role: .destructive) { model.stopMeter() }
            Button(L("no"), role: .cancel) {}
        }
    }

    private func read() {
        guard let second = Reading(typed) else { wrong = L("m3_error"); return }
        if test.isLower(second) { wrong = L("run_lower", test.first) } else { model.finishMeter(second) }
    }
}

private struct ResultView: View {
    @EnvironmentObject private var model: AppModel
    @Environment(\.openURL) private var openURL
    let result: MeterResult

    var body: some View {
        let shut = result.test.mainShut, time = span(result.minutes), inside = shut && result.rulesOut(model.openLeak)
        Screen {
            Title(L(shut ? (result.leaks ? "r_out" : inside ? "r_in" : "r_open") : (result.leaks ? "r_leak" : "r_none")))
            if result.leaks {
                Words(L(shut ? "r_out_body" : "r_leak_body", Say.amount(result.gallons), time))
                Cost(perDay: result.perDay)
                if shut {
                    Main(L("r_fix")) { model.go(.fix) }
                    Second(L("r_street")) { openURL(Brand.page(.street, "result-street")) }
                } else {
                    Small(L("r_again"))
                    Main(L("r_find")) { model.open(.place) }
                    Second(L("r_fix")) { model.go(.fix) }
                }
            } else {
                Panel {
                    Words(L(inside ? "r_in_body" : "r_none_body", time), strong: true)
                    if shut && !inside { Words(L("r_open_body"), strong: true) }
                    if !inside { Words(L("r_none_limit", Say.amount(result.step), Say.amount(result.smallestPerDay))) }
                }
                Main(L("r_find")) { model.open(.place) }
            }
            Quiet(L("r_repeat")) { model.openMeter(shut: shut) }
        }
    }
}

/// What a leak runs to, and what that costs at the price the reader sees and can change.
struct Cost: View {
    @EnvironmentObject private var model: AppModel
    let perDay: Double
    @State private var editing = false
    @State private var typed = ""

    var body: some View {
        let month = Water.monthly(perDay)
        Panel {
            Figure(number: Say.amount(perDay), unit: L("r_day"), large: true)
            Divider()
            HStack(alignment: .top, spacing: 16) {
                Figure(number: Say.amount(month), unit: L("r_month"))
                Figure(number: Say.money(Water.cost(month, model.price)), unit: L("r_cost"))
            }
            Small(L("r_price", Say.price(model.price)))
            Button(L("r_price_change")) { typed = Say.price(model.price); editing = true }.font(.subheadline)
        }
        .alert(L("r_price_title"), isPresented: $editing) {
            TextField("18.72", text: $typed).keyboardType(.decimalPad)
            Button(L("done")) { if let v = Double(typed.replacingOccurrences(of: ",", with: ".")), v > 0, v < 1000 { model.price = v } }
            Button(L("cancel"), role: .cancel) {}
        } message: { Text(L("r_price_note")) }
    }
}
