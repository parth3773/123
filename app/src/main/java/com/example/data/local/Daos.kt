package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface FarmerDao {
    @Query("SELECT * FROM farmers WHERE archived = 0 ORDER BY updatedAtMillis DESC")
    fun observeActiveFarmers(): Flow<List<FarmerEntity>>

    @Query("SELECT * FROM farmers WHERE archived = 1 ORDER BY updatedAtMillis DESC")
    fun observeArchivedFarmers(): Flow<List<FarmerEntity>>

    @Query("SELECT * FROM farmers ORDER BY updatedAtMillis DESC")
    suspend fun getAllFarmersOnce(): List<FarmerEntity>

    @Query("SELECT * FROM farmers WHERE id = :id LIMIT 1")
    fun observeFarmerById(id: String): Flow<FarmerEntity?>

    @Query("SELECT * FROM farmers WHERE id = :id LIMIT 1")
    suspend fun getFarmerById(id: String): FarmerEntity?

    @Query("SELECT * FROM farmers WHERE mobile = :mobile AND id != :excludeId LIMIT 1")
    suspend fun findDuplicateByMobile(mobile: String, excludeId: String = ""): FarmerEntity?

    @Query("SELECT * FROM farmers WHERE farmerCode = :code AND id != :excludeId LIMIT 1")
    suspend fun findDuplicateByCode(code: String, excludeId: String = ""): FarmerEntity?

    @Query("SELECT COUNT(*) FROM farmers WHERE archived = 0")
    suspend fun countActiveFarmers(): Int

    @Query("SELECT COUNT(*) FROM farmers")
    suspend fun countAllFarmers(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertFarmer(farmer: FarmerEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertFarmers(farmers: List<FarmerEntity>)

    @Query("DELETE FROM farmers WHERE id = :id")
    suspend fun hardDeleteFarmer(id: String)

    @Query("DELETE FROM farmers")
    suspend fun clearAllFarmers()
}

@Dao
interface BankBranchDao {
    @Query("SELECT * FROM bank_branches ORDER BY bankName ASC, branchName ASC")
    fun observeAllBanks(): Flow<List<BankBranchEntity>>

    @Query("SELECT * FROM bank_branches WHERE ifsc = :ifsc LIMIT 1")
    suspend fun findByIfsc(ifsc: String): BankBranchEntity?

    @Query("SELECT * FROM bank_branches WHERE ifsc LIKE '%' || :q || '%' OR bankName LIKE '%' || :q || '%' OR branchName LIKE '%' || :q || '%' OR district LIKE '%' || :q || '%' LIMIT 50")
    suspend fun searchBanks(q: String): List<BankBranchEntity>

    @Query("SELECT COUNT(*) FROM bank_branches")
    suspend fun countBanks(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertBank(bank: BankBranchEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertBanks(banks: List<BankBranchEntity>)

    @Query("DELETE FROM bank_branches WHERE ifsc = :ifsc")
    suspend fun deleteBank(ifsc: String)
}

@Dao
interface LocationDao {
    @Query("SELECT * FROM gujarat_locations ORDER BY district ASC, taluka ASC, village ASC")
    fun observeAllLocations(): Flow<List<LocationEntity>>

    @Query("SELECT DISTINCT district FROM gujarat_locations ORDER BY district ASC")
    fun observeDistricts(): Flow<List<String>>

    @Query("SELECT DISTINCT taluka FROM gujarat_locations WHERE district = :district ORDER BY taluka ASC")
    suspend fun getTalukasByDistrict(district: String): List<String>

    @Query("SELECT * FROM gujarat_locations WHERE district = :district AND taluka = :taluka ORDER BY village ASC")
    suspend fun getVillagesByTaluka(district: String, taluka: String): List<LocationEntity>

    @Query("SELECT * FROM gujarat_locations WHERE district = :district AND taluka = :taluka AND village = :village LIMIT 1")
    suspend fun findExact(district: String, taluka: String, village: String): LocationEntity?

    @Query("SELECT COUNT(*) FROM gujarat_locations")
    suspend fun countLocations(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertLocation(location: LocationEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertLocations(locations: List<LocationEntity>)
}

@Dao
interface GovernanceDao {
    @Query("SELECT * FROM staff_members ORDER BY staffName ASC")
    fun observeStaff(): Flow<List<StaffEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertStaff(staff: StaffEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertStaffList(staff: List<StaffEntity>)

    @Query("SELECT COUNT(*) FROM staff_members")
    suspend fun countStaff(): Int

    @Query("SELECT * FROM audit_logs ORDER BY timestampMillis DESC LIMIT 500")
    fun observeAuditLogs(): Flow<List<AuditLogEntity>>

    @Query("SELECT * FROM audit_logs WHERE entityId = :entityId ORDER BY timestampMillis DESC")
    fun observeLogsForEntity(entityId: String): Flow<List<AuditLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAuditLog(log: AuditLogEntity)

    @Query("SELECT * FROM whatsapp_logs ORDER BY timestampMillis DESC")
    fun observeWhatsappLogs(): Flow<List<WhatsappLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWhatsappLog(log: WhatsappLogEntity)

    @Query("SELECT * FROM reminders ORDER BY completed ASC, dueAtMillis ASC")
    fun observeReminders(): Flow<List<ReminderEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertReminder(reminder: ReminderEntity)

    @Query("DELETE FROM reminders WHERE id = :id")
    suspend fun deleteReminder(id: String)

    @Query("SELECT * FROM backup_records ORDER BY timestampMillis DESC")
    fun observeBackups(): Flow<List<BackupRecordEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBackup(backup: BackupRecordEntity)

    @Query("SELECT * FROM search_history ORDER BY timestampMillis DESC LIMIT 12")
    fun observeSearchHistory(): Flow<List<SearchHistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSearchHistory(entry: SearchHistoryEntity)

    @Query("DELETE FROM search_history")
    suspend fun clearSearchHistory()

    @Query("SELECT * FROM recently_viewed ORDER BY viewedAtMillis DESC LIMIT 15")
    fun observeRecentlyViewed(): Flow<List<RecentlyViewedEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRecentlyViewed(entry: RecentlyViewedEntity)
}

@Dao
interface FarmerPlotDao {
    @Query("SELECT * FROM farmer_plots WHERE farmerId = :farmerId ORDER BY updatedAtMillis DESC")
    fun observePlotsForFarmer(farmerId: String): Flow<List<FarmerPlotEntity>>

    @Query("SELECT * FROM farmer_plots ORDER BY updatedAtMillis DESC")
    fun observeAllPlots(): Flow<List<FarmerPlotEntity>>

    @Query("SELECT * FROM farmer_plots ORDER BY updatedAtMillis DESC")
    suspend fun getAllPlotsOnce(): List<FarmerPlotEntity>

    @Query("SELECT * FROM farmer_plots WHERE farmerId = :farmerId ORDER BY updatedAtMillis DESC")
    suspend fun getPlotsForFarmerOnce(farmerId: String): List<FarmerPlotEntity>

    @Query("SELECT * FROM farmer_plots WHERE id = :id LIMIT 1")
    suspend fun getPlotById(id: String): FarmerPlotEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPlot(plot: FarmerPlotEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPlots(plots: List<FarmerPlotEntity>)

    @Query("DELETE FROM farmer_plots WHERE id = :id")
    suspend fun deletePlotById(id: String)
}
