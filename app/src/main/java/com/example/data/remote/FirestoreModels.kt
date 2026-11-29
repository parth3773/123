package com.example.data.remote

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class FirestoreFarmer(
    @DocumentId val id: String = "",
    val userId: String = "",
    val farmerCode: String = "",
    val fullName: String = "",
    val fatherName: String = "",
    val surname: String = "",
    val mobile: String = "",
    val alternateMobile: String = "",
    val whatsappNumber: String = "",
    val gender: String = "",
    val dob: String = "",
    val address: String = "",
    val village: String = "",
    val taluka: String = "",
    val district: String = "",
    val pinCode: String = "",
    val registrationDate: String = "",
    val photoDocId: String = "",
    val accountHolderName: String = "",
    val bankAccountMasked: String = "",
    val bankAccountEncrypted: String = "",
    val ifscCode: String = "",
    val bankName: String = "",
    val branchName: String = "",
    val bankAddress: String = "",
    val accountType: String = "Saving",
    val aadhaarMasked: String = "",
    val aadhaarEncrypted: String = "",
    val panMasked: String = "",
    val panEncrypted: String = "",
    val aadhaarFrontDocId: String = "",
    val aadhaarBackDocId: String = "",
    val panDocId: String = "",
    val passbookDocId: String = "",
    val additionalDocId: String = "",
    val notes: String = "",
    val customFieldsJson: String = "",
    val lastModifiedByStaff: String = "",
    val lastModifiedByRole: String = "",
    val archived: Boolean = false,
    val active: Boolean = true,
    val favorite: Boolean = false,
    val archivedAt: String = "",
    val archivedBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(uid: String): Map<String, Any> = buildMap {
        put("userId", uid)
        put("farmerCode", farmerCode)
        put("fullName", fullName)
        put("mobile", mobile)
        put("village", village)
        put("taluka", taluka)
        put("district", district)
        put("archived", archived)
        put("active", active)
        put("favorite", favorite)
        if (fatherName.isNotEmpty()) put("fatherName", fatherName)
        if (surname.isNotEmpty()) put("surname", surname)
        if (alternateMobile.isNotEmpty()) put("alternateMobile", alternateMobile)
        if (whatsappNumber.isNotEmpty()) put("whatsappNumber", whatsappNumber)
        if (gender.isNotEmpty()) put("gender", gender)
        if (dob.isNotEmpty()) put("dob", dob)
        if (address.isNotEmpty()) put("address", address)
        if (pinCode.isNotEmpty()) put("pinCode", pinCode)
        if (registrationDate.isNotEmpty()) put("registrationDate", registrationDate)
        if (photoDocId.isNotEmpty()) put("photoDocId", photoDocId)
        if (accountHolderName.isNotEmpty()) put("accountHolderName", accountHolderName)
        if (bankAccountMasked.isNotEmpty()) put("bankAccountMasked", bankAccountMasked)
        if (bankAccountEncrypted.isNotEmpty()) put("bankAccountEncrypted", bankAccountEncrypted)
        if (ifscCode.isNotEmpty()) put("ifscCode", ifscCode)
        if (bankName.isNotEmpty()) put("bankName", bankName)
        if (branchName.isNotEmpty()) put("branchName", branchName)
        if (bankAddress.isNotEmpty()) put("bankAddress", bankAddress)
        if (accountType.isNotEmpty()) put("accountType", accountType)
        if (aadhaarMasked.isNotEmpty()) put("aadhaarMasked", aadhaarMasked)
        if (aadhaarEncrypted.isNotEmpty()) put("aadhaarEncrypted", aadhaarEncrypted)
        if (panMasked.isNotEmpty()) put("panMasked", panMasked)
        if (panEncrypted.isNotEmpty()) put("panEncrypted", panEncrypted)
        if (aadhaarFrontDocId.isNotEmpty()) put("aadhaarFrontDocId", aadhaarFrontDocId)
        if (aadhaarBackDocId.isNotEmpty()) put("aadhaarBackDocId", aadhaarBackDocId)
        if (panDocId.isNotEmpty()) put("panDocId", panDocId)
        if (passbookDocId.isNotEmpty()) put("passbookDocId", passbookDocId)
        if (additionalDocId.isNotEmpty()) put("additionalDocId", additionalDocId)
        if (notes.isNotEmpty()) put("notes", notes)
        if (customFieldsJson.isNotEmpty()) put("customFieldsJson", customFieldsJson)
        if (lastModifiedByStaff.isNotEmpty()) put("lastModifiedByStaff", lastModifiedByStaff)
        if (lastModifiedByRole.isNotEmpty()) put("lastModifiedByRole", lastModifiedByRole)
        if (archivedAt.isNotEmpty()) put("archivedAt", archivedAt)
        if (archivedBy.isNotEmpty()) put("archivedBy", archivedBy)
        put("createdAt", FieldValue.serverTimestamp())
        put("updatedAt", FieldValue.serverTimestamp())
    }

    fun toUpdateMap(): Map<String, Any> = buildMap {
        put("farmerCode", farmerCode)
        put("fullName", fullName)
        put("fatherName", fatherName)
        put("surname", surname)
        put("mobile", mobile)
        put("alternateMobile", alternateMobile)
        put("whatsappNumber", whatsappNumber)
        put("gender", gender)
        put("dob", dob)
        put("address", address)
        put("village", village)
        put("taluka", taluka)
        put("district", district)
        put("pinCode", pinCode)
        put("registrationDate", registrationDate)
        put("photoDocId", photoDocId)
        put("accountHolderName", accountHolderName)
        put("bankAccountMasked", bankAccountMasked)
        put("bankAccountEncrypted", bankAccountEncrypted)
        put("ifscCode", ifscCode)
        put("bankName", bankName)
        put("branchName", branchName)
        put("bankAddress", bankAddress)
        put("accountType", accountType)
        put("aadhaarMasked", aadhaarMasked)
        put("aadhaarEncrypted", aadhaarEncrypted)
        put("panMasked", panMasked)
        put("panEncrypted", panEncrypted)
        put("aadhaarFrontDocId", aadhaarFrontDocId)
        put("aadhaarBackDocId", aadhaarBackDocId)
        put("panDocId", panDocId)
        put("passbookDocId", passbookDocId)
        put("additionalDocId", additionalDocId)
        put("notes", notes)
        put("customFieldsJson", customFieldsJson)
        put("lastModifiedByStaff", lastModifiedByStaff)
        put("lastModifiedByRole", lastModifiedByRole)
        put("archived", archived)
        put("active", active)
        put("favorite", favorite)
        put("archivedAt", archivedAt)
        put("archivedBy", archivedBy)
        put("updatedAt", FieldValue.serverTimestamp())
    }
}

@Keep
@IgnoreExtraProperties
data class FirestoreBankBranch(
    @DocumentId val id: String = "",
    val userId: String = "",
    val ifsc: String = "",
    val bankName: String = "",
    val branchName: String = "",
    val address: String = "",
    val city: String = "",
    val district: String = "",
    val state: String = "Gujarat",
    val verified: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FirestoreLocation(
    @DocumentId val id: String = "",
    val userId: String = "",
    val district: String = "",
    val taluka: String = "",
    val village: String = "",
    val pinCode: String = "",
    val districtGu: String = "",
    val talukaGu: String = "",
    val villageGu: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FirestoreStaffMember(
    @DocumentId val id: String = "",
    val userId: String = "",
    val staffName: String = "",
    val role: String = "VIEWER",
    val phone: String = "",
    val email: String = "",
    val active: Boolean = true,
    val pinHash: String = "",
    val permissionsJson: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FirestoreCloudBackup(
    @DocumentId val id: String = "",
    val userId: String = "",
    val label: String = "",
    val farmerCount: Long = 0L,
    val payloadJson: String = "",
    val checksum: String = "",
    val createdBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FirestoreFarmerPlot(
    @DocumentId val id: String = "",
    val userId: String = "",
    val farmerId: String = "",
    val plotName: String = "",
    val surveyNumber: String = "",
    val cropName: String = "",
    val season: String = "Kharif",
    val areaValue: Double = 0.0,
    val areaUnit: String = "Vigha",
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    val irrigationType: String = "Borewell",
    val sowingDate: String = "",
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(uid: String): Map<String, Any> = buildMap {
        put("userId", uid)
        put("farmerId", farmerId)
        put("plotName", plotName)
        put("cropName", cropName)
        put("latitude", latitude)
        put("longitude", longitude)
        put("areaValue", areaValue)
        if (surveyNumber.isNotEmpty()) put("surveyNumber", surveyNumber)
        if (season.isNotEmpty()) put("season", season)
        if (areaUnit.isNotEmpty()) put("areaUnit", areaUnit)
        if (irrigationType.isNotEmpty()) put("irrigationType", irrigationType)
        if (sowingDate.isNotEmpty()) put("sowingDate", sowingDate)
        if (notes.isNotEmpty()) put("notes", notes)
        put("createdAt", FieldValue.serverTimestamp())
        put("updatedAt", FieldValue.serverTimestamp())
    }

    fun toUpdateMap(): Map<String, Any> = buildMap {
        put("plotName", plotName)
        put("surveyNumber", surveyNumber)
        put("cropName", cropName)
        put("season", season)
        put("areaValue", areaValue)
        put("areaUnit", areaUnit)
        put("latitude", latitude)
        put("longitude", longitude)
        put("irrigationType", irrigationType)
        put("sowingDate", sowingDate)
        put("notes", notes)
        put("updatedAt", FieldValue.serverTimestamp())
    }
}
