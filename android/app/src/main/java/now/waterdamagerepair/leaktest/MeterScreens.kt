package now.waterdamagerepair.leaktest

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Grass
import androidx.compose.material.icons.rounded.Kitchen
import androidx.compose.material.icons.rounded.LocalLaundryService
import androidx.compose.material.icons.rounded.Shower
import androidx.compose.material.icons.rounded.Wc
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun MeterPage(model: AppModel) {
    val result = model.result
    val test = model.test
    when {
        result != null -> ResultView(model, result)
        test != null -> RunningView(model, test)
        else -> SetupView(model)
    }
}

@Composable
private fun SetupView(model: AppModel) {
    var step by rememberSaveable { mutableIntStateOf(1) }
    var seen by rememberSaveable { mutableIntStateOf(0) }
    // Each step is a page of its own, so it opens at its top and not where the last one was scrolled to.
    key(step) { Screen {
        Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(6.dp)) {
            for (i in 1..3) Box(
                Modifier.weight(1f).height(5.dp)
                    .background(if (i <= step) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant, CircleShape),
            )
        }
        when (step) {
            1 -> {
                Title(stringResource(R.string.m1_title))
                if (model.mainShut) Panel { Words(stringResource(R.string.w_body), strong = true) }
                Rows(
                    { Line(Icons.Rounded.Shower, stringResource(R.string.m1_a)) },
                    { Line(Icons.Rounded.LocalLaundryService, stringResource(R.string.m1_b)) },
                    { Line(Icons.Rounded.Grass, stringResource(R.string.m1_c)) },
                    { Line(Icons.Rounded.Kitchen, stringResource(R.string.m1_d)) },
                    { Line(Icons.Rounded.Wc, stringResource(R.string.m1_e)) },
                )
                Main(stringResource(R.string.m1_button)) { step = 2 }
            }
            2 -> {
                Title(stringResource(R.string.m2_title))
                Panel {
                    MeterFace(turning = seen != 2)
                    Words(stringResource(R.string.m2_body))
                }
                Panel(gap = 4) {
                    Words(stringResource(R.string.m2_dial), Modifier.padding(bottom = 6.dp), strong = true)
                    listOf(R.string.m2_moving, R.string.m2_still, R.string.m2_none).forEachIndexed { i, name ->
                        Choice(stringResource(name), seen == i + 1) { seen = i + 1 }
                    }
                    if (seen > 0) Words(stringResource(listOf(R.string.m2_moving_note, R.string.m2_still_note, R.string.m2_none_note)[seen - 1]))
                }
                Main(stringResource(R.string.next)) { step = 3 }
                Quiet(stringResource(R.string.back), Modifier.fillMaxWidth()) { step = 1 }
            }
            else -> FirstReading(model) { step = 2 }
        }
    } }
}

@Composable
private fun FirstReading(model: AppModel, back: () -> Unit) {
    val focus = LocalFocusManager.current
    var typed by rememberSaveable { mutableStateOf("") }
    var wrong by rememberSaveable { mutableStateOf(false) }
    var unit by rememberSaveable { mutableStateOf(MeterUnit.GALLONS) }
    var minutes by rememberSaveable { mutableIntStateOf(120) }
    val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
    Title(stringResource(R.string.m3_title))
    Words(stringResource(R.string.m3_body))
    Panel {
        Digits(stringResource(R.string.m3_field), typed, if (wrong) stringResource(R.string.m3_error) else null, focus::clearFocus) { typed = it; wrong = false }
        Words(stringResource(R.string.m3_unit), strong = true)
        MeterUnit.entries.forEach { Choice(unitName(it), unit == it) { unit = it } }
    }
    Panel(gap = 4) {
        Words(stringResource(R.string.m3_wait), strong = true)
        listOf(30 to R.string.t_30, 60 to R.string.t_60, 120 to R.string.t_120).forEach { (m, name) -> Choice(stringResource(name), minutes == m) { minutes = m } }
        Small(stringResource(R.string.m3_epa), Modifier.padding(top = 6.dp))
    }
    val context = LocalContext.current
    Main(stringResource(R.string.m3_button)) {
        focus.clearFocus()
        val first = Reading.of(typed)
        if (first == null) wrong = true
        else {
            model.startMeter(unit, first, minutes)
            if (Build.VERSION.SDK_INT >= 33 && !Clock.allowed(context)) ask.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }
    Quiet(stringResource(R.string.back), Modifier.fillMaxWidth(), back)
}

@Composable
fun unitName(unit: MeterUnit) = stringResource(
    when (unit) { MeterUnit.GALLONS -> R.string.unit_gal; MeterUnit.CUBIC_FEET -> R.string.unit_cf; MeterUnit.HUNDRED_CUBIC_FEET -> R.string.unit_ccf },
)

/** A water meter's face: the counter, the sweep hand, and the small triangle that turns with the least flow. */
@Composable
private fun MeterFace(turning: Boolean) {
    val angle by rememberInfiniteTransition(label = "leak").animateFloat(0f, 360f, infiniteRepeatable(tween(5000, easing = LinearEasing)), label = "leak")
    val ink = MaterialTheme.colorScheme.onSurface
    val soft = MaterialTheme.colorScheme.outline
    val face = MaterialTheme.colorScheme.surfaceVariant
    val panel = MaterialTheme.colorScheme.surface
    val brand = MaterialTheme.colorScheme.primary
    val measure = rememberTextMeasurer()
    Box(Modifier.fillMaxWidth(), Alignment.Center) {
        Canvas(Modifier.size(190.dp)) {
            val r = size.minDimension / 2
            drawCircle(face, r)
            drawCircle(soft, r - 2.dp.toPx(), style = Stroke(3.dp.toPx()))
            for (i in 0 until 50) {
                val a = Math.toRadians(i * 7.2)
                val out = r - 9.dp.toPx()
                val long = if (i % 5 == 0) 11.dp.toPx() else 6.dp.toPx()
                val to = Offset(sin(a).toFloat(), -cos(a).toFloat())
                drawLine(ink, center + to * (out - long), center + to * out, (if (i % 5 == 0) 2 else 1).dp.toPx())
            }
            val digits = "482104"
            val cell = Size(17.dp.toPx(), 25.dp.toPx())
            val left = center.x - cell.width * digits.length / 2
            val top = center.y - 47.dp.toPx()
            digits.forEachIndexed { i, digit ->
                val at = Offset(left + i * cell.width, top)
                drawRoundRect(if (i == digits.lastIndex) brand else panel, at + Offset(1.dp.toPx(), 0f), Size(cell.width - 2.dp.toPx(), cell.height), CornerRadius(3.dp.toPx()))
                val laid = measure.measure(
                    digit.toString(),
                    TextStyle(if (i == digits.lastIndex) panel else ink, 15.sp, FontWeight.Medium, fontFamily = FontFamily.Monospace),
                )
                drawText(laid, topLeft = at + Offset((cell.width - laid.size.width) / 2, (cell.height - laid.size.height) / 2))
            }
            val hand = Math.toRadians(312.0)
            drawLine(ink, center, center + Offset(sin(hand).toFloat(), -cos(hand).toFloat()) * (r - 26.dp.toPx()), 2.5.dp.toPx(), StrokeCap.Round)
            drawCircle(ink, 5.dp.toPx())
            val spot = center + Offset(0f, 42.dp.toPx())
            rotate(if (turning) angle else 0f, spot) {
                val t = 13.dp.toPx()
                drawPath(Path().apply { moveTo(spot.x, spot.y - t); lineTo(spot.x + t * .87f, spot.y + t / 2); lineTo(spot.x - t * .87f, spot.y + t / 2); close() }, brand)
            }
            drawCircle(soft, 20.dp.toPx(), spot, style = Stroke(1.dp.toPx()))
        }
    }
}

@Composable
private fun RunningView(model: AppModel, test: MeterTest) {
    val context = LocalContext.current
    val focus = LocalFocusManager.current
    val left = test.endsAt - now()
    var typed by rememberSaveable { mutableStateOf("") }
    var wrong by rememberSaveable { mutableStateOf(0) }
    var stopping by remember { mutableStateOf(false) }
    // Read with every tick of the clock: the question can be answered on the page before this one, or in the phone's settings.
    val allowed = Clock.allowed(context)
    val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }

    fun read() {
        focus.clearFocus()
        val second = Reading.of(typed)
        wrong = when {
            second == null -> 1
            MeterResult.lower(test, second) -> 2
            else -> { model.finishMeter(second); 0 }
        }
    }

    Screen {
        Title(stringResource(if (left > 0) R.string.run_title else R.string.run_due))
        if (left > 0) Panel {
            Ring(left, test.minutes * 60_000L)
            if (allowed) Words(stringResource(R.string.run_reminded), Modifier.fillMaxWidth(), align = TextAlign.Center)
            else Quiet(stringResource(R.string.run_remind), Modifier.fillMaxWidth()) { ask.launch(Manifest.permission.POST_NOTIFICATIONS) }
        }
        Panel {
            Words(stringResource(R.string.run_first, test.first), strong = true)
            Digits(
                stringResource(R.string.run_second), typed,
                when (wrong) { 1 -> stringResource(R.string.m3_error); 2 -> stringResource(R.string.run_lower, test.first); else -> null }, ::read,
            ) { typed = it; wrong = 0 }
            Main(stringResource(R.string.run_result), typed.isNotBlank(), ::read)
            if (left > 0) Small(stringResource(R.string.run_early))
        }
        Quiet(stringResource(R.string.run_stop), Modifier.fillMaxWidth()) { stopping = true }
    }
    if (stopping) Ask(stringResource(R.string.run_stop_ask), { stopping = false }) { stopping = false; model.stopMeter() }
}

@Composable
fun Ask(question: String, close: () -> Unit, yes: () -> Unit) = AlertDialog(
    onDismissRequest = close,
    text = { Words(question, strong = true) },
    confirmButton = { TextButton(yes) { Text(stringResource(R.string.yes)) } },
    dismissButton = { TextButton(close) { Text(stringResource(R.string.no)) } },
)

@Composable
private fun ResultView(model: AppModel, result: MeterResult) {
    val context = LocalContext.current
    val time = context.span(result.minutes)
    val shut = result.test.mainShut
    val inside = shut && result.rulesOut(model.openLeak)
    Screen {
        Title(
            stringResource(
                when {
                    shut -> if (result.leaks) R.string.r_out else if (inside) R.string.r_in else R.string.r_open
                    result.leaks -> R.string.r_leak
                    else -> R.string.r_none
                },
            ),
        )
        if (result.leaks) {
            Words(stringResource(if (shut) R.string.r_out_body else R.string.r_leak_body, Say.amount(result.gallons), time))
            Cost(model, result.perDay)
            if (!shut) {
                Small(stringResource(R.string.r_again))
                Main(stringResource(R.string.r_find)) { model.open(Page.WHERE) }
                Second(stringResource(R.string.r_fix)) { model.go(Tab.FIX) }
            } else {
                Main(stringResource(R.string.r_fix)) { model.go(Tab.FIX) }
                Second(stringResource(R.string.r_street)) { context.browse(Brand.page("/sewer-water-line-responsibility", "result-street")) }
            }
        } else {
            Panel {
                Words(stringResource(if (inside) R.string.r_in_body else R.string.r_none_body, time), strong = true)
                if (shut && !inside) Words(stringResource(R.string.r_open_body), strong = true)
                if (!inside) Words(stringResource(R.string.r_none_limit, Say.amount(result.step), Say.amount(result.smallestPerDay)))
            }
            Main(stringResource(R.string.r_find)) { model.open(Page.WHERE) }
        }
        Quiet(stringResource(R.string.r_repeat), Modifier.fillMaxWidth()) { model.openMeter(shut) }
    }
}

/** What a leak runs to, and what that costs at the price the reader sees and can change. */
@Composable
fun Cost(model: AppModel, perDay: Double) {
    var editing by remember { mutableStateOf(false) }
    val month = Water.monthly(perDay)
    Panel {
        Figure(Say.amount(perDay), stringResource(R.string.r_day), large = true)
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(16.dp)) {
            Figure(Say.amount(month), stringResource(R.string.r_month), Modifier.weight(1f))
            Figure(Say.money(Water.cost(month, model.price)), stringResource(R.string.r_cost), Modifier.weight(1f))
        }
        Small(stringResource(R.string.r_price, "%.2f".format(java.util.Locale.US, model.price)))
        Quiet(stringResource(R.string.r_price_change)) { editing = true }
    }
    if (editing) {
        var typed by remember { mutableStateOf("%.2f".format(java.util.Locale.US, model.price)) }
        val value = typed.replace(',', '.').toDoubleOrNull()?.takeIf { it > 0 && it < 1000 }
        AlertDialog(
            onDismissRequest = { editing = false },
            title = { Text(stringResource(R.string.r_price_title), fontSize = 19.sp) },
            text = {
                androidx.compose.foundation.layout.Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(typed, { typed = it.take(8) }, prefix = { Text("$") }, isError = value == null, singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
                    Small(stringResource(R.string.r_price_note))
                }
            },
            confirmButton = { TextButton({ value?.let(model::usePrice); editing = false }, enabled = value != null) { Text(stringResource(R.string.done)) } },
            dismissButton = { TextButton({ editing = false }) { Text(stringResource(R.string.cancel)) } },
        )
    }
}
