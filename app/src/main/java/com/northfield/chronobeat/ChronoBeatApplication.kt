package com.northfield.chronobeat

import android.app.Application
import com.northfield.chronobeat.data.audio.AudioCaptureEngine
import com.northfield.chronobeat.data.billing.EntitlementRepository
import com.northfield.chronobeat.data.billing.PlayBillingEntitlementRepository
import com.northfield.chronobeat.data.local.BenchPreferencesRepository
import com.northfield.chronobeat.data.local.ChronoBeatDatabase
import com.northfield.chronobeat.data.remote.FirebaseSyncAndAiRepository

class ChronoBeatApplication : Application() {

    lateinit var preferencesRepository: BenchPreferencesRepository
        private set

    lateinit var database: ChronoBeatDatabase
        private set

    lateinit var audioCaptureEngine: AudioCaptureEngine
        private set

    lateinit var entitlementRepository: EntitlementRepository
        private set

    lateinit var firebaseSyncAndAiRepository: FirebaseSyncAndAiRepository
        private set

    override fun onCreate() {
        super.onCreate()
        preferencesRepository = BenchPreferencesRepository(this)
        database = ChronoBeatDatabase.getInstance(this)
        audioCaptureEngine = AudioCaptureEngine()
        entitlementRepository = PlayBillingEntitlementRepository(this, preferencesRepository).apply {
            initialize()
        }
        firebaseSyncAndAiRepository = FirebaseSyncAndAiRepository(this)
    }
}
