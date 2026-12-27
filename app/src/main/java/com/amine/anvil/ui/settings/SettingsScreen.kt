package com.amine.anvil.ui.settings

import android.content.Context
import android.content.Intent
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.amine.anvil.AnvilApp
import com.amine.anvil.data.Repository
import com.amine.anvil.data.prefs.AfterRest
import com.amine.anvil.data.prefs.SettingsStore
import com.amine.anvil.domain.Chime
import com.amine.anvil.ui.common.anvilFactory
import com.amine.anvil.ui.common.formatClock
import com.amine.anvil.ui.session.RestAlarm
import com.amine.anvil.ui.session.RestSound
import com.amine.anvil.ui.theme.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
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

    val headphoneChime: StateFlow<Boolean> = settings.headphoneChime
        .stateIn(viewModelScope, SharingStarted.Eagerly, true)
    val headphoneVoice: StateFlow<Boolean> = settings.headphoneVoice
        .stateIn(viewModelScope, SharingStarted.Eagerly, true)
    val afterRest: StateFlow<AfterRest> = settings.afterRest
        .stateIn(viewModelScope, SharingStarted.Eagerly, AfterRest.BANNER)

    val chime: StateFlow<Chime> = settings.chime
        .stateIn(viewModelScope, SharingStarted.Eagerly, Chime.WHISTLE)

    private var playing: Job? = null
    /** Picks a sound and plays it, in the headphones if there are any. */
    fun setChime(context: Context, value: Chime) {
        viewModelScope.launch { settings.setChime(value) }
        playing?.cancel()
        playing = viewModelScope.launch(Dispatchers.Default) { runCatching { RestSound.play(value, RestSound.headphones(context)) } }
    }
    fun tryAlert(app: AnvilApp) {
        playing?.cancel()
        playing = viewModelScope.launch(Dispatchers.Default) { RestAlarm.preview(app) }
    }

    fun setHeadphoneChime(value: Boolean) = viewModelScope.launch { settings.setHeadphoneChime(value) }
    fun setHeadphoneVoice(value: Boolean) = viewModelScope.launch { settings.setHeadphoneVoice(value) }
    fun setAfterRest(value: AfterRest) = viewModelScope.launch { settings.setAfterRest(value) }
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

private enum class Page(val title: String, val icon: ImageVector, val tint: Color) {
    WORKOUT("During a workout", Icons.Outlined.FitnessCenter, Color(0xFFCAB2FF)),
    REST("When rest ends", Icons.Outlined.NotificationsActive, Color(0xFFFFB59A)),
    SOUND("Sound", Icons.Outlined.MusicNote, Color(0xFF9ADCFF)),
    WIDGET("Home screen widget", Icons.Outlined.Widgets, Color(0xFFBCED95)),
    DATA("Your data", Icons.Outlined.Lock, Color(0xFFFFD98A)),
    ABOUT("Training notes and credits", Icons.Outlined.Info, Color(0xFFC9C6D6)),
}

@Composable
fun SettingsScreen(vm: SettingsViewModel, onExport: () -> Unit) {
    var page by rememberSaveable { mutableStateOf<Page?>(null) }
    val back = { page = if (page == Page.SOUND) Page.REST else null }
    BackHandler(page != null) { back() }
    AnimatedContent(page, label = "settings", transitionSpec = {
        fun depth(it: Page?) = when (it) { null -> 0; Page.SOUND -> 2; else -> 1 }
        val way = if (depth(targetState) >= depth(initialState)) 1 else -1
        (slideInHorizontally { it / 5 * way } + fadeIn()) togetherWith (slideOutHorizontally { -it / 5 * way } + fadeOut())
    }) { shown ->
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (shown == null) Text("Settings", style = MaterialTheme.typography.headlineMedium, modifier = Modifier.padding(top = 8.dp))
            else Row(Modifier.padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton({ back() }, Modifier.offset(x = (-12).dp)) { Icon(Icons.AutoMirrored.Outlined.ArrowBack, "Back") }
                Text(shown.title, style = MaterialTheme.typography.titleLarge)
            }
            when (shown) {
                null -> Hub(vm) { page = it }
                Page.WORKOUT -> WorkoutPage(vm)
                Page.REST -> RestPage(vm) { page = Page.SOUND }
                Page.SOUND -> SoundPage(vm)
                Page.WIDGET -> WidgetPreview()
                Page.DATA -> DataPage(onExport)
                Page.ABOUT -> AboutPage()
            }
            Spacer(Modifier.height(28.dp))
        }
    }
}

/** Every line says what is set right now, so you often do not have to open it. */
@Composable
private fun ColumnScope.Hub(vm: SettingsViewModel, open: (Page) -> Unit) {
    val rest by vm.restSeconds.collectAsStateWithLifecycle()
    val auto by vm.autoStartRest.collectAsStateWithLifecycle()
    val after by vm.afterRest.collectAsStateWithLifecycle()
    val chime by vm.chime.collectAsStateWithLifecycle()
    val chimeOn by vm.headphoneChime.collectAsStateWithLifecycle()
    val voiceOn by vm.headphoneVoice.collectAsStateWithLifecycle()
    Heading("Training")
    Group {
        Link(Page.WORKOUT, if (auto) "Rest starts by itself" else "Rest starts when you tap", open)
        Line()
        Link(Page.REST, listOfNotNull(
            when (after) { AfterRest.ALERT -> "Vibration"; AfterRest.BANNER -> "Banner"; AfterRest.OPEN -> "Opens Spotter" },
            chime.label.takeIf { chimeOn }, "voice".takeIf { voiceOn }).joinToString(", "), open)
    }
    Heading("Phone")
    Group {
        Link(Page.WIDGET, "Preview and add", open)
        Line()
        Link(Page.DATA, "Stored on this phone", open)
    }
    Heading("About")
    Group { Link(Page.ABOUT, "Studies, records, licenses", open) }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WorkoutPage(vm: SettingsViewModel) {
    val rest by vm.restSeconds.collectAsStateWithLifecycle()
    val auto by vm.autoStartRest.collectAsStateWithLifecycle()
    val keepOn by vm.keepScreenOn.collectAsStateWithLifecycle()
    Group {
        Toggle("Start rest automatically", "After every working set", auto) { vm.setAutoStart(it) }
        Line()
        Toggle("Keep screen on", "While a workout is open", keepOn) { vm.setKeepScreenOn(it) }
    }
    Group {
        Column(Modifier.padding(18.dp)) {
            Text("Rest in freestyle workouts", style = MaterialTheme.typography.titleMedium)
            Text("Planned workouts set their own rest for each exercise", color = Muted, style = MaterialTheme.typography.bodyMedium)
            Spacer(Modifier.height(8.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                REST_PRESETS.forEach { seconds -> FilterChip(rest == seconds, { vm.setRest(seconds) }, { Text(formatClock(seconds)) }) }
            }
        }
    }
}

@Composable
private fun ColumnScope.RestPage(vm: SettingsViewModel, openSound: () -> Unit) {
    val context = LocalContext.current
    val after by vm.afterRest.collectAsStateWithLifecycle()
    val chime by vm.chime.collectAsStateWithLifecycle()
    val chimeOn by vm.headphoneChime.collectAsStateWithLifecycle()
    val voiceOn by vm.headphoneVoice.collectAsStateWithLifecycle()
    var allowed by remember { mutableStateOf(Settings.canDrawOverlays(context)) }
    LifecycleResumeEffect(Unit) {
        allowed = Settings.canDrawOverlays(context)
        onPauseOrDispose { }
    }
    Button({ vm.tryAlert(context.applicationContext as AnvilApp) }, Modifier.fillMaxWidth().height(52.dp)) {
        Icon(Icons.Outlined.PlayArrow, null)
        Spacer(Modifier.width(8.dp))
        Text("Try it now")
    }
    Heading("In your headphones")
    Group {
        Toggle("Sound", "At alarm volume", chimeOn) { vm.setHeadphoneChime(it) }
        if (chimeOn) {
            Line()
            Link(Page.SOUND, "${chime.label}. ${chime.feel}", title = "Choose the sound") { openSound() }
        }
        Line()
        Toggle("Say the next set", "\"Set 3. 60 kilos, 6 reps.\"", voiceOn) { vm.setHeadphoneVoice(it) }
    }
    Heading("If another app is open")
    Group {
        Choice("Show a banner", "The next set, on top for 20 seconds", after == AfterRest.BANNER) { vm.setAfterRest(AfterRest.BANNER) }
        Line()
        Choice("Open Spotter (beta)", "By itself, except during calls", after == AfterRest.OPEN) { vm.setAfterRest(AfterRest.OPEN) }
        Line()
        Choice("Nothing on screen", "Vibration, notification and headphones", after == AfterRest.ALERT) { vm.setAfterRest(AfterRest.ALERT) }
    }
    if (after != AfterRest.ALERT && !allowed) FilledTonalButton({
        context.startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, "package:${context.packageName}".toUri()))
    }, Modifier.fillMaxWidth()) { Text("Allow display over other apps") }
}

@Composable
private fun SoundPage(vm: SettingsViewModel) {
    val context = LocalContext.current
    val chime by vm.chime.collectAsStateWithLifecycle()
    Text("Tap to hear it. Without headphones it plays on the phone here, but never during a workout.",
        color = Muted, style = MaterialTheme.typography.bodyMedium)
    Group {
        Chime.entries.forEachIndexed { n, it ->
            if (n > 0) Line()
            Choice(it.label, it.feel, it == chime) { vm.setChime(context.applicationContext, it) }
        }
    }
}

@Composable
private fun DataPage(onExport: () -> Unit) {
    Group {
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Your workouts are stored on this phone. Export them to keep a copy or open them in a spreadsheet.",
                style = MaterialTheme.typography.bodyLarge)
            Button(onExport, Modifier.fillMaxWidth()) { Text("Export everything as CSV") }
        }
    }
}

@Composable
private fun AboutPage() {
    Text("Records use the Epley estimate: weight × (1 + reps / 30). Warm-ups and sets over 12 reps never count as records.",
        style = MaterialTheme.typography.bodyMedium, color = Muted)
    Evidence()
    Text("Exercise data from free-exercise-db (public domain).", style = MaterialTheme.typography.bodySmall, color = Muted)
}

// --- building blocks -----------------------------------------------------

@Composable
private fun Heading(text: String) =
    Text(text, color = Muted, style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(start = 4.dp, top = 8.dp))

@Composable
private fun Group(content: @Composable ColumnScope.() -> Unit) =
    Surface(color = Panel, shape = MaterialTheme.shapes.large, modifier = Modifier.fillMaxWidth()) { Column(content = content) }

@Composable
private fun Line() = HorizontalDivider(Modifier.padding(horizontal = 18.dp), color = Paper.copy(alpha = .07f))

@Composable
private fun RowScope.Words(title: String, detail: String) = Column(Modifier.weight(1f)) {
    Text(title, style = MaterialTheme.typography.bodyLarge)
    Text(detail, style = MaterialTheme.typography.bodyMedium, color = Muted)
}

@Composable
private fun Link(page: Page, detail: String, open: (Page) -> Unit) = Link(page, detail, page.title, open)

@Composable
private fun Link(page: Page, detail: String, title: String, open: (Page) -> Unit) = Row(
    Modifier.fillMaxWidth().clickable { open(page) }.padding(horizontal = 16.dp, vertical = 14.dp),
    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp),
) {
    Box(Modifier.size(42.dp).clip(MaterialTheme.shapes.small).background(page.tint.copy(alpha = .16f)), Alignment.Center) {
        Icon(page.icon, null, tint = page.tint)
    }
    Words(title, detail)
    Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, null, tint = Muted)
}

@Composable
private fun Toggle(title: String, detail: String, on: Boolean, onChange: (Boolean) -> Unit) = Row(
    Modifier.fillMaxWidth().toggleable(on, role = Role.Switch, onValueChange = onChange).padding(horizontal = 18.dp, vertical = 14.dp),
    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp),
) {
    Words(title, detail)
    Switch(on, null)
}

@Composable
private fun Choice(title: String, detail: String, picked: Boolean, onPick: () -> Unit) = Row(
    Modifier.fillMaxWidth().selectable(picked, role = Role.RadioButton, onClick = onPick).padding(horizontal = 18.dp, vertical = 13.dp),
    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp),
) {
    Words(title, detail)
    RadioButton(picked, null)
}
