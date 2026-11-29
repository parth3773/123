package com.example.ui.navigation

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.ForestGreenDark
import com.example.ui.theme.HarvestGold
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.core.i18n.AppLanguage
import com.example.data.KrushidhanRepository
import com.example.data.ai.DocumentOcrService
import com.example.data.local.AppDatabase
import com.example.data.preferences.AppSettingsState
import com.example.data.preferences.SettingsDataStore
import com.example.data.remote.FirestoreSyncRepository
import com.example.ui.KrushidhanViewModel
import com.example.ui.screens.AllPlotsSatelliteMapScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.FarmerDetailScreen
import com.example.ui.screens.FarmerFormScreen
import com.example.ui.screens.FarmerPlotMapScreen
import com.example.ui.screens.FarmersListScreen
import com.example.ui.screens.KrushidhanBotScreen
import com.example.ui.screens.ReportsAndExportScreen
import com.example.ui.screens.SettingsAndAdminScreen
import com.example.ui.screens.WhatsappScreen
import com.example.ui.theme.KrushidhanTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import kotlinx.coroutines.launch

object Routes {
    const val DASHBOARD = "dashboard"
    const val FARMERS = "farmers"
    const val EXPORT_REPORTS = "export_reports?tab={tab}"
    const val WHATSAPP = "whatsapp"
    const val SETTINGS = "settings"
    const val FARMER_FORM = "farmer_form?id={id}"
    const val FARMER_DETAIL = "farmer_detail/{id}"
    const val FARMER_PLOT_MAP = "farmer_plot_map/{farmerId}?plotId={plotId}"
    const val ALL_PLOTS_MAP = "all_plots_map"
    const val AI_BOT = "ai_bot?role={role}"

    fun exportReports(tab: Int = 0) = "export_reports?tab=$tab"
    fun farmerForm(id: String? = null) = if (id.isNullOrBlank()) "farmer_form" else "farmer_form?id=$id"
    fun farmerDetail(id: String) = "farmer_detail/$id"
    fun farmerPlotMap(farmerId: String, plotId: String? = null) =
        if (plotId.isNullOrBlank()) "farmer_plot_map/$farmerId" else "farmer_plot_map/$farmerId?plotId=$plotId"
    fun aiBot(role: String = "farming") = "ai_bot?role=$role"
}

private data class TopNavItem(
    val routePattern: String,
    val navTarget: String,
    val label: String,
    val icon: ImageVector,
    val tag: String
)

@Composable
fun KrushidhanAppRoot() {
    val context = LocalContext.current.applicationContext
    val settingsStore = remember { SettingsDataStore(context) }
    val appSettings by settingsStore.settingsFlow.collectAsStateWithLifecycle(initialValue = AppSettingsState())
    val scope = androidx.compose.runtime.rememberCoroutineScope()

    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    KrushidhanTheme(
        darkTheme = appSettings.darkTheme,
        useGujaratiPrimaryFont = appSettings.language == AppLanguage.GUJARATI
    ) {
        val signedInUser = currentUser
        if (signedInUser == null) {
            AuthScreen(
                language = appSettings.language,
                onLanguageChange = { lang ->
                    scope.launch { settingsStore.setLanguage(lang) }
                },
                onAuthSuccess = {
                    currentUser = Firebase.auth.currentUser
                }
            )
        } else {
            key(signedInUser.uid) {
                val vm: KrushidhanViewModel = viewModel(
                    key = signedInUser.uid,
                    factory = viewModelFactory {
                        initializer {
                            val db = AppDatabase.getInstance(context)
                            val firestoreRepo = FirestoreSyncRepository(context)
                            val repo = KrushidhanRepository(context, db, firestoreRepo, settingsStore)
                            KrushidhanViewModel(repo, DocumentOcrService(), signedInUser.uid)
                        }
                    }
                )
                AuthenticatedWorkspaceShell(
                    viewModel = vm,
                    onSignedOut = { currentUser = null }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AuthenticatedWorkspaceShell(
    viewModel: KrushidhanViewModel,
    onSignedOut: () -> Unit
) {
    val context = LocalContext.current
    val navController = rememberNavController()
    val strings by viewModel.uiStrings.collectAsStateWithLifecycle()
    val statusBanner by viewModel.statusBanner.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val farmers by viewModel.activeFarmers.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(statusBanner) {
        val msg = statusBanner
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearBanner()
        }
    }

    // Periodic automatic local backup when enabled and due
    LaunchedEffect(farmers.size, settings.autoBackupIntervalHours) {
        val hrs = settings.autoBackupIntervalHours
        if (hrs > 0 && farmers.isNotEmpty()) {
            val intervalMs = hrs * 3_600_000L
            if (System.currentTimeMillis() - settings.lastBackupMillis > intervalMs) {
                viewModel.createBackup(context, "Auto Backup", uploadToCloud = false, shareAfter = false)
            }
        }
    }

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route ?: Routes.DASHBOARD
    val showTopLevelNav = currentRoute in setOf(
        Routes.DASHBOARD,
        Routes.FARMERS,
        Routes.EXPORT_REPORTS,
        Routes.WHATSAPP,
        Routes.SETTINGS
    )

    val topItems = listOf(
        TopNavItem(Routes.DASHBOARD, Routes.DASHBOARD, strings.navDashboard, Icons.Default.Dashboard, "nav_dashboard"),
        TopNavItem(Routes.FARMERS, Routes.FARMERS, strings.navFarmers, Icons.Default.Group, "nav_farmers"),
        TopNavItem(Routes.EXPORT_REPORTS, Routes.exportReports(0), strings.navExportReports, Icons.Default.Assessment, "nav_export"),
        TopNavItem(Routes.WHATSAPP, Routes.WHATSAPP, strings.navWhatsapp, Icons.AutoMirrored.Filled.Chat, "nav_whatsapp"),
        TopNavItem(Routes.SETTINGS, Routes.SETTINGS, strings.navSettings, Icons.Default.Settings, "nav_settings")
    )

    fun navigateTop(targetRoute: String) {
        navController.navigate(targetRoute) {
            popUpTo(Routes.DASHBOARD) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    val topBarSectionLabel = when (currentRoute) {
        Routes.FARMERS -> strings.navFarmers
        Routes.EXPORT_REPORTS -> strings.navExportReports
        Routes.WHATSAPP -> strings.navWhatsapp
        Routes.SETTINGS -> strings.navSettings
        else -> null
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isWide = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                if (topBarSectionLabel != null) {
                    TopAppBar(
                        title = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Surface(
                                    color = Color.White,
                                    shape = CircleShape,
                                    modifier = Modifier.size(36.dp)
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
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = strings.appTitle,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1
                                        )
                                        Text(
                                            text = "  •  $topBarSectionLabel",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = HarvestGold,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Text(
                                        text = strings.companyName,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White.copy(alpha = 0.85f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        },
                        actions = {
                            IconButton(
                                onClick = { navController.navigate(Routes.aiBot("farming")) },
                                modifier = Modifier.testTag("topbar_ai_bot_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.SmartToy,
                                    contentDescription = "Open AI Farming & Help Bot",
                                    tint = HarvestGold
                                )
                            }
                        },
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = ForestGreenDark,
                            titleContentColor = Color.White
                        )
                    )
                }
            },
            bottomBar = {
                if (showTopLevelNav && !isWide) {
                    NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                        topItems.forEach { item ->
                            NavigationBarItem(
                                selected = currentRoute == item.routePattern,
                                onClick = { navigateTop(item.navTarget) },
                                icon = { Icon(item.icon, contentDescription = item.label) },
                                label = { Text(item.label, maxLines = 1) },
                                modifier = Modifier.testTag(item.tag)
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (showTopLevelNav && isWide) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        header = {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.padding(vertical = 8.dp)
                            ) {
                                Surface(
                                    color = Color.White,
                                    shape = CircleShape,
                                    shadowElevation = 2.dp,
                                    modifier = Modifier.size(44.dp)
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
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = strings.appTitle,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = ForestGreenDark,
                                    maxLines = 1
                                )
                            }
                        }
                    ) {
                        topItems.forEach { item ->
                            NavigationRailItem(
                                selected = currentRoute == item.routePattern,
                                onClick = { navigateTop(item.navTarget) },
                                icon = { Icon(item.icon, contentDescription = item.label) },
                                label = { Text(item.label, maxLines = 1) },
                                modifier = Modifier.testTag(item.tag)
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                    NavHost(
                        navController = navController,
                        startDestination = Routes.DASHBOARD
                    ) {
                        composable(Routes.DASHBOARD) {
                            DashboardScreen(
                                viewModel = viewModel,
                                onAddFarmer = { navController.navigate(Routes.farmerForm()) },
                                onSearchFarmer = { navigateTop(Routes.FARMERS) },
                                onOpenFarmersList = { navigateTop(Routes.FARMERS) },
                                onOpenExcelExport = { navigateTop(Routes.exportReports(0)) },
                                onOpenWhatsapp = { navigateTop(Routes.WHATSAPP) },
                                onOpenReports = { navigateTop(Routes.exportReports(2)) },
                                onOpenBackupRestore = { navigateTop(Routes.SETTINGS) },
                                onOpenSettings = { navigateTop(Routes.SETTINGS) },
                                onOpenAiBot = { role -> navController.navigate(Routes.aiBot(role)) },
                                onOpenAllPlotsMap = { navController.navigate(Routes.ALL_PLOTS_MAP) }
                            )
                        }

                        composable(Routes.FARMERS) {
                            FarmersListScreen(
                                viewModel = viewModel,
                                onAddFarmer = { navController.navigate(Routes.farmerForm()) },
                                onOpenFarmer = { id -> navController.navigate(Routes.farmerDetail(id)) },
                                onBulkExportSelected = { ids ->
                                    viewModel.setSelectedFarmersForBulk(ids)
                                    navigateTop(Routes.exportReports(0))
                                },
                                onBulkWhatsappSelected = { ids ->
                                    viewModel.setSelectedFarmersForBulk(ids)
                                    navigateTop(Routes.WHATSAPP)
                                }
                            )
                        }

                        composable(
                            route = Routes.EXPORT_REPORTS,
                            arguments = listOf(navArgument("tab") { type = NavType.IntType; defaultValue = 0 })
                        ) { entry ->
                            val tab = entry.arguments?.getInt("tab") ?: 0
                            ReportsAndExportScreen(
                                viewModel = viewModel,
                                initialSubTab = tab,
                                onOpenFarmer = { id -> navController.navigate(Routes.farmerDetail(id)) }
                            )
                        }

                        composable(Routes.WHATSAPP) {
                            WhatsappScreen(
                                viewModel = viewModel,
                                onOpenSettingsForApi = { navigateTop(Routes.SETTINGS) }
                            )
                        }

                        composable(Routes.SETTINGS) {
                            SettingsAndAdminScreen(
                                viewModel = viewModel,
                                onSignedOut = onSignedOut,
                                onOpenAiBot = { role -> navController.navigate(Routes.aiBot(role)) }
                            )
                        }

                        composable(
                            route = Routes.FARMER_FORM,
                            arguments = listOf(navArgument("id") { type = NavType.StringType; nullable = true; defaultValue = null })
                        ) { entry ->
                            val id = entry.arguments?.getString("id")
                            FarmerFormScreen(
                                viewModel = viewModel,
                                farmerId = id,
                                onBack = { navController.popBackStack() },
                                onSaved = { savedId ->
                                    navController.popBackStack()
                                    navController.navigate(Routes.farmerDetail(savedId))
                                }
                            )
                        }

                        composable(
                            route = Routes.FARMER_DETAIL,
                            arguments = listOf(navArgument("id") { type = NavType.StringType })
                        ) { entry ->
                            val id = entry.arguments?.getString("id").orEmpty()
                            FarmerDetailScreen(
                                viewModel = viewModel,
                                farmerId = id,
                                onBack = { navController.popBackStack() },
                                onEditFarmer = { editId -> navController.navigate(Routes.farmerForm(editId)) },
                                onAddPlot = { fId -> navController.navigate(Routes.farmerPlotMap(fId)) },
                                onEditPlot = { fId, pId -> navController.navigate(Routes.farmerPlotMap(fId, pId)) },
                                onAskAiForPlot = { farmer, plot ->
                                    viewModel.stageCropBotPrompt(farmer, plot)
                                    navController.navigate(Routes.aiBot("farming"))
                                }
                            )
                        }

                        composable(Routes.ALL_PLOTS_MAP) {
                            AllPlotsSatelliteMapScreen(
                                viewModel = viewModel,
                                onBack = { navController.popBackStack() },
                                onOpenFarmer = { fId -> navController.navigate(Routes.farmerDetail(fId)) },
                                onEditPlot = { fId, pId -> navController.navigate(Routes.farmerPlotMap(fId, pId)) },
                                onAskAiForPlot = { farmer, plot ->
                                    viewModel.stageCropBotPrompt(farmer, plot)
                                    navController.navigate(Routes.aiBot("farming"))
                                }
                            )
                        }

                        composable(
                            route = Routes.FARMER_PLOT_MAP,
                            arguments = listOf(
                                navArgument("farmerId") { type = NavType.StringType },
                                navArgument("plotId") { type = NavType.StringType; nullable = true; defaultValue = null }
                            )
                        ) { entry ->
                            val farmerIdArg = entry.arguments?.getString("farmerId").orEmpty()
                            val plotIdArg = entry.arguments?.getString("plotId")
                            FarmerPlotMapScreen(
                                viewModel = viewModel,
                                farmerId = farmerIdArg,
                                plotId = plotIdArg,
                                onBack = { navController.popBackStack() }
                            )
                        }

                        composable(
                            route = Routes.AI_BOT,
                            arguments = listOf(
                                navArgument("role") { type = NavType.StringType; nullable = true; defaultValue = "farming" }
                            )
                        ) { entry ->
                            val roleArg = entry.arguments?.getString("role")
                            KrushidhanBotScreen(
                                viewModel = viewModel,
                                initialRoleKey = roleArg,
                                onBack = { navController.popBackStack() }
                            )
                        }
                    }
                }
            }
        }
    }
}
