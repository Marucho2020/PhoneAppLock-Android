package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.LockMode
import com.example.data.SessionLockManager
import com.example.ui.components.AppIconImage
import com.example.ui.components.PinDotsIndicator
import com.example.ui.components.PinKeypad
import com.example.ui.theme.LocalShieldStatusColors
import kotlinx.coroutines.delay

@Composable
fun LockScreenContent(
    isSelfGuard: Boolean,
    appLabel: String,
    targetPackage: String?,
    lockMode: LockMode,
    pinLength: Int,
    showBiometricButton: Boolean,
    verifyPin: (String) -> Boolean,
    getRemainingLockoutSeconds: () -> Int,
    onUnlockSuccess: () -> Unit,
    onPinFailed: () -> Int,
    onBiometricClick: () -> Unit,
    onBackToHome: (() -> Unit)? = null,
) {
    val haptic = LocalHapticFeedback.current
    val statusColors = LocalShieldStatusColors.current

    var enteredPin by remember { mutableStateOf("") }
    var isError by remember { mutableStateOf(false) }
    var errorTrigger by remember { mutableIntStateOf(0) }
    var failedAttempts by remember { mutableIntStateOf(0) }
    var lockoutSeconds by remember { mutableIntStateOf(getRemainingLockoutSeconds()) }

    LaunchedEffect(lockoutSeconds) {
        if (lockoutSeconds > 0) {
            delay(1_000L)
            lockoutSeconds = getRemainingLockoutSeconds()
        }
    }

    LaunchedEffect(isError, errorTrigger) {
        if (isError) {
            delay(700L)
            isError = false
        }
    }

    val isLockedOut = lockoutSeconds > 0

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
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 24.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            // Top mode pill
            Surface(
                shape = RoundedCornerShape(50),
                color = MaterialTheme.colorScheme.surfaceContainer,
                tonalElevation = 1.dp,
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = if (lockMode == LockMode.SESSION_UNTIL_SCREEN_OFF) {
                            Icons.Rounded.Schedule
                        } else {
                            Icons.Rounded.Lock
                        },
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = stringResource(
                            if (lockMode == LockMode.SESSION_UNTIL_SCREEN_OFF) {
                                R.string.lock_mode_hint_session
                            } else {
                                R.string.lock_mode_hint_instant
                            }
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            // Center emblem & status
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth(),
            ) {
                if (isSelfGuard || targetPackage.isNullOrBlank()) {
                    Box(
                        modifier = Modifier
                            .size(76.dp)
                            .clip(RoundedCornerShape(22.dp))
                            .background(MaterialTheme.colorScheme.primary),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Shield,
                            contentDescription = stringResource(R.string.cd_shield_logo),
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(40.dp),
                        )
                    }
                } else {
                    Box(contentAlignment = Alignment.BottomEnd) {
                        AppIconImage(
                            packageName = targetPackage,
                            size = 76.dp,
                            cornerRadius = 22.dp,
                        )
                        Box(
                            modifier = Modifier
                                .size(26.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Lock,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(14.dp),
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                Text(
                    text = if (isSelfGuard) {
                        stringResource(R.string.lock_self_title)
                    } else {
                        appLabel
                    },
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                    textAlign = TextAlign.Center,
                )

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = stringResource(R.string.lock_app_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )

                Spacer(modifier = Modifier.height(28.dp))

                PinDotsIndicator(
                    pinLength = pinLength,
                    enteredLength = enteredPin.length,
                    isError = isError || isLockedOut,
                    errorTrigger = errorTrigger,
                )

                Spacer(modifier = Modifier.height(14.dp))

                AnimatedVisibility(visible = isLockedOut || isError) {
                    Text(
                        text = if (isLockedOut) {
                            stringResource(R.string.lock_too_many_attempts, lockoutSeconds)
                        } else {
                            stringResource(
                                R.string.lock_wrong_pin,
                                failedAttempts.coerceAtMost(SessionLockManager.MAX_ATTEMPTS),
                                SessionLockManager.MAX_ATTEMPTS,
                            )
                        },
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Medium,
                        color = if (isLockedOut) statusColors.warning else MaterialTheme.colorScheme.error,
                    )
                }
                if (!isLockedOut && !isError) {
                    Spacer(modifier = Modifier.height(16.dp))
                }
            }

            // Keypad + Back to Home
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth(),
            ) {
                PinKeypad(
                    enabled = !isLockedOut,
                    showBiometricButton = showBiometricButton && !isLockedOut,
                    onDigitClick = { digit ->
                        if (isLockedOut || enteredPin.length >= pinLength) return@PinKeypad
                        val nextPin = enteredPin + digit
                        enteredPin = nextPin
                        if (nextPin.length == pinLength) {
                            if (verifyPin(nextPin)) {
                                enteredPin = ""
                                onUnlockSuccess()
                            } else {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                failedAttempts = onPinFailed()
                                lockoutSeconds = getRemainingLockoutSeconds()
                                isError = true
                                errorTrigger++
                                enteredPin = ""
                            }
                        }
                    },
                    onDeleteClick = {
                        if (enteredPin.isNotEmpty()) {
                            enteredPin = enteredPin.dropLast(1)
                        }
                    },
                    onBiometricClick = onBiometricClick,
                )

                Spacer(modifier = Modifier.height(12.dp))

                if (onBackToHome != null) {
                    TextButton(
                        onClick = onBackToHome,
                        modifier = Modifier.testTag("lock_back_home_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Home,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(text = stringResource(R.string.lock_return_home))
                    }
                } else {
                    Spacer(modifier = Modifier.height(48.dp))
                }
            }
        }
    }
}
