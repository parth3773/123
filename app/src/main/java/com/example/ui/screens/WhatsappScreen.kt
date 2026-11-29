package com.example.ui.screens

import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.FarmerEntity
import com.example.data.whatsapp.BulkDispatchResult
import com.example.data.whatsapp.WhatsappService
import com.example.ui.KrushidhanViewModel
import com.example.ui.theme.ForestGreenDark
import com.example.ui.theme.LeafGreen
import com.example.ui.theme.WarningAmber
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class WaTargetMode(val label: String) {
    ALL("All Farmers"),
    SELECTED("Selected"),
    VILLAGE("Village"),
    TALUKA("Taluka"),
    DISTRICT("District"),
    MANUAL("Manual Numbers")
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WhatsappScreen(
    viewModel: KrushidhanViewModel,
    onOpenSettingsForApi: () -> Unit
) {
    val context = LocalContext.current
    val farmers by viewModel.activeFarmers.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val perms by viewModel.permissions.collectAsStateWithLifecycle()
    val logs by viewModel.whatsappLogs.collectAsStateWithLifecycle()
    val selectedBulkIds by viewModel.selectedFarmerIdsForAction.collectAsStateWithLifecycle()

    var targetMode by remember { mutableStateOf(if (selectedBulkIds.isNotEmpty()) WaTargetMode.SELECTED else WaTargetMode.ALL) }
    var dist by remember { mutableStateOf("") }
    var tal by remember { mutableStateOf("") }
    var vil by remember { mutableStateOf("") }
    var manualNumbers by remember { mutableStateOf("") }
    var excludedIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var showMissingMobileDialog by remember { mutableStateOf(false) }

    var messageText by remember {
        mutableStateOf(
            "નમસ્તે {FarmerName} ({FarmerCode}),\nKRUSHIDHAN PRODUCER COMPANY LIMITED તરફથી આપના ગામ {VillageName}, તા. {Taluka} માટે મહત્વપૂર્ણ સૂચના."
        )
    }

    var isSendingApi by remember { mutableStateOf(false) }
    var dispatchReport by remember { mutableStateOf<BulkDispatchResult?>(null) }
    var directQueueIdx by remember { mutableIntStateOf(-1) }

    val districts = remember(farmers) { farmers.map { it.district }.filter { it.isNotBlank() }.distinct().sorted() }
    val talukas = remember(farmers, dist) {
        farmers.filter { dist.isBlank() || it.district == dist }.map { it.taluka }.filter { it.isNotBlank() }.distinct().sorted()
    }
    val villages = remember(farmers, tal) {
        farmers.filter { tal.isBlank() || it.taluka == tal }.map { it.village }.filter { it.isNotBlank() }.distinct().sorted()
    }

    val scopedFarmers = remember(farmers, targetMode, selectedBulkIds, dist, tal, vil, manualNumbers) {
        when (targetMode) {
            WaTargetMode.ALL -> farmers
            WaTargetMode.SELECTED -> farmers.filter { selectedBulkIds.contains(it.id) }
            WaTargetMode.DISTRICT -> farmers.filter { dist.isBlank() || it.district == dist }
            WaTargetMode.TALUKA -> farmers.filter { (dist.isBlank() || it.district == dist) && (tal.isBlank() || it.taluka == tal) }
            WaTargetMode.VILLAGE -> farmers.filter {
                (dist.isBlank() || it.district == dist) && (tal.isBlank() || it.taluka == tal) && (vil.isBlank() || it.village == vil)
            }
            WaTargetMode.MANUAL -> manualNumbers.split(",", "\n", ";")
                .map { it.filter { ch -> ch.isDigit() }.takeLast(10) }
                .filter { it.length >= 10 }
                .distinct()
                .mapIndexed { idx, num ->
                    FarmerEntity(
                        id = "manual_$idx",
                        farmerCode = "MANUAL-${idx + 1}",
                        fullName = "Farmer ($num)",
                        mobile = num,
                        whatsappNumber = num
                    )
                }
        }
    }

    val missingMobileFarmers = remember(scopedFarmers) {
        scopedFarmers.filter {
            val raw = it.whatsappNumber.ifBlank { it.mobile }.filter { ch -> ch.isDigit() }
            raw.length < 10
        }
    }

    val validRecipients = remember(scopedFarmers, excludedIds) {
        scopedFarmers.filter { f ->
            val raw = f.whatsappNumber.ifBlank { f.mobile }.filter { ch -> ch.isDigit() }
            raw.length >= 10 && !excludedIds.contains(f.id)
        }
    }

    val apiConfigured = settings.whatsappPhoneNumberId.isNotBlank() && settings.whatsappAccessToken.isNotBlank()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("1. Target Farmers", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        WaTargetMode.entries.forEach { m ->
                            FilterChip(
                                selected = targetMode == m,
                                onClick = { targetMode = m; directQueueIdx = -1 },
                                label = { Text(if (m == WaTargetMode.SELECTED) "Selected (${selectedBulkIds.size})" else m.label) }
                            )
                        }
                    }

                    if (targetMode in setOf(WaTargetMode.DISTRICT, WaTargetMode.TALUKA, WaTargetMode.VILLAGE)) {
                        SimpleFilterDropdown("District", dist, listOf("") + districts) { dist = it; tal = ""; vil = "" }
                        if (targetMode != WaTargetMode.DISTRICT) {
                            SimpleFilterDropdown("Taluka", tal, listOf("") + talukas) { tal = it; vil = "" }
                        }
                        if (targetMode == WaTargetMode.VILLAGE) {
                            SimpleFilterDropdown("Village", vil, listOf("") + villages) { vil = it }
                        }
                    }

                    if (targetMode == WaTargetMode.MANUAL) {
                        OutlinedTextField(
                            value = manualNumbers,
                            onValueChange = { manualNumbers = it },
                            label = { Text("Enter 10-digit mobile numbers (comma or newline separated)") },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "Valid Recipients: ${validRecipients.size}",
                            style = MaterialTheme.typography.labelLarge,
                            color = ForestGreenDark,
                            fontWeight = FontWeight.Bold
                        )
                        if (missingMobileFarmers.isNotEmpty()) {
                            AssistChip(
                                onClick = { showMissingMobileDialog = true },
                                label = { Text("${missingMobileFarmers.size} Missing Mobile") },
                                leadingIcon = { Icon(Icons.Default.WarningAmber, contentDescription = null, tint = WarningAmber, modifier = Modifier.size(16.dp)) }
                            )
                        }
                    }
                }
            }
        }

        // Personalized Message Composer
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("2. Personalized Message", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        AssistChip(
                            onClick = {
                                messageText = "નમસ્તે {FarmerName} ({FarmerCode}),\nતા. {Taluka}, જિ. {District} ના {VillageName} ગામના સભાસદ ખેડૂત મિત્ર, KRUSHIDHAN PRODUCER COMPANY LIMITED ની ગ્રામ સભામાં હાજર રહેવા વિનંતી."
                            },
                            label = { Text("GU: Meeting") }
                        )
                        AssistChip(
                            onClick = {
                                messageText = "નમસ્તે {FarmerName}, આપના બેંક/આધાર KYC દસ્તાવેજો અપડેટ કરવા માટે કૃપા કરીને ગામ {VillageName} ખાતે સંપર્ક કરો. ({FarmerCode})"
                            },
                            label = { Text("GU: KYC Alert") }
                        )
                        AssistChip(
                            onClick = {
                                messageText = "नमस्ते {FarmerName} ({FarmerCode}), गांव {VillageName}, तालुका {Taluka}। कृषिधन प्रोड्यूसर कंपनी की महत्वपूर्ण सूचना।"
                            },
                            label = { Text("HI: Notice") }
                        )
                        AssistChip(
                            onClick = {
                                messageText = "Dear {FarmerName} ({FarmerCode}), {VillageName} ({District}) — Important update from KRUSHIDHAN PRODUCER COMPANY LIMITED."
                            },
                            label = { Text("EN: Update") }
                        )
                    }

                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("{FarmerName}", "{VillageName}", "{Taluka}", "{District}", "{FarmerCode}").forEach { tag ->
                            AssistChip(
                                onClick = { messageText += " $tag" },
                                label = { Text(tag) }
                            )
                        }
                    }

                    OutlinedTextField(
                        value = messageText,
                        onValueChange = { messageText = it },
                        label = { Text("Message Template") },
                        minLines = 3,
                        modifier = Modifier.fillMaxWidth().testTag("whatsapp_message_input")
                    )

                    val sample = validRecipients.firstOrNull()
                    if (sample != null) {
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text("Preview (${sample.fullName}):", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                Text(WhatsappService.personalizeMessage(messageText, sample), style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            }
        }

        // Dispatch Controls
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("3. Send Messages", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)

                    // Direct WhatsApp Launch & Queue
                    Button(
                        onClick = {
                            if (validRecipients.isEmpty()) return@Button
                            if (validRecipients.size == 1) {
                                val f = validRecipients.first()
                                val msg = WhatsappService.personalizeMessage(messageText, f)
                                WhatsappService.openWhatsAppDirect(context, f.whatsappNumber.ifBlank { f.mobile }, msg)
                                viewModel.logDirectWhatsappLaunch(1, msg, targetMode.label)
                            } else {
                                directQueueIdx = 0
                                val f = validRecipients[0]
                                val msg = WhatsappService.personalizeMessage(messageText, f)
                                WhatsappService.openWhatsAppDirect(context, f.whatsappNumber.ifBlank { f.mobile }, msg)
                                viewModel.logDirectWhatsappLaunch(validRecipients.size, messageText, "${targetMode.label} Queue")
                            }
                        },
                        enabled = perms.canSendWhatsapp && validRecipients.isNotEmpty() && messageText.isNotBlank(),
                        modifier = Modifier.fillMaxWidth().testTag("btn_send_whatsapp_direct"),
                        colors = ButtonDefaults.buttonColors(containerColor = LeafGreen)
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Chat, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            if (validRecipients.size <= 1) "Send via WhatsApp App"
                            else "Start Direct WhatsApp Queue (${validRecipients.size} farmers)"
                        )
                    }

                    if (directQueueIdx >= 0 && directQueueIdx < validRecipients.size) {
                        Surface(color = MaterialTheme.colorScheme.secondaryContainer, shape = RoundedCornerShape(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                val nextIdx = directQueueIdx + 1
                                Text(
                                    "Sent ${directQueueIdx + 1} / ${validRecipients.size}",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                if (nextIdx < validRecipients.size) {
                                    Button(onClick = {
                                        directQueueIdx = nextIdx
                                        val f = validRecipients[nextIdx]
                                        WhatsappService.openWhatsAppDirect(
                                            context,
                                            f.whatsappNumber.ifBlank { f.mobile },
                                            WhatsappService.personalizeMessage(messageText, f)
                                        )
                                    }) {
                                        Text("Next: ${validRecipients[nextIdx].fullName.take(14)}")
                                    }
                                } else {
                                    Text("Queue Complete", color = ForestGreenDark, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }

                    // Official Meta WhatsApp Business Cloud API
                    if (apiConfigured) {
                        OutlinedButton(
                            onClick = {
                                isSendingApi = true
                                viewModel.sendBulkWhatsappApi(
                                    recipients = validRecipients,
                                    messageTemplate = messageText,
                                    filterSummary = targetMode.label
                                ) { res ->
                                    isSendingApi = false
                                    dispatchReport = res
                                }
                            },
                            enabled = perms.canSendWhatsapp && validRecipients.isNotEmpty() && !isSendingApi,
                            modifier = Modifier.fillMaxWidth().testTag("btn_send_whatsapp_api")
                        ) {
                            if (isSendingApi) CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                            else Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Bulk Dispatch via Official WhatsApp Business Cloud API")
                        }
                    } else {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth().clickable { onOpenSettingsForApi() }
                        ) {
                            Text(
                                text = "Official Meta WhatsApp Business Cloud API is not configured. Tap here to add Phone Number ID & Token in Settings for automated bulk dispatch.",
                                style = MaterialTheme.typography.labelSmall,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }
                }
            }
        }

        // Recipient checklist preview
        if (scopedFarmers.isNotEmpty()) {
            item {
                Text("Recipients Checklist (${validRecipients.size}/${scopedFarmers.size})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            }
            items(scopedFarmers.take(40), key = { it.id }) { f ->
                val rawPhone = f.whatsappNumber.ifBlank { f.mobile }
                val hasValid = rawPhone.filter { it.isDigit() }.length >= 10
                val checked = hasValid && !excludedIds.contains(f.id)
                Surface(color = MaterialTheme.colorScheme.surface, shape = RoundedCornerShape(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = checked,
                            enabled = hasValid,
                            onCheckedChange = { isChecked ->
                                excludedIds = if (isChecked) excludedIds - f.id else excludedIds + f.id
                            }
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${f.fullName} (${f.farmerCode})", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                            Text(
                                if (hasValid) "$rawPhone • ${f.village}" else "Missing valid mobile (${f.village})",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (hasValid) MaterialTheme.colorScheme.onSurfaceVariant else WarningAmber
                            )
                        }
                    }
                }
            }
        }

        // Message History & Delivery Reports
        if (logs.isNotEmpty()) {
            item {
                Spacer(Modifier.height(4.dp))
                Text("Campaign Delivery History", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
            items(logs.take(20), key = { it.id }) { log ->
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(log.channel, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = ForestGreenDark)
                            Text(log.status, style = MaterialTheme.typography.labelSmall, color = if (log.failedCount == 0) LeafGreen else WarningAmber)
                        }
                        Text("Delivered: ${log.deliveredCount} / ${log.recipientCount}  •  Failed: ${log.failedCount}", style = MaterialTheme.typography.labelSmall)
                        Text(log.messagePreview, style = MaterialTheme.typography.bodySmall, maxLines = 2)
                        if (log.failedDetails.isNotBlank()) {
                            Text(log.failedDetails, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error)
                        }
                        val dt = SimpleDateFormat("dd-MM-yyyy HH:mm", Locale.US).format(Date(log.timestampMillis))
                        Text("By ${log.staffName} • $dt", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }

    if (showMissingMobileDialog) {
        AlertDialog(
            onDismissRequest = { showMissingMobileDialog = false },
            title = { Text("Farmers Missing Mobile Number") },
            text = {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(missingMobileFarmers, key = { it.id }) { f ->
                        Text("• ${f.fullName} (${f.farmerCode}) — ${f.village}", style = MaterialTheme.typography.bodySmall)
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showMissingMobileDialog = false }) { Text("Close") } }
        )
    }

    val rpt = dispatchReport
    if (rpt != null) {
        AlertDialog(
            onDismissRequest = { dispatchReport = null },
            title = { Text("WhatsApp API Delivery Report") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Attempted: ${rpt.totalAttempted}")
                    Text("Delivered: ${rpt.deliveredCount}", color = LeafGreen, fontWeight = FontWeight.Bold)
                    Text("Failed: ${rpt.failedCount}", color = if (rpt.failedCount > 0) MaterialTheme.colorScheme.error else Color.Unspecified)
                    if (rpt.failedDetails.isNotEmpty()) {
                        Spacer(Modifier.height(4.dp))
                        rpt.failedDetails.take(8).forEach {
                            Text("• $it", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { dispatchReport = null }) { Text("Done") } }
        )
    }
}
