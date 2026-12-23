package com.visentastudio.fichat.data.security

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyPairGenerator
import java.security.KeyStore
import java.security.PrivateKey
import java.security.PublicKey
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.KeyAgreement
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

class CryptoManager {

    companion object {
        private const val ANDROID_KEYSTORE = "AndroidKeyStore"
        private const val KEY_ALIAS = "fichat_ecdh_key"
        private const val ALGORITHM_ECDH = KeyProperties.KEY_ALGORITHM_EC
        private const val CIPHER_ALGO = "AES/GCM/NoPadding"
        private const val GCM_IV_LENGTH = 12
        private const val GCM_TAG_LENGTH = 128
    }

    private val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }

    init {
        if (!keyStore.containsAlias(KEY_ALIAS)) {
            generateKeyPair()
        }
    }

    private fun generateKeyPair() {
        val keyPairGenerator = KeyPairGenerator.getInstance(ALGORITHM_ECDH, ANDROID_KEYSTORE)
        // Ensure backward compatibility before Android 12 (API 31) where PURPOSE_AGREE_KEY is introduced.
        // For older APIs we use PURPOSE_SIGN for EC keys which behaves identically for ECDH in old keystores.
        val purpose = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
            KeyProperties.PURPOSE_AGREE_KEY
        } else {
            KeyProperties.PURPOSE_SIGN or KeyProperties.PURPOSE_VERIFY
        }

        val parameterSpec = KeyGenParameterSpec.Builder(
            KEY_ALIAS,
            purpose
        )
            .setAlgorithmParameterSpec(java.security.spec.ECGenParameterSpec("secp256r1"))
            .setUserAuthenticationRequired(false)
            .build()
            
        keyPairGenerator.initialize(parameterSpec)
        keyPairGenerator.generateKeyPair()
    }

    fun getMyPublicKeyBase64(): String {
        val entry = keyStore.getEntry(KEY_ALIAS, null) as? KeyStore.PrivateKeyEntry
        val publicKey = entry?.certificate?.publicKey
        return Base64.encodeToString(publicKey?.encoded, Base64.NO_WRAP)
    }

    private fun getMyPrivateKey(): PrivateKey {
        val entry = keyStore.getEntry(KEY_ALIAS, null) as KeyStore.PrivateKeyEntry
        return entry.privateKey
    }

    private fun convertBase64ToPublicKey(base64PublicKey: String): PublicKey {
        val keyBytes = Base64.decode(base64PublicKey, Base64.NO_WRAP)
        val keyFactory = java.security.KeyFactory.getInstance("EC")
        val keySpec = java.security.spec.X509EncodedKeySpec(keyBytes)
        return keyFactory.generatePublic(keySpec)
    }

    private fun generateSharedSecret(otherPublicKeyBase64: String): ByteArray {
        val otherPublicKey = convertBase64ToPublicKey(otherPublicKeyBase64)
        val keyAgreement = try {
            KeyAgreement.getInstance("ECDH", ANDROID_KEYSTORE)
        } catch (_: Throwable) {
            KeyAgreement.getInstance("ECDH")
        }
        keyAgreement.init(getMyPrivateKey())
        keyAgreement.doPhase(otherPublicKey, true)

        // Hash the shared secret with SHA-256 to ensure uniform AES-256 key size
        val secret = keyAgreement.generateSecret()
        return java.security.MessageDigest.getInstance("SHA-256").digest(secret)
    }

    fun isEncryptedPayload(text: String): Boolean = text.startsWith("E2E1:")

    fun encryptMessage(plaintext: String, recipientPublicKeyBase64: String): String {
        if (plaintext.isBlank() || recipientPublicKeyBase64.isBlank()) return plaintext
        return try {
            val sharedSecretBytes = generateSharedSecret(recipientPublicKeyBase64)
            val secretKey = SecretKeySpec(sharedSecretBytes, "AES")

            val cipher = Cipher.getInstance(CIPHER_ALGO)
            val iv = ByteArray(GCM_IV_LENGTH)
            SecureRandom().nextBytes(iv)

            val gcmSpec = GCMParameterSpec(GCM_TAG_LENGTH, iv)
            cipher.init(Cipher.ENCRYPT_MODE, secretKey, gcmSpec)

            val ciphertext = cipher.doFinal(plaintext.toByteArray(Charsets.UTF_8))
            val combined = iv + ciphertext
            "E2E1:" + Base64.encodeToString(combined, Base64.NO_WRAP)
        } catch (_: Throwable) {
            plaintext
        }
    }

    fun decryptMessage(encryptedBase64: String, senderPublicKeyBase64: String): String {
        if (encryptedBase64.isBlank() || senderPublicKeyBase64.isBlank()) return encryptedBase64
        val cleanPayload = if (encryptedBase64.startsWith("E2E1:")) {
            encryptedBase64.removePrefix("E2E1:")
        } else {
            encryptedBase64
        }
        return try {
            val sharedSecretBytes = generateSharedSecret(senderPublicKeyBase64)
            val secretKey = SecretKeySpec(sharedSecretBytes, "AES")

            val combined = Base64.decode(cleanPayload, Base64.NO_WRAP)
            if (combined.size <= GCM_IV_LENGTH) return encryptedBase64
            val iv = combined.copyOfRange(0, GCM_IV_LENGTH)
            val ciphertext = combined.copyOfRange(GCM_IV_LENGTH, combined.size)

            val cipher = Cipher.getInstance(CIPHER_ALGO)
            val gcmSpec = GCMParameterSpec(GCM_TAG_LENGTH, iv)
            cipher.init(Cipher.DECRYPT_MODE, secretKey, gcmSpec)

            val plaintextBytes = cipher.doFinal(ciphertext)
            String(plaintextBytes, Charsets.UTF_8)
        } catch (_: Throwable) {
            encryptedBase64
        }
    }
}
