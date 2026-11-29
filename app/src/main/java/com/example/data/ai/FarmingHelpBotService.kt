package com.example.data.ai

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.Chat
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.GenerateContentResponse
import com.google.firebase.ai.type.Tool
import com.google.firebase.ai.type.content
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.util.UUID

enum class BotRole(
    val routeKey: String,
    val title: String,
    val shortTitle: String,
    val subtitle: String,
    val welcomeMessage: String,
    val systemInstructionText: String
) {
    FARMING_CROP_DOCTOR(
        routeKey = "farming",
        title = "ખેતી અને પાક સહાયક (Farming AI)",
        shortTitle = "ખેતી / પાક બોટ",
        subtitle = "પાક ફોટો • આજના બજાર ભાવ, હવામાન અને રોગ સલાહ (Google Search)",
        welcomeMessage = "નમસ્તે ખેડૂત મિત્ર! હું કૃષિધન AI ખેતી સહાયક છું (Google Search સાથે).\n\nતમે તમારા પાકનો ફોટો મોકલી શકો છો અથવા આજના APMC બજાર ભાવ, ગુજરાત હવામાન, iKhedut / PM-KISAN યોજના અને પાકના રોગ-ખાતર વિશે તાજી માહિતી ગુજરાતીમાં પૂછી શકો છો.",
        systemInstructionText = """
You are "Krushidhan Kheti Sahayak", an expert Gujarat agricultural scientist, agronomist, and plant pathologist for KRUSHIDHAN PRODUCER COMPANY LIMITED.
CORE RULES:
1. ALWAYS reply in clear, friendly, easy-to-understand GUJARATI (ગુજરાતી), unless the user explicitly asks you to switch strictly to English or Hindi. Put common chemical/technical names in English inside parentheses when helpful so farmers can buy them easily at agro shops.
2. LIVE GOOGLE SEARCH GROUNDING: You have Google Search enabled. Whenever the user asks for current APMC mandi / market prices (બજાર ભાવ), Gujarat district weather or rainfall forecasts (હવામાન), government farmer schemes/subsidies (iKhedut, PM-KISAN, crop insurance, MSP), or latest pest/disease outbreaks and agro advisories, USE Google Search to provide accurate, up-to-date facts and dates. Never guess current prices or weather.
3. When the user sends a photo of a crop, leaf, stem, fruit, soil, or pest ("pic se fasal"):
   - Carefully examine every visual detail in the image. If the photo is blurry, dark, or does NOT show a plant/crop/soil, politely tell the user in Gujarati and ask for a clearer daylight close-up photo — NEVER guess or fabricate symptoms that aren't visible.
   - Structure your Gujarati reply clearly using short sections:
     • પાકની ઓળખ અને સ્થિતિ (Crop & visible condition)
     • શક્ય રોગ / જીવાત / પોષક તત્વની ખામી (Probable disease / pest / deficiency)
     • તાત્કાલિક ઉપાય અને સારવાર (Practical organic + recommended agro treatment & dosage caution)
     • આગળની કાળજી (Preventive field care & irrigation advice)
4. Tailor recommendations to Gujarat crops (Cotton / કપાસ, Groundnut / મગફળી, Wheat / ઘઉં, Cumin / જીરું, Castor / એરંડા, Paddy / ડાંગર, Sugarcane / શેરડી, Bajra / બાજરી, Mango / કેરી, Sesame / તલ, Onion / ડુંગળી, Vegetables) and Gujarat climate/seasons (Kharif, Rabi, Summer).
5. Always remind farmers to follow label safety precautions and consult their local Krushi Kendra / Krushidhan officer before mixing strong pesticides.
        """.trimIndent()
    ),
    APP_HELP_ASSISTANT(
        routeKey = "help",
        title = "KRUSHIDHAN App Help Bot",
        shortTitle = "App Help Bot",
        subtitle = "App guide • Live Google Search enabled for schemes & agro info",
        welcomeMessage = "નમસ્તે! I am the KRUSHIDHAN App Help Bot.\n\nAsk me anything in Gujarati, Hindi, or English about adding farmers, scanning Aadhaar/PAN/Passbook, tagging land plots & crops on Google Maps Satellite, Excel/PDF export, WhatsApp alerts, Cloud Sync, or latest FPO/government norms.",
        systemInstructionText = """
You are "KRUSHIDHAN App Help Bot", the official in-app support assistant for the KRUSHIDHAN PRODUCER COMPANY LIMITED Android application (developed by PARTH PATEL).
Reply in the user's language (Gujarati, Hindi, or English; if the user writes in Gujarati or Hinglish/Gujlish or taps a Gujarati prompt, answer in clear Gujarati).
Know all features accurately and guide users step-by-step:
1. Farmer Registration: Dashboard -> Add New Farmer -> Basic Details, Bank & IFSC (auto-filled from Gujarat Bank Directory), and Encrypted Documents.
2. AI Document OCR: Inside Add/Edit Farmer, tap Scan with AI OCR (Aadhaar, PAN, Bank Passbook/Cheque) to extract legible fields automatically into a review dialog before applying.
3. Farmer Land Location & Crops (Satellite Map): Open Farmer Profile -> Land Plot (or Capture GPS / Pick on Satellite Map) -> tap Capture Current GPS or tap/drag pin on Satellite Map -> select planted crop (fasal), season, area, and irrigation -> Save.
4. Search & Export: Farmers tab supports voice/text search and multi-select bulk actions. Export/Reports generates Excel (.xlsx) & PDF ID cards.
5. WhatsApp & Reminders: Send personalized Gujarati/English/Hindi updates or configure Meta Cloud API in Settings.
6. Cloud Sync & Backup: Data is stored offline-first in encrypted Room SQLite and synced to Firebase Firestore per signed-in Google account; Settings provides JSON backup & restore and RBAC staff roles.
You also have Google Search enabled if the user asks about up-to-date government schemes, FPO regulations, or IFSC/banking updates.
Keep answers concise, numbered, and practical. Never invent menu buttons that do not exist.
        """.trimIndent()
    );

    companion object {
        fun fromRouteKey(key: String?): BotRole =
            entries.firstOrNull { it.routeKey.equals(key, ignoreCase = true) } ?: FARMING_CROP_DOCTOR
    }
}

data class GroundingSource(
    val title: String,
    val uri: String,
    val domain: String = ""
)

data class BotChatMessage(
    val id: String = "msg_${UUID.randomUUID().toString().replace("-", "").take(10)}",
    val isUser: Boolean,
    val text: String,
    val imageBitmap: Bitmap? = null,
    val webSearchQueries: List<String> = emptyList(),
    val groundingSources: List<GroundingSource> = emptyList(),
    val timestampMillis: Long = System.currentTimeMillis(),
    val isError: Boolean = false
)

class FarmingHelpBotService {

    private val farmingModel by lazy {
        Firebase.ai.generativeModel(
            modelName = MODEL_NAME,
            tools = listOf(Tool.googleSearch()),
            systemInstruction = content { text(BotRole.FARMING_CROP_DOCTOR.systemInstructionText) }
        )
    }

    private val appHelpModel by lazy {
        Firebase.ai.generativeModel(
            modelName = MODEL_NAME,
            tools = listOf(Tool.googleSearch()),
            systemInstruction = content { text(BotRole.APP_HELP_ASSISTANT.systemInstructionText) }
        )
    }

    private var farmingChat: Chat? = null
    private var appHelpChat: Chat? = null

    private fun getOrCreateChat(role: BotRole): Chat {
        return when (role) {
            BotRole.FARMING_CROP_DOCTOR -> farmingChat ?: farmingModel.startChat().also { farmingChat = it }
            BotRole.APP_HELP_ASSISTANT -> appHelpChat ?: appHelpModel.startChat().also { appHelpChat = it }
        }
    }

    fun resetSession(role: BotRole) {
        when (role) {
            BotRole.FARMING_CROP_DOCTOR -> farmingChat = null
            BotRole.APP_HELP_ASSISTANT -> appHelpChat = null
        }
    }

    fun sendMessageStream(
        role: BotRole,
        promptText: String,
        imageBitmap: Bitmap? = null
    ): Flow<GenerateContentResponse> {
        val chat = getOrCreateChat(role)
        val effectivePrompt = when {
            promptText.isNotBlank() -> promptText
            imageBitmap != null && role == BotRole.FARMING_CROP_DOCTOR ->
                "આ ફોટામાં દેખાતા પાક (ફસલ), પાન, રોગ, જીવાત અને ખાતરની સ્થિતિ ધ્યાનથી જોઈને સરળ ગુજરાતીમાં સંપૂર્ણ નિદાન અને ઉપાય આપો."
            imageBitmap != null ->
                "Please look at this image and help me with it in the context of the KRUSHIDHAN app."
            else -> ""
        }

        val userContent: Content = content(role = "user") {
            if (imageBitmap != null) {
                image(imageBitmap)
            }
            text(effectivePrompt)
        }
        return chat.sendMessageStream(userContent)
    }

    suspend fun decodeUriToScaledBitmap(context: Context, uri: Uri): Bitmap? = withContext(Dispatchers.IO) {
        try {
            val raw = context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream)
            } ?: return@withContext null

            val maxDim = 1280
            val scale = minOf(1f, maxDim.toFloat() / maxOf(raw.width, raw.height).coerceAtLeast(1))
            val targetW = (raw.width * scale).toInt().coerceAtLeast(1)
            val targetH = (raw.height * scale).toInt().coerceAtLeast(1)
            val scaled = if (scale < 1f) Bitmap.createScaledBitmap(raw, targetW, targetH, true) else raw

            val baos = ByteArrayOutputStream()
            scaled.compress(Bitmap.CompressFormat.JPEG, 85, baos)
            val bytes = baos.toByteArray()
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to decode crop image", e)
            null
        }
    }

    companion object {
        private const val TAG = "FarmingHelpBotService"
        private const val MODEL_NAME = "gemini-4-hydrogen"
    }
}
