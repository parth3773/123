package com.example.data.remote

import com.example.data.local.BankBranchEntity
import com.example.data.seed.GujaratSeedData
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.util.concurrent.TimeUnit

object IfscLookupService {
    private val client = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()

    /**
     * Fetches verified RBI/NPCI IFSC branch metadata from the open public IFSC directory endpoint.
     */
    suspend fun fetchFromOfficialDirectory(rawIfsc: String): Result<BankBranchEntity> =
        withContext(Dispatchers.IO) {
            val ifsc = rawIfsc.trim().uppercase()
            if (!GujaratSeedData.isValidIfsc(ifsc)) {
                return@withContext Result.failure(
                    IllegalArgumentException("Invalid IFSC format. Expected 11 characters (e.g., SBIN0000315).")
                )
            }
            try {
                val request = Request.Builder()
                    .url("https://ifsc.razorpay.com/$ifsc")
                    .get()
                    .build()
                client.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) {
                        return@withContext Result.failure(
                            IllegalStateException("IFSC $ifsc not found in RBI directory (HTTP ${response.code}).")
                        )
                    }
                    val body = response.body?.string().orEmpty()
                    val json = JSONObject(body)
                    val branch = BankBranchEntity(
                        ifsc = json.optString("IFSC", ifsc).uppercase(),
                        bankName = json.optString("BANK", "").trim(),
                        branchName = json.optString("BRANCH", "").trim(),
                        address = json.optString("ADDRESS", "").trim(),
                        city = json.optString("CITY", "").trim(),
                        district = json.optString("DISTRICT", "").trim(),
                        state = json.optString("STATE", "Gujarat").trim(),
                        verified = true,
                        syncStatus = "VERIFIED_API"
                    )
                    if (branch.bankName.isBlank() || branch.branchName.isBlank()) {
                        return@withContext Result.failure(IllegalStateException("Incomplete IFSC response."))
                    }
                    Result.success(branch)
                }
            } catch (e: Exception) {
                Result.failure(e)
            }
        }
}
