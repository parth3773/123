package com.example.data.remote

import android.content.Context
import com.example.R
import com.example.data.local.AuditLogEntity
import com.example.data.local.BankBranchEntity
import com.example.data.local.FarmerEntity
import com.example.data.local.FarmerPlotEntity
import com.example.data.local.LocationEntity
import com.example.data.local.ReminderEntity
import com.example.data.local.StaffEntity
import com.example.data.local.WhatsappLogEntity
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await
import kotlin.coroutines.cancellation.CancellationException

class FirestoreSyncRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    suspend fun ensureWorkspaceInitialized(): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "users/$uid"
        return try {
            val docRef = db.collection("users").document(uid)
            val snap = docRef.get().await()
            val email = auth.currentUser?.email.orEmpty()
            val displayName = auth.currentUser?.displayName ?: "Krushidhan Staff"
            if (!snap.exists()) {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "email" to email.take(200),
                        "displayName" to displayName.take(120),
                        "organizationName" to "KRUSHIDHAN PRODUCER COMPANY LIMITED",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.update(
                    mapOf(
                        "email" to email.take(200),
                        "displayName" to displayName.take(120),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun upsertFarmer(farmer: FarmerEntity): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauth"}/farmers/${farmer.id}"
        return try {
            val uid = requireUserId()
            require(farmer.id.isNotBlank()) { "Farmer ID cannot be blank" }
            val docRef = db.collection("users").document(uid).collection("farmers").document(farmer.id)
            path = docRef.path
            val existing = docRef.get().await()
            val fsFarmer = farmer.toFirestoreModel(uid)
            if (existing.exists()) {
                docRef.update(fsFarmer.toUpdateMap()).await()
            } else {
                docRef.set(fsFarmer.toCreateMap(uid)).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun hardDeleteArchivedFarmer(farmerId: String): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauth"}/farmers/$farmerId"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("farmers").document(farmerId)
            path = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun fetchAllFarmers(): Result<List<FarmerEntity>> {
        var path = "users/${auth.currentUser?.uid ?: "unauth"}/farmers"
        return try {
            val uid = requireUserId()
            path = "users/$uid/farmers"
            val snap = db.collection("users").document(uid).collection("farmers").get().await()
            val list = snap.toObjects(
                FirestoreFarmer::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            ).map { it.toEntity() }
            Result.success(list)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, path)
            Result.failure(e)
        }
    }

    suspend fun upsertBank(bank: BankBranchEntity): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauth"}/banks/${bank.ifsc}"
        return try {
            val uid = requireUserId()
            val safeId = bank.ifsc.uppercase().replace(Regex("[^A-Z0-9_\\-]"), "_")
            val docRef = db.collection("users").document(uid).collection("banks").document(safeId)
            path = docRef.path
            val existing = docRef.get().await()
            if (existing.exists()) {
                docRef.update(
                    mapOf(
                        "ifsc" to bank.ifsc.take(20),
                        "bankName" to bank.bankName.take(150),
                        "branchName" to bank.branchName.take(150),
                        "address" to bank.address.take(400),
                        "city" to bank.city.take(100),
                        "district" to bank.district.take(100),
                        "state" to bank.state.take(80),
                        "verified" to bank.verified,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "ifsc" to bank.ifsc.take(20),
                        "bankName" to bank.bankName.take(150),
                        "branchName" to bank.branchName.take(150),
                        "address" to bank.address.take(400),
                        "city" to bank.city.take(100),
                        "district" to bank.district.take(100),
                        "state" to bank.state.take(80),
                        "verified" to bank.verified,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun fetchCustomBanks(): Result<List<BankBranchEntity>> {
        var path = "users/${auth.currentUser?.uid ?: "unauth"}/banks"
        return try {
            val uid = requireUserId()
            path = "users/$uid/banks"
            val snap = db.collection("users").document(uid).collection("banks").get().await()
            val list = snap.toObjects(
                FirestoreBankBranch::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            ).map {
                BankBranchEntity(
                    ifsc = it.ifsc,
                    bankName = it.bankName,
                    branchName = it.branchName,
                    address = it.address,
                    city = it.city,
                    district = it.district,
                    state = it.state,
                    verified = it.verified,
                    syncStatus = "SYNCED"
                )
            }
            Result.success(list)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, path)
            Result.failure(e)
        }
    }

    suspend fun upsertLocation(loc: LocationEntity): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauth"}/locations/${loc.id}"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("locations").document(loc.id)
            path = docRef.path
            val existing = docRef.get().await()
            if (existing.exists()) {
                docRef.update(
                    mapOf(
                        "district" to loc.district.take(100),
                        "taluka" to loc.taluka.take(100),
                        "village" to loc.village.take(120),
                        "pinCode" to loc.pinCode.take(12),
                        "districtGu" to loc.districtGu.take(120),
                        "talukaGu" to loc.talukaGu.take(120),
                        "villageGu" to loc.villageGu.take(140),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "district" to loc.district.take(100),
                        "taluka" to loc.taluka.take(100),
                        "village" to loc.village.take(120),
                        "pinCode" to loc.pinCode.take(12),
                        "districtGu" to loc.districtGu.take(120),
                        "talukaGu" to loc.talukaGu.take(120),
                        "villageGu" to loc.villageGu.take(140),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun fetchCustomLocations(): Result<List<LocationEntity>> {
        var path = "users/${auth.currentUser?.uid ?: "unauth"}/locations"
        return try {
            val uid = requireUserId()
            path = "users/$uid/locations"
            val snap = db.collection("users").document(uid).collection("locations").get().await()
            val list = snap.toObjects(
                FirestoreLocation::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            ).map {
                LocationEntity(
                    id = it.id,
                    district = it.district,
                    taluka = it.taluka,
                    village = it.village,
                    pinCode = it.pinCode,
                    districtGu = it.districtGu,
                    talukaGu = it.talukaGu,
                    villageGu = it.villageGu,
                    syncStatus = "SYNCED"
                )
            }
            Result.success(list)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, path)
            Result.failure(e)
        }
    }

    suspend fun upsertStaff(staff: StaffEntity): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauth"}/staff/${staff.id}"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("staff").document(staff.id)
            path = docRef.path
            val existing = docRef.get().await()
            if (existing.exists()) {
                docRef.update(
                    mapOf(
                        "staffName" to staff.staffName.take(120),
                        "role" to staff.role,
                        "phone" to staff.phone.take(20),
                        "email" to staff.email.take(200),
                        "active" to staff.active,
                        "pinHash" to staff.pinHash.take(128),
                        "permissionsJson" to staff.permissionsJson.take(2000),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "staffName" to staff.staffName.take(120),
                        "role" to staff.role,
                        "phone" to staff.phone.take(20),
                        "email" to staff.email.take(200),
                        "active" to staff.active,
                        "pinHash" to staff.pinHash.take(128),
                        "permissionsJson" to staff.permissionsJson.take(2000),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun pushAuditLog(log: AuditLogEntity): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauth"}/audit_logs/${log.id}"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("audit_logs").document(log.id)
            path = docRef.path
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "action" to log.action.take(80),
                    "entityType" to log.entityType.take(60),
                    "entityId" to log.entityId.take(128),
                    "summary" to log.summary.take(500),
                    "staffName" to log.staffName.take(120),
                    "staffRole" to log.staffRole.take(40),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun pushWhatsappLog(log: WhatsappLogEntity): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauth"}/whatsapp_logs/${log.id}"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("whatsapp_logs").document(log.id)
            path = docRef.path
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "recipientCount" to log.recipientCount,
                    "deliveredCount" to log.deliveredCount,
                    "failedCount" to log.failedCount,
                    "channel" to log.channel.take(60),
                    "messagePreview" to log.messagePreview.take(2000),
                    "filterSummary" to log.filterSummary.take(300),
                    "status" to log.status.take(40),
                    "failedDetails" to log.failedDetails.take(2000),
                    "staffName" to log.staffName.take(120),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun upsertReminder(reminder: ReminderEntity): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauth"}/reminders/${reminder.id}"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("reminders").document(reminder.id)
            path = docRef.path
            val existing = docRef.get().await()
            if (existing.exists()) {
                docRef.update(
                    mapOf(
                        "farmerId" to reminder.farmerId.take(128),
                        "farmerName" to reminder.farmerName.take(150),
                        "title" to reminder.title.take(200),
                        "notes" to reminder.notes.take(1000),
                        "dueAtMillis" to reminder.dueAtMillis,
                        "completed" to reminder.completed,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "farmerId" to reminder.farmerId.take(128),
                        "farmerName" to reminder.farmerName.take(150),
                        "title" to reminder.title.take(200),
                        "notes" to reminder.notes.take(1000),
                        "dueAtMillis" to reminder.dueAtMillis,
                        "completed" to reminder.completed,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun uploadCloudBackup(
        backupId: String,
        label: String,
        farmerCount: Int,
        payloadJson: String,
        checksum: String,
        createdBy: String
    ): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauth"}/backups/$backupId"
        return try {
            val uid = requireUserId()
            require(payloadJson.length <= 850_000) {
                "Cloud backup snapshot exceeds single-document size limit; use local file backup for large archives."
            }
            val docRef = db.collection("users").document(uid).collection("backups").document(backupId)
            path = docRef.path
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "label" to label.take(160),
                    "farmerCount" to farmerCount,
                    "payloadJson" to payloadJson,
                    "checksum" to checksum.take(128),
                    "createdBy" to createdBy.take(120),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun fetchCloudBackups(): Result<List<FirestoreCloudBackup>> {
        var path = "users/${auth.currentUser?.uid ?: "unauth"}/backups"
        return try {
            val uid = requireUserId()
            path = "users/$uid/backups"
            val snap = db.collection("users").document(uid).collection("backups").get().await()
            val list = snap.toObjects(
                FirestoreCloudBackup::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            ).sortedByDescending { it.createdAt?.seconds ?: 0L }
            Result.success(list)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, path)
            Result.failure(e)
        }
    }

    suspend fun saveWorkspaceSetting(settingKey: String, configJson: String): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauth"}/settings/$settingKey"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("settings").document(settingKey)
            path = docRef.path
            val existing = docRef.get().await()
            if (existing.exists()) {
                docRef.update(
                    mapOf(
                        "settingKey" to settingKey.take(80),
                        "configJson" to configJson.take(20000),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "settingKey" to settingKey.take(80),
                        "configJson" to configJson.take(20000),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    private fun FarmerEntity.toFirestoreModel(uid: String) = FirestoreFarmer(
        id = id,
        userId = uid,
        farmerCode = farmerCode.take(40),
        fullName = fullName.take(150),
        fatherName = fatherName.take(120),
        surname = surname.take(120),
        mobile = mobile.take(20),
        alternateMobile = alternateMobile.take(20),
        whatsappNumber = whatsappNumber.take(20),
        gender = gender.take(30),
        dob = dob.take(30),
        address = address.take(500),
        village = village.take(100),
        taluka = taluka.take(100),
        district = district.take(100),
        pinCode = pinCode.take(12),
        registrationDate = registrationDate.take(40),
        photoDocId = photoDocId.take(128),
        accountHolderName = accountHolderName.take(150),
        bankAccountMasked = bankAccountMasked.take(40),
        bankAccountEncrypted = bankAccountEncrypted.take(500),
        ifscCode = ifscCode.take(20),
        bankName = bankName.take(150),
        branchName = branchName.take(150),
        bankAddress = bankAddress.take(400),
        accountType = accountType.take(30),
        aadhaarMasked = aadhaarMasked.take(30),
        aadhaarEncrypted = aadhaarEncrypted.take(500),
        panMasked = panMasked.take(30),
        panEncrypted = panEncrypted.take(500),
        aadhaarFrontDocId = aadhaarFrontDocId.take(128),
        aadhaarBackDocId = aadhaarBackDocId.take(128),
        panDocId = panDocId.take(128),
        passbookDocId = passbookDocId.take(128),
        additionalDocId = additionalDocId.take(128),
        notes = notes.take(2000),
        customFieldsJson = customFieldsJson.take(4000),
        lastModifiedByStaff = lastModifiedByStaff.take(120),
        lastModifiedByRole = lastModifiedByRole.take(40),
        archived = archived,
        active = active,
        favorite = favorite,
        archivedAt = archivedAt.take(40),
        archivedBy = archivedBy.take(120)
    )

    private fun FirestoreFarmer.toEntity(): FarmerEntity = FarmerEntity(
        id = id,
        farmerCode = farmerCode,
        fullName = fullName,
        fatherName = fatherName,
        surname = surname,
        mobile = mobile,
        alternateMobile = alternateMobile,
        whatsappNumber = whatsappNumber,
        gender = gender,
        dob = dob,
        address = address,
        village = village,
        taluka = taluka,
        district = district,
        pinCode = pinCode,
        registrationDate = registrationDate,
        photoDocId = photoDocId,
        accountHolderName = accountHolderName,
        bankAccountMasked = bankAccountMasked,
        bankAccountEncrypted = bankAccountEncrypted,
        ifscCode = ifscCode,
        bankName = bankName,
        branchName = branchName,
        bankAddress = bankAddress,
        accountType = accountType,
        aadhaarMasked = aadhaarMasked,
        aadhaarEncrypted = aadhaarEncrypted,
        panMasked = panMasked,
        panEncrypted = panEncrypted,
        aadhaarFrontDocId = aadhaarFrontDocId,
        aadhaarBackDocId = aadhaarBackDocId,
        panDocId = panDocId,
        passbookDocId = passbookDocId,
        additionalDocId = additionalDocId,
        notes = notes,
        customFieldsJson = customFieldsJson,
        lastModifiedByStaff = lastModifiedByStaff,
        lastModifiedByRole = lastModifiedByRole,
        archived = archived,
        active = active,
        favorite = favorite,
        archivedAt = archivedAt,
        archivedBy = archivedBy,
        syncStatus = "SYNCED",
        createdAtMillis = createdAt?.toDate()?.time ?: System.currentTimeMillis(),
        updatedAtMillis = updatedAt?.toDate()?.time ?: System.currentTimeMillis()
    )

    suspend fun upsertFarmerPlot(plot: FarmerPlotEntity): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauth"}/farmer_plots/${plot.id}"
        return try {
            val uid = requireUserId()
            require(plot.id.isNotBlank()) { "Plot ID cannot be blank" }
            val docRef = db.collection("users").document(uid).collection("farmer_plots").document(plot.id)
            path = docRef.path
            val existing = docRef.get().await()
            val model = FirestoreFarmerPlot(
                id = plot.id,
                userId = uid,
                farmerId = plot.farmerId,
                plotName = plot.plotName.take(140),
                surveyNumber = plot.surveyNumber.take(60),
                cropName = plot.cropName.take(120),
                season = plot.season.take(40),
                areaValue = plot.areaValue.coerceIn(0.0, 100000.0),
                areaUnit = plot.areaUnit.take(30),
                latitude = plot.latitude.coerceIn(-90.0, 90.0),
                longitude = plot.longitude.coerceIn(-180.0, 180.0),
                irrigationType = plot.irrigationType.take(50),
                sowingDate = plot.sowingDate.take(40),
                notes = plot.notes.take(1000)
            )
            if (existing.exists()) {
                docRef.update(model.toUpdateMap()).await()
            } else {
                docRef.set(model.toCreateMap(uid)).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteFarmerPlot(plotId: String): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauth"}/farmer_plots/$plotId"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("farmer_plots").document(plotId)
            path = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun fetchAllFarmerPlots(): Result<List<FarmerPlotEntity>> {
        var path = "users/${auth.currentUser?.uid ?: "unauth"}/farmer_plots"
        return try {
            val uid = requireUserId()
            path = "users/$uid/farmer_plots"
            val snap = db.collection("users").document(uid).collection("farmer_plots").get().await()
            val list = snap.toObjects(
                FirestoreFarmerPlot::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            ).map {
                FarmerPlotEntity(
                    id = it.id,
                    farmerId = it.farmerId,
                    plotName = it.plotName,
                    surveyNumber = it.surveyNumber,
                    cropName = it.cropName,
                    season = it.season,
                    areaValue = it.areaValue,
                    areaUnit = it.areaUnit,
                    latitude = it.latitude,
                    longitude = it.longitude,
                    irrigationType = it.irrigationType,
                    sowingDate = it.sowingDate,
                    notes = it.notes,
                    syncStatus = "SYNCED",
                    createdAtMillis = it.createdAt?.toDate()?.time ?: System.currentTimeMillis(),
                    updatedAtMillis = it.updatedAt?.toDate()?.time ?: System.currentTimeMillis()
                )
            }
            Result.success(list)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, path)
            Result.failure(e)
        }
    }
}
