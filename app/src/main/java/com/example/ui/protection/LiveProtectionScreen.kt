package com.example.ui.protection

import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.Dns
import androidx.compose.material.icons.filled.HourglassBottom
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.core.audio.AegisSoundEffects
import com.example.core.models.ShortVideoScrollDetector
import com.example.core.permissions.PermissionHelper
import com.example.data.preferences.AegisPreferences
import com.example.data.repository.BlockedDnsLogRepository
import com.example.data.repository.ProtectionRepository
import com.example.monitoring.accessibility.AegisAccessibilityService
import com.example.security.deviceowner.AegisDeviceAdminReceiver
import com.example.services.dns.AegisSafeDnsVpnService
import com.example.services.dns.NetworkBypassDetector
import com.example.services.dns.NetworkBypassReport
import com.example.ui.components.CyberCard
import com.example.ui.components.CyberCardTone
import com.example.ui.components.CyberTopBar
import com.example.ui.components.LuxurySectionHeader
import com.example.ui.components.SecurityHealthGaugeCard
import com.example.ui.components.SecurityHealthReport
import com.example.ui.components.SheildlenzBackdrop
import com.example.ui.components.StatusPill
import com.example.ui.theme.AegisCardBackground
import com.example.ui.theme.AegisCardBorder
import com.example.ui.theme.AegisChampagneGold
import com.example.ui.theme.AegisElectricBlue
import com.example.ui.theme.AegisEmeraldBorder
import com.example.ui.theme.AegisEmeraldTeal
import com.example.ui.theme.AegisGoldBorder
import com.example.ui.theme.AegisLavenderBorder
import com.example.ui.theme.AegisLavenderSoft
import com.example.ui.theme.AegisOnPrimaryWhite
import com.example.ui.theme.AegisPrimaryCyan
import com.example.ui.theme.AegisPurple
import com.example.ui.theme.AegisSuccessGreen
import com.example.ui.theme.AegisTextMuted
import com.example.ui.theme.AegisTextPrimary
import com.example.ui.theme.AegisTextSecondary
import com.example.ui.theme.AegisWarningAmber
import com.example.ui.theme.ClassicalBodyFont
import com.example.ui.theme.ClassicalDisplayFont

@Composable
fun LiveProtectionScreen(
    protectionRepo: ProtectionRepository,
    preferences: AegisPreferences,
    blockedDnsLogRepo: BlockedDnsLogRepository? = null,
    onRequestArmShield: () -> Unit = {},
    onNavigateToFocusHub: () -> Unit = {},
    onNavigateToProgress: () -> Unit = {},
    onNavigateToWellbeing: () -> Unit = {},
    onNavigateToParents: () -> Unit = {},
    onNavigateToEdits: () -> Unit = {},
    onNavigateToUsageScrollGuard: () -> Unit = {},
    onNavigateBack: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val telemetry by protectionRepo.telemetry.collectAsState()
    val hasGuardianPin by preferences.hasGuardianPin.collectAsState()
    val isGuardianUnlocked by preferences.isGuardianSessionUnlocked.collectAsState()

    // Edits / Policy statuses (read-only view)
    val sensitivity by preferences.sensitivity.collectAsState()
    val strictEverything by preferences.strictEverything.collectAsState()
    val safeDnsEnabled by preferences.safeDnsEnabled.collectAsState()
    val safeDnsProvider by preferences.safeDnsProvider.collectAsState()
    val studyModeEnabled by preferences.studyModeEnabled.collectAsState()
    val studySessionEndMillis by preferences.studySessionEndMillis.collectAsState()
    val studyDurationMinutes by preferences.studyDurationMinutes.collectAsState()
    val studySoftWarningSeconds by preferences.studySoftWarningSeconds.collectAsState()
    val warningThresholdCount by preferences.warningThresholdCount.collectAsState()
    val warningOnlyNoLockout by preferences.warningOnlyNoLockout.collectAsState()
    val lockdownDurationMinutes by preferences.lockdownDurationMinutes.collectAsState()
    val bedtimeEnabled by preferences.bedtimeEnabled.collectAsState()
    val bedtimeStartMinutes by preferences.bedtimeStartMinutes.collectAsState()
    val bedtimeEndMinutes by preferences.bedtimeEndMinutes.collectAsState()
    val scheduleEnabled by preferences.scheduleEnabled.collectAsState()
    val scheduleStartMinutes by preferences.scheduleStartMinutes.collectAsState()
    val scheduleEndMinutes by preferences.scheduleEndMinutes.collectAsState()
    val appTimeBudgets by preferences.appTimeBudgets.collectAsState()
    val antiTamperEnabled by preferences.antiTamperEnabled.collectAsState()
    val autoStart by preferences.autoStart.collectAsState()
    val powerMode by preferences.powerMode.collectAsState()
    val notificationsEnabled by preferences.notificationsEnabled.collectAsState()
    val discreetBlockingScreenMode by preferences.discreetBlockingScreenMode.collectAsState()
    val appLanguageCode by preferences.appLanguageCode.collectAsState()
    val isMasterPowerOn by preferences.masterPowerEnabled.collectAsState()
    val dailyReelsTotalCount by preferences.dailyReelsTotalCount.collectAsState()
    val scrollLimitCount by preferences.scrollLimitCount.collectAsState()
    val scrollLockEnabled by preferences.scrollLockEnabled.collectAsState()
    val mindfulPauseEnabled by preferences.mindfulPauseEnabled.collectAsState()
    val mindfulPausePackages by preferences.mindfulPausePackages.collectAsState()
    val dailyAppUsageSeconds by preferences.dailyAppUsageSeconds.collectAsState()
    val gameGuardEnabled by preferences.gameGuardEnabled.collectAsState()
    val dailyGameTotalSeconds by preferences.dailyGameTotalSeconds.collectAsState()

    val activeAppName by protectionRepo.activeAppLabel.collectAsState()

    var hasOverlay by remember { mutableStateOf(telemetry.isOverlayPermitted) }
    var hasAccessibility by remember { mutableStateOf(telemetry.isAccessibilityActive) }
    var hasBattery by remember { mutableStateOf(false) }
    var isDeviceAdmin by remember { mutableStateOf(false) }
    var networkBypass by remember {
        mutableStateOf(
            NetworkBypassReport(
                privateDnsMode = "opportunistic",
                privateDnsSpecifier = null,
                isPrivateDnsBypassing = false,
                isExternalVpnActive = false,
                summary = "Checking network bypass status...",
                recommendation = null
            )
        )
    }

    val refreshPermissions = remember(context, protectionRepo) {
        {
            hasOverlay = PermissionHelper.hasOverlayPermission(context)
            hasAccessibility = PermissionHelper.isAccessibilityServiceEnabled(
                context,
                AegisAccessibilityService::class.java
            )
            hasBattery = PermissionHelper.isIgnoringBatteryOptimizations(context)
            isDeviceAdmin = AegisDeviceAdminReceiver.isDeviceAdmin(context)
            networkBypass = NetworkBypassDetector.inspect(
                context = context,
                isSafeDnsTunnelActive = AegisSafeDnsVpnService.isTunnelActive.value
            )
            protectionRepo.refreshPermissionHealth()
        }
    }

    LaunchedEffect(Unit) {
        refreshPermissions()
    }

    val healthReport = remember(
        telemetry.isProtectionEnabled,
        hasOverlay,
        hasAccessibility,
        isDeviceAdmin,
        hasGuardianPin,
        hasBattery,
        telemetry.isModelLoaded
    ) {
        SecurityHealthReport.compute(
            isShieldRunning = telemetry.isProtectionEnabled,
            hasOverlay = hasOverlay,
            hasAccessibility = hasAccessibility,
            isDeviceAdmin = isDeviceAdmin,
            hasGuardianPin = hasGuardianPin,
            hasBatteryExemption = hasBattery,
            isModelLoaded = telemetry.isModelLoaded
        )
    }

    DisposableEffect(lifecycleOwner, refreshPermissions) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                refreshPermissions()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val remainingStudyMillis = remember(studyModeEnabled, studySessionEndMillis) {
        if (studyModeEnabled) preferences.getRemainingStudyMillis() else 0L
    }
    val isStudyActive = studyModeEnabled && remainingStudyMillis > 0L

    val editsLocked = hasGuardianPin && !isGuardianUnlocked

    SheildlenzBackdrop(modifier = Modifier.testTag("live_protection_screen_root")) {
        Scaffold(
            contentWindowInsets = WindowInsets.statusBars,
            topBar = {
                CyberTopBar(
                    title = "Status",
                    subtitle = "Active Shield, Permissions & Diagnostics",
                    onNavigateBack = onNavigateBack
                )
            },
            containerColor = Color.Transparent
        ) { innerPadding ->
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(horizontal = 16.dp),
                contentPadding = PaddingValues(top = 8.dp, bottom = 26.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // 0. Sleek Live Protection Heartbeat Strip
                item(key = "status_heartbeat") {
                    val heartbeatColor = when {
                        !isMasterPowerOn -> AegisWarningAmber
                        telemetry.isProtectionEnabled -> AegisEmeraldTeal
                        else -> AegisPurple
                    }
                    CyberCard(
                        borderColor = when {
                            !isMasterPowerOn -> AegisGoldBorder
                            telemetry.isProtectionEnabled -> AegisEmeraldBorder
                            else -> AegisLavenderBorder
                        },
                        tone = when {
                            !isMasterPowerOn -> CyberCardTone.GOLD
                            telemetry.isProtectionEnabled -> CyberCardTone.EMERALD
                            else -> CyberCardTone.LAVENDER
                        },
                        contentPadding = 14.dp,
                        modifier = Modifier
                            .widthIn(max = 600.dp)
                            .testTag("status_heartbeat_card")
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(end = 10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(RoundedCornerShape(13.dp))
                                        .background(
                                            brush = Brush.linearGradient(
                                                colors = listOf(heartbeatColor, AegisPrimaryCyan)
                                            )
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = if (!isMasterPowerOn) Icons.Default.PowerSettingsNew else Icons.Default.Shield,
                                        contentDescription = null,
                                        tint = AegisOnPrimaryWhite,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = when {
                                            !isMasterPowerOn -> "Shutdown Mode"
                                            telemetry.isProtectionEnabled -> "Visual Shield Armed"
                                            else -> "Shield on Standby"
                                        },
                                        color = AegisTextPrimary,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = ClassicalDisplayFont,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "Active App: $activeAppName",
                                        color = AegisTextSecondary,
                                        fontSize = 11.5.sp,
                                        fontFamily = ClassicalBodyFont,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            StatusPill(
                                label = when {
                                    !isMasterPowerOn -> "POWER OFF"
                                    telemetry.isProtectionEnabled -> "LIVE"
                                    else -> "STANDBY"
                                },
                                isActive = telemetry.isProtectionEnabled && isMasterPowerOn,
                                activeColor = AegisEmeraldTeal,
                                inactiveColor = heartbeatColor
                            )
                        }
                    }
                }

                // 0B. Usage, Mindful Pause & Reels/Shorts Scroll Guard Gateway (directly on Status screen; acts as both monitor & editor)
                item(key = "status_usage_scroll_guard") {
                    val totalUsageToday = remember(dailyAppUsageSeconds) {
                        ShortVideoScrollDetector.formatMinutesCompact(dailyAppUsageSeconds.values.sum())
                    }
                    val guardSubtitle = buildString {
                        append("$dailyReelsTotalCount / $scrollLimitCount Reels • $totalUsageToday Today")
                        append(if (scrollLockEnabled) " • Auto-Stop ON" else " • Counter ON")
                        if (gameGuardEnabled) {
                            val gameToday = ShortVideoScrollDetector.formatMinutesCompact(dailyGameTotalSeconds)
                            append(" • Game Guard ON ($gameToday)")
                        }
                        if (mindfulPauseEnabled) {
                            append(" • ${mindfulPausePackages.size} Pause App(s)")
                        }
                    }
                    LuxurySectionHeader(
                        title = "Usage & Scroll Guard",
                        accentColor = AegisEmeraldTeal,
                        modifier = Modifier.widthIn(max = 600.dp)
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    StatusDestinationGatewayCard(
                        title = "Mindful Pause & Reels Guard",
                        subtitle = guardSubtitle,
                        icon = Icons.Default.HourglassBottom,
                        gradientColors = listOf(AegisEmeraldTeal, AegisPurple),
                        surfaceTint = listOf(com.example.ui.theme.AegisCardBackground, com.example.ui.theme.AegisEmeraldSoft),
                        borderColor = AegisEmeraldBorder,
                        accentColor = AegisEmeraldTeal,
                        onClick = {
                            AegisSoundEffects.playTap(context)
                            onNavigateToUsageScrollGuard()
                        },
                        testTag = "status_open_usage_scroll_guard_card"
                    )
                }

                // 1. Unified Compact Permissions & Shield Health
                item(key = "status_permissions") {
                    LuxurySectionHeader(
                        title = "Permissions",
                        accentColor = AegisPurple,
                        modifier = Modifier.widthIn(max = 600.dp)
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Box(modifier = Modifier.widthIn(max = 600.dp)) {
                        SecurityHealthGaugeCard(
                            report = healthReport,
                            preferences = preferences,
                            onRequestArmShield = {
                                if (!isMasterPowerOn) {
                                    android.widget.Toast.makeText(
                                        context,
                                        "Shutdown is OFF in About. Turn Shutdown ON first.",
                                        android.widget.Toast.LENGTH_SHORT
                                    ).show()
                                } else {
                                    if (!telemetry.isProtectionEnabled) {
                                        AegisSoundEffects.playModeOn(context)
                                    }
                                    onRequestArmShield()
                                }
                            }
                        )
                    }
                }

                // 1B. Built-In Bypass Shield Diagnostics with 1-Tap Fixes
                item(key = "status_bypass_audit") {
                    LuxurySectionHeader(
                        title = "Bypass Diagnostics",
                        accentColor = AegisElectricBlue,
                        modifier = Modifier.widthIn(max = 600.dp)
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    BypassShieldDiagnosticsCard(
                        hasOverlay = hasOverlay,
                        hasAccessibility = hasAccessibility,
                        hasBattery = hasBattery,
                        safeDnsEnabled = safeDnsEnabled,
                        isDeviceAdmin = isDeviceAdmin,
                        isModelLoaded = telemetry.isModelLoaded,
                        networkBypass = networkBypass,
                        onFixOverlay = {
                            preferences.beginAuthorizedExternalFlow()
                            runCatching { context.startActivity(PermissionHelper.getOverlaySettingsIntent(context)) }
                                .onFailure { runCatching { context.startActivity(PermissionHelper.getAppDetailsSettingsIntent(context)) } }
                        },
                        onFixAccessibility = {
                            preferences.beginAuthorizedExternalFlow()
                            runCatching { context.startActivity(PermissionHelper.getAccessibilitySettingsIntent()) }
                        },
                        onFixBattery = {
                            preferences.beginAuthorizedExternalFlow()
                            runCatching { context.startActivity(PermissionHelper.getBatteryOptimizationSettingsIntent(context)) }
                                .onFailure { runCatching { context.startActivity(PermissionHelper.getAppDetailsSettingsIntent(context)) } }
                        },
                        onFixSafeDns = onNavigateToWellbeing,
                        onFixDeviceAdmin = {
                            preferences.grantTemporarySettingsAuthorization()
                            runCatching { context.startActivity(AegisDeviceAdminReceiver.createActivateAdminIntent(context)) }
                        },
                        onFixAiModel = onNavigateToEdits,
                        onFixPrivateDns = {
                            preferences.beginAuthorizedExternalFlow()
                            runCatching { context.startActivity(Intent(Settings.ACTION_WIRELESS_SETTINGS)) }
                                .onFailure { runCatching { context.startActivity(Intent(Settings.ACTION_SETTINGS)) } }
                        },
                        onFixExternalVpn = {
                            preferences.beginAuthorizedExternalFlow()
                            runCatching { context.startActivity(Intent(Settings.ACTION_VPN_SETTINGS)) }
                                .onFailure { runCatching { context.startActivity(Intent(Settings.ACTION_SETTINGS)) } }
                        }
                    )
                }

                // 5. Shifted Monitoring & Control Hub Gateways (previously bottom of Home)
                item(key = "status_gateways") {
                    LuxurySectionHeader(
                        title = "Monitoring & Tools",
                        accentColor = AegisPurple,
                        modifier = Modifier.widthIn(max = 600.dp)
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 600.dp)
                            .testTag("status_navigation_section"),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        StatusDestinationGatewayCard(
                            title = "Focus & Safety Hub",
                            subtitle = "Study timer & daily app budgets",
                            icon = Icons.AutoMirrored.Filled.MenuBook,
                            gradientColors = listOf(AegisElectricBlue, AegisElectricBlue),
                            surfaceTint = listOf(AegisCardBackground, AegisCardBackground),
                            borderColor = AegisCardBorder,
                            accentColor = AegisElectricBlue,
                            onClick = {
                                AegisSoundEffects.playTap(context)
                                onNavigateToFocusHub()
                            },
                            testTag = "status_open_focus_hub_button"
                        )

                        StatusDestinationGatewayCard(
                            title = "Security Progress",
                            subtitle = "Blocked applications & security history",
                            icon = Icons.Default.Assessment,
                            gradientColors = listOf(AegisEmeraldTeal, AegisEmeraldTeal),
                            surfaceTint = listOf(AegisCardBackground, AegisCardBackground),
                            borderColor = AegisCardBorder,
                            accentColor = AegisEmeraldTeal,
                            onClick = {
                                AegisSoundEffects.playTap(context)
                                onNavigateToProgress()
                            },
                            testTag = "status_open_progress_button"
                        )

                        StatusDestinationGatewayCard(
                            title = "Wellbeing & Safe DNS",
                            subtitle = "Strict Deen Safe DNS, Bedtime & App Budgets",
                            icon = Icons.Default.Dns,
                            gradientColors = listOf(AegisChampagneGold, AegisChampagneGold),
                            surfaceTint = listOf(AegisCardBackground, AegisCardBackground),
                            borderColor = AegisCardBorder,
                            accentColor = AegisChampagneGold,
                            onClick = {
                                AegisSoundEffects.playTap(context)
                                onNavigateToWellbeing()
                            },
                            testTag = "status_open_wellbeing_button"
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StatusKeyValueRow(
    label: String,
    value: String,
    valueColor: Color,
    tintedBackground: Boolean = false
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(if (tintedBackground) Color.White.copy(alpha = 0.62f) else Color.White.copy(alpha = 0.28f))
            .padding(horizontal = 10.dp, vertical = 7.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .weight(1f)
                .padding(end = 10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(valueColor.copy(alpha = 0.78f))
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = label,
                color = AegisTextSecondary,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                fontFamily = ClassicalBodyFont,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Surface(
            shape = RoundedCornerShape(8.dp),
            color = valueColor.copy(alpha = 0.10f),
            border = BorderStroke(0.8.dp, valueColor.copy(alpha = 0.22f)),
            modifier = Modifier.widthIn(max = 185.dp)
        ) {
            Text(
                text = value,
                color = valueColor,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = ClassicalBodyFont,
                textAlign = TextAlign.End,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
            )
        }
    }
}

@Composable
private fun StatusDestinationGatewayCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    gradientColors: List<Color>,
    surfaceTint: List<Color>,
    borderColor: Color,
    accentColor: Color,
    onClick: () -> Unit,
    testTag: String
) {
    val cardShape = RoundedCornerShape(16.dp)
    Surface(
        onClick = onClick,
        shape = cardShape,
        color = AegisCardBackground,
        shadowElevation = 0.dp,
        border = BorderStroke(1.dp, AegisCardBorder),
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 600.dp)
            .heightIn(min = 72.dp)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(brush = Brush.linearGradient(colors = gradientColors)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = AegisOnPrimaryWhite,
                        modifier = Modifier.size(22.dp)
                    )
                }

                Spacer(modifier = Modifier.width(14.dp))

                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = title,
                        color = AegisTextPrimary,
                        fontSize = 15.5.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = ClassicalDisplayFont
                    )
                    Text(
                        text = subtitle,
                        color = AegisTextSecondary,
                        fontSize = 12.sp,
                        fontFamily = ClassicalBodyFont
                    )
                }
            }

            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(accentColor.copy(alpha = 0.12f))
                    .border(1.dp, accentColor.copy(alpha = 0.25f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = "Open $title",
                    tint = accentColor,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

private data class BypassDiagnosticItem(
    val title: String,
    val detail: String,
    val fixTag: String,
    val actionLabel: String,
    val onFix: () -> Unit
)

@Composable
private fun BypassShieldDiagnosticsCard(
    hasOverlay: Boolean,
    hasAccessibility: Boolean,
    hasBattery: Boolean,
    safeDnsEnabled: Boolean,
    isDeviceAdmin: Boolean,
    isModelLoaded: Boolean,
    networkBypass: NetworkBypassReport,
    onFixOverlay: () -> Unit,
    onFixAccessibility: () -> Unit,
    onFixBattery: () -> Unit,
    onFixSafeDns: () -> Unit,
    onFixDeviceAdmin: () -> Unit,
    onFixAiModel: () -> Unit,
    onFixPrivateDns: () -> Unit,
    onFixExternalVpn: () -> Unit
) {
    val gaps = remember(
        hasOverlay,
        hasAccessibility,
        hasBattery,
        safeDnsEnabled,
        isDeviceAdmin,
        isModelLoaded,
        networkBypass
    ) {
        buildList {
            if (networkBypass.isExternalVpnActive) {
                add(
                    BypassDiagnosticItem(
                        title = "Competing VPN Detected",
                        detail = "Another VPN may bypass Safe DNS filtering.",
                        fixTag = "audit_fix_external_vpn",
                        actionLabel = "CHECK",
                        onFix = onFixExternalVpn
                    )
                )
            }
            if (networkBypass.isPrivateDnsBypassing) {
                add(
                    BypassDiagnosticItem(
                        title = "Custom Private DNS Override",
                        detail = "${networkBypass.privateDnsSpecifier ?: "Custom DNS"} overrides Safe DNS.",
                        fixTag = "audit_fix_private_dns",
                        actionLabel = "OPEN",
                        onFix = onFixPrivateDns
                    )
                )
            }
            if (!hasOverlay) {
                add(
                    BypassDiagnosticItem(
                        title = "Overlay Lockout Disabled",
                        detail = "Blocked screens cannot pop above apps.",
                        fixTag = "audit_fix_overlay",
                        actionLabel = "FIX",
                        onFix = onFixOverlay
                    )
                )
            }
            if (!hasAccessibility) {
                add(
                    BypassDiagnosticItem(
                        title = "Accessibility Guard Off",
                        detail = "Foreground app & URL inspection paused.",
                        fixTag = "audit_fix_accessibility",
                        actionLabel = "FIX",
                        onFix = onFixAccessibility
                    )
                )
            }
            if (!hasBattery) {
                add(
                    BypassDiagnosticItem(
                        title = "Battery Saver May Kill Shield",
                        detail = "Allow unrestricted background power.",
                        fixTag = "audit_fix_battery",
                        actionLabel = "FIX",
                        onFix = onFixBattery
                    )
                )
            }
            if (!safeDnsEnabled) {
                add(
                    BypassDiagnosticItem(
                        title = "Safe DNS Filter Off",
                        detail = "Enable Strict Family DNS for network-wide protection.",
                        fixTag = "audit_fix_safedns",
                        actionLabel = "ENABLE",
                        onFix = onFixSafeDns
                    )
                )
            }
            if (!isDeviceAdmin) {
                add(
                    BypassDiagnosticItem(
                        title = "Device Admin Anti-Tamper Off",
                        detail = "Activate admin guard to prevent uninstall bypass.",
                        fixTag = "audit_fix_admin",
                        actionLabel = "FIX",
                        onFix = onFixDeviceAdmin
                    )
                )
            }
            if (!isModelLoaded) {
                add(
                    BypassDiagnosticItem(
                        title = "On-Device AI Model Missing",
                        detail = "Load or download a .tflite classifier in Edits.",
                        fixTag = "audit_fix_model",
                        actionLabel = "LOAD",
                        onFix = onFixAiModel
                    )
                )
            }
        }
    }

    CyberCard(
        borderColor = if (gaps.isEmpty()) AegisEmeraldBorder else AegisGoldBorder,
        tone = if (gaps.isEmpty()) CyberCardTone.EMERALD else CyberCardTone.GOLD,
        contentPadding = 14.dp,
        modifier = Modifier
            .widthIn(max = 600.dp)
            .testTag("status_bypass_audit_card")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f).padding(end = 8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(11.dp))
                        .background(if (gaps.isEmpty()) AegisEmeraldTeal else AegisWarningAmber),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (gaps.isEmpty()) Icons.Default.Security else Icons.Default.Warning,
                        contentDescription = "Bypass Shield Diagnostics",
                        tint = AegisOnPrimaryWhite,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Bypass Shield Diagnostics",
                        color = AegisTextPrimary,
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = ClassicalDisplayFont,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (gaps.isEmpty()) {
                            "All 8 bypass defenses active & verified"
                        } else {
                            "${gaps.size} vulnerability gap${if (gaps.size > 1) "s" else ""} found • 1-tap fix ready"
                        },
                        color = AegisTextSecondary,
                        fontSize = 11.sp,
                        fontFamily = ClassicalBodyFont
                    )
                }
            }
            StatusPill(
                label = if (gaps.isEmpty()) "ARMED" else "${gaps.size} GAPS",
                isActive = gaps.isEmpty(),
                activeColor = AegisEmeraldTeal,
                inactiveColor = AegisWarningAmber
            )
        }

        if (gaps.isNotEmpty()) {
            HorizontalDivider(
                color = AegisGoldBorder.copy(alpha = 0.5f),
                modifier = Modifier.padding(vertical = 10.dp)
            )
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                gaps.take(4).forEach { gap ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color.White.copy(alpha = 0.72f))
                            .border(1.dp, AegisCardBorder.copy(alpha = 0.65f), RoundedCornerShape(12.dp))
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                            Text(
                                text = gap.title,
                                color = AegisTextPrimary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = ClassicalBodyFont,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = gap.detail,
                                color = AegisTextSecondary,
                                fontSize = 10.5.sp,
                                fontFamily = ClassicalBodyFont,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Button(
                            onClick = gap.onFix,
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = AegisPrimaryCyan,
                                contentColor = AegisOnPrimaryWhite
                            ),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag(gap.fixTag)
                        ) {
                            Text(
                                text = gap.actionLabel,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = ClassicalBodyFont
                            )
                        }
                    }
                }
            }
        }
    }
}
