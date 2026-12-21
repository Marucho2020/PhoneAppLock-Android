package com.example.util

import android.hardware.biometrics.BiometricManager as PlatformBiometricManager
import android.hardware.biometrics.BiometricPrompt as PlatformBiometricPrompt
import android.os.Build
import android.os.CancellationSignal
import androidx.annotation.RequiresApi
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import java.util.concurrent.atomic.AtomicBoolean

object BiometricHelper {

    /**
     * Shows the system biometric prompt configured for frictionless Face Unlock
     * (no extra confirmation button requested) while supporting Fingerprint on
     * devices without face recognition.
     *
     * Returns a cancellation handle that callers can invoke if the host window stops.
     */
    fun showPrompt(
        activity: FragmentActivity,
        title: String,
        subtitle: String,
        negativeButtonText: String,
        onSuccess: () -> Unit,
        onFallbackToPin: () -> Unit,
    ): (() -> Unit)? {
        if (activity.isFinishing || activity.isDestroyed) {
            return null
        }
        if (!PermissionHelper.isBiometricAvailable(activity)) {
            onFallbackToPin()
            return null
        }

        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            showPlatformPrompt(
                activity = activity,
                title = title,
                subtitle = subtitle,
                negativeButtonText = negativeButtonText,
                onSuccess = onSuccess,
                onFallbackToPin = onFallbackToPin,
            )
        } else {
            showLegacyCompatPrompt(
                activity = activity,
                title = title,
                subtitle = subtitle,
                negativeButtonText = negativeButtonText,
                onSuccess = onSuccess,
                onFallbackToPin = onFallbackToPin,
            )
        }
    }

    @RequiresApi(Build.VERSION_CODES.Q)
    private fun showPlatformPrompt(
        activity: FragmentActivity,
        title: String,
        subtitle: String,
        negativeButtonText: String,
        onSuccess: () -> Unit,
        onFallbackToPin: () -> Unit,
    ): (() -> Unit)? {
        val executor = ContextCompat.getMainExecutor(activity)
        val delivered = AtomicBoolean(false)
        val cancelledByCaller = AtomicBoolean(false)
        val cancellationSignal = CancellationSignal()

        val builder = PlatformBiometricPrompt.Builder(activity)
            .setTitle(title)
            .setSubtitle(subtitle)
            // Request implicit/instant unlock on Face recognition without an extra Confirm tap.
            .setConfirmationRequired(false)
            .setNegativeButton(negativeButtonText, executor) { _, _ ->
                if (delivered.compareAndSet(false, true)) {
                    onFallbackToPin()
                }
            }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            // BIOMETRIC_WEAK covers Class 2 (2D) Face, Class 3 (3D) Face, and Fingerprint
            // on older/fingerprint-only devices without binding a CryptoObject.
            builder.setAllowedAuthenticators(
                PlatformBiometricManager.Authenticators.BIOMETRIC_WEAK
            )
        }

        val callback = object : PlatformBiometricPrompt.AuthenticationCallback() {
            override fun onAuthenticationSucceeded(
                result: PlatformBiometricPrompt.AuthenticationResult?,
            ) {
                super.onAuthenticationSucceeded(result)
                if (delivered.compareAndSet(false, true)) {
                    onSuccess()
                }
            }

            override fun onAuthenticationError(errorCode: Int, errString: CharSequence?) {
                super.onAuthenticationError(errorCode, errString)
                if (!cancelledByCaller.get() && delivered.compareAndSet(false, true)) {
                    onFallbackToPin()
                }
            }

            override fun onAuthenticationFailed() {
                super.onAuthenticationFailed()
                // Keep system prompt active so user can retry Face/Fingerprint.
            }
        }

        return try {
            builder.build().authenticate(cancellationSignal, executor, callback)
            val cancelAction: () -> Unit = {
                cancelledByCaller.set(true)
                if (!cancellationSignal.isCanceled) {
                    cancellationSignal.cancel()
                }
            }
            cancelAction
        } catch (_: Exception) {
            if (delivered.compareAndSet(false, true)) {
                onFallbackToPin()
            }
            null
        }
    }

    private fun showLegacyCompatPrompt(
        activity: FragmentActivity,
        title: String,
        subtitle: String,
        negativeButtonText: String,
        onSuccess: () -> Unit,
        onFallbackToPin: () -> Unit,
    ): (() -> Unit)? {
        val executor = ContextCompat.getMainExecutor(activity)
        val delivered = AtomicBoolean(false)
        val cancelledByCaller = AtomicBoolean(false)

        val callback = object : BiometricPrompt.AuthenticationCallback() {
            override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                super.onAuthenticationSucceeded(result)
                if (delivered.compareAndSet(false, true)) {
                    onSuccess()
                }
            }

            override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                super.onAuthenticationError(errorCode, errString)
                if (!cancelledByCaller.get() && delivered.compareAndSet(false, true)) {
                    onFallbackToPin()
                }
            }

            override fun onAuthenticationFailed() {
                super.onAuthenticationFailed()
                // Keep system prompt active for retry.
            }
        }

        val promptInfo = BiometricPrompt.PromptInfo.Builder()
            .setTitle(title)
            .setSubtitle(subtitle)
            .setNegativeButtonText(negativeButtonText)
            .setAllowedAuthenticators(BiometricManager.Authenticators.BIOMETRIC_WEAK)
            .setConfirmationRequired(false)
            .build()

        return try {
            val prompt = BiometricPrompt(activity, executor, callback)
            prompt.authenticate(promptInfo)
            val cancelAction: () -> Unit = {
                cancelledByCaller.set(true)
                prompt.cancelAuthentication()
            }
            cancelAction
        } catch (_: Exception) {
            if (delivered.compareAndSet(false, true)) {
                onFallbackToPin()
            }
            null
        }
    }
}
