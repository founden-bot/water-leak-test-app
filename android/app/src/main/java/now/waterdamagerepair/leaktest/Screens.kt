package now.waterdamagerepair.leaktest

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.SystemClock
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AttachMoney
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Foundation
import androidx.compose.material.icons.rounded.Hearing
import androidx.compose.material.icons.rounded.HotTub
import androidx.compose.material.icons.rounded.House
import androidx.compose.material.icons.rounded.LocationCity
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Mail
import androidx.compose.material.icons.rounded.Plumbing
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.Wc
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import kotlinx.coroutines.delay
import java.text.DateFormat
import java.util.Date
import java.util.Locale

@Composable
fun CheckTab(model: AppModel) = Screen {
    val context = LocalContext.current
    val time = now()
    val test = model.test
    Title(stringResource(R.string.home_title))
    Words(stringResource(R.string.home_lede))
    Panel(gap = 14) {
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Glyph(Icons.Rounded.Speed)
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.meter_name), fontSize = 19.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
                Words(
                    when {
                        test == null -> stringResource(R.string.meter_body)
                        time < test.endsAt -> stringResource(R.string.meter_left, context.span((test.endsAt - time) / 60_000.0 + 0.49))
                        else -> stringResource(R.string.meter_due)
                    },
                )
            }
        }
        Main(stringResource(if (test == null) R.string.meter_start else R.string.meter_open)) { model.openMeter(false) }
    }
    Rows({ Line(Icons.Rounded.Warning, stringResource(R.string.now_name), stringResource(R.string.now_body)) { model.open(Page.NOW) } })
    Heading(stringResource(R.string.more_ways))
    Rows(
        { Line(Icons.Rounded.House, stringResource(R.string.where_name), stringResource(R.string.where_body)) { model.open(Page.WHERE) } },
        {
            val left = model.toiletEnds - time
            Line(
                Icons.Rounded.Wc, stringResource(R.string.toilet_name),
                when {
                    model.toiletEnds == 0L -> stringResource(R.string.toilet_body)
                    left > 0 -> stringResource(R.string.meter_left, context.span(left / 60_000.0 + 0.49))
                    else -> stringResource(R.string.t_look)
                },
            ) { model.open(Page.TOILET) }
        },
        { Line(Icons.Rounded.WaterDrop, stringResource(R.string.drip_name), stringResource(R.string.drip_body)) { model.open(Page.DRIP) } },
        { Line(Icons.Rounded.Hearing, stringResource(R.string.listen_name), stringResource(R.string.listen_body)) { model.open(Page.LISTEN) } },
    )
}

@Composable
fun WherePage(model: AppModel) = Screen {
    Words(stringResource(R.string.w_body), strong = true)
    Panel {
        Words(stringResource(R.string.w_moves), strong = true)
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Words(stringResource(R.string.w_still), strong = true)
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Words(stringResource(R.string.w_indoor))
    }
    Main(stringResource(R.string.w_button)) { model.openMeter(true) }
    Heading(stringResource(R.string.w_inside))
    Rows(
        { Line(Icons.Rounded.Wc, stringResource(R.string.w_i1), stringResource(R.string.w_i1b)) { model.open(Page.TOILET) } },
        { Line(Icons.Rounded.WaterDrop, stringResource(R.string.w_i2), stringResource(R.string.w_i2b)) { model.open(Page.DRIP) } },
        { Line(Icons.Rounded.HotTub, stringResource(R.string.w_i3), stringResource(R.string.w_i3b)) },
        { Line(Icons.Rounded.Foundation, stringResource(R.string.w_i4), stringResource(R.string.w_i4b)) { model.open(Page.LISTEN) } },
    )
    Second(stringResource(R.string.r_fix)) { model.go(Tab.FIX) }
}

@Composable
private fun Steps(vararg steps: Int) = Panel(gap = 16) {
    steps.forEachIndexed { i, step ->
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            Box(Modifier.size(28.dp).background(MaterialTheme.colorScheme.surfaceVariant, CircleShape), Alignment.Center) {
                Text("${i + 1}", fontSize = 14.sp, fontWeight = FontWeight.Medium, color = MaterialTheme.colorScheme.onSurface)
            }
            Words(stringResource(step), Modifier.weight(1f).padding(top = 2.dp), strong = true)
        }
    }
}

@Composable
fun ToiletPage(model: AppModel) = Screen {
    val context = LocalContext.current
    val left = model.toiletEnds - now()
    var answer by rememberSaveable { mutableIntStateOf(0) }
    val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
    fun start() {
        answer = 0
        model.startToilet()
        if (Build.VERSION.SDK_INT >= 33 && !Clock.allowed(context)) ask.launch(Manifest.permission.POST_NOTIFICATIONS)
    }
    when {
        answer != 0 -> {
            Title(stringResource(if (answer == 1) R.string.t_yes else R.string.t_no))
            Words(stringResource(if (answer == 1) R.string.t_yes_body else R.string.t_no_body))
            if (answer == 1) Main(stringResource(R.string.r_fix)) { model.go(Tab.FIX) }
            Second(stringResource(R.string.t_again)) { answer = 0 }
        }
        model.toiletEnds == 0L -> {
            Words(stringResource(R.string.toilet_body))
            Steps(R.string.t_1, R.string.t_2, R.string.t_3)
            Main(stringResource(R.string.t_start), onTap = ::start)
            Small(stringResource(R.string.t_epa))
        }
        left > 0 -> {
            Title(stringResource(R.string.t_wait))
            Panel { Ring(left, 600_000) }
            Quiet(stringResource(R.string.run_stop), Modifier.fillMaxWidth()) { model.stopToilet() }
        }
        else -> {
            Title(stringResource(R.string.t_look))
            Main(stringResource(R.string.yes)) { model.finishToilet(true); answer = 1 }
            Second(stringResource(R.string.no)) { model.finishToilet(false); answer = 2 }
        }
    }
}

@Composable
fun DripPage(model: AppModel) = Screen {
    val taps = model.taps
    var saved by remember { mutableStateOf(false) }
    Words(stringResource(R.string.d_lede))
    Box(Modifier.fillMaxWidth(), Alignment.Center) {
        Button({ taps += SystemClock.elapsedRealtime(); saved = false }, Modifier.size(156.dp), shape = CircleShape) {
            Text(stringResource(R.string.d_tap), fontSize = 25.sp)
        }
    }
    Words(stringResource(R.string.d_count, taps.size.toString()), Modifier.fillMaxWidth(), align = androidx.compose.ui.text.style.TextAlign.Center)
    Water.dropsPerMinute(taps)?.let { rate ->
        val day = Water.gallonsPerDay(rate)
        Panel {
            Figure(Say.amount(day), stringResource(R.string.d_day), large = true)
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(16.dp)) {
                Figure(Say.amount(rate), stringResource(R.string.d_minute), Modifier.weight(1f))
                Figure(Say.amount(day * 365), stringResource(R.string.d_year), Modifier.weight(1f))
            }
            Small(stringResource(R.string.d_basis))
        }
        if (saved) Second(stringResource(R.string.d_saved)) { model.go(Tab.RESULTS) }
        else Main(stringResource(R.string.d_save)) { model.keepDrip(rate); saved = true }
        Quiet(stringResource(R.string.d_reset), Modifier.fillMaxWidth()) { taps.clear(); saved = false }
    }
}

@Composable
fun ListenPage(model: AppModel) {
    val context = LocalContext.current
    val view = LocalView.current
    fun may() = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
    var on by remember { mutableStateOf(false) }
    var denied by rememberSaveable { mutableStateOf(false) }
    var level by remember { mutableFloatStateOf(0f) }
    var holding by remember { mutableStateOf(false) }
    val spots = model.spots
    val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { on = it; denied = !it }

    if (on) DisposableEffect(Unit) {
        val ears = Ears(context) { heard -> view.post { level = heard } }
        if (!ears.start()) { on = false; denied = true }
        view.keepScreenOn = true
        onDispose { ears.stop(); view.keepScreenOn = false; level = 0f; holding = false }
    }
    // A spot is the average of three seconds, so one knock does not decide it.
    LaunchedEffect(holding) {
        if (!holding) return@LaunchedEffect
        var sum = 0f
        repeat(30) { delay(100); sum += level }
        spots += sum / 30
        holding = false
    }
    Screen {
        Words(stringResource(R.string.l_lede))
        if (denied) Panel { Words(stringResource(R.string.l_denied), strong = true) }
        if (!on) Main(stringResource(R.string.l_start)) { if (may()) { denied = false; on = true } else ask.launch(Manifest.permission.RECORD_AUDIO) }
        else Panel {
            Words(stringResource(if (holding) R.string.l_hold else R.string.l_level), strong = true)
            Bar(level, MaterialTheme.colorScheme.primary, 22)
            Main(stringResource(R.string.l_save), !holding) { holding = true }
            Quiet(stringResource(R.string.l_stop), Modifier.fillMaxWidth()) { on = false }
        }
        if (spots.isEmpty()) Small(stringResource(R.string.l_how))
        else {
            // A spot is called the loudest only when it stands out from the next one, not when all are as quiet.
            val (next, most) = (listOf(0f, 0f) + spots).sorted().takeLast(2)
            Panel(gap = 14) {
                spots.forEachIndexed { i, spot ->
                    val loudest = spots.size > 1 && spot == most && most - next >= 5
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
                            Words(stringResource(R.string.l_spot, "${i + 1}"), strong = true)
                            Words(if (loudest) stringResource(R.string.l_loudest) else "%.0f".format(Locale.US, spot))
                        }
                        Bar(spot, if (loudest) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline, 10)
                    }
                }
            }
            Quiet(stringResource(R.string.l_clear), Modifier.fillMaxWidth()) { spots.clear() }
        }
        Small(stringResource(R.string.l_limit))
    }
}

@Composable
private fun Bar(level: Float, color: androidx.compose.ui.graphics.Color, height: Int) {
    val shown by animateFloatAsState((level / 100).coerceIn(0.02f, 1f), label = "level")
    Box(Modifier.fillMaxWidth().height(height.dp).background(MaterialTheme.colorScheme.surfaceVariant, CircleShape)) {
        Box(Modifier.fillMaxWidth(shown).height(height.dp).background(color, CircleShape))
    }
}

@Composable
fun NowPage() = Screen {
    val context = LocalContext.current
    Steps(R.string.n_1, R.string.n_2, R.string.n_3, R.string.n_4, R.string.n_5, R.string.n_6)
    Words(stringResource(R.string.n_danger), strong = true)
    Main(stringResource(R.string.n_help)) { context.open(Links.PLUMBER, "water-now") }
}

/** The pages of our site the app opens: in Spanish where the site has that page in Spanish. */
enum class Links(val path: String, val spanish: String?) {
    PLUMBER("/plumbing", "/es/plomero-emergencia"),
    BILL("/water-bill-leak-adjustment", null),
    STREET("/sewer-water-line-responsibility", null),
    COST("/cost/slab-leak", null),
    INSURANCE("/insurance", "/es/seguro-dano-por-agua"),
    PRIVACY("/legal/privacy", null),
}

private fun Context.spanish() = resources.configuration.locales[0].language == "es"
fun Context.open(link: Links, place: String) = browse(Brand.page(link.spanish.takeIf { spanish() } ?: link.path, place))

@Composable
private fun Away(icon: androidx.compose.ui.graphics.vector.ImageVector, link: Links, name: Int, body: Int) {
    val context = LocalContext.current
    val english = if (link.spanish == null) stringResource(R.string.f_english) else ""
    Line(icon, stringResource(name), listOf(stringResource(body), english).filter { it.isNotEmpty() }.joinToString(" · "), away = true) {
        context.open(link, "fix-" + link.name.lowercase(Locale.US))
    }
}

@Composable
fun FixTab() = Screen {
    Title(stringResource(R.string.tab_fix))
    Words(stringResource(R.string.f_lede))
    Rows(
        { Away(Icons.Rounded.Plumbing, Links.PLUMBER, R.string.f_plumber, R.string.f_plumber_b) },
        { Away(Icons.Rounded.AttachMoney, Links.BILL, R.string.f_bill, R.string.f_bill_b) },
        { Away(Icons.Rounded.LocationCity, Links.STREET, R.string.f_street, R.string.f_street_b) },
        { Away(Icons.Rounded.Foundation, Links.COST, R.string.f_cost, R.string.f_cost_b) },
        { Away(Icons.Rounded.Shield, Links.INSURANCE, R.string.f_insurance, R.string.f_insurance_b) },
    )
}

private fun Context.say(e: Entry): Pair<String, String> {
    val day = DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT, resources.configuration.locales[0]).format(Date(e.at))
    val unit = getString(when (e.unit) { MeterUnit.GALLONS -> R.string.unit_gal; MeterUnit.CUBIC_FEET -> R.string.unit_cf; MeterUnit.HUNDRED_CUBIC_FEET -> R.string.unit_ccf })
    return when (e.kind) {
        Entry.Kind.METER -> (if (e.leaks) getString(R.string.h_meter_leak, Say.amount(e.perDay)) else getString(R.string.h_meter_none, span(e.minutes))) to
            listOf(getString(if (e.mainShut) R.string.h_shut else R.string.meter_name), getString(R.string.share_readings, e.first, e.second, unit.lowercase(), span(e.minutes)), day).joinToString("\n")
        Entry.Kind.TOILET -> getString(if (e.leaks) R.string.h_toilet_leak else R.string.h_toilet_none) to getString(R.string.toilet_name) + "\n" + day
        Entry.Kind.DRIP -> getString(R.string.h_drip, Say.amount(e.dropsPerMinute), Say.amount(e.perDay)) to getString(R.string.drip_name) + "\n" + day
    }
}

@Composable
fun ResultsTab(model: AppModel) {
    val context = LocalContext.current
    var deleting by remember { mutableStateOf(false) }
    Screen {
        Title(stringResource(R.string.tab_results))
        if (model.entries.isEmpty()) {
            Panel {
                Text(stringResource(R.string.h_empty_title), fontSize = 18.sp, fontWeight = FontWeight.Medium, color = MaterialTheme.colorScheme.onSurface)
                Words(stringResource(R.string.h_empty))
            }
            if (model.test == null) Main(stringResource(R.string.meter_start)) { model.go(Tab.CHECK); model.openMeter(false) }
        } else {
            Rows(*model.entries.map<Entry, @Composable () -> Unit> { e ->
                { val (name, body) = context.say(e); Line(if (e.leaks) Icons.Rounded.WaterDrop else Icons.Rounded.CheckCircle, name, body) }
            }.toTypedArray())
            Main(stringResource(R.string.h_share)) {
                val title = context.getString(R.string.share_title)
                val lines = model.entries.map { e -> context.say(e).let { (name, body) -> "$name\n$body" } }
                context.share(title, (listOf(title) + lines + context.getString(R.string.share_foot)).joinToString("\n\n"))
            }
            Quiet(stringResource(R.string.h_delete), Modifier.fillMaxWidth()) { deleting = true }
        }
    }
    if (deleting) Ask(stringResource(R.string.h_delete_ask), { deleting = false }) { deleting = false; model.forget() }
}

@Composable
fun AboutPage() = Screen {
    val context = LocalContext.current
    listOf(R.string.a_1, R.string.a_2, R.string.a_3, R.string.a_4).forEach { Words(stringResource(it), strong = true) }
    Rows(
        { Line(Icons.Rounded.Mail, stringResource(R.string.a_write), Brand.EMAIL, away = true) { context.write() } },
        { Line(Icons.Rounded.Lock, stringResource(R.string.a_privacy), away = true) { context.open(Links.PRIVACY, "about") } },
    )
    Small(stringResource(R.string.app_name) + " " + BuildConfig.VERSION_NAME)
}
