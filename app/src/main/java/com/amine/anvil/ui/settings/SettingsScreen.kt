package com.amine.anvil.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.amine.anvil.AnvilApp
import com.amine.anvil.data.Repository
import com.amine.anvil.data.prefs.SettingsStore
import com.amine.anvil.ui.common.anvilFactory
import com.amine.anvil.ui.common.formatClock
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SettingsViewModel(
    private val repo: Repository,
    private val settings: SettingsStore,
) : ViewModel() {

    val restSeconds: StateFlow<Int> = settings.restSeconds
        .stateIn(viewModelScope, SharingStarted.Eagerly, SettingsStore.DEFAULT_REST_SECONDS)
    val autoStartRest: StateFlow<Boolean> = settings.autoStartRest
        .stateIn(viewModelScope, SharingStarted.Eagerly, true)
    val keepScreenOn: StateFlow<Boolean> = settings.keepScreenOn
        .stateIn(viewModelScope, SharingStarted.Eagerly, true)

    fun setRest(seconds: Int) = viewModelScope.launch { settings.setRestSeconds(seconds) }
    fun setAutoStart(value: Boolean) = viewModelScope.launch { settings.setAutoStartRest(value) }
    fun setKeepScreenOn(value: Boolean) = viewModelScope.launch { settings.setKeepScreenOn(value) }

    fun exportCsv(onReady: (String) -> Unit) {
        viewModelScope.launch { onReady(repo.exportCsv()) }
    }

    companion object {
        fun factory() = anvilFactory { app: AnvilApp ->
            SettingsViewModel(app.repository, app.settings)
        }
    }
}

private val REST_PRESETS = listOf(60, 90, 120, 150, 180, 240, 300)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    restSeconds: Int,
    autoStartRest: Boolean,
    keepScreenOn: Boolean,
    onSetRest: (Int) -> Unit,
    onSetAutoStart: (Boolean) -> Unit,
    onSetKeepScreenOn: (Boolean) -> Unit,
    onExport: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp),
    ) {
        Text(
            text = "Settings",
            style = MaterialTheme.typography.headlineMedium,
            modifier = Modifier.padding(top = 8.dp, bottom = 16.dp),
        )

        WidgetPreview()
        Spacer(Modifier.height(20.dp))
        Text("Rest length for freestyle workouts", style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(8.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            REST_PRESETS.forEach { seconds ->
                FilterChip(
                    selected = restSeconds == seconds,
                    onClick = { onSetRest(seconds) },
                    label = { Text(formatClock(seconds)) },
                )
            }
        }

        Spacer(Modifier.height(24.dp))
        ToggleRow(
            title = "Start rest automatically",
            subtitle = "Begins the countdown as soon as you log a working set",
            checked = autoStartRest,
            onChange = onSetAutoStart,
        )
        ToggleRow(
            title = "Keep screen on during a session",
            subtitle = "Stops the phone locking between sets",
            checked = keepScreenOn,
            onChange = onSetKeepScreenOn,
        )

        Spacer(Modifier.height(24.dp))
        Text("Your data", style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(4.dp))
        Text(
            text = "Workouts are stored locally. Android backup may apply. Export creates a copy you can share.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(12.dp))
        FilledTonalButton(onClick = onExport, modifier = Modifier.fillMaxWidth()) {
            Text("Export everything as CSV")
        }

        Spacer(Modifier.height(32.dp))
        Text(
            text = "PRs use the Epley estimate, w x (1 + reps/30). Sets over 12 reps and " +
                "warm-ups are logged but never counted as records.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = "Exercise data from free-exercise-db (public domain).",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Evidence()
        Spacer(Modifier.height(40.dp))
    }
}

@Composable
private fun ToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Switch(checked = checked, onCheckedChange = onChange)
    }
}
