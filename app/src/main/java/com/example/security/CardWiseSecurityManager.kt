package com.example.security

import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity

sealed class BiometricAvailability {
    data class Available(
        val supportsStrongBiometric: Boolean,
        val supportsWeakBiometric: Boolean,
        val supportsDeviceCredential: Boolean
    ) : BiometricAvailability() {
        val label: String
            get() = when {
                supportsStrongBiometric || supportsWeakBiometric -> "Fingerprint / Face Unlock & Device PIN Ready"
                supportsDeviceCredential -> "Device PIN / Pattern / Password Ready"
                else -> "Authentication Ready"
            }
    }

    data class Unavailable(val reason: String, val canEnroll: Boolean = false) : BiometricAvailability()
}

object CardWiseSecurityManager {

    private const val PREFS_NAME = "cardwise_security_prefs"
    private const val KEY_LOCK_ENABLED = "biometric_lock_enabled"
    private const val KEY_LOCK_TIMEOUT_SEC = "app_lock_timeout_seconds"
    private const val KEY_LAST_BACKGROUND_MS = "last_background_ms"
    private const val KEY_PRIVACY_SHIELD = "privacy_screen_shield"
    private const val KEY_HAS_LOCAL_OVERRIDE = "has_local_lock_override"

    val TIMEOUT_OPTIONS: List<Pair<Int, String>> = listOf(
        0 to "Immediately",
        60 to "After 1 minute",
        300 to "After 5 minutes",
        900 to "After 15 minutes"
    )

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun isLockEnabledLocal(context: Context): Boolean =
        prefs(context).getBoolean(KEY_LOCK_ENABLED, false)

    fun hasLocalLockSetting(context: Context): Boolean =
        prefs(context).getBoolean(KEY_HAS_LOCAL_OVERRIDE, false)

    fun setLockEnabledLocal(context: Context, enabled: Boolean) {
        prefs(context).edit()
            .putBoolean(KEY_LOCK_ENABLED, enabled)
            .putBoolean(KEY_HAS_LOCAL_OVERRIDE, true)
            .apply()
    }

    fun getLockTimeoutSeconds(context: Context): Int =
        prefs(context).getInt(KEY_LOCK_TIMEOUT_SEC, 0)

    fun setLockTimeoutSeconds(context: Context, seconds: Int) {
        prefs(context).edit().putInt(KEY_LOCK_TIMEOUT_SEC, seconds.coerceAtLeast(0)).apply()
    }

    fun isPrivacyShieldEnabled(context: Context): Boolean =
        prefs(context).getBoolean(KEY_PRIVACY_SHIELD, false)

    fun setPrivacyShieldEnabled(context: Context, enabled: Boolean) {
        prefs(context).edit().putBoolean(KEY_PRIVACY_SHIELD, enabled).apply()
    }

    fun recordAppBackgrounded(context: Context, nowMs: Long = System.currentTimeMillis()) {
        prefs(context).edit().putLong(KEY_LAST_BACKGROUND_MS, nowMs).apply()
    }

    fun shouldRelockOnResume(context: Context, nowMs: Long = System.currentTimeMillis()): Boolean {
        val p = prefs(context)
        if (!p.getBoolean(KEY_LOCK_ENABLED, false)) return false
        val lastBg = p.getLong(KEY_LAST_BACKGROUND_MS, 0L)
        if (lastBg <= 0L) return false
        val timeoutMs = p.getInt(KEY_LOCK_TIMEOUT_SEC, 0).coerceAtLeast(0) * 1000L
        return (nowMs - lastBg) >= timeoutMs
    }

    fun clearBackgroundTimestamp(context: Context) {
        prefs(context).edit().remove(KEY_LAST_BACKGROUND_MS).apply()
    }

    /**
     * Unwraps Compose/Theme ContextWrappers safely to obtain the hosting FragmentActivity.
     */
    fun findFragmentActivity(context: Context): FragmentActivity? {
        var current: Context? = context
        while (current is ContextWrapper) {
            if (current is FragmentActivity) return current
            current = current.baseContext
        }
        return null
    }

    /**
     * Uses BIOMETRIC_WEAK | DEVICE_CREDENTIAL so BOTH Fingerprint and Class 2/3 Face Unlock
     * plus PIN/Pattern/Password fallback work reliably across Android devices.
     */
    private fun allowedAuthenticators(): Int =
        BiometricManager.Authenticators.BIOMETRIC_WEAK or
            BiometricManager.Authenticators.DEVICE_CREDENTIAL

    fun checkAvailability(context: Context): BiometricAvailability {
        val manager = BiometricManager.from(context)
        val strongOk = manager.canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_STRONG) == BiometricManager.BIOMETRIC_SUCCESS
        val weakOk = manager.canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_WEAK) == BiometricManager.BIOMETRIC_SUCCESS
        val credOk = manager.canAuthenticate(BiometricManager.Authenticators.DEVICE_CREDENTIAL) == BiometricManager.BIOMETRIC_SUCCESS

        if (strongOk || weakOk || credOk) {
            return BiometricAvailability.Available(
                supportsStrongBiometric = strongOk,
                supportsWeakBiometric = weakOk,
                supportsDeviceCredential = credOk
            )
        }

        return when (manager.canAuthenticate(allowedAuthenticators())) {
            BiometricManager.BIOMETRIC_ERROR_NO_HARDWARE ->
                BiometricAvailability.Unavailable("No biometric hardware found on this device. Set up a device screen lock PIN to enable protection.", canEnroll = true)
            BiometricManager.BIOMETRIC_ERROR_HW_UNAVAILABLE ->
                BiometricAvailability.Unavailable("Biometric sensor is temporarily busy. Please try again in a moment.")
            BiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED ->
                BiometricAvailability.Unavailable("No fingerprint, face unlock, or screen lock PIN is enrolled on this device yet.", canEnroll = true)
            BiometricManager.BIOMETRIC_ERROR_SECURITY_UPDATE_REQUIRED ->
                BiometricAvailability.Unavailable("A device security update is required before biometrics can be used.")
            else ->
                BiometricAvailability.Unavailable("Biometric authentication is not available on this device.", canEnroll = true)
        }
    }

    fun openEnrollmentSettings(context: Context): Boolean {
        val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            Intent(Settings.ACTION_BIOMETRIC_ENROLL).apply {
                putExtra(
                    Settings.EXTRA_BIOMETRIC_AUTHENTICATORS_ALLOWED,
                    allowedAuthenticators()
                )
            }
        } else {
            Intent(Settings.ACTION_SECURITY_SETTINGS)
        }
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return runCatching { context.startActivity(intent); true }
            .getOrElse {
                runCatching {
                    val fallback = Intent(Settings.ACTION_SECURITY_SETTINGS).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    context.startActivity(fallback)
                    true
                }.getOrDefault(false)
            }
    }

    /**
     * Prompts AndroidX BiometricPrompt supporting Fingerprint, Face Unlock (Class 2 & 3),
     * and Device PIN/Pattern/Password fallback.
     */
    fun promptUnlock(
        activity: FragmentActivity,
        title: String = "Unlock CardWise",
        subtitle: String = "Use fingerprint, face unlock, or device PIN",
        onAuthenticated: () -> Unit,
        onError: (String) -> Unit,
        onCancelled: () -> Unit = {},
        onUnavailableFallback: (String) -> Unit
    ) {
        when (val availability = checkAvailability(activity)) {
            is BiometricAvailability.Unavailable -> {
                onUnavailableFallback(availability.reason)
                return
            }
            is BiometricAvailability.Available -> Unit
        }

        val executor = ContextCompat.getMainExecutor(activity)
        val prompt = BiometricPrompt(
            activity,
            executor,
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    super.onAuthenticationSucceeded(result)
                    onAuthenticated()
                }

                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                    super.onAuthenticationError(errorCode, errString)
                    when (errorCode) {
                        BiometricPrompt.ERROR_NO_DEVICE_CREDENTIAL,
                        BiometricPrompt.ERROR_NO_BIOMETRICS,
                        BiometricPrompt.ERROR_HW_NOT_PRESENT -> onUnavailableFallback(errString.toString())
                        BiometricPrompt.ERROR_USER_CANCELED,
                        BiometricPrompt.ERROR_NEGATIVE_BUTTON,
                        BiometricPrompt.ERROR_CANCELED -> onCancelled()
                        else -> onError(errString.toString())
                    }
                }

                override fun onAuthenticationFailed() {
                    super.onAuthenticationFailed()
                    onError("Not recognized. Try again or use your device PIN.")
                }
            }
        )

        val promptInfo = BiometricPrompt.PromptInfo.Builder()
            .setTitle(title)
            .setSubtitle(subtitle)
            .setAllowedAuthenticators(allowedAuthenticators())
            .build()

        runCatching { prompt.authenticate(promptInfo) }
            .onFailure { err ->
                onError(err.localizedMessage ?: "Unable to start biometric prompt.")
            }
    }
}
