package com.example.security

import android.app.Activity
import android.content.Context
import android.content.pm.PackageManager
import android.hardware.biometrics.BiometricManager as OsBiometricManager
import android.hardware.biometrics.BiometricPrompt as OsBiometricPrompt
import android.hardware.fingerprint.FingerprintManager
import android.os.Build
import android.os.CancellationSignal
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyInfo
import android.security.keystore.KeyProperties
import androidx.annotation.RequiresApi
import java.security.KeyFactory
import java.security.KeyPairGenerator
import java.security.KeyStore
import java.security.MessageDigest
import java.security.Signature
import java.security.spec.ECGenParameterSpec
import javax.crypto.SecretKeyFactory

/**
 * Hardware-backed Biometric & Keystore engine built exclusively on official Android Framework APIs:
 * - Android 10+ (API 29+): android.hardware.biometrics.BiometricManager & BiometricPrompt + CryptoObject
 * - Android 9 (API 28): android.hardware.biometrics.BiometricPrompt + CryptoObject
 * - Android 7.0–8.1 (API 24–27): android.hardware.fingerprint.FingerprintManager + CryptoObject
 *
 * Uses official platform biometric & Keystore APIs exclusively.
 */
object BiometricHelper {

    private const val ANDROID_KEYSTORE = "AndroidKeyStore"
    private const val BIOMETRIC_SIGNING_ALIAS = "life_companion_hw_biometric_ecdsa_v1"

    enum class BiometricStatus {
        AVAILABLE,
        NONE_ENROLLED,
        UNAVAILABLE
    }

    data class HardwareSecurityReport(
        val apiLevel: Int,
        val officialEngine: String,
        val biometricStatus: BiometricStatus,
        val strongBiometricHardware: Boolean,
        val hasFingerprintFeature: Boolean,
        val hasFaceFeature: Boolean,
        val hasIrisFeature: Boolean,
        val hasStrongBoxKeystore: Boolean,
        val keystoreHardwareBacked: Boolean,
        val keystoreSecurityLevel: String
    )

    fun checkBiometricStatus(context: Context): BiometricStatus {
        return when {
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.R -> checkStatusApi30(context)
            Build.VERSION.SDK_INT == Build.VERSION_CODES.Q -> checkStatusApi29(context)
            else -> checkLegacyFingerprintStatus(context)
        }
    }

    @RequiresApi(Build.VERSION_CODES.R)
    private fun checkStatusApi30(context: Context): BiometricStatus {
        val manager = context.getSystemService(OsBiometricManager::class.java)
            ?: return BiometricStatus.UNAVAILABLE
        val strongStatus = manager.canAuthenticate(OsBiometricManager.Authenticators.BIOMETRIC_STRONG)
        if (strongStatus == OsBiometricManager.BIOMETRIC_SUCCESS) {
            return BiometricStatus.AVAILABLE
        }
        val weakStatus = manager.canAuthenticate(OsBiometricManager.Authenticators.BIOMETRIC_WEAK)
        return when {
            weakStatus == OsBiometricManager.BIOMETRIC_SUCCESS -> BiometricStatus.AVAILABLE
            strongStatus == OsBiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED ||
                weakStatus == OsBiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED -> BiometricStatus.NONE_ENROLLED
            else -> BiometricStatus.UNAVAILABLE
        }
    }

    @RequiresApi(Build.VERSION_CODES.Q)
    @Suppress("DEPRECATION")
    private fun checkStatusApi29(context: Context): BiometricStatus {
        val manager = context.getSystemService(OsBiometricManager::class.java)
            ?: return BiometricStatus.UNAVAILABLE
        return when (manager.canAuthenticate()) {
            OsBiometricManager.BIOMETRIC_SUCCESS -> BiometricStatus.AVAILABLE
            OsBiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED -> BiometricStatus.NONE_ENROLLED
            else -> BiometricStatus.UNAVAILABLE
        }
    }

    @Suppress("DEPRECATION")
    private fun checkLegacyFingerprintStatus(context: Context): BiometricStatus {
        val pm = context.packageManager
        if (!pm.hasSystemFeature(PackageManager.FEATURE_FINGERPRINT)) {
            return BiometricStatus.UNAVAILABLE
        }
        val fm = context.getSystemService(FingerprintManager::class.java)
            ?: return BiometricStatus.UNAVAILABLE
        return try {
            when {
                !fm.isHardwareDetected -> BiometricStatus.UNAVAILABLE
                !fm.hasEnrolledFingerprints() -> BiometricStatus.NONE_ENROLLED
                else -> BiometricStatus.AVAILABLE
            }
        } catch (_: SecurityException) {
            BiometricStatus.UNAVAILABLE
        }
    }

    fun isBiometricAvailable(context: Context): Boolean {
        return checkBiometricStatus(context) == BiometricStatus.AVAILABLE
    }

    fun isStrongHardwareAvailable(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val manager = context.getSystemService(OsBiometricManager::class.java)
            manager?.canAuthenticate(OsBiometricManager.Authenticators.BIOMETRIC_STRONG) ==
                OsBiometricManager.BIOMETRIC_SUCCESS
        } else {
            isBiometricAvailable(context)
        }
    }

    /**
     * Launches the official Android OS hardware BiometricPrompt (API 28+) with a Keystore-backed
     * CryptoObject when BIOMETRIC_STRONG is available, or FingerprintManager on API 24-27.
     * Returns a CancellationSignal that the caller can cancel if dismissed.
     */
    fun authenticate(
        activity: Activity,
        title: String,
        subtitle: String,
        negativeButtonText: String,
        onSuccess: () -> Unit,
        onSuccessWithProof: (hardwareCryptoVerified: Boolean) -> Unit = { onSuccess() },
        onLegacyListening: (CancellationSignal) -> Unit = {},
        onError: (String) -> Unit,
        onFallbackToPin: () -> Unit
    ): CancellationSignal? {
        if (!isBiometricAvailable(activity)) {
            onFallbackToPin()
            return null
        }

        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            authenticateApi28Plus(
                activity = activity,
                title = title,
                subtitle = subtitle,
                negativeButtonText = negativeButtonText,
                onSuccess = onSuccess,
                onSuccessWithProof = onSuccessWithProof,
                onError = onError,
                onFallbackToPin = onFallbackToPin
            )
        } else {
            authenticateLegacyFingerprint(
                context = activity,
                onSuccess = onSuccess,
                onSuccessWithProof = onSuccessWithProof,
                onLegacyListening = onLegacyListening,
                onError = onError,
                onFallbackToPin = onFallbackToPin
            )
        }
    }

    @RequiresApi(Build.VERSION_CODES.P)
    private fun authenticateApi28Plus(
        activity: Activity,
        title: String,
        subtitle: String,
        negativeButtonText: String,
        onSuccess: () -> Unit,
        onSuccessWithProof: (Boolean) -> Unit,
        onError: (String) -> Unit,
        onFallbackToPin: () -> Unit
    ): CancellationSignal {
        val executor = activity.mainExecutor
        val cancellationSignal = CancellationSignal()
        val strongAvailable = isStrongHardwareAvailable(activity)
        val cryptoSignature = if (strongAvailable) prepareHardwareSignature() else null

        val builder = OsBiometricPrompt.Builder(activity)
            .setTitle(title)
            .setSubtitle(subtitle)
            .setNegativeButton(negativeButtonText, executor) { _, _ ->
                onFallbackToPin()
            }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && cryptoSignature == null) {
            builder.setAllowedAuthenticators(
                OsBiometricManager.Authenticators.BIOMETRIC_STRONG or
                    OsBiometricManager.Authenticators.BIOMETRIC_WEAK
            )
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            builder.setConfirmationRequired(true)
        }

        val prompt = builder.build()
        val callback = object : OsBiometricPrompt.AuthenticationCallback() {
            override fun onAuthenticationSucceeded(result: OsBiometricPrompt.AuthenticationResult) {
                super.onAuthenticationSucceeded(result)
                var cryptoVerified = false
                val sig = result.cryptoObject?.signature
                if (sig != null) {
                    cryptoVerified = try {
                        sig.update("LIFE_COMPANION_HW_PROOF".toByteArray(Charsets.UTF_8))
                        sig.sign().isNotEmpty()
                    } catch (_: Exception) {
                        false
                    }
                }
                onSuccessWithProof(cryptoVerified)
            }

            override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                super.onAuthenticationError(errorCode, errString)
                if (errorCode == OsBiometricPrompt.BIOMETRIC_ERROR_USER_CANCELED ||
                    errorCode == OsBiometricPrompt.BIOMETRIC_ERROR_CANCELED
                ) {
                    onFallbackToPin()
                } else {
                    onError(errString.toString())
                }
            }

            override fun onAuthenticationFailed() {
                super.onAuthenticationFailed()
                onError("Hardware biometric not recognized. Try again or use PIN.")
            }
        }

        if (cryptoSignature != null) {
            try {
                prompt.authenticate(
                    OsBiometricPrompt.CryptoObject(cryptoSignature),
                    cancellationSignal,
                    executor,
                    callback
                )
                return cancellationSignal
            } catch (_: Exception) {
                // Fall through to standard OS BiometricPrompt if device Keystore rejects CryptoObject
            }
        }

        prompt.authenticate(cancellationSignal, executor, callback)
        return cancellationSignal
    }

    @Suppress("DEPRECATION")
    private fun authenticateLegacyFingerprint(
        context: Context,
        onSuccess: () -> Unit,
        onSuccessWithProof: (Boolean) -> Unit,
        onLegacyListening: (CancellationSignal) -> Unit,
        onError: (String) -> Unit,
        onFallbackToPin: () -> Unit
    ): CancellationSignal? {
        val fm = context.getSystemService(FingerprintManager::class.java)
        if (fm == null) {
            onFallbackToPin()
            return null
        }
        val signal = CancellationSignal()
        onLegacyListening(signal)
        val sig = prepareHardwareSignature()
        val crypto = sig?.let { FingerprintManager.CryptoObject(it) }
        try {
            fm.authenticate(
                crypto,
                signal,
                0,
                object : FingerprintManager.AuthenticationCallback() {
                    override fun onAuthenticationSucceeded(result: FingerprintManager.AuthenticationResult) {
                        var verified = false
                        val resSig = result.cryptoObject?.signature
                        if (resSig != null) {
                            verified = try {
                                resSig.update("LIFE_COMPANION_HW_PROOF".toByteArray(Charsets.UTF_8))
                                resSig.sign().isNotEmpty()
                            } catch (_: Exception) {
                                false
                            }
                        }
                        onSuccessWithProof(verified)
                    }

                    override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                        if (errorCode == FingerprintManager.FINGERPRINT_ERROR_CANCELED ||
                            errorCode == FingerprintManager.FINGERPRINT_ERROR_USER_CANCELED
                        ) {
                            onFallbackToPin()
                        } else {
                            onError(errString.toString())
                        }
                    }

                    override fun onAuthenticationFailed() {
                        onError("Fingerprint not recognized. Touch sensor again or use PIN.")
                    }
                },
                null
            )
            return signal
        } catch (e: SecurityException) {
            onError(e.localizedMessage ?: "Fingerprint permission unavailable")
            onFallbackToPin()
            return null
        }
    }

    /**
     * Generates or loads an Android Keystore ECDSA P-256 signing key gated by hardware biometric
     * authentication so the device TEE / StrongBox verifies biometric hardware unlock.
     */
    private fun prepareHardwareSignature(): Signature? {
        return try {
            val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
            if (!keyStore.containsAlias(BIOMETRIC_SIGNING_ALIAS)) {
                generateBiometricKeyPair()
            }
            val privateKey = try {
                keyStore.getKey(BIOMETRIC_SIGNING_ALIAS, null) as? java.security.PrivateKey
            } catch (_: Exception) {
                // Re-generate if invalidated by new biometric enrollment
                keyStore.deleteEntry(BIOMETRIC_SIGNING_ALIAS)
                generateBiometricKeyPair()
                keyStore.getKey(BIOMETRIC_SIGNING_ALIAS, null) as? java.security.PrivateKey
            } ?: return null

            Signature.getInstance("SHA256withECDSA").apply {
                initSign(privateKey)
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun generateBiometricKeyPair() {
        val kpg = KeyPairGenerator.getInstance(KeyProperties.KEY_ALGORITHM_EC, ANDROID_KEYSTORE)
        val builder = KeyGenParameterSpec.Builder(
            BIOMETRIC_SIGNING_ALIAS,
            KeyProperties.PURPOSE_SIGN
        )
            .setAlgorithmParameterSpec(ECGenParameterSpec("secp256r1"))
            .setDigests(KeyProperties.DIGEST_SHA256)
            .setUserAuthenticationRequired(true)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            builder.setUserAuthenticationParameters(0, KeyProperties.AUTH_BIOMETRIC_STRONG)
        }
        builder.setInvalidatedByBiometricEnrollment(true)

        kpg.initialize(builder.build())
        kpg.generateKeyPair()
    }

    fun inspectHardwareSecurity(context: Context): HardwareSecurityReport {
        val pm = context.packageManager
        val status = checkBiometricStatus(context)
        val strong = isStrongHardwareAvailable(context)
        val hasFingerprint = pm.hasSystemFeature(PackageManager.FEATURE_FINGERPRINT)
        val hasFace = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            pm.hasSystemFeature(PackageManager.FEATURE_FACE)
        } else false
        val hasIris = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            pm.hasSystemFeature(PackageManager.FEATURE_IRIS)
        } else false
        val hasStrongBox = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            pm.hasSystemFeature(PackageManager.FEATURE_STRONGBOX_KEYSTORE)
        } else false

        val engine = when {
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q ->
                "Official Android OS android.hardware.biometrics.BiometricManager & BiometricPrompt"
            Build.VERSION.SDK_INT == Build.VERSION_CODES.P ->
                "Official Android OS android.hardware.biometrics.BiometricPrompt (API 28)"
            else ->
                "Official Android OS android.hardware.fingerprint.FingerprintManager (API 24–27)"
        }

        var hardwareBacked = false
        var secLevel = "Software"
        try {
            val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
            val vaultKey = keyStore.getKey("life_companion_vault_aes256_key", null) as? javax.crypto.SecretKey
            if (vaultKey != null) {
                val factory = SecretKeyFactory.getInstance(vaultKey.algorithm, ANDROID_KEYSTORE)
                val keyInfo = factory.getKeySpec(vaultKey, KeyInfo::class.java) as KeyInfo
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    val lvl = keyInfo.securityLevel
                    hardwareBacked = lvl == KeyProperties.SECURITY_LEVEL_TRUSTED_ENVIRONMENT ||
                        lvl == KeyProperties.SECURITY_LEVEL_STRONGBOX
                    secLevel = when (lvl) {
                        KeyProperties.SECURITY_LEVEL_STRONGBOX -> "StrongBox Hardware Security Module"
                        KeyProperties.SECURITY_LEVEL_TRUSTED_ENVIRONMENT -> "Trusted Execution Environment (TEE)"
                        KeyProperties.SECURITY_LEVEL_SOFTWARE -> "Software"
                        else -> "Hardware / Unknown ($lvl)"
                    }
                } else {
                    hardwareBacked = (KeyInfo::class.java.getMethod("isInsideSecurityHardware").invoke(keyInfo) as? Boolean) == true
                    secLevel = if (hardwareBacked) "Hardware Security (TEE)" else "Software"
                }
            } else {
                if (!keyStore.containsAlias(BIOMETRIC_SIGNING_ALIAS) && status == BiometricStatus.AVAILABLE) {
                    prepareHardwareSignature()
                }
                val entry = keyStore.getEntry(BIOMETRIC_SIGNING_ALIAS, null) as? KeyStore.PrivateKeyEntry
                if (entry != null) {
                    val kf = KeyFactory.getInstance(entry.privateKey.algorithm, ANDROID_KEYSTORE)
                    val info = kf.getKeySpec(entry.privateKey, KeyInfo::class.java)
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        val lvl = info.securityLevel
                        hardwareBacked = lvl == KeyProperties.SECURITY_LEVEL_TRUSTED_ENVIRONMENT ||
                            lvl == KeyProperties.SECURITY_LEVEL_STRONGBOX
                        secLevel = when (lvl) {
                            KeyProperties.SECURITY_LEVEL_STRONGBOX -> "StrongBox Hardware Security Module"
                            KeyProperties.SECURITY_LEVEL_TRUSTED_ENVIRONMENT -> "Trusted Execution Environment (TEE)"
                            else -> "Hardware / Software"
                        }
                    } else {
                        hardwareBacked = (KeyInfo::class.java.getMethod("isInsideSecurityHardware").invoke(info) as? Boolean) == true
                        secLevel = if (hardwareBacked) "Hardware Security (TEE)" else "Software"
                    }
                }
            }
        } catch (_: Exception) {
            // Keep safe defaults on emulator or uninitialized keystore
        }

        return HardwareSecurityReport(
            apiLevel = Build.VERSION.SDK_INT,
            officialEngine = engine,
            biometricStatus = status,
            strongBiometricHardware = strong,
            hasFingerprintFeature = hasFingerprint,
            hasFaceFeature = hasFace,
            hasIrisFeature = hasIris,
            hasStrongBoxKeystore = hasStrongBox,
            keystoreHardwareBacked = hardwareBacked,
            keystoreSecurityLevel = secLevel
        )
    }

    fun getAppSigningFingerprints(context: Context): List<Pair<String, String>> {
        return try {
            val signatures = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                val info = context.packageManager.getPackageInfo(
                    context.packageName,
                    PackageManager.GET_SIGNING_CERTIFICATES
                )
                val signingInfo = info.signingInfo
                if (signingInfo == null) emptyArray()
                else if (signingInfo.hasMultipleSigners()) signingInfo.apkContentsSigners
                else signingInfo.signingCertificateHistory
            } else {
                @Suppress("DEPRECATION")
                val info = context.packageManager.getPackageInfo(
                    context.packageName,
                    PackageManager.GET_SIGNATURES
                )
                @Suppress("DEPRECATION")
                info.signatures ?: emptyArray()
            }
            signatures.map { sig ->
                val bytes = sig.toByteArray()
                val sha1 = MessageDigest.getInstance("SHA-1").digest(bytes)
                    .joinToString(":") { "%02X".format(it) }
                val sha256 = MessageDigest.getInstance("SHA-256").digest(bytes)
                    .joinToString(":") { "%02X".format(it) }
                sha1 to sha256
            }
        } catch (_: Exception) {
            emptyList()
        }
    }
}
