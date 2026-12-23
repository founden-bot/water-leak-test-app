package now.waterdamagerepair.leaktest

import android.app.Application
import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.edit
import androidx.lifecycle.AndroidViewModel
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject

enum class Tab { CHECK, RESULTS, FIX }
enum class Page { METER, WHERE, TOILET, DRIP, LISTEN, NOW, ABOUT }

/** What the app shows and remembers. Everything it keeps is in this phone's own preferences. */
class AppModel(app: Application) : AndroidViewModel(app) {
    private val kept = app.getSharedPreferences("leak", Context.MODE_PRIVATE)

    var tab by mutableStateOf(Tab.CHECK)
    val pages = mutableStateListOf<Page>()
    val page: Page? get() = pages.lastOrNull()

    var test by mutableStateOf<MeterTest?>(null)
        private set
    var result by mutableStateOf<MeterResult?>(null)
    /** The next meter test is made with the house's main valve shut. */
    var mainShut by mutableStateOf(false)
    var toiletEnds by mutableLongStateOf(0)
        private set
    var price by mutableStateOf(kept.getFloat("price", 0f).toDouble().takeIf { it > 0 } ?: Water.PRICE)
        private set
    val entries = mutableStateListOf<Entry>()

    /** The leak the last test with the main valve open found, in gallons a day. */
    val openLeak: Double? get() = entries.firstOrNull { it.kind == Entry.Kind.METER && !it.mainShut }?.takeIf { it.leaks }?.perDay
    /** The drops tapped and the spots listened to: working notes, gone when the app is closed. */
    val taps = mutableStateListOf<Long>()
    val spots = mutableStateListOf<Float>()

    init {
        try {
            kept.getString("test", null)?.let { test = readTest(JSONObject(it)) }
            kept.getString("entries", null)?.let { JSONArray(it) }?.let { a -> repeat(a.length()) { entries += readEntry(a.getJSONObject(it)) } }
        } catch (_: JSONException) {
        }
        toiletEnds = kept.getLong("toilet", 0)
    }

    fun open(page: Page) { if (this.page != page) pages += page }
    fun back() { if (pages.isNotEmpty()) pages.removeAt(pages.lastIndex) }
    fun go(tab: Tab) { pages.clear(); this.tab = tab }

    fun openMeter(shut: Boolean) {
        if (test == null) { mainShut = shut; result = null }
        pages.remove(Page.METER)
        open(Page.METER)
    }

    fun startMeter(unit: MeterUnit, first: Reading, minutes: Int, now: Long = System.currentTimeMillis()) {
        val made = MeterTest(unit, first.text, now, minutes, mainShut)
        test = made
        result = null
        kept.edit { putString("test", write(made).toString()) }
        Clock.METER.set(getApplication(), made.endsAt)
    }

    fun stopMeter() {
        test = null
        kept.edit { remove("test") }
        Clock.METER.cancel(getApplication())
    }

    fun finishMeter(second: Reading) {
        val running = test ?: return
        val now = System.currentTimeMillis()
        val made = MeterResult(running, second, now)
        stopMeter()
        result = made
        keep(Entry(now, Entry.Kind.METER, made.leaks, made.perDay, made.minutes, running.mainShut, first = running.first, second = second.text, unit = running.unit))
    }

    fun startToilet() {
        toiletEnds = System.currentTimeMillis() + 10 * 60_000L
        kept.edit { putLong("toilet", toiletEnds) }
        Clock.TOILET.set(getApplication(), toiletEnds)
    }

    fun stopToilet() {
        toiletEnds = 0
        kept.edit { remove("toilet") }
        Clock.TOILET.cancel(getApplication())
    }

    fun finishToilet(leaks: Boolean) {
        stopToilet()
        keep(Entry(System.currentTimeMillis(), Entry.Kind.TOILET, leaks))
    }

    fun keepDrip(perMinute: Double) =
        keep(Entry(System.currentTimeMillis(), Entry.Kind.DRIP, true, Water.gallonsPerDay(perMinute), dropsPerMinute = perMinute))

    fun usePrice(value: Double) {
        price = value
        kept.edit { putFloat("price", value.toFloat()) }
    }

    fun forget() {
        entries.clear()
        kept.edit { remove("entries") }
    }

    private fun keep(entry: Entry) {
        entries.add(0, entry)
        while (entries.size > 100) entries.removeAt(entries.lastIndex)
        kept.edit { putString("entries", JSONArray().apply { entries.forEach { put(write(it)) } }.toString()) }
    }

    /** The emulator's walk, in its own build only: a test that began two hours ago and results of the days before. */
    fun demo() {
        if (!BuildConfig.WALK) return
        val now = System.currentTimeMillis()
        forget()
        val day = 86_400_000L
        keep(Entry(now - 2 * day, Entry.Kind.DRIP, true, Water.gallonsPerDay(42.0), dropsPerMinute = 42.0))
        keep(Entry(now - day - 5_400_000, Entry.Kind.TOILET, false))
        keep(Entry(now - day, Entry.Kind.TOILET, true))
        mainShut = false
        result = null
        spots.clear()
        spots += listOf(31f, 46f, 78f, 52f)
        startMeter(MeterUnit.GALLONS, Reading.of("48210.4")!!, 120, now - 120 * 60_000L)
    }

    private fun write(t: MeterTest) = JSONObject().put("unit", t.unit.name).put("first", t.first).put("at", t.startedAt)
        .put("minutes", t.minutes).put("shut", t.mainShut)

    private fun readTest(o: JSONObject) =
        MeterTest(MeterUnit.valueOf(o.getString("unit")), o.getString("first"), o.getLong("at"), o.getInt("minutes"), o.getBoolean("shut"))

    private fun write(e: Entry) = JSONObject().put("at", e.at).put("kind", e.kind.name).put("leaks", e.leaks).put("day", e.perDay)
        .put("minutes", e.minutes).put("shut", e.mainShut).put("drops", e.dropsPerMinute).put("first", e.first).put("second", e.second).put("unit", e.unit.name)

    private fun readEntry(o: JSONObject) = Entry(
        o.getLong("at"), Entry.Kind.valueOf(o.getString("kind")), o.getBoolean("leaks"), o.getDouble("day"), o.getDouble("minutes"),
        o.getBoolean("shut"), o.getDouble("drops"), o.getString("first"), o.getString("second"), MeterUnit.valueOf(o.getString("unit")),
    )
}
