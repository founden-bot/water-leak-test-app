package now.waterdamagerepair.leaktest

import java.math.BigDecimal
import java.math.RoundingMode
import java.text.NumberFormat
import java.util.Locale

/** What a US water meter counts in. */
enum class MeterUnit(val gallons: Double) { GALLONS(1.0), CUBIC_FEET(7.48052), HUNDRED_CUBIC_FEET(748.052) }

/** A reading as it was typed: its digits after the point say how small a flow it can show. */
class Reading private constructor(val text: String) {
    val number = BigDecimal(text)
    val decimals = text.substringAfter('.', "").length

    companion object {
        private val DIGITS = Regex("""\d{1,12}(\.\d{1,6})?""")

        fun of(typed: String): Reading? =
            typed.trim().replace(",", "").replace(" ", "").takeIf { DIGITS.matches(it) }?.let(::Reading)
    }
}

/** A meter test that is running: the first reading and when it was taken. */
data class MeterTest(val unit: MeterUnit, val first: String, val startedAt: Long, val minutes: Int, val mainShut: Boolean) {
    val endsAt: Long get() = startedAt + minutes * 60_000L
}

/** What the two readings say. Both are cut to the digits they share, so a digit typed only once is never taken for water. */
class MeterResult(val test: MeterTest, second: Reading, readAt: Long) {
    private val first = requireNotNull(Reading.of(test.first))
    private val decimals = minOf(first.decimals, second.decimals)
    private fun cut(r: Reading) = r.number.setScale(decimals, RoundingMode.DOWN)

    val second: String = second.text
    val minutes: Double = maxOf(1.0, (readAt - test.startedAt) / 60_000.0)
    val gallons: Double = (cut(second) - cut(first)).toDouble() * test.unit.gallons
    val leaks: Boolean = gallons > 0
    val perDay: Double = gallons / minutes * 1440

    /** One step of the last digit both readings have, in gallons, and the slowest leak that moves it in this time. */
    val step: Double = BigDecimal.ONE.movePointLeft(decimals).toDouble() * test.unit.gallons
    val smallestPerDay: Double = step / minutes * 1440

    /** With the main valve shut and the meter still: whether a leak of this many gallons a day, measured with the valve open, would have shown. */
    fun rulesOut(openLeak: Double?) = !leaks && openLeak != null && smallestPerDay <= openLeak

    companion object {
        fun lower(test: MeterTest, second: Reading) = second.number < requireNotNull(Reading.of(test.first)).number
    }
}

object Water {
    /** EPA WaterSense, "Data and Information Used by WaterSense" (read 23 Dec 2026): homes, water $9.13 and wastewater $9.59 per 1,000 gallons in 2024. */
    const val PRICE = 18.72

    /** US Geological Survey, Drip Calculator (read 23 Dec 2026): a drop of 1/4 milliliter, 15,140 to a gallon. */
    const val DROPS_PER_GALLON = 15_140.0

    fun monthly(perDay: Double) = perDay * 30
    fun cost(gallons: Double, pricePerThousand: Double) = gallons / 1000 * pricePerThousand

    /** Drops a minute from the moments the button was tapped: the gaps between them, so the first drop starts the clock. */
    fun dropsPerMinute(taps: List<Long>): Double? {
        if (taps.size < 3) return null
        val span = taps.last() - taps.first()
        return if (span <= 0) null else (taps.size - 1) * 60_000.0 / span
    }

    fun gallonsPerDay(dropsPerMinute: Double) = dropsPerMinute * 1440 / DROPS_PER_GALLON
}

/** A test that was done, as Results keeps it. */
data class Entry(
    val at: Long,
    val kind: Kind,
    val leaks: Boolean,
    val perDay: Double = 0.0,
    val minutes: Double = 0.0,
    val mainShut: Boolean = false,
    val dropsPerMinute: Double = 0.0,
    val first: String = "",
    val second: String = "",
    val unit: MeterUnit = MeterUnit.GALLONS,
) {
    enum class Kind { METER, TOILET, DRIP }
}

object Say {
    private fun digits(value: Double, most: Int) =
        NumberFormat.getNumberInstance(Locale.US).apply { maximumFractionDigits = most }.format(value)

    /** 0.04, 0.6, 7.5, 34, 1,240: as many digits as a home test can know. */
    fun amount(value: Double): String = when {
        value >= 20 -> digits(value, 0)
        value >= 0.1 -> digits(value, 1)
        else -> digits(value, 2)
    }

    fun money(value: Double): String = when {
        value >= 20 -> "$" + digits(value, 0)
        value > 0 && value < 0.01 -> "$0.01"
        else -> "$" + String.format(Locale.US, "%.2f", value)
    }
}
