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
import com.example.data.preferences.AegisPreferences
import com.example.data.preferences.BrowserSearchEngine
import com.example.di.AegisContainer
import com.example.ui.components.createSafeBrowserBrandBitmap
import com.example.ui.settings.SettingsScreen
import com.example.ui.theme.AegisShieldTheme
import com.example.widget.SheildlenzAppWidgetProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ChromeBrowserReplacementAndAppLockerTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `brand bitmap renders and home widget remote views build cleanly`() {
        val context = ApplicationProvider.getApplicationContext<Context>()

        val brandBitmap = createSafeBrowserBrandBitmap(sizePx = 256, isProUnlocked = true)
        assertEquals(256, brandBitmap.width)
        assertEquals(256, brandBitmap.height)

        val widgetViews = SheildlenzAppWidgetProvider.buildRemoteViews(context)
        assertNotNull(widgetViews)
    }

    @Test
    fun `app locker gates locked packages requires guardian pin temp unlock relock on exit and policy backup`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = AegisPreferences(context)
        val targetPkg = "com.example.socialapp"

        // Without Guardian PIN set, App Locker does not enforce yet
        prefs.setAppLockerEnabled(true)
        prefs.setLockedAppPackages(setOf(targetPkg))
        assertFalse(prefs.isPackageLockedByAppLocker(targetPkg))

        // Set Guardian PIN -> App Locker actively enforces locked package
        prefs.setGuardianPin("2580")
        assertTrue(prefs.isPackageLockedByAppLocker(targetPkg))

        // Relock Every Exit (0 minutes) unlocks while targetPkg is active, re-locks on switch
        prefs.setAppLockerRelockMinutes(0)
        prefs.grantTempAppUnlock(targetPkg, durationMinutes = 0)
        assertFalse(prefs.isPackageLockedByAppLocker(targetPkg))
        prefs.onForegroundPackageChanged("com.other.calculator")
        assertTrue(prefs.isPackageLockedByAppLocker(targetPkg))

        // Timed grace unlock stays unlocked until grace expires or screen locks
        prefs.setAppLockerRelockMinutes(15)
        prefs.grantTempAppUnlock(targetPkg, durationMinutes = 15, nowRealtimeMs = 10_000L)
        assertFalse(prefs.isPackageLockedByAppLocker(targetPkg, nowRealtimeMs = 5 * 60_000L))
        assertTrue(prefs.isPackageLockedByAppLocker(targetPkg, nowRealtimeMs = 20 * 60_000L))

        // Policy JSON export/restore preserves App Locker and Browser search engine settings
        prefs.setBrowserSearchEngine(BrowserSearchEngine.DUCKDUCKGO)
        prefs.setBrowserAdBlockEnabled(false)
        val backupJson = prefs.exportPolicyJson()

        prefs.setAppLockerEnabled(false)
        prefs.setLockedAppPackages(emptySet())
        prefs.setAppLockerRelockMinutes(0)
        prefs.setBrowserSearchEngine(BrowserSearchEngine.GOOGLE_SAFE)
        prefs.setBrowserAdBlockEnabled(true)

        assertTrue(prefs.restorePolicyJson(backupJson))
        assertTrue(prefs.appLockerEnabled.value)
        assertTrue(prefs.lockedAppPackages.value.contains(targetPkg))
        assertEquals(15, prefs.appLockerRelockMinutes.value)
        assertEquals(BrowserSearchEngine.DUCKDUCKGO, prefs.browserSearchEngine.value)
        assertFalse(prefs.browserAdBlockEnabled.value)
    }

    @Test
    fun `settings screen shows individual app locker card and relock options`() {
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
            .performScrollToNode(hasTestTag("edits_app_locker_card"))
        composeRule.onNodeWithTag("edits_app_locker_card").assertIsDisplayed()
        composeRule.onNodeWithTag("app_locker_relock_15m").performClick()
        composeRule.waitForIdle()
        assertEquals(15, container.preferences.appLockerRelockMinutes.value)
    }
}
