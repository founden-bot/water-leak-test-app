package now.waterdamagerepair.leaktest

import android.content.Context
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

private val Blue = Color(0xFF0A78C2)

private val Light = lightColorScheme(
    primary = Blue, onPrimary = Color.White, primaryContainer = Color(0xFFE3F0FA), onPrimaryContainer = Color(0xFF15171A),
    secondaryContainer = Color(0xFFE3F0FA), onSecondaryContainer = Color(0xFF15171A),
    background = Color(0xFFF4F5F7), onBackground = Color(0xFF15171A), surface = Color.White, onSurface = Color(0xFF15171A),
    onSurfaceVariant = Color(0xFF5A6068), surfaceVariant = Color(0xFFECEEF1), surfaceContainer = Color.White, surfaceContainerHigh = Color.White,
    outline = Color(0xFFB4BAC2), outlineVariant = Color(0xFFE4E7EB),
)

private val Dark = darkColorScheme(
    primary = Color(0xFF5AB0EA), onPrimary = Color(0xFF06263D), primaryContainer = Color(0xFF17344A), onPrimaryContainer = Color(0xFFF1F2F4),
    secondaryContainer = Color(0xFF17344A), onSecondaryContainer = Color(0xFFF1F2F4),
    background = Color(0xFF101113), onBackground = Color(0xFFF1F2F4), surface = Color(0xFF1B1D20), onSurface = Color(0xFFF1F2F4),
    onSurfaceVariant = Color(0xFFA9AFB7), surfaceVariant = Color(0xFF2A2D31), surfaceContainer = Color(0xFF1B1D20), surfaceContainerHigh = Color(0xFF24272B),
    outline = Color(0xFF666C74), outlineVariant = Color(0xFF2D3135),
)

@Composable
fun AppTheme(content: @Composable () -> Unit) = MaterialTheme(
    if (isSystemInDarkTheme()) Dark else Light,
    typography = Typography().run { copy(bodyLarge = bodyLarge.copy(letterSpacing = 0.sp), labelLarge = labelLarge.copy(letterSpacing = 0.sp)) },
    content = content,
)

/** One scrolling column of a screen, never wider than a page is comfortable to read. */
@Composable
fun Screen(content: @Composable ColumnScope.() -> Unit) = Box(Modifier.fillMaxSize(), Alignment.TopCenter) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp).padding(top = 8.dp, bottom = 28.dp),
        Arrangement.spacedBy(16.dp), Alignment.CenterHorizontally,
    ) { Column(Modifier.widthIn(max = 600.dp).fillMaxWidth(), Arrangement.spacedBy(16.dp), content = content) }
}

@Composable
fun Title(text: String) = Text(
    text, Modifier.semantics { heading() }, fontSize = 27.sp, lineHeight = 33.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onBackground,
)

@Composable
fun Heading(text: String) = Text(
    text, Modifier.semantics { heading() }.padding(top = 4.dp), fontSize = 19.sp, lineHeight = 25.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onBackground,
)

@Composable
fun Words(text: String, modifier: Modifier = Modifier, strong: Boolean = false, align: TextAlign? = null) = Text(
    text, modifier, fontSize = 16.sp, lineHeight = 23.sp, textAlign = align,
    color = if (strong) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
)

@Composable
fun Small(text: String, modifier: Modifier = Modifier) =
    Text(text, modifier, fontSize = 14.sp, lineHeight = 20.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)

@Composable
fun Panel(modifier: Modifier = Modifier, gap: Int = 12, content: @Composable ColumnScope.() -> Unit) = Surface(
    modifier.fillMaxWidth(), RoundedCornerShape(20.dp), MaterialTheme.colorScheme.surface,
) { Column(Modifier.padding(18.dp), Arrangement.spacedBy(gap.dp), content = content) }

/** Rows in one panel, a hairline between them. */
@Composable
fun Rows(vararg rows: @Composable () -> Unit) = Surface(
    Modifier.fillMaxWidth(), RoundedCornerShape(20.dp), MaterialTheme.colorScheme.surface,
) {
    Column {
        rows.forEachIndexed { i, row ->
            if (i > 0) HorizontalDivider(Modifier.padding(start = 66.dp), color = MaterialTheme.colorScheme.outlineVariant)
            row()
        }
    }
}

@Composable
fun Glyph(icon: ImageVector) = Surface(shape = CircleShape, color = MaterialTheme.colorScheme.surfaceVariant) {
    Icon(icon, null, Modifier.padding(8.dp).size(20.dp), tint = MaterialTheme.colorScheme.onSurface)
}

@Composable
fun Line(icon: ImageVector, name: String, body: String? = null, away: Boolean = false, onTap: (() -> Unit)? = null) = Row(
    Modifier.fillMaxWidth().then(if (onTap != null) Modifier.clickable(role = Role.Button, onClick = onTap) else Modifier)
        .heightIn(min = 60.dp).padding(horizontal = 16.dp, vertical = 13.dp),
    Arrangement.spacedBy(14.dp), Alignment.CenterVertically,
) {
    Glyph(icon)
    Column(Modifier.weight(1f)) {
        Text(name, fontSize = 16.sp, lineHeight = 22.sp, fontWeight = FontWeight.Medium, color = MaterialTheme.colorScheme.onSurface)
        if (body != null) Small(body)
    }
    if (onTap != null) Icon(
        if (away) Icons.AutoMirrored.Rounded.OpenInNew else Icons.AutoMirrored.Rounded.KeyboardArrowRight, null,
        Modifier.size(if (away) 18.dp else 22.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
fun Main(text: String, enabled: Boolean = true, onTap: () -> Unit) =
    Button(onTap, Modifier.fillMaxWidth().heightIn(min = 54.dp), enabled, RoundedCornerShape(16.dp)) { Text(text, fontSize = 17.sp, textAlign = TextAlign.Center) }

@Composable
fun Second(text: String, onTap: () -> Unit) =
    OutlinedButton(onTap, Modifier.fillMaxWidth().heightIn(min = 52.dp), shape = RoundedCornerShape(16.dp)) {
        Text(text, fontSize = 16.sp, textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurface)
    }

@Composable
fun Quiet(text: String, modifier: Modifier = Modifier, onTap: () -> Unit) =
    TextButton(onTap, modifier.heightIn(min = 48.dp)) { Text(text, fontSize = 15.sp, textAlign = TextAlign.Center) }

@Composable
fun Choice(text: String, on: Boolean, onTap: () -> Unit) = Row(
    Modifier.fillMaxWidth().clickable(role = Role.RadioButton, onClick = onTap).heightIn(min = 48.dp), Arrangement.spacedBy(10.dp), Alignment.CenterVertically,
) {
    RadioButton(on, null)
    Text(text, fontSize = 16.sp, color = MaterialTheme.colorScheme.onSurface)
}

@Composable
fun Digits(label: String, value: String, error: String?, onDone: () -> Unit, onChange: (String) -> Unit) = OutlinedTextField(
    value, { typed -> onChange(typed.filter { it.isDigit() || it == '.' || it == ',' }.take(16)) },
    Modifier.fillMaxWidth(),
    textStyle = MaterialTheme.typography.headlineSmall.copy(letterSpacing = 2.sp),
    label = { Text(label) }, isError = error != null, supportingText = error?.let { { Text(it) } },
    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Done),
    keyboardActions = KeyboardActions(onDone = { onDone() }), singleLine = true, shape = RoundedCornerShape(14.dp),
)

@Composable
fun Figure(number: String, unit: String, modifier: Modifier = Modifier, large: Boolean = false) = Column(modifier) {
    Text(
        number, fontSize = if (large) 46.sp else 25.sp, lineHeight = if (large) 52.sp else 31.sp, fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.onSurface,
    )
    Small(unit)
}

/** The time that is left, in a ring that fills. */
@Composable
fun Ring(left: Long, whole: Long) {
    val track = MaterialTheme.colorScheme.surfaceVariant
    val fill = MaterialTheme.colorScheme.primary
    Box(Modifier.fillMaxWidth(), Alignment.Center) {
        Canvas(Modifier.padding(6.dp).size(212.dp)) {
            val line = 12.dp.toPx()
            val corner = Offset(line / 2, line / 2)
            val box = Size(size.width - line, size.height - line)
            drawArc(track, 0f, 360f, false, corner, box, style = Stroke(line))
            drawArc(fill, -90f, 360f * (1 - left.toFloat() / whole).coerceIn(0f, 1f), false, corner, box, style = Stroke(line, cap = StrokeCap.Round))
        }
        Text(clock(left), fontSize = 40.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
    }
}

fun clock(left: Long): String {
    val s = (maxOf(0, left) + 999) / 1000
    return if (s >= 3600) "%d:%02d:%02d".format(s / 3600, s / 60 % 60, s % 60) else "%d:%02d".format(s / 60, s % 60)
}

/** 45 min, 2 h, 2 h 14 min. */
fun Context.span(minutes: Double): String {
    val m = maxOf(1, Math.round(minutes))
    return when {
        m < 60 -> getString(R.string.u_min, m.toString())
        m % 60 == 0L -> getString(R.string.u_hour, (m / 60).toString())
        else -> getString(R.string.u_hour_min, (m / 60).toString(), (m % 60).toString())
    }
}

/** The time now, told again every second while the caller is on the screen. */
@Composable
fun now(): Long {
    var time by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) { while (true) { delay(1000 - System.currentTimeMillis() % 1000); time = System.currentTimeMillis() } }
    return time
}
