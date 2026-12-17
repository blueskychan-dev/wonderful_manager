package org.wonderful.kernelmanager.ui.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.DisplaySettings
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import org.wonderful.kernelmanager.data.ThermalMode
import org.wonderful.kernelmanager.data.TuningProfile
import org.wonderful.kernelmanager.ui.MainUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TuneScreen(
    state: MainUiState,
    onApplySysfs: (path: String, value: String, label: String?) -> Unit,
    onApplyProfile: (TuningProfile) -> Unit,
    onSetThermalMode: (ThermalMode) -> Unit,
    onApplyAndroidSetting: (namespace: String, key: String, value: String?, label: String) -> Unit,
    onApplyMargin: (domainId: String, path: String, uv: Int) -> Unit,
    onApplyVoltagePreset: (targetUv: Int, label: String) -> Unit,
    onResetAllVoltages: () -> Unit,
    onInspectFvTable: (domainId: String, fvTablePath: String) -> Unit,
    onDismissFvTable: () -> Unit,
) {
    var subTab by rememberSaveable { mutableIntStateOf(0) }

    Column(modifier = Modifier.fillMaxSize()) {
        SingleChoiceSegmentedButtonRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
        ) {
            SegmentedButton(
                selected = subTab == 0,
                onClick = { subTab = 0 },
                shape = SegmentedButtonDefaults.itemShape(index = 0, count = 3),
                icon = { Icon(Icons.Rounded.Memory, contentDescription = null) },
                label = { Text("Compute", maxLines = 1) },
            )
            SegmentedButton(
                selected = subTab == 1,
                onClick = { subTab = 1 },
                shape = SegmentedButtonDefaults.itemShape(index = 1, count = 3),
                icon = { Icon(Icons.Rounded.DisplaySettings, contentDescription = null) },
                label = { Text("Display", maxLines = 1) },
            )
            SegmentedButton(
                selected = subTab == 2,
                onClick = { subTab = 2 },
                shape = SegmentedButtonDefaults.itemShape(index = 2, count = 3),
                icon = { Icon(Icons.Rounded.Bolt, contentDescription = null) },
                label = { Text("Voltage", maxLines = 1) },
            )
        }

        when (subTab) {
            0 -> ComputeScreen(
                state = state,
                onApplySysfs = onApplySysfs,
                onApplyProfile = onApplyProfile,
                onSetThermalMode = onSetThermalMode,
            )
            1 -> DisplayScreen(
                state = state,
                onApplySysfs = onApplySysfs,
                onApplyAndroidSetting = onApplyAndroidSetting,
            )
            else -> VoltageScreen(
                state = state,
                onApplyMargin = onApplyMargin,
                onApplyVoltagePreset = onApplyVoltagePreset,
                onResetAll = onResetAllVoltages,
                onInspectFvTable = onInspectFvTable,
                onDismissFvTable = onDismissFvTable,
            )
        }
    }
}
