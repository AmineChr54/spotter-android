package com.amine.anvil

import android.Manifest
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.Surface
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.Alignment
import com.amine.anvil.ui.theme.*
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import androidx.navigation.NavType
import com.amine.anvil.ui.history.HistoryScreen
import com.amine.anvil.ui.history.HistoryViewModel
import com.amine.anvil.ui.library.LibraryScreen
import com.amine.anvil.ui.library.LibraryViewModel
import com.amine.anvil.ui.prs.PrScreen
import com.amine.anvil.ui.prs.PrViewModel
import com.amine.anvil.ui.session.ExercisePickerSheet
import com.amine.anvil.ui.session.PrDialog
import com.amine.anvil.ui.session.SessionScreen
import com.amine.anvil.ui.session.SessionViewModel
import com.amine.anvil.ui.session.SetInputSheet
import com.amine.anvil.ui.settings.SettingsScreen
import com.amine.anvil.ui.settings.SettingsViewModel
import com.amine.anvil.ui.theme.AnvilTheme
import com.amine.anvil.ui.today.TodayScreen
import com.amine.anvil.ui.today.TodayViewModel
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.first

class MainActivity : ComponentActivity() {

    private var widgetRequest by mutableStateOf(0L)

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        if (intent.action == "anvil.TRAIN") widgetRequest = System.nanoTime()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (savedInstanceState == null && intent.action == "anvil.TRAIN") widgetRequest = System.nanoTime()
        setContent {
            AnvilTheme {
                AnvilRoot(widgetRequest)
            }
        }
    }
}

private sealed class Tab(val route: String, val label: String, val icon: ImageVector) {
    data object Today : Tab("today", "Train", Icons.Outlined.Home)
    data object Records : Tab("records", "Progress", Icons.Outlined.Insights)
    data object History : Tab("history", "History", Icons.Outlined.History)
    data object Library : Tab("library", "Library", Icons.Outlined.FitnessCenter)
    data object Settings : Tab("settings", "Settings", Icons.Outlined.Tune)
}

private val TABS = listOf(Tab.Today, Tab.Records, Tab.History, Tab.Library, Tab.Settings)

@Composable
private fun AnvilRoot(widgetRequest: Long) {
    val nav = rememberNavController()
    val backStack by nav.currentBackStackEntryAsState()
    val currentRoute = backStack?.destination?.route
    val inSession = currentRoute?.startsWith("session/") == true
    val app = LocalContext.current.applicationContext as AnvilApp
    LaunchedEffect(widgetRequest) {
        if (widgetRequest != 0L) app.repository.activeWorkout().first().let { active ->
            // Asks the controller, because the composed route is still empty right after a cold start.
            if (nav.currentDestination?.route?.startsWith("session/") != true) nav.popBackStack(Tab.Today.route, inclusive = false)
            active?.let { nav.openSession(it.id) }
        }
    }
    val snackbars = remember { SnackbarHostState() }

    Scaffold(
        bottomBar = {
            if (!inSession) {
                Row(Modifier.fillMaxWidth().navigationBarsPadding().padding(vertical=9.dp)) {
                    TABS.forEach { tab ->
                        val selected=currentRoute==tab.route
                        val tint=if(selected) Fire else Muted
                        Column(Modifier.weight(1f).clickable { nav.navigateToTab(tab.route) }.padding(vertical=5.dp),
                            horizontalAlignment=Alignment.CenterHorizontally) {
                            Icon(tab.icon,tab.label,tint=tint,modifier=Modifier.size(22.dp))
                            Text(tab.label,color=tint,fontFamily=Sans,fontSize=11.sp)
                        }
                    }
                }
            }
        },
        snackbarHost = { SnackbarHost(snackbars) },
    ) { padding ->
        NavHost(
            navController = nav,
            startDestination = Tab.Today.route,
        ) {
            composable(Tab.Today.route) {
                val vm: TodayViewModel = viewModel(factory = TodayViewModel.factory())
                val state by vm.state.collectAsStateWithLifecycle()
                TabContent(padding) {
                TodayScreen(
                    state = state,
                    onPick = { day, short -> vm.start(day, short) { id -> nav.openSession(id) } },
                    onResume = { id -> nav.openSession(id) },
                    onOpenRecord = { nav.navigateToTab(Tab.Records.route) },
                    onHistory = { nav.navigateToTab(Tab.History.route) },
                    onCancel = { vm.cancel(app) },
                )
                }
            }

            composable(Tab.Records.route) {
                val vm: PrViewModel = viewModel(factory = PrViewModel.factory())
                val state by vm.state.collectAsStateWithLifecycle()
                val detail by vm.detail.collectAsStateWithLifecycle()
                TabContent(padding) {
                    PrScreen(state = state, detail = detail, onSelect = vm::select) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            com.amine.anvil.ui.weight.BodyWeightCard()
                            com.amine.anvil.ui.prs.ProgressCards()
                            com.amine.anvil.ui.food.FoodCard()
                        }
                    }
                }
            }

            composable(Tab.History.route) {
                val vm: HistoryViewModel = viewModel(factory = HistoryViewModel.factory())
                val sessions by vm.history.collectAsStateWithLifecycle()
                TabContent(padding) { HistoryScreen(sessions, vm) }
            }

            composable(Tab.Library.route) {
                val vm: LibraryViewModel = viewModel(factory = LibraryViewModel.factory())
                val exercises by vm.exercises.collectAsStateWithLifecycle()
                TabContent(padding) {
                LibraryScreen(
                    exercises = exercises,
                    onToggleDay = vm::toggleDay,
                    onToggleHidden = vm::toggleHidden,
                    onTogglePinned = vm::togglePinned,
                    onCreate = vm::addCustom,
                )
                }
            }

            composable(Tab.Settings.route) {
                val vm: SettingsViewModel = viewModel(factory = SettingsViewModel.factory())
                val rest by vm.restSeconds.collectAsStateWithLifecycle()
                val auto by vm.autoStartRest.collectAsStateWithLifecycle()
                val chime by vm.headphoneChime.collectAsStateWithLifecycle()
                val voice by vm.headphoneVoice.collectAsStateWithLifecycle()
                val afterRest by vm.afterRest.collectAsStateWithLifecycle()
                val keepOn by vm.keepScreenOn.collectAsStateWithLifecycle()
                val context = LocalContext.current
                val scope = rememberCoroutineScope()
                TabContent(padding) {
                SettingsScreen(
                    restSeconds = rest,
                    autoStartRest = auto,
                    keepScreenOn = keepOn,
                    headphoneChime = chime,
                    headphoneVoice = voice,
                    afterRest = afterRest,
                    onSetRest = { vm.setRest(it) },
                    onSetAutoStart = { vm.setAutoStart(it) },
                    onSetKeepScreenOn = { vm.setKeepScreenOn(it) },
                    onSetHeadphoneChime = { vm.setHeadphoneChime(it) },
                    onSetHeadphoneVoice = { vm.setHeadphoneVoice(it) },
                    onSetAfterRest = { vm.setAfterRest(it) },
                    onExport = {
                        vm.exportCsv { csv ->
                            val share = Intent(Intent.ACTION_SEND).apply {
                                type = "text/csv"
                                putExtra(Intent.EXTRA_TEXT, csv)
                                putExtra(Intent.EXTRA_SUBJECT, "Spotter training log")
                            }
                            context.startActivity(Intent.createChooser(share, "Export training log"))
                            scope.launch { snackbars.showSnackbar("Log exported") }
                        }
                    },
                )
                }
            }

            composable(
                route = "session/{workoutId}",
                arguments = listOf(navArgument("workoutId") { type = NavType.LongType }),
            ) { entry ->
                val workoutId = entry.arguments?.getLong("workoutId") ?: return@composable
                SessionRoute(workoutId = workoutId, onExit = { nav.popBackStack(Tab.Today.route, inclusive = false) })
            }
        }
    }
}

/**
 * Tab screens sit inside the outer Scaffold's insets. The session route
 * deliberately does not, because it runs its own Scaffold and would otherwise
 * pad the status bar twice.
 */
@Composable
private fun TabContent(padding: PaddingValues, content: @Composable () -> Unit) {
    Box(Modifier.padding(padding)) { content() }
}

@Composable
private fun SessionRoute(workoutId: Long, onExit: () -> Unit) {
    val vm: SessionViewModel = viewModel(factory = SessionViewModel.factory(workoutId))
    val state by vm.state.collectAsStateWithLifecycle()
    val rest by vm.rest.collectAsStateWithLifecycle()
    val draft by vm.draft.collectAsStateWithLifecycle()
    val celebration by vm.celebration.collectAsStateWithLifecycle()
    val dayOptions by vm.pickerOptions.collectAsStateWithLifecycle()
    val allOptions by vm.allExercises.collectAsStateWithLifecycle()
    val keepScreenOn by vm.keepScreenOn.collectAsStateWithLifecycle()
    val checkedIn by vm.checkedIn.collectAsStateWithLifecycle()
    val removed by vm.removed.collectAsStateWithLifecycle()

    var showPicker by remember { mutableStateOf(false) }

    // The rest timer is useless if the notification never arrives, so the
    // permission is asked for once, on the screen where it makes sense.
    val context = LocalContext.current
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted -> if (granted) (context.applicationContext as AnvilApp).refreshClock() }
    LaunchedEffect(Unit) {
        if (ContextCompat.checkSelfPermission(
                context, Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    KeepScreenOn(enabled = keepScreenOn)

    SessionScreen(
        state = state,
        rest = rest,
        checkedIn = checkedIn,
        onCheckin = vm::saveCheckin,
        onVariant = vm::chooseVariant,
        onStrictPullups = vm::setStrictPullups,
        onAddExercise = { showPicker = true },
        onAddSet = vm::openDraft,
        onDeleteSet = vm::deleteSet,
        onEditSet = vm::editSet,
        onSkip = vm::skipLift,
        onUnskip = vm::unskipLift,
        onLater = vm::putOffLift,
        onStartRest = { vm.startRest() },
        onAdjustRest = vm::adjustRest,
        onStopRest = vm::stopRest,
        onFinish = { vm.finish(onExit) },
        onCancel = { vm.discard(onExit) },
        removed = removed,
        onUndo = vm::undoSet,
        onRestore = vm::restoreSet,
        onForget = vm::forgetRemoved,
        onBack = onExit,
    )

    if (showPicker) {
        ExercisePickerSheet(
            dayLabel = state.dayType.label,
            dayOptions = dayOptions,
            allOptions = allOptions.filterNot { it.isHidden },
            onPick = { id ->
                showPicker = false
                vm.addExercise(id)
            },
            onDismiss = { showPicker = false },
        )
    }

    draft?.let { current ->
        val exercise = allOptions.firstOrNull { it.id == current.exerciseId }
        if (exercise != null) {
            SetInputSheet(
                draft = current,
                exercise = exercise,
                onChange = vm::updateDraft,
                onCommit = vm::commitDraft,
                onDismiss = vm::dismissDraft,
            )
        }
    }

    celebration?.let {
        PrDialog(celebration = it, onDismiss = vm::dismissCelebration)
    }
}

@Composable
private fun KeepScreenOn(enabled: Boolean) {
    val view = LocalView.current
    DisposableEffect(enabled) {
        val window = (view.context as? ComponentActivity)?.window
        if (enabled) window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        onDispose { window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON) }
    }
}

/** One workout screen at most, always directly above the Train tab. */
private fun NavHostController.openSession(id: Long) = navigate("session/$id") {
    popUpTo(graph.findStartDestination().id)
    launchSingleTop = true
}

private fun NavHostController.navigateToTab(route: String) {
    navigate(route) {
        popUpTo(graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}
