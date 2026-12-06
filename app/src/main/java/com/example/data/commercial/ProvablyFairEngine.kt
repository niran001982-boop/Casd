package com.example.data.commercial

import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec

data class FairRollResult(
    val serverSeed: String,
    val serverSeedHash: String,
    val clientSeed: String,
    val nonce: Long,
    val rollValue: Double,
    val hmacHex: String
)

object ProvablyFairEngine {
    private val secureRandom = SecureRandom()

    fun generateServerSeed(): String {
        val bytes = ByteArray(16)
        secureRandom.nextBytes(bytes)
        return bytes.toHex()
    }

    fun generateDefaultClientSeed(uid: String): String {
        val suffix = ByteArray(4)
        secureRandom.nextBytes(suffix)
        val cleanUid = uid.take(8).ifBlank { "collector" }
        return "$cleanUid-${suffix.toHex()}"
    }

    fun sha256(input: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
        return digest.digest(input.toByteArray(Charsets.UTF_8)).toHex()
    }

    fun hmacSha256(key: String, message: String): String {
        val mac = Mac.getInstance("HmacSHA256")
        mac.init(SecretKeySpec(key.toByteArray(Charsets.UTF_8), "HmacSHA256"))
        return mac.doFinal(message.toByteArray(Charsets.UTF_8)).toHex()
    }

    fun roll(clientSeed: String, nonce: Long): FairRollResult {
        val serverSeed = generateServerSeed()
        val serverSeedHash = sha256(serverSeed)
        val message = "$clientSeed:$nonce"
        val hmacHex = hmacSha256(serverSeed, message)
        val rollValue = hmacHexToRoll(hmacHex)
        return FairRollResult(
            serverSeed = serverSeed,
            serverSeedHash = serverSeedHash,
            clientSeed = clientSeed,
            nonce = nonce,
            rollValue = rollValue,
            hmacHex = hmacHex
        )
    }

    fun verify(
        serverSeed: String,
        expectedHash: String,
        clientSeed: String,
        nonce: Long
    ): Pair<Boolean, Double> {
        if (serverSeed.isBlank() || expectedHash.isBlank()) return false to 0.0
        val computedHash = sha256(serverSeed)
        val hmacHex = hmacSha256(serverSeed, "$clientSeed:$nonce")
        val rollValue = hmacHexToRoll(hmacHex)
        return (computedHash.equals(expectedHash, ignoreCase = true)) to rollValue
    }

    private fun hmacHexToRoll(hmacHex: String): Double {
        val slice = hmacHex.take(8)
        val value = slice.toLong(16)
        val normalized = (value.toDouble() / 4294967296.0) * 100.0
        return ((normalized * 10000.0).toLong() / 10000.0).coerceIn(0.0, 99.9999)
    }

    private fun ByteArray.toHex(): String = joinToString("") { "%02x".format(it) }
}
