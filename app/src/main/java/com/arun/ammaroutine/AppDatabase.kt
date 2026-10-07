package com.arun.ammaroutine

import android.content.Context
import androidx.room.*
import kotlinx.coroutines.flow.Flow

object SessionTypes {
    const val MORNING = "MORNING"
    const val EVENING = "EVENING"
}

object WorkoutStatuses {
    const val IN_PROGRESS = "IN_PROGRESS"
    const val COMPLETED = "COMPLETED"
}

@Entity(
    tableName = "exercises",
    indices = [Index(value = ["sessionType", "orderIndex"])]
)
data class ExerciseEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val sessionType: String,
    val orderIndex: Int,
    val repetitions: String? = null,
    val duration: String? = null,
    val purpose: String,
    val instructions: String = "",
    val imagePath: String? = null,
    val videoPath: String? = null,
    val active: Boolean = true,
    val deleted: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "workout_sessions",
    indices = [Index(value = ["date", "sessionType"], unique = true)]
)
data class WorkoutSessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val date: String,
    val sessionType: String,
    val startTime: Long,
    val completionTime: Long? = null,
    val status: String = WorkoutStatuses.IN_PROGRESS
)

@Entity(
    tableName = "workout_exercise_records",
    foreignKeys = [
        ForeignKey(
            entity = WorkoutSessionEntity::class,
            parentColumns = ["id"],
            childColumns = ["workoutSessionId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("workoutSessionId")]
)
data class WorkoutExerciseRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val workoutSessionId: Long,
    val exerciseId: Long?,
    val exerciseNameSnapshot: String,
    val repsSnapshot: String? = null,
    val durationSnapshot: String? = null,
    val purposeSnapshot: String,
    val instructionsSnapshot: String = "",
    val imagePathSnapshot: String? = null,
    val videoPathSnapshot: String? = null,
    val orderIndex: Int,
    val completed: Boolean = false,
    val completedAt: Long? = null
)

@Dao
interface ExerciseDao {
    @Query("SELECT * FROM exercises WHERE deleted = 0 ORDER BY sessionType, orderIndex, id")
    fun observeAdminExercises(): Flow<List<ExerciseEntity>>

    @Query("SELECT * FROM exercises WHERE deleted = 0 AND active = 1 AND sessionType = :sessionType ORDER BY orderIndex, id")
    suspend fun activeForSession(sessionType: String): List<ExerciseEntity>

    @Query("SELECT * FROM exercises WHERE id = :id LIMIT 1")
    suspend fun byId(id: Long): ExerciseEntity?

    @Query("SELECT COUNT(*) FROM exercises")
    suspend fun totalCount(): Int

    @Query("SELECT COALESCE(MAX(orderIndex), 0) FROM exercises WHERE deleted = 0 AND sessionType = :sessionType")
    suspend fun maxOrder(sessionType: String): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(exercise: ExerciseEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(exercises: List<ExerciseEntity>)

    @Update
    suspend fun update(exercise: ExerciseEntity)

    @Query("UPDATE exercises SET orderIndex = :orderIndex, updatedAt = :updatedAt WHERE id = :id")
    suspend fun updateOrder(id: Long, orderIndex: Int, updatedAt: Long)

    @Query("UPDATE exercises SET active = :active, updatedAt = :updatedAt WHERE id = :id")
    suspend fun setActive(id: Long, active: Boolean, updatedAt: Long)

    @Query("UPDATE exercises SET deleted = 1, active = 0, updatedAt = :updatedAt WHERE id = :id")
    suspend fun softDelete(id: Long, updatedAt: Long)

    @Transaction
    suspend fun swapOrder(first: ExerciseEntity, second: ExerciseEntity) {
        val now = System.currentTimeMillis()
        updateOrder(first.id, second.orderIndex, now)
        updateOrder(second.id, first.orderIndex, now)
    }
}

@Dao
interface WorkoutDao {
    @Query("SELECT * FROM workout_sessions ORDER BY date DESC, startTime DESC")
    fun observeSessions(): Flow<List<WorkoutSessionEntity>>

    @Query("SELECT * FROM workout_sessions WHERE date = :date AND sessionType = :sessionType LIMIT 1")
    suspend fun sessionFor(date: String, sessionType: String): WorkoutSessionEntity?

    @Query("SELECT * FROM workout_sessions WHERE id = :id LIMIT 1")
    suspend fun sessionById(id: Long): WorkoutSessionEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertSession(session: WorkoutSessionEntity): Long

    @Update
    suspend fun updateSession(session: WorkoutSessionEntity)

    @Query("DELETE FROM workout_sessions WHERE id = :id")
    suspend fun deleteSession(id: Long)

    @Insert
    suspend fun insertRecords(records: List<WorkoutExerciseRecordEntity>)

    @Query("SELECT * FROM workout_exercise_records WHERE workoutSessionId = :sessionId ORDER BY orderIndex, id")
    suspend fun recordsFor(sessionId: Long): List<WorkoutExerciseRecordEntity>

    @Update
    suspend fun updateRecord(record: WorkoutExerciseRecordEntity)

    @Transaction
    suspend fun createSessionWithSnapshots(
        session: WorkoutSessionEntity,
        exercises: List<ExerciseEntity>
    ): Long {
        val id = insertSession(session)
        val records = exercises.map {
            WorkoutExerciseRecordEntity(
                workoutSessionId = id,
                exerciseId = it.id,
                exerciseNameSnapshot = it.name,
                repsSnapshot = it.repetitions,
                durationSnapshot = it.duration,
                purposeSnapshot = it.purpose,
                instructionsSnapshot = it.instructions,
                imagePathSnapshot = it.imagePath,
                videoPathSnapshot = it.videoPath,
                orderIndex = it.orderIndex
            )
        }
        insertRecords(records)
        return id
    }
}

@Database(
    entities = [ExerciseEntity::class, WorkoutSessionEntity::class, WorkoutExerciseRecordEntity::class],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun exerciseDao(): ExerciseDao
    abstract fun workoutDao(): WorkoutDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun get(context: Context): AppDatabase = INSTANCE ?: synchronized(this) {
            INSTANCE ?: Room.databaseBuilder(
                context.applicationContext,
                AppDatabase::class.java,
                "amma_routine.db"
            ).build().also { INSTANCE = it }
        }
    }
}

object InitialExercises {
    val items = listOf(
        ExerciseEntity(name = "Ankle Pumps", sessionType = SessionTypes.MORNING, orderIndex = 1, repetitions = "20 each foot", purpose = "Improves circulation and helps with leg swelling"),
        ExerciseEntity(name = "Ankle Circles", sessionType = SessionTypes.MORNING, orderIndex = 2, repetitions = "10 each direction", purpose = "Maintains ankle mobility and reduces stiffness"),
        ExerciseEntity(name = "Seated Marching", sessionType = SessionTypes.MORNING, orderIndex = 3, repetitions = "10 each leg", purpose = "Improves hip and leg mobility"),
        ExerciseEntity(name = "Seated Knee Extension", sessionType = SessionTypes.MORNING, orderIndex = 4, repetitions = "8–10 each leg", purpose = "Strengthens thigh muscles that support the knee"),
        ExerciseEntity(name = "Seated Heel Raises", sessionType = SessionTypes.MORNING, orderIndex = 5, repetitions = "15 reps", purpose = "Activates calf muscles and supports circulation"),
        ExerciseEntity(name = "Seated Toe Raises", sessionType = SessionTypes.MORNING, orderIndex = 6, repetitions = "15 reps", purpose = "Strengthens lower-leg muscles and ankle control"),
        ExerciseEntity(name = "Elbow Bend & Straighten", sessionType = SessionTypes.MORNING, orderIndex = 7, repetitions = "10 each arm", purpose = "Maintains arm and elbow mobility"),
        ExerciseEntity(name = "Gentle Forward Arm Raise", sessionType = SessionTypes.MORNING, orderIndex = 8, repetitions = "8–10 reps", purpose = "Maintains shoulder mobility"),
        ExerciseEntity(name = "Hand Open & Close", sessionType = SessionTypes.MORNING, orderIndex = 9, repetitions = "15–20 reps", purpose = "Maintains hand/finger mobility"),
        ExerciseEntity(name = "Easy Walking", sessionType = SessionTypes.MORNING, orderIndex = 10, duration = "5–10 min", purpose = "General mobility, heart health and calorie burning"),

        ExerciseEntity(name = "Easy Walking", sessionType = SessionTypes.EVENING, orderIndex = 1, duration = "5–10 min", purpose = "Keeps the body active and improves circulation"),
        ExerciseEntity(name = "Sit-to-Stand from Chair", sessionType = SessionTypes.EVENING, orderIndex = 2, repetitions = "5–10 reps", purpose = "Strengthens thighs, hips and glutes; helps daily mobility"),
        ExerciseEntity(name = "Standing Heel Raises", sessionType = SessionTypes.EVENING, orderIndex = 3, repetitions = "10–15 reps", purpose = "Strengthens calves and improves circulation"),
        ExerciseEntity(name = "Standing Side Leg Raise", sessionType = SessionTypes.EVENING, orderIndex = 4, repetitions = "8–10 each side", purpose = "Strengthens hip muscles and improves walking stability"),
        ExerciseEntity(name = "Standing Backward Leg Raise", sessionType = SessionTypes.EVENING, orderIndex = 5, repetitions = "8–10 each leg", purpose = "Strengthens glutes and hips"),
        ExerciseEntity(name = "Supported Standing Balance", sessionType = SessionTypes.EVENING, orderIndex = 6, duration = "20–30 sec × 2", purpose = "Improves balance and reduces fall risk"),
        ExerciseEntity(name = "Ankle Pumps with Legs Elevated", sessionType = SessionTypes.EVENING, orderIndex = 7, repetitions = "20 each foot", purpose = "Helps circulation and swelling after the day’s activity")
    )
}
