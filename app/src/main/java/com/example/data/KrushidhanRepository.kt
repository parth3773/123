package com.example.data

import android.content.Context
import android.net.Uri
import com.example.core.security.CryptoManager
import com.example.data.export.TabularDataset
import com.example.data.local.AppDatabase
import com.example.data.local.AuditLogEntity
import com.example.data.local.BackupRecordEntity
import com.example.data.local.BankBranchEntity
import com.example.data.local.FarmerEntity
import com.example.data.local.FarmerPlotEntity
import com.example.data.local.LocationEntity
import com.example.data.local.RecentlyViewedEntity
import com.example.data.local.ReminderEntity
import com.example.data.local.SearchHistoryEntity
import com.example.data.local.StaffEntity
import com.example.data.local.WhatsappLogEntity
import com.example.data.preferences.SettingsDataStore
import com.example.data.remote.FirestoreCloudBackup
import com.example.data.remote.FirestoreSyncRepository
import com.example.data.remote.IfscLookupService
import com.example.data.seed.GujaratSeedData
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

data class ImportPreviewResult(
    val validFarmers: List<FarmerEntity>,
    val duplicateRows: List<String>,
    val errorRows: List<String>
)

data class SyncSummary(
    val uploadedCount: Int,
    val downloadedCount: Int,
    val message: String
)

class KrushidhanRepository(
    private val context: Context,
    private val db: AppDatabase,
    private val firestoreRepo: FirestoreSyncRepository,
    val settingsStore: SettingsDataStore
) {
    private val farmerDao = db.farmerDao()
    private val bankDao = db.bankBranchDao()
    private val locationDao = db.locationDao()
    private val govDao = db.governanceDao()
    private val plotDao = db.farmerPlotDao()

    val activeFarmers: Flow<List<FarmerEntity>> = farmerDao.observeActiveFarmers()
    val archivedFarmers: Flow<List<FarmerEntity>> = farmerDao.observeArchivedFarmers()
    val allBanks: Flow<List<BankBranchEntity>> = bankDao.observeAllBanks()
    val allLocations: Flow<List<LocationEntity>> = locationDao.observeAllLocations()
    val districts: Flow<List<String>> = locationDao.observeDistricts()
    val staffList: Flow<List<StaffEntity>> = govDao.observeStaff()
    val auditLogs: Flow<List<AuditLogEntity>> = govDao.observeAuditLogs()
    val whatsappLogs: Flow<List<WhatsappLogEntity>> = govDao.observeWhatsappLogs()
    val reminders: Flow<List<ReminderEntity>> = govDao.observeReminders()
    val backups: Flow<List<BackupRecordEntity>> = govDao.observeBackups()
    val searchHistory: Flow<List<SearchHistoryEntity>> = govDao.observeSearchHistory()
    val recentlyViewed: Flow<List<RecentlyViewedEntity>> = govDao.observeRecentlyViewed()
    val allPlots: Flow<List<FarmerPlotEntity>> = plotDao.observeAllPlots()

    fun observeFarmer(id: String): Flow<FarmerEntity?> = farmerDao.observeFarmerById(id)
    fun observeFarmerLogs(farmerId: String): Flow<List<AuditLogEntity>> = govDao.observeLogsForEntity(farmerId)
    fun observeFarmerPlots(farmerId: String): Flow<List<FarmerPlotEntity>> = plotDao.observePlotsForFarmer(farmerId)

    suspend fun getPlotById(id: String): FarmerPlotEntity? = withContext(Dispatchers.IO) {
        plotDao.getPlotById(id)
    }

    suspend fun getPlotsForFarmerOnce(farmerId: String): List<FarmerPlotEntity> = withContext(Dispatchers.IO) {
        plotDao.getPlotsForFarmerOnce(farmerId)
    }

    suspend fun saveFarmerPlot(
        plot: FarmerPlotEntity,
        isEdit: Boolean,
        staffName: String,
        staffRole: String
    ): Result<FarmerPlotEntity> = withContext(Dispatchers.IO) {
        try {
            val now = System.currentTimeMillis()
            val prepared = plot.copy(
                syncStatus = "PENDING",
                createdAtMillis = if (isEdit) plot.createdAtMillis else now,
                updatedAtMillis = now
            )
            plotDao.upsertPlot(prepared)
            val syncRes = firestoreRepo.upsertFarmerPlot(prepared)
            val synced = if (syncRes.isSuccess) {
                prepared.copy(syncStatus = "SYNCED").also { plotDao.upsertPlot(it) }
            } else {
                prepared
            }
            logAudit(
                action = if (isEdit) "UPDATE_FARMER_PLOT" else "CREATE_FARMER_PLOT",
                entityType = "FARMER",
                entityId = synced.farmerId,
                summary = "${if (isEdit) "Updated" else "Mapped"} plot '${synced.plotName}' (${synced.cropName}) at ${String.format(Locale.US, "%.5f, %.5f", synced.latitude, synced.longitude)}",
                staffName = staffName,
                staffRole = staffRole
            )
            Result.success(synced)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun deleteFarmerPlot(
        plot: FarmerPlotEntity,
        staffName: String,
        staffRole: String
    ): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            plotDao.deletePlotById(plot.id)
            firestoreRepo.deleteFarmerPlot(plot.id)
            logAudit(
                action = "DELETE_FARMER_PLOT",
                entityType = "FARMER",
                entityId = plot.farmerId,
                summary = "Removed plot '${plot.plotName}' (${plot.cropName})",
                staffName = staffName,
                staffRole = staffRole
            )
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun ensureSeededAndWorkspaceReady() = withContext(Dispatchers.IO) {
        if (locationDao.countLocations() == 0) {
            locationDao.upsertLocations(GujaratSeedData.initialLocations)
        }
        if (bankDao.countBanks() == 0) {
            bankDao.upsertBanks(GujaratSeedData.initialBanks)
        }
        if (govDao.countStaff() == 0) {
            govDao.upsertStaffList(GujaratSeedData.defaultStaff)
        }
        firestoreRepo.ensureWorkspaceInitialized()
    }

    suspend fun generateNextFarmerCode(): String = withContext(Dispatchers.IO) {
        val year = SimpleDateFormat("yyyy", Locale.US).format(Date())
        val total = farmerDao.countAllFarmers()
        var seq = total + 1
        var candidate = "KR-$year-${seq.toString().padStart(4, '0')}"
        while (farmerDao.findDuplicateByCode(candidate) != null) {
            seq++
            candidate = "KR-$year-${seq.toString().padStart(4, '0')}"
        }
        candidate
    }

    suspend fun checkDuplicates(
        mobile: String,
        farmerCode: String,
        excludeId: String = ""
    ): String? = withContext(Dispatchers.IO) {
        if (mobile.isNotBlank()) {
            val dupMob = farmerDao.findDuplicateByMobile(mobile.trim(), excludeId)
            if (dupMob != null) {
                return@withContext "Duplicate mobile number matches ${dupMob.fullName} (${dupMob.farmerCode})."
            }
        }
        if (farmerCode.isNotBlank()) {
            val dupCode = farmerDao.findDuplicateByCode(farmerCode.trim(), excludeId)
            if (dupCode != null) {
                return@withContext "Duplicate Farmer Code matches ${dupCode.fullName}."
            }
        }
        null
    }

    suspend fun saveFarmer(
        farmer: FarmerEntity,
        plainBankAccount: String,
        plainAadhaar: String,
        plainPan: String,
        isEdit: Boolean,
        staffName: String,
        staffRole: String
    ): Result<FarmerEntity> = withContext(Dispatchers.IO) {
        try {
            val now = System.currentTimeMillis()
            val regDate = farmer.registrationDate.ifBlank {
                SimpleDateFormat("dd-MM-yyyy", Locale.US).format(Date(now))
            }
            val encBank = if (plainBankAccount.isNotBlank()) CryptoManager.encryptText(plainBankAccount) else farmer.bankAccountEncrypted
            val maskBank = if (plainBankAccount.isNotBlank()) CryptoManager.maskAccount(plainBankAccount) else farmer.bankAccountMasked

            val encAadhaar = if (plainAadhaar.isNotBlank()) CryptoManager.encryptText(plainAadhaar) else farmer.aadhaarEncrypted
            val maskAadhaar = if (plainAadhaar.isNotBlank()) CryptoManager.maskAadhaar(plainAadhaar) else farmer.aadhaarMasked

            val encPan = if (plainPan.isNotBlank()) CryptoManager.encryptText(plainPan.uppercase()) else farmer.panEncrypted
            val maskPan = if (plainPan.isNotBlank()) CryptoManager.maskPan(plainPan.uppercase()) else farmer.panMasked

            val finalEntity = farmer.copy(
                registrationDate = regDate,
                bankAccountEncrypted = encBank,
                bankAccountMasked = maskBank,
                aadhaarEncrypted = encAadhaar,
                aadhaarMasked = maskAadhaar,
                panEncrypted = encPan,
                panMasked = maskPan,
                lastModifiedByStaff = staffName,
                lastModifiedByRole = staffRole,
                syncStatus = "PENDING",
                createdAtMillis = if (isEdit) farmer.createdAtMillis else now,
                updatedAtMillis = now
            )

            farmerDao.upsertFarmer(finalEntity)
            val syncRes = firestoreRepo.upsertFarmer(finalEntity)
            val syncedEntity = if (syncRes.isSuccess) {
                finalEntity.copy(syncStatus = "SYNCED").also { farmerDao.upsertFarmer(it) }
            } else {
                finalEntity
            }

            logAudit(
                action = if (isEdit) "UPDATE_FARMER" else "CREATE_FARMER",
                entityType = "FARMER",
                entityId = syncedEntity.id,
                summary = "${if (isEdit) "Updated" else "Registered"} ${syncedEntity.fullName} (${syncedEntity.farmerCode}) - ${syncedEntity.village}",
                staffName = staffName,
                staffRole = staffRole
            )
            Result.success(syncedEntity)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun toggleFavorite(farmer: FarmerEntity) = withContext(Dispatchers.IO) {
        val updated = farmer.copy(
            favorite = !farmer.favorite,
            updatedAtMillis = System.currentTimeMillis(),
            syncStatus = "PENDING"
        )
        farmerDao.upsertFarmer(updated)
        if (firestoreRepo.upsertFarmer(updated).isSuccess) {
            farmerDao.upsertFarmer(updated.copy(syncStatus = "SYNCED"))
        }
    }

    suspend fun archiveFarmer(farmer: FarmerEntity, staffName: String, staffRole: String): Result<Unit> =
        withContext(Dispatchers.IO) {
            try {
                val archivedDate = SimpleDateFormat("dd-MM-yyyy HH:mm", Locale.US).format(Date())
                val updated = farmer.copy(
                    archived = true,
                    active = false,
                    archivedAt = archivedDate,
                    archivedBy = staffName,
                    lastModifiedByStaff = staffName,
                    lastModifiedByRole = staffRole,
                    updatedAtMillis = System.currentTimeMillis(),
                    syncStatus = "PENDING"
                )
                farmerDao.upsertFarmer(updated)
                if (firestoreRepo.upsertFarmer(updated).isSuccess) {
                    farmerDao.upsertFarmer(updated.copy(syncStatus = "SYNCED"))
                }
                logAudit(
                    action = "ARCHIVE_FARMER",
                    entityType = "FARMER",
                    entityId = farmer.id,
                    summary = "Archived ${farmer.fullName} (${farmer.farmerCode})",
                    staffName = staffName,
                    staffRole = staffRole
                )
                Result.success(Unit)
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    suspend fun restoreFarmer(farmer: FarmerEntity, staffName: String, staffRole: String): Result<Unit> =
        withContext(Dispatchers.IO) {
            try {
                val updated = farmer.copy(
                    archived = false,
                    active = true,
                    archivedAt = "",
                    archivedBy = "",
                    lastModifiedByStaff = staffName,
                    lastModifiedByRole = staffRole,
                    updatedAtMillis = System.currentTimeMillis(),
                    syncStatus = "PENDING"
                )
                farmerDao.upsertFarmer(updated)
                if (firestoreRepo.upsertFarmer(updated).isSuccess) {
                    farmerDao.upsertFarmer(updated.copy(syncStatus = "SYNCED"))
                }
                logAudit(
                    action = "RESTORE_FARMER",
                    entityType = "FARMER",
                    entityId = farmer.id,
                    summary = "Restored ${farmer.fullName} (${farmer.farmerCode}) from archive",
                    staffName = staffName,
                    staffRole = staffRole
                )
                Result.success(Unit)
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    suspend fun permanentlyDeleteArchivedFarmer(farmer: FarmerEntity, staffName: String, staffRole: String): Result<Unit> =
        withContext(Dispatchers.IO) {
            try {
                if (!farmer.archived) {
                    return@withContext Result.failure(IllegalStateException("Only archived farmers can be permanently purged."))
                }
                listOf(
                    farmer.photoDocId,
                    farmer.aadhaarFrontDocId,
                    farmer.aadhaarBackDocId,
                    farmer.panDocId,
                    farmer.passbookDocId,
                    farmer.additionalDocId
                ).forEach { CryptoManager.deleteEncryptedDoc(context, it) }
                farmerDao.hardDeleteFarmer(farmer.id)
                firestoreRepo.hardDeleteArchivedFarmer(farmer.id)
                logAudit(
                    action = "PURGE_FARMER",
                    entityType = "FARMER",
                    entityId = farmer.id,
                    summary = "Permanently purged archived farmer ${farmer.fullName} (${farmer.farmerCode})",
                    staffName = staffName,
                    staffRole = staffRole
                )
                Result.success(Unit)
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    suspend fun saveEncryptedDocumentFromUri(uri: Uri, prefix: String): Result<String> =
        withContext(Dispatchers.IO) {
            try {
                val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                    ?: return@withContext Result.failure(IllegalArgumentException("Unable to open selected document."))
                if (bytes.size > 15 * 1024 * 1024) {
                    return@withContext Result.failure(IllegalArgumentException("Document exceeds 15MB limit."))
                }
                val docId = "${prefix}_${UUID.randomUUID().toString().replace("-", "").take(12)}"
                CryptoManager.encryptFileBytes(context, docId, bytes)
                Result.success(docId)
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    suspend fun lookupIfsc(ifsc: String): Result<BankBranchEntity> = withContext(Dispatchers.IO) {
        val clean = ifsc.trim().uppercase()
        val local = bankDao.findByIfsc(clean)
        if (local != null) return@withContext Result.success(local)

        val remote = IfscLookupService.fetchFromOfficialDirectory(clean)
        if (remote.isSuccess) {
            val branch = remote.getOrThrow()
            bankDao.upsertBank(branch)
            firestoreRepo.upsertBank(branch)
        }
        remote
    }

    suspend fun saveBankBranch(bank: BankBranchEntity, staffName: String, staffRole: String): Result<Unit> =
        withContext(Dispatchers.IO) {
            val cleanIfsc = bank.ifsc.trim().uppercase()
            if (!GujaratSeedData.isValidIfsc(cleanIfsc)) {
                return@withContext Result.failure(IllegalArgumentException("Invalid IFSC format (must match e.g. SBIN0000315)."))
            }
            val clean = bank.copy(ifsc = cleanIfsc, updatedAtMillis = System.currentTimeMillis())
            bankDao.upsertBank(clean)
            firestoreRepo.upsertBank(clean)
            logAudit("SAVE_BANK", "BANK", cleanIfsc, "Saved bank ${clean.bankName} - ${clean.branchName} ($cleanIfsc)", staffName, staffRole)
            Result.success(Unit)
        }

    suspend fun saveLocation(loc: LocationEntity, staffName: String, staffRole: String): Result<Unit> =
        withContext(Dispatchers.IO) {
            val existing = locationDao.findExact(loc.district.trim(), loc.taluka.trim(), loc.village.trim())
            val finalLoc = if (existing != null) {
                existing.copy(
                    pinCode = loc.pinCode.trim(),
                    districtGu = loc.districtGu.trim(),
                    talukaGu = loc.talukaGu.trim(),
                    villageGu = loc.villageGu.trim(),
                    updatedAtMillis = System.currentTimeMillis()
                )
            } else {
                val id = "loc_${UUID.randomUUID().toString().replace("-", "").take(10)}"
                loc.copy(
                    id = id,
                    district = loc.district.trim(),
                    taluka = loc.taluka.trim(),
                    village = loc.village.trim(),
                    updatedAtMillis = System.currentTimeMillis()
                )
            }
            locationDao.upsertLocation(finalLoc)
            firestoreRepo.upsertLocation(finalLoc)
            logAudit("SAVE_LOCATION", "LOCATION", finalLoc.id, "Saved ${finalLoc.village}, ${finalLoc.taluka}, ${finalLoc.district}", staffName, staffRole)
            Result.success(Unit)
        }

    suspend fun importBankDataset(dataset: TabularDataset, staffName: String, staffRole: String): Result<Int> =
        withContext(Dispatchers.IO) {
            try {
                val headers = dataset.headers.map { it.trim().lowercase() }
                val ifscIdx = headers.indexOfFirst { it.contains("ifsc") }
                val bankIdx = headers.indexOfFirst { it.contains("bank") }
                val branchIdx = headers.indexOfFirst { it.contains("branch") }
                val addrIdx = headers.indexOfFirst { it.contains("address") }
                val cityIdx = headers.indexOfFirst { it.contains("city") }
                val distIdx = headers.indexOfFirst { it.contains("district") }
                if (ifscIdx < 0 || bankIdx < 0) {
                    return@withContext Result.failure(IllegalArgumentException("Dataset must include IFSC and BANK columns."))
                }
                val parsed = dataset.rows.mapNotNull { row ->
                    val ifsc = row.getOrElse(ifscIdx) { "" }.trim().uppercase()
                    val bank = row.getOrElse(bankIdx) { "" }.trim()
                    val branch = if (branchIdx >= 0) row.getOrElse(branchIdx) { "" }.trim() else "Main"
                    if (!GujaratSeedData.isValidIfsc(ifsc) || bank.isBlank()) null
                    else BankBranchEntity(
                        ifsc = ifsc,
                        bankName = bank,
                        branchName = branch.ifBlank { "Main" },
                        address = if (addrIdx >= 0) row.getOrElse(addrIdx) { "" }.trim() else "",
                        city = if (cityIdx >= 0) row.getOrElse(cityIdx) { "" }.trim() else "",
                        district = if (distIdx >= 0) row.getOrElse(distIdx) { "" }.trim() else "",
                        verified = true,
                        syncStatus = "IMPORTED"
                    )
                }.distinctBy { it.ifsc }
                bankDao.upsertBanks(parsed)
                logAudit("IMPORT_BANKS", "BANK", "batch", "Imported ${parsed.size} verified IFSC branches", staffName, staffRole)
                Result.success(parsed.size)
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    suspend fun importLocationsDataset(dataset: TabularDataset, staffName: String, staffRole: String): Result<Int> =
        withContext(Dispatchers.IO) {
            try {
                val headers = dataset.headers.map { it.trim().lowercase() }
                val distIdx = headers.indexOfFirst { it.contains("district") && !it.contains("gu") }
                val talIdx = headers.indexOfFirst { it.contains("taluka") && !it.contains("gu") }
                val vilIdx = headers.indexOfFirst { it.contains("village") && !it.contains("gu") }
                val pinIdx = headers.indexOfFirst { it.contains("pin") }
                if (distIdx < 0 || talIdx < 0 || vilIdx < 0) {
                    return@withContext Result.failure(IllegalArgumentException("Dataset must include District, Taluka, and Village columns."))
                }
                val list = dataset.rows.mapNotNull { row ->
                    val d = row.getOrElse(distIdx) { "" }.trim()
                    val t = row.getOrElse(talIdx) { "" }.trim()
                    val v = row.getOrElse(vilIdx) { "" }.trim()
                    val p = if (pinIdx >= 0) row.getOrElse(pinIdx) { "" }.filter { it.isDigit() }.take(6) else ""
                    if (d.isBlank() || t.isBlank() || v.isBlank()) null
                    else {
                        val slug = "${d}_${t}_$v".lowercase().replace(Regex("[^a-z0-9]+"), "_").trim('_')
                        LocationEntity(
                            id = "loc_$slug",
                            district = d,
                            taluka = t,
                            village = v,
                            pinCode = p,
                            syncStatus = "IMPORTED"
                        )
                    }
                }.distinctBy { it.id }
                locationDao.upsertLocations(list)
                logAudit("IMPORT_LOCATIONS", "LOCATION", "batch", "Imported ${list.size} Gujarat locations", staffName, staffRole)
                Result.success(list.size)
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    suspend fun previewBulkFarmerImport(
        dataset: TabularDataset,
        columnMapping: Map<String, Int>
    ): ImportPreviewResult = withContext(Dispatchers.IO) {
        val existing = farmerDao.getAllFarmersOnce()
        val existingMobiles = existing.map { it.mobile.trim() }.filter { it.isNotEmpty() }.toMutableSet()
        val existingCodes = existing.map { it.farmerCode.trim() }.filter { it.isNotEmpty() }.toMutableSet()

        val valid = mutableListOf<FarmerEntity>()
        val duplicates = mutableListOf<String>()
        val errors = mutableListOf<String>()
        val regDate = SimpleDateFormat("dd-MM-yyyy", Locale.US).format(Date())
        val year = SimpleDateFormat("yyyy", Locale.US).format(Date())
        var seq = existing.size + 1

        dataset.rows.forEachIndexed { idx, row ->
            fun col(fieldKey: String): String =
                columnMapping[fieldKey]?.let { c -> row.getOrElse(c) { "" }.trim() }.orEmpty()

            val fullName = col("fullName")
            val mobile = col("mobile").filter { it.isDigit() }.takeLast(10)
            val village = col("village")
            val taluka = col("taluka")
            val district = col("district")
            val rawCode = col("farmerCode")

            if (fullName.isBlank() || mobile.length < 10 || village.isBlank() || district.isBlank()) {
                errors.add("Row ${idx + 2}: Missing mandatory Name/Mobile/Village/District ($fullName)")
                return@forEachIndexed
            }
            if (existingMobiles.contains(mobile)) {
                duplicates.add("Row ${idx + 2}: Duplicate mobile $mobile ($fullName)")
                return@forEachIndexed
            }
            val code = if (rawCode.isNotBlank() && !existingCodes.contains(rawCode)) {
                rawCode
            } else {
                var gen = "KR-$year-${seq.toString().padStart(4, '0')}"
                while (existingCodes.contains(gen)) {
                    seq++
                    gen = "KR-$year-${seq.toString().padStart(4, '0')}"
                }
                seq++
                gen
            }
            existingMobiles.add(mobile)
            existingCodes.add(code)

            val plainAcc = col("bankAccount")
            val plainAadhaar = col("aadhaar").filter { it.isDigit() }
            val plainPan = col("pan").uppercase()

            valid.add(
                FarmerEntity(
                    id = "farmer_${UUID.randomUUID().toString().replace("-", "").take(16)}",
                    farmerCode = code,
                    fullName = fullName,
                    fatherName = col("fatherName"),
                    surname = col("surname"),
                    mobile = mobile,
                    whatsappNumber = col("whatsapp").ifBlank { mobile },
                    address = col("address"),
                    village = village,
                    taluka = taluka.ifBlank { village },
                    district = district,
                    pinCode = col("pinCode"),
                    registrationDate = regDate,
                    accountHolderName = col("accountHolder").ifBlank { fullName },
                    bankAccountMasked = if (plainAcc.isNotBlank()) CryptoManager.maskAccount(plainAcc) else "",
                    bankAccountEncrypted = if (plainAcc.isNotBlank()) CryptoManager.encryptText(plainAcc) else "",
                    ifscCode = col("ifsc").uppercase(),
                    bankName = col("bankName"),
                    branchName = col("branchName"),
                    aadhaarMasked = if (plainAadhaar.isNotBlank()) CryptoManager.maskAadhaar(plainAadhaar) else "",
                    aadhaarEncrypted = if (plainAadhaar.isNotBlank()) CryptoManager.encryptText(plainAadhaar) else "",
                    panMasked = if (plainPan.isNotBlank()) CryptoManager.maskPan(plainPan) else "",
                    panEncrypted = if (plainPan.isNotBlank()) CryptoManager.encryptText(plainPan) else "",
                    syncStatus = "PENDING"
                )
            )
        }
        ImportPreviewResult(valid, duplicates, errors)
    }

    suspend fun commitBulkFarmerImport(
        farmers: List<FarmerEntity>,
        staffName: String,
        staffRole: String
    ): Int = withContext(Dispatchers.IO) {
        val stamped = farmers.map {
            it.copy(lastModifiedByStaff = staffName, lastModifiedByRole = staffRole)
        }
        farmerDao.upsertFarmers(stamped)
        logAudit("BULK_IMPORT", "FARMER", "batch", "Bulk imported ${stamped.size} farmers", staffName, staffRole)
        stamped.size
    }

    suspend fun recordSearchQuery(query: String) = withContext(Dispatchers.IO) {
        val q = query.trim()
        if (q.length >= 2) {
            govDao.upsertSearchHistory(SearchHistoryEntity(q, System.currentTimeMillis()))
        }
    }

    suspend fun clearSearchHistory() = withContext(Dispatchers.IO) {
        govDao.clearSearchHistory()
    }

    suspend fun markRecentlyViewed(farmerId: String) = withContext(Dispatchers.IO) {
        govDao.upsertRecentlyViewed(RecentlyViewedEntity(farmerId, System.currentTimeMillis()))
    }

    suspend fun saveStaffMember(staff: StaffEntity, actorName: String, actorRole: String) =
        withContext(Dispatchers.IO) {
            govDao.upsertStaff(staff)
            firestoreRepo.upsertStaff(staff)
            logAudit("SAVE_STAFF", "STAFF", staff.id, "Updated staff ${staff.staffName} (${staff.role})", actorName, actorRole)
        }

    suspend fun saveReminder(reminder: ReminderEntity) = withContext(Dispatchers.IO) {
        govDao.upsertReminder(reminder)
        firestoreRepo.upsertReminder(reminder)
    }

    suspend fun deleteReminder(id: String) = withContext(Dispatchers.IO) {
        govDao.deleteReminder(id)
    }

    suspend fun recordWhatsappCampaign(log: WhatsappLogEntity) = withContext(Dispatchers.IO) {
        govDao.insertWhatsappLog(log)
        firestoreRepo.pushWhatsappLog(log)
    }

    suspend fun logAudit(
        action: String,
        entityType: String,
        entityId: String,
        summary: String,
        staffName: String,
        staffRole: String
    ) = withContext(Dispatchers.IO) {
        val log = AuditLogEntity(
            id = "log_${UUID.randomUUID().toString().replace("-", "").take(16)}",
            action = action,
            entityType = entityType,
            entityId = entityId,
            summary = summary,
            staffName = staffName,
            staffRole = staffRole,
            timestampMillis = System.currentTimeMillis()
        )
        govDao.insertAuditLog(log)
        firestoreRepo.pushAuditLog(log)
    }

    suspend fun syncWithCloud(staffName: String, staffRole: String): Result<SyncSummary> =
        withContext(Dispatchers.IO) {
            try {
                firestoreRepo.ensureWorkspaceInitialized()
                val localFarmers = farmerDao.getAllFarmersOnce()
                var uploaded = 0
                localFarmers.filter { it.syncStatus != "SYNCED" }.forEach { f ->
                    if (firestoreRepo.upsertFarmer(f).isSuccess) {
                        farmerDao.upsertFarmer(f.copy(syncStatus = "SYNCED"))
                        uploaded++
                    }
                }
                val remoteRes = firestoreRepo.fetchAllFarmers()
                var downloaded = 0
                if (remoteRes.isSuccess) {
                    val localMap = localFarmers.associateBy { it.id }
                    val toSave = mutableListOf<FarmerEntity>()
                    remoteRes.getOrThrow().forEach { remote ->
                        val local = localMap[remote.id]
                        if (local == null || remote.updatedAtMillis > local.updatedAtMillis) {
                            toSave.add(remote)
                            downloaded++
                        }
                    }
                    if (toSave.isNotEmpty()) farmerDao.upsertFarmers(toSave)
                }
                val banksRes = firestoreRepo.fetchCustomBanks()
                if (banksRes.isSuccess) {
                    bankDao.upsertBanks(banksRes.getOrThrow())
                }
                val locsRes = firestoreRepo.fetchCustomLocations()
                if (locsRes.isSuccess) {
                    locationDao.upsertLocations(locsRes.getOrThrow())
                }
                val localPlots = plotDao.getAllPlotsOnce()
                localPlots.filter { it.syncStatus != "SYNCED" }.forEach { p ->
                    if (firestoreRepo.upsertFarmerPlot(p).isSuccess) {
                        plotDao.upsertPlot(p.copy(syncStatus = "SYNCED"))
                        uploaded++
                    }
                }
                val remotePlotsRes = firestoreRepo.fetchAllFarmerPlots()
                if (remotePlotsRes.isSuccess) {
                    val localPlotMap = localPlots.associateBy { it.id }
                    val plotsToSave = remotePlotsRes.getOrThrow().filter { rp ->
                        val lp = localPlotMap[rp.id]
                        lp == null || rp.updatedAtMillis > lp.updatedAtMillis
                    }
                    if (plotsToSave.isNotEmpty()) {
                        plotDao.upsertPlots(plotsToSave)
                        downloaded += plotsToSave.size
                    }
                }
                settingsStore.setLastSyncMillis(System.currentTimeMillis())
                logAudit("CLOUD_SYNC", "SYSTEM", "sync", "Synced: $uploaded uploaded, $downloaded downloaded", staffName, staffRole)
                Result.success(
                    SyncSummary(
                        uploadedCount = uploaded,
                        downloadedCount = downloaded,
                        message = "Cloud sync complete: $uploaded uploaded, $downloaded updated."
                    )
                )
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    suspend fun exportFullBackup(label: String, staffName: String, alsoUploadCloud: Boolean): Result<BackupRecordEntity> =
        withContext(Dispatchers.IO) {
            try {
                val farmers = farmerDao.getAllFarmersOnce()
                val root = JSONObject().apply {
                    put("version", 1)
                    put("organization", "KRUSHIDHAN PRODUCER COMPANY LIMITED")
                    put("createdAt", System.currentTimeMillis())
                    put("createdBy", staffName)
                    put("farmers", JSONArray().apply {
                        farmers.forEach { f ->
                            put(JSONObject().apply {
                                put("id", f.id)
                                put("farmerCode", f.farmerCode)
                                put("fullName", f.fullName)
                                put("fatherName", f.fatherName)
                                put("surname", f.surname)
                                put("mobile", f.mobile)
                                put("alternateMobile", f.alternateMobile)
                                put("whatsappNumber", f.whatsappNumber)
                                put("gender", f.gender)
                                put("dob", f.dob)
                                put("address", f.address)
                                put("village", f.village)
                                put("taluka", f.taluka)
                                put("district", f.district)
                                put("pinCode", f.pinCode)
                                put("registrationDate", f.registrationDate)
                                put("accountHolderName", f.accountHolderName)
                                put("bankAccountMasked", f.bankAccountMasked)
                                put("bankAccountEncrypted", f.bankAccountEncrypted)
                                put("ifscCode", f.ifscCode)
                                put("bankName", f.bankName)
                                put("branchName", f.branchName)
                                put("bankAddress", f.bankAddress)
                                put("accountType", f.accountType)
                                put("aadhaarMasked", f.aadhaarMasked)
                                put("aadhaarEncrypted", f.aadhaarEncrypted)
                                put("panMasked", f.panMasked)
                                put("panEncrypted", f.panEncrypted)
                                put("notes", f.notes)
                                put("customFieldsJson", f.customFieldsJson)
                                put("archived", f.archived)
                                put("active", f.active)
                                put("favorite", f.favorite)
                                put("createdAtMillis", f.createdAtMillis)
                                put("updatedAtMillis", f.updatedAtMillis)
                            })
                        }
                    })
                }
                val payload = root.toString()
                val checksum = CryptoManager.sha256(payload)
                val dir = File(context.filesDir, "backups").apply { mkdirs() }
                val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
                val file = File(dir, "Krushidhan_Backup_$stamp.json")
                file.writeText(payload, Charsets.UTF_8)

                val backupId = "bkp_${UUID.randomUUID().toString().replace("-", "").take(12)}"
                var cloudOk = false
                if (alsoUploadCloud && payload.length <= 850_000) {
                    cloudOk = firestoreRepo.uploadCloudBackup(
                        backupId = backupId,
                        label = label,
                        farmerCount = farmers.size,
                        payloadJson = payload,
                        checksum = checksum,
                        createdBy = staffName
                    ).isSuccess
                }

                val rec = BackupRecordEntity(
                    id = backupId,
                    label = label,
                    farmerCount = farmers.size,
                    filePath = file.absolutePath,
                    checksum = checksum,
                    createdBy = staffName,
                    isCloudSynced = cloudOk
                )
                govDao.insertBackup(rec)
                settingsStore.setLastBackupMillis(System.currentTimeMillis())
                Result.success(rec)
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    suspend fun restoreFromBackupJson(jsonText: String, staffName: String, staffRole: String): Result<Int> =
        withContext(Dispatchers.IO) {
            try {
                val root = JSONObject(jsonText)
                val arr = root.getJSONArray("farmers")
                val restored = mutableListOf<FarmerEntity>()
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    restored.add(
                        FarmerEntity(
                            id = o.getString("id"),
                            farmerCode = o.getString("farmerCode"),
                            fullName = o.getString("fullName"),
                            fatherName = o.optString("fatherName"),
                            surname = o.optString("surname"),
                            mobile = o.optString("mobile"),
                            alternateMobile = o.optString("alternateMobile"),
                            whatsappNumber = o.optString("whatsappNumber"),
                            gender = o.optString("gender"),
                            dob = o.optString("dob"),
                            address = o.optString("address"),
                            village = o.optString("village"),
                            taluka = o.optString("taluka"),
                            district = o.optString("district"),
                            pinCode = o.optString("pinCode"),
                            registrationDate = o.optString("registrationDate"),
                            accountHolderName = o.optString("accountHolderName"),
                            bankAccountMasked = o.optString("bankAccountMasked"),
                            bankAccountEncrypted = o.optString("bankAccountEncrypted"),
                            ifscCode = o.optString("ifscCode"),
                            bankName = o.optString("bankName"),
                            branchName = o.optString("branchName"),
                            bankAddress = o.optString("bankAddress"),
                            accountType = o.optString("accountType", "Saving"),
                            aadhaarMasked = o.optString("aadhaarMasked"),
                            aadhaarEncrypted = o.optString("aadhaarEncrypted"),
                            panMasked = o.optString("panMasked"),
                            panEncrypted = o.optString("panEncrypted"),
                            notes = o.optString("notes"),
                            customFieldsJson = o.optString("customFieldsJson"),
                            archived = o.optBoolean("archived", false),
                            active = o.optBoolean("active", true),
                            favorite = o.optBoolean("favorite", false),
                            syncStatus = "PENDING",
                            createdAtMillis = o.optLong("createdAtMillis", System.currentTimeMillis()),
                            updatedAtMillis = o.optLong("updatedAtMillis", System.currentTimeMillis())
                        )
                    )
                }
                farmerDao.upsertFarmers(restored)
                logAudit("RESTORE_BACKUP", "SYSTEM", "restore", "Restored ${restored.size} farmer records from backup", staffName, staffRole)
                Result.success(restored.size)
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    suspend fun fetchCloudBackups(): Result<List<FirestoreCloudBackup>> = withContext(Dispatchers.IO) {
        firestoreRepo.fetchCloudBackups()
    }
}
