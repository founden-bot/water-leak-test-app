package now.waterdamagerepair.leaktest

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ListAlt
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.rounded.Handyman
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

class MainActivity : ComponentActivity() {
    private val model: AppModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (savedInstanceState == null) follow(intent)
        setContent { AppTheme { Frame(model) } }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        follow(intent)
    }

    override fun onStart() { super.onStart(); Shown.now = true }
    override fun onStop() { Shown.now = false; super.onStop() }

    /** A reminder opens its own test. */
    private fun follow(intent: Intent) {
        if (BuildConfig.WALK && intent.hasExtra("demo")) model.demo()
        when (Clock.entries.getOrNull(intent.getIntExtra(Clock.WHICH, -1))) {
            Clock.METER -> model.openMeter(false)
            Clock.TOILET -> model.open(Page.TOILET)
            null -> Unit
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun Frame(model: AppModel) {
    val page = model.page
    BackHandler(page != null || model.tab != Tab.CHECK) { if (page != null) model.back() else model.go(Tab.CHECK) }
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text(title(model), fontSize = 18.sp, fontWeight = FontWeight.Medium) },
                navigationIcon = {
                    if (page != null) IconButton(model::back) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(R.string.back)) }
                },
                actions = {
                    if (page == null) IconButton({ model.open(Page.ABOUT) }) { Icon(Icons.Outlined.Info, stringResource(R.string.about)) }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background, scrolledContainerColor = MaterialTheme.colorScheme.background),
            )
        },
        bottomBar = {
            NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                listOf(
                    Triple(Tab.CHECK, Icons.Rounded.WaterDrop, R.string.tab_check),
                    Triple(Tab.RESULTS, Icons.AutoMirrored.Rounded.ListAlt, R.string.tab_results),
                    Triple(Tab.FIX, Icons.Rounded.Handyman, R.string.tab_fix),
                ).forEach { (tab, icon, name) ->
                    NavigationBarItem(model.tab == tab, { model.go(tab) }, { Icon(icon, null) }, label = { Text(stringResource(name), fontSize = 13.sp) })
                }
            }
        },
    ) { inner ->
        Box(Modifier.fillMaxSize().padding(inner).consumeWindowInsets(inner).imePadding()) {
            key(page, model.tab) {
                when (page) {
                    Page.METER -> MeterPage(model)
                    Page.WHERE -> WherePage(model)
                    Page.TOILET -> ToiletPage(model)
                    Page.DRIP -> DripPage(model)
                    Page.LISTEN -> ListenPage(model)
                    Page.NOW -> NowPage()
                    Page.ABOUT -> AboutPage()
                    null -> when (model.tab) {
                        Tab.CHECK -> CheckTab(model)
                        Tab.RESULTS -> ResultsTab(model)
                        Tab.FIX -> FixTab()
                    }
                }
            }
        }
    }
}

@Composable
private fun title(model: AppModel) = stringResource(
    when (model.page) {
        Page.METER -> if (model.result?.test?.mainShut ?: model.test?.mainShut ?: model.mainShut) R.string.h_shut else R.string.meter_name
        Page.WHERE -> R.string.w_title
        Page.TOILET -> R.string.toilet_name
        Page.DRIP -> R.string.drip_name
        Page.LISTEN -> R.string.listen_name
        Page.NOW -> R.string.now_name
        Page.ABOUT -> R.string.about
        null -> R.string.app_name
    },
)
