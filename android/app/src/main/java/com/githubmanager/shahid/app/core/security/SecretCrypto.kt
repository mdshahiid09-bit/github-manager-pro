package com.githubmanager.shahid.app.core.security

import android.util.Base64
import com.goterl.lazysodium.LazySodiumAndroid
import com.goterl.lazysodium.SodiumAndroid
import com.goterl.lazysodium.interfaces.Box

interface SecretEncryptor {
    fun encryptForGitHubSecret(base64PublicKey: String, secretValue: String): String
}

class LibSodiumSecretEncryptor : SecretEncryptor {
    private val lazySodium by lazy { LazySodiumAndroid(SodiumAndroid()) }

    override fun encryptForGitHubSecret(base64PublicKey: String, secretValue: String): String {
        val publicKeyBytes = Base64.decode(base64PublicKey, Base64.DEFAULT)
        val messageBytes = secretValue.toByteArray(Charsets.UTF_8)
        val cipherBytes = ByteArray(messageBytes.size + Box.SEALBYTES)
        val success = lazySodium.cryptoBoxSeal(cipherBytes, messageBytes, messageBytes.size.toLong(), publicKeyBytes)
        if (!success) {
            throw IllegalStateException("Failed to encrypt secret with libsodium sealed box")
        }
        return Base64.encodeToString(cipherBytes, Base64.NO_WRAP)
    }
}
