package com.amine.anvil.ui.session

import com.amine.anvil.domain.Target

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.amine.anvil.AnvilApp
import com.amine.anvil.data.Repository
import com.amine.anvil.data.db.ExerciseEntity
import com.amine.anvil.data.db.SetEntity
import com.amine.anvil.data.prefs.SettingsStore
import com.amine.anvil.domain.*
import com.amine.anvil.domain.OneRepMax
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/** One exercise inside the running session, with its sets. */
data class SessionExercise(
    val exercise: ExerciseEntity,
    val sets: List<SetEntity>,
    val lift: Lift? = null,
    val previous: List<SetEntity> = emptyList(),
    val prescription: Prescription? = null,
) {
    val workingSets: List<SetEntity> get() = sets.filter { !it.isWarmup }
    val next: Target? get() = prescription?.targets?.getOrNull(workingSets.size)
    val bestE1rmToday: Double get() = sets.maxOfOrNull { it.e1rm } ?: 0.0
}

/** Transient banner shown after a set beats the all-time best. */
data class PrCelebration(
    val exerciseName: String,
    val e1rm: Double,
    val weightKg: Double,
    val reps: Int,
    val previousBest: Double,
)

data class SessionState(
    val workoutId: Long = 0,
    val dayType: DayType = DayType.UPPER,
    val startedAt: Long = 0,
    val exercises: List<SessionExercise> = emptyList(),
    val loaded: Boolean = false,
    val short: Boolean = false,
    val stage: String = "",
    val strictPullups: Boolean = true,
    /** Slot and name of every lift skipped today. */
    val skipped: List<Pair<String, String>> = emptyList(),
    /** Finished or deleted, so there is nothing left to show here. */
    val over: Boolean = false,
) {
    val totalSets: Int get() = exercises.sumOf { it.workingSets.size }
    val volumeKg: Double
        get() = exercises.sumOf { ex -> ex.sets.sumOf { it.weightKg * it.reps } }
}

/** Pre-filled inputs for the exercise sheet, seeded from your last session. */
data class SetDraft(
    val exerciseId: String,
    val weightKg: Double,
    val reps: Int,
    val isWarmup: Boolean = false,
    val lastTimeLabel: String? = null,
    val rir: Int? = null,
    val assisted: Boolean = false,
    val title: String? = null,
    /** The logged set being corrected, or null for a new one. */
    val editing: SetEntity? = null,
)

class SessionViewModel(
    app: Application,
    private val repo: Repository,
    private val settings: SettingsStore,
    private val workoutId: Long,
) : AndroidViewModel(app) {

    private val _rest = MutableStateFlow(RestState())
    val rest: StateFlow<RestState> = _rest.asStateFlow()

    private val _celebration = MutableStateFlow<PrCelebration?>(null)
    val celebration: StateFlow<PrCelebration?> = _celebration.asStateFlow()

    private val _draft = MutableStateFlow<SetDraft?>(null)
    val draft: StateFlow<SetDraft?> = _draft.asStateFlow()

    private val prior = mutableMapOf<String, List<SetEntity>>()
    private var tickJob: Job? = null
    private val timerPrefs = app.getSharedPreferences("rest",0)
    init {
        if (timerPrefs.getLong("workout",-1L) == workoutId) {
            val end = timerPrefs.getLong("end",0L)
            if (end > System.currentTimeMillis()) {
                _rest.value = RestState(end,timerPrefs.getInt("duration",0),remainingFrom(end))
                tick()
            }
        }
    }

    private fun storeRest(end: Long, duration: Int) {
        timerPrefs.edit().putLong("workout",workoutId).putLong("end",end).putInt("duration",duration).apply()
        RestAlarm.schedule(getApplication(),end)
    }

    val restSeconds: StateFlow<Int> = settings.restSeconds
        .stateIn(viewModelScope, SharingStarted.Eagerly, SettingsStore.DEFAULT_REST_SECONDS)

    val keepScreenOn: StateFlow<Boolean> = settings.keepScreenOn
        .stateIn(viewModelScope, SharingStarted.Eagerly, true)

    /** Starts as true so the question does not flash up while loading. */
    val checkedIn: StateFlow<Boolean> = repo.checkins().map { all -> all.any { it.workoutId == workoutId } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), true)

    fun saveCheckin(entry: com.amine.anvil.data.db.CheckinEntity) { viewModelScope.launch { repo.saveCheckin(entry) } }

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val state: StateFlow<SessionState> = combine(
        repo.workout(workoutId),
        repo.setsForWorkout(workoutId),
        repo.allExercises(), settings.style, repo.coaching(),
    ) { workout, sets, library, (swaps, strict), coach ->
        if (workout == null) return@combine SessionState(loaded = true, over = true)
        val byId = library.associateBy { it.id }
        val day = DayType.from(workout.dayType)
        val short = workout.note?.contains("short") == true
        val plan = coach.plan(day, short, swaps, sets, workout.note?.contains("intro") ?: coach.intro, strict)
        val skipped = skippedSlots(workout.note)
        val lifts = plan.arrange(workout.note, sets).associateBy { it.lift.id }
        val grouped = sets.groupBy { it.exerciseId }
        val ordered = lifts.keys + grouped.keys
        SessionState(
            short = short, stage = coach.stage, over = workout.finishedAt != null,
            skipped = plan.filter { it.lift.slot in skipped }.map { it.lift.slot to it.lift.title },
            workoutId = workout.id, strictPullups = strict,
            dayType = DayType.from(workout.dayType),
            startedAt = workout.startedAt,
            exercises = ordered.mapNotNull { id ->
                val previous = lifts[id]?.previous ?: prior.getOrPut(id) {
                    repo.previousWork(id, if (id == BENCH && day in DayType.rotation) day.name else null)
                }
                byId[id]?.let { SessionExercise(it, grouped[id].orEmpty(), lifts[id]?.lift, previous, lifts[id]) }
            },
            loaded = true,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SessionState())

    /** Exercises offered for this day. Already-added ones stay, so you can
     * jump back to one you paused halfway through. */
    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val pickerOptions: StateFlow<List<ExerciseEntity>> = repo.workout(workoutId)
        .flatMapLatest { workout ->
            repo.exercisesForDay(workout?.let { DayType.from(it.dayType) } ?: DayType.UPPER)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val allExercises: StateFlow<List<ExerciseEntity>> = repo.allExercises()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    // --- drafting a set --------------------------------------------------

    /**
     * Opens the input sheet pre-filled with last session's numbers, so the
     * common case (same again) is a single tap.
     */
    fun openDraft(exerciseId: String) {
        viewModelScope.launch {
            val exercise = repo.exercise(exerciseId) ?: return@launch
            val here = state.value.exercises.firstOrNull { it.exercise.id == exerciseId }
            val last = here?.workingSets?.lastOrNull()
            val past = here?.previous ?: repo.previousWork(exerciseId, null)
            val target = here?.next
            val base = startingLoad(exerciseId) ?: if (exercise.equipment == "body only") 0.0 else if (exercise.perHand) 10.0 else 20.0
            _draft.value = SetDraft(
                exerciseId = exerciseId,
                weightKg = target?.kg ?: last?.weightKg ?: past.firstOrNull()?.weightKg ?: base,
                reps = target?.reps ?: last?.reps ?: past.firstOrNull()?.reps ?: 8,
                assisted = target?.assisted ?: last?.assisted ?: past.firstOrNull()?.assisted ?: false,
                title = here?.lift?.title,
                lastTimeLabel = target?.let { "Goal  ${it.label(exercise.perHand)}" }
                    ?: past.firstOrNull()?.let { "Last  ${it.weightKg.formatKg()} kg × ${it.reps}" }
            )
        }
    }

    fun editSet(id: Long) {
        val entry = state.value.exercises.firstOrNull { e -> e.sets.any { it.id == id } } ?: return
        val set = entry.sets.first { it.id == id }
        _draft.value = SetDraft(set.exerciseId, set.weightKg, set.reps, set.isWarmup, "Edit set", set.rir, set.assisted, entry.lift?.title, set)
    }

    fun updateDraft(transform: (SetDraft) -> SetDraft) {
        _draft.value = _draft.value?.let(transform)
    }

    fun dismissDraft() {
        _draft.value = null
    }

    fun commitDraft() {
        val draft = _draft.value ?: return
        _draft.value = null
        _removed.value = null
        draft.editing?.let { old ->
            viewModelScope.launch {
                repo.updateSet(old.copy(weightKg = draft.weightKg, reps = draft.reps, isWarmup = draft.isWarmup,
                    rir = if (draft.isWarmup) null else draft.rir, assisted = draft.assisted))
            }
            return
        }
        viewModelScope.launch {
            val result = repo.logSet(
                workoutId = workoutId,
                exerciseId = draft.exerciseId,
                weightKg = draft.weightKg,
                reps = draft.reps,
                isWarmup = draft.isWarmup,
                rir = draft.rir,
                assisted = draft.assisted,
            )
            if (result.isPersonalRecord && result.previousBest > 0) {
                val name = repo.exercise(draft.exerciseId)?.name ?: "That lift"
                _celebration.value = PrCelebration(
                    exerciseName = name,
                    e1rm = result.e1rm,
                    weightKg = draft.weightKg,
                    reps = draft.reps,
                    previousBest = result.previousBest,
                )
            }
            if (!draft.isWarmup && settings.autoStartRest.first()) {
                startRest(state.value.exercises.find { it.exercise.id == draft.exerciseId }?.lift?.rest)
            }
        }
    }

    fun dismissCelebration() {
        _celebration.value = null
    }

    /** The set removed last, kept until the next change so it can come back. */
    private val _removed = MutableStateFlow<SetEntity?>(null)
    val removed: StateFlow<SetEntity?> = _removed.asStateFlow()

    fun deleteSet(id: Long) {
        val set = state.value.exercises.flatMap { it.sets }.firstOrNull { it.id == id } ?: return
        viewModelScope.launch {
            repo.deleteSet(id)
            _removed.value = set
        }
    }

    /** Takes back the set logged last, together with the rest it started. */
    fun undoSet() {
        val last = state.value.exercises.flatMap { it.sets }.maxByOrNull { it.id } ?: return
        stopRest()
        deleteSet(last.id)
    }

    fun restoreSet() {
        val set = _removed.value ?: return
        _removed.value = null
        viewModelScope.launch { repo.restoreSet(set) }
    }

    fun forgetRemoved() { _removed.value = null }

    /** Sets already logged today move along, so a late correction costs one tap. */
    fun chooseVariant(slot: String, id: String) {
        val from = state.value.exercises.firstOrNull { it.lift?.slot == slot && it.sets.isNotEmpty() }?.exercise?.id
        viewModelScope.launch {
            settings.chooseVariant(slot, id)
            if (from != null && from != id) repo.moveSets(workoutId, from, id)
        }
    }

    fun skipLift(slot: String) = change { skip(it, slot) }
    fun unskipLift(slot: String) = change { unskip(it, slot) }
    fun putOffLift(slot: String) = change { putOff(it, slot) }
    private fun change(edit: (String?) -> String) { viewModelScope.launch { repo.changeNote(workoutId, edit) } }

    fun setStrictPullups(value: Boolean) { viewModelScope.launch { settings.setStrictPullups(value) } }

    fun addExercise(exerciseId: String) = openDraft(exerciseId)

    // --- rest timer ------------------------------------------------------

    fun startRest(seconds: Int? = null) {
        viewModelScope.launch {
            val total = seconds ?: settings.restSeconds.first()
            val endsAt = System.currentTimeMillis() + total * 1000L
            RestAlarm.cancel(getApplication())
            storeRest(endsAt,total)
            _rest.value = RestState(endsAt, total, total)
            tick()
        }
    }

    fun adjustRest(deltaSeconds: Int) {
        val current = _rest.value
        val endsAt = current.endsAt ?: return
        val newEnd = endsAt + deltaSeconds * 1000L
        val newTotal = (current.totalSeconds + deltaSeconds).coerceAtLeast(5)
        storeRest(newEnd,newTotal)
        _rest.value = current.copy(
            endsAt = newEnd,
            totalSeconds = newTotal,
            remainingSeconds = remainingFrom(newEnd),
        )
    }

    fun stopRest() {
        tickJob?.cancel()
        timerPrefs.edit().clear().apply()
        _rest.value = RestState()
        RestAlarm.cancel(getApplication())
    }

    private fun tick() {
        tickJob?.cancel()
        tickJob = viewModelScope.launch {
            while (true) {
                val endsAt = _rest.value.endsAt ?: break
                val remaining = remainingFrom(endsAt)
                _rest.value = _rest.value.copy(remainingSeconds = remaining)
                if (remaining <= 0) break // RestReceiver does the alerting.
                delay(250)
            }
        }
    }

    private fun remainingFrom(endsAt: Long): Int =
        ((endsAt - System.currentTimeMillis()) / 1000.0).roundToInt().coerceAtLeast(0)

    // --- finishing -------------------------------------------------------

    fun finish(onDone: () -> Unit) {
        viewModelScope.launch {
            stopRest()
            repo.finishWorkout(workoutId)
            onDone()
        }
    }

    fun discard(onDone: () -> Unit) {
        viewModelScope.launch {
            stopRest()
            repo.discardWorkout(workoutId)
            onDone()
        }
    }

    override fun onCleared() {
        tickJob?.cancel()
        super.onCleared()
    }

    private fun fmt(value: Double): String =
        if (value == value.roundToInt().toDouble()) value.roundToInt().toString()
        else String.format("%.1f", value)

    companion object {
        fun factory(workoutId: Long) = viewModelFactory {
            initializer {
                val app = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as AnvilApp
                SessionViewModel(app, app.repository, app.settings, workoutId)
            }
        }

        /** Exposed so the UI can label the rule rather than hide it. */
        const val MAX_PR_REPS = OneRepMax.MAX_PR_REPS
    }
}
