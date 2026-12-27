package com.northfield.chronobeat

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import com.northfield.chronobeat.data.billing.PlayBillingEntitlementRepository
import com.northfield.chronobeat.data.billing.PlayBillingIds
import com.northfield.chronobeat.data.local.BenchPreferencesRepository
import com.northfield.chronobeat.data.remote.FirebaseSyncAndAiRepository
import com.northfield.chronobeat.data.remote.MeasuredTelemetry
import com.northfield.chronobeat.domain.model.AppTier
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class BillingAndAiFallbackUnitTest {

    @Test
    fun entitlementSupportsPlayIdsAndDebugProToggle() = runBlocking {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val prefs = BenchPreferencesRepository(app)
        val repo = PlayBillingEntitlementRepository(app, prefs)

        val ids = repo.state.value.plans.map { it.productId }.toSet()
        assertTrue(PlayBillingIds.PRO_MONTHLY in ids)
        assertTrue(PlayBillingIds.PRO_YEARLY in ids)
        assertTrue(PlayBillingIds.PRO_LIFETIME in ids)
        assertEquals(AppTier.FREE, repo.state.value.tier)

        repo.setDebugProPreview(true)
        withTimeout(3_000) {
            repo.state.first { it.tier == AppTier.PRO }
        }
        assertEquals(AppTier.PRO, repo.state.value.tier)

        repo.setDebugProPreview(false)
        withTimeout(3_000) {
            repo.state.first { it.tier == AppTier.FREE }
        }
        assertEquals(AppTier.FREE, repo.state.value.tier)
    }

    @Test
    fun aiCaliberFallbackResolvesOmega8800WithoutFirebase() = runBlocking {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val repo = FirebaseSyncAndAiRepository(app)

        val diagnosis = repo.analyzeCaliberAndTriage(
            queryText = "Omega 8800 Seamaster",
            photoBitmap = null,
            telemetry = MeasuredTelemetry(
                rateSecPerDay = 1.2,
                beatErrorMs = 0.2,
                amplitudeDeg = 280.0,
                bph = 25200,
            ),
        )

        assertFalse(diagnosis.isLiveGemini)
        assertEquals(25200, diagnosis.probableBph)
        assertEquals(38.0, diagnosis.recommendedLiftAngleDeg, 0.1)
        assertTrue(diagnosis.caliberGuess.contains("8800"))
    }
}
