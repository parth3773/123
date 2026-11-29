package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.FolderShared
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.SaveAs
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.TableView
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.ImportPreviewResult
import com.example.data.export.ExportColumn
import com.example.data.export.TabularDataset
import com.example.data.export.XlsxEngine
import com.example.data.local.FarmerEntity
import com.example.data.local.FarmerPlotEntity
import com.example.ui.KrushidhanViewModel
import com.example.ui.theme.ForestGreenDark
import com.example.ui.theme.LeafGreen
import com.example.ui.theme.WarningAmber
import kotlinx.coroutines.launch
import java.io.File
import java.util.Calendar

private enum class ExportScope(val label: String) {
    ALL("All Farmers"),
    SELECTED("Selected"),
    DISTRICT("District-wise"),
    TALUKA("Taluka-wise"),
    VILLAGE("Village-wise"),
    CUSTOM("Custom Filter")
}

private enum class ReportType(val label: String) {
    DISTRICT("1. District-wise"),
    TALUKA("2. Taluka-wise"),
    VILLAGE("3. Village-wise"),
    NEW_REG("4. New Registrations"),
    BANK("5. Bank-wise"),
    MISSING_BANK("6. Missing Bank"),
    MISSING_MOBILE("7. Missing Mobile"),
    INCOMPLETE("8. Incomplete Profiles"),
    DOC_SUMMARY("9. Document Completion"),
    CROP_LAND("10. Crop & Land")
}

private enum class DocManagerFilter(val label: String) {
    ALL("All"),
    HAS_AADHAAR("Aadhaar Uploaded"),
    HAS_PAN("PAN Uploaded"),
    HAS_CHEQUE("Cheque/Passbook"),
    HAS_PHOTO("Farmer Photo"),
    MISSING_DOCS("Missing Docs"),
    COMPLETE_DOCS("All Docs Done")
}

@Composable
fun ReportsAndExportScreen(
    viewModel: KrushidhanViewModel,
    initialSubTab: Int = 0,
    onOpenFarmer: (String) -> Unit
) {
    var activeTab by remember(initialSubTab) { mutableIntStateOf(initialSubTab.coerceIn(0, 3)) }
    val tabs = listOf("Excel Export", "Bulk Import", "10 Reports", "Documents")

    Column(modifier = Modifier.fillMaxSize()) {
        TabRow(selectedTabIndex = activeTab) {
            tabs.forEachIndexed { idx, label ->
                Tab(
                    selected = activeTab == idx,
                    onClick = { activeTab = idx },
                    text = { Text(label, maxLines = 1) },
                    modifier = Modifier.testTag("export_subtab_$idx")
                )
            }
        }
        when (activeTab) {
            0 -> ExcelExportTab(viewModel)
            1 -> BulkImportTab(viewModel)
            2 -> AdvancedReportsTab(viewModel)
            else -> DocumentsManagerTab(viewModel, onOpenFarmer)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ExcelExportTab(viewModel: KrushidhanViewModel) {
    val context = LocalContext.current
    val farmers by viewModel.activeFarmers.collectAsStateWithLifecycle()
    val perms by viewModel.permissions.collectAsStateWithLifecycle()
    val selectedBulkIds by viewModel.selectedFarmerIdsForAction.collectAsStateWithLifecycle()
    val lastExportedFile by viewModel.lastExportedExcelFile.collectAsStateWithLifecycle()

    var scopeMode by remember { mutableStateOf(if (selectedBulkIds.isNotEmpty()) ExportScope.SELECTED else ExportScope.ALL) }
    var filterDist by remember { mutableStateOf("") }
    var filterTal by remember { mutableStateOf("") }
    var filterVil by remember { mutableStateOf("") }
    var filterBank by remember { mutableStateOf("") }
    var onlyMissingBank by remember { mutableStateOf(false) }
    var onlyMissingDocs by remember { mutableStateOf(false) }
    var includeUnmasked by remember { mutableStateOf(false) }
    var showFarmerPicker by remember { mutableStateOf(false) }
    var pendingSafSourceFile by remember { mutableStateOf<File?>(null) }

    LaunchedEffect(selectedBulkIds) {
        if (selectedBulkIds.isNotEmpty()) {
            scopeMode = ExportScope.SELECTED
        }
    }

    val createDocumentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument(XlsxEngine.XLSX_MIME_TYPE)
    ) { targetUri: Uri? ->
        val src = pendingSafSourceFile
        if (targetUri != null && src != null) {
            viewModel.saveExportedFileToSafUri(context, src, targetUri)
        }
        pendingSafSourceFile = null
    }

    var selectedColumns by remember {
        mutableStateOf(ExportColumn.entries.toSet())
    }

    val districts = remember(farmers) { farmers.map { it.district }.filter { it.isNotBlank() }.distinct().sorted() }
    val talukas = remember(farmers, filterDist) {
        farmers.filter { filterDist.isBlank() || it.district == filterDist }.map { it.taluka }.filter { it.isNotBlank() }.distinct().sorted()
    }
    val villages = remember(farmers, filterTal) {
        farmers.filter { filterTal.isBlank() || it.taluka == filterTal }.map { it.village }.filter { it.isNotBlank() }.distinct().sorted()
    }
    val banks = remember(farmers) { farmers.map { it.bankName }.filter { it.isNotBlank() }.distinct().sorted() }

    val matchingFarmers = remember(
        farmers, scopeMode, selectedBulkIds, filterDist, filterTal, filterVil, filterBank, onlyMissingBank, onlyMissingDocs
    ) {
        when (scopeMode) {
            ExportScope.ALL -> farmers
            ExportScope.SELECTED -> farmers.filter { selectedBulkIds.contains(it.id) }
            ExportScope.DISTRICT -> farmers.filter { filterDist.isBlank() || it.district == filterDist }
            ExportScope.TALUKA -> farmers.filter {
                (filterDist.isBlank() || it.district == filterDist) && (filterTal.isBlank() || it.taluka == filterTal)
            }
            ExportScope.VILLAGE -> farmers.filter {
                (filterDist.isBlank() || it.district == filterDist) &&
                    (filterTal.isBlank() || it.taluka == filterTal) &&
                    (filterVil.isBlank() || it.village == filterVil)
            }
            ExportScope.CUSTOM -> farmers.filter { f ->
                (filterDist.isBlank() || f.district == filterDist) &&
                    (filterTal.isBlank() || f.taluka == filterTal) &&
                    (filterVil.isBlank() || f.village == filterVil) &&
                    (filterBank.isBlank() || f.bankName == filterBank) &&
                    (!onlyMissingBank || f.bankAccountEncrypted.isBlank()) &&
                    (!onlyMissingDocs || (f.aadhaarFrontDocId.isBlank() && f.panDocId.isBlank()))
            }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("Export Scope", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(6.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                ExportScope.entries.forEach { s ->
                    FilterChip(
                        selected = scopeMode == s,
                        onClick = { scopeMode = s },
                        label = {
                            Text(if (s == ExportScope.SELECTED) "Selected (${selectedBulkIds.size})" else s.label)
                        }
                    )
                }
            }
        }

        if (scopeMode == ExportScope.SELECTED) {
            item {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${selectedBulkIds.size} of ${farmers.size} Farmers Selected",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Choose individual farmers or tap Select All to export their full details.",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        OutlinedButton(
                            onClick = { showFarmerPicker = true },
                            modifier = Modifier.testTag("btn_pick_selected_farmers")
                        ) {
                            Icon(Icons.Default.Group, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Choose")
                        }
                    }
                }
            }
        }

        if (scopeMode in setOf(ExportScope.DISTRICT, ExportScope.TALUKA, ExportScope.VILLAGE, ExportScope.CUSTOM)) {
            item {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        SimpleFilterDropdown("District", filterDist, listOf("") + districts) {
                            filterDist = it; filterTal = ""; filterVil = ""
                        }
                        if (scopeMode != ExportScope.DISTRICT) {
                            SimpleFilterDropdown("Taluka", filterTal, listOf("") + talukas) {
                                filterTal = it; filterVil = ""
                            }
                        }
                        if (scopeMode == ExportScope.VILLAGE || scopeMode == ExportScope.CUSTOM) {
                            SimpleFilterDropdown("Village", filterVil, listOf("") + villages) { filterVil = it }
                        }
                        if (scopeMode == ExportScope.CUSTOM) {
                            SimpleFilterDropdown("Bank Name", filterBank, listOf("") + banks) { filterBank = it }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Checkbox(checked = onlyMissingBank, onCheckedChange = { onlyMissingBank = it })
                                Text("Only Missing Bank Details", style = MaterialTheme.typography.bodySmall)
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Checkbox(checked = onlyMissingDocs, onCheckedChange = { onlyMissingDocs = it })
                                Text("Only Incomplete Documents", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            }
        }

        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Columns to Include (${selectedColumns.size})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            AssistChip(
                                onClick = { selectedColumns = ExportColumn.entries.toSet() },
                                label = { Text("Select All (${ExportColumn.entries.size})") },
                                modifier = Modifier.testTag("btn_select_all_columns")
                            )
                            AssistChip(
                                onClick = {
                                    selectedColumns = setOf(
                                        ExportColumn.FARMER_CODE, ExportColumn.FULL_NAME, ExportColumn.MOBILE,
                                        ExportColumn.VILLAGE, ExportColumn.TALUKA, ExportColumn.DISTRICT
                                    )
                                },
                                label = { Text("Basic") }
                            )
                        }
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        ExportColumn.entries.forEach { col ->
                            FilterChip(
                                selected = selectedColumns.contains(col),
                                onClick = {
                                    selectedColumns = if (selectedColumns.contains(col)) selectedColumns - col else selectedColumns + col
                                },
                                label = { Text(col.header) }
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Unmask Aadhaar / PAN / Bank Account", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                            Text(
                                if (perms.canViewAadhaarPan) "Masked by default. Toggle on to export decrypted numbers."
                                else "Restricted: Only Admin / Super Admin can export unmasked numbers.",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = includeUnmasked && perms.canViewAadhaarPan,
                            enabled = perms.canViewAadhaarPan,
                            onCheckedChange = { includeUnmasked = it }
                        )
                    }
                }
            }
        }

        item {
            val orderedColumns = ExportColumn.entries.filter { selectedColumns.contains(it) }
            val exportPrefix = when (scopeMode) {
                ExportScope.DISTRICT -> "Krushidhan_${filterDist.ifBlank { "District" }}"
                ExportScope.TALUKA -> "Krushidhan_${filterTal.ifBlank { "Taluka" }}"
                ExportScope.VILLAGE -> "Krushidhan_${filterVil.ifBlank { "Village" }}"
                ExportScope.SELECTED -> "Krushidhan_Selected_${matchingFarmers.size}"
                else -> "Krushidhan_Farmers"
            }
            val canExport = perms.canExportExcel && matchingFarmers.isNotEmpty() && selectedColumns.isNotEmpty()

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = {
                        viewModel.exportFarmersExcel(
                            context = context,
                            farmers = matchingFarmers,
                            columns = orderedColumns,
                            includeSensitive = includeUnmasked && perms.canViewAadhaarPan,
                            prefix = exportPrefix,
                            downloadToDevice = true,
                            onNeedsSafSave = { file ->
                                pendingSafSourceFile = file
                                createDocumentLauncher.launch(file.name)
                            }
                        )
                    },
                    enabled = canExport,
                    modifier = Modifier.fillMaxWidth().height(54.dp).testTag("btn_download_xlsx"),
                    colors = ButtonDefaults.buttonColors(containerColor = ForestGreenDark)
                ) {
                    Icon(Icons.Default.Download, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Download Excel (.xlsx) • ${matchingFarmers.size} Farmers", fontWeight = FontWeight.Bold)
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            viewModel.prepareExcelForSafSave(
                                context = context,
                                farmers = matchingFarmers,
                                columns = orderedColumns,
                                includeSensitive = includeUnmasked && perms.canViewAadhaarPan,
                                prefix = exportPrefix
                            ) { file ->
                                pendingSafSourceFile = file
                                createDocumentLauncher.launch(file.name)
                            }
                        },
                        enabled = canExport,
                        modifier = Modifier.weight(1f).testTag("btn_save_as_xlsx")
                    ) {
                        Icon(Icons.Default.SaveAs, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Save As Folder")
                    }

                    OutlinedButton(
                        onClick = {
                            viewModel.exportFarmersExcel(
                                context = context,
                                farmers = matchingFarmers,
                                columns = orderedColumns,
                                includeSensitive = includeUnmasked && perms.canViewAadhaarPan,
                                prefix = exportPrefix,
                                downloadToDevice = false
                            )
                        },
                        enabled = canExport,
                        modifier = Modifier.weight(1f).testTag("btn_export_xlsx")
                    ) {
                        Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Share Excel")
                    }
                }
            }
        }

        val readyFile = lastExportedFile
        if (readyFile != null && readyFile.exists()) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = LeafGreen.copy(alpha = 0.12f)),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Default.CheckCircle, contentDescription = null, tint = LeafGreen)
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Excel Ready in Downloads/Krushidhan", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = ForestGreenDark)
                                Text(readyFile.name, style = MaterialTheme.typography.labelSmall)
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = { viewModel.openExcelFile(context, readyFile) },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Open")
                            }
                            OutlinedButton(
                                onClick = {
                                    pendingSafSourceFile = readyFile
                                    createDocumentLauncher.launch(readyFile.name)
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.TableView, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Save Copy")
                            }
                            OutlinedButton(
                                onClick = { viewModel.shareFile(context, readyFile, XlsxEngine.XLSX_MIME_TYPE) },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Share")
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(24.dp)) }
    }

    if (showFarmerPicker) {
        var tempSelected by remember(selectedBulkIds) { mutableStateOf(selectedBulkIds) }
        AlertDialog(
            onDismissRequest = { showFarmerPicker = false },
            title = { Text("Select Farmers to Export (${tempSelected.size})") },
            text = {
                Column(modifier = Modifier.heightIn(max = 380.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        TextButton(onClick = { tempSelected = farmers.map { it.id }.toSet() }) {
                            Text("Select All (${farmers.size})")
                        }
                        TextButton(onClick = { tempSelected = emptySet() }) {
                            Text("Clear")
                        }
                    }
                    Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                        farmers.forEach { f ->
                            val checked = tempSelected.contains(f.id)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        tempSelected = if (checked) tempSelected - f.id else tempSelected + f.id
                                    }
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = checked,
                                    onCheckedChange = { isChecked ->
                                        tempSelected = if (isChecked) tempSelected + f.id else tempSelected - f.id
                                    }
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(f.fullName, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                                    Text("${f.farmerCode} • ${f.village}, ${f.district}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.setSelectedFarmersForBulk(tempSelected)
                    showFarmerPicker = false
                }) {
                    Text("Apply (${tempSelected.size})")
                }
            },
            dismissButton = {
                TextButton(onClick = { showFarmerPicker = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun BulkImportTab(viewModel: KrushidhanViewModel) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val perms by viewModel.permissions.collectAsStateWithLifecycle()

    var dataset by remember { mutableStateOf<TabularDataset?>(null) }
    var preview by remember { mutableStateOf<ImportPreviewResult?>(null) }
    val mapping = remember { mutableStateMapOf<String, Int>() }

    val targetFields = listOf(
        "fullName" to "Farmer Full Name *",
        "mobile" to "Mobile Number *",
        "village" to "Village *",
        "taluka" to "Taluka",
        "district" to "District *",
        "farmerCode" to "Farmer Code",
        "fatherName" to "Father's Name",
        "surname" to "Surname",
        "whatsapp" to "WhatsApp Number",
        "address" to "Address",
        "pinCode" to "PIN Code",
        "accountHolder" to "Account Holder",
        "bankAccount" to "Bank Account No.",
        "ifsc" to "IFSC Code",
        "bankName" to "Bank Name",
        "branchName" to "Branch Name",
        "aadhaar" to "Aadhaar Number",
        "pan" to "PAN Number"
    )

    val picker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                val res = viewModel.parseSpreadsheet(context, uri)
                res.fold(
                    onSuccess = { ds ->
                        dataset = ds
                        preview = null
                        mapping.clear()
                        ds.headers.forEachIndexed { idx, rawHeader ->
                            val h = rawHeader.lowercase()
                            when {
                                h.contains("code") || h.contains("farmer id") -> mapping.putIfAbsent("farmerCode", idx)
                                h.contains("full name") || h == "name" || h.contains("farmer name") -> mapping.putIfAbsent("fullName", idx)
                                h.contains("father") -> mapping.putIfAbsent("fatherName", idx)
                                h.contains("surname") -> mapping.putIfAbsent("surname", idx)
                                h.contains("whatsapp") -> mapping.putIfAbsent("whatsapp", idx)
                                h.contains("mobile") || h.contains("phone") -> mapping.putIfAbsent("mobile", idx)
                                h.contains("village") -> mapping.putIfAbsent("village", idx)
                                h.contains("taluka") -> mapping.putIfAbsent("taluka", idx)
                                h.contains("district") -> mapping.putIfAbsent("district", idx)
                                h.contains("pin") -> mapping.putIfAbsent("pinCode", idx)
                                h.contains("address") -> mapping.putIfAbsent("address", idx)
                                h.contains("holder") -> mapping.putIfAbsent("accountHolder", idx)
                                h.contains("account") -> mapping.putIfAbsent("bankAccount", idx)
                                h.contains("ifsc") -> mapping.putIfAbsent("ifsc", idx)
                                h.contains("bank") -> mapping.putIfAbsent("bankName", idx)
                                h.contains("branch") -> mapping.putIfAbsent("branchName", idx)
                                h.contains("aadhaar") -> mapping.putIfAbsent("aadhaar", idx)
                                h.contains("pan") -> mapping.putIfAbsent("pan", idx)
                            }
                        }
                    },
                    onFailure = { viewModel.showMessage("Could not parse file: ${it.localizedMessage}") }
                )
            }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Bulk Farmer Import (Excel .xlsx / CSV)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(
                        "Upload any UTF-8 CSV or Excel (.xlsx) sheet, map columns, preview duplicate/error checks, and save valid farmers.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Button(
                        onClick = {
                            picker.launch(
                                arrayOf(
                                    "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                                    "text/csv",
                                    "text/comma-separated-values",
                                    "*/*"
                                )
                            )
                        },
                        enabled = perms.canAddFarmer,
                        modifier = Modifier.fillMaxWidth().testTag("btn_pick_import_file")
                    ) {
                        Icon(Icons.Default.CloudUpload, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Select .xlsx or .csv File")
                    }
                }
            }
        }

        val currentDs = dataset
        if (currentDs != null) {
            item {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            "Column Mapping (${currentDs.rows.size} rows found)",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        val colOptions = listOf("Skip") + currentDs.headers.mapIndexed { idx, h -> "$idx: $h" }
                        targetFields.forEach { (key, label) ->
                            val selIdx = mapping[key]
                            val selText = if (selIdx != null && selIdx in currentDs.headers.indices) "$selIdx: ${currentDs.headers[selIdx]}" else "Skip"
                            SimpleFilterDropdown(label = label, selected = selText, options = colOptions) { chosen ->
                                if (chosen == "Skip") {
                                    mapping.remove(key)
                                } else {
                                    val idx = chosen.substringBefore(":").toIntOrNull()
                                    if (idx != null) mapping[key] = idx
                                }
                                preview = null
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        OutlinedButton(
                            onClick = {
                                scope.launch {
                                    preview = viewModel.previewBulkImport(currentDs, mapping.toMap())
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Validate & Preview Import")
                        }
                    }
                }
            }
        }

        val pv = preview
        if (pv != null) {
            item {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Validation Summary", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text("Valid Ready to Import: ${pv.validFarmers.size}", color = LeafGreen, fontWeight = FontWeight.Bold)
                        if (pv.duplicateRows.isNotEmpty()) {
                            Text("Duplicates Skipped (${pv.duplicateRows.size}):", color = WarningAmber, fontWeight = FontWeight.SemiBold)
                            pv.duplicateRows.take(5).forEach { Text("• $it", style = MaterialTheme.typography.labelSmall) }
                        }
                        if (pv.errorRows.isNotEmpty()) {
                            Text("Invalid/Incomplete Rows (${pv.errorRows.size}):", color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.SemiBold)
                            pv.errorRows.take(5).forEach { Text("• $it", style = MaterialTheme.typography.labelSmall) }
                        }
                        Button(
                            onClick = {
                                viewModel.commitBulkImport(pv.validFarmers) {
                                    dataset = null
                                    preview = null
                                }
                            },
                            enabled = pv.validFarmers.isNotEmpty(),
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.buttonColors(containerColor = ForestGreenDark)
                        ) {
                            Text("Import ${pv.validFarmers.size} Valid Farmers")
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AdvancedReportsTab(viewModel: KrushidhanViewModel) {
    val context = LocalContext.current
    val farmers by viewModel.activeFarmers.collectAsStateWithLifecycle()
    val allPlots by viewModel.allPlots.collectAsStateWithLifecycle()
    var reportType by remember { mutableStateOf(ReportType.DISTRICT) }

    val (headers, rows) = remember(farmers, allPlots, reportType) {
        buildReportData(farmers, allPlots, reportType)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("10 Analytical Reports", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(6.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                ReportType.entries.forEach { rt ->
                    FilterChip(
                        selected = reportType == rt,
                        onClick = { reportType = rt },
                        label = { Text(rt.label) }
                    )
                }
            }
        }

        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = { viewModel.exportReportExcel(context, reportType.label, headers, rows) },
                    enabled = rows.isNotEmpty(),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Excel")
                }
                OutlinedButton(
                    onClick = { viewModel.exportReportPdf(context, reportType.label, "KRUSHIDHAN REPORT (${rows.size} rows)", headers, rows, printDirectly = false) },
                    enabled = rows.isNotEmpty(),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("PDF")
                }
                OutlinedButton(
                    onClick = { viewModel.exportReportPdf(context, reportType.label, "KRUSHIDHAN REPORT (${rows.size} rows)", headers, rows, printDirectly = true) },
                    enabled = rows.isNotEmpty(),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.Print, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Print")
                }
            }
        }

        item {
            Surface(color = ForestGreenDark, shape = RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp)) {
                Row(modifier = Modifier.fillMaxWidth().padding(10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    headers.forEach { h ->
                        Text(h, color = MaterialTheme.colorScheme.onPrimary, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                    }
                }
            }
        }

        if (rows.isEmpty()) {
            item {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Row(modifier = Modifier.fillMaxWidth().padding(20.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Assessment, contentDescription = null, tint = LeafGreen)
                        Spacer(Modifier.width(8.dp))
                        Text("No rows matching this report criteria.", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        } else {
            items(rows.take(150)) { row ->
                Surface(color = MaterialTheme.colorScheme.surface, shape = RoundedCornerShape(6.dp)) {
                    Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        row.forEach { cell ->
                            Text(cell, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DocumentsManagerTab(
    viewModel: KrushidhanViewModel,
    onOpenFarmer: (String) -> Unit
) {
    val farmers by viewModel.activeFarmers.collectAsStateWithLifecycle()
    var filter by remember { mutableStateOf(DocManagerFilter.ALL) }

    val matching = remember(farmers, filter) {
        farmers.filter { f ->
            when (filter) {
                DocManagerFilter.ALL -> true
                DocManagerFilter.HAS_AADHAAR -> f.aadhaarFrontDocId.isNotBlank() || f.aadhaarBackDocId.isNotBlank()
                DocManagerFilter.HAS_PAN -> f.panDocId.isNotBlank()
                DocManagerFilter.HAS_CHEQUE -> f.passbookDocId.isNotBlank()
                DocManagerFilter.HAS_PHOTO -> f.photoDocId.isNotBlank()
                DocManagerFilter.MISSING_DOCS -> f.aadhaarFrontDocId.isBlank() || f.panDocId.isBlank() || f.passbookDocId.isBlank()
                DocManagerFilter.COMPLETE_DOCS -> f.aadhaarFrontDocId.isNotBlank() && f.panDocId.isNotBlank() && f.passbookDocId.isNotBlank()
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            DocManagerFilter.entries.forEach { f ->
                FilterChip(selected = filter == f, onClick = { filter = f }, label = { Text(f.label) })
            }
        }
        Text("${matching.size} Farmers", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(6.dp))
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(bottom = 24.dp)) {
            items(matching, key = { it.id }) { f ->
                Card(
                    modifier = Modifier.fillMaxWidth().clickable { onOpenFarmer(f.id) },
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Icon(Icons.Default.FolderShared, contentDescription = null, tint = ForestGreenDark)
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${f.fullName} (${f.farmerCode})", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
                            Text("${f.village}, ${f.district}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            val badges = buildList {
                                if (f.photoDocId.isNotBlank()) add("Photo")
                                if (f.aadhaarFrontDocId.isNotBlank()) add("Aadhaar")
                                if (f.panDocId.isNotBlank()) add("PAN")
                                if (f.passbookDocId.isNotBlank()) add("Cheque")
                            }
                            Text(
                                text = if (badges.isEmpty()) "No documents uploaded" else "Uploaded: ${badges.joinToString(" • ")}",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (badges.isEmpty()) WarningAmber else LeafGreen
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun buildReportData(
    farmers: List<FarmerEntity>,
    plots: List<FarmerPlotEntity>,
    type: ReportType
): Pair<List<String>, List<List<String>>> = when (type) {
    ReportType.DISTRICT -> {
        val h = listOf("District", "Total Farmers", "Bank Done", "Aadhaar Done")
        val r = farmers.groupBy { it.district.ifBlank { "Unspecified" } }
            .entries.sortedByDescending { it.value.size }
            .map { (k, list) ->
                listOf(k, list.size.toString(), list.count { it.bankAccountEncrypted.isNotBlank() }.toString(), list.count { it.aadhaarEncrypted.isNotBlank() }.toString())
            }
        h to r
    }
    ReportType.TALUKA -> {
        val h = listOf("District", "Taluka", "Farmers", "Bank Done")
        val r = farmers.groupBy { "${it.district}|${it.taluka}" }
            .entries.sortedByDescending { it.value.size }
            .map { (_, list) ->
                val f = list.first()
                listOf(f.district, f.taluka, list.size.toString(), list.count { it.bankAccountEncrypted.isNotBlank() }.toString())
            }
        h to r
    }
    ReportType.VILLAGE -> {
        val h = listOf("Village", "Taluka", "District", "Farmers")
        val r = farmers.groupBy { "${it.district}|${it.taluka}|${it.village}" }
            .entries.sortedByDescending { it.value.size }
            .map { (_, list) ->
                val f = list.first()
                listOf(f.village, f.taluka, f.district, list.size.toString())
            }
        h to r
    }
    ReportType.NEW_REG -> {
        val cal = Calendar.getInstance().apply {
            set(Calendar.DAY_OF_MONTH, 1); set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0)
        }
        val monthStart = cal.timeInMillis
        val list = farmers.filter { it.createdAtMillis >= monthStart }.ifEmpty { farmers.sortedByDescending { it.createdAtMillis }.take(50) }
        listOf("Farmer ID", "Full Name", "Village", "Reg. Date") to list.map { listOf(it.farmerCode, it.fullName, it.village, it.registrationDate) }
    }
    ReportType.BANK -> {
        val h = listOf("Bank Name", "Farmers Count", "Districts")
        val r = farmers.filter { it.bankName.isNotBlank() }
            .groupBy { it.bankName }
            .entries.sortedByDescending { it.value.size }
            .map { (b, list) -> listOf(b, list.size.toString(), list.map { it.district }.distinct().size.toString()) }
        h to r
    }
    ReportType.MISSING_BANK -> {
        val list = farmers.filter { it.bankAccountEncrypted.isBlank() || it.ifscCode.isBlank() }
        listOf("Farmer ID", "Name", "Mobile", "Village") to list.map { listOf(it.farmerCode, it.fullName, it.mobile, it.village) }
    }
    ReportType.MISSING_MOBILE -> {
        val list = farmers.filter { it.mobile.isBlank() }
        listOf("Farmer ID", "Name", "Village", "District") to list.map { listOf(it.farmerCode, it.fullName, it.village, it.district) }
    }
    ReportType.INCOMPLETE -> {
        val list = farmers.filter {
            it.mobile.isBlank() || it.bankAccountEncrypted.isBlank() || it.ifscCode.isBlank() || it.aadhaarEncrypted.isBlank()
        }
        listOf("Farmer ID", "Name", "Village", "Missing") to list.map { f ->
            val miss = buildList {
                if (f.mobile.isBlank()) add("Mobile")
                if (f.bankAccountEncrypted.isBlank()) add("Bank")
                if (f.ifscCode.isBlank()) add("IFSC")
                if (f.aadhaarEncrypted.isBlank()) add("Aadhaar")
            }.joinToString("/")
            listOf(f.farmerCode, f.fullName, f.village, miss)
        }
    }
    ReportType.DOC_SUMMARY -> {
        val total = farmers.size
        val rows = listOf(
            listOf("Farmer Photo", farmers.count { it.photoDocId.isNotBlank() }.toString(), (total - farmers.count { it.photoDocId.isNotBlank() }).toString()),
            listOf("Aadhaar Front", farmers.count { it.aadhaarFrontDocId.isNotBlank() }.toString(), (total - farmers.count { it.aadhaarFrontDocId.isNotBlank() }).toString()),
            listOf("Aadhaar Back", farmers.count { it.aadhaarBackDocId.isNotBlank() }.toString(), (total - farmers.count { it.aadhaarBackDocId.isNotBlank() }).toString()),
            listOf("PAN Card", farmers.count { it.panDocId.isNotBlank() }.toString(), (total - farmers.count { it.panDocId.isNotBlank() }).toString()),
            listOf("Passbook / Cheque", farmers.count { it.passbookDocId.isNotBlank() }.toString(), (total - farmers.count { it.passbookDocId.isNotBlank() }).toString())
        )
        listOf("Document Type", "Uploaded", "Pending") to rows
    }
    ReportType.CROP_LAND -> {
        listOf("Crop (Fasal)", "Plots", "Total Area", "Villages") to XlsxEngine.summarizePlotsByCrop(farmers, plots)
    }
}
