package com.example.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.core.i18n.AppLanguage
import com.example.core.security.CryptoManager
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "krushidhan_prefs")

enum class FieldRequirement {
    MANDATORY, OPTIONAL, HIDDEN;

    companion object {
        fun fromString(raw: String): FieldRequirement =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: OPTIONAL
    }
}

enum class FarmerFieldKey(val label: String, val defaultReq: FieldRequirement) {
    FATHER_NAME("Father's Name", FieldRequirement.OPTIONAL),
    SURNAME("Surname", FieldRequirement.OPTIONAL),
    ALTERNATE_MOBILE("Alternate Mobile", FieldRequirement.OPTIONAL),
    WHATSAPP_NUMBER("WhatsApp Number", FieldRequirement.OPTIONAL),
    GENDER("Gender", FieldRequirement.OPTIONAL),
    DOB("Date of Birth", FieldRequirement.OPTIONAL),
    ADDRESS("Address", FieldRequirement.OPTIONAL),
    PIN_CODE("PIN Code", FieldRequirement.OPTIONAL),
    FARMER_PHOTO("Farmer Photo", FieldRequirement.OPTIONAL),
    BANK_ACCOUNT_HOLDER("Account Holder Name", FieldRequirement.MANDATORY),
    BANK_ACCOUNT_NUMBER("Bank Account Number", FieldRequirement.MANDATORY),
    IFSC_CODE("IFSC Code", FieldRequirement.MANDATORY),
    BANK_NAME("Bank Name", FieldRequirement.MANDATORY),
    BRANCH_NAME("Branch Name", FieldRequirement.MANDATORY),
    BANK_ADDRESS("Bank Address", FieldRequirement.OPTIONAL),
    ACCOUNT_TYPE("Account Type", FieldRequirement.OPTIONAL),
    AADHAAR_NUMBER("Aadhaar Number", FieldRequirement.OPTIONAL),
    AADHAAR_FRONT("Aadhaar Front Photo", FieldRequirement.OPTIONAL),
    AADHAAR_BACK("Aadhaar Back Photo", FieldRequirement.OPTIONAL),
    PAN_NUMBER("PAN Number", FieldRequirement.OPTIONAL),
    PAN_PHOTO("PAN Card Photo", FieldRequirement.OPTIONAL),
    CHEQUE_PHOTO("Passbook / Cheque Photo", FieldRequirement.OPTIONAL),
    ADDITIONAL_DOC("Additional Document", FieldRequirement.OPTIONAL)
}

data class CustomFieldDef(
    val id: String,
    val name: String,
    val required: Boolean = false
)

data class AppSettingsState(
    val language: AppLanguage = AppLanguage.ENGLISH,
    val darkTheme: Boolean = false,
    val fieldRequirements: Map<FarmerFieldKey, FieldRequirement> =
        FarmerFieldKey.entries.associateWith { it.defaultReq },
    val customFields: List<CustomFieldDef> = emptyList(),
    val activeStaffId: String = "staff_super_admin",
    val autoBackupIntervalHours: Int = 24,
    val lastBackupMillis: Long = 0L,
    val lastSyncMillis: Long = 0L,
    val whatsappPhoneNumberId: String = "",
    val whatsappAccessToken: String = "",
    val whatsappTemplateName: String = ""
)

class SettingsDataStore(private val context: Context) {
    private object Keys {
        val LANGUAGE = stringPreferencesKey("language")
        val DARK_THEME = booleanPreferencesKey("dark_theme")
        val FIELD_CONFIG_JSON = stringPreferencesKey("field_config_json")
        val CUSTOM_FIELDS_JSON = stringPreferencesKey("custom_fields_json")
        val ACTIVE_STAFF_ID = stringPreferencesKey("active_staff_id")
        val AUTO_BACKUP_HOURS = intPreferencesKey("auto_backup_hours")
        val LAST_BACKUP_MILLIS = longPreferencesKey("last_backup_millis")
        val LAST_SYNC_MILLIS = longPreferencesKey("last_sync_millis")
        val WA_PHONE_ID_ENC = stringPreferencesKey("wa_phone_id_enc")
        val WA_TOKEN_ENC = stringPreferencesKey("wa_token_enc")
        val WA_TEMPLATE = stringPreferencesKey("wa_template")
    }

    val settingsFlow: Flow<AppSettingsState> = context.dataStore.data.map { prefs ->
        val lang = AppLanguage.fromCode(prefs[Keys.LANGUAGE] ?: AppLanguage.ENGLISH.code)
        val dark = prefs[Keys.DARK_THEME] ?: false
        val fieldConfig = parseFieldConfig(prefs[Keys.FIELD_CONFIG_JSON])
        val customFields = parseCustomFields(prefs[Keys.CUSTOM_FIELDS_JSON])
        AppSettingsState(
            language = lang,
            darkTheme = dark,
            fieldRequirements = fieldConfig,
            customFields = customFields,
            activeStaffId = prefs[Keys.ACTIVE_STAFF_ID] ?: "staff_super_admin",
            autoBackupIntervalHours = prefs[Keys.AUTO_BACKUP_HOURS] ?: 24,
            lastBackupMillis = prefs[Keys.LAST_BACKUP_MILLIS] ?: 0L,
            lastSyncMillis = prefs[Keys.LAST_SYNC_MILLIS] ?: 0L,
            whatsappPhoneNumberId = CryptoManager.decryptText(prefs[Keys.WA_PHONE_ID_ENC].orEmpty()),
            whatsappAccessToken = CryptoManager.decryptText(prefs[Keys.WA_TOKEN_ENC].orEmpty()),
            whatsappTemplateName = prefs[Keys.WA_TEMPLATE].orEmpty()
        )
    }

    suspend fun setLanguage(language: AppLanguage) {
        context.dataStore.edit { it[Keys.LANGUAGE] = language.code }
    }

    suspend fun setDarkTheme(enabled: Boolean) {
        context.dataStore.edit { it[Keys.DARK_THEME] = enabled }
    }

    suspend fun updateFieldRequirement(key: FarmerFieldKey, req: FieldRequirement) {
        context.dataStore.edit { prefs ->
            val current = parseFieldConfig(prefs[Keys.FIELD_CONFIG_JSON]).toMutableMap()
            current[key] = req
            prefs[Keys.FIELD_CONFIG_JSON] = serializeFieldConfig(current)
        }
    }

    suspend fun setFieldConfigJson(json: String) {
        context.dataStore.edit { it[Keys.FIELD_CONFIG_JSON] = json }
    }

    suspend fun saveCustomFields(fields: List<CustomFieldDef>) {
        context.dataStore.edit { prefs ->
            val arr = JSONArray()
            fields.forEach { f ->
                arr.put(JSONObject().apply {
                    put("id", f.id)
                    put("name", f.name)
                    put("required", f.required)
                })
            }
            prefs[Keys.CUSTOM_FIELDS_JSON] = arr.toString()
        }
    }

    suspend fun setActiveStaffId(staffId: String) {
        context.dataStore.edit { it[Keys.ACTIVE_STAFF_ID] = staffId }
    }

    suspend fun setAutoBackupIntervalHours(hours: Int) {
        context.dataStore.edit { it[Keys.AUTO_BACKUP_HOURS] = hours }
    }

    suspend fun setLastBackupMillis(millis: Long) {
        context.dataStore.edit { it[Keys.LAST_BACKUP_MILLIS] = millis }
    }

    suspend fun setLastSyncMillis(millis: Long) {
        context.dataStore.edit { it[Keys.LAST_SYNC_MILLIS] = millis }
    }

    suspend fun saveWhatsappCredentials(phoneNumberId: String, accessToken: String, templateName: String) {
        context.dataStore.edit { prefs ->
            prefs[Keys.WA_PHONE_ID_ENC] = CryptoManager.encryptText(phoneNumberId.trim())
            prefs[Keys.WA_TOKEN_ENC] = CryptoManager.encryptText(accessToken.trim())
            prefs[Keys.WA_TEMPLATE] = templateName.trim()
        }
    }

    fun serializeFieldConfig(map: Map<FarmerFieldKey, FieldRequirement>): String {
        val obj = JSONObject()
        map.forEach { (k, v) -> obj.put(k.name, v.name) }
        return obj.toString()
    }

    private fun parseFieldConfig(jsonStr: String?): Map<FarmerFieldKey, FieldRequirement> {
        val base = FarmerFieldKey.entries.associateWith { it.defaultReq }.toMutableMap()
        if (jsonStr.isNullOrBlank()) return base
        return try {
            val obj = JSONObject(jsonStr)
            FarmerFieldKey.entries.forEach { key ->
                if (obj.has(key.name)) {
                    base[key] = FieldRequirement.fromString(obj.optString(key.name))
                }
            }
            base
        } catch (_: Exception) {
            base
        }
    }

    private fun parseCustomFields(jsonStr: String?): List<CustomFieldDef> {
        if (jsonStr.isNullOrBlank()) return emptyList()
        return try {
            val arr = JSONArray(jsonStr)
            (0 until arr.length()).mapNotNull { i ->
                val obj = arr.optJSONObject(i) ?: return@mapNotNull null
                val id = obj.optString("id")
                val name = obj.optString("name")
                if (id.isBlank() || name.isBlank()) null
                else CustomFieldDef(id, name, obj.optBoolean("required", false))
            }
        } catch (_: Exception) {
            emptyList()
        }
    }
}
