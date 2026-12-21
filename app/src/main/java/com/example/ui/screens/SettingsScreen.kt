package com.example.ui.screens

import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Face
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Password
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material3.BasicAlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.LanguageMode
import com.example.data.ThemeMode
import com.example.ui.MainUiState
import com.example.ui.components.PinDotsIndicator
import com.example.ui.components.PinKeypad
import com.example.ui.theme.LocalShieldStatusColors
import com.example.util.PermissionHelper

@Composable
fun SettingsScreen(
    uiState: MainUiState,
    onBiometricToggle: (Boolean) -> Unit,
    onSelfGuardToggle: (Boolean) -> Unit,
    onBootToggle: (Boolean) -> Unit,
    onThemeChange: (ThemeMode) -> Unit,
    onLanguageChange: (LanguageMode) -> Unit,
    onVerifyCurrentPin: (String) -> Boolean,
    onSaveNewPin: (pin: String, pinLength: Int) -> Unit,
) {
    val context = LocalContext.current
    val statusColors = LocalShieldStatusColors.current
    val config = uiState.config
    val perms = uiState.permissions
    var showChangePinDialog by remember { mutableStateOf(false) }

    val versionName = remember {
        try {
            context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: "1.0"
        } catch (_: Exception) {
            "1.0"
        }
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
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            item {
                Text(
                    text = stringResource(R.string.settings_title),
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                )
            }

            // Security section
            item {
                val hasFace = remember(context) { PermissionHelper.hasFaceHardware(context) }
                SettingsSection(title = stringResource(R.string.settings_section_security)) {
                    SettingsSwitchRow(
                        icon = if (hasFace) Icons.Rounded.Face else Icons.Rounded.Fingerprint,
                        title = stringResource(R.string.settings_biometric_title),
                        subtitle = if (perms.isBiometricAvailable) {
                            stringResource(R.string.settings_biometric_desc)
                        } else {
                            stringResource(R.string.onboarding_bio_unavailable)
                        },
                        checked = config.isBiometricEnabled && perms.isBiometricAvailable,
                        enabled = perms.isBiometricAvailable,
                        onCheckedChange = onBiometricToggle,
                        testTag = "settings_biometric_switch",
                    )

                    if (hasFace && perms.isBiometricAvailable && config.isBiometricEnabled) {
                        SectionDivider()

                        SettingsClickRow(
                            icon = Icons.Rounded.Face,
                            title = stringResource(R.string.settings_face_instant_title),
                            subtitle = stringResource(R.string.settings_face_instant_desc),
                            onClick = { PermissionHelper.openBiometricSettings(context) },
                            testTag = "settings_face_instant_row",
                        )
                    }

                    SectionDivider()

                    SettingsClickRow(
                        icon = Icons.Rounded.Password,
                        title = stringResource(R.string.settings_change_pin_title),
                        subtitle = stringResource(R.string.settings_change_pin_desc, config.pinLength),
                        onClick = { showChangePinDialog = true },
                        testTag = "settings_change_pin_row",
                    )

                    SectionDivider()

                    SettingsSwitchRow(
                        icon = Icons.Rounded.Security,
                        title = stringResource(R.string.settings_self_guard_title),
                        subtitle = stringResource(R.string.settings_self_guard_desc),
                        checked = config.isSelfGuardEnabled,
                        enabled = true,
                        onCheckedChange = onSelfGuardToggle,
                        testTag = "settings_self_guard_switch",
                    )
                }
            }

            // Background & Battery section
            item {
                SettingsSection(title = stringResource(R.string.settings_section_background)) {
                    SettingsSwitchRow(
                        icon = Icons.Rounded.PowerSettingsNew,
                        title = stringResource(R.string.settings_boot_title),
                        subtitle = stringResource(R.string.settings_boot_desc),
                        checked = config.isStartOnBootEnabled,
                        enabled = true,
                        onCheckedChange = onBootToggle,
                        testTag = "settings_boot_switch",
                    )

                    SectionDivider()

                    SettingsClickRow(
                        icon = Icons.Rounded.BatteryChargingFull,
                        title = stringResource(R.string.perm_battery_title),
                        subtitle = if (perms.isIgnoringBatteryOptimizations) {
                            stringResource(R.string.status_granted)
                        } else {
                            stringResource(R.string.perm_battery_desc)
                        },
                        trailingBadge = if (perms.isIgnoringBatteryOptimizations) {
                            stringResource(R.string.status_ready)
                        } else {
                            stringResource(R.string.perm_battery_recommended)
                        },
                        trailingBadgePositive = perms.isIgnoringBatteryOptimizations,
                        onClick = { PermissionHelper.openBatteryOptimizationSettings(context) },
                        testTag = "settings_battery_row",
                    )

                    SectionDivider()

                    Text(
                        text = stringResource(R.string.settings_battery_note),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                    )
                }
            }

            // Appearance & Language section
            item {
                SettingsSection(title = stringResource(R.string.settings_section_appearance)) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DarkMode,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp),
                            )
                            Text(
                                text = stringResource(R.string.settings_theme_title),
                                style = MaterialTheme.typography.titleMedium,
                            )
                        }

                        val themeModes = listOf(ThemeMode.SYSTEM, ThemeMode.LIGHT, ThemeMode.DARK)
                        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                            themeModes.forEachIndexed { index, mode ->
                                SegmentedButton(
                                    selected = config.themeMode == mode,
                                    onClick = { onThemeChange(mode) },
                                    shape = SegmentedButtonDefaults.itemShape(index, themeModes.size),
                                    modifier = Modifier.testTag("theme_${mode.storageKey}"),
                                ) {
                                    Text(
                                        text = stringResource(
                                            when (mode) {
                                                ThemeMode.SYSTEM -> R.string.theme_system
                                                ThemeMode.LIGHT -> R.string.theme_light
                                                ThemeMode.DARK -> R.string.theme_dark
                                            }
                                        ),
                                        maxLines = 1,
                                    )
                                }
                            }
                        }
                    }

                    SectionDivider()

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Language,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp),
                            )
                            Text(
                                text = stringResource(R.string.settings_language_title),
                                style = MaterialTheme.typography.titleMedium,
                            )
                        }

                        val langModes = listOf(LanguageMode.SYSTEM, LanguageMode.VI, LanguageMode.EN)
                        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                            langModes.forEachIndexed { index, mode ->
                                SegmentedButton(
                                    selected = config.languageMode == mode,
                                    onClick = { onLanguageChange(mode) },
                                    shape = SegmentedButtonDefaults.itemShape(index, langModes.size),
                                    modifier = Modifier.testTag("lang_${mode.storageKey}"),
                                ) {
                                    Text(
                                        text = stringResource(
                                            when (mode) {
                                                LanguageMode.SYSTEM -> R.string.lang_auto
                                                LanguageMode.VI -> R.string.lang_vi
                                                LanguageMode.EN -> R.string.lang_en
                                            }
                                        ),
                                        maxLines = 1,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Privacy card
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    color = statusColors.protectedContainer.copy(alpha = 0.35f),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(
                                1.dp,
                                statusColors.protected.copy(alpha = 0.25f),
                                RoundedCornerShape(18.dp),
                            )
                            .padding(16.dp),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PrivacyTip,
                            contentDescription = null,
                            tint = statusColors.protected,
                            modifier = Modifier.size(22.dp),
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = stringResource(R.string.settings_section_privacy),
                                style = MaterialTheme.typography.titleMedium,
                                color = statusColors.onProtectedContainer,
                            )
                            Text(
                                text = stringResource(R.string.settings_privacy_desc),
                                style = MaterialTheme.typography.bodySmall,
                                color = statusColors.onProtectedContainer.copy(alpha = 0.85f),
                            )
                        }
                    }
                }
            }

            item {
                Text(
                    text = "${stringResource(R.string.app_name)} • ${stringResource(R.string.settings_version, versionName)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                )
            }
        }
    }

    if (showChangePinDialog) {
        val successMsg = stringResource(R.string.change_pin_success)
        ChangePinDialog(
            currentPinLength = config.pinLength,
            onVerifyCurrent = onVerifyCurrentPin,
            onDismiss = { showChangePinDialog = false },
            onPinChanged = { newPin, newLen ->
                onSaveNewPin(newPin, newLen)
                showChangePinDialog = false
                Toast.makeText(context, successMsg, Toast.LENGTH_SHORT).show()
            },
        )
    }
}

@Composable
private fun SettingsSection(
    title: String,
    content: @Composable () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(horizontal = 4.dp),
        )
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surface,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(18.dp)),
            ) {
                content()
            }
        }
    }
}

@Composable
private fun SectionDivider() {
    HorizontalDivider(
        modifier = Modifier.padding(horizontal = 16.dp),
        color = MaterialTheme.colorScheme.outlineVariant,
    )
}

@Composable
private fun SettingsSwitchRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    enabled: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = enabled) { onCheckedChange(!checked) }
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (enabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(22.dp),
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            enabled = enabled,
            modifier = Modifier.testTag(testTag),
        )
    }
}

@Composable
private fun SettingsClickRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    trailingBadge: String? = null,
    trailingBadgePositive: Boolean = false,
    onClick: () -> Unit,
    testTag: String,
) {
    val statusColors = LocalShieldStatusColors.current

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(22.dp),
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (trailingBadge != null) {
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = if (trailingBadgePositive) {
                    statusColors.protectedContainer
                } else {
                    statusColors.warningContainer
                },
            ) {
                Text(
                    text = trailingBadge,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (trailingBadgePositive) {
                        statusColors.onProtectedContainer
                    } else {
                        statusColors.onWarningContainer
                    },
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                )
            }
        }
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

private enum class ChangePinStep {
    VERIFY_OLD, ENTER_NEW, CONFIRM_NEW
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ChangePinDialog(
    currentPinLength: Int,
    onVerifyCurrent: (String) -> Boolean,
    onDismiss: () -> Unit,
    onPinChanged: (newPin: String, newLength: Int) -> Unit,
) {
    var step by remember { mutableStateOf(ChangePinStep.VERIFY_OLD) }
    var targetNewLength by remember { mutableIntStateOf(currentPinLength) }
    var newPin by remember { mutableStateOf("") }
    var entered by remember { mutableStateOf("") }
    var isError by remember { mutableStateOf(false) }
    var errorTrigger by remember { mutableIntStateOf(0) }
    var verifyAttempts by remember { mutableIntStateOf(0) }

    val activeLength = if (step == ChangePinStep.VERIFY_OLD) currentPinLength else targetNewLength

    BasicAlertDialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = stringResource(
                        when (step) {
                            ChangePinStep.VERIFY_OLD -> R.string.change_pin_verify_title
                            ChangePinStep.ENTER_NEW -> R.string.change_pin_new_title
                            ChangePinStep.CONFIRM_NEW -> R.string.change_pin_confirm_title
                        }
                    ),
                    style = MaterialTheme.typography.titleLarge,
                    textAlign = TextAlign.Center,
                )

                if (step == ChangePinStep.ENTER_NEW) {
                    Spacer(modifier = Modifier.height(14.dp))
                    SingleChoiceSegmentedButtonRow {
                        SegmentedButton(
                            selected = targetNewLength == 4,
                            onClick = {
                                targetNewLength = 4
                                entered = ""
                            },
                            shape = SegmentedButtonDefaults.itemShape(0, 2),
                        ) {
                            Text(stringResource(R.string.onboarding_pin_4))
                        }
                        SegmentedButton(
                            selected = targetNewLength == 6,
                            onClick = {
                                targetNewLength = 6
                                entered = ""
                            },
                            shape = SegmentedButtonDefaults.itemShape(1, 2),
                        ) {
                            Text(stringResource(R.string.onboarding_pin_6))
                        }
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                PinDotsIndicator(
                    pinLength = activeLength,
                    enteredLength = entered.length,
                    isError = isError,
                    errorTrigger = errorTrigger,
                )

                Spacer(modifier = Modifier.height(8.dp))

                AnimatedVisibility(visible = isError) {
                    Text(
                        text = if (step == ChangePinStep.VERIFY_OLD) {
                            stringResource(
                                R.string.lock_wrong_pin,
                                verifyAttempts.coerceAtMost(com.example.data.SessionLockManager.MAX_ATTEMPTS),
                                com.example.data.SessionLockManager.MAX_ATTEMPTS,
                            )
                        } else {
                            stringResource(R.string.onboarding_pin_mismatch)
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                PinKeypad(
                    enabled = true,
                    showBiometricButton = false,
                    onDigitClick = { digit ->
                        if (entered.length < activeLength) {
                            val next = entered + digit
                            entered = next
                            isError = false
                            if (next.length == activeLength) {
                                when (step) {
                                    ChangePinStep.VERIFY_OLD -> {
                                        if (onVerifyCurrent(next)) {
                                            entered = ""
                                            verifyAttempts = 0
                                            step = ChangePinStep.ENTER_NEW
                                        } else {
                                            verifyAttempts++
                                            entered = ""
                                            isError = true
                                            errorTrigger++
                                        }
                                    }
                                    ChangePinStep.ENTER_NEW -> {
                                        newPin = next
                                        entered = ""
                                        step = ChangePinStep.CONFIRM_NEW
                                    }
                                    ChangePinStep.CONFIRM_NEW -> {
                                        if (next == newPin) {
                                            onPinChanged(next, targetNewLength)
                                        } else {
                                            entered = ""
                                            isError = true
                                            errorTrigger++
                                        }
                                    }
                                }
                            }
                        }
                    },
                    onDeleteClick = {
                        if (entered.isNotEmpty()) entered = entered.dropLast(1)
                    },
                    onBiometricClick = {},
                )

                Spacer(modifier = Modifier.height(6.dp))

                TextButton(onClick = onDismiss) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        }
    }
}
