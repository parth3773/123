package com.example.data.ai

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import kotlin.coroutines.cancellation.CancellationException

enum class OcrDocType(val label: String) {
    AADHAAR("Aadhaar Card"),
    PAN("PAN Card"),
    PASSBOOK("Bank Passbook / Cancelled Cheque")
}

data class OcrExtractionResult(
    val docType: OcrDocType,
    val fullName: String = "",
    val fatherName: String = "",
    val dob: String = "",
    val gender: String = "",
    val address: String = "",
    val pinCode: String = "",
    val aadhaarNumber: String = "",
    val panNumber: String = "",
    val accountHolderName: String = "",
    val accountNumber: String = "",
    val ifscCode: String = "",
    val bankName: String = "",
    val branchName: String = "",
    val unreadableFields: List<String> = emptyList(),
    val confidenceNote: String = ""
)

class DocumentOcrService {
    private val ocrSchema = Schema.obj(
        properties = mapOf(
            "fullName" to Schema.string("Full name clearly visible on document, or empty string if unreadable"),
            "fatherName" to Schema.string("Father/husband name if visible, or empty string"),
            "dob" to Schema.string("Date of birth if visible, or empty string"),
            "gender" to Schema.string("Gender (Male/Female/Other) if visible, or empty string"),
            "address" to Schema.string("Full address if clearly visible, or empty string"),
            "pinCode" to Schema.string("6-digit PIN code if visible, or empty string"),
            "aadhaarNumber" to Schema.string("12-digit Aadhaar number digits only if clearly visible, or empty string"),
            "panNumber" to Schema.string("10-character PAN number uppercase if clearly visible, or empty string"),
            "accountHolderName" to Schema.string("Bank account holder name if visible, or empty string"),
            "accountNumber" to Schema.string("Bank account number if clearly visible, or empty string"),
            "ifscCode" to Schema.string("11-character IFSC code uppercase if clearly visible, or empty string"),
            "bankName" to Schema.string("Bank name if visible, or empty string"),
            "branchName" to Schema.string("Branch name if visible, or empty string"),
            "unreadableFields" to Schema.array(Schema.string(), "Names of fields that were blurry, cropped, or unreadable"),
            "confidenceNote" to Schema.string("Brief note on image legibility and extraction accuracy")
        )
    )

    private val model by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.8-flash",
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = ocrSchema
            }
        )
    }

    suspend fun scanDocument(
        context: Context,
        uri: Uri,
        docType: OcrDocType
    ): Result<OcrExtractionResult> = withContext(Dispatchers.IO) {
        try {
            val bitmap = decodeUriToScaledBitmap(context, uri)
                ?: return@withContext Result.failure(IllegalArgumentException("Unable to read image or PDF page."))

            val prompt = buildString {
                appendLine("You are an accurate Indian KYC & banking document OCR reader for ${docType.label}.")
                appendLine("Extract ONLY values that are clearly legible in the document image (supports English, Gujarati, and Hindi text).")
                appendLine("CRITICAL RULES:")
                appendLine("1. NEVER guess, infer, or fabricate unreadable digits or letters.")
                appendLine("2. If any field or digit is blurry, cut off, or illegible, leave that field as an empty string \"\" and list its field name in unreadableFields.")
                appendLine("3. For Aadhaar, return 12 digits without spaces if all 12 digits are clearly visible.")
                appendLine("4. For PAN, return 10 uppercase alphanumeric characters only if clearly visible.")
                appendLine("5. For Bank Passbook / Cancelled Cheque, extract accountHolderName, accountNumber, ifscCode, bankName, and branchName only if clearly printed.")
            }

            val response = withTimeout(60_000L) {
                model.generateContent(
                    content {
                        image(bitmap)
                        text(prompt)
                    }
                )
            }

            val jsonText = response.text
                ?: return@withContext Result.failure(IllegalStateException("AI OCR returned an empty response."))

            val json = JSONObject(jsonText)
            val unreadableArr = json.optJSONArray("unreadableFields")
            val unreadable = buildList {
                if (unreadableArr != null) {
                    for (i in 0 until unreadableArr.length()) {
                        val item = unreadableArr.optString(i)
                        if (item.isNotBlank()) add(item)
                    }
                }
            }

            Result.success(
                OcrExtractionResult(
                    docType = docType,
                    fullName = json.optString("fullName").trim(),
                    fatherName = json.optString("fatherName").trim(),
                    dob = json.optString("dob").trim(),
                    gender = json.optString("gender").trim(),
                    address = json.optString("address").trim(),
                    pinCode = json.optString("pinCode").filter { it.isDigit() }.take(6),
                    aadhaarNumber = json.optString("aadhaarNumber").filter { it.isDigit() }.take(12),
                    panNumber = json.optString("panNumber").trim().uppercase().take(10),
                    accountHolderName = json.optString("accountHolderName").trim(),
                    accountNumber = json.optString("accountNumber").filter { it.isDigit() },
                    ifscCode = json.optString("ifscCode").trim().uppercase().take(11),
                    bankName = json.optString("bankName").trim(),
                    branchName = json.optString("branchName").trim(),
                    unreadableFields = unreadable,
                    confidenceNote = json.optString("confidenceNote").trim()
                )
            )
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "OCR timed out", e)
            Result.failure(Exception("AI Document OCR timed out after 60 seconds. Please retry with a clearer photo."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "OCR failed", e)
            Result.failure(Exception(e.localizedMessage ?: "AI Document OCR failed."))
        }
    }

    private fun decodeUriToScaledBitmap(context: Context, uri: Uri): Bitmap? {
        val mime = context.contentResolver.getType(uri).orEmpty()
        val rawBitmap = if (mime.contains("pdf", ignoreCase = true) || uri.toString().endsWith(".pdf", ignoreCase = true)) {
            renderFirstPdfPage(context, uri)
        } else {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream)
            }
        } ?: return null

        val maxDim = 1600
        val scale = minOf(1f, maxDim.toFloat() / maxOf(rawBitmap.width, rawBitmap.height).coerceAtLeast(1))
        val targetW = (rawBitmap.width * scale).toInt().coerceAtLeast(1)
        val targetH = (rawBitmap.height * scale).toInt().coerceAtLeast(1)
        val scaled = if (scale < 1f) Bitmap.createScaledBitmap(rawBitmap, targetW, targetH, true) else rawBitmap

        // Ensure payload stays well under 20MB inline limit via JPEG compression re-decode if huge
        val baos = ByteArrayOutputStream()
        scaled.compress(Bitmap.CompressFormat.JPEG, 88, baos)
        val bytes = baos.toByteArray()
        return BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
    }

    private fun renderFirstPdfPage(context: Context, uri: Uri): Bitmap? {
        val pfd: ParcelFileDescriptor = context.contentResolver.openFileDescriptor(uri, "r") ?: return null
        return pfd.use {
            PdfRenderer(it).use { renderer ->
                if (renderer.pageCount <= 0) return null
                renderer.openPage(0).use { page ->
                    val bitmap = Bitmap.createBitmap(page.width * 2, page.height * 2, Bitmap.Config.ARGB_8888)
                    val canvas = Canvas(bitmap)
                    canvas.drawColor(Color.WHITE)
                    page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                    bitmap
                }
            }
        }
    }

    companion object {
        private const val TAG = "DocumentOcrService"
    }
}
