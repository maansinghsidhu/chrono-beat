package com.northfield.chronobeat.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.northfield.chronobeat.domain.model.MicGainProfile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

private val Context.benchDataStore: DataStore<Preferences> by preferencesDataStore(name = "chronobeat_bench_prefs")

data class BenchPreferences(
    val selectedCaliberId: String = "nh35a",
    val liftAngleDeg: Double = 53.0,
    val manualBphOverride: Int? = null,
    val noiseGateThreshold: Float = 0.28f,
    val micGainProfile: MicGainProfile = MicGainProfile.INTERNAL_MIC,
    val dynamicColorEnabled: Boolean = false,
    val activeWatchId: String? = null,
    val debugProOverride: Boolean = false,
    val lastCloudSyncMs: Long = 0L,
    val widgetWatchName: String = "Bench Reference",
    val widgetSummaryLine: String = "+0.0 s/d · 0.0 ms",
    val widgetCoscReady: Boolean = false,
)

@OptIn(ExperimentalCoroutinesApi::class)
class BenchPreferencesRepository(private val context: Context) {

    private val writeDispatcher = Dispatchers.IO.limitedParallelism(1)

    private object Keys {
        val CALIBER_ID = stringPreferencesKey("selected_caliber_id")
        val LIFT_ANGLE = doublePreferencesKey("lift_angle_deg")
        val MANUAL_BPH = intPreferencesKey("manual_bph_override")
        val NOISE_GATE = floatPreferencesKey("noise_gate_threshold")
        val MIC_GAIN = stringPreferencesKey("mic_gain_profile")
        val DYNAMIC_COLOR = booleanPreferencesKey("dynamic_color_enabled")
        val ACTIVE_WATCH_ID = stringPreferencesKey("active_watch_id")
        val DEBUG_PRO = booleanPreferencesKey("debug_pro_override")
        val LAST_SYNC = longPreferencesKey("last_cloud_sync_ms")
        val WIDGET_WATCH = stringPreferencesKey("widget_watch_name")
        val WIDGET_SUMMARY = stringPreferencesKey("widget_summary_line")
        val WIDGET_COSC = booleanPreferencesKey("widget_cosc_ready")
    }

    val preferencesFlow: Flow<BenchPreferences> = context.benchDataStore.data.map { prefs ->
        val rawBph = prefs[Keys.MANUAL_BPH] ?: 0
        val gainId = prefs[Keys.MIC_GAIN] ?: MicGainProfile.INTERNAL_MIC.id
        BenchPreferences(
            selectedCaliberId = prefs[Keys.CALIBER_ID] ?: "nh35a",
            liftAngleDeg = prefs[Keys.LIFT_ANGLE] ?: 53.0,
            manualBphOverride = rawBph.takeIf { it > 0 },
            noiseGateThreshold = (prefs[Keys.NOISE_GATE] ?: 0.28f).coerceIn(0.05f, 0.95f),
            micGainProfile = MicGainProfile.entries.firstOrNull { it.id == gainId } ?: MicGainProfile.INTERNAL_MIC,
            dynamicColorEnabled = prefs[Keys.DYNAMIC_COLOR] ?: false,
            activeWatchId = prefs[Keys.ACTIVE_WATCH_ID]?.takeIf { it.isNotBlank() },
            debugProOverride = prefs[Keys.DEBUG_PRO] ?: false,
            lastCloudSyncMs = prefs[Keys.LAST_SYNC] ?: 0L,
            widgetWatchName = prefs[Keys.WIDGET_WATCH] ?: "Bench Reference",
            widgetSummaryLine = prefs[Keys.WIDGET_SUMMARY] ?: "+0.0 s/d · 0.0 ms",
            widgetCoscReady = prefs[Keys.WIDGET_COSC] ?: false,
        )
    }

    suspend fun snapshot(): BenchPreferences = withContext(Dispatchers.IO) {
        preferencesFlow.first()
    }

    suspend fun setCaliberAndLift(caliberId: String, liftAngleDeg: Double, bphOverride: Int?) =
        withContext(writeDispatcher) {
            context.benchDataStore.edit { prefs ->
                prefs[Keys.CALIBER_ID] = caliberId
                prefs[Keys.LIFT_ANGLE] = liftAngleDeg.coerceIn(30.0, 68.0)
                prefs[Keys.MANUAL_BPH] = bphOverride ?: 0
            }
        }

    suspend fun setLiftAngle(liftAngleDeg: Double) = withContext(writeDispatcher) {
        context.benchDataStore.edit { prefs ->
            prefs[Keys.LIFT_ANGLE] = liftAngleDeg.coerceIn(30.0, 68.0)
        }
    }

    suspend fun setManualBphOverride(bph: Int?) = withContext(writeDispatcher) {
        context.benchDataStore.edit { prefs ->
            prefs[Keys.MANUAL_BPH] = bph ?: 0
        }
    }

    suspend fun setNoiseGateThreshold(threshold: Float) = withContext(writeDispatcher) {
        context.benchDataStore.edit { prefs ->
            prefs[Keys.NOISE_GATE] = threshold.coerceIn(0.05f, 0.95f)
        }
    }

    suspend fun setMicGainProfile(profile: MicGainProfile) = withContext(writeDispatcher) {
        context.benchDataStore.edit { prefs ->
            prefs[Keys.MIC_GAIN] = profile.id
        }
    }

    suspend fun setDynamicColorEnabled(enabled: Boolean) = withContext(writeDispatcher) {
        context.benchDataStore.edit { prefs ->
            prefs[Keys.DYNAMIC_COLOR] = enabled
        }
    }

    suspend fun setActiveWatchId(watchId: String?) = withContext(writeDispatcher) {
        context.benchDataStore.edit { prefs ->
            if (watchId.isNullOrBlank()) {
                prefs.remove(Keys.ACTIVE_WATCH_ID)
            } else {
                prefs[Keys.ACTIVE_WATCH_ID] = watchId
            }
        }
    }

    suspend fun setDebugProOverride(enabled: Boolean) = withContext(writeDispatcher) {
        context.benchDataStore.edit { prefs ->
            prefs[Keys.DEBUG_PRO] = enabled
        }
    }

    suspend fun updateCloudSyncTimestamp(timestampMs: Long) = withContext(writeDispatcher) {
        context.benchDataStore.edit { prefs ->
            prefs[Keys.LAST_SYNC] = timestampMs
        }
    }

    suspend fun updateWidgetSummary(watchName: String, summaryLine: String, coscReady: Boolean) =
        withContext(writeDispatcher) {
            context.benchDataStore.edit { prefs ->
                prefs[Keys.WIDGET_WATCH] = watchName
                prefs[Keys.WIDGET_SUMMARY] = summaryLine
                prefs[Keys.WIDGET_COSC] = coscReady
            }
        }
}
