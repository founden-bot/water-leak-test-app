package now.waterdamagerepair.leaktest

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ModelTest {
    private val hour = 3_600_000L
    private fun test(first: String, unit: MeterUnit = MeterUnit.GALLONS, shut: Boolean = false) = MeterTest(unit, first, 0, 120, shut)
    private fun result(first: String, second: String, unit: MeterUnit = MeterUnit.GALLONS, after: Long = 2 * hour) =
        MeterResult(test(first, unit), Reading.of(second)!!, after)

    @Test fun readsWhatPeopleType() {
        assertEquals("12345.67", Reading.of(" 12,345.67 ")!!.text)
        assertEquals("0012", Reading.of("0012")!!.text)
        for (bad in listOf("", "12.", ".5", "12a", "1.2.3", "-4")) assertNull(bad, Reading.of(bad))
    }

    @Test fun countsALeak() {
        val r = result("48210.0", "48213.0")
        assertTrue(r.leaks)
        assertEquals(3.0, r.gallons, 1e-9)
        assertEquals(36.0, r.perDay, 1e-9)
        assertEquals(1080.0, Water.monthly(r.perDay), 1e-9)
        assertEquals(20.2176, Water.cost(1080.0, Water.PRICE), 1e-6)
    }

    @Test fun countsCubicFeet() {
        assertEquals(7.48052 * 0.5, result("1234.10", "1234.60", MeterUnit.CUBIC_FEET).gallons, 1e-9)
        assertEquals(7.48052, result("12.34", "12.35", MeterUnit.HUNDRED_CUBIC_FEET).gallons, 1e-6)
    }

    @Test fun aDigitTypedOnceIsNoWater() {
        val r = result("48210", "48210.6")
        assertFalse(r.leaks)
        assertEquals(1.0, r.step, 1e-9)
        assertEquals(12.0, r.smallestPerDay, 1e-9)
    }

    @Test fun saysInsideOnlyWhenTheLeakWouldHaveShown() {
        val still = result("48210.4", "48210.4")
        assertTrue(still.rulesOut(14.4))
        assertFalse(still.rulesOut(1.0))
        assertFalse(still.rulesOut(null))
        assertFalse(result("48210.4", "48210.4", after = 60_000).rulesOut(14.4))
        assertFalse(result("48210.4", "48211.6").rulesOut(14.4))
    }

    @Test fun seesALowerReading() {
        assertTrue(MeterResult.lower(test("48210.5"), Reading.of("48210.4")!!))
        assertFalse(MeterResult.lower(test("48210.5"), Reading.of("48210.5")!!))
    }

    @Test fun countsDrops() {
        assertNull(Water.dropsPerMinute(listOf(0, 1000)))
        assertEquals(60.0, Water.dropsPerMinute((0..10).map { it * 1000L })!!, 1e-9)
        assertEquals(5.7067, Water.gallonsPerDay(60.0), 1e-3)
    }

    @Test fun writesAmounts() {
        assertEquals("0.04", Say.amount(0.04))
        assertEquals("7.5", Say.amount(7.48052))
        assertEquals("36", Say.amount(36.0))
        assertEquals("1,080", Say.amount(1080.0))
        assertEquals("$20", Say.money(20.2176))
        assertEquals("$3.40", Say.money(3.4))
    }
}
