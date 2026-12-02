package com.example.security

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.io.InputStream
import java.io.OutputStream
import java.security.KeyStore
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.SecretKey
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec
import javax.crypto.KeyGenerator

/**
 * Cryptographic engine providing:
 * 1. Android Keystore AES-256-GCM encryption for local private files & wrapped local keys.
 * 2. PBKDF2WithHmacSHA256 password/PIN hashing (never stores plaintext PINs or passwords).
 * 3. E2EE Passphrase-derived AES-256-GCM encryption for Cloud Firestore Sync & Encrypted Backups.
 */
object CryptoManager {
    private const val ANDROID_KEYSTORE = "AndroidKeyStore"
    private const val VAULT_KEY_ALIAS = "life_companion_vault_aes256_key"
    private const val AES_GCM_TRANSFORMATION = "AES/GCM/NoPadding"
    private const val GCM_TAG_LENGTH_BITS = 128
    private const val GCM_IV_LENGTH_BYTES = 12
    private const val PBKDF2_ALGORITHM = "PBKDF2WithHmacSHA256"
    private const val PBKDF2_ITERATIONS = 100_000
    private const val KEY_LENGTH_BITS = 256
    private const val SYNC_KEY_VERIFIER_PLAINTEXT = "LIFE_COMPANION_E2EE_VERIFIER_V1"

    private val secureRandom = SecureRandom()

    private fun getOrCreateKeystoreKey(): SecretKey {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        val existing = keyStore.getKey(VAULT_KEY_ALIAS, null) as? SecretKey
        if (existing != null) return existing

        val keyGenerator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
        val spec = KeyGenParameterSpec.Builder(
            VAULT_KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(KEY_LENGTH_BITS)
            .setRandomizedEncryptionRequired(true)
            .build()
        keyGenerator.init(spec)
        return keyGenerator.generateKey()
    }

    fun encryptBytesWithKeystore(plainBytes: ByteArray): ByteArray {
        val cipher = Cipher.getInstance(AES_GCM_TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKeystoreKey())
        val iv = cipher.iv
        val cipherText = cipher.doFinal(plainBytes)
        return ByteArray(1 + iv.size + cipherText.size).apply {
            this[0] = iv.size.toByte()
            System.arraycopy(iv, 0, this, 1, iv.size)
            System.arraycopy(cipherText, 0, this, 1 + iv.size, cipherText.size)
        }
    }

    fun decryptBytesWithKeystore(encryptedPayload: ByteArray): ByteArray {
        require(encryptedPayload.size > 13) { "Corrupted encrypted payload" }
        val ivLen = encryptedPayload[0].toInt() and 0xFF
        require(ivLen == GCM_IV_LENGTH_BYTES && encryptedPayload.size > 1 + ivLen) { "Invalid GCM IV length" }
        val iv = encryptedPayload.copyOfRange(1, 1 + ivLen)
        val cipherText = encryptedPayload.copyOfRange(1 + ivLen, encryptedPayload.size)
        val cipher = Cipher.getInstance(AES_GCM_TRANSFORMATION)
        cipher.init(Cipher.DECRYPT_MODE, getOrCreateKeystoreKey(), GCMParameterSpec(GCM_TAG_LENGTH_BITS, iv))
        return cipher.doFinal(cipherText)
    }

    fun encryptStreamWithKeystore(input: InputStream, output: OutputStream) {
        val plainBytes = input.readBytes()
        val encrypted = encryptBytesWithKeystore(plainBytes)
        output.write(encrypted)
        output.flush()
    }

    fun decryptStreamWithKeystore(input: InputStream): ByteArray {
        val encrypted = input.readBytes()
        return decryptBytesWithKeystore(encrypted)
    }

    fun encryptStringWithKeystore(plainText: String): String {
        val encrypted = encryptBytesWithKeystore(plainText.toByteArray(Charsets.UTF_8))
        return Base64.encodeToString(encrypted, Base64.NO_WRAP)
    }

    fun decryptStringWithKeystore(cipherBase64: String): String {
        val decoded = Base64.decode(cipherBase64, Base64.NO_WRAP)
        return String(decryptBytesWithKeystore(decoded), Charsets.UTF_8)
    }

    // --- PIN / Password Hashing (PBKDF2WithHmacSHA256) ---

    fun generateSaltBase64(): String {
        val salt = ByteArray(16)
        secureRandom.nextBytes(salt)
        return Base64.encodeToString(salt, Base64.NO_WRAP)
    }

    fun hashSecret(secret: String, saltBase64: String): String {
        val salt = Base64.decode(saltBase64, Base64.NO_WRAP)
        val spec = PBEKeySpec(secret.toCharArray(), salt, PBKDF2_ITERATIONS, KEY_LENGTH_BITS)
        val factory = SecretKeyFactory.getInstance(PBKDF2_ALGORITHM)
        val hash = factory.generateSecret(spec).encoded
        spec.clearPassword()
        return Base64.encodeToString(hash, Base64.NO_WRAP)
    }

    fun verifySecret(secret: String, saltBase64: String, expectedHashBase64: String): Boolean {
        if (saltBase64.isBlank() || expectedHashBase64.isBlank()) return false
        val actual = hashSecret(secret, saltBase64)
        return MessageDigest.isEqual(
            actual.toByteArray(Charsets.UTF_8),
            expectedHashBase64.toByteArray(Charsets.UTF_8)
        )
    }

    // --- E2EE Cloud Sync & Backup AES-256-GCM (Passphrase-Derived Key) ---

    fun deriveAesKeyFromPassphrase(passphrase: String, saltBase64: String): SecretKey {
        val salt = Base64.decode(saltBase64, Base64.NO_WRAP)
        val spec = PBEKeySpec(passphrase.toCharArray(), salt, PBKDF2_ITERATIONS, KEY_LENGTH_BITS)
        val factory = SecretKeyFactory.getInstance(PBKDF2_ALGORITHM)
        val rawKey = factory.generateSecret(spec).encoded
        spec.clearPassword()
        return SecretKeySpec(rawKey, "AES")
    }

    data class E2eeCipherPayload(
        val ivBase64: String,
        val ciphertextBase64: String,
        val checksumSha256: String
    )

    fun encryptForE2ee(
        plaintext: String,
        key: SecretKey,
        associatedData: String? = null
    ): E2eeCipherPayload {
        val iv = ByteArray(GCM_IV_LENGTH_BYTES)
        secureRandom.nextBytes(iv)
        val cipher = Cipher.getInstance(AES_GCM_TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(GCM_TAG_LENGTH_BITS, iv))
        if (!associatedData.isNullOrEmpty()) {
            cipher.updateAAD(associatedData.toByteArray(Charsets.UTF_8))
        }
        val plainBytes = plaintext.toByteArray(Charsets.UTF_8)
        val cipherBytes = cipher.doFinal(plainBytes)
        return E2eeCipherPayload(
            ivBase64 = Base64.encodeToString(iv, Base64.NO_WRAP),
            ciphertextBase64 = Base64.encodeToString(cipherBytes, Base64.NO_WRAP),
            checksumSha256 = sha256Hex(plainBytes)
        )
    }

    fun decryptForE2ee(
        ivBase64: String,
        ciphertextBase64: String,
        key: SecretKey,
        associatedData: String? = null,
        expectedChecksumSha256: String? = null
    ): String {
        val iv = Base64.decode(ivBase64, Base64.NO_WRAP)
        val cipherBytes = Base64.decode(ciphertextBase64, Base64.NO_WRAP)
        val cipher = Cipher.getInstance(AES_GCM_TRANSFORMATION)
        cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(GCM_TAG_LENGTH_BITS, iv))
        if (!associatedData.isNullOrEmpty()) {
            cipher.updateAAD(associatedData.toByteArray(Charsets.UTF_8))
        }
        val plainBytes = cipher.doFinal(cipherBytes)
        if (!expectedChecksumSha256.isNullOrBlank()) {
            val actualHex = sha256Hex(plainBytes)
            require(actualHex.equals(expectedChecksumSha256, ignoreCase = true)) {
                "E2EE integrity checksum verification failed"
            }
        }
        return String(plainBytes, Charsets.UTF_8)
    }

    fun createSyncKeyVerifier(key: SecretKey): Pair<String, String> {
        val payload = encryptForE2ee(SYNC_KEY_VERIFIER_PLAINTEXT, key, "VERIFIER")
        return payload.ivBase64 to payload.ciphertextBase64
    }

    fun verifySyncKey(key: SecretKey, ivBase64: String, verifierCipherBase64: String): Boolean {
        return try {
            val decrypted = decryptForE2ee(ivBase64, verifierCipherBase64, key, "VERIFIER")
            decrypted == SYNC_KEY_VERIFIER_PLAINTEXT
        } catch (_: Exception) {
            false
        }
    }

    fun sha256Hex(bytes: ByteArray): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(bytes)
        return digest.joinToString("") { "%02x".format(it) }
    }

    fun generateStrongPassword(
        length: Int = 16,
        includeUpper: Boolean = true,
        includeLower: Boolean = true,
        includeDigits: Boolean = true,
        includeSymbols: Boolean = true
    ): String {
        val upper = "ABCDEFGHIJKLMNOPQRSTUVWXYZ"
        val lower = "abcdefghijklmnopqrstuvwxyz"
        val digits = "0123456789"
        val symbols = "!@#\$%^&*()-_=+[]{};:,.<>?"
        val pools = mutableListOf<String>()
        if (includeUpper) pools.add(upper)
        if (includeLower) pools.add(lower)
        if (includeDigits) pools.add(digits)
        if (includeSymbols) pools.add(symbols)
        if (pools.isEmpty()) pools.add(lower + digits)

        val combined = pools.joinToString("")
        val chars = CharArray(length.coerceAtLeast(4))
        for (i in chars.indices) {
            chars[i] = if (i < pools.size) {
                pools[i][secureRandom.nextInt(pools[i].length)]
            } else {
                combined[secureRandom.nextInt(combined.length)]
            }
        }
        // Fisher-Yates shuffle
        for (i in chars.lastIndex downTo 1) {
            val j = secureRandom.nextInt(i + 1)
            val tmp = chars[i]
            chars[i] = chars[j]
            chars[j] = tmp
        }
        return String(chars)
    }

    fun getVaultDir(context: Context, vaultType: String): java.io.File {
        return java.io.File(context.filesDir, "vaults/${vaultType.lowercase()}").apply { mkdirs() }
    }
}
