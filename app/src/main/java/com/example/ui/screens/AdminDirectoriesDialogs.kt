package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.security.CryptoManager
import com.example.core.security.StaffRole
import com.example.data.local.AuditLogEntity
import com.example.data.local.BankBranchEntity
import com.example.data.local.FarmerEntity
import com.example.data.local.LocationEntity
import com.example.data.local.StaffEntity
import com.example.data.preferences.AppSettingsState
import com.example.data.preferences.CustomFieldDef
import com.example.data.preferences.FarmerFieldKey
import com.example.data.preferences.FieldRequirement
import com.example.data.seed.GujaratSeedData
import com.example.ui.KrushidhanViewModel
import com.example.ui.theme.ForestGreenDark
import com.example.ui.theme.LeafGreen
import com.example.ui.theme.WarningAmber
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FieldSettingsDialog(
    settings: AppSettingsState,
    viewModel: KrushidhanViewModel,
    onDismiss: () -> Unit
) {
    var newFieldName by remember { mutableStateOf("") }
    var newFieldReq by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Field Requirements & Custom Fields") },
        text = {
            LazyColumn(
                modifier = Modifier.heightIn(max = 430.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(FarmerFieldKey.entries) { key ->
                    val current = settings.fieldRequirements[key] ?: key.defaultReq
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(key.label, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            FieldRequirement.entries.forEach { req ->
                                FilterChip(
                                    selected = current == req,
                                    onClick = { viewModel.updateFieldRequirement(key, req) },
                                    label = { Text(req.name.lowercase().replaceFirstChar { it.uppercase() }) }
                                )
                            }
                        }
                    }
                }
                item {
                    Spacer(Modifier.padding(top = 8.dp))
                    Text("Custom Admin Fields (${settings.customFields.size})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedTextField(
                            value = newFieldName,
                            onValueChange = { newFieldName = it },
                            label = { Text("New Field Name") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(
                            onClick = {
                                if (newFieldName.isNotBlank()) {
                                    val updated = settings.customFields + CustomFieldDef(
                                        id = "cf_${UUID.randomUUID().toString().replace("-", "").take(8)}",
                                        name = newFieldName.trim(),
                                        required = newFieldReq
                                    )
                                    viewModel.saveCustomFields(updated)
                                    newFieldName = ""
                                    newFieldReq = false
                                }
                            }
                        ) {
                            Icon(Icons.Default.Add, contentDescription = "Add Custom Field")
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = newFieldReq, onCheckedChange = { newFieldReq = it })
                        Text("Mark new field as Mandatory", style = MaterialTheme.typography.bodySmall)
                    }
                }
                items(settings.customFields, key = { it.id }) { cf ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("${cf.name} ${if (cf.required) "(Mandatory)" else "(Optional)"}", style = MaterialTheme.typography.bodySmall)
                        IconButton(onClick = {
                            viewModel.saveCustomFields(settings.customFields.filterNot { it.id == cf.id })
                        }) {
                            Icon(Icons.Default.Delete, contentDescription = "Remove", modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Done") } }
    )
}

@Composable
fun GujaratLocationsManagerDialog(
    locations: List<LocationEntity>,
    viewModel: KrushidhanViewModel,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var search by remember { mutableStateOf("") }
    var showAdd by remember { mutableStateOf(false) }

    val csvPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) viewModel.importLocationsFromUri(context, uri)
    }

    val filtered = remember(locations, search) {
        val q = search.trim().lowercase()
        if (q.isEmpty()) locations.take(80)
        else locations.filter {
            it.district.lowercase().contains(q) ||
                it.taluka.lowercase().contains(q) ||
                it.village.lowercase().contains(q) ||
                it.pinCode.contains(q)
        }.take(80)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Gujarat Location DB (${locations.size})") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { showAdd = true }, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Add")
                    }
                    OutlinedButton(
                        onClick = { csvPicker.launch(arrayOf("text/csv", "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet", "*/*")) },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.CloudUpload, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Import CSV")
                    }
                }
                OutlinedTextField(
                    value = search,
                    onValueChange = { search = it },
                    label = { Text("Search District / Taluka / Village / PIN") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                LazyColumn(
                    modifier = Modifier.heightIn(max = 310.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(filtered, key = { it.id }) { loc ->
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(8.dp)) {
                                Text("${loc.village} (${loc.villageGu.ifBlank { loc.village }})", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodySmall)
                                Text("Taluka: ${loc.taluka} • District: ${loc.district} • PIN: ${loc.pinCode.ifBlank { "-" }}", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close") } }
    )

    if (showAdd) {
        AddLocationDialog(
            onDismiss = { showAdd = false },
            onSave = { loc ->
                viewModel.saveLocation(loc) { showAdd = false }
            }
        )
    }
}

@Composable
fun BankDirectoryManagerDialog(
    banks: List<BankBranchEntity>,
    viewModel: KrushidhanViewModel,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var search by remember { mutableStateOf("") }
    var editingBank by remember { mutableStateOf<BankBranchEntity?>(null) }
    var showAddNew by remember { mutableStateOf(false) }

    val rbiPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) viewModel.importBanksFromUri(context, uri)
    }

    val invalidIfscCount = remember(banks) { banks.count { !GujaratSeedData.isValidIfsc(it.ifsc) } }
    val filtered = remember(banks, search) {
        val q = search.trim().lowercase()
        if (q.isEmpty()) banks.take(80)
        else banks.filter {
            it.ifsc.lowercase().contains(q) ||
                it.bankName.lowercase().contains(q) ||
                it.branchName.lowercase().contains(q) ||
                it.district.lowercase().contains(q)
        }.take(80)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Gujarat Bank & IFSC DB (${banks.size})") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (invalidIfscCount > 0) {
                    Text("$invalidIfscCount invalid IFSC entries detected.", color = WarningAmber, style = MaterialTheme.typography.labelSmall)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { showAddNew = true }, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Add IFSC")
                    }
                    OutlinedButton(
                        onClick = { rbiPicker.launch(arrayOf("text/csv", "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet", "*/*")) },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.CloudUpload, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Import RBI")
                    }
                }
                OutlinedTextField(
                    value = search,
                    onValueChange = { search = it },
                    label = { Text("Search Bank Name / Branch / IFSC") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                LazyColumn(
                    modifier = Modifier.heightIn(max = 300.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(filtered, key = { it.ifsc }) { b ->
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.fillMaxWidth().clickable { editingBank = b }
                        ) {
                            Column(modifier = Modifier.padding(8.dp)) {
                                Text("${b.bankName} — ${b.branchName}", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodySmall)
                                Text("IFSC: ${b.ifsc} • ${b.district}", style = MaterialTheme.typography.labelSmall, color = ForestGreenDark)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close") } }
    )

    if (showAddNew || editingBank != null) {
        AddEditBankDialog(
            initialBank = editingBank,
            onDismiss = { showAddNew = false; editingBank = null },
            onSave = { bank ->
                viewModel.saveBankBranch(bank) {
                    showAddNew = false
                    editingBank = null
                }
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StaffRbacManagerDialog(
    staffList: List<StaffEntity>,
    activeStaff: StaffEntity,
    canManage: Boolean,
    viewModel: KrushidhanViewModel,
    onDismiss: () -> Unit
) {
    var showAddStaff by remember { mutableStateOf(false) }
    var pinPromptTarget by remember { mutableStateOf<StaffEntity?>(null) }
    var pinInput by remember { mutableStateOf("") }
    var pinError by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Staff Profiles & Role Access") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (canManage) {
                    OutlinedButton(onClick = { showAddStaff = true }, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Add Staff User")
                    }
                }
                LazyColumn(modifier = Modifier.heightIn(max = 310.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(staffList, key = { it.id }) { s ->
                        val isCurrent = s.id == activeStaff.id
                        Card(
                            modifier = Modifier.fillMaxWidth().clickable {
                                if (s.pinHash.isBlank()) {
                                    viewModel.setActiveStaff(s.id)
                                    viewModel.showMessage("Switched active staff to ${s.staffName} (${s.role})")
                                } else {
                                    pinPromptTarget = s
                                    pinInput = ""
                                    pinError = ""
                                }
                            },
                            colors = CardDefaults.cardColors(
                                containerColor = if (isCurrent) MaterialTheme.colorScheme.primaryContainer
                                else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                            )
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text(s.staffName, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
                                Text(
                                    "Role: ${s.role} ${if (isCurrent) "• ACTIVE" else "• Tap to switch"}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ForestGreenDark
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close") } }
    )

    val pinTarget = pinPromptTarget
    if (pinTarget != null) {
        AlertDialog(
            onDismissRequest = { pinPromptTarget = null },
            title = { Text("Enter Staff PIN (${pinTarget.staffName})") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(value = pinInput, onValueChange = { pinInput = it; pinError = "" }, label = { Text("4-6 digit PIN") }, singleLine = true)
                    if (pinError.isNotBlank()) Text(pinError, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.labelSmall)
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (CryptoManager.sha256(pinInput.trim()) == pinTarget.pinHash) {
                        viewModel.setActiveStaff(pinTarget.id)
                        pinPromptTarget = null
                    } else {
                        pinError = "Incorrect PIN."
                    }
                }) { Text("Unlock") }
            },
            dismissButton = { TextButton(onClick = { pinPromptTarget = null }) { Text("Cancel") } }
        )
    }

    if (showAddStaff) {
        var name by remember { mutableStateOf("") }
        var role by remember { mutableStateOf(StaffRole.DATA_ENTRY) }
        var pin by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddStaff = false },
            title = { Text("Add Staff Member") },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Staff Name*") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Text("Role", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        StaffRole.entries.forEach { r ->
                            FilterChip(selected = role == r, onClick = { role = r }, label = { Text(r.displayName) })
                        }
                    }
                    OutlinedTextField(value = pin, onValueChange = { pin = it.filter { c -> c.isDigit() }.take(6) }, label = { Text("Optional PIN (leave blank for none)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (name.isNotBlank()) {
                            viewModel.saveStaffMember(
                                StaffEntity(
                                    id = "staff_${UUID.randomUUID().toString().replace("-", "").take(10)}",
                                    staffName = name.trim(),
                                    role = role.name,
                                    pinHash = if (pin.isNotBlank()) CryptoManager.sha256(pin.trim()) else ""
                                )
                            )
                            showAddStaff = false
                        }
                    },
                    enabled = name.isNotBlank()
                ) { Text("Save Staff") }
            },
            dismissButton = { TextButton(onClick = { showAddStaff = false }) { Text("Cancel") } }
        )
    }
}

@Composable
fun ArchivedVaultDialog(
    archivedFarmers: List<FarmerEntity>,
    canPurge: Boolean,
    viewModel: KrushidhanViewModel,
    onDismiss: () -> Unit
) {
    var confirmPurgeTarget by remember { mutableStateOf<FarmerEntity?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Archived Farmers Vault (${archivedFarmers.size})") },
        text = {
            if (archivedFarmers.isEmpty()) {
                Text("No archived farmers. Active farmers are never accidentally deleted.")
            } else {
                LazyColumn(modifier = Modifier.heightIn(max = 350.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(archivedFarmers, key = { it.id }) { f ->
                        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))) {
                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("${f.fullName} (${f.farmerCode})", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodySmall)
                                Text("${f.village}, ${f.district} • Archived: ${f.archivedAt}", style = MaterialTheme.typography.labelSmall)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    AssistChip(
                                        onClick = { viewModel.restoreFarmer(f) },
                                        label = { Text("Restore") },
                                        leadingIcon = { Icon(Icons.Default.Restore, contentDescription = null, tint = LeafGreen, modifier = Modifier.size(16.dp)) }
                                    )
                                    if (canPurge) {
                                        AssistChip(
                                            onClick = { confirmPurgeTarget = f },
                                            label = { Text("Purge") },
                                            leadingIcon = { Icon(Icons.Default.DeleteForever, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(16.dp)) }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close") } }
    )

    val target = confirmPurgeTarget
    if (target != null) {
        AlertDialog(
            onDismissRequest = { confirmPurgeTarget = null },
            title = { Text("Permanently Purge Record?") },
            text = { Text("This will permanently erase archived record ${target.fullName} (${target.farmerCode}) and encrypted documents. This cannot be undone.") },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.purgeArchivedFarmer(target)
                        confirmPurgeTarget = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) { Text("Purge Forever") }
            },
            dismissButton = { TextButton(onClick = { confirmPurgeTarget = null }) { Text("Cancel") } }
        )
    }
}

@Composable
fun AuditLogsDialog(
    logs: List<AuditLogEntity>,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("System Audit Logs") },
        text = {
            LazyColumn(modifier = Modifier.heightIn(max = 380.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                if (logs.isEmpty()) {
                    item { Text("No audit events logged yet.") }
                } else {
                    items(logs.take(100), key = { it.id }) { log ->
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(8.dp)) {
                                Text("${log.action}: ${log.summary}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                                val dt = SimpleDateFormat("dd-MM-yyyy HH:mm", Locale.US).format(Date(log.timestampMillis))
                                Text("${log.staffName} (${log.staffRole}) • $dt", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close") } }
    )
}
