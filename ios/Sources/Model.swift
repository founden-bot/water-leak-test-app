import Foundation

/// What a US water meter counts in.
enum MeterUnit: String, Codable, CaseIterable {
    case gallons, cubicFeet, hundredCubicFeet
    var gallons: Double { self == .gallons ? 1 : self == .cubicFeet ? 7.48052 : 748.052 }
}

/// A reading as it was typed: its digits after the point say how small a flow it can show.
struct Reading {
    let text: String
    let number: Decimal
    let decimals: Int

    init?(_ typed: String) {
        let t = typed.trimmingCharacters(in: .whitespaces).replacingOccurrences(of: ",", with: "").replacingOccurrences(of: " ", with: "")
        guard t.range(of: #"^\d{1,12}(\.\d{1,6})?$"#, options: .regularExpression) != nil,
              let n = Decimal(string: t, locale: Locale(identifier: "en_US_POSIX")) else { return nil }
        text = t
        number = n
        decimals = t.contains(".") ? t.split(separator: ".")[1].count : 0
    }

    func cut(_ places: Int) -> Decimal {
        var value = number, out = Decimal()
        NSDecimalRound(&out, &value, places, .down)
        return out
    }
}

/// A meter test that is running: the first reading and when it was taken.
struct MeterTest: Codable, Equatable {
    let unit: MeterUnit
    let first: String
    let started: Date
    let minutes: Int
    let mainShut: Bool
    var ends: Date { started.addingTimeInterval(Double(minutes) * 60) }
    func isLower(_ second: Reading) -> Bool { second.number < (Reading(first)?.number ?? 0) }
}

/// What the two readings say. Both are cut to the digits they share, so a digit typed only once is never taken for water.
struct MeterResult {
    let test: MeterTest
    let second: String
    let minutes: Double
    let gallons: Double
    /// One step of the last digit both readings have, in gallons, and the slowest leak that moves it in this time.
    let step: Double
    var leaks: Bool { gallons > 0 }
    var perDay: Double { gallons / minutes * 1440 }
    var smallestPerDay: Double { step / minutes * 1440 }
    /// With the main valve shut and the meter still: whether a leak of this many gallons a day, measured with the valve open, would have shown.
    func rulesOut(_ openLeak: Double?) -> Bool { !leaks && openLeak.map { smallestPerDay <= $0 } == true }

    init?(_ test: MeterTest, _ second: Reading, at: Date) {
        guard let first = Reading(test.first) else { return nil }
        let places = min(first.decimals, second.decimals)
        self.test = test
        self.second = second.text
        minutes = max(1, at.timeIntervalSince(test.started) / 60)
        gallons = NSDecimalNumber(decimal: second.cut(places) - first.cut(places)).doubleValue * test.unit.gallons
        step = pow(10, -Double(places)) * test.unit.gallons
    }
}

enum Water {
    /// EPA WaterSense, "Data and Information Used by WaterSense" (read 23 Dec 2026): homes, water $9.13 and wastewater $9.59 per 1,000 gallons in 2024.
    static let price = 18.72
    /// US Geological Survey, Drip Calculator (read 23 Dec 2026): a drop of 1/4 milliliter, 15,140 to a gallon.
    static let dropsPerGallon = 15_140.0

    static func monthly(_ perDay: Double) -> Double { perDay * 30 }
    static func cost(_ gallons: Double, _ pricePerThousand: Double) -> Double { gallons / 1000 * pricePerThousand }

    /// Drops a minute from the moments the button was tapped: the gaps between them, so the first drop starts the clock.
    static func dropsPerMinute(_ taps: [TimeInterval]) -> Double? {
        guard taps.count >= 3, let a = taps.first, let b = taps.last, b > a else { return nil }
        return Double(taps.count - 1) * 60 / (b - a)
    }
    static func gallonsPerDay(_ dropsPerMinute: Double) -> Double { dropsPerMinute * 1440 / dropsPerGallon }
}

/// A test that was done, as Results keeps it.
struct Entry: Codable, Identifiable {
    enum Kind: String, Codable { case meter, toilet, drip }
    var id = UUID()
    var at: Date
    var kind: Kind
    var leaks: Bool
    var perDay = 0.0
    var minutes = 0.0
    var mainShut = false
    var dropsPerMinute = 0.0
    var first = ""
    var second = ""
    var unit = MeterUnit.gallons
}

enum Say {
    private static func digits(_ value: Double, _ most: Int, least: Int = 0) -> String {
        let f = NumberFormatter()
        f.locale = Locale(identifier: "en_US")
        f.numberStyle = .decimal
        f.minimumFractionDigits = least
        f.maximumFractionDigits = most
        return f.string(from: NSNumber(value: value)) ?? "\(value)"
    }
    /// 0.04, 0.6, 7.5, 34, 1,240: as many digits as a home test can know.
    static func amount(_ v: Double) -> String { v >= 20 ? digits(v, 0) : v >= 0.1 ? digits(v, 1) : digits(v, 2) }
    static func money(_ v: Double) -> String { v >= 20 ? "$" + digits(v, 0) : v > 0 && v < 0.01 ? "$0.01" : price(v).withDollar }
    static func price(_ v: Double) -> String { digits(v, 2, least: 2) }
}

private extension String { var withDollar: String { "$" + self } }
