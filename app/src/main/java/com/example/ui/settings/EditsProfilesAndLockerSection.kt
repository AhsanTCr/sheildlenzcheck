package com.example.ui.settings

import android.widget.Toast
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.alerts.DiscreetAlertFormatter
import com.example.core.audio.AegisSoundEffects
import com.example.data.preferences.AegisPreferences
import com.example.data.preferences.ProtectionProfile
import com.example.data.preferences.QuickTileMode
import com.example.services.protection.ProfileAutoScheduler
import com.example.ui.components.CyberCard
import com.example.ui.components.CyberCardTone
import com.example.ui.components.StatusPill
import com.example.ui.theme.AegisCardBackground
import com.example.ui.theme.AegisCardBorder
import com.example.ui.theme.AegisEmeraldBorder
import com.example.ui.theme.AegisEmeraldSoft
import com.example.ui.theme.AegisEmeraldTeal
import com.example.ui.theme.AegisLavenderBorder
import com.example.ui.theme.AegisLavenderSoft
import com.example.ui.theme.AegisOnPrimaryWhite
import com.example.ui.theme.AegisPrimaryCyan
import com.example.ui.theme.AegisPurple
import com.example.ui.theme.AegisSurfaceElevated
import com.example.ui.theme.AegisTextMuted
import com.example.ui.theme.AegisTextPrimary
import com.example.ui.theme.AegisTextSecondary
import com.example.ui.theme.ClassicalBodyFont
import com.example.ui.theme.ClassicalDisplayFont

@Composable
internal fun QuickProtectionProfilesCard(
    activeProfile: ProtectionProfile?,
    onApplyProfile: (ProtectionProfile) -> Unit
) {
    CyberCard(
        borderColor = AegisLavenderBorder,
        tone = CyberCardTone.LAVENDER,
        contentPadding = 12.dp,
        modifier = Modifier
            .widthIn(max = 600.dp)
            .testTag("edits_quick_profiles_card")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                Text(
                    text = "Quick Protection Profiles",
                    color = AegisTextPrimary,
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = ClassicalDisplayFont
                )
                Text(
                    text = "One-tap preset bundles",
                    color = AegisTextSecondary,
                    fontSize = 11.sp,
                    fontFamily = ClassicalBodyFont
                )
            }
            StatusPill(
                label = activeProfile?.badge ?: "CUSTOM",
                isActive = activeProfile != null,
                activeColor = AegisPurple,
                inactiveColor = AegisPrimaryCyan
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            ProtectionProfile.entries.forEach { profile ->
                val isSelected = activeProfile == profile
                val accent = when (profile) {
                    ProtectionProfile.STRICT_KIDS -> AegisPurple
                    ProtectionProfile.HOMEWORK_FOCUS -> AegisPrimaryCyan
                    ProtectionProfile.BALANCED_GUARD -> AegisEmeraldTeal
                }
                val icon = when (profile) {
                    ProtectionProfile.STRICT_KIDS -> Icons.Default.Shield
                    ProtectionProfile.HOMEWORK_FOCUS -> Icons.AutoMirrored.Filled.MenuBook
                    ProtectionProfile.BALANCED_GUARD -> Icons.Default.Security
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (isSelected) accent.copy(alpha = 0.13f) else AegisCardBackground)
                        .border(
                            width = if (isSelected) 1.5.dp else 1.dp,
                            color = if (isSelected) accent else AegisCardBorder.copy(alpha = 0.6f),
                            shape = RoundedCornerShape(14.dp)
                        )
                        .clickable { onApplyProfile(profile) }
                        .padding(horizontal = 12.dp, vertical = 9.dp)
                        .testTag("profile_card_${profile.id}"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f).padding(end = 8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (isSelected) accent else accent.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = profile.title,
                                tint = if (isSelected) AegisOnPrimaryWhite else accent,
                                modifier = Modifier.size(17.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = profile.title,
                                color = AegisTextPrimary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = ClassicalDisplayFont,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = profile.subtitle,
                                color = AegisTextSecondary,
                                fontSize = 10.5.sp,
                                fontFamily = ClassicalBodyFont,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(if (isSelected) accent else AegisSurfaceElevated)
                            .border(
                                width = 1.dp,
                                color = if (isSelected) accent else AegisCardBorder,
                                shape = RoundedCornerShape(50)
                            )
                            .padding(horizontal = 9.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = if (isSelected) "ACTIVE" else "APPLY",
                            color = if (isSelected) AegisOnPrimaryWhite else AegisTextSecondary,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = ClassicalBodyFont
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun ProfileAutoSwitcherCard(
    preferences: AegisPreferences
) {
    val context = LocalContext.current
    val autoSwitchEnabled by preferences.profileAutoSwitchEnabled.collectAsState()
    val startMinutes by preferences.profileScheduleStartMinutes.collectAsState()
    val endMinutes by preferences.profileScheduleEndMinutes.collectAsState()
    val targetProfile by preferences.scheduledTargetProfile.collectAsState()
    val fallbackProfile by preferences.scheduledFallbackProfile.collectAsState()
    val lastSlot by preferences.lastAppliedAutoSwitchSlot.collectAsState()
    val discreetMode by preferences.discreetBlockingScreenMode.collectAsState()

    CyberCard(
        borderColor = AegisCardBorder,
        tone = CyberCardTone.SKY,
        contentPadding = 12.dp,
        modifier = Modifier
            .widthIn(max = 600.dp)
            .testTag("edits_profile_auto_switch_card")
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                    Text(
                        text = "Scheduled Profile Auto-Switcher",
                        color = AegisTextPrimary,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = ClassicalDisplayFont
                    )
                    Text(
                        text = if (autoSwitchEnabled) {
                            "Slot: ${lastSlot ?: "PENDING"} • ${targetProfile.title}"
                        } else {
                            "Auto-switch protection mode on schedule"
                        },
                        color = AegisTextSecondary,
                        fontSize = 11.sp,
                        fontFamily = ClassicalBodyFont
                    )
                }
                Switch(
                    checked = autoSwitchEnabled,
                    onCheckedChange = { checked ->
                        AegisSoundEffects.playTap(context)
                        preferences.setProfileAutoSwitchEnabled(checked)
                        if (checked) {
                            val applied = ProfileAutoScheduler.evaluateAndApply(preferences, forceApply = true)
                            if (applied != null) {
                                Toast.makeText(
                                    context,
                                    DiscreetAlertFormatter.autoSwitchProfileToast(discreetMode, applied.title),
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        }
                    },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = AegisOnPrimaryWhite,
                        checkedTrackColor = AegisPurple
                    ),
                    modifier = Modifier.testTag("edits_profile_auto_switch_toggle")
                )
            }

            if (autoSwitchEnabled) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ScheduleHourStepper(
                        label = "Start",
                        minuteOfDay = startMinutes,
                        onMinusHour = {
                            val next = (startMinutes - 60 + 1440) % 1440
                            preferences.setProfileScheduleWindow(next, endMinutes)
                            ProfileAutoScheduler.evaluateAndApply(preferences, forceApply = true)
                        },
                        onPlusHour = {
                            val next = (startMinutes + 60) % 1440
                            preferences.setProfileScheduleWindow(next, endMinutes)
                            ProfileAutoScheduler.evaluateAndApply(preferences, forceApply = true)
                        },
                        modifier = Modifier.weight(1f)
                    )
                    ScheduleHourStepper(
                        label = "End",
                        minuteOfDay = endMinutes,
                        onMinusHour = {
                            val next = (endMinutes - 60 + 1440) % 1440
                            preferences.setProfileScheduleWindow(startMinutes, next)
                            ProfileAutoScheduler.evaluateAndApply(preferences, forceApply = true)
                        },
                        onPlusHour = {
                            val next = (endMinutes + 60) % 1440
                            preferences.setProfileScheduleWindow(startMinutes, next)
                            ProfileAutoScheduler.evaluateAndApply(preferences, forceApply = true)
                        },
                        modifier = Modifier.weight(1f)
                    )
                }

                Text(
                    text = "Window: ${targetProfile.title}  •  Rest: ${fallbackProfile.title}",
                    color = AegisPurple,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    fontFamily = ClassicalBodyFont
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ProtectionProfile.entries.forEach { prof ->
                        val selected = targetProfile == prof
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (selected) AegisPrimaryCyan else AegisCardBackground,
                            border = BorderStroke(1.dp, if (selected) AegisPrimaryCyan else AegisCardBorder),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .clickable {
                                    preferences.setScheduledTargetProfile(prof)
                                    ProfileAutoScheduler.evaluateAndApply(preferences, forceApply = true)
                                }
                                .testTag("auto_target_${prof.id}")
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp)) {
                                Text(
                                    text = prof.badge,
                                    color = if (selected) AegisOnPrimaryWhite else AegisTextSecondary,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun QuickTileModeCard(
    preferences: AegisPreferences
) {
    val context = LocalContext.current
    val quickTileMode by preferences.quickTileMode.collectAsState()

    CyberCard(
        borderColor = AegisLavenderBorder,
        tone = CyberCardTone.LAVENDER,
        contentPadding = 12.dp,
        modifier = Modifier
            .widthIn(max = 600.dp)
            .testTag("edits_quick_tile_mode_selector")
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "Quick Settings Tile Action",
                color = AegisTextPrimary,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = ClassicalDisplayFont
            )
            Text(
                text = "Shade tile toggles ${quickTileMode.label} directly",
                color = AegisTextSecondary,
                fontSize = 11.sp,
                fontFamily = ClassicalBodyFont
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                QuickTileMode.entries.forEach { mode ->
                    val selected = quickTileMode == mode
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (selected) AegisPurple else AegisCardBackground,
                        border = BorderStroke(1.dp, if (selected) AegisPurple else AegisCardBorder),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .clickable {
                                AegisSoundEffects.playTap(context)
                                preferences.setQuickTileMode(mode)
                            }
                            .testTag("quick_tile_mode_${mode.id}")
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = mode.label,
                                color = if (selected) AegisOnPrimaryWhite else AegisTextPrimary,
                                fontSize = 12.sp,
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

@Composable
internal fun AppLockerSection(
    preferences: AegisPreferences
) {
    val context = LocalContext.current
    val enabled by preferences.appLockerEnabled.collectAsState()
    val lockedPackages by preferences.lockedAppPackages.collectAsState()
    val relockMinutes by preferences.appLockerRelockMinutes.collectAsState()
    val hasGuardianPin by preferences.hasGuardianPin.collectAsState()

    var showAppPicker by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var installedApps by remember { mutableStateOf<List<InstalledAppEntry>>(emptyList()) }
    var isLoadingApps by remember { mutableStateOf(false) }

    LaunchedEffect(showAppPicker) {
        if (showAppPicker && installedApps.isEmpty()) {
            isLoadingApps = true
            installedApps = loadInstalledLaunchableApps(context)
            isLoadingApps = false
        }
    }

    CyberCard(
        borderColor = AegisEmeraldBorder,
        tone = CyberCardTone.EMERALD,
        contentPadding = 12.dp,
        modifier = Modifier
            .widthIn(max = 600.dp)
            .testTag("edits_app_locker_card")
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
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
                            .size(34.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(AegisEmeraldTeal.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Lock,
                            contentDescription = null,
                            tint = AegisEmeraldTeal,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Individual App Locker",
                            color = AegisTextPrimary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = ClassicalDisplayFont,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = when {
                                !hasGuardianPin -> "Set a Guardian PIN to lock apps"
                                enabled -> "Armed • ${lockedPackages.size} app(s) locked"
                                else -> "Off • Gate selected apps with PIN"
                            },
                            color = if (enabled && hasGuardianPin) AegisEmeraldTeal else AegisTextSecondary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            fontFamily = ClassicalBodyFont,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Switch(
                    checked = enabled,
                    onCheckedChange = { next ->
                        AegisSoundEffects.playTap(context)
                        if (next && !hasGuardianPin) {
                            Toast.makeText(context, "Set a Guardian PIN first to lock apps", Toast.LENGTH_SHORT).show()
                        }
                        preferences.setAppLockerEnabled(next)
                    },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = AegisOnPrimaryWhite,
                        checkedTrackColor = AegisEmeraldTeal
                    ),
                    modifier = Modifier.testTag("edits_app_locker_toggle")
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Text(
                    text = "Re-lock Window After Unlock",
                    color = AegisTextSecondary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = ClassicalBodyFont
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(0 to "Every Exit", 5 to "5m", 15 to "15m", 30 to "30m").forEach { (mins, label) ->
                        val selected = relockMinutes == mins
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (selected) AegisEmeraldTeal else Color.White,
                            border = BorderStroke(1.dp, if (selected) AegisEmeraldTeal else AegisCardBorder),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .clickable {
                                    AegisSoundEffects.playTap(context)
                                    preferences.setAppLockerRelockMinutes(mins)
                                }
                                .testTag("app_locker_relock_${mins}m")
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp)) {
                                Text(
                                    text = label,
                                    color = if (selected) AegisOnPrimaryWhite else AegisTextPrimary,
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }

            Button(
                onClick = {
                    AegisSoundEffects.playTap(context)
                    searchQuery = ""
                    showAppPicker = true
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = AegisEmeraldTeal,
                    contentColor = AegisOnPrimaryWhite
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("app_locker_select_apps_button")
            ) {
                Icon(Icons.Default.Apps, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Select Locked Apps (${lockedPackages.size})",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }

    if (showAppPicker) {
        val filtered = remember(installedApps, searchQuery, lockedPackages) {
            val q = searchQuery.trim().lowercase()
            val list = if (q.isEmpty()) installedApps else installedApps.filter {
                it.label.lowercase().contains(q) || it.packageName.lowercase().contains(q)
            }
            list.sortedByDescending { lockedPackages.contains(it.packageName) }
        }
        AlertDialog(
            onDismissRequest = { showAppPicker = false },
            containerColor = AegisLavenderSoft,
            modifier = Modifier.testTag("app_locker_picker_dialog"),
            title = {
                Text(
                    text = "Lock Apps with Guardian PIN",
                    fontFamily = ClassicalDisplayFont,
                    fontWeight = FontWeight.Bold,
                    color = AegisTextPrimary
                )
            },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 380.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("Search apps...", fontSize = 12.sp) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    )
                    if (isLoadingApps) {
                        Box(modifier = Modifier.fillMaxWidth().padding(20.dp), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(color = AegisEmeraldTeal, modifier = Modifier.size(28.dp))
                        }
                    } else {
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(filtered, key = { it.packageName }) { app ->
                                val isLocked = lockedPackages.contains(app.packageName)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(if (isLocked) AegisEmeraldSoft else Color.White)
                                        .border(
                                            1.dp,
                                            if (isLocked) AegisEmeraldBorder else AegisCardBorder,
                                            RoundedCornerShape(12.dp)
                                        )
                                        .clickable { preferences.toggleLockedAppPackage(app.packageName) }
                                        .padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        if (app.icon != null) {
                                            Image(
                                                bitmap = app.icon,
                                                contentDescription = app.label,
                                                modifier = Modifier.size(28.dp).clip(RoundedCornerShape(7.dp))
                                            )
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = app.label,
                                                color = AegisTextPrimary,
                                                fontSize = 12.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = app.packageName,
                                                color = AegisTextMuted,
                                                fontSize = 10.sp,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                    Checkbox(
                                        checked = isLocked,
                                        onCheckedChange = { preferences.toggleLockedAppPackage(app.packageName) }
                                    )
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = { showAppPicker = false },
                    colors = ButtonDefaults.buttonColors(containerColor = AegisEmeraldTeal, contentColor = AegisOnPrimaryWhite),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("app_locker_picker_done_button")
                ) {
                    Text("Done")
                }
            }
        )
    }
}

@Composable
internal fun SettingsExpandableGroupHeader(
    title: String,
    badgeText: String,
    accentColor: Color,
    expanded: Boolean,
    onToggle: () -> Unit,
    testTag: String
) {
    val chevronRotation by animateFloatAsState(
        targetValue = if (expanded) 0f else -90f,
        animationSpec = tween(durationMillis = 160),
        label = "SettingsGroupChevron"
    )
    Surface(
        onClick = onToggle,
        shape = RoundedCornerShape(14.dp),
        color = if (expanded) accentColor.copy(alpha = 0.08f) else AegisCardBackground.copy(alpha = 0.90f),
        border = BorderStroke(1.dp, accentColor.copy(alpha = if (expanded) 0.34f else 0.22f)),
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 600.dp)
            .padding(top = 6.dp)
            .heightIn(min = 48.dp)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f).padding(end = 8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .width(3.5.dp)
                        .height(16.dp)
                        .clip(RoundedCornerShape(50))
                        .background(accentColor)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = title.uppercase(),
                    color = accentColor,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 1.0.sp,
                    fontFamily = ClassicalBodyFont,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = accentColor.copy(alpha = 0.14f)
                ) {
                    Text(
                        text = badgeText,
                        color = accentColor,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = ClassicalBodyFont,
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
                Icon(
                    imageVector = Icons.Default.ExpandMore,
                    contentDescription = if (expanded) "Collapse $title" else "Expand $title",
                    tint = accentColor,
                    modifier = Modifier
                        .size(18.dp)
                        .rotate(chevronRotation)
                )
            }
        }
    }
}
