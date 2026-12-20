package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.QueryStats
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.LockMode
import com.example.ui.MainUiState
import com.example.ui.theme.LocalShieldStatusColors
import com.example.util.PermissionHelper

@Composable
fun DashboardScreen(
    uiState: MainUiState,
    onQuickLanguageToggle: () -> Unit,
    onMasterToggle: (Boolean) -> Unit,
    onLockModeSelect: (LockMode) -> Unit,
    onLockNowClick: () -> Unit,
    onLockSettingsApp: () -> Unit,
    onDismissSettingsTip: () -> Unit,
    onOpenAppsTab: () -> Unit,
    onRefreshPermissions: () -> Unit,
) {
    val context = LocalContext.current
    val statusColors = LocalShieldStatusColors.current
    val config = uiState.config
    val perms = uiState.permissions
    val lockedCount = config.lockedPackages.size
    val isSessionUnlocked = config.lockMode == LockMode.SESSION_UNTIL_SCREEN_OFF && uiState.session.isSessionUnlocked
    val isSettingsLocked = uiState.settingsPackageName in config.lockedPackages

    val notifLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) {
        onRefreshPermissions()
    }

    val heroState = when {
        !perms.hasCorePermissions -> HeroVisualState.SETUP_NEEDED
        !config.isMasterEnabled -> HeroVisualState.PAUSED
        lockedCount == 0 -> HeroVisualState.NO_APPS
        isSessionUnlocked -> HeroVisualState.SESSION_OPEN
        else -> HeroVisualState.PROTECTING
    }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.primary),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Shield,
                                contentDescription = stringResource(R.string.cd_shield_logo),
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                        Text(
                            text = stringResource(R.string.dashboard_title),
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                    }

                    QuickLanguagePill(
                        languageMode = config.languageMode,
                        onClick = onQuickLanguageToggle,
                    )
                }
            }

            // Hero Status Card
            item {
                HeroStatusCard(
                    heroState = heroState,
                    lockedCount = lockedCount,
                    masterEnabled = config.isMasterEnabled,
                    onMasterToggle = onMasterToggle,
                    onLockNowClick = onLockNowClick,
                    onOpenAppsTab = onOpenAppsTab,
                )
            }

            // Lock Mode Selector
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = stringResource(R.string.dashboard_mode_section_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 4.dp),
                    )

                    ModeOptionCard(
                        selected = config.lockMode == LockMode.SESSION_UNTIL_SCREEN_OFF,
                        icon = Icons.Rounded.Schedule,
                        title = stringResource(R.string.mode_session_title),
                        badge = stringResource(R.string.mode_session_badge),
                        description = stringResource(R.string.mode_session_desc),
                        onClick = { onLockModeSelect(LockMode.SESSION_UNTIL_SCREEN_OFF) },
                        testTag = "mode_card_session",
                    )

                    ModeOptionCard(
                        selected = config.lockMode == LockMode.RE_LOCK_ON_EXIT,
                        icon = Icons.Rounded.Lock,
                        title = stringResource(R.string.mode_instant_title),
                        badge = null,
                        description = stringResource(R.string.mode_instant_desc),
                        onClick = { onLockModeSelect(LockMode.RE_LOCK_ON_EXIT) },
                        testTag = "mode_card_instant",
                    )
                }
            }

            // Protect System Settings suggestion card (auto-hides once locked or dismissed)
            if (!isSettingsLocked && !config.isSettingsTipDismissed) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                        ),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(
                                    width = 1.dp,
                                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.25f),
                                    shape = RoundedCornerShape(20.dp),
                                )
                                .padding(16.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.Top,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Settings,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(22.dp),
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = stringResource(R.string.dashboard_settings_tip_title),
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = stringResource(R.string.dashboard_settings_tip_desc),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f),
                                    )
                                }
                                IconButton(
                                    onClick = onDismissSettingsTip,
                                    modifier = Modifier.testTag("dismiss_settings_tip"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = stringResource(R.string.action_cancel),
                                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            FilledTonalButton(
                                onClick = onLockSettingsApp,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("lock_settings_app_button"),
                                shape = RoundedCornerShape(14.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Lock,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(stringResource(R.string.dashboard_settings_tip_action))
                            }
                        }
                    }
                }
            }

            // Protection Readiness / Permissions card
            item {
                if (perms.allRecommendedReady) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        color = statusColors.protectedContainer.copy(alpha = 0.55f),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(
                                    width = 1.dp,
                                    color = statusColors.protected.copy(alpha = 0.25f),
                                    shape = RoundedCornerShape(16.dp),
                                )
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.VerifiedUser,
                                contentDescription = null,
                                tint = statusColors.protected,
                                modifier = Modifier.size(22.dp),
                            )
                            Text(
                                text = stringResource(R.string.dashboard_health_all_good),
                                style = MaterialTheme.typography.titleSmall,
                                color = statusColors.onProtectedContainer,
                            )
                        }
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = stringResource(R.string.dashboard_health_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 4.dp),
                        )
                        if (!perms.hasUsageAccess) {
                            PermissionActionRow(
                                icon = Icons.Rounded.QueryStats,
                                title = stringResource(R.string.perm_usage_title),
                                description = stringResource(R.string.perm_usage_desc),
                                granted = false,
                                onClick = { PermissionHelper.openUsageAccessSettings(context) },
                                testTag = "dash_perm_usage",
                            )
                        }
                        if (!perms.hasOverlayPermission) {
                            PermissionActionRow(
                                icon = Icons.Rounded.Layers,
                                title = stringResource(R.string.perm_overlay_title),
                                description = stringResource(R.string.perm_overlay_desc),
                                granted = false,
                                onClick = { PermissionHelper.openOverlaySettings(context) },
                                testTag = "dash_perm_overlay",
                            )
                        }
                        if (!perms.hasNotificationPermission) {
                            PermissionActionRow(
                                icon = Icons.Rounded.Notifications,
                                title = stringResource(R.string.perm_notif_title),
                                description = stringResource(R.string.perm_notif_desc),
                                granted = false,
                                onClick = {
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                        notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    } else {
                                        PermissionHelper.openAppNotificationSettings(context)
                                    }
                                },
                                testTag = "dash_perm_notif",
                            )
                        }
                        if (!perms.isIgnoringBatteryOptimizations) {
                            PermissionActionRow(
                                icon = Icons.Rounded.BatteryChargingFull,
                                title = stringResource(R.string.perm_battery_title),
                                description = stringResource(R.string.perm_battery_desc),
                                granted = false,
                                onClick = { PermissionHelper.openBatteryOptimizationSettings(context) },
                                testTag = "dash_perm_battery",
                            )
                        }
                    }
                }
            }

            // Manage Locked Apps shortcut
            item {
                Surface(
                    onClick = onOpenAppsTab,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dashboard_manage_apps_button"),
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(18.dp))
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Apps,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.dashboard_manage_apps),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = stringResource(R.string.dashboard_locked_count, lockedCount),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(8.dp)) }
        }
    }
}

private enum class HeroVisualState {
    PROTECTING, SESSION_OPEN, PAUSED, SETUP_NEEDED, NO_APPS
}

@Composable
private fun HeroStatusCard(
    heroState: HeroVisualState,
    lockedCount: Int,
    masterEnabled: Boolean,
    onMasterToggle: (Boolean) -> Unit,
    onLockNowClick: () -> Unit,
    onOpenAppsTab: () -> Unit,
) {
    val statusColors = LocalShieldStatusColors.current

    val accentColor by animateColorAsState(
        targetValue = when (heroState) {
            HeroVisualState.PROTECTING -> statusColors.protected
            HeroVisualState.SESSION_OPEN, HeroVisualState.SETUP_NEEDED -> statusColors.warning
            HeroVisualState.PAUSED, HeroVisualState.NO_APPS -> MaterialTheme.colorScheme.secondary
        },
        animationSpec = tween(250),
        label = "hero_accent",
    )

    val containerBg by animateColorAsState(
        targetValue = when (heroState) {
            HeroVisualState.PROTECTING -> statusColors.protectedContainer.copy(alpha = 0.45f)
            HeroVisualState.SESSION_OPEN, HeroVisualState.SETUP_NEEDED -> statusColors.warningContainer.copy(alpha = 0.48f)
            HeroVisualState.PAUSED, HeroVisualState.NO_APPS -> MaterialTheme.colorScheme.surfaceContainer
        },
        animationSpec = tween(250),
        label = "hero_bg",
    )

    val icon: ImageVector = when (heroState) {
        HeroVisualState.PROTECTING -> Icons.Rounded.VerifiedUser
        HeroVisualState.SESSION_OPEN -> Icons.Rounded.LockOpen
        HeroVisualState.SETUP_NEEDED -> Icons.Rounded.WarningAmber
        HeroVisualState.PAUSED -> Icons.Rounded.Shield
        HeroVisualState.NO_APPS -> Icons.Rounded.Apps
    }

    val title = stringResource(
        when (heroState) {
            HeroVisualState.PROTECTING -> R.string.dashboard_status_protecting
            HeroVisualState.SESSION_OPEN -> R.string.dashboard_status_unlocked_session
            HeroVisualState.SETUP_NEEDED -> R.string.dashboard_status_setup_needed
            HeroVisualState.PAUSED -> R.string.dashboard_status_paused
            HeroVisualState.NO_APPS -> R.string.dashboard_status_no_apps
        }
    )

    val subtitle = when (heroState) {
        HeroVisualState.PROTECTING -> stringResource(R.string.dashboard_subtitle_protecting, lockedCount)
        HeroVisualState.SESSION_OPEN -> stringResource(R.string.dashboard_subtitle_unlocked_session, lockedCount)
        HeroVisualState.SETUP_NEEDED -> stringResource(R.string.dashboard_subtitle_setup_needed)
        HeroVisualState.PAUSED -> stringResource(R.string.dashboard_subtitle_paused)
        HeroVisualState.NO_APPS -> stringResource(R.string.dashboard_subtitle_no_apps)
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(containerBg, MaterialTheme.colorScheme.surface),
                )
            )
            .border(
                width = 1.dp,
                color = accentColor.copy(alpha = 0.30f),
                shape = RoundedCornerShape(24.dp),
            )
            .padding(20.dp),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(CircleShape)
                        .background(accentColor.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(30.dp),
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                Switch(
                    checked = masterEnabled,
                    onCheckedChange = onMasterToggle,
                    modifier = Modifier.testTag("master_protection_switch"),
                )
            }

            AnimatedVisibility(visible = heroState == HeroVisualState.SESSION_OPEN) {
                Column(modifier = Modifier.padding(top = 16.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.padding(bottom = 10.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.BatteryChargingFull,
                            contentDescription = null,
                            tint = statusColors.protected,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = stringResource(R.string.dashboard_battery_sleeping),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }

                    Button(
                        onClick = onLockNowClick,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("dashboard_lock_now_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.action_lock_now),
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }
                }
            }

            AnimatedVisibility(visible = heroState == HeroVisualState.NO_APPS) {
                FilledTonalButton(
                    onClick = onOpenAppsTab,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 16.dp)
                        .height(48.dp)
                        .testTag("dashboard_pick_apps_cta"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Apps,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(stringResource(R.string.dashboard_manage_apps))
                }
            }
        }
    }
}

@Composable
private fun ModeOptionCard(
    selected: Boolean,
    icon: ImageVector,
    title: String,
    badge: String?,
    description: String,
    onClick: () -> Unit,
    testTag: String,
) {
    val borderColor by animateColorAsState(
        targetValue = if (selected) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.outlineVariant
        },
        animationSpec = tween(180),
        label = "mode_border",
    )

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .testTag(testTag),
        shape = RoundedCornerShape(18.dp),
        color = if (selected) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.28f)
        } else {
            MaterialTheme.colorScheme.surface
        },
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .border(
                    width = if (selected) 1.5.dp else 1.dp,
                    color = borderColor,
                    shape = RoundedCornerShape(18.dp),
                )
                .padding(16.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(
                        if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(22.dp),
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    if (badge != null) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                        ) {
                            Text(
                                text = badge,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            if (selected) {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp),
                )
            }
        }
    }
}
