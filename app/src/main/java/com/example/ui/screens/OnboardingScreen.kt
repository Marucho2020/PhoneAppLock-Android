package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.QueryStats
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.LanguageMode
import com.example.data.PermissionStatus
import com.example.ui.components.PinDotsIndicator
import com.example.ui.components.PinKeypad
import com.example.ui.theme.LocalShieldStatusColors
import com.example.util.PermissionHelper

private enum class OnboardingStep {
    WELCOME, CREATE_PIN, CONFIRM_PIN, PERMISSIONS
}

@Composable
fun OnboardingScreen(
    permissions: PermissionStatus,
    languageMode: LanguageMode,
    onQuickLanguageToggle: () -> Unit,
    onRefreshPermissions: () -> Unit,
    onComplete: (pin: String, pinLength: Int, biometricEnabled: Boolean) -> Unit,
) {
    val context = LocalContext.current
    var step by remember { mutableStateOf(OnboardingStep.WELCOME) }
    var pinLength by remember { mutableIntStateOf(4) }
    var createdPin by remember { mutableStateOf("") }
    var enteredPin by remember { mutableStateOf("") }
    var pinError by remember { mutableStateOf(false) }
    var errorTrigger by remember { mutableIntStateOf(0) }
    var enableBiometric by remember(permissions.isBiometricAvailable) {
        mutableStateOf(permissions.isBiometricAvailable)
    }

    val notifLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) {
        onRefreshPermissions()
    }

    BackHandler(enabled = step != OnboardingStep.WELCOME) {
        step = when (step) {
            OnboardingStep.WELCOME -> OnboardingStep.WELCOME
            OnboardingStep.CREATE_PIN -> OnboardingStep.WELCOME
            OnboardingStep.CONFIRM_PIN -> {
                enteredPin = ""
                pinError = false
                OnboardingStep.CREATE_PIN
            }
            OnboardingStep.PERMISSIONS -> OnboardingStep.CREATE_PIN
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        MaterialTheme.colorScheme.background,
                        MaterialTheme.colorScheme.surfaceContainerLow,
                        MaterialTheme.colorScheme.background,
                    )
                )
            )
            .windowInsetsPadding(WindowInsets.safeDrawing),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 560.dp)
                .padding(horizontal = 20.dp, vertical = 12.dp),
        ) {
            // Top bar with optional Back + Quick Language Toggle
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (step != OnboardingStep.WELCOME) {
                    IconButton(
                        onClick = {
                            step = when (step) {
                                OnboardingStep.CREATE_PIN -> OnboardingStep.WELCOME
                                OnboardingStep.CONFIRM_PIN -> {
                                    enteredPin = ""
                                    pinError = false
                                    OnboardingStep.CREATE_PIN
                                }
                                OnboardingStep.PERMISSIONS -> OnboardingStep.CREATE_PIN
                                OnboardingStep.WELCOME -> OnboardingStep.WELCOME
                            }
                        },
                        modifier = Modifier.testTag("onboarding_back_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.action_back),
                        )
                    }
                } else {
                    Spacer(modifier = Modifier.size(48.dp))
                }

                QuickLanguagePill(
                    languageMode = languageMode,
                    onClick = onQuickLanguageToggle,
                )
            }

            AnimatedContent(
                targetState = step,
                label = "onboarding_step",
                modifier = Modifier.weight(1f),
            ) { currentStep ->
                when (currentStep) {
                    OnboardingStep.WELCOME -> WelcomeStep(
                        onContinue = {
                            enteredPin = ""
                            pinError = false
                            step = OnboardingStep.CREATE_PIN
                        },
                    )

                    OnboardingStep.CREATE_PIN -> PinSetupStep(
                        title = stringResource(R.string.onboarding_create_pin_title),
                        subtitle = stringResource(R.string.onboarding_create_pin_subtitle),
                        showLengthSelector = true,
                        pinLength = pinLength,
                        enteredPin = enteredPin,
                        isError = false,
                        errorTrigger = 0,
                        errorMessage = null,
                        onLengthChange = { nextLen ->
                            pinLength = nextLen
                            enteredPin = ""
                        },
                        onDigitClick = { digit ->
                            if (enteredPin.length < pinLength) {
                                val next = enteredPin + digit
                                enteredPin = next
                                if (next.length == pinLength) {
                                    createdPin = next
                                    enteredPin = ""
                                    pinError = false
                                    step = OnboardingStep.CONFIRM_PIN
                                }
                            }
                        },
                        onDeleteClick = {
                            if (enteredPin.isNotEmpty()) enteredPin = enteredPin.dropLast(1)
                        },
                    )

                    OnboardingStep.CONFIRM_PIN -> PinSetupStep(
                        title = stringResource(R.string.onboarding_confirm_pin_title),
                        subtitle = stringResource(R.string.onboarding_confirm_pin_subtitle),
                        showLengthSelector = false,
                        pinLength = pinLength,
                        enteredPin = enteredPin,
                        isError = pinError,
                        errorTrigger = errorTrigger,
                        errorMessage = if (pinError) stringResource(R.string.onboarding_pin_mismatch) else null,
                        onLengthChange = {},
                        onDigitClick = { digit ->
                            if (enteredPin.length < pinLength) {
                                val next = enteredPin + digit
                                enteredPin = next
                                pinError = false
                                if (next.length == pinLength) {
                                    if (next == createdPin) {
                                        step = OnboardingStep.PERMISSIONS
                                    } else {
                                        pinError = true
                                        errorTrigger++
                                        enteredPin = ""
                                    }
                                }
                            }
                        },
                        onDeleteClick = {
                            if (enteredPin.isNotEmpty()) enteredPin = enteredPin.dropLast(1)
                        },
                    )

                    OnboardingStep.PERMISSIONS -> PermissionsSetupStep(
                        permissions = permissions,
                        enableBiometric = enableBiometric,
                        onBiometricToggle = { enableBiometric = it },
                        onRequestUsage = { PermissionHelper.openUsageAccessSettings(context) },
                        onRequestOverlay = { PermissionHelper.openOverlaySettings(context) },
                        onRequestNotifications = {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                PermissionHelper.openAppNotificationSettings(context)
                            }
                        },
                        onRequestBattery = { PermissionHelper.openBatteryOptimizationSettings(context) },
                        onOpenAppInfo = { PermissionHelper.openAppInfoSettings(context) },
                        onFinish = { onComplete(createdPin, pinLength, enableBiometric) },
                    )
                }
            }
        }
    }
}

@Composable
private fun WelcomeStep(
    onContinue: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Spacer(modifier = Modifier.height(24.dp))

            Box(
                modifier = Modifier
                    .size(92.dp)
                    .clip(RoundedCornerShape(28.dp))
                    .background(MaterialTheme.colorScheme.primary),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Shield,
                    contentDescription = stringResource(R.string.cd_shield_logo),
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(48.dp),
                )
            }

            Spacer(modifier = Modifier.height(28.dp))

            Text(
                text = stringResource(R.string.onboarding_welcome_title),
                style = MaterialTheme.typography.headlineLarge,
                color = MaterialTheme.colorScheme.onBackground,
                textAlign = TextAlign.Center,
            )

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = stringResource(R.string.onboarding_welcome_subtitle),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 8.dp),
            )

            Spacer(modifier = Modifier.height(32.dp))

            WelcomeFeatureCard(
                icon = Icons.Rounded.Schedule,
                title = stringResource(R.string.mode_session_title),
                description = stringResource(R.string.mode_session_desc),
            )
            Spacer(modifier = Modifier.height(12.dp))
            WelcomeFeatureCard(
                icon = Icons.Rounded.Lock,
                title = stringResource(R.string.mode_instant_title),
                description = stringResource(R.string.mode_instant_desc),
            )
            Spacer(modifier = Modifier.height(12.dp))
            WelcomeFeatureCard(
                icon = Icons.Rounded.BatteryChargingFull,
                title = stringResource(R.string.settings_section_privacy),
                description = stringResource(R.string.settings_privacy_desc),
            )
        }

        Spacer(modifier = Modifier.height(24.dp))

        Button(
            onClick = onContinue,
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
                .testTag("onboarding_continue_button"),
            shape = RoundedCornerShape(16.dp),
        ) {
            Text(
                text = stringResource(R.string.action_continue),
                style = MaterialTheme.typography.labelLarge,
            )
        }
    }
}

@Composable
private fun WelcomeFeatureCard(
    icon: ImageVector,
    title: String,
    description: String,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(18.dp))
                .padding(16.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp),
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun PinSetupStep(
    title: String,
    subtitle: String,
    showLengthSelector: Boolean,
    pinLength: Int,
    enteredPin: String,
    isError: Boolean,
    errorTrigger: Int,
    errorMessage: String?,
    onLengthChange: (Int) -> Unit,
    onDigitClick: (String) -> Unit,
    onDeleteClick: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground,
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )

            if (showLengthSelector) {
                Spacer(modifier = Modifier.height(20.dp))
                SingleChoiceSegmentedButtonRow(modifier = Modifier.widthIn(max = 260.dp)) {
                    SegmentedButton(
                        selected = pinLength == 4,
                        onClick = { onLengthChange(4) },
                        shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                        modifier = Modifier.testTag("pin_length_4"),
                    ) {
                        Text(stringResource(R.string.onboarding_pin_4))
                    }
                    SegmentedButton(
                        selected = pinLength == 6,
                        onClick = { onLengthChange(6) },
                        shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                        modifier = Modifier.testTag("pin_length_6"),
                    ) {
                        Text(stringResource(R.string.onboarding_pin_6))
                    }
                }
            }
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            PinDotsIndicator(
                pinLength = pinLength,
                enteredLength = enteredPin.length,
                isError = isError,
                errorTrigger = errorTrigger,
            )
            Spacer(modifier = Modifier.height(14.dp))
            AnimatedVisibility(visible = errorMessage != null) {
                Text(
                    text = errorMessage.orEmpty(),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.error,
                )
            }
            if (errorMessage == null) {
                Spacer(modifier = Modifier.height(16.dp))
            }
        }

        PinKeypad(
            enabled = true,
            showBiometricButton = false,
            onDigitClick = onDigitClick,
            onDeleteClick = onDeleteClick,
            onBiometricClick = {},
            modifier = Modifier.padding(bottom = 12.dp),
        )
    }
}

@Composable
private fun PermissionsSetupStep(
    permissions: PermissionStatus,
    enableBiometric: Boolean,
    onBiometricToggle: (Boolean) -> Unit,
    onRequestUsage: () -> Unit,
    onRequestOverlay: () -> Unit,
    onRequestNotifications: () -> Unit,
    onRequestBattery: () -> Unit,
    onOpenAppInfo: () -> Unit,
    onFinish: () -> Unit,
) {
    val statusColors = LocalShieldStatusColors.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(vertical = 8.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = stringResource(R.string.onboarding_permissions_title),
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground,
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = stringResource(R.string.onboarding_permissions_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Spacer(modifier = Modifier.height(20.dp))

            // Biometric toggle card
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(18.dp))
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Fingerprint,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.onboarding_bio_title),
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Text(
                            text = if (permissions.isBiometricAvailable) {
                                stringResource(R.string.onboarding_bio_subtitle)
                            } else {
                                stringResource(R.string.onboarding_bio_unavailable)
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(
                        checked = enableBiometric && permissions.isBiometricAvailable,
                        onCheckedChange = onBiometricToggle,
                        enabled = permissions.isBiometricAvailable,
                        modifier = Modifier.testTag("onboarding_biometric_switch"),
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            PermissionActionRow(
                icon = Icons.Rounded.QueryStats,
                title = stringResource(R.string.perm_usage_title),
                description = stringResource(R.string.perm_usage_desc),
                granted = permissions.hasUsageAccess,
                onClick = onRequestUsage,
                testTag = "perm_usage_button",
            )
            Spacer(modifier = Modifier.height(10.dp))
            PermissionActionRow(
                icon = Icons.Rounded.Layers,
                title = stringResource(R.string.perm_overlay_title),
                description = stringResource(R.string.perm_overlay_desc),
                granted = permissions.hasOverlayPermission,
                onClick = onRequestOverlay,
                testTag = "perm_overlay_button",
            )
            Spacer(modifier = Modifier.height(10.dp))
            PermissionActionRow(
                icon = Icons.Rounded.Notifications,
                title = stringResource(R.string.perm_notif_title),
                description = stringResource(R.string.perm_notif_desc),
                granted = permissions.hasNotificationPermission,
                onClick = onRequestNotifications,
                testTag = "perm_notif_button",
            )
            Spacer(modifier = Modifier.height(10.dp))
            PermissionActionRow(
                icon = Icons.Rounded.BatteryChargingFull,
                title = stringResource(R.string.perm_battery_title),
                description = stringResource(R.string.perm_battery_desc),
                granted = permissions.isIgnoringBatteryOptimizations,
                onClick = onRequestBattery,
                testTag = "perm_battery_button",
            )

            Spacer(modifier = Modifier.height(14.dp))

            // Android 13+ Allow Restricted Settings guide + Security Disclaimer
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = statusColors.warningContainer.copy(alpha = 0.45f),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(
                            width = 1.dp,
                            color = statusColors.warning.copy(alpha = 0.35f),
                            shape = RoundedCornerShape(18.dp),
                        )
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.WarningAmber,
                            contentDescription = null,
                            tint = statusColors.warning,
                            modifier = Modifier.size(20.dp),
                        )
                        Text(
                            text = stringResource(R.string.perm_restricted_title),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = statusColors.onWarningContainer,
                        )
                    }

                    Text(
                        text = stringResource(R.string.perm_restricted_steps),
                        style = MaterialTheme.typography.bodySmall,
                        color = statusColors.onWarningContainer.copy(alpha = 0.92f),
                    )

                    OutlinedButton(
                        onClick = onOpenAppInfo,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("perm_open_app_info_button"),
                    ) {
                        Text(
                            text = stringResource(R.string.perm_restricted_open_app_info),
                            style = MaterialTheme.typography.labelMedium,
                        )
                    }

                    Spacer(modifier = Modifier.height(2.dp))

                    Text(
                        text = stringResource(R.string.perm_security_warning_title),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = statusColors.onWarningContainer,
                    )
                    Text(
                        text = stringResource(R.string.perm_security_warning_body),
                        style = MaterialTheme.typography.bodySmall,
                        color = statusColors.onWarningContainer.copy(alpha = 0.88f),
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        Column(modifier = Modifier.fillMaxWidth()) {
            Button(
                onClick = onFinish,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("onboarding_finish_button"),
                shape = RoundedCornerShape(16.dp),
            ) {
                Text(
                    text = stringResource(R.string.onboarding_start_using),
                    style = MaterialTheme.typography.labelLarge,
                )
            }
            if (!permissions.hasCorePermissions) {
                TextButton(
                    onClick = onFinish,
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .testTag("onboarding_skip_permissions"),
                ) {
                    Text(stringResource(R.string.action_skip))
                }
            }
        }
    }
}

@Composable
fun PermissionActionRow(
    icon: ImageVector,
    title: String,
    description: String,
    granted: Boolean,
    onClick: () -> Unit,
    testTag: String,
) {
    val statusColors = LocalShieldStatusColors.current

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(enabled = !granted, onClick = onClick)
            .testTag(testTag),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .border(
                    width = 1.dp,
                    color = if (granted) {
                        statusColors.protected.copy(alpha = 0.35f)
                    } else {
                        MaterialTheme.colorScheme.outlineVariant
                    },
                    shape = RoundedCornerShape(16.dp),
                )
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .background(
                        if (granted) statusColors.protectedContainer else MaterialTheme.colorScheme.surfaceContainerHigh
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (granted) statusColors.protected else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp),
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            if (granted) {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = stringResource(R.string.status_granted),
                    tint = statusColors.protected,
                    modifier = Modifier.size(24.dp),
                )
            } else {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                ) {
                    Text(
                        text = stringResource(R.string.action_grant),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    )
                }
            }
        }
    }
}

@Composable
fun QuickLanguagePill(
    languageMode: LanguageMode,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val currentCode = when (languageMode) {
        LanguageMode.VI -> "VI"
        LanguageMode.EN -> "EN"
        LanguageMode.SYSTEM -> {
            val sysLang = context.resources.configuration.locales.get(0)?.language ?: "en"
            if (sysLang == "vi") "VI" else "EN"
        }
    }

    Surface(
        onClick = onClick,
        modifier = modifier.testTag("quick_language_toggle"),
        shape = RoundedCornerShape(50),
        color = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Row(
            modifier = Modifier
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(50))
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.Language,
                contentDescription = stringResource(R.string.cd_toggle_language),
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(16.dp),
            )
            Text(
                text = currentCode,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}
