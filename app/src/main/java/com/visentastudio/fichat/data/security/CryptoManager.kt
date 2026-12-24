package com.visentastudio.fichat.data.security

import android.content.Context
import android.os.Build
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import android.util.Log
import java.security.KeyFactory
import java.security.KeyPairGenerator
import java.security.KeyStore
import java.security.MessageDigest
import java.security.PrivateKey
import java.security.PublicKey
import java.security.SecureRandom
import java.security.spec.ECGenParameterSpec
import java.security.spec.PKCS8EncodedKeySpec
import java.security.spec.X509EncodedKeySpec
import javax.crypto.Cipher
import javax.crypto.KeyAgreement
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

class CryptoManager {

    companion object {
        private const val TAG = "CryptoManager"
        private const val ANDROID_KEYSTORE = "AndroidKeyStore"
        private const val KEY_ALIAS = "fichat_ecdh_key"
        private const val LEGACY_WRAP_ALIAS = "fichat_ecdh_wrap_aes"
        private const val LEGACY_PREFS_NAME = "fichat_e2ee_legacy"
        private const val PREF_WRAPPED_PRIV = "wrapped_priv"
        private const val PREF_WRAPPED_IV = "wrapped_iv"
        private const val PREF_PUB_KEY = "pub_key"
        private const val ALGORITHM_ECDH = KeyProperties.KEY_ALGORITHM_EC
        private const val CIPHER_ALGO = "AES/GCM/NoPadding"
        private const val GCM_IV_LENGTH = 12
        private const val GCM_TAG_LENGTH = 128

        const val PREFIX_V1 = "E2E1:"
        const val PREFIX_V2 = "E2E2:"

        @Volatile
        private var appContext: Context? = null

        @Volatile
        private var cachedLegacyPrivateKey: PrivateKey? = null

        @Volatile
        private var cachedLegacyPublicKeyB64: String? = null

        fun init(context: Context) {
            appContext = context.applicationContext
        }
    }

    private val keyStore: KeyStore? = runCatching {
        KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
    }.getOrNull()

    init {
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val ks = keyStore
                if (ks != null && !ks.containsAlias(KEY_ALIAS)) {
                    generateHardwareEcdhKeyPair()
                }
            } else {
                ensureLegacyWrappedKeyPair()
            }
        }.onFailure { e ->
            Log.e(TAG, "KeyPair init failed", e)
        }
    }

    private fun generateHardwareEcdhKeyPair() {
        val keyPairGenerator = KeyPairGenerator.getInstance(ALGORITHM_ECDH, ANDROID_KEYSTORE)
        val parameterSpec = KeyGenParameterSpec.Builder(
            KEY_ALIAS,
            KeyProperties.PURPOSE_AGREE_KEY
        )
            .setAlgorithmParameterSpec(ECGenParameterSpec("secp256r1"))
            .setUserAuthenticationRequired(false)
            .build()
        keyPairGenerator.initialize(parameterSpec)
        keyPairGenerator.generateKeyPair()
    }

    private fun getOrCreateWrappingAesKey(): SecretKey? {
        val ks = keyStore ?: return null
        if (!ks.containsAlias(LEGACY_WRAP_ALIAS)) {
            val kg = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
            val spec = KeyGenParameterSpec.Builder(
                LEGACY_WRAP_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .setUserAuthenticationRequired(false)
                .build()
            kg.init(spec)
            kg.generateKey()
        }
        return (ks.getEntry(LEGACY_WRAP_ALIAS, null) as? KeyStore.SecretKeyEntry)?.secretKey
    }

    @Synchronized
    private fun ensureLegacyWrappedKeyPair() {
        if (cachedLegacyPrivateKey != null && !cachedLegacyPublicKeyB64.isNullOrBlank()) return
        val ctx = appContext ?: return
        val prefs = ctx.getSharedPreferences(LEGACY_PREFS_NAME, Context.MODE_PRIVATE)
        val wrapKey = getOrCreateWrappingAesKey() ?: return

        val savedPriv = prefs.getString(PREF_WRAPPED_PRIV, null)
        val savedIv = prefs.getString(PREF_WRAPPED_IV, null)
        val savedPub = prefs.getString(PREF_PUB_KEY, null)

        if (!savedPriv.isNullOrBlank() && !savedIv.isNullOrBlank() && !savedPub.isNullOrBlank()) {
            val unwrapped = runCatching {
                val cipher = Cipher.getInstance(CIPHER_ALGO)
                cipher.init(
                    Cipher.DECRYPT_MODE,
                    wrapKey,
                    GCMParameterSpec(GCM_TAG_LENGTH, Base64.decode(savedIv, Base64.NO_WRAP))
                )
                val pkcs8Bytes = cipher.doFinal(Base64.decode(savedPriv, Base64.NO_WRAP))
                KeyFactory.getInstance("EC").generatePrivate(PKCS8EncodedKeySpec(pkcs8Bytes))
            }.getOrNull()
            if (unwrapped != null) {
                cachedLegacyPrivateKey = unwrapped
                cachedLegacyPublicKeyB64 = savedPub
                return
            }
        }

        // Generate a fresh secp256r1 keypair and wrap its private key with AndroidKeyStore AES-GCM
        val kpg = KeyPairGenerator.getInstance("EC")
        kpg.initialize(ECGenParameterSpec("secp256r1"))
        val kp = kpg.generateKeyPair()
        val pubB64 = Base64.encodeToString(kp.public.encoded, Base64.NO_WRAP)

        val cipher = Cipher.getInstance(CIPHER_ALGO)
        cipher.init(Cipher.ENCRYPT_MODE, wrapKey)
        val wrappedPrivBytes = cipher.doFinal(kp.private.encoded)
        val ivB64 = Base64.encodeToString(cipher.iv, Base64.NO_WRAP)
        val privB64 = Base64.encodeToString(wrappedPrivBytes, Base64.NO_WRAP)

        prefs.edit()
            .putString(PREF_WRAPPED_PRIV, privB64)
            .putString(PREF_WRAPPED_IV, ivB64)
            .putString(PREF_PUB_KEY, pubB64)
            .apply()

        cachedLegacyPrivateKey = kp.private
        cachedLegacyPublicKeyB64 = pubB64
    }

    fun getMyPublicKeyBase64(): String {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val ks = keyStore ?: return ""
                if (!ks.containsAlias(KEY_ALIAS)) {
                    generateHardwareEcdhKeyPair()
                }
                val entry = ks.getEntry(KEY_ALIAS, null) as? KeyStore.PrivateKeyEntry
                val publicKey = entry?.certificate?.publicKey ?: return ""
                Base64.encodeToString(publicKey.encoded, Base64.NO_WRAP)
            } else {
                ensureLegacyWrappedKeyPair()
                cachedLegacyPublicKeyB64.orEmpty()
            }
        } catch (e: Throwable) {
            Log.e(TAG, "getMyPublicKeyBase64 failed", e)
            ""
        }
    }

    private fun getMyPrivateKey(): PrivateKey? {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val ks = keyStore ?: return null
                if (!ks.containsAlias(KEY_ALIAS)) {
                    generateHardwareEcdhKeyPair()
                }
                val entry = ks.getEntry(KEY_ALIAS, null) as? KeyStore.PrivateKeyEntry
                entry?.privateKey
            } else {
                ensureLegacyWrappedKeyPair()
                cachedLegacyPrivateKey
            }
        } catch (e: Throwable) {
            Log.e(TAG, "getMyPrivateKey failed", e)
            null
        }
    }

    private fun convertBase64ToPublicKey(base64PublicKey: String): PublicKey {
        val keyBytes = Base64.decode(base64PublicKey.trim(), Base64.NO_WRAP)
        val keyFactory = KeyFactory.getInstance("EC")
        val keySpec = X509EncodedKeySpec(keyBytes)
        return keyFactory.generatePublic(keySpec)
    }

    private fun generateSharedSecret(otherPublicKeyBase64: String): ByteArray {
        val myPrivateKey = getMyPrivateKey()
            ?: throw IllegalStateException("Local ECDH private key unavailable")
        val otherPublicKey = convertBase64ToPublicKey(otherPublicKeyBase64)
        val keyAgreement = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            try {
                KeyAgreement.getInstance("ECDH", ANDROID_KEYSTORE)
            } catch (_: Throwable) {
                KeyAgreement.getInstance("ECDH")
            }
        } else {
            KeyAgreement.getInstance("ECDH")
        }
        keyAgreement.init(myPrivateKey)
        keyAgreement.doPhase(otherPublicKey, true)

        val secret = keyAgreement.generateSecret()
        return MessageDigest.getInstance("SHA-256").digest(secret)
    }

    fun isEncryptedPayload(text: String): Boolean {
        val trimmed = text.trim()
        return trimmed.startsWith(PREFIX_V1) || trimmed.startsWith(PREFIX_V2)
    }

    /**
     * Extracts the embedded sender public key from an E2E2 envelope when it belongs
     * to a remote peer (not this device), allowing automatic key learning & refresh.
     */
    fun extractEmbeddedSenderPublicKey(payload: String): String? {
        val trimmed = payload.trim()
        if (!trimmed.startsWith(PREFIX_V2)) return null
        val body = trimmed.removePrefix(PREFIX_V2)
        val sep = body.indexOf(':')
        if (sep <= 0) return null
        val senderPub = body.substring(0, sep).trim()
        if (senderPub.length < 32) return null
        val myPub = getMyPublicKeyBase64()
        if (myPub.isNotBlank() && senderPub == myPub) return null
        return senderPub
    }

    fun encryptMessage(plaintext: String, recipientPublicKeyBase64: String): String {
        if (plaintext.isBlank() || recipientPublicKeyBase64.isBlank()) return plaintext
        return try {
            val sharedSecretBytes = generateSharedSecret(recipientPublicKeyBase64.trim())
            val secretKey = SecretKeySpec(sharedSecretBytes, "AES")

            val cipher = Cipher.getInstance(CIPHER_ALGO)
            val iv = ByteArray(GCM_IV_LENGTH)
            SecureRandom().nextBytes(iv)

            val gcmSpec = GCMParameterSpec(GCM_TAG_LENGTH, iv)
            cipher.init(Cipher.ENCRYPT_MODE, secretKey, gcmSpec)

            val ciphertext = cipher.doFinal(plaintext.toByteArray(Charsets.UTF_8))
            val combined = iv + ciphertext
            val cipherB64 = Base64.encodeToString(combined, Base64.NO_WRAP)
            val myPubKey = getMyPublicKeyBase64()
            if (myPubKey.isNotBlank()) {
                "$PREFIX_V2$myPubKey:$cipherB64"
            } else {
                "$PREFIX_V1$cipherB64"
            }
        } catch (e: Throwable) {
            Log.w(TAG, "encryptMessage failed, falling back to plaintext: ${e.message}")
            plaintext
        }
    }

    fun decryptMessage(encryptedPayload: String, peerPublicKeyBase64: String): String {
        val trimmed = encryptedPayload.trim()
        if (trimmed.isBlank()) return encryptedPayload

        // Self-describing E2E2:<senderPublicKeyBase64>:<cipherBase64>
        if (trimmed.startsWith(PREFIX_V2)) {
            val body = trimmed.removePrefix(PREFIX_V2)
            val sep = body.indexOf(':')
            if (sep <= 0 || sep >= body.lastIndex) return encryptedPayload

            val embeddedPub = body.substring(0, sep).trim()
            val cipherB64 = body.substring(sep + 1).trim()
            val myPub = getMyPublicKeyBase64()
            val peerPub = peerPublicKeyBase64.trim()

            // If I sent this message (embeddedPub == myPub), use recipient's peerPub first.
            // If peer sent this message, use embeddedPub first so decryption works even if local contact key is missing or stale.
            val candidateKeys = buildList {
                if (myPub.isNotBlank() && embeddedPub == myPub) {
                    if (peerPub.isNotBlank()) add(peerPub)
                    if (embeddedPub.isNotBlank()) add(embeddedPub)
                } else {
                    if (embeddedPub.isNotBlank()) add(embeddedPub)
                    if (peerPub.isNotBlank() && peerPub != embeddedPub) add(peerPub)
                }
            }

            for (key in candidateKeys) {
                val decoded = tryDecryptRawCipher(cipherB64, key)
                if (decoded != null) return decoded
            }
            return encryptedPayload
        }

        // Legacy E2E1:<cipherBase64>
        if (peerPublicKeyBase64.isBlank()) return encryptedPayload
        val cleanPayload = if (trimmed.startsWith(PREFIX_V1)) {
            trimmed.removePrefix(PREFIX_V1)
        } else {
            trimmed
        }
        return tryDecryptRawCipher(cleanPayload, peerPublicKeyBase64.trim()) ?: encryptedPayload
    }

    private fun tryDecryptRawCipher(cipherBase64: String, otherPublicKeyBase64: String): String? {
        if (cipherBase64.isBlank() || otherPublicKeyBase64.isBlank()) return null
        return try {
            val sharedSecretBytes = generateSharedSecret(otherPublicKeyBase64)
            val secretKey = SecretKeySpec(sharedSecretBytes, "AES")

            val combined = Base64.decode(cipherBase64, Base64.NO_WRAP)
            if (combined.size <= GCM_IV_LENGTH) return null
            val iv = combined.copyOfRange(0, GCM_IV_LENGTH)
            val ciphertext = combined.copyOfRange(GCM_IV_LENGTH, combined.size)

            val cipher = Cipher.getInstance(CIPHER_ALGO)
            val gcmSpec = GCMParameterSpec(GCM_TAG_LENGTH, iv)
            cipher.init(Cipher.DECRYPT_MODE, secretKey, gcmSpec)

            val plaintextBytes = cipher.doFinal(ciphertext)
            String(plaintextBytes, Charsets.UTF_8)
        } catch (_: Throwable) {
            null
        }
    }
}
