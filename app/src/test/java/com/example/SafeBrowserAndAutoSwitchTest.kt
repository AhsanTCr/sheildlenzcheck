package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.test.core.app.ApplicationProvider
import com.example.core.alerts.DiscreetAlertFormatter
import com.example.data.preferences.AegisPreferences
import com.example.data.preferences.ProtectionProfile
import com.example.data.preferences.QuickTileMode
import com.example.di.AegisContainer
import com.example.services.protection.ProfileAutoScheduler
import com.example.ui.dashboard.DashboardScreen
import com.example.ui.settings.SettingsScreen
import com.example.ui.theme.AegisShieldTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class SafeBrowserAndAutoSwitchTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `profile auto scheduler evaluates window midnight wrap masterPower guard and avoids duplicates`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = AegisPreferences(context)

        prefs.setMasterPowerEnabled(true)
        prefs.setScheduledTargetProfile(ProtectionProfile.HOMEWORK_FOCUS)
        prefs.setScheduledFallbackProfile(ProtectionProfile.BALANCED_GUARD)
        prefs.setProfileScheduleWindow(startMinutes = 22 * 60, endMinutes = 6 * 60)
        prefs.setProfileAutoSwitchEnabled(true)

        // Inside midnight-wrapping window (23:30)
        val firstApply = ProfileAutoScheduler.evaluateAndApply(prefs, currentMinuteOfDay = 23 * 60 + 30)
        assertEquals(ProtectionProfile.HOMEWORK_FOCUS, firstApply)
        assertEquals(ProfileAutoScheduler.SLOT_TARGET, prefs.lastAppliedAutoSwitchSlot.value)

        // Re-evaluating within same slot should NOT duplicate apply
        val duplicate = ProfileAutoScheduler.evaluateAndApply(prefs, currentMinuteOfDay = 1 * 60)
        assertNull(duplicate)

        // Outside window (12:00) switches cleanly to fallback profile
        val fallbackApply = ProfileAutoScheduler.evaluateAndApply(prefs, currentMinuteOfDay = 12 * 60)
        assertEquals(ProtectionProfile.BALANCED_GUARD, fallbackApply)
        assertEquals(ProfileAutoScheduler.SLOT_FALLBACK, prefs.lastAppliedAutoSwitchSlot.value)

        // Master power OFF suppresses auto-switching
        prefs.setMasterPowerEnabled(false)
        assertNull(
            ProfileAutoScheduler.evaluateAndApply(
                prefs,
                currentMinuteOfDay = 23 * 60,
                forceApply = true
            )
        )

        // Policy JSON export/restore preserves auto-switch & quick tile mode
        prefs.setMasterPowerEnabled(true)
        prefs.setQuickTileMode(QuickTileMode.STUDY_LOCK)
        val exported = prefs.exportPolicyJson()

        prefs.setProfileAutoSwitchEnabled(false)
        prefs.setQuickTileMode(QuickTileMode.SAFE_DNS)

        assertTrue(prefs.restorePolicyJson(exported))
        assertTrue(prefs.profileAutoSwitchEnabled.value)
        assertEquals(QuickTileMode.STUDY_LOCK, prefs.quickTileMode.value)
    }

    @Test
    fun `discreet alert formatter produces calm copy in discreet mode`() {
        val calmNotice = DiscreetAlertFormatter.tabAutoClosedNotice(discreetMode = true)
        assertTrue(calmNotice.contains("quietly", ignoreCase = true))
        val calmHead = DiscreetAlertFormatter.browserBlockHeadline(discreetMode = true)
        assertEquals("Quiet Pause Applied", calmHead)
    }

    @Test
    fun `home screen shows safe browser card and triggers action when clicked`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val container = AegisContainer(context)
        container.preferences.setMasterPowerEnabled(true)
        var navigatedToBrowser = false

        composeRule.setContent {
            AegisShieldTheme {
                DashboardScreen(
                    protectionRepo = container.protectionRepository,
                    modelManager = container.modelManager,
                    preferences = container.preferences,
                    onNavigateToSafeBrowser = { navigatedToBrowser = true }
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNode(hasScrollAction())
            .performScrollToNode(hasTestTag("home_safe_browser_card"))
        composeRule.onNodeWithTag("home_safe_browser_card").assertIsDisplayed()
        composeRule.onNodeWithTag("home_safe_browser_open_button").performClick()
        assertTrue(navigatedToBrowser)
    }

    @Test
    fun `settings screen shows profile auto switcher and quick tile mode selector`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val container = AegisContainer(context)
        container.preferences.setMasterPowerEnabled(true)
        container.preferences.unlockGuardianSession()

        composeRule.setContent {
            AegisShieldTheme {
                SettingsScreen(
                    preferences = container.preferences,
                    modelManager = container.modelManager,
                    protectionRepo = container.protectionRepository
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNode(hasScrollAction())
            .performScrollToNode(hasTestTag("edits_profile_auto_switch_card"))
        composeRule.onNodeWithTag("edits_profile_auto_switch_card").assertIsDisplayed()

        composeRule.onNode(hasScrollAction())
            .performScrollToNode(hasTestTag("edits_quick_tile_mode_selector"))
        composeRule.onNodeWithTag("edits_quick_tile_mode_selector").assertIsDisplayed()

        composeRule.onNodeWithTag("quick_tile_mode_${QuickTileMode.STUDY_LOCK.id}").performClick()
        composeRule.waitForIdle()
        assertEquals(QuickTileMode.STUDY_LOCK, container.preferences.quickTileMode.value)
    }
}
