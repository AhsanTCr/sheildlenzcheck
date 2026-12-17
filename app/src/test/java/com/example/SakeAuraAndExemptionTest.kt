package com.example

import android.content.Context
import android.net.Uri
import android.os.Build
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.core.models.SystemPackageExemptions
import com.example.core.update.SakeAuraDownloader
import com.example.di.AegisContainer
import com.example.monitoring.accessibility.AegisAccessibilityService
import com.example.security.bridge.SakeAuraPolicyProvider
import com.example.timeblocker.TimeBlockerRepository
import com.example.timeblocker.data.TimeBlockerDatabase
import com.example.ui.dashboard.DashboardScreen
import com.example.ui.theme.AegisShieldTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class SakeAuraAndExemptionTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `system settings installers permission controller and piqorax are never blocked`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val ownPkg = context.packageName

        val exemptPackages = listOf(
            "com.android.settings",
            "com.samsung.android.settings",
            "com.miui.securitycenter",
            "com.coloros.safecenter",
            "com.android.packageinstaller",
            "com.google.android.packageinstaller",
            "com.android.permissioncontroller",
            "com.google.android.permissioncontroller",
            SystemPackageExemptions.PIQORAX_PACKAGE_NAME
        )
        exemptPackages.forEach { pkg ->
            assertTrue(
                "Expected $pkg to be exempt",
                SystemPackageExemptions.isAlwaysAllowedForPiqoraxOrSystem(pkg, ownPkg)
            )
        }

        // Anti-tamper must NEVER trigger inside PiqoraX even if app info/freeze wording appears
        assertFalse(
            AegisAccessibilityService.shouldTriggerAntiTamper(
                packageName = SystemPackageExemptions.PIQORAX_PACKAGE_NAME,
                className = "com.ahsantcr.piqorax.MainActivity",
                screenText = "Sheildlenz uninstall force stop device admin"
            )
        )
        assertFalse(
            AegisAccessibilityService.shouldTriggerAntiTamper(
                packageName = "com.android.settings",
                className = "com.android.settings.Settings",
                screenText = "PiqoraX app settings notification permissions"
            )
        )

        // TimeBlockerRepository must refuse adding Settings/Installers/PiqoraX and always allow them
        val db = Room.inMemoryDatabaseBuilder(context, TimeBlockerDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val repo = TimeBlockerRepository(
                appContext = context,
                dao = db.timeBlockerDao(),
                ioDispatcher = Dispatchers.Unconfined
            )
            repo.addOrUpdateTimeBlockedApp("com.android.settings", allowanceMinutes = 5, windowMinutes = 60)
            repo.addOrUpdateTimeBlockedApp(SystemPackageExemptions.PIQORAX_PACKAGE_NAME, allowanceMinutes = 5, windowMinutes = 60)
            repo.addOrUpdateTimeBlockedApp("com.google.android.packageinstaller", allowanceMinutes = 5, windowMinutes = 60)

            assertFalse(repo.isTimeBlockedApp("com.android.settings"))
            assertFalse(repo.isTimeBlockedApp(SystemPackageExemptions.PIQORAX_PACKAGE_NAME))
            assertFalse(repo.isTimeBlockedApp("com.google.android.packageinstaller"))

            val settingsDecision = repo.evaluatePackageAccess("com.android.settings")
            assertFalse(settingsDecision.isRestricted)
            assertFalse(settingsDecision.shouldBlock)

            val piqoraxDecision = repo.evaluatePackageAccess(SystemPackageExemptions.PIQORAX_PACKAGE_NAME)
            assertFalse(piqoraxDecision.isRestricted)
            assertFalse(piqoraxDecision.shouldBlock)

            val installerDecision = repo.evaluatePackageAccess("com.google.android.packageinstaller")
            assertFalse(installerDecision.isRestricted)
            assertFalse(installerDecision.shouldBlock)
            repo.awaitPendingPersistence()
        } finally {
            db.close()
        }
    }

    @Test
    fun `sakeaura downloader parses release json prefers compatible release apk and extracts sha256`() {
        val primaryAbi = Build.SUPPORTED_ABIS.firstOrNull().orEmpty().ifBlank { "universal" }
        val expectedHash = "a1b2c3d4e5f60718293a4b5c6d7e8f901234567890abcdef1234567890abcdef"

        val releaseJson = JSONObject().apply {
            put("tag_name", "v1.4.2")
            put("html_url", "https://github.com/Ahsantcr/sakeAura/releases/tag/v1.4.2")
            put("body", "Release notes\nAPK_SHA256: $expectedHash")
            put(
                "assets",
                JSONArray().apply {
                    put(
                        JSONObject().apply {
                            put("name", "SakeAura-debug.apk")
                            put("browser_download_url", "https://github.com/Ahsantcr/sakeAura/releases/download/v1.4.2/SakeAura-debug.apk")
                            put("size", 24_000_000L)
                            put("content_type", "application/vnd.android.package-archive")
                        }
                    )
                    put(
                        JSONObject().apply {
                            put("name", "SakeAura-$primaryAbi-release.apk")
                            put("browser_download_url", "https://github.com/Ahsantcr/sakeAura/releases/download/v1.4.2/SakeAura-$primaryAbi-release.apk")
                            put("size", 42_500_000L)
                            put("content_type", "application/vnd.android.package-archive")
                            put("digest", "sha256:$expectedHash")
                        }
                    )
                }
            )
        }

        val parsed = SakeAuraDownloader.parseReleaseJson(releaseJson)
        assertEquals("v1.4.2", parsed.versionTag)
        assertEquals("1.4.2", SakeAuraDownloader.cleanVersionTag(parsed.versionTag))
        assertTrue(parsed.apkDownloadUrl.orEmpty().endsWith("SakeAura-$primaryAbi-release.apk"))
        assertEquals(42_500_000L, parsed.apkSizeBytes)
        assertEquals(expectedHash, parsed.expectedSha256)

        // Body fallback extracts direct .apk link and sha256 if assets array is empty
        val bodyOnlyJson = JSONObject().apply {
            put("tag_name", "v2.0.0")
            put("html_url", "https://github.com/Ahsantcr/sakeAura/releases/tag/v2.0.0")
            put(
                "body",
                "Download https://github.com/Ahsantcr/sakeAura/releases/download/v2.0.0/SakeAura-universal-release.apk\nsha256:$expectedHash"
            )
        }
        val bodyParsed = SakeAuraDownloader.parseReleaseJson(bodyOnlyJson)
        assertEquals(
            "https://github.com/Ahsantcr/sakeAura/releases/download/v2.0.0/SakeAura-universal-release.apk",
            bodyParsed.apkDownloadUrl
        )
        assertEquals(expectedHash, bodyParsed.expectedSha256)
    }

    @Test
    fun `sakeaura policy provider exposes policy json lockdown and master power flags`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val container = AegisContainer(context)
        val prefs = container.preferences
        prefs.setMasterPowerEnabled(true)
        prefs.addCustomBlockedDomain("blocked-proxy.example")

        val authority = "${context.packageName}.sakeaurapolicy"
        val controller = Robolectric.buildContentProvider(SakeAuraPolicyProvider::class.java)
        controller.create(android.content.pm.ProviderInfo().apply { this.authority = authority })
        val provider = controller.get()

        val cursor = provider.query(
            Uri.parse("content://$authority/policy"),
            null,
            null,
            null,
            null
        )
        assertNotNull(cursor)
        cursor!!.use {
            assertTrue(it.moveToFirst())
            val policyJson = it.getString(it.getColumnIndexOrThrow("policy_json"))
            val masterPower = it.getInt(it.getColumnIndexOrThrow("master_power_enabled"))
            val lockdown = it.getInt(it.getColumnIndexOrThrow("lockdown_active"))

            assertTrue(policyJson.contains("blocked-proxy.example"))
            assertEquals(1, masterPower)
            assertTrue(lockdown == 0 || lockdown == 1)
        }
    }

    @Test
    fun `home screen renders standalone sakeaura download action when app is not installed`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val container = AegisContainer(context)
        container.preferences.setMasterPowerEnabled(true)
        SakeAuraDownloader.refreshInstallStatus(context)
        var actionInvoked = false

        composeRule.setContent {
            AegisShieldTheme {
                DashboardScreen(
                    protectionRepo = container.protectionRepository,
                    modelManager = container.modelManager,
                    preferences = container.preferences,
                    onNavigateToSafeBrowser = { actionInvoked = true }
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNode(hasScrollAction())
            .performScrollToNode(hasTestTag("home_safe_browser_card"))
        composeRule.onNodeWithTag("home_safe_browser_card").assertIsDisplayed()
        composeRule.onNodeWithTag("home_safe_browser_open_button").assertIsDisplayed()
        composeRule.onNodeWithTag("home_safe_browser_open_button").assertTextContains("DOWNLOAD")
        composeRule.onNodeWithTag("home_safe_browser_open_button").performClick()
        assertTrue(actionInvoked)
    }
}
