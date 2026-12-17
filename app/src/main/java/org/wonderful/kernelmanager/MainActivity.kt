package org.wonderful.kernelmanager

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.wonderful.kernelmanager.ui.MainViewModel
import org.wonderful.kernelmanager.ui.screens.ComputeScreen
import org.wonderful.kernelmanager.ui.screens.OverviewScreen
import org.wonderful.kernelmanager.ui.screens.PowerScreen
import org.wonderful.kernelmanager.ui.screens.SystemScreen
import org.wonderful.kernelmanager.ui.screens.VoltageScreen
import org.wonderful.kernelmanager.ui.theme.WonderfulTheme

private data class NavTab(
    val label: String,
    val icon: ImageVector,
)

class MainActivity : ComponentActivity() {
    private val vm: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            WonderfulTheme {
                WonderfulApp(vm = vm)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun WonderfulApp(vm: MainViewModel) {
    val state by vm.state.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> vm.startPolling()
                Lifecycle.Event.ON_STOP -> vm.stopPolling()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            vm.stopPolling()
        }
    }

    LaunchedEffect(state.message) {
        state.message?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            vm.consumeMessage()
        }
    }

    val tabs = remember {
        listOf(
            NavTab("Overview", Icons.Rounded.Dashboard),
            NavTab("Compute", Icons.Rounded.Memory),
            NavTab("Voltage", Icons.Rounded.Bolt),
            NavTab("Power", Icons.Rounded.BatteryChargingFull),
            NavTab("System", Icons.Rounded.Tune),
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = if (selectedTab == 0) "Wonderful Manager" else tabs[selectedTab].label,
                        fontWeight = FontWeight.SemiBold,
                    )
                },
                actions = {
                    IconButton(onClick = { vm.refreshHardware() }) {
                        Icon(Icons.Rounded.Refresh, contentDescription = "Refresh")
                    }
                },
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            NavigationBar {
                tabs.forEachIndexed { idx, tab ->
                    NavigationBarItem(
                        selected = selectedTab == idx,
                        onClick = { selectedTab = idx },
                        icon = { Icon(tab.icon, contentDescription = tab.label) },
                        label = {
                            Text(
                                text = tab.label,
                                style = MaterialTheme.typography.labelSmall,
                                maxLines = 1,
                            )
                        },
                    )
                }
            }
        },
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
        ) {
            if (state.loading && state.profile == null) {
                CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
            } else {
                when (selectedTab) {
                    0 -> OverviewScreen(
                        state = state,
                        onApplyProfile = vm::applyProfile,
                    )
                    1 -> ComputeScreen(
                        state = state,
                        onApplySysfs = vm::applySysfs,
                    )
                    2 -> VoltageScreen(
                        state = state,
                        onApplyMargin = vm::applyVoltageMargin,
                        onResetAll = vm::resetAllVoltages,
                        onInspectFvTable = vm::inspectFvTable,
                        onDismissFvTable = vm::dismissFvTable,
                    )
                    3 -> PowerScreen(
                        state = state,
                        onApplySysfs = vm::applySysfs,
                    )
                    4 -> SystemScreen(
                        state = state,
                        onApplySysfs = vm::applySysfs,
                        onSwitchZramAlgo = vm::switchZramAlgo,
                        onSetApplyOnBoot = vm::setApplyOnBoot,
                        onSetApplyVoltageOnBoot = vm::setApplyVoltageOnBoot,
                        onSetBootDelay = vm::setBootDelay,
                        onClearSaved = vm::clearSavedSettings,
                    )
                }
            }
        }
    }
}
