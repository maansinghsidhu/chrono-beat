package com.northfield.chronobeat

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class ChronoBeatUiTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun coldStartConsoleRendersAndSupportsCaliberAndCoscFlow() {
        composeRule.onNodeWithTag("timegrapher_canvas").assertIsDisplayed()
        composeRule.onNodeWithTag("hud_rate_value").assertIsDisplayed()
        composeRule.onNodeWithTag("record_position_btn").performScrollTo().assertIsDisplayed()

        composeRule.onNodeWithTag("record_position_btn").performScrollTo().performClick()
        composeRule.onNodeWithTag("save_session_btn").performScrollTo().assertIsEnabled().performClick()
        composeRule.waitUntilExactlyOneExists(hasTestTag("export_csv_btn"), timeoutMillis = 8_000)
        composeRule.onNodeWithTag("export_csv_btn").performScrollTo().assertIsDisplayed()

        composeRule.onNodeWithTag("deck_tab_caliber_gain").performScrollTo().performClick()
        composeRule.onNodeWithTag("lift_angle_value").performScrollTo()
        composeRule.onNodeWithTag("caliber_chip_omega_8800").performScrollTo().performClick()
        composeRule.waitUntilExactlyOneExists(
            hasTestTag("lift_angle_value") and hasText("38.0°", substring = true),
            timeoutMillis = 6_000,
        )
        composeRule.onNodeWithTag("lift_angle_value").performScrollTo().assertIsDisplayed()
    }

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun proUpgradeAndAiTriageScreensWorkOffline() {
        composeRule.onNodeWithTag("nav_pro_btn").performClick()
        composeRule.onNodeWithTag("plan_card_chronobeat_pro_yearly").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("debug_pro_switch").performScrollTo().performClick()
        composeRule.onNodeWithTag("pro_back_btn").performClick()

        composeRule.onNodeWithTag("nav_ai_btn").performClick()
        composeRule.onNodeWithTag("ai_query_input").performScrollTo().performTextInput("ETA 2824")
        composeRule.onNodeWithTag("ai_analyze_btn").performScrollTo().performClick()
        composeRule.waitUntilExactlyOneExists(hasTestTag("ai_diagnosis_card"), timeoutMillis = 4_000)
        composeRule.onNodeWithTag("ai_diagnosis_card").performScrollTo().assertIsDisplayed()
    }
}
