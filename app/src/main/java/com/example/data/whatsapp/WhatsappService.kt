package com.example.data.whatsapp

import android.content.Context
import android.content.Intent
import android.net.Uri
import com.example.data.local.FarmerEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

data class BulkDispatchResult(
    val totalAttempted: Int,
    val deliveredCount: Int,
    val failedCount: Int,
    val failedDetails: List<String>
)

object WhatsappService {
    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .build()

    fun personalizeMessage(template: String, farmer: FarmerEntity): String {
        return template
            .replace("{FarmerName}", farmer.fullName)
            .replace("{VillageName}", farmer.village)
            .replace("{Taluka}", farmer.taluka)
            .replace("{District}", farmer.district)
            .replace("{FarmerCode}", farmer.farmerCode)
    }

    fun formatIndianPhone(rawPhone: String): String {
        val digits = rawPhone.filter { it.isDigit() }
        return when {
            digits.length == 10 -> "91$digits"
            digits.length == 12 && digits.startsWith("91") -> digits
            digits.length == 11 && digits.startsWith("0") -> "91${digits.drop(1)}"
            else -> digits
        }
    }

    fun openWhatsAppDirect(context: Context, rawPhone: String, message: String): Result<Unit> {
        val phone = formatIndianPhone(rawPhone)
        if (phone.length < 10) {
            return Result.failure(IllegalArgumentException("Valid mobile/WhatsApp number is missing."))
        }
        return try {
            val encoded = URLEncoder.encode(message, "UTF-8")
            val uri = Uri.parse("https://wa.me/$phone?text=$encoded")
            val intent = Intent(Intent.ACTION_VIEW, uri).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Sends messages via the official Meta WhatsApp Business Cloud API
     * (https://graph.facebook.com/v21.0/{phoneNumberId}/messages) using user-configured credentials.
     */
    suspend fun sendViaOfficialCloudApi(
        phoneNumberId: String,
        accessToken: String,
        templateName: String,
        recipients: List<FarmerEntity>,
        customMessageTemplate: String
    ): BulkDispatchResult = withContext(Dispatchers.IO) {
        if (phoneNumberId.isBlank() || accessToken.isBlank()) {
            return@withContext BulkDispatchResult(
                totalAttempted = recipients.size,
                deliveredCount = 0,
                failedCount = recipients.size,
                failedDetails = listOf("Official WhatsApp Business Cloud API credentials not configured in Settings.")
            )
        }

        var delivered = 0
        val failed = mutableListOf<String>()
        val url = "https://graph.facebook.com/v21.0/$phoneNumberId/messages"
        val jsonMedia = "application/json; charset=utf-8".toMediaType()

        for (farmer in recipients) {
            val rawNumber = farmer.whatsappNumber.ifBlank { farmer.mobile }
            val phone = formatIndianPhone(rawNumber)
            if (phone.length < 10) {
                failed.add("${farmer.fullName} (${farmer.farmerCode}): Missing valid mobile")
                continue
            }

            val personalized = personalizeMessage(customMessageTemplate, farmer)
            val payload = if (templateName.isNotBlank()) {
                JSONObject().apply {
                    put("messaging_product", "whatsapp")
                    put("to", phone)
                    put("type", "template")
                    put("template", JSONObject().apply {
                        put("name", templateName)
                        put("language", JSONObject().apply { put("code", "gu") })
                        put("components", JSONArray().put(JSONObject().apply {
                            put("type", "body")
                            put("parameters", JSONArray().put(JSONObject().apply {
                                put("type", "text")
                                put("text", personalized.take(1024))
                            }))
                        }))
                    })
                }
            } else {
                JSONObject().apply {
                    put("messaging_product", "whatsapp")
                    put("recipient_type", "individual")
                    put("to", phone)
                    put("type", "text")
                    put("text", JSONObject().apply {
                        put("preview_url", false)
                        put("body", personalized)
                    })
                }
            }

            try {
                val req = Request.Builder()
                    .url(url)
                    .addHeader("Authorization", "Bearer $accessToken")
                    .post(payload.toString().toRequestBody(jsonMedia))
                    .build()
                client.newCall(req).execute().use { resp ->
                    if (resp.isSuccessful) {
                        delivered++
                    } else {
                        val errBody = resp.body?.string()?.take(180).orEmpty()
                        failed.add("${farmer.fullName} ($phone): HTTP ${resp.code} $errBody")
                    }
                }
            } catch (e: Exception) {
                failed.add("${farmer.fullName} ($phone): ${e.localizedMessage}")
            }
        }

        BulkDispatchResult(
            totalAttempted = recipients.size,
            deliveredCount = delivered,
            failedCount = failed.size,
            failedDetails = failed
        )
    }
}
