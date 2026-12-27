package com.northfield.chronobeat.data.local

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Transaction
import com.northfield.chronobeat.domain.model.AiCaliberDiagnosis
import com.northfield.chronobeat.domain.model.PositionMeasurement
import com.northfield.chronobeat.domain.model.TimingSessionRecord
import com.northfield.chronobeat.domain.model.WatchPosition
import com.northfield.chronobeat.domain.model.WatchRecord
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

@Entity(tableName = "watches")
data class WatchEntity(
    @PrimaryKey val id: String,
    val name: String,
    val brand: String,
    val referenceNumber: String,
    val caliberName: String,
    val bph: Int,
    val liftAngleDeg: Double,
    val lastServiceDateText: String,
    val notes: String,
    val updatedAtMs: Long,
)

@Entity(tableName = "timing_sessions")
data class TimingSessionEntity(
    @PrimaryKey val id: String,
    val watchId: String,
    val watchName: String,
    val caliberName: String,
    val bph: Int,
    val liftAngleDeg: Double,
    val meanRateSecPerDay: Double,
    val positionalDeltaSecPerDay: Double,
    val maxBeatErrorMs: Double,
    val meanAmplitudeDeg: Double,
    val coscPassed: Boolean,
    val createdAtMs: Long,
)

@Entity(
    tableName = "position_runs",
    foreignKeys = [
        ForeignKey(
            entity = TimingSessionEntity::class,
            parentColumns = ["id"],
            childColumns = ["sessionId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("sessionId")],
)
data class PositionRunEntity(
    @PrimaryKey val id: String,
    val sessionId: String,
    val positionCode: String,
    val rateSecPerDay: Double,
    val beatErrorMs: Double,
    val amplitudeDeg: Double,
    val bph: Int,
    val signalQualityPct: Int,
    val durationSec: Int,
    val recordedAtMs: Long,
)

@Entity(tableName = "ai_triage_history")
data class AiTriageEntity(
    @PrimaryKey val id: String,
    val caliberGuess: String,
    val probableBph: Int,
    val recommendedLiftAngleDeg: Double,
    val coscToleranceText: String,
    val regulationAdvice: String,
    val confidenceLabel: String,
    val isLiveGemini: Boolean,
    val analyzedAtMs: Long,
)

@Dao
interface ChronoBeatDao {
    @Query("SELECT * FROM watches ORDER BY updatedAtMs DESC")
    fun observeWatches(): Flow<List<WatchEntity>>

    @Query("SELECT * FROM watches ORDER BY updatedAtMs DESC")
    suspend fun getWatchesOnce(): List<WatchEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertWatch(watch: WatchEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertWatches(watches: List<WatchEntity>)

    @Query("DELETE FROM watches WHERE id = :watchId")
    suspend fun deleteWatch(watchId: String)

    @Query("SELECT * FROM timing_sessions ORDER BY createdAtMs DESC")
    fun observeSessions(): Flow<List<TimingSessionEntity>>

    @Query("SELECT * FROM timing_sessions ORDER BY createdAtMs DESC")
    suspend fun getSessionsOnce(): List<TimingSessionEntity>

    @Query("SELECT * FROM position_runs ORDER BY recordedAtMs ASC")
    fun observeAllPositionRuns(): Flow<List<PositionRunEntity>>

    @Query("SELECT * FROM position_runs WHERE sessionId = :sessionId ORDER BY recordedAtMs ASC")
    suspend fun getRunsForSession(sessionId: String): List<PositionRunEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSession(session: TimingSessionEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPositionRuns(runs: List<PositionRunEntity>)

    @Transaction
    suspend fun saveSessionWithRuns(session: TimingSessionEntity, runs: List<PositionRunEntity>) {
        insertSession(session)
        insertPositionRuns(runs)
    }

    @Query("DELETE FROM timing_sessions WHERE id = :sessionId")
    suspend fun deleteSession(sessionId: String)

    @Query("SELECT * FROM ai_triage_history ORDER BY analyzedAtMs DESC LIMIT 20")
    fun observeAiHistory(): Flow<List<AiTriageEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAiTriage(entry: AiTriageEntity)
}

@Database(
    entities = [
        WatchEntity::class,
        TimingSessionEntity::class,
        PositionRunEntity::class,
        AiTriageEntity::class,
    ],
    version = 1,
    exportSchema = true,
)
abstract class ChronoBeatDatabase : RoomDatabase() {
    abstract fun chronoBeatDao(): ChronoBeatDao

    companion object {
        @Volatile
        private var instance: ChronoBeatDatabase? = null

        fun getInstance(context: Context): ChronoBeatDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    ChronoBeatDatabase::class.java,
                    "chronobeat.db",
                ).build().also { instance = it }
            }
    }
}

fun WatchEntity.toDomain(): WatchRecord = WatchRecord(
    id = id,
    name = name,
    brand = brand,
    referenceNumber = referenceNumber,
    caliberName = caliberName,
    bph = bph,
    liftAngleDeg = liftAngleDeg,
    lastServiceDateText = lastServiceDateText,
    notes = notes,
    updatedAtMs = updatedAtMs,
)

fun WatchRecord.toEntity(): WatchEntity = WatchEntity(
    id = id,
    name = name,
    brand = brand,
    referenceNumber = referenceNumber,
    caliberName = caliberName,
    bph = bph,
    liftAngleDeg = liftAngleDeg,
    lastServiceDateText = lastServiceDateText,
    notes = notes,
    updatedAtMs = updatedAtMs,
)

fun PositionRunEntity.toDomain(): PositionMeasurement = PositionMeasurement(
    position = WatchPosition.entries.firstOrNull { it.code == positionCode } ?: WatchPosition.DU,
    rateSecPerDay = rateSecPerDay,
    beatErrorMs = beatErrorMs,
    amplitudeDeg = amplitudeDeg,
    bph = bph,
    signalQualityPct = signalQualityPct,
    durationSec = durationSec,
    recordedAtMs = recordedAtMs,
)

fun AiTriageEntity.toDomain(): AiCaliberDiagnosis = AiCaliberDiagnosis(
    caliberGuess = caliberGuess,
    probableBph = probableBph,
    recommendedLiftAngleDeg = recommendedLiftAngleDeg,
    coscToleranceText = coscToleranceText,
    regulationAdvice = regulationAdvice,
    confidenceLabel = confidenceLabel,
    isLiveGemini = isLiveGemini,
    analyzedAtMs = analyzedAtMs,
)

fun Flow<List<TimingSessionEntity>>.combineWithRuns(
    runsFlow: Flow<List<PositionRunEntity>>,
): Flow<List<TimingSessionRecord>> =
    kotlinx.coroutines.flow.combine(this, runsFlow) { sessions, runs ->
        val bySession = runs.groupBy { it.sessionId }
        sessions.map { entity ->
            TimingSessionRecord(
                id = entity.id,
                watchId = entity.watchId,
                watchName = entity.watchName,
                caliberName = entity.caliberName,
                bph = entity.bph,
                liftAngleDeg = entity.liftAngleDeg,
                meanRateSecPerDay = entity.meanRateSecPerDay,
                positionalDeltaSecPerDay = entity.positionalDeltaSecPerDay,
                maxBeatErrorMs = entity.maxBeatErrorMs,
                meanAmplitudeDeg = entity.meanAmplitudeDeg,
                coscPassed = entity.coscPassed,
                positions = bySession[entity.id].orEmpty().map { it.toDomain() },
                createdAtMs = entity.createdAtMs,
            )
        }
    }

fun Flow<List<WatchEntity>>.mapToDomainWatches(): Flow<List<WatchRecord>> =
    map { list -> list.map { it.toDomain() } }
