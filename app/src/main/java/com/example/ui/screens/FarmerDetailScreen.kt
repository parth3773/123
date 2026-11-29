package com.example.ui.screens

import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Agriculture
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.SatelliteAlt
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarOutline
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.core.location.LocationHelper
import com.example.core.security.CryptoManager
import com.example.data.export.QrGenerator
import com.example.data.local.AuditLogEntity
import com.example.data.local.FarmerEntity
import com.example.data.local.FarmerPlotEntity
import com.example.data.local.ReminderEntity
import com.example.data.whatsapp.WhatsappService
import com.example.ui.KrushidhanViewModel
import com.example.ui.theme.ForestGreenDark
import com.example.ui.theme.HarvestGold
import com.example.ui.theme.LeafGreen
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.WarningAmber
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun FarmerDetailScreen(
    viewModel: KrushidhanViewModel,
    farmerId: String,
    onBack: () -> Unit,
    onEditFarmer: (String) -> Unit,
    onAddPlot: (String) -> Unit,
    onEditPlot: (String, String) -> Unit,
    onAskAiForPlot: (FarmerEntity, FarmerPlotEntity) -> Unit = { _, _ -> }
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    val strings by viewModel.uiStrings.collectAsStateWithLifecycle()
    val farmer by remember(farmerId) { viewModel.observeFarmer(farmerId) }
        .collectAsStateWithLifecycle(initialValue = null)
    val plots by remember(farmerId) { viewModel.observeFarmerPlots(farmerId) }
        .collectAsStateWithLifecycle(initialValue = emptyList())
    val logs by remember(farmerId) { viewModel.observeFarmerLogs(farmerId) }
        .collectAsStateWithLifecycle(initialValue = emptyList())
    val reminders by viewModel.reminders.collectAsStateWithLifecycle()
    val perms by viewModel.permissions.collectAsStateWithLifecycle()

    var revealSensitive by remember { mutableStateOf(false) }
    var showDocsDialog by remember { mutableStateOf(false) }
    var showHistoryDialog by remember { mutableStateOf(false) }
    var showArchiveConfirm by remember { mutableStateOf(false) }
    var showAddReminder by remember { mutableStateOf(false) }
    var showQrDialog by remember { mutableStateOf(false) }
    var plotToDelete by remember { mutableStateOf<FarmerPlotEntity?>(null) }

    LaunchedEffect(farmerId) {
        viewModel.markFarmerViewed(farmerId)
    }

    val current = farmer
    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            color = Color.White,
                            shape = CircleShape,
                            modifier = Modifier.size(34.dp)
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.ic_krushidhan_emblem),
                                contentDescription = "KRUSHIDHAN Logo",
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(2.dp),
                                contentScale = ContentScale.Fit
                            )
                        }
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text(current?.fullName ?: "Farmer Profile", fontWeight = FontWeight.Bold, maxLines = 1)
                            if (current != null) {
                                Text("KRUSHIDHAN • ${current.farmerCode}", style = MaterialTheme.typography.labelSmall, fontFamily = MonoFontFamily)
                            }
                        }
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("detail_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    if (current != null) {
                        IconButton(onClick = { viewModel.toggleFavorite(current) }) {
                            Icon(
                                imageVector = if (current.favorite) Icons.Default.Star else Icons.Default.StarOutline,
                                contentDescription = "Favorite",
                                tint = if (current.favorite) HarvestGold else Color.White
                            )
                        }
                        if (perms.canEditFarmer) {
                            IconButton(
                                onClick = { onEditFarmer(current.id) },
                                modifier = Modifier.testTag("detail_edit_button")
                            ) {
                                Icon(Icons.Default.Edit, contentDescription = "Edit Farmer", tint = Color.White)
                            }
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = ForestGreenDark,
                    titleContentColor = Color.White,
                    navigationIconContentColor = Color.White
                )
            )
        }
    ) { innerPadding ->
        if (current == null) {
            Box(modifier = Modifier.fillMaxSize().padding(innerPadding), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
            return@Scaffold
        }

        val photoBitmap = remember(current.photoDocId) {
            CryptoManager.decryptFileBytes(context, current.photoDocId)?.let {
                BitmapFactory.decodeByteArray(it, 0, it.size)
            }
        }
        val qrBitmap = remember(current.farmerCode, current.fullName, current.mobile, current.village) {
            val payload = "KRUSHIDHAN|${current.farmerCode}|${current.fullName}|${current.village}|${current.taluka}|${current.district}|${current.mobile}"
            QrGenerator.generateQrBitmap(payload, 280)
        }
        val farmerReminders = remember(reminders, current.id) {
            reminders.filter { it.farmerId == current.id }
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Hero Profile & QR Card
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            if (photoBitmap != null) {
                                Image(
                                    bitmap = photoBitmap.asImageBitmap(),
                                    contentDescription = "Farmer Photo",
                                    modifier = Modifier.size(72.dp).clip(CircleShape),
                                    contentScale = ContentScale.Crop
                                )
                            } else {
                                Surface(color = ForestGreenDark, shape = CircleShape, modifier = Modifier.size(72.dp)) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = current.fullName.take(1).uppercase().ifBlank { "K" },
                                            style = MaterialTheme.typography.headlineMedium,
                                            color = Color.White,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(current.fullName, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                                if (current.fatherName.isNotBlank() || current.surname.isNotBlank()) {
                                    Text(
                                        "S/O ${current.fatherName} ${current.surname}".trim(),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.LocationOn, contentDescription = null, modifier = Modifier.size(15.dp), tint = LeafGreen)
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        "${current.village}, ${current.taluka}, ${current.district}",
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Surface(color = MaterialTheme.colorScheme.primaryContainer, shape = RoundedCornerShape(6.dp)) {
                                        Text(
                                            text = if (current.archived) "ARCHIVED" else "ACTIVE",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (current.archived) WarningAmber else ForestGreenDark,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                        )
                                    }
                                    Surface(color = MaterialTheme.colorScheme.surfaceVariant, shape = RoundedCornerShape(6.dp)) {
                                        Text(
                                            text = "Sync: ${current.syncStatus}",
                                            style = MaterialTheme.typography.labelSmall,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }
                            if (qrBitmap != null) {
                                IconButton(onClick = { showQrDialog = true }, modifier = Modifier.size(56.dp)) {
                                    Image(
                                        bitmap = qrBitmap.asImageBitmap(),
                                        contentDescription = "Farmer QR Code",
                                        modifier = Modifier.size(52.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // All 8 Profile Actions
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Farmer Actions", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            maxItemsInEachRow = 4,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            DetailActionBtn("Edit", Icons.Default.Edit, enabled = perms.canEditFarmer) {
                                onEditFarmer(current.id)
                            }
                            DetailActionBtn("Call", Icons.Default.Phone, enabled = current.mobile.isNotBlank()) {
                                val dial = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${current.mobile}"))
                                context.startActivity(dial)
                            }
                            DetailActionBtn("WhatsApp", Icons.AutoMirrored.Filled.Chat, enabled = current.whatsappNumber.isNotBlank() || current.mobile.isNotBlank()) {
                                val targetNum = current.whatsappNumber.ifBlank { current.mobile }
                                WhatsappService.openWhatsAppDirect(
                                    context,
                                    targetNum,
                                    "નમસ્તે ${current.fullName} (${current.farmerCode}), KRUSHIDHAN PRODUCER COMPANY LIMITED."
                                )
                            }
                            DetailActionBtn("Documents", Icons.Default.FolderOpen, enabled = true) {
                                showDocsDialog = true
                            }
                            DetailActionBtn("Download PDF", Icons.Default.PictureAsPdf, enabled = true) {
                                viewModel.generateAndPrintFarmerIdCard(
                                    context,
                                    current,
                                    includeSensitive = revealSensitive && perms.canViewAadhaarPan,
                                    printDirectly = false
                                )
                            }
                            DetailActionBtn("Print ID", Icons.Default.Print, enabled = true) {
                                viewModel.generateAndPrintFarmerIdCard(
                                    context,
                                    current,
                                    includeSensitive = revealSensitive && perms.canViewAadhaarPan,
                                    printDirectly = true
                                )
                            }
                            DetailActionBtn("History", Icons.Default.History, enabled = true) {
                                showHistoryDialog = true
                            }
                            DetailActionBtn(
                                label = "Land Plot",
                                icon = Icons.Default.SatelliteAlt,
                                enabled = perms.canEditFarmer,
                                testTag = "detail_add_land_plot_button"
                            ) {
                                onAddPlot(current.id)
                            }
                            DetailActionBtn(
                                label = if (current.archived) "Restore" else "Archive",
                                icon = if (current.archived) Icons.Default.Restore else Icons.Default.Archive,
                                enabled = perms.canArchiveDelete
                            ) {
                                showArchiveConfirm = true
                            }
                        }
                    }
                }
            }

            // Farmer Land Locations & Crops (Google Maps Satellite + GPS)
            item {
                DetailSectionCard(
                    title = "${strings.landLocationsCrops} (${plots.size})",
                    icon = Icons.Default.SatelliteAlt,
                    trailingAction = {
                        if (perms.canEditFarmer) {
                            AssistChip(
                                onClick = { onAddPlot(current.id) },
                                label = { Text("+ GPS / Map") },
                                leadingIcon = {
                                    Icon(Icons.Default.MyLocation, contentDescription = null, modifier = Modifier.size(16.dp))
                                },
                                modifier = Modifier.testTag("section_add_plot_chip")
                            )
                        }
                    }
                ) {
                    if (plots.isEmpty()) {
                        Text(
                            text = "No land plot registered yet. Capture GPS at the farm or drop a pin on Google Maps Satellite view to record which crop (fasal) is planted.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (perms.canEditFarmer) {
                            Spacer(Modifier.height(4.dp))
                            Button(
                                onClick = { onAddPlot(current.id) },
                                modifier = Modifier.fillMaxWidth().testTag("empty_add_plot_button"),
                                colors = ButtonDefaults.buttonColors(containerColor = ForestGreenDark)
                            ) {
                                Icon(Icons.Default.SatelliteAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Capture GPS / Pick on Satellite Map")
                            }
                        }
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            plots.forEach { plot ->
                                Surface(
                                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.28f),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = plot.plotName,
                                                    style = MaterialTheme.typography.titleSmall,
                                                    fontWeight = FontWeight.Bold
                                                )
                                                if (plot.surveyNumber.isNotBlank()) {
                                                    Text(
                                                        text = "Survey: ${plot.surveyNumber}",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                            }
                                            Surface(
                                                color = ForestGreenDark,
                                                shape = RoundedCornerShape(8.dp)
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Icon(
                                                        Icons.Default.Agriculture,
                                                        contentDescription = null,
                                                        tint = HarvestGold,
                                                        modifier = Modifier.size(14.dp)
                                                    )
                                                    Spacer(Modifier.width(4.dp))
                                                    Text(
                                                        text = plot.cropName,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = Color.White,
                                                        fontWeight = FontWeight.SemiBold
                                                    )
                                                }
                                            }
                                        }

                                        val areaSummary = if (plot.areaValue > 0.0) "${plot.areaValue} ${plot.areaUnit}" else "Area N/A"
                                        Text(
                                            text = "${plot.season} • $areaSummary • Irrigation: ${plot.irrigationType}",
                                            style = MaterialTheme.typography.bodySmall
                                        )
                                        Text(
                                            text = "GPS: ${LocationHelper.formatCoordinates(plot.latitude, plot.longitude)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontFamily = MonoFontFamily,
                                            color = ForestGreenDark
                                        )
                                        if (plot.notes.isNotBlank()) {
                                            Text(
                                                text = plot.notes,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }

                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            OutlinedButton(
                                                onClick = {
                                                    LocationHelper.openInGoogleMaps(
                                                        context,
                                                        plot.latitude,
                                                        plot.longitude,
                                                        "${current.fullName} - ${plot.plotName} (${plot.cropName})"
                                                    )
                                                },
                                                modifier = Modifier.weight(1f),
                                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
                                            ) {
                                                Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(15.dp))
                                                Spacer(Modifier.width(4.dp))
                                                Text("Google Maps", maxLines = 1, style = MaterialTheme.typography.labelSmall)
                                            }
                                            if (perms.canEditFarmer) {
                                                FilledTonalButton(
                                                    onClick = { onEditPlot(current.id, plot.id) },
                                                    modifier = Modifier.weight(1f),
                                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
                                                ) {
                                                    Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(15.dp))
                                                    Spacer(Modifier.width(4.dp))
                                                    Text("Satellite Pin", maxLines = 1, style = MaterialTheme.typography.labelSmall)
                                                }
                                                IconButton(
                                                    onClick = { plotToDelete = plot },
                                                    modifier = Modifier.size(40.dp)
                                                ) {
                                                    Icon(
                                                        Icons.Default.Delete,
                                                        contentDescription = "Delete Land Plot",
                                                        tint = MaterialTheme.colorScheme.error
                                                    )
                                                }
                                            }
                                        }
                                        AssistChip(
                                            onClick = { onAskAiForPlot(current, plot) },
                                            label = { Text("Ask AI Crop Doctor (ગુજરાતી)") },
                                            leadingIcon = {
                                                Icon(
                                                    Icons.Default.SmartToy,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(16.dp),
                                                    tint = ForestGreenDark
                                                )
                                            },
                                            modifier = Modifier.testTag("plot_ask_ai_${plot.id}")
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Personal & Contact Details
            item {
                DetailSectionCard(title = "Personal & Address Details", icon = Icons.Default.Person) {
                    DetailRow("Farmer ID", current.farmerCode)
                    DetailRow("Registration Date", current.registrationDate)
                    DetailRow("Mobile", current.mobile.ifBlank { "-" })
                    DetailRow("Alternate Mobile", current.alternateMobile.ifBlank { "-" })
                    DetailRow("WhatsApp", current.whatsappNumber.ifBlank { "-" })
                    DetailRow("Gender / DOB", "${current.gender.ifBlank { "-" }} / ${current.dob.ifBlank { "-" }}")
                    DetailRow("Address", current.address.ifBlank { "-" })
                    DetailRow("PIN Code", current.pinCode.ifBlank { "-" })
                }
            }

            // Bank & KYC Sensitive Section (RBAC gated)
            item {
                val canRevealAny = perms.canViewBankDetails || perms.canViewAadhaarPan
                val accVal = if (revealSensitive && perms.canViewBankDetails) {
                    CryptoManager.decryptText(current.bankAccountEncrypted).ifBlank { current.bankAccountMasked }
                } else current.bankAccountMasked

                val aadhaarVal = if (revealSensitive && perms.canViewAadhaarPan) {
                    CryptoManager.decryptText(current.aadhaarEncrypted).ifBlank { current.aadhaarMasked }
                } else current.aadhaarMasked

                val panVal = if (revealSensitive && perms.canViewAadhaarPan) {
                    CryptoManager.decryptText(current.panEncrypted).ifBlank { current.panMasked }
                } else current.panMasked

                DetailSectionCard(
                    title = "Bank & KYC Information",
                    icon = Icons.Default.AccountBalance,
                    trailingAction = {
                        if (canRevealAny) {
                            AssistChip(
                                onClick = { revealSensitive = !revealSensitive },
                                label = { Text(if (revealSensitive) "Mask" else "Reveal") },
                                leadingIcon = {
                                    Icon(
                                        imageVector = if (revealSensitive) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            )
                        }
                    }
                ) {
                    DetailRow("Account Holder", current.accountHolderName.ifBlank { "-" })
                    DetailRow("Bank Account", accVal.ifBlank { "Not added" })
                    DetailRow("IFSC Code", current.ifscCode.ifBlank { "-" })
                    DetailRow("Bank Name", current.bankName.ifBlank { "-" })
                    DetailRow("Branch", current.branchName.ifBlank { "-" })
                    DetailRow("Account Type", current.accountType)
                    DetailRow("Aadhaar Number", aadhaarVal.ifBlank { "Not added" })
                    DetailRow("PAN Number", panVal.ifBlank { "Not added" })
                    if (!perms.canViewAadhaarPan) {
                        Text(
                            "Full Aadhaar/PAN reveal is restricted to Admin / Super Admin roles.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Documents Summary
            item {
                DetailSectionCard(
                    title = "Encrypted Documents",
                    icon = Icons.Default.Description,
                    trailingAction = {
                        AssistChip(onClick = { showDocsDialog = true }, label = { Text("Open Viewer") })
                    }
                ) {
                    DocStatusBadge("Farmer Photo", current.photoDocId.isNotBlank())
                    DocStatusBadge("Aadhaar Front", current.aadhaarFrontDocId.isNotBlank())
                    DocStatusBadge("Aadhaar Back", current.aadhaarBackDocId.isNotBlank())
                    DocStatusBadge("PAN Card", current.panDocId.isNotBlank())
                    DocStatusBadge("Bank Passbook / Cheque", current.passbookDocId.isNotBlank())
                    DocStatusBadge("Additional Document", current.additionalDocId.isNotBlank())
                }
            }

            // Notes & Farmer Reminders
            item {
                DetailSectionCard(
                    title = "Notes & Follow-up Reminders",
                    icon = Icons.Default.NotificationsActive,
                    trailingAction = {
                        AssistChip(
                            onClick = { showAddReminder = true },
                            label = { Text("Add") },
                            leadingIcon = { Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(15.dp)) }
                        )
                    }
                ) {
                    if (current.notes.isNotBlank()) {
                        Text("Notes: ${current.notes}", style = MaterialTheme.typography.bodyMedium)
                    }
                    if (farmerReminders.isEmpty()) {
                        Text(
                            "No reminders linked to this farmer.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        farmerReminders.forEach { r ->
                            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                Checkbox(checked = r.completed, onCheckedChange = { viewModel.toggleReminderDone(r) })
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(r.title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                                    if (r.notes.isNotBlank()) Text(r.notes, style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showDocsDialog && current != null) {
        EncryptedDocumentsViewerDialog(
            farmer = current,
            canShareSensitive = perms.canViewAadhaarPan,
            onShareDecrypted = { docTitle, bytes ->
                val isPdf = bytes.size >= 4 && bytes[0] == '%'.code.toByte() && bytes[1] == 'P'.code.toByte()
                val ext = if (isPdf) "pdf" else "jpg"
                val mime = if (isPdf) "application/pdf" else "image/jpeg"
                val tempDir = File(context.cacheDir, "shared_docs").apply { mkdirs() }
                val outFile = File(tempDir, "${current.farmerCode}_${docTitle.replace(" ", "_")}.$ext")
                outFile.writeBytes(bytes)
                viewModel.shareFile(context, outFile, mime)
            },
            onDismiss = { showDocsDialog = false }
        )
    }

    if (showHistoryDialog) {
        AlertDialog(
            onDismissRequest = { showHistoryDialog = false },
            title = { Text("Farmer Audit History") },
            text = {
                Column(
                    modifier = Modifier.heightIn(max = 360.dp).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (logs.isEmpty()) {
                        Text("No activity logs recorded yet.")
                    } else {
                        logs.forEach { log: AuditLogEntity ->
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Text(log.summary, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                                    val time = SimpleDateFormat("dd-MM-yyyy HH:mm", Locale.US).format(Date(log.timestampMillis))
                                    Text("${log.staffName} (${log.staffRole}) • $time", style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showHistoryDialog = false }) { Text("Close") } }
        )
    }

    if (showArchiveConfirm && current != null) {
        AlertDialog(
            onDismissRequest = { showArchiveConfirm = false },
            title = { Text(if (current.archived) "Restore Farmer Record?" else "Archive Farmer Record?") },
            text = {
                Text(
                    if (current.archived) {
                        "Restore ${current.fullName} (${current.farmerCode}) back to active farmers?"
                    } else {
                        "This safely archives ${current.fullName} (${current.farmerCode}) instead of permanently deleting data. You can restore anytime from Settings -> Archived Farmers."
                    }
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (current.archived) viewModel.restoreFarmer(current)
                        else viewModel.archiveFarmer(current) { onBack() }
                        showArchiveConfirm = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = if (current.archived) ForestGreenDark else WarningAmber)
                ) {
                    Text(if (current.archived) "Restore" else "Confirm Archive")
                }
            },
            dismissButton = { TextButton(onClick = { showArchiveConfirm = false }) { Text("Cancel") } }
        )
    }

    if (showAddReminder && current != null) {
        var rTitle by remember { mutableStateOf("") }
        var rNotes by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddReminder = false },
            title = { Text("Reminder for ${current.fullName}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = rTitle, onValueChange = { rTitle = it }, label = { Text("Reminder Title*") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = rNotes, onValueChange = { rNotes = it }, label = { Text("Notes") }, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (rTitle.isNotBlank()) {
                            viewModel.saveReminder(
                                ReminderEntity(
                                    id = "rem_${UUID.randomUUID().toString().replace("-", "").take(10)}",
                                    farmerId = current.id,
                                    farmerName = current.fullName,
                                    title = rTitle.trim(),
                                    notes = rNotes.trim(),
                                    dueAtMillis = System.currentTimeMillis() + 86_400_000L
                                )
                            )
                            showAddReminder = false
                        }
                    },
                    enabled = rTitle.isNotBlank()
                ) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showAddReminder = false }) { Text("Cancel") } }
        )
    }

    if (showQrDialog && current != null) {
        val qrLarge = remember(current.farmerCode) {
            QrGenerator.generateQrBitmap("KRUSHIDHAN|${current.farmerCode}|${current.fullName}|${current.village}|${current.mobile}", 440)
        }
        AlertDialog(
            onDismissRequest = { showQrDialog = false },
            title = { Text("Farmer QR Code") },
            text = {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                    if (qrLarge != null) {
                        Image(bitmap = qrLarge.asImageBitmap(), contentDescription = "QR", modifier = Modifier.size(220.dp))
                    }
                    Spacer(Modifier.height(8.dp))
                    Text("${current.fullName} (${current.farmerCode})", fontWeight = FontWeight.Bold)
                    Text("${current.village}, ${current.taluka}, ${current.district}", style = MaterialTheme.typography.bodySmall)
                }
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.generateAndPrintFarmerIdCard(context, current, includeSensitive = false, printDirectly = true)
                    showQrDialog = false
                }) {
                    Icon(Icons.Default.Print, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Print ID Card")
                }
            },
            dismissButton = { TextButton(onClick = { showQrDialog = false }) { Text("Close") } }
        )
    }

    val targetDeletePlot = plotToDelete
    if (targetDeletePlot != null) {
        AlertDialog(
            onDismissRequest = { plotToDelete = null },
            title = { Text("Delete Land Plot?") },
            text = {
                Text("Remove '${targetDeletePlot.plotName}' (${targetDeletePlot.cropName}) at ${LocationHelper.formatCoordinates(targetDeletePlot.latitude, targetDeletePlot.longitude)}?")
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.deleteFarmerPlot(targetDeletePlot)
                        plotToDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { plotToDelete = null }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun EncryptedDocumentsViewerDialog(
    farmer: FarmerEntity,
    canShareSensitive: Boolean,
    onShareDecrypted: (String, ByteArray) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val docs = remember(farmer) {
        listOf(
            "Farmer Photo" to farmer.photoDocId,
            "Aadhaar Front" to farmer.aadhaarFrontDocId,
            "Aadhaar Back" to farmer.aadhaarBackDocId,
            "PAN Card" to farmer.panDocId,
            "Bank Passbook / Cheque" to farmer.passbookDocId,
            "Additional Document" to farmer.additionalDocId
        ).filter { it.second.isNotBlank() }
    }
    var selectedDoc by remember { mutableStateOf(docs.firstOrNull()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Encrypted Document Vault") },
        text = {
            Column(
                modifier = Modifier.heightIn(max = 440.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (docs.isEmpty()) {
                    Text("No documents uploaded for this farmer yet.")
                } else {
                    docs.forEach { item ->
                        OutlinedButton(
                            onClick = { selectedDoc = item },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(if (selectedDoc?.second == item.second) "Viewing: ${item.first}" else item.first)
                        }
                    }
                    val cur = selectedDoc
                    if (cur != null) {
                        val bytes = remember(cur.second) { CryptoManager.decryptFileBytes(context, cur.second) }
                        if (bytes == null) {
                            Text("Unable to decrypt document on this device.", color = MaterialTheme.colorScheme.error)
                        } else {
                            val bmp = remember(bytes) {
                                val isPdf = bytes.size >= 4 && bytes[0] == '%'.code.toByte() && bytes[1] == 'P'.code.toByte()
                                if (isPdf) {
                                    try {
                                        val tmp = File(context.cacheDir, "preview_doc.pdf").apply { writeBytes(bytes) }
                                        ParcelFileDescriptor.open(tmp, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                                            PdfRenderer(pfd).use { r ->
                                                r.openPage(0).use { p ->
                                                    val out = Bitmap.createBitmap(p.width * 2, p.height * 2, Bitmap.Config.ARGB_8888)
                                                    Canvas(out).drawColor(android.graphics.Color.WHITE)
                                                    p.render(out, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                                                    out
                                                }
                                            }
                                        }
                                    } catch (_: Exception) { null }
                                } else {
                                    BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                                }
                            }
                            if (bmp != null) {
                                Image(
                                    bitmap = bmp.asImageBitmap(),
                                    contentDescription = cur.first,
                                    modifier = Modifier.fillMaxWidth().height(210.dp).clip(RoundedCornerShape(12.dp)),
                                    contentScale = ContentScale.Fit
                                )
                            }
                            if (canShareSensitive) {
                                FilledTonalButton(
                                    onClick = { onShareDecrypted(cur.first, bytes) },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Share / Download ${cur.first}")
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close") } }
    )
}

@Composable
private fun DetailActionBtn(
    label: String,
    icon: ImageVector,
    enabled: Boolean,
    testTag: String? = null,
    onClick: () -> Unit
) {
    Card(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (enabled) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
            else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
        ),
        modifier = Modifier
            .width(76.dp)
            .let { if (testTag != null) it.testTag(testTag) else it }
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 4.dp).fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(icon, contentDescription = label, modifier = Modifier.size(20.dp), tint = ForestGreenDark)
            Text(label, style = MaterialTheme.typography.labelSmall, maxLines = 1)
        }
    }
}

@Composable
private fun DetailSectionCard(
    title: String,
    icon: ImageVector,
    trailingAction: (@Composable () -> Unit)? = null,
    content: @Composable () -> Unit
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(icon, contentDescription = null, tint = ForestGreenDark, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
                trailingAction?.invoke()
            }
            content()
        }
    }
}

@Composable
private fun DetailRow(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(0.42f))
        Text(value, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium, modifier = Modifier.weight(0.58f))
    }
}

@Composable
private fun DocStatusBadge(label: String, uploaded: Boolean) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = MaterialTheme.typography.bodySmall)
        Surface(
            color = if (uploaded) LeafGreen.copy(alpha = 0.14f) else WarningAmber.copy(alpha = 0.12f),
            shape = RoundedCornerShape(6.dp)
        ) {
            Text(
                text = if (uploaded) "Uploaded (Encrypted)" else "Missing",
                style = MaterialTheme.typography.labelSmall,
                color = if (uploaded) LeafGreen else WarningAmber,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
            )
        }
    }
}
