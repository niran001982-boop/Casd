package com.example.data.network

import com.example.BuildConfig
import com.example.data.commercial.ProvablyFairEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.util.concurrent.TimeUnit

sealed interface WebhookDispatchResult {
    data class LiveDelivered(val httpCode: Int, val endpoint: String) : WebhookDispatchResult
    data class LiveFailed(val httpCode: Int?, val reason: String) : WebhookDispatchResult
    data class SandboxNotConfigured(val endpoint: String) : WebhookDispatchResult
}

data class LivePaymentResult(
    val chargeId: String,
    val status: String,
    val qrImageUrl: String?,
    val message: String
)

object CommercialConfigStatus {
    fun isSecretConfigured(value: String?): Boolean {
        val trimmed = value?.trim().orEmpty()
        if (trimmed.isEmpty()) return false
        if (trimmed.startsWith("MY_")) return false
        if (trimmed.contains("example.com", ignoreCase = true)) return false
        return true
    }

    fun isLiveBackendConfigured(): Boolean = isSecretConfigured(BuildConfig.COMMERCIAL_BACKEND_URL)
    fun isOmiseConfigured(): Boolean = isSecretConfigured(BuildConfig.OMISE_PUBLIC_KEY)
    fun isWebhookSecretConfigured(): Boolean = isSecretConfigured(BuildConfig.PARTNER_WEBHOOK_SECRET)
    fun isSportsCardsProConfigured(): Boolean = isSecretConfigured(BuildConfig.SPORTSCARDSPRO_API_TOKEN)
}

class PartnerWebhookClient(
    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(8, TimeUnit.SECONDS)
        .writeTimeout(8, TimeUnit.SECONDS)
        .build()
) {
    fun isLiveEndpoint(url: String): Boolean {
        val clean = url.trim()
        if (!clean.startsWith("https://")) return false
        if (clean.contains("example.com", ignoreCase = true)) return false
        return true
    }

    suspend fun dispatchEvent(
        webhookUrl: String,
        eventName: String,
        payload: JSONObject
    ): WebhookDispatchResult = withContext(Dispatchers.IO) {
        val cleanUrl = webhookUrl.trim()
        if (!isLiveEndpoint(cleanUrl)) {
            return@withContext WebhookDispatchResult.SandboxNotConfigured(cleanUrl)
        }

        val bodyString = JSONObject().apply {
            put("event", eventName)
            put("timestamp", System.currentTimeMillis())
            put("data", payload)
        }.toString()

        val signingSecret = BuildConfig.PARTNER_WEBHOOK_SECRET
            .takeIf { CommercialConfigStatus.isSecretConfigured(it) }
            ?: "cardvault-unsigned-client"
        val signature = ProvablyFairEngine.hmacSha256(signingSecret, bodyString)

        val request = Request.Builder()
            .url(cleanUrl)
            .addHeader("Content-Type", "application/json")
            .addHeader("X-CardVault-Event", eventName)
            .addHeader("X-CardVault-Signature", "sha256=$signature")
            .post(bodyString.toRequestBody("application/json; charset=utf-8".toMediaType()))
            .build()

        try {
            httpClient.newCall(request).execute().use { response ->
                if (response.isSuccessful) {
                    WebhookDispatchResult.LiveDelivered(response.code, cleanUrl)
                } else {
                    WebhookDispatchResult.LiveFailed(response.code, "HTTP ${response.code}")
                }
            }
        } catch (e: Exception) {
            WebhookDispatchResult.LiveFailed(null, e.localizedMessage ?: "Network error")
        }
    }

    suspend fun createBackendTopUpCharge(
        userId: String,
        amountUsd: Double,
        channel: String
    ): Result<LivePaymentResult> = withContext(Dispatchers.IO) {
        if (!CommercialConfigStatus.isLiveBackendConfigured()) {
            return@withContext Result.failure(IllegalStateException("COMMERCIAL_BACKEND_URL not configured"))
        }
        val baseUrl = BuildConfig.COMMERCIAL_BACKEND_URL.trim().trimEnd('/')
        val body = JSONObject().apply {
            put("userId", userId)
            put("amountUsd", amountUsd)
            put("channel", channel)
            put("currency", "THB")
            put("omisePublicKeyPresent", CommercialConfigStatus.isOmiseConfigured())
        }.toString()

        val request = Request.Builder()
            .url("$baseUrl/v1/payments/topup")
            .addHeader("Content-Type", "application/json")
            .post(body.toRequestBody("application/json; charset=utf-8".toMediaType()))
            .build()

        try {
            httpClient.newCall(request).execute().use { response ->
                val raw = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    return@withContext Result.failure(IllegalStateException("Backend returned HTTP ${response.code}"))
                }
                val json = JSONObject(raw.ifBlank { "{}" })
                Result.success(
                    LivePaymentResult(
                        chargeId = json.optString("chargeId", "chg_live"),
                        status = json.optString("status", "PENDING"),
                        qrImageUrl = json.optString("qrImageUrl").takeIf { it.isNotBlank() },
                        message = json.optString("message", "สร้างรายการชำระเงินสำเร็จ")
                    )
                )
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
