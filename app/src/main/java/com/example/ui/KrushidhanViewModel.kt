package com.example.ui

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.util.Log
import androidx.core.content.FileProvider
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.i18n.AppLanguage
import com.example.core.i18n.AppStrings
import com.example.core.i18n.UiStrings
import com.example.core.security.RbacManager
import com.example.core.security.RolePermissions
import com.example.core.security.StaffRole
import com.example.data.ImportPreviewResult
import com.example.data.KrushidhanRepository
import com.example.data.ai.BotChatMessage
import com.example.data.ai.BotRole
import com.example.data.ai.DocumentOcrService
import com.example.data.ai.FarmingHelpBotService
import com.example.data.ai.GroundingSource
import com.example.data.ai.OcrDocType
import com.example.data.ai.OcrExtractionResult
import com.example.data.export.ExportColumn
import com.example.data.export.PdfReportEngine
import com.example.data.export.TabularDataset
import com.example.data.export.XlsxEngine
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
import com.example.data.preferences.AppSettingsState
import com.example.data.preferences.CustomFieldDef
import com.example.data.preferences.FarmerFieldKey
import com.example.data.preferences.FieldRequirement
import com.example.data.remote.FirestoreCloudBackup
import com.example.data.whatsapp.BulkDispatchResult
import com.example.data.whatsapp.WhatsappService
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout
import java.io.File
import java.util.Calendar
import java.util.UUID

data class DashboardStats(
    val totalFarmers: Int = 0,
    val activeFarmers: Int = 0,
    val newThisMonth: Int = 0,
    val totalVillages: Int = 0,
    val totalTalukas: Int = 0,
    val totalDistricts: Int = 0,
    val bankCompleted: Int = 0,
    val aadhaarCompleted: Int = 0,
    val panCompleted: Int = 0,
    val incompleteProfiles: Int = 0,
    val topDistricts: List<Pair<String, Int>> = emptyList()
)

sealed interface OcrUiState {
    data object Idle : OcrUiState
    data object Scanning : OcrUiState
    data class Success(val result: OcrExtractionResult) : OcrUiState
    data class Error(val message: String) : OcrUiState
}

class KrushidhanViewModel(
    private val repo: KrushidhanRepository,
    private val ocrService: DocumentOcrService,
    val currentUserId: String
) : ViewModel() {

    val settings: StateFlow<AppSettingsState> = repo.settingsStore.settingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AppSettingsState())

    val activeFarmers: StateFlow<List<FarmerEntity>> = repo.activeFarmers
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val archivedFarmers: StateFlow<List<FarmerEntity>> = repo.archivedFarmers
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allBanks: StateFlow<List<BankBranchEntity>> = repo.allBanks
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allLocations: StateFlow<List<LocationEntity>> = repo.allLocations
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val staffList: StateFlow<List<StaffEntity>> = repo.staffList
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val auditLogs: StateFlow<List<AuditLogEntity>> = repo.auditLogs
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val whatsappLogs: StateFlow<List<WhatsappLogEntity>> = repo.whatsappLogs
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val reminders: StateFlow<List<ReminderEntity>> = repo.reminders
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val backups: StateFlow<List<BackupRecordEntity>> = repo.backups
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val searchHistory: StateFlow<List<SearchHistoryEntity>> = repo.searchHistory
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val recentlyViewed: StateFlow<List<RecentlyViewedEntity>> = repo.recentlyViewed
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allPlots: StateFlow<List<FarmerPlotEntity>> = repo.allPlots
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val activeStaff: StateFlow<StaffEntity> = combine(staffList, settings) { staff, cfg ->
        staff.firstOrNull { it.id == cfg.activeStaffId }
            ?: staff.firstOrNull()
            ?: StaffEntity("staff_super_admin", "Super Admin (Director)", "SUPER_ADMIN")
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        StaffEntity("staff_super_admin", "Super Admin (Director)", "SUPER_ADMIN")
    )

    val permissions: StateFlow<RolePermissions> = combine(activeStaff) { arr ->
        RbacManager.permissionsFor(StaffRole.fromString(arr[0].role))
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        RbacManager.permissionsFor(StaffRole.SUPER_ADMIN)
    )

    val uiStrings: StateFlow<UiStrings> = combine(settings) { arr ->
        AppStrings.forLanguage(arr[0].language)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AppStrings.forLanguage(AppLanguage.ENGLISH))

    val dashboardStats: StateFlow<DashboardStats> = combine(activeFarmers) { arr ->
        computeDashboardStats(arr[0])
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), DashboardStats())

    private val _ocrState = MutableStateFlow<OcrUiState>(OcrUiState.Idle)
    val ocrState: StateFlow<OcrUiState> = _ocrState.asStateFlow()

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    private val _isSyncing = MutableStateFlow(false)
    val isSyncing: StateFlow<Boolean> = _isSyncing.asStateFlow()

    private val _cloudBackups = MutableStateFlow<List<FirestoreCloudBackup>>(emptyList())
    val cloudBackups: StateFlow<List<FirestoreCloudBackup>> = _cloudBackups.asStateFlow()

    private val _selectedFarmerIdsForAction = MutableStateFlow<Set<String>>(emptySet())
    val selectedFarmerIdsForAction: StateFlow<Set<String>> = _selectedFarmerIdsForAction.asStateFlow()

    private val _lastExportedExcelFile = MutableStateFlow<File?>(null)
    val lastExportedExcelFile: StateFlow<File?> = _lastExportedExcelFile.asStateFlow()

    private val botService = FarmingHelpBotService()

    private val _activeBotRole = MutableStateFlow(BotRole.FARMING_CROP_DOCTOR)
    val activeBotRole: StateFlow<BotRole> = _activeBotRole.asStateFlow()

    private val _farmingMessages = MutableStateFlow(
        listOf(BotChatMessage(isUser = false, text = BotRole.FARMING_CROP_DOCTOR.welcomeMessage))
    )
    val farmingMessages: StateFlow<List<BotChatMessage>> = _farmingMessages.asStateFlow()

    private val _appHelpMessages = MutableStateFlow(
        listOf(BotChatMessage(isUser = false, text = BotRole.APP_HELP_ASSISTANT.welcomeMessage))
    )
    val appHelpMessages: StateFlow<List<BotChatMessage>> = _appHelpMessages.asStateFlow()

    private val _isBotStreaming = MutableStateFlow(false)
    val isBotStreaming: StateFlow<Boolean> = _isBotStreaming.asStateFlow()

    private val _streamingBotMessageId = MutableStateFlow<String?>(null)
    val streamingBotMessageId: StateFlow<String?> = _streamingBotMessageId.asStateFlow()

    private val _stagedBotPrefillPrompt = MutableStateFlow<String?>(null)
    val stagedBotPrefillPrompt: StateFlow<String?> = _stagedBotPrefillPrompt.asStateFlow()

    init {
        viewModelScope.launch {
            repo.ensureSeededAndWorkspaceReady()
        }
    }

    fun clearBanner() {
        _statusBanner.value = null
    }

    fun showMessage(msg: String) {
        _statusBanner.value = msg
    }

    fun setLanguage(lang: AppLanguage) {
        viewModelScope.launch { repo.settingsStore.setLanguage(lang) }
    }

    fun setDarkTheme(enabled: Boolean) {
        viewModelScope.launch { repo.settingsStore.setDarkTheme(enabled) }
    }

    fun setActiveStaff(staffId: String) {
        viewModelScope.launch { repo.settingsStore.setActiveStaffId(staffId) }
    }

    fun updateFieldRequirement(key: FarmerFieldKey, req: FieldRequirement) {
        viewModelScope.launch { repo.settingsStore.updateFieldRequirement(key, req) }
    }

    fun saveCustomFields(fields: List<CustomFieldDef>) {
        viewModelScope.launch { repo.settingsStore.saveCustomFields(fields) }
    }

    fun saveWhatsappCredentials(phoneId: String, token: String, template: String) {
        viewModelScope.launch {
            repo.settingsStore.saveWhatsappCredentials(phoneId, token, template)
            _statusBanner.value = "WhatsApp Business API configuration saved securely."
        }
    }

    fun setAutoBackupHours(hours: Int) {
        viewModelScope.launch { repo.settingsStore.setAutoBackupIntervalHours(hours) }
    }

    fun observeFarmer(id: String) = repo.observeFarmer(id)
    fun observeFarmerLogs(id: String) = repo.observeFarmerLogs(id)
    fun observeFarmerPlots(farmerId: String) = repo.observeFarmerPlots(farmerId)

    suspend fun getPlotById(id: String): FarmerPlotEntity? = repo.getPlotById(id)

    fun saveFarmerPlot(
        plot: FarmerPlotEntity,
        isEdit: Boolean,
        onComplete: (Result<FarmerPlotEntity>) -> Unit
    ) {
        viewModelScope.launch {
            val actor = activeStaff.value
            val res = repo.saveFarmerPlot(
                plot = plot,
                isEdit = isEdit,
                staffName = actor.staffName,
                staffRole = actor.role
            )
            if (res.isSuccess) {
                _statusBanner.value = "Land plot '${plot.plotName}' (${plot.cropName}) saved."
            }
            onComplete(res)
        }
    }

    fun deleteFarmerPlot(plot: FarmerPlotEntity) {
        viewModelScope.launch {
            val actor = activeStaff.value
            val res = repo.deleteFarmerPlot(plot, actor.staffName, actor.role)
            _statusBanner.value = if (res.isSuccess) {
                "Plot '${plot.plotName}' deleted."
            } else {
                res.exceptionOrNull()?.localizedMessage ?: "Failed to delete plot."
            }
        }
    }

    fun markFarmerViewed(id: String) {
        viewModelScope.launch { repo.markRecentlyViewed(id) }
    }

    fun recordSearch(query: String) {
        viewModelScope.launch { repo.recordSearchQuery(query) }
    }

    fun clearSearchHistory() {
        viewModelScope.launch { repo.clearSearchHistory() }
    }

    fun setSelectedFarmersForBulk(ids: Set<String>) {
        _selectedFarmerIdsForAction.value = ids
    }

    suspend fun nextFarmerCode(): String = repo.generateNextFarmerCode()

    suspend fun checkDuplicates(mobile: String, code: String, excludeId: String = ""): String? =
        repo.checkDuplicates(mobile, code, excludeId)

    suspend fun encryptUploadedDoc(uri: Uri, prefix: String): Result<String> =
        repo.saveEncryptedDocumentFromUri(uri, prefix)

    suspend fun lookupIfsc(ifsc: String): Result<BankBranchEntity> =
        repo.lookupIfsc(ifsc)

    fun saveFarmer(
        farmer: FarmerEntity,
        plainBankAccount: String,
        plainAadhaar: String,
        plainPan: String,
        isEdit: Boolean,
        onComplete: (Result<FarmerEntity>) -> Unit
    ) {
        viewModelScope.launch {
            val actor = activeStaff.value
            val res = repo.saveFarmer(
                farmer = farmer,
                plainBankAccount = plainBankAccount,
                plainAadhaar = plainAadhaar,
                plainPan = plainPan,
                isEdit = isEdit,
                staffName = actor.staffName,
                staffRole = actor.role
            )
            onComplete(res)
        }
    }

    fun toggleFavorite(farmer: FarmerEntity) {
        viewModelScope.launch { repo.toggleFavorite(farmer) }
    }

    fun archiveFarmer(farmer: FarmerEntity, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            val actor = activeStaff.value
            val res = repo.archiveFarmer(farmer, actor.staffName, actor.role)
            _statusBanner.value = if (res.isSuccess) {
                onDone()
                "Farmer ${farmer.fullName} moved to Archive."
            } else {
                res.exceptionOrNull()?.localizedMessage ?: "Archive failed"
            }
        }
    }

    fun restoreFarmer(farmer: FarmerEntity) {
        viewModelScope.launch {
            val actor = activeStaff.value
            val res = repo.restoreFarmer(farmer, actor.staffName, actor.role)
            _statusBanner.value = if (res.isSuccess) {
                "Farmer ${farmer.fullName} restored to active database."
            } else {
                res.exceptionOrNull()?.localizedMessage ?: "Restore failed"
            }
        }
    }

    fun purgeArchivedFarmer(farmer: FarmerEntity) {
        viewModelScope.launch {
            val actor = activeStaff.value
            val res = repo.permanentlyDeleteArchivedFarmer(farmer, actor.staffName, actor.role)
            _statusBanner.value = if (res.isSuccess) {
                "Archived record ${farmer.farmerCode} permanently purged."
            } else {
                res.exceptionOrNull()?.localizedMessage ?: "Purge failed"
            }
        }
    }

    fun scanDocumentWithAi(context: Context, uri: Uri, docType: OcrDocType) {
        viewModelScope.launch {
            _ocrState.value = OcrUiState.Scanning
            val res = ocrService.scanDocument(context, uri, docType)
            _ocrState.value = res.fold(
                onSuccess = { OcrUiState.Success(it) },
                onFailure = { OcrUiState.Error(it.localizedMessage ?: "AI OCR failed.") }
            )
        }
    }

    fun resetOcrState() {
        _ocrState.value = OcrUiState.Idle
    }

    fun saveBankBranch(bank: BankBranchEntity, onDone: (Result<Unit>) -> Unit = {}) {
        viewModelScope.launch {
            val actor = activeStaff.value
            val res = repo.saveBankBranch(bank, actor.staffName, actor.role)
            if (res.isSuccess) _statusBanner.value = "Bank branch ${bank.ifsc} saved."
            onDone(res)
        }
    }

    fun saveLocation(loc: LocationEntity, onDone: (Result<Unit>) -> Unit = {}) {
        viewModelScope.launch {
            val actor = activeStaff.value
            val res = repo.saveLocation(loc, actor.staffName, actor.role)
            if (res.isSuccess) _statusBanner.value = "Location ${loc.village}, ${loc.taluka} saved."
            onDone(res)
        }
    }

    fun importBanksFromUri(context: Context, uri: Uri) {
        viewModelScope.launch {
            val parsed = XlsxEngine.parseSpreadsheetUri(context, uri)
            if (parsed.isFailure) {
                _statusBanner.value = "Failed to read file: ${parsed.exceptionOrNull()?.localizedMessage}"
                return@launch
            }
            val actor = activeStaff.value
            val res = repo.importBankDataset(parsed.getOrThrow(), actor.staffName, actor.role)
            _statusBanner.value = res.fold(
                onSuccess = { "Imported $it verified IFSC bank branches." },
                onFailure = { "Bank import failed: ${it.localizedMessage}" }
            )
        }
    }

    fun importLocationsFromUri(context: Context, uri: Uri) {
        viewModelScope.launch {
            val parsed = XlsxEngine.parseSpreadsheetUri(context, uri)
            if (parsed.isFailure) {
                _statusBanner.value = "Failed to read file: ${parsed.exceptionOrNull()?.localizedMessage}"
                return@launch
            }
            val actor = activeStaff.value
            val res = repo.importLocationsDataset(parsed.getOrThrow(), actor.staffName, actor.role)
            _statusBanner.value = res.fold(
                onSuccess = { "Imported $it Gujarat village/taluka entries." },
                onFailure = { "Location import failed: ${it.localizedMessage}" }
            )
        }
    }

    suspend fun parseSpreadsheet(context: Context, uri: Uri): Result<TabularDataset> =
        XlsxEngine.parseSpreadsheetUri(context, uri)

    suspend fun previewBulkImport(dataset: TabularDataset, mapping: Map<String, Int>): ImportPreviewResult =
        repo.previewBulkFarmerImport(dataset, mapping)

    fun commitBulkImport(farmers: List<FarmerEntity>, onDone: (Int) -> Unit) {
        viewModelScope.launch {
            val actor = activeStaff.value
            val count = repo.commitBulkFarmerImport(farmers, actor.staffName, actor.role)
            _statusBanner.value = "Successfully imported $count farmers."
            onDone(count)
        }
    }

    fun exportFarmersExcel(
        context: Context,
        farmers: List<FarmerEntity>,
        columns: List<ExportColumn>,
        includeSensitive: Boolean,
        prefix: String,
        downloadToDevice: Boolean = true,
        onNeedsSafSave: ((File) -> Unit)? = null
    ) {
        viewModelScope.launch {
            try {
                val plotsMap = allPlots.value.groupBy { it.farmerId }
                val file = XlsxEngine.exportFarmersToXlsx(
                    context = context,
                    farmers = farmers,
                    columns = columns,
                    includeUnmaskedSensitive = includeSensitive,
                    fileNamePrefix = prefix,
                    plotsByFarmerId = plotsMap
                )
                _lastExportedExcelFile.value = file
                val actor = activeStaff.value
                repo.logAudit(
                    "EXPORT_EXCEL",
                    "FARMER",
                    prefix,
                    "Exported ${farmers.size} farmers (${columns.size} cols) to ${file.name}",
                    actor.staffName,
                    actor.role
                )
                if (downloadToDevice) {
                    val savedUri = XlsxEngine.saveFileToDownloads(context, file, XlsxEngine.XLSX_MIME_TYPE)
                    if (savedUri != null) {
                        _statusBanner.value = "Downloaded ${farmers.size} farmers to Downloads/Krushidhan/${file.name}"
                    } else if (onNeedsSafSave != null) {
                        onNeedsSafSave(file)
                    } else {
                        shareFile(context, file, XlsxEngine.XLSX_MIME_TYPE)
                        _statusBanner.value = "Exported ${farmers.size} farmers to ${file.name}"
                    }
                } else {
                    shareFile(context, file, XlsxEngine.XLSX_MIME_TYPE)
                    _statusBanner.value = "Ready to share ${file.name}"
                }
            } catch (e: Exception) {
                _statusBanner.value = "Excel export failed: ${e.localizedMessage}"
            }
        }
    }

    fun prepareExcelForSafSave(
        context: Context,
        farmers: List<FarmerEntity>,
        columns: List<ExportColumn>,
        includeSensitive: Boolean,
        prefix: String,
        onFileReady: (File) -> Unit
    ) {
        viewModelScope.launch {
            try {
                val plotsMap = allPlots.value.groupBy { it.farmerId }
                val file = XlsxEngine.exportFarmersToXlsx(
                    context = context,
                    farmers = farmers,
                    columns = columns,
                    includeUnmaskedSensitive = includeSensitive,
                    fileNamePrefix = prefix,
                    plotsByFarmerId = plotsMap
                )
                _lastExportedExcelFile.value = file
                val actor = activeStaff.value
                repo.logAudit("EXPORT_EXCEL", "FARMER", prefix, "Prepared ${farmers.size} farmers for Save As (${file.name})", actor.staffName, actor.role)
                onFileReady(file)
            } catch (e: Exception) {
                _statusBanner.value = "Excel export failed: ${e.localizedMessage}"
            }
        }
    }

    fun saveExportedFileToSafUri(context: Context, sourceFile: File, targetUri: Uri) {
        viewModelScope.launch {
            val ok = XlsxEngine.copyFileToUri(context, sourceFile, targetUri)
            _statusBanner.value = if (ok) {
                "Excel saved: ${sourceFile.name}"
            } else {
                "Unable to save Excel to selected folder."
            }
        }
    }

    fun openExcelFile(context: Context, file: File) {
        try {
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, XlsxEngine.XLSX_MIME_TYPE)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(intent, "Open ${file.name}"))
        } catch (_: Exception) {
            shareFile(context, file, XlsxEngine.XLSX_MIME_TYPE)
        }
    }

    fun exportReportExcel(
        context: Context,
        title: String,
        headers: List<String>,
        rows: List<List<String>>
    ) {
        viewModelScope.launch {
            try {
                val safeTitle = title.replace(Regex("[^a-zA-Z0-9_-]"), "_")
                val file = XlsxEngine.exportTableToXlsx(context, title.take(31), headers, rows, safeTitle, "Total Rows: ${rows.size}")
                val savedUri = XlsxEngine.saveFileToDownloads(context, file, XlsxEngine.XLSX_MIME_TYPE)
                if (savedUri != null) {
                    _statusBanner.value = "Report downloaded to Downloads/Krushidhan/${file.name}"
                } else {
                    shareFile(context, file, XlsxEngine.XLSX_MIME_TYPE)
                    _statusBanner.value = "Report exported to ${file.name}"
                }
            } catch (e: Exception) {
                _statusBanner.value = "Report export failed: ${e.localizedMessage}"
            }
        }
    }

    fun exportReportPdf(
        context: Context,
        title: String,
        subtitle: String,
        headers: List<String>,
        rows: List<List<String>>,
        printDirectly: Boolean = false
    ) {
        viewModelScope.launch {
            try {
                val safeTitle = title.replace(Regex("[^a-zA-Z0-9_-]"), "_")
                val file = PdfReportEngine.generateTableReportPdf(context, title, subtitle, headers, rows, safeTitle)
                if (printDirectly) {
                    PdfReportEngine.printPdfFile(context, file, title)
                } else {
                    shareFile(context, file, "application/pdf")
                }
                _statusBanner.value = "PDF ready: ${file.name}"
            } catch (e: Exception) {
                _statusBanner.value = "PDF export failed: ${e.localizedMessage}"
            }
        }
    }

    fun generateAndPrintFarmerIdCard(
        context: Context,
        farmer: FarmerEntity,
        includeSensitive: Boolean,
        printDirectly: Boolean
    ) {
        viewModelScope.launch {
            try {
                val plots = repo.getPlotsForFarmerOnce(farmer.id)
                val file = PdfReportEngine.generateFarmerIdCardAndProfilePdf(
                    context = context,
                    farmer = farmer,
                    includeSensitiveUnmasked = includeSensitive,
                    plots = plots
                )
                if (printDirectly) {
                    PdfReportEngine.printPdfFile(context, file, "Krushidhan ID - ${farmer.farmerCode}")
                } else {
                    shareFile(context, file, "application/pdf")
                }
            } catch (e: Exception) {
                _statusBanner.value = "ID Card generation failed: ${e.localizedMessage}"
            }
        }
    }

    fun sendBulkWhatsappApi(
        recipients: List<FarmerEntity>,
        messageTemplate: String,
        filterSummary: String,
        onResult: (BulkDispatchResult) -> Unit
    ) {
        viewModelScope.launch {
            val cfg = settings.value
            val result = WhatsappService.sendViaOfficialCloudApi(
                phoneNumberId = cfg.whatsappPhoneNumberId,
                accessToken = cfg.whatsappAccessToken,
                templateName = cfg.whatsappTemplateName,
                recipients = recipients,
                customMessageTemplate = messageTemplate
            )
            val actor = activeStaff.value
            repo.recordWhatsappCampaign(
                WhatsappLogEntity(
                    id = "wa_${UUID.randomUUID().toString().replace("-", "").take(12)}",
                    recipientCount = result.totalAttempted,
                    deliveredCount = result.deliveredCount,
                    failedCount = result.failedCount,
                    channel = "WhatsApp Business Cloud API",
                    messagePreview = messageTemplate.take(1000),
                    filterSummary = filterSummary,
                    status = if (result.failedCount == 0) "DELIVERED" else if (result.deliveredCount > 0) "PARTIAL" else "FAILED",
                    failedDetails = result.failedDetails.joinToString("\n").take(1900),
                    staffName = actor.staffName
                )
            )
            onResult(result)
        }
    }

    fun logDirectWhatsappLaunch(recipientsCount: Int, preview: String, filterSummary: String) {
        viewModelScope.launch {
            val actor = activeStaff.value
            repo.recordWhatsappCampaign(
                WhatsappLogEntity(
                    id = "wa_${UUID.randomUUID().toString().replace("-", "").take(12)}",
                    recipientCount = recipientsCount,
                    deliveredCount = recipientsCount,
                    failedCount = 0,
                    channel = "Direct WhatsApp App",
                    messagePreview = preview.take(1000),
                    filterSummary = filterSummary,
                    status = "LAUNCHED",
                    staffName = actor.staffName
                )
            )
        }
    }

    fun saveStaffMember(staff: StaffEntity) {
        viewModelScope.launch {
            val actor = activeStaff.value
            repo.saveStaffMember(staff, actor.staffName, actor.role)
            _statusBanner.value = "Staff member ${staff.staffName} saved."
        }
    }

    fun saveReminder(reminder: ReminderEntity) {
        viewModelScope.launch {
            repo.saveReminder(reminder)
            _statusBanner.value = "Reminder saved."
        }
    }

    fun toggleReminderDone(reminder: ReminderEntity) {
        viewModelScope.launch {
            repo.saveReminder(reminder.copy(completed = !reminder.completed, updatedAtMillis = System.currentTimeMillis()))
        }
    }

    fun deleteReminder(id: String) {
        viewModelScope.launch { repo.deleteReminder(id) }
    }

    fun syncCloudNow() {
        viewModelScope.launch {
            _isSyncing.value = true
            val actor = activeStaff.value
            val res = repo.syncWithCloud(actor.staffName, actor.role)
            _isSyncing.value = false
            _statusBanner.value = res.fold(
                onSuccess = { it.message },
                onFailure = { "Sync warning: ${it.localizedMessage}" }
            )
        }
    }

    fun createBackup(context: Context, label: String, uploadToCloud: Boolean, shareAfter: Boolean = false) {
        viewModelScope.launch {
            val actor = activeStaff.value
            val res = repo.exportFullBackup(label, actor.staffName, uploadToCloud)
            res.fold(
                onSuccess = { rec ->
                    _statusBanner.value = "Backup '${rec.label}' saved (${rec.farmerCount} farmers)."
                    if (shareAfter) {
                        shareFile(context, File(rec.filePath), "application/json")
                    }
                    refreshCloudBackups()
                },
                onFailure = {
                    _statusBanner.value = "Backup failed: ${it.localizedMessage}"
                }
            )
        }
    }

    fun refreshCloudBackups() {
        viewModelScope.launch {
            val res = repo.fetchCloudBackups()
            if (res.isSuccess) _cloudBackups.value = res.getOrThrow()
        }
    }

    fun restoreBackupFromUri(context: Context, uri: Uri) {
        viewModelScope.launch {
            try {
                val jsonText = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                    ?: return@launch
                val actor = activeStaff.value
                val res = repo.restoreFromBackupJson(jsonText, actor.staffName, actor.role)
                _statusBanner.value = res.fold(
                    onSuccess = { "Restored $it farmers from backup." },
                    onFailure = { "Restore failed: ${it.localizedMessage}" }
                )
            } catch (e: Exception) {
                _statusBanner.value = "Restore error: ${e.localizedMessage}"
            }
        }
    }

    fun restoreFromCloudBackup(backup: FirestoreCloudBackup) {
        viewModelScope.launch {
            val actor = activeStaff.value
            val res = repo.restoreFromBackupJson(backup.payloadJson, actor.staffName, actor.role)
            _statusBanner.value = res.fold(
                onSuccess = { "Restored $it farmers from cloud backup '${backup.label}'." },
                onFailure = { "Cloud restore failed: ${it.localizedMessage}" }
            )
        }
    }

    fun restoreFromLocalBackupFile(record: BackupRecordEntity) {
        viewModelScope.launch {
            val file = File(record.filePath)
            if (!file.exists()) {
                _statusBanner.value = "Backup file not found on device."
                return@launch
            }
            val actor = activeStaff.value
            val res = repo.restoreFromBackupJson(file.readText(Charsets.UTF_8), actor.staffName, actor.role)
            _statusBanner.value = res.fold(
                onSuccess = { "Restored $it farmers from ${record.label}." },
                onFailure = { "Restore failed: ${it.localizedMessage}" }
            )
        }
    }

    fun shareFile(context: Context, file: File, mimeType: String) {
        try {
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = mimeType
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(intent, "Share ${file.name}"))
        } catch (e: Exception) {
            _statusBanner.value = "Saved at: ${file.name}"
        }
    }

    fun switchBotRole(role: BotRole) {
        _activeBotRole.value = role
    }

    fun stageCropBotPrompt(farmer: FarmerEntity, plot: FarmerPlotEntity) {
        _activeBotRole.value = BotRole.FARMING_CROP_DOCTOR
        val areaDesc = if (plot.areaValue > 0.0) "${plot.areaValue} ${plot.areaUnit}" else "ખેતર"
        val placeDesc = listOf(farmer.village, farmer.taluka, farmer.district)
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .joinToString(", ")
        _stagedBotPrefillPrompt.value =
            "ખેડૂત ${farmer.fullName} (${placeDesc.ifBlank { "ગુજરાત" }}) ના ખેતર '${plot.plotName}' ($areaDesc, ${plot.season}, સિંચાઈ: ${plot.irrigationType}) માં '${plot.cropName}' પાક વાવેલ છે. આ પાકની સંભાળ, ખાતર, પાણી અને મુખ્ય રોગ-જીવાત નિયંત્રણ માટે ગુજરાતીમાં સલાહ આપો."
    }

    fun consumeStagedBotPrompt(): String? {
        val current = _stagedBotPrefillPrompt.value
        _stagedBotPrefillPrompt.value = null
        return current
    }

    fun clearBotConversation(role: BotRole) {
        botService.resetSession(role)
        val initial = listOf(BotChatMessage(isUser = false, text = role.welcomeMessage))
        when (role) {
            BotRole.FARMING_CROP_DOCTOR -> _farmingMessages.value = initial
            BotRole.APP_HELP_ASSISTANT -> _appHelpMessages.value = initial
        }
    }

    fun sendBotMessage(context: Context, promptText: String, imageUri: Uri? = null) {
        if (_isBotStreaming.value) return
        val role = _activeBotRole.value
        val trimmed = promptText.trim()
        if (trimmed.isBlank() && imageUri == null) return

        viewModelScope.launch {
            _isBotStreaming.value = true
            val decodedBitmap: Bitmap? = if (imageUri != null) {
                botService.decodeUriToScaledBitmap(context, imageUri)
            } else null

            if (imageUri != null && decodedBitmap == null) {
                _isBotStreaming.value = false
                _statusBanner.value = "Unable to read selected crop image. Please pick another photo."
                return@launch
            }

            val displayUserText = if (trimmed.isNotBlank()) trimmed else "ફસલ / પાકનો ફોટો તપાસો (Analyze crop photo)"
            val userMsg = BotChatMessage(
                isUser = true,
                text = displayUserText,
                imageBitmap = decodedBitmap
            )
            val assistantMsgId = "bot_${UUID.randomUUID().toString().replace("-", "").take(10)}"
            val placeholderBotMsg = BotChatMessage(
                id = assistantMsgId,
                isUser = false,
                text = ""
            )

            appendMessages(role, listOf(userMsg, placeholderBotMsg))
            _streamingBotMessageId.value = assistantMsgId

            val accumulated = StringBuilder()
            val collectedQueries = linkedSetOf<String>()
            val collectedSources = linkedMapOf<String, GroundingSource>()
            try {
                withTimeout(60_000L) {
                    botService.sendMessageStream(role, trimmed, decodedBitmap).collect { chunk ->
                        val chunkText = chunk.text.orEmpty()
                        if (chunkText.isNotEmpty()) {
                            accumulated.append(chunkText)
                        }
                        val grounding = chunk.candidates.firstOrNull()?.groundingMetadata
                        var metadataUpdated = false
                        if (grounding != null) {
                            grounding.webSearchQueries.forEach { query ->
                                val cleanQuery = query.trim()
                                if (cleanQuery.isNotEmpty() && collectedQueries.add(cleanQuery)) {
                                    metadataUpdated = true
                                }
                            }
                            grounding.groundingChunks.forEach { gChunk ->
                                val web = gChunk.web
                                val uri = web?.uri?.trim().orEmpty()
                                if (uri.isNotEmpty() && !collectedSources.containsKey(uri)) {
                                    val domain = web?.domain?.trim().orEmpty()
                                    val title = web?.title?.trim().orEmpty()
                                        .ifBlank { domain.ifBlank { uri } }
                                    collectedSources[uri] = GroundingSource(
                                        title = title,
                                        uri = uri,
                                        domain = domain
                                    )
                                    metadataUpdated = true
                                }
                            }
                        }
                        if (chunkText.isNotEmpty() || metadataUpdated) {
                            updateBotMessage(
                                role = role,
                                msgId = assistantMsgId,
                                newText = accumulated.toString(),
                                isError = false,
                                queries = collectedQueries.toList(),
                                sources = collectedSources.values.toList()
                            )
                        }
                    }
                }
                if (accumulated.isBlank()) {
                    updateBotMessage(
                        role = role,
                        msgId = assistantMsgId,
                        newText = "માફ કરશો, AI તરફથી ખાલી જવાબ મળ્યો. કૃપા કરીને ફરી પ્રયાસ કરો.",
                        isError = true,
                        queries = collectedQueries.toList(),
                        sources = collectedSources.values.toList()
                    )
                }
            } catch (e: TimeoutCancellationException) {
                Log.e("KrushidhanBot", "Bot streaming timed out", e)
                val msg = if (accumulated.isNotBlank()) {
                    "${accumulated}\n\n[જવાબ 60 સેકન્ડ પછી અટક્યો — કૃપા કરીને ફરી પૂછો]"
                } else {
                    "Request timed out after 60 seconds. Please check internet connection and try again."
                }
                updateBotMessage(
                    role = role,
                    msgId = assistantMsgId,
                    newText = msg,
                    isError = accumulated.isBlank(),
                    queries = collectedQueries.toList(),
                    sources = collectedSources.values.toList()
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("KrushidhanBot", "Gemini chat failed", e)
                val errorText = e.localizedMessage ?: "AI chat failed. Check internet & App Check configuration."
                updateBotMessage(
                    role = role,
                    msgId = assistantMsgId,
                    newText = if (accumulated.isNotBlank()) "$accumulated\n\nError: $errorText" else "Error: $errorText",
                    isError = accumulated.isBlank(),
                    queries = collectedQueries.toList(),
                    sources = collectedSources.values.toList()
                )
            } finally {
                _streamingBotMessageId.value = null
                _isBotStreaming.value = false
            }
        }
    }

    private fun appendMessages(role: BotRole, newMessages: List<BotChatMessage>) {
        when (role) {
            BotRole.FARMING_CROP_DOCTOR -> _farmingMessages.value = _farmingMessages.value + newMessages
            BotRole.APP_HELP_ASSISTANT -> _appHelpMessages.value = _appHelpMessages.value + newMessages
        }
    }

    private fun updateBotMessage(
        role: BotRole,
        msgId: String,
        newText: String,
        isError: Boolean,
        queries: List<String> = emptyList(),
        sources: List<GroundingSource> = emptyList()
    ) {
        val updater: (List<BotChatMessage>) -> List<BotChatMessage> = { list ->
            list.map { item ->
                if (item.id == msgId) {
                    item.copy(
                        text = newText,
                        isError = isError,
                        webSearchQueries = queries,
                        groundingSources = sources
                    )
                } else item
            }
        }
        when (role) {
            BotRole.FARMING_CROP_DOCTOR -> _farmingMessages.value = updater(_farmingMessages.value)
            BotRole.APP_HELP_ASSISTANT -> _appHelpMessages.value = updater(_appHelpMessages.value)
        }
    }

    private fun computeDashboardStats(farmers: List<FarmerEntity>): DashboardStats {
        val cal = Calendar.getInstance()
        cal.set(Calendar.DAY_OF_MONTH, 1)
        cal.set(Calendar.HOUR_OF_DAY, 0)
        cal.set(Calendar.MINUTE, 0)
        val monthStart = cal.timeInMillis

        val activeCount = farmers.count { it.active }
        val newMonth = farmers.count { it.createdAtMillis >= monthStart }
        val villages = farmers.map { it.village.trim() }.filter { it.isNotEmpty() }.distinct().size
        val talukas = farmers.map { it.taluka.trim() }.filter { it.isNotEmpty() }.distinct().size
        val districts = farmers.map { it.district.trim() }.filter { it.isNotEmpty() }.distinct().size

        val bankDone = farmers.count { it.bankAccountEncrypted.isNotBlank() && it.ifscCode.isNotBlank() }
        val aadhaarDone = farmers.count { it.aadhaarEncrypted.isNotBlank() }
        val panDone = farmers.count { it.panEncrypted.isNotBlank() }
        val incomplete = farmers.count { f ->
            f.mobile.isBlank() || f.village.isBlank() || f.bankAccountEncrypted.isBlank() ||
                f.ifscCode.isBlank() || f.aadhaarEncrypted.isBlank()
        }

        val topDist = farmers
            .filter { it.district.isNotBlank() }
            .groupBy { it.district }
            .mapValues { it.value.size }
            .entries
            .sortedByDescending { it.value }
            .take(5)
            .map { it.key to it.value }

        return DashboardStats(
            totalFarmers = farmers.size,
            activeFarmers = activeCount,
            newThisMonth = newMonth,
            totalVillages = villages,
            totalTalukas = talukas,
            totalDistricts = districts,
            bankCompleted = bankDone,
            aadhaarCompleted = aadhaarDone,
            panCompleted = panDone,
            incompleteProfiles = incomplete,
            topDistricts = topDist
        )
    }
}
