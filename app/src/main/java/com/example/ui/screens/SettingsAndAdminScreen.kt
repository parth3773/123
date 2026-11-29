package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.LocationCity
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.BuildConfig
import com.example.R
import com.example.core.auth.AuthHelper
import com.example.core.i18n.AppLanguage
import com.example.core.security.StaffRole
import com.example.ui.KrushidhanViewModel
import com.example.ui.theme.ForestGreenDark
import com.example.ui.theme.HarvestGold
import com.example.ui.theme.LeafGreen
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsAndAdminScreen(
    viewModel: KrushidhanViewModel,
    onSignedOut: () -> Unit,
    onOpenAiBot: (String) -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }

    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val strings by viewModel.uiStrings.collectAsStateWithLifecycle()
    val perms by viewModel.permissions.collectAsStateWithLifecycle()
    val activeStaff by viewModel.activeStaff.collectAsStateWithLifecycle()
    val staffList by viewModel.staffList.collectAsStateWithLifecycle()
    val allLocations by viewModel.allLocations.collectAsStateWithLifecycle()
    val allBanks by viewModel.allBanks.collectAsStateWithLifecycle()
    val archivedFarmers by viewModel.archivedFarmers.collectAsStateWithLifecycle()
    val auditLogs by viewModel.auditLogs.collectAsStateWithLifecycle()
    val backups by viewModel.backups.collectAsStateWithLifecycle()
    val cloudBackups by viewModel.cloudBackups.collectAsStateWithLifecycle()

    var showFieldSettings by remember { mutableStateOf(false) }
    var showLocationManager by remember { mutableStateOf(false) }
    var showBankManager by remember { mutableStateOf(false) }
    var showStaffManager by remember { mutableStateOf(false) }
    var showArchivedVault by remember { mutableStateOf(false) }
    var showAuditLogs by remember { mutableStateOf(false) }

    var waPhoneId by remember(settings.whatsappPhoneNumberId) { mutableStateOf(settings.whatsappPhoneNumberId) }
    var waToken by remember(settings.whatsappAccessToken) { mutableStateOf(settings.whatsappAccessToken) }
    var waTemplate by remember(settings.whatsappTemplateName) { mutableStateOf(settings.whatsappTemplateName) }
    var backupLabel by remember { mutableStateOf("Manual Backup") }

    LaunchedEffect(Unit) {
        viewModel.refreshCloudBackups()
    }

    val restoreFilePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) viewModel.restoreBackupFromUri(context, uri)
    }

    val currentGoogleUser = Firebase.auth.currentUser
    val activeRole = StaffRole.fromString(activeStaff.role)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Language, Theme & Account
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("App Language & Appearance", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AppLanguage.entries.forEach { lang ->
                            FilterChip(
                                selected = settings.language == lang,
                                onClick = { viewModel.setLanguage(lang) },
                                label = { Text(lang.label) },
                                modifier = Modifier.testTag("lang_chip_${lang.code}")
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Dark Theme", style = MaterialTheme.typography.bodyMedium)
                        Switch(checked = settings.darkTheme, onCheckedChange = { viewModel.setDarkTheme(it) })
                    }

                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text(currentGoogleUser?.displayName ?: "Google Account", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
                            Text(currentGoogleUser?.email ?: currentGoogleUser?.uid.orEmpty(), style = MaterialTheme.typography.labelSmall)
                            if (settings.lastSyncMillis > 0L) {
                                val dt = SimpleDateFormat("dd-MM-yyyy HH:mm", Locale.US).format(Date(settings.lastSyncMillis))
                                Text("Last Cloud Sync: $dt", style = MaterialTheme.typography.labelSmall, color = LeafGreen)
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { viewModel.syncCloudNow() }, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Default.CloudSync, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(strings.syncNow)
                        }
                        OutlinedButton(
                            onClick = {
                                AuthHelper.signOut(credentialManager, scope) {
                                    onSignedOut()
                                }
                            },
                            modifier = Modifier.weight(1f).testTag("sign_out_button")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(strings.signOut)
                        }
                    }
                }
            }
        }

        // 2. Admin Directories, RBAC & Field Governance
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Admin Directories & Access Control", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)

                    SettingsNavRow(
                        title = "Active Staff Role: ${activeStaff.staffName} (${activeRole.displayName})",
                        subtitle = "Switch user role (Super Admin, Admin, Manager, Data Entry, Viewer) or add staff",
                        icon = Icons.Default.AdminPanelSettings,
                        testTag = "btn_staff_rbac"
                    ) { showStaffManager = true }

                    if (perms.canManageSettings) {
                        SettingsNavRow(
                            title = "Form Field Requirements & Custom Fields",
                            subtitle = "Configure Mandatory / Optional / Hidden fields & custom columns",
                            icon = Icons.Default.Tune,
                            testTag = "btn_field_settings"
                        ) { showFieldSettings = true }
                    }

                    SettingsNavRow(
                        title = "Gujarat Location Database (${allLocations.size} Villages)",
                        subtitle = "All 33 Gujarat districts, talukas, PIN codes + CSV/XLSX import",
                        icon = Icons.Default.LocationCity,
                        testTag = "btn_location_db"
                    ) { showLocationManager = true }

                    SettingsNavRow(
                        title = "Verified Gujarat Bank & IFSC Directory (${allBanks.size})",
                        subtitle = "Search IFSCs, add branches manually, or import RBI CSV/XLSX dataset",
                        icon = Icons.Default.AccountBalance,
                        testTag = "btn_bank_db"
                    ) { showBankManager = true }

                    SettingsNavRow(
                        title = "Archived Farmers Vault (${archivedFarmers.size})",
                        subtitle = "Restore archived records or permanently purge (Admin confirmed)",
                        icon = Icons.Default.Archive,
                        testTag = "btn_archived_vault"
                    ) { showArchivedVault = true }

                    SettingsNavRow(
                        title = "System Audit Logs (${auditLogs.size})",
                        subtitle = "Tamper-evident trail of creates, edits, archives, exports, syncs",
                        icon = Icons.Default.History,
                        testTag = "btn_audit_logs"
                    ) { showAuditLogs = true }

                    SettingsNavRow(
                        title = "AI Kheti Photo & App Help Bot (ગુજરાતી)",
                        subtitle = "Upload crop/fasal photos for Gujarati guidance or ask app help questions",
                        icon = Icons.Default.SmartToy,
                        testTag = "btn_ai_bot_settings"
                    ) { onOpenAiBot("farming") }
                }
            }
        }

        // 3. Backup & Recovery Center
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Backup, contentDescription = null, tint = ForestGreenDark)
                        Spacer(Modifier.width(8.dp))
                        Text(strings.backupRestore, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }

                    Text("Auto-Backup Schedule", style = MaterialTheme.typography.labelMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(0 to "Manual", 12 to "12h", 24 to "24h", 168 to "Weekly").forEach { (hrs, lbl) ->
                            FilterChip(
                                selected = settings.autoBackupIntervalHours == hrs,
                                onClick = { viewModel.setAutoBackupHours(hrs) },
                                label = { Text(lbl) }
                            )
                        }
                    }

                    OutlinedTextField(
                        value = backupLabel,
                        onValueChange = { backupLabel = it },
                        label = { Text("Backup Snapshot Label") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { viewModel.createBackup(context, backupLabel.ifBlank { "Manual Backup" }, uploadToCloud = true, shareAfter = false) },
                            enabled = perms.canManageSettings,
                            modifier = Modifier.weight(1f).testTag("btn_create_backup"),
                            colors = ButtonDefaults.buttonColors(containerColor = ForestGreenDark)
                        ) {
                            Text("Backup Now")
                        }
                        OutlinedButton(
                            onClick = { viewModel.createBackup(context, backupLabel.ifBlank { "Shared Backup" }, uploadToCloud = false, shareAfter = true) },
                            enabled = perms.canManageSettings,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Export File")
                        }
                    }

                    OutlinedButton(
                        onClick = { restoreFilePicker.launch(arrayOf("application/json", "*/*")) },
                        enabled = perms.canManageSettings,
                        modifier = Modifier.fillMaxWidth().testTag("btn_restore_from_file")
                    ) {
                        Icon(Icons.Default.Restore, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Restore Farmers from Backup JSON File")
                    }

                    if (backups.isNotEmpty()) {
                        Text("Recent Device Backups", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                        backups.take(4).forEach { b ->
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("${b.label} (${b.farmerCount} farmers)", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                                        val dt = SimpleDateFormat("dd-MM-yyyy HH:mm", Locale.US).format(Date(b.timestampMillis))
                                        Text("$dt ${if (b.isCloudSynced) "• Cloud Synced" else ""}", style = MaterialTheme.typography.labelSmall)
                                    }
                                    AssistChip(onClick = { viewModel.restoreFromLocalBackupFile(b) }, label = { Text("Restore") })
                                }
                            }
                        }
                    }

                    if (cloudBackups.isNotEmpty()) {
                        Text("Cloud Backup Snapshots", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                        cloudBackups.take(4).forEach { cb ->
                            Surface(
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("${cb.label} (${cb.farmerCount} farmers)", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                                        Text("By ${cb.createdBy}", style = MaterialTheme.typography.labelSmall)
                                    }
                                    AssistChip(
                                        onClick = { viewModel.restoreFromCloudBackup(cb) },
                                        label = { Text("Restore") },
                                        leadingIcon = { Icon(Icons.Default.CloudDownload, contentDescription = null, modifier = Modifier.size(15.dp)) }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 4. Official WhatsApp Business Cloud API Credentials (Encrypted in DataStore)
        if (perms.canManageSettings) {
            item {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.AutoMirrored.Filled.Chat, contentDescription = null, tint = ForestGreenDark)
                            Spacer(Modifier.width(8.dp))
                            Text("Official WhatsApp Business Cloud API", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        }
                        Text(
                            "Optional: Enter Meta Cloud API Phone Number ID & Permanent Access Token (encrypted locally via AES-256) to automate bulk campaigns.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        OutlinedTextField(value = waPhoneId, onValueChange = { waPhoneId = it }, label = { Text("Meta Phone Number ID") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(
                            value = waToken,
                            onValueChange = { waToken = it },
                            label = { Text("Meta Graph Access Token") },
                            visualTransformation = PasswordVisualTransformation(),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(value = waTemplate, onValueChange = { waTemplate = it }, label = { Text("Approved Template Name (optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        Button(
                            onClick = { viewModel.saveWhatsappCredentials(waPhoneId, waToken, waTemplate) },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Save WhatsApp API Config")
                        }
                    }
                }
            }
        }

        // 5. About Developer Profile Card (Visible to all staff)
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                modifier = Modifier.testTag("developer_profile_card")
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Code, contentDescription = null, tint = ForestGreenDark)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "App Developer",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f),
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, HarvestGold.copy(alpha = 0.6f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Surface(
                                shape = CircleShape,
                                border = BorderStroke(2.5.dp, HarvestGold),
                                shadowElevation = 4.dp,
                                modifier = Modifier.size(84.dp)
                            ) {
                                Image(
                                    painter = painterResource(id = R.drawable.img_developer_parth_patel),
                                    contentDescription = "Developer Parth Patel Photo",
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .clip(CircleShape),
                                    contentScale = ContentScale.Crop
                                )
                            }

                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = "PARTH PATEL",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = ForestGreenDark
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Icon(
                                        imageVector = Icons.Default.Verified,
                                        contentDescription = "Verified Developer",
                                        tint = LeafGreen,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Text(
                                    text = "App Creator & Lead Android Developer",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = strings.companyName,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Surface(
                                    color = ForestGreenDark,
                                    shape = RoundedCornerShape(6.dp)
                                ) {
                                    Text(
                                        text = "KRUSHIDHAN v${BuildConfig.VERSION_NAME}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(24.dp)) }
    }

    if (showFieldSettings) {
        FieldSettingsDialog(settings = settings, viewModel = viewModel) { showFieldSettings = false }
    }
    if (showLocationManager) {
        GujaratLocationsManagerDialog(locations = allLocations, viewModel = viewModel) { showLocationManager = false }
    }
    if (showBankManager) {
        BankDirectoryManagerDialog(banks = allBanks, viewModel = viewModel) { showBankManager = false }
    }
    if (showStaffManager) {
        StaffRbacManagerDialog(
            staffList = staffList,
            activeStaff = activeStaff,
            canManage = perms.canManageSettings,
            viewModel = viewModel
        ) { showStaffManager = false }
    }
    if (showArchivedVault) {
        ArchivedVaultDialog(
            archivedFarmers = archivedFarmers,
            canPurge = activeRole == StaffRole.SUPER_ADMIN || activeRole == StaffRole.ADMIN,
            viewModel = viewModel
        ) { showArchivedVault = false }
    }
    if (showAuditLogs) {
        AuditLogsDialog(logs = auditLogs) { showAuditLogs = false }
    }
}

@Composable
private fun SettingsNavRow(
    title: String,
    subtitle: String,
    icon: ImageVector,
    testTag: String,
    onClick: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag)
            .clickable { onClick() }
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(icon, contentDescription = null, tint = ForestGreenDark)
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                Text(subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}
