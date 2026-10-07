package com.arun.ammaroutine

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate


data class WorkoutUiState(
    val loading: Boolean = false,
    val error: String? = null,
    val sessionId: Long = 0,
    val sessionType: String = SessionTypes.MORNING,
    val records: List<WorkoutExerciseRecordEntity> = emptyList(),
    val currentIndex: Int = 0,
    val resumedExisting: Boolean = false,
    val completed: Boolean = false,
    val startedAt: Long = 0L,
    val completedAt: Long? = null
)

data class SessionDetail(
    val session: WorkoutSessionEntity,
    val records: List<WorkoutExerciseRecordEntity>
)

data class DayHistoryUi(
    val date: String,
    val morning: SessionDetail? = null,
    val evening: SessionDetail? = null
)

class AppViewModel(
    private val db: AppDatabase,
    private val prefsRepository: PreferencesRepository
) : ViewModel() {
    private val exerciseDao = db.exerciseDao()
    private val workoutDao = db.workoutDao()

    val prefs = prefsRepository.prefs.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        AppPreferences()
    )

    val exercises = exerciseDao.observeAdminExercises().stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        emptyList()
    )

    val sessions = workoutDao.observeSessions().stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        emptyList()
    )

    private val _workout = MutableStateFlow<WorkoutUiState?>(null)
    val workout: StateFlow<WorkoutUiState?> = _workout.asStateFlow()

    private val _selectedDay = MutableStateFlow<DayHistoryUi?>(null)
    val selectedDay: StateFlow<DayHistoryUi?> = _selectedDay.asStateFlow()

    init {
        viewModelScope.launch {
            if (exerciseDao.totalCount() == 0) {
                exerciseDao.insertAll(InitialExercises.items)
            }
        }
    }

    fun saveProfile(name: String, age: Int, photoPath: String?) {
        viewModelScope.launch { prefsRepository.saveProfile(name, age, photoPath) }
    }

    fun setOnboardingComplete(value: Boolean = true) {
        viewModelScope.launch { prefsRepository.setOnboardingComplete(value) }
    }

    fun setAuthEnabled(value: Boolean) {
        viewModelScope.launch { prefsRepository.setAuthEnabled(value) }
    }

    fun saveExercise(exercise: ExerciseEntity, onSaved: (() -> Unit)? = null) {
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            if (exercise.id == 0L) {
                val order = if (exercise.orderIndex > 0) exercise.orderIndex else exerciseDao.maxOrder(exercise.sessionType) + 1
                exerciseDao.insert(exercise.copy(orderIndex = order, createdAt = now, updatedAt = now))
            } else {
                exerciseDao.update(exercise.copy(updatedAt = now))
            }
            onSaved?.invoke()
        }
    }

    fun setExerciseActive(exercise: ExerciseEntity, active: Boolean) {
        viewModelScope.launch { exerciseDao.setActive(exercise.id, active, System.currentTimeMillis()) }
    }

    fun deleteExercise(id: Long, onDeleted: (() -> Unit)? = null) {
        viewModelScope.launch {
            exerciseDao.softDelete(id, System.currentTimeMillis())
            onDeleted?.invoke()
        }
    }

    fun moveExercise(exercise: ExerciseEntity, direction: Int) {
        viewModelScope.launch {
            val sameSession = exercises.value
                .filter { it.sessionType == exercise.sessionType && !it.deleted }
                .sortedWith(compareBy<ExerciseEntity> { it.orderIndex }.thenBy { it.id })
            val index = sameSession.indexOfFirst { it.id == exercise.id }
            if (index < 0) return@launch
            val targetIndex = index + direction
            if (targetIndex !in sameSession.indices) return@launch
            exerciseDao.swapOrder(sameSession[index], sameSession[targetIndex])
        }
    }

    suspend fun nextOrder(sessionType: String): Int = exerciseDao.maxOrder(sessionType) + 1

    private fun today(): String = LocalDate.now().toString()

    fun openWorkout(sessionType: String) {
        viewModelScope.launch {
            _workout.value = WorkoutUiState(loading = true, sessionType = sessionType)
            val date = today()
            if (sessionType == SessionTypes.EVENING) {
                val morning = workoutDao.sessionFor(date, SessionTypes.MORNING)
                if (morning?.status != WorkoutStatuses.COMPLETED) {
                    _workout.value = WorkoutUiState(
                        sessionType = sessionType,
                        error = "Complete your morning routine first."
                    )
                    return@launch
                }
            }

            val existing = workoutDao.sessionFor(date, sessionType)
            val session = if (existing != null) {
                existing
            } else {
                val activeExercises = exerciseDao.activeForSession(sessionType)
                if (activeExercises.isEmpty()) {
                    _workout.value = WorkoutUiState(
                        sessionType = sessionType,
                        error = "No active exercises are configured for this routine."
                    )
                    return@launch
                }
                val id = workoutDao.createSessionWithSnapshots(
                    WorkoutSessionEntity(
                        date = date,
                        sessionType = sessionType,
                        startTime = System.currentTimeMillis()
                    ),
                    activeExercises
                )
                workoutDao.sessionById(id)!!
            }

            val records = workoutDao.recordsFor(session.id)
            val firstIncomplete = records.indexOfFirst { !it.completed }
            val currentIndex = when {
                records.isEmpty() -> 0
                firstIncomplete >= 0 -> firstIncomplete
                else -> records.lastIndex
            }
            _workout.value = WorkoutUiState(
                sessionId = session.id,
                sessionType = sessionType,
                records = records,
                currentIndex = currentIndex,
                resumedExisting = existing != null && existing.status != WorkoutStatuses.COMPLETED && records.any { it.completed },
                completed = session.status == WorkoutStatuses.COMPLETED,
                startedAt = session.startTime,
                completedAt = session.completionTime
            )
        }
    }

    fun setWorkoutIndex(index: Int) {
        val current = _workout.value ?: return
        if (index in current.records.indices) _workout.value = current.copy(currentIndex = index)
    }

    fun completeCurrentExercise() {
        viewModelScope.launch {
            val state = _workout.value ?: return@launch
            if (state.records.isEmpty() || state.completed) return@launch
            val record = state.records[state.currentIndex]
            if (!record.completed) {
                workoutDao.updateRecord(record.copy(completed = true, completedAt = System.currentTimeMillis()))
            }
            val updated = workoutDao.recordsFor(state.sessionId)
            val nextIncomplete = updated.indexOfFirst { !it.completed }
            if (nextIncomplete == -1) {
                val session = workoutDao.sessionById(state.sessionId) ?: return@launch
                val finishedAt = System.currentTimeMillis()
                workoutDao.updateSession(
                    session.copy(status = WorkoutStatuses.COMPLETED, completionTime = finishedAt)
                )
                _workout.value = state.copy(
                    records = updated,
                    currentIndex = updated.lastIndex.coerceAtLeast(0),
                    completed = true,
                    completedAt = finishedAt,
                    resumedExisting = false
                )
            } else {
                _workout.value = state.copy(
                    records = updated,
                    currentIndex = nextIncomplete,
                    resumedExisting = false
                )
            }
        }
    }

    fun restartWorkout() {
        viewModelScope.launch {
            val state = _workout.value ?: return@launch
            if (state.sessionId != 0L) workoutDao.deleteSession(state.sessionId)
            _workout.value = null
            openWorkout(state.sessionType)
        }
    }

    fun clearWorkout() {
        _workout.value = null
    }

    fun loadDayHistory(date: String) {
        viewModelScope.launch {
            suspend fun detail(type: String): SessionDetail? {
                val session = workoutDao.sessionFor(date, type) ?: return null
                return SessionDetail(session, workoutDao.recordsFor(session.id))
            }
            _selectedDay.value = DayHistoryUi(
                date = date,
                morning = detail(SessionTypes.MORNING),
                evening = detail(SessionTypes.EVENING)
            )
        }
    }

    fun clearSelectedDay() {
        _selectedDay.value = null
    }
}

class AppViewModelFactory(
    private val db: AppDatabase,
    private val prefsRepository: PreferencesRepository
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(AppViewModel::class.java)) {
            return AppViewModel(db, prefsRepository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
    }
}
