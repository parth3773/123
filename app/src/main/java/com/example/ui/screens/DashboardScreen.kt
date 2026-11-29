package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.LocationCity
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.SatelliteAlt
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material.icons.filled.TableView
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.core.i18n.AppLanguage
import com.example.data.local.ReminderEntity
import com.example.ui.DashboardStats
import com.example.ui.KrushidhanViewModel
import com.example.ui.theme.ForestGreenDark
import com.example.ui.theme.ForestGreenDeep
import com.example.ui.theme.HarvestGold
import com.example.ui.theme.LeafGreen
import com.example.ui.theme.WarningAmber
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DashboardScreen(
    viewModel: KrushidhanViewModel,
    onAddFarmer: () -> Unit,
    onSearchFarmer: () -> Unit,
    onOpenFarmersList: () -> Unit,
    onOpenExcelExport: () -> Unit,
    onOpenWhatsapp: () -> Unit,
    onOpenReports: () -> Unit,
    onOpenBackupRestore: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenAiBot: (String) -> Unit = {},
    onOpenAllPlotsMap: () -> Unit = {}
) {
    val stats by viewModel.dashboardStats.collectAsStateWithLifecycle()
    val strings by viewModel.uiStrings.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val activeStaff by viewModel.activeStaff.collectAsStateWithLifecycle()
    val perms by viewModel.permissions.collectAsStateWithLifecycle()
    val isSyncing by viewModel.isSyncing.collectAsStateWithLifecycle()
    val reminders by viewModel.reminders.collectAsStateWithLifecycle()
    val allPlots by viewModel.allPlots.collectAsStateWithLifecycle()

    var showLanguageMenu by remember { mutableStateOf(false) }
    var showAddReminder by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. Editorial Hero Header
        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    Image(
                        painter = painterResource(id = R.drawable.img_krushidhan_banner),
                        contentDescription = "Krushidhan Banner",
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(176.dp),
                        contentScale = ContentScale.Crop
                    )
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .background(
                                Brush.linearGradient(
                                    listOf(
                                        ForestGreenDeep.copy(alpha = 0.92f),
                                        ForestGreenDark.copy(alpha = 0.78f)
                                    )
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Surface(
                                    color = Color.White,
                                    shape = CircleShape,
                                    shadowElevation = 3.dp,
                                    modifier = Modifier.size(52.dp)
                                ) {
                                    Image(
                                        painter = painterResource(id = R.drawable.ic_krushidhan_emblem),
                                        contentDescription = "KRUSHIDHAN Logo",
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(3.dp),
                                        contentScale = ContentScale.Fit
                                    )
                                }
                                Spacer(Modifier.width(12.dp))
                                Column {
                                    Text(
                                        text = strings.companyName,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = HarvestGold,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = strings.appTitle,
                                        style = MaterialTheme.typography.titleLarge,
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                            Row {
                                Box {
                                    IconButton(
                                        onClick = { showLanguageMenu = true },
                                        modifier = Modifier.testTag("language_menu_button")
                                    ) {
                                        Icon(Icons.Default.Translate, contentDescription = "Language", tint = Color.White)
                                    }
                                    DropdownMenu(
                                        expanded = showLanguageMenu,
                                        onDismissRequest = { showLanguageMenu = false }
                                    ) {
                                        AppLanguage.entries.forEach { lang ->
                                            DropdownMenuItem(
                                                text = { Text(lang.label) },
                                                onClick = {
                                                    viewModel.setLanguage(lang)
                                                    showLanguageMenu = false
                                                }
                                            )
                                        }
                                    }
                                }
                                IconButton(
                                    onClick = { viewModel.setDarkTheme(!settings.darkTheme) },
                                    modifier = Modifier.testTag("dark_mode_toggle")
                                ) {
                                    Icon(
                                        imageVector = if (settings.darkTheme) Icons.Default.LightMode else Icons.Default.DarkMode,
                                        contentDescription = "Toggle Theme",
                                        tint = Color.White
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                color = Color.White.copy(alpha = 0.16f),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text(
                                    text = "${activeStaff.staffName} (${activeStaff.role})",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                            FilledTonalButton(
                                onClick = { viewModel.syncCloudNow() },
                                enabled = !isSyncing,
                                modifier = Modifier.testTag("cloud_sync_button"),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                if (isSyncing) {
                                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                } else {
                                    Icon(Icons.Default.CloudSync, contentDescription = null, modifier = Modifier.size(18.dp))
                                }
                                Spacer(Modifier.width(6.dp))
                                Text(strings.syncNow, style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }
            }
        }

        // 1b. Farming Crop Photo AI Bot (Gujarati) & App Help Bot
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            color = ForestGreenDark,
                            shape = CircleShape,
                            modifier = Modifier.size(36.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Default.SmartToy, contentDescription = null, tint = HarvestGold, modifier = Modifier.size(20.dp))
                            }
                        }
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "AI Kheti & App Help Bot (ગુજરાતી)",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "પાકનો ફોટો, બજાર ભાવ, હવામાન અને યોજનાની તાજી માહિતી (Google Search)",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { onOpenAiBot("farming") },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("dashboard_farming_bot_button"),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp)
                        ) {
                            Icon(Icons.Default.PhotoCamera, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(strings.aiFarmingBot, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        FilledTonalButton(
                            onClick = { onOpenAiBot("help") },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("dashboard_help_bot_button"),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp)
                        ) {
                            Icon(Icons.Default.SupportAgent, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(strings.appHelpBot, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                    OutlinedButton(
                        onClick = onOpenAllPlotsMap,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("dashboard_all_plots_map_button"),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)
                    ) {
                        Icon(Icons.Default.SatelliteAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "All Farm Plots & Crop Map (Satellite) • ${allPlots.size} Mapped",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        // 2. Incomplete Profile Alert Banner (when applicable)
        if (stats.incompleteProfiles > 0) {
            item {
                Surface(
                    color = WarningAmber.copy(alpha = 0.12f),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenFarmersList() }
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(Icons.Default.WarningAmber, contentDescription = null, tint = WarningAmber)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${stats.incompleteProfiles} ${strings.incompleteProfiles}",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = WarningAmber
                            )
                            Text(
                                text = "Missing Bank / IFSC, Mobile, or Aadhaar details. Tap to review.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        // 3. 10 Core Dashboard KPI Cards
        item {
            val metrics = listOf(
                KpiItem(strings.totalFarmers, stats.totalFarmers, Icons.Default.Group, ForestGreenDark),
                KpiItem(strings.activeFarmers, stats.activeFarmers, Icons.Default.CheckCircle, LeafGreen),
                KpiItem(strings.newThisMonth, stats.newThisMonth, Icons.Default.PersonAdd, Color(0xFF00796B)),
                KpiItem(strings.totalVillages, stats.totalVillages, Icons.Default.LocationCity, Color(0xFF33691E)),
                KpiItem(strings.totalTalukas, stats.totalTalukas, Icons.Default.Map, Color(0xFF558B2F)),
                KpiItem(strings.totalDistricts, stats.totalDistricts, Icons.Default.Assessment, Color(0xFF1B5E20)),
                KpiItem(strings.bankCompleted, stats.bankCompleted, Icons.Default.AccountBalance, Color(0xFF00695C)),
                KpiItem(strings.aadhaarCompleted, stats.aadhaarCompleted, Icons.Default.Badge, Color(0xFF2E7D32)),
                KpiItem(strings.panCompleted, stats.panCompleted, Icons.Default.CreditCard, Color(0xFF5D4037)),
                KpiItem(strings.incompleteProfiles, stats.incompleteProfiles, Icons.Default.WarningAmber, WarningAmber)
            )
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                maxItemsInEachRow = 2,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                metrics.forEach { item ->
                    Card(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(0.48f),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Surface(
                                color = item.accent.copy(alpha = 0.14f),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.size(38.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = item.icon,
                                        contentDescription = item.title,
                                        tint = item.accent,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                            Column {
                                Text(
                                    text = item.count.toString(),
                                    style = MaterialTheme.typography.headlineSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = item.title,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }

        // 4. Quick Actions Grid (All 8 Required Actions)
        item {
            Text(
                text = strings.quickActions,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(8.dp))
            val actions = listOf(
                QuickActionItem(strings.addNewFarmer, Icons.Default.PersonAdd, "qa_add_farmer", perms.canAddFarmer, onAddFarmer),
                QuickActionItem(strings.searchFarmer, Icons.Default.Search, "qa_search_farmer", true, onSearchFarmer),
                QuickActionItem(strings.farmerList, Icons.Default.Group, "qa_farmer_list", true, onOpenFarmersList),
                QuickActionItem(strings.excelExport, Icons.Default.TableView, "qa_excel_export", perms.canExportExcel, onOpenExcelExport),
                QuickActionItem(strings.whatsappMessages, Icons.AutoMirrored.Filled.Chat, "qa_whatsapp", perms.canSendWhatsapp, onOpenWhatsapp),
                QuickActionItem(strings.villageReports, Icons.Default.Assessment, "qa_reports", true, onOpenReports),
                QuickActionItem(strings.backupRestore, Icons.Default.Backup, "qa_backup", perms.canManageSettings, onOpenBackupRestore),
                QuickActionItem(strings.settings, Icons.Default.Settings, "qa_settings", true, onOpenSettings)
            )
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                maxItemsInEachRow = 4,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                actions.forEach { act ->
                    Card(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(0.23f)
                            .testTag(act.tag)
                            .clickable(enabled = act.enabled) { act.onClick() },
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (act.enabled) MaterialTheme.colorScheme.surface
                            else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                        ),
                        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 12.dp, horizontal = 6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Surface(
                                color = MaterialTheme.colorScheme.primaryContainer,
                                shape = CircleShape,
                                modifier = Modifier.size(40.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = act.icon,
                                        contentDescription = act.label,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                            Text(
                                text = act.label,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Medium,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        // 5. Analytics Charts (KYC Ring & District Bar Chart)
        item {
            DashboardChartsCard(stats = stats)
        }

        // 6. Follow-up Reminders Card
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.NotificationsActive, contentDescription = null, tint = ForestGreenDark)
                            Spacer(Modifier.width(8.dp))
                            Text("Field Reminders", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        }
                        AssistChip(
                            onClick = { showAddReminder = true },
                            label = { Text("Add") },
                            leadingIcon = { Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp)) }
                        )
                    }
                    if (reminders.isEmpty()) {
                        Text(
                            text = "No pending farmer follow-ups. Tap Add to schedule bank/KYC collection reminders.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        reminders.take(5).forEach { rem ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = rem.completed,
                                    onCheckedChange = { viewModel.toggleReminderDone(rem) }
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = rem.title,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Medium
                                    )
                                    if (rem.farmerName.isNotBlank()) {
                                        Text(
                                            text = rem.farmerName,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Text(
                                    text = SimpleDateFormat("dd MMM", Locale.US).format(Date(rem.dueAtMillis)),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddReminder) {
        AddReminderDialog(
            onDismiss = { showAddReminder = false },
            onSave = { title, notes ->
                viewModel.saveReminder(
                    ReminderEntity(
                        id = "rem_${UUID.randomUUID().toString().replace("-", "").take(10)}",
                        title = title,
                        notes = notes,
                        dueAtMillis = System.currentTimeMillis() + 86_400_000L
                    )
                )
                showAddReminder = false
            }
        )
    }
}

@Composable
private fun DashboardChartsCard(stats: DashboardStats) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = "KYC & District Analytics",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            val total = stats.totalFarmers.coerceAtLeast(1)
            val bankPct = stats.bankCompleted.toFloat() / total
            val aadhaarPct = stats.aadhaarCompleted.toFloat() / total
            val panPct = stats.panCompleted.toFloat() / total

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Box(
                    modifier = Modifier.size(96.dp),
                    contentAlignment = Alignment.Center
                ) {
                    val primary = ForestGreenDark
                    val secondary = LeafGreen
                    val gold = HarvestGold
                    val track = MaterialTheme.colorScheme.surfaceVariant
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val stroke = 10.dp.toPx()
                        drawArc(track, 0f, 360f, false, style = Stroke(stroke))
                        drawArc(primary, -90f, 360f * bankPct, false, style = Stroke(stroke, cap = StrokeCap.Round))
                        val innerInset = 14.dp.toPx()
                        drawArc(
                            color = secondary,
                            startAngle = -90f,
                            sweepAngle = 360f * aadhaarPct,
                            useCenter = false,
                            topLeft = Offset(innerInset, innerInset),
                            size = Size(size.width - innerInset * 2, size.height - innerInset * 2),
                            style = Stroke(7.dp.toPx(), cap = StrokeCap.Round)
                        )
                        val inner2 = 24.dp.toPx()
                        drawArc(
                            color = gold,
                            startAngle = -90f,
                            sweepAngle = 360f * panPct,
                            useCenter = false,
                            topLeft = Offset(inner2, inner2),
                            size = Size(size.width - inner2 * 2, size.height - inner2 * 2),
                            style = Stroke(5.dp.toPx(), cap = StrokeCap.Round)
                        )
                    }
                    Text(
                        text = "${(bankPct * 100).toInt()}%",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    MetricBar("Bank KYC", stats.bankCompleted, stats.totalFarmers, ForestGreenDark)
                    MetricBar("Aadhaar", stats.aadhaarCompleted, stats.totalFarmers, LeafGreen)
                    MetricBar("PAN Card", stats.panCompleted, stats.totalFarmers, HarvestGold)
                }
            }

            if (stats.topDistricts.isNotEmpty()) {
                Text(
                    text = "Top Districts by Farmer Count",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold
                )
                val maxDist = stats.topDistricts.maxOf { it.second }.coerceAtLeast(1)
                stats.topDistricts.forEach { (dist, count) ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = dist,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.width(105.dp),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        LinearProgressIndicator(
                            progress = { count.toFloat() / maxDist },
                            modifier = Modifier
                                .weight(1f)
                                .height(8.dp)
                                .clip(RoundedCornerShape(4.dp)),
                            color = LeafGreen
                        )
                        Text(
                            text = count.toString(),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MetricBar(label: String, value: Int, total: Int, color: Color) {
    val pct = if (total == 0) 0f else value.toFloat() / total
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.labelSmall)
            Text("$value / $total", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
        }
        LinearProgressIndicator(
            progress = { pct },
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(3.dp)),
            color = color
        )
    }
}

@Composable
private fun AddReminderDialog(
    onDismiss: () -> Unit,
    onSave: (String, String) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Field Reminder") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Reminder Title*") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Notes (Village / Farmer)") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { if (title.isNotBlank()) onSave(title.trim(), notes.trim()) },
                enabled = title.isNotBlank()
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

private data class KpiItem(
    val title: String,
    val count: Int,
    val icon: ImageVector,
    val accent: Color
)

private data class QuickActionItem(
    val label: String,
    val icon: ImageVector,
    val tag: String,
    val enabled: Boolean,
    val onClick: () -> Unit
)
