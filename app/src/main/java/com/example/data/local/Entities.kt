package com.example.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "farmers",
    indices = [
        Index(value = ["farmerCode"], unique = true),
        Index(value = ["fullName"]),
        Index(value = ["mobile"]),
        Index(value = ["village"]),
        Index(value = ["taluka"]),
        Index(value = ["district"]),
        Index(value = ["ifscCode"]),
        Index(value = ["archived"])
    ]
)
data class FarmerEntity(
    @PrimaryKey val id: String,
    val farmerCode: String,
    val fullName: String,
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
    // Bank Details (account encrypted + masked preview)
    val accountHolderName: String = "",
    val bankAccountMasked: String = "",
    val bankAccountEncrypted: String = "",
    val ifscCode: String = "",
    val bankName: String = "",
    val branchName: String = "",
    val bankAddress: String = "",
    val accountType: String = "Saving",
    // Documents & Sensitive IDs (encrypted + masked preview)
    val aadhaarMasked: String = "",
    val aadhaarEncrypted: String = "",
    val panMasked: String = "",
    val panEncrypted: String = "",
    val aadhaarFrontDocId: String = "",
    val aadhaarBackDocId: String = "",
    val panDocId: String = "",
    val passbookDocId: String = "",
    val additionalDocId: String = "",
    // Extra & Governance
    val notes: String = "",
    val customFieldsJson: String = "",
    val lastModifiedByStaff: String = "",
    val lastModifiedByRole: String = "",
    val archived: Boolean = false,
    val active: Boolean = true,
    val favorite: Boolean = false,
    val archivedAt: String = "",
    val archivedBy: String = "",
    val syncStatus: String = "PENDING", // PENDING | SYNCED
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "bank_branches",
    indices = [
        Index(value = ["bankName"]),
        Index(value = ["branchName"]),
        Index(value = ["district"])
    ]
)
data class BankBranchEntity(
    @PrimaryKey val ifsc: String,
    val bankName: String,
    val branchName: String,
    val address: String = "",
    val city: String = "",
    val district: String = "",
    val state: String = "Gujarat",
    val verified: Boolean = true,
    val syncStatus: String = "SEEDED",
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "gujarat_locations",
    indices = [
        Index(value = ["district"]),
        Index(value = ["taluka"]),
        Index(value = ["village"]),
        Index(value = ["district", "taluka", "village"], unique = true)
    ]
)
data class LocationEntity(
    @PrimaryKey val id: String,
    val district: String,
    val taluka: String,
    val village: String,
    val pinCode: String = "",
    val districtGu: String = "",
    val talukaGu: String = "",
    val villageGu: String = "",
    val syncStatus: String = "SEEDED",
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "staff_members")
data class StaffEntity(
    @PrimaryKey val id: String,
    val staffName: String,
    val role: String, // SUPER_ADMIN, ADMIN, MANAGER, DATA_ENTRY, VIEWER
    val phone: String = "",
    val email: String = "",
    val active: Boolean = true,
    val pinHash: String = "",
    val permissionsJson: String = "",
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "audit_logs",
    indices = [Index(value = ["entityId"]), Index(value = ["timestampMillis"])]
)
data class AuditLogEntity(
    @PrimaryKey val id: String,
    val action: String,
    val entityType: String,
    val entityId: String,
    val summary: String,
    val staffName: String,
    val staffRole: String,
    val timestampMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "whatsapp_logs")
data class WhatsappLogEntity(
    @PrimaryKey val id: String,
    val recipientCount: Int,
    val deliveredCount: Int,
    val failedCount: Int,
    val channel: String,
    val messagePreview: String,
    val filterSummary: String = "",
    val status: String,
    val failedDetails: String = "",
    val staffName: String,
    val timestampMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "reminders")
data class ReminderEntity(
    @PrimaryKey val id: String,
    val farmerId: String = "",
    val farmerName: String = "",
    val title: String,
    val notes: String = "",
    val dueAtMillis: Long,
    val completed: Boolean = false,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "backup_records")
data class BackupRecordEntity(
    @PrimaryKey val id: String,
    val label: String,
    val farmerCount: Int,
    val filePath: String,
    val checksum: String,
    val createdBy: String,
    val isCloudSynced: Boolean = false,
    val timestampMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "search_history")
data class SearchHistoryEntity(
    @PrimaryKey val query: String,
    val timestampMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "recently_viewed")
data class RecentlyViewedEntity(
    @PrimaryKey val farmerId: String,
    val viewedAtMillis: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "farmer_plots",
    indices = [Index(value = ["farmerId"])]
)
data class FarmerPlotEntity(
    @PrimaryKey val id: String,
    val farmerId: String,
    val plotName: String,
    val surveyNumber: String = "",
    val cropName: String,
    val season: String = "Kharif",
    val areaValue: Double = 0.0,
    val areaUnit: String = "Vigha",
    val latitude: Double,
    val longitude: Double,
    val irrigationType: String = "Borewell",
    val sowingDate: String = "",
    val notes: String = "",
    val syncStatus: String = "PENDING",
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis()
)
