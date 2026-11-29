package com.example.ui.screens

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.CheckBox
import androidx.compose.material.icons.filled.CheckBoxOutlineBlank
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SelectAll
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarOutline
import androidx.compose.material.icons.filled.TableView
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.core.i18n.AppLanguage
import com.example.core.security.CryptoManager
import com.example.data.local.FarmerEntity
import com.example.ui.KrushidhanViewModel
import com.example.ui.theme.ForestGreenDark
import com.example.ui.theme.HarvestGold
import com.example.ui.theme.LeafGreen
import com.example.ui.theme.MonoFontFamily

enum class FarmerSortOrder(val label: String) {
    RECENT("Recent First"),
    NAME_ASC("Name (A-Z)"),
    VILLAGE_ASC("Village (A-Z)")
}

enum class FarmerTabFilter(val label: String) {
    ALL("All"),
    FAVORITES("Favorites"),
    RECENT_VIEWED("Recently Viewed"),
    INCOMPLETE("Incomplete KYC")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FarmersListScreen(
    viewModel: KrushidhanViewModel,
    onAddFarmer: () -> Unit,
    onOpenFarmer: (String) -> Unit,
    onBulkExportSelected: (Set<String>) -> Unit,
    onBulkWhatsappSelected: (Set<String>) -> Unit
) {
    val context = LocalContext.current
    val farmers by viewModel.activeFarmers.collectAsStateWithLifecycle()
    val strings by viewModel.uiStrings.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val perms by viewModel.permissions.collectAsStateWithLifecycle()
    val searchHistory by viewModel.searchHistory.collectAsStateWithLifecycle()
    val recentlyViewed by viewModel.recentlyViewed.collectAsStateWithLifecycle()

    var query by remember { mutableStateOf("") }
    var tabFilter by remember { mutableStateOf(FarmerTabFilter.ALL) }
    var sortOrder by remember { mutableStateOf(FarmerSortOrder.RECENT) }
    var filterDistrict by remember { mutableStateOf("") }
    var filterTaluka by remember { mutableStateOf("") }
    var filterVillage by remember { mutableStateOf("") }
    var filterBank by remember { mutableStateOf("") }
    var showFilterDialog by remember { mutableStateOf(false) }

    var multiSelectMode by remember { mutableStateOf(false) }
    var selectedIds by remember { mutableStateOf<Set<String>>(emptySet()) }

    val voiceLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { res ->
        if (res.resultCode == Activity.RESULT_OK) {
            val spoken = res.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()
            if (!spoken.isNullOrBlank()) {
                query = spoken
                viewModel.recordSearch(spoken)
            }
        }
    }

    fun launchVoiceRecognizer() {
        val localeTag = when (settings.language) {
            AppLanguage.GUJARATI -> "gu-IN"
            AppLanguage.HINDI -> "hi-IN"
            AppLanguage.ENGLISH -> "en-IN"
        }
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, localeTag)
            putExtra(RecognizerIntent.EXTRA_PROMPT, strings.voiceSearch)
        }
        try {
            voiceLauncher.launch(intent)
        } catch (_: Exception) {
            viewModel.showMessage("Voice search service not available on this device.")
        }
    }

    val micPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) launchVoiceRecognizer()
        else viewModel.showMessage("Microphone permission is needed for Gujarati/Hindi voice search.")
    }

    val recentOrderMap = remember(recentlyViewed) {
        recentlyViewed.mapIndexed { idx, item -> item.farmerId to idx }.toMap()
    }

    val filteredFarmers = remember(
        farmers, query, tabFilter, sortOrder, filterDistrict, filterTaluka, filterVillage, filterBank, perms, recentOrderMap
    ) {
        val q = query.trim().lowercase()
        farmers.filter { f ->
            val tabMatch = when (tabFilter) {
                FarmerTabFilter.ALL -> true
                FarmerTabFilter.FAVORITES -> f.favorite
                FarmerTabFilter.RECENT_VIEWED -> recentOrderMap.containsKey(f.id)
                FarmerTabFilter.INCOMPLETE -> f.mobile.isBlank() || f.bankAccountEncrypted.isBlank() ||
                    f.ifscCode.isBlank() || f.aadhaarEncrypted.isBlank()
            }
            val distMatch = filterDistrict.isBlank() || f.district.equals(filterDistrict, ignoreCase = true)
            val talMatch = filterTaluka.isBlank() || f.taluka.equals(filterTaluka, ignoreCase = true)
            val vilMatch = filterVillage.isBlank() || f.village.equals(filterVillage, ignoreCase = true)
            val bankMatch = filterBank.isBlank() || f.bankName.equals(filterBank, ignoreCase = true)

            val queryMatch = if (q.isEmpty()) true else {
                val baseMatch = f.fullName.lowercase().contains(q) ||
                    f.fatherName.lowercase().contains(q) ||
                    f.surname.lowercase().contains(q) ||
                    f.farmerCode.lowercase().contains(q) ||
                    f.mobile.contains(q) ||
                    f.alternateMobile.contains(q) ||
                    f.village.lowercase().contains(q) ||
                    f.taluka.lowercase().contains(q) ||
                    f.district.lowercase().contains(q) ||
                    f.bankName.lowercase().contains(q) ||
                    f.ifscCode.lowercase().contains(q)

                val sensitiveMatch = if (perms.canViewAadhaarPan || perms.canViewBankDetails) {
                    val plainAcc = if (perms.canViewBankDetails) CryptoManager.decryptText(f.bankAccountEncrypted) else ""
                    val plainAadhaar = if (perms.canViewAadhaarPan) CryptoManager.decryptText(f.aadhaarEncrypted) else ""
                    val plainPan = if (perms.canViewAadhaarPan) CryptoManager.decryptText(f.panEncrypted).lowercase() else ""
                    plainAcc.contains(q) || plainAadhaar.contains(q) || plainPan.contains(q)
                } else false

                baseMatch || sensitiveMatch
            }

            tabMatch && distMatch && talMatch && vilMatch && bankMatch && queryMatch
        }.let { list ->
            when {
                tabFilter == FarmerTabFilter.RECENT_VIEWED -> list.sortedBy { recentOrderMap[it.id] ?: Int.MAX_VALUE }
                sortOrder == FarmerSortOrder.NAME_ASC -> list.sortedBy { it.fullName.lowercase() }
                sortOrder == FarmerSortOrder.VILLAGE_ASC -> list.sortedBy { it.village.lowercase() }
                else -> list.sortedByDescending { it.updatedAtMillis }
            }
        }
    }

    val instantSuggestions = remember(farmers, query) {
        val q = query.trim().lowercase()
        if (q.length < 2) emptyList()
        else farmers.filter {
            it.fullName.lowercase().contains(q) || it.village.lowercase().contains(q) || it.farmerCode.lowercase().contains(q)
        }.take(5)
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0.dp),
        floatingActionButton = {
            if (perms.canAddFarmer) {
                FloatingActionButton(
                    onClick = onAddFarmer,
                    containerColor = ForestGreenDark,
                    contentColor = Color.White,
                    modifier = Modifier.testTag("fab_add_farmer")
                ) {
                    Icon(Icons.Default.Add, contentDescription = strings.addNewFarmer)
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp)
        ) {
            Spacer(Modifier.height(10.dp))

            // Search bar with Gujarati Voice Search & Filter button
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text(strings.searchHint, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                trailingIcon = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (query.isNotEmpty()) {
                            IconButton(onClick = { query = "" }) {
                                Icon(Icons.Default.Clear, contentDescription = "Clear")
                            }
                        }
                        IconButton(
                            onClick = {
                                val granted = ContextCompat.checkSelfPermission(
                                    context,
                                    Manifest.permission.RECORD_AUDIO
                                ) == PackageManager.PERMISSION_GRANTED
                                if (granted) launchVoiceRecognizer()
                                else micPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
                            },
                            modifier = Modifier.testTag("voice_search_button")
                        ) {
                            Icon(Icons.Default.Mic, contentDescription = strings.voiceSearch, tint = LeafGreen)
                        }
                        IconButton(
                            onClick = { showFilterDialog = true },
                            modifier = Modifier.testTag("filter_farmers_button")
                        ) {
                            Icon(Icons.Default.FilterList, contentDescription = "Filters")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("farmer_search_input")
            )

            // Instant search suggestions
            if (instantSuggestions.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(top = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    instantSuggestions.forEach { s ->
                        AssistChip(
                            onClick = {
                                viewModel.recordSearch(s.fullName)
                                onOpenFarmer(s.id)
                            },
                            label = { Text("${s.fullName} • ${s.village}") }
                        )
                    }
                }
            } else if (query.isEmpty() && searchHistory.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(top = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    searchHistory.forEach { h ->
                        AssistChip(
                            onClick = { query = h.query },
                            label = { Text(h.query) }
                        )
                    }
                }
            }

            // Tab filter chips & Multi-select toggle
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FarmerTabFilter.entries.forEach { tab ->
                    FilterChip(
                        selected = tabFilter == tab,
                        onClick = { tabFilter = tab },
                        label = { Text(tab.label) }
                    )
                }
                FilterChip(
                    selected = multiSelectMode,
                    onClick = {
                        multiSelectMode = !multiSelectMode
                        if (!multiSelectMode) selectedIds = emptySet()
                    },
                    label = { Text(if (multiSelectMode) "Selected (${selectedIds.size})" else "Select") },
                    leadingIcon = { Icon(Icons.Default.SelectAll, contentDescription = null, modifier = Modifier.size(16.dp)) }
                )
            }

            if (multiSelectMode) {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(onClick = {
                            selectedIds = if (selectedIds.size == filteredFarmers.size) emptySet()
                            else filteredFarmers.map { it.id }.toSet()
                        }) {
                            Text(if (selectedIds.size == filteredFarmers.size) "Unselect All" else "Select All (${filteredFarmers.size})")
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            if (perms.canExportExcel) {
                                FilledTonalChipAction(
                                    label = "Excel",
                                    icon = Icons.Default.TableView,
                                    enabled = selectedIds.isNotEmpty()
                                ) { onBulkExportSelected(selectedIds) }
                            }
                            if (perms.canSendWhatsapp) {
                                FilledTonalChipAction(
                                    label = "WhatsApp",
                                    icon = Icons.AutoMirrored.Filled.Chat,
                                    enabled = selectedIds.isNotEmpty()
                                ) { onBulkWhatsappSelected(selectedIds) }
                            }
                        }
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${filteredFarmers.size} Farmers",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "Sort: ${sortOrder.label}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.clickable {
                        val all = FarmerSortOrder.entries
                        sortOrder = all[(all.indexOf(sortOrder) + 1) % all.size]
                    }
                )
            }

            if (filteredFarmers.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_empty_farmers),
                            contentDescription = "No Farmers",
                            modifier = Modifier
                                .size(150.dp)
                                .clip(RoundedCornerShape(20.dp)),
                            contentScale = ContentScale.Crop
                        )
                        Text(strings.noFarmersTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(
                            text = strings.noFarmersSubtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (perms.canAddFarmer) {
                            Button(onClick = onAddFarmer) {
                                Icon(Icons.Default.Add, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text(strings.addNewFarmer)
                            }
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 84.dp)
                ) {
                    items(filteredFarmers, key = { it.id }) { farmer ->
                        val isSelected = selectedIds.contains(farmer.id)
                        FarmerListCard(
                            farmer = farmer,
                            multiSelectMode = multiSelectMode,
                            isSelected = isSelected,
                            onToggleSelect = {
                                selectedIds = if (isSelected) selectedIds - farmer.id else selectedIds + farmer.id
                            },
                            onToggleFavorite = { viewModel.toggleFavorite(farmer) },
                            onClick = {
                                if (query.isNotBlank()) viewModel.recordSearch(query)
                                onOpenFarmer(farmer.id)
                            }
                        )
                    }
                }
            }
        }
    }

    if (showFilterDialog) {
        val districtsList = remember(farmers) { farmers.map { it.district }.filter { it.isNotBlank() }.distinct().sorted() }
        val talukasList = remember(farmers, filterDistrict) {
            farmers.filter { filterDistrict.isBlank() || it.district == filterDistrict }
                .map { it.taluka }.filter { it.isNotBlank() }.distinct().sorted()
        }
        val villagesList = remember(farmers, filterTaluka) {
            farmers.filter { filterTaluka.isBlank() || it.taluka == filterTaluka }
                .map { it.village }.filter { it.isNotBlank() }.distinct().sorted()
        }
        val banksList = remember(farmers) { farmers.map { it.bankName }.filter { it.isNotBlank() }.distinct().sorted() }

        AlertDialog(
            onDismissRequest = { showFilterDialog = false },
            title = { Text("Filter & Sort Farmers") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SimpleFilterDropdown("District", filterDistrict, listOf("") + districtsList) {
                        filterDistrict = it
                        filterTaluka = ""
                        filterVillage = ""
                    }
                    SimpleFilterDropdown("Taluka", filterTaluka, listOf("") + talukasList) {
                        filterTaluka = it
                        filterVillage = ""
                    }
                    SimpleFilterDropdown("Village", filterVillage, listOf("") + villagesList) {
                        filterVillage = it
                    }
                    SimpleFilterDropdown("Bank", filterBank, listOf("") + banksList) {
                        filterBank = it
                    }
                }
            },
            confirmButton = {
                Button(onClick = { showFilterDialog = false }) { Text("Apply") }
            },
            dismissButton = {
                TextButton(onClick = {
                    filterDistrict = ""
                    filterTaluka = ""
                    filterVillage = ""
                    filterBank = ""
                    showFilterDialog = false
                }) { Text("Reset") }
            }
        )
    }
}

@Composable
private fun FarmerListCard(
    farmer: FarmerEntity,
    multiSelectMode: Boolean,
    isSelected: Boolean,
    onToggleSelect: () -> Unit,
    onToggleFavorite: () -> Unit,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("farmer_card_${farmer.farmerCode}")
            .clickable { if (multiSelectMode) onToggleSelect() else onClick() },
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isSelected) MaterialTheme.colorScheme.primaryContainer
            else MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (multiSelectMode) {
                IconButton(onClick = onToggleSelect) {
                    Icon(
                        imageVector = if (isSelected) Icons.Default.CheckBox else Icons.Default.CheckBoxOutlineBlank,
                        contentDescription = "Select Farmer",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            } else {
                Surface(
                    color = ForestGreenDark,
                    shape = CircleShape,
                    modifier = Modifier.size(46.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = farmer.fullName.take(1).uppercase().ifBlank { "K" },
                            color = Color.White,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = farmer.fullName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            text = farmer.farmerCode,
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = MonoFontFamily,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.LocationOn, contentDescription = null, modifier = Modifier.size(14.dp), tint = LeafGreen)
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = "${farmer.village}, ${farmer.taluka}, ${farmer.district}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Phone, contentDescription = null, modifier = Modifier.size(13.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.width(3.dp))
                        Text(farmer.mobile.ifBlank { "No mobile" }, style = MaterialTheme.typography.labelSmall)
                    }
                    if (farmer.bankName.isNotBlank()) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.AccountBalance, contentDescription = null, modifier = Modifier.size(13.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(Modifier.width(3.dp))
                            Text(
                                text = farmer.bankName,
                                style = MaterialTheme.typography.labelSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            IconButton(onClick = onToggleFavorite) {
                Icon(
                    imageVector = if (farmer.favorite) Icons.Default.Star else Icons.Default.StarOutline,
                    contentDescription = "Favorite",
                    tint = if (farmer.favorite) HarvestGold else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun FilledTonalChipAction(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    enabled: Boolean,
    onClick: () -> Unit
) {
    AssistChip(
        onClick = onClick,
        enabled = enabled,
        label = { Text(label) },
        leadingIcon = { Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp)) }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SimpleFilterDropdown(
    label: String,
    selected: String,
    options: List<String>,
    onSelect: (String) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = !expanded }
    ) {
        OutlinedTextField(
            value = selected.ifBlank { "All" },
            onValueChange = {},
            readOnly = true,
            label = { Text(label) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            modifier = Modifier
                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                .fillMaxWidth()
        )
        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            options.forEach { opt ->
                DropdownMenuItem(
                    text = { Text(opt.ifBlank { "All" }) },
                    onClick = {
                        onSelect(opt)
                        expanded = false
                    }
                )
            }
        }
    }
}
