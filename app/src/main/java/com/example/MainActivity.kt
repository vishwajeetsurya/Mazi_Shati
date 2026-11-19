package com.example

import android.Manifest
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.content.res.Resources
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.core.content.ContextCompat
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Agriculture
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Eco
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Handshake
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Inventory
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.ui.auth.AuthScreen
import com.example.ui.auth.AuthUiState
import com.example.ui.auth.AuthViewModel
import com.example.ui.batai.BataiScreen
import com.example.ui.batai.BataiViewModel
import com.example.ui.components.AppTopBar
import com.example.ui.components.BadgeStatus
import com.example.ui.components.BottomNavItemData
import com.example.ui.components.BottomNavigationBar
import com.example.ui.components.NumberedFormSection
import com.example.ui.components.ProfileAvatar
import com.example.ui.components.StandardTonalCard
import com.example.ui.components.StatusBadge
import com.example.ui.dashboard.DashboardScreen
import com.example.ui.dashboard.DashboardViewModel
import com.example.ui.debug.DebugInfoScreen
import com.example.ui.expense.ExpenseIncomeScreen
import com.example.ui.expense.ExpenseIncomeViewModel
import com.example.ui.farm.FarmCropScreen
import com.example.ui.farm.FarmCropViewModel
import com.example.ui.harvest.HarvestSaleScreen
import com.example.ui.harvest.HarvestSaleViewModel
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.i18n.ThemeMode
import com.example.ui.inventory.InventoryScreen
import com.example.ui.inventory.InventoryViewModel
import com.example.ui.irrigation.IrrigationScreen
import com.example.ui.irrigation.IrrigationViewModel
import com.example.ui.labour.LabourScreen
import com.example.ui.labour.LabourViewModel
import com.example.ui.organizer.ActivityTemplatesScreen
import com.example.ui.organizer.FarmDocumentsScreen
import com.example.ui.organizer.FarmDocumentsViewModel
import com.example.ui.organizer.FarmOrganizerScreen
import com.example.ui.organizer.FarmOrganizerViewModel
import com.example.ui.report.FinancialReportScreen
import com.example.ui.report.FinancialReportViewModel
import com.example.ui.theme.KrishiMitraTheme
import com.example.ui.theme.Krushi100
import com.example.ui.theme.Krushi800
import com.example.ui.theme.PastelAmberBgDark
import com.example.ui.theme.PastelAmberBgLight
import com.example.ui.theme.PastelAmberIconDark
import com.example.ui.theme.PastelAmberIconLight
import com.example.ui.theme.PastelEmeraldBgDark
import com.example.ui.theme.PastelEmeraldBgLight
import com.example.ui.theme.PastelEmeraldIconDark
import com.example.ui.theme.PastelEmeraldIconLight
import com.example.ui.theme.PastelPurpleBgDark
import com.example.ui.theme.PastelPurpleBgLight
import com.example.ui.theme.PastelPurpleIconDark
import com.example.ui.theme.PastelPurpleIconLight
import com.example.ui.theme.PastelRoseBgDark
import com.example.ui.theme.PastelRoseBgLight
import com.example.ui.theme.PastelRoseIconDark
import com.example.ui.theme.PastelRoseIconLight
import com.example.ui.theme.PastelSkyBgDark
import com.example.ui.theme.PastelSkyBgLight
import com.example.ui.theme.PastelSkyIconDark
import com.example.ui.theme.PastelSkyIconLight
import com.example.ui.theme.PastelTealBgDark
import com.example.ui.theme.PastelTealBgLight
import com.example.ui.theme.PastelTealIconDark
import com.example.ui.theme.PastelTealIconLight
import java.util.Locale

object AppRoutes {
    const val HOME = "home"
    const val FARM_CROP = "farm_crop"
    const val BATAI = "batai"
    const val EXPENSE_INCOME = "expense_income"
    const val IRRIGATION = "irrigation"
    const val INVENTORY = "inventory"
    const val LABOUR = "labour"
    const val HARVEST_SALES = "harvest_sales"
    const val FINANCIAL_REPORTS = "financial_reports"
    const val FARM_ORGANIZER = "farm_organizer"
    const val FARM_DOCUMENTS = "farm_documents"
    const val FARM_ACTIVITY_TEMPLATES = "farm_activity_templates"
    const val DEBUG_INFO = "debug_info"
    const val MORE = "more"
}

enum class RootBottomTab(
    val route: String,
    val labelEn: String,
    val labelMr: String,
    val icon: ImageVector
) {
    DASHBOARD(
        route = AppRoutes.HOME,
        labelEn = "Dashboard",
        labelMr = "डॅशबोर्ड",
        icon = Icons.Default.Dashboard
    ),
    CROPS(
        route = AppRoutes.FARM_CROP,
        labelEn = "Crops",
        labelMr = "पिके",
        icon = Icons.Default.Eco
    ),
    EXPENSES(
        route = AppRoutes.EXPENSE_INCOME,
        labelEn = "Expenses",
        labelMr = "खर्च",
        icon = Icons.Default.ReceiptLong
    ),
    BATAAI(
        route = AppRoutes.BATAI,
        labelEn = "Bataai",
        labelMr = "बटाई",
        icon = Icons.Default.Handshake
    ),
    MORE(
        route = AppRoutes.MORE,
        labelEn = "More",
        labelMr = "अधिक",
        icon = Icons.Default.MoreHoriz
    )
}

private class LocalizedActivityContextWrapper(
    base: Context,
    private val localizedResources: Resources
) : ContextWrapper(base) {
    override fun getResources(): Resources = localizedResources
}

private fun updateLocaleContext(context: Context, language: AppLanguage): Context {
    val locale = Locale(if (language == AppLanguage.MARATHI) "mr" else "en")
    Locale.setDefault(locale)
    val config = Configuration(context.resources.configuration).apply {
        setLocale(locale)
    }
    val configContext = context.createConfigurationContext(config)
    return LocalizedActivityContextWrapper(context, configContext.resources)
}

class MainActivity : ComponentActivity() {

    private val authViewModel: AuthViewModel by viewModels()
    private val dashboardViewModel: DashboardViewModel by viewModels()
    private val farmCropViewModel: FarmCropViewModel by viewModels()
    private val bataiViewModel: BataiViewModel by viewModels()
    private val expenseIncomeViewModel: ExpenseIncomeViewModel by viewModels()
    private val irrigationViewModel: IrrigationViewModel by viewModels()
    private val inventoryViewModel: InventoryViewModel by viewModels()
    private val labourViewModel: LabourViewModel by viewModels()
    private val harvestSaleViewModel: HarvestSaleViewModel by viewModels()
    private val financialReportViewModel: FinancialReportViewModel by viewModels()
    private val farmOrganizerViewModel: FarmOrganizerViewModel by viewModels()
    private val farmDocumentsViewModel: FarmDocumentsViewModel by viewModels()

    override fun attachBaseContext(newBase: Context) {
        val prefs = newBase.getSharedPreferences("smartkrushi_farmer_prefs", Context.MODE_PRIVATE)
        val savedLanguageCode = prefs.getString("key_language", AppLanguage.ENGLISH.code) ?: AppLanguage.ENGLISH.code
        val language = AppLanguage.fromCode(savedLanguageCode)
        val locale = Locale(if (language == AppLanguage.MARATHI) "mr" else "en")
        Locale.setDefault(locale)
        val config = Configuration(newBase.resources.configuration).apply { setLocale(locale) }
        super.attachBaseContext(newBase.createConfigurationContext(config))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(0xFF071917.toInt()),
            navigationBarStyle = SystemBarStyle.dark(0xFF0E2926.toInt())
        )
        setContent {
            val authUiState by authViewModel.uiState.collectAsState()

            val baseContext = LocalContext.current
            val localizedContext: Context = remember(authUiState.language) {
                updateLocaleContext(baseContext, authUiState.language)
            }
            val localizedConfig: Configuration = remember(localizedContext) {
                Configuration(localizedContext.resources.configuration)
            }

            val notificationPermissionLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.RequestPermission()
            ) { /* Permission result handled gracefully by FarmNotificationScheduler */ }

            LaunchedEffect(authUiState.isAuthenticated) {
                if (authUiState.isAuthenticated &&
                    Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                    ContextCompat.checkSelfPermission(
                        baseContext,
                        Manifest.permission.POST_NOTIFICATIONS
                    ) != PackageManager.PERMISSION_GRANTED
                ) {
                    runCatching {
                        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }
                }
            }

            val darkTheme = true

            CompositionLocalProvider(
                LocalContext provides localizedContext,
                LocalConfiguration provides localizedConfig,
                LocalAppStrings provides authUiState.strings
            ) {
                KrishiMitraTheme(themeMode = authUiState.themeMode) {
                    if (!authUiState.isAuthenticated) {
                        AuthScreen(
                            state = authUiState,
                            onSelectTab = authViewModel::selectTab,
                            onRegFarmerNameChange = authViewModel::onRegFarmerNameChange,
                            onRegPhoneChange = authViewModel::onRegPhoneChange,
                            onRegVillageChange = authViewModel::onRegVillageChange,
                            onRegPinChange = authViewModel::onRegPinChange,
                            onRegConfirmPinChange = authViewModel::onRegConfirmPinChange,
                            onRegisterSubmit = authViewModel::onRegisterSubmit,
                            onLoginPhoneChange = authViewModel::onLoginPhoneChange,
                            onLoginPinChange = authViewModel::onLoginPinChange,
                            onLoginSubmit = authViewModel::onLoginSubmit,
                            onToggleLanguage = authViewModel::toggleLanguage,
                            onSetThemeMode = authViewModel::setThemeMode,
                            onShowResetDialog = authViewModel::showResetDialog,
                            onConfirmReset = authViewModel::confirmReset,
                            onGoogleAuthSuccess = { authViewModel.onGoogleAuthSuccess(null, null) },
                            onGoogleAuthError = authViewModel::setErrorMessage
                        )
                    } else {
                        val dashboardSummaryState by dashboardViewModel.summaryState.collectAsState()
                        val farmCropUiState by farmCropViewModel.uiState.collectAsState()
                        val bataiUiState by bataiViewModel.uiState.collectAsState()
                        val expenseUiState by expenseIncomeViewModel.uiState.collectAsState()
                        val irrigationUiState by irrigationViewModel.uiState.collectAsState()
                        val inventoryUiState by inventoryViewModel.uiState.collectAsState()
                        val labourUiState by labourViewModel.uiState.collectAsState()
                        val harvestSaleUiState by harvestSaleViewModel.uiState.collectAsState()
                        val financialReportUiState by financialReportViewModel.uiState.collectAsState()
                        val farmOrganizerUiState by farmOrganizerViewModel.uiState.collectAsState()
                        val farmDocumentsUiState by farmDocumentsViewModel.uiState.collectAsState()

                        val navController = rememberNavController()
                        val navBackStackEntry by navController.currentBackStackEntryAsState()
                        val currentRoute = navBackStackEntry?.destination?.route ?: AppRoutes.HOME
                        val isMarathi = authUiState.language == AppLanguage.MARATHI

                        val navigateToHome: () -> Unit = {
                            val popped = navController.popBackStack(AppRoutes.HOME, inclusive = false)
                            if (!popped && currentRoute != AppRoutes.HOME) {
                                navController.navigate(AppRoutes.HOME) {
                                    popUpTo(0) { inclusive = true }
                                    launchSingleTop = true
                                }
                            }
                        }

                        fun navigateToRootTab(route: String) {
                            when (route) {
                                AppRoutes.FARM_CROP -> {
                                    if (farmCropUiState.currentTab == com.example.ui.farm.FarmViewTab.CREATE_FARM) {
                                        farmCropViewModel.cancelCreateFarmFlow()
                                    } else if (currentRoute == AppRoutes.FARM_CROP &&
                                        farmCropUiState.currentTab != com.example.ui.farm.FarmViewTab.FARMS
                                    ) {
                                        farmCropViewModel.selectTab(com.example.ui.farm.FarmViewTab.FARMS)
                                    }
                                }
                                AppRoutes.BATAI -> {
                                    if (bataiUiState.currentTab == com.example.ui.batai.BataiTab.CREATE_AGREEMENT) {
                                        bataiViewModel.selectTab(com.example.ui.batai.BataiTab.AGREEMENTS)
                                    }
                                }
                            }
                            if (currentRoute == route) return
                            navController.navigate(route) {
                                popUpTo(navController.graph.findStartDestination().id) {
                                    inclusive = false
                                }
                                launchSingleTop = true
                            }
                        }

                        val activeBottomRoute = when (currentRoute) {
                            AppRoutes.HOME -> AppRoutes.HOME
                            AppRoutes.FARM_CROP -> AppRoutes.FARM_CROP
                            AppRoutes.EXPENSE_INCOME -> AppRoutes.EXPENSE_INCOME
                            AppRoutes.BATAI -> AppRoutes.BATAI
                            else -> AppRoutes.MORE
                        }

                        val navItems = remember(isMarathi) {
                            RootBottomTab.entries.map { tab ->
                                BottomNavItemData(
                                    route = tab.route,
                                    label = if (isMarathi) tab.labelMr else tab.labelEn,
                                    icon = tab.icon,
                                    testTag = "bottom_nav_${tab.route}"
                                )
                            }
                        }

                        Scaffold(
                            modifier = Modifier.fillMaxSize(),
                            containerColor = MaterialTheme.colorScheme.background,
                            bottomBar = {
                                BottomNavigationBar(
                                    items = navItems,
                                    selectedRoute = activeBottomRoute,
                                    onItemSelected = { item -> navigateToRootTab(item.route) }
                                )
                            }
                        ) { innerPadding ->
                            NavHost(
                                navController = navController,
                                startDestination = AppRoutes.HOME,
                                enterTransition = { EnterTransition.None },
                                exitTransition = { ExitTransition.None },
                                popEnterTransition = { EnterTransition.None },
                                popExitTransition = { ExitTransition.None },
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(innerPadding)
                            ) {
                                composable(AppRoutes.HOME) {
                                    DashboardScreen(
                                        state = authUiState,
                                        dashboardSummaryState = dashboardSummaryState,
                                        farmsCount = maxOf(farmCropUiState.farms.size, dashboardSummaryState.farmsCount),
                                        onLogout = authViewModel::logout,
                                        onNavigateToCrops = {
                                            navController.navigate(AppRoutes.FARM_CROP) { launchSingleTop = true }
                                        },
                                        onAddFirstFarm = {
                                            farmCropViewModel.startCreateFarmFlow()
                                            navController.navigate(AppRoutes.FARM_CROP) { launchSingleTop = true }
                                        },
                                        onNavigateToBatai = {
                                            navController.navigate(AppRoutes.BATAI) { launchSingleTop = true }
                                        },
                                        onNavigateToExpenses = {
                                            navController.navigate(AppRoutes.EXPENSE_INCOME) { launchSingleTop = true }
                                        },
                                        onNavigateToIrrigation = {
                                            navController.navigate(AppRoutes.IRRIGATION) { launchSingleTop = true }
                                        },
                                        onNavigateToInventory = {
                                            navController.navigate(AppRoutes.INVENTORY) { launchSingleTop = true }
                                        },
                                        onNavigateToLabour = {
                                            navController.navigate(AppRoutes.LABOUR) { launchSingleTop = true }
                                        },
                                        onNavigateToHarvestSales = {
                                            navController.navigate(AppRoutes.HARVEST_SALES) { launchSingleTop = true }
                                        },
                                        onNavigateToReports = {
                                            navController.navigate(AppRoutes.FINANCIAL_REPORTS) { launchSingleTop = true }
                                        },
                                        onNavigateToOrganizer = {
                                            navController.navigate(AppRoutes.FARM_ORGANIZER) { launchSingleTop = true }
                                        },
                                        onNavigateToDocuments = {
                                            navController.navigate(AppRoutes.FARM_DOCUMENTS) { launchSingleTop = true }
                                        },
                                        onNavigateToDebugInfo = {
                                            navController.navigate(AppRoutes.DEBUG_INFO) { launchSingleTop = true }
                                        },
                                        onSyncClick = dashboardViewModel::syncToFirestore,
                                        onToggleLanguage = authViewModel::toggleLanguage,
                                        onSetThemeMode = authViewModel::setThemeMode
                                    )
                                }

                                composable(AppRoutes.FARM_CROP) {
                                    FarmCropScreen(
                                        state = farmCropUiState,
                                        viewModel = farmCropViewModel,
                                        onBackClick = navigateToHome,
                                        onNavigateToBatai = { farmId ->
                                            bataiViewModel.startCreateAgreementFlow(preselectedFarmId = farmId)
                                            navController.navigate(AppRoutes.BATAI) { launchSingleTop = true }
                                        }
                                    )
                                }

                                composable(AppRoutes.BATAI) {
                                    BataiScreen(
                                        state = bataiUiState,
                                        viewModel = bataiViewModel,
                                        onBackClick = navigateToHome
                                    )
                                }

                                composable(AppRoutes.EXPENSE_INCOME) {
                                    ExpenseIncomeScreen(
                                        state = expenseUiState,
                                        viewModel = expenseIncomeViewModel,
                                        onBackClick = navigateToHome
                                    )
                                }

                                composable(AppRoutes.IRRIGATION) {
                                    IrrigationScreen(
                                        state = irrigationUiState,
                                        viewModel = irrigationViewModel,
                                        onBackClick = navigateToHome
                                    )
                                }

                                composable(AppRoutes.INVENTORY) {
                                    InventoryScreen(
                                        state = inventoryUiState,
                                        viewModel = inventoryViewModel,
                                        onBackClick = navigateToHome
                                    )
                                }

                                composable(AppRoutes.LABOUR) {
                                    LabourScreen(
                                        state = labourUiState,
                                        viewModel = labourViewModel,
                                        onBackClick = navigateToHome
                                    )
                                }

                                composable(AppRoutes.HARVEST_SALES) {
                                    HarvestSaleScreen(
                                        state = harvestSaleUiState,
                                        authState = authUiState,
                                        viewModel = harvestSaleViewModel,
                                        onBackClick = navigateToHome
                                    )
                                }

                                composable(AppRoutes.FINANCIAL_REPORTS) {
                                    FinancialReportScreen(
                                        state = financialReportUiState,
                                        viewModel = financialReportViewModel,
                                        onBackClick = navigateToHome
                                    )
                                }

                                composable(AppRoutes.FARM_ORGANIZER) {
                                    FarmOrganizerScreen(
                                        state = farmOrganizerUiState,
                                        viewModel = farmOrganizerViewModel,
                                        isMarathi = isMarathi,
                                        onManageTemplates = { navController.navigate(AppRoutes.FARM_ACTIVITY_TEMPLATES) { launchSingleTop = true } },
                                        onBackClick = navigateToHome
                                    )
                                }

                                composable(AppRoutes.FARM_ACTIVITY_TEMPLATES) {
                                    ActivityTemplatesScreen(
                                        state = farmOrganizerUiState,
                                        viewModel = farmOrganizerViewModel,
                                        isMarathi = isMarathi,
                                        onBackClick = { navController.popBackStack() }
                                    )
                                }

                                composable(AppRoutes.FARM_DOCUMENTS) {
                                    FarmDocumentsScreen(
                                        state = farmDocumentsUiState,
                                        viewModel = farmDocumentsViewModel,
                                        isMarathi = isMarathi,
                                        onBackClick = navigateToHome
                                    )
                                }

                                composable(AppRoutes.DEBUG_INFO) {
                                    DebugInfoScreen(
                                        authState = authUiState,
                                        onBackClick = { navController.popBackStack() }
                                    )
                                }

                                composable(AppRoutes.MORE) {
                                    MoreToolsScreen(
                                        authState = authUiState,
                                        isDark = darkTheme,
                                        onNavigate = { route ->
                                            navController.navigate(route) { launchSingleTop = true }
                                        },
                                        onToggleLanguage = authViewModel::toggleLanguage,
                                        onSetThemeMode = authViewModel::setThemeMode,
                                        onLogout = authViewModel::logout
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private data class MoreMenuOption(
    val route: String,
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val iconBgLight: Color,
    val iconTintLight: Color,
    val iconBgDark: Color,
    val iconTintDark: Color
)

@Composable
private fun MoreToolsScreen(
    authState: AuthUiState,
    isDark: Boolean,
    onNavigate: (String) -> Unit,
    onToggleLanguage: (AppLanguage) -> Unit,
    onSetThemeMode: (ThemeMode) -> Unit,
    onLogout: () -> Unit
) {
    val isMarathi = authState.language == AppLanguage.MARATHI
    val strings = authState.strings
    val farmerName = authState.registeredFarmerName.ifBlank { if (isMarathi) "शेतकरी मित्र" else "Farmer" }
    val phone = authState.registeredPhone.ifBlank { "9876543210" }
    val village = authState.registeredVillage.trim()

    val modules = listOf(
        MoreMenuOption(
            route = AppRoutes.FARM_ORGANIZER,
            title = if (isMarathi) "शेती आयोजक (स्मरणपत्रे व नोंदी)" else "Farm Organizer & Reminders",
            subtitle = if (isMarathi) "कृती स्मरणपत्रे, देणे-घेणे आणि नोंदी" else "Activity calendar, Give & Take, and field notes",
            icon = Icons.Default.Event,
            iconBgLight = PastelSkyBgLight,
            iconTintLight = PastelSkyIconLight,
            iconBgDark = PastelSkyBgDark,
            iconTintDark = PastelSkyIconDark
        ),
        MoreMenuOption(
            route = AppRoutes.FARM_DOCUMENTS,
            title = if (isMarathi) "शेतीची कागदपत्रे" else "Farm Documents Vault",
            subtitle = if (isMarathi) "७/१२ उतारा, करार आणि बिले जतन करा" else "Store land records, agreements & invoices",
            icon = Icons.Default.Folder,
            iconBgLight = PastelAmberBgLight,
            iconTintLight = PastelAmberIconLight,
            iconBgDark = PastelAmberBgDark,
            iconTintDark = PastelAmberIconDark
        ),
        MoreMenuOption(
            route = AppRoutes.FARM_CROP,
            title = strings.activeCrops,
            subtitle = if (isMarathi) "शेत, प्लॉट आणि हंगामी पिके" else "Farms, plots & crop sessions",
            icon = Icons.Default.Eco,
            iconBgLight = Krushi100,
            iconTintLight = Krushi800,
            iconBgDark = Krushi800,
            iconTintDark = Krushi100
        ),
        MoreMenuOption(
            route = AppRoutes.EXPENSE_INCOME,
            title = strings.sharedAgreements,
            subtitle = if (isMarathi) "शेती खर्च आणि बटाई वाटणी" else "Farm expenses & responsibility split",
            icon = Icons.Default.AccountBalance,
            iconBgLight = PastelAmberBgLight,
            iconTintLight = PastelAmberIconLight,
            iconBgDark = PastelAmberBgDark,
            iconTintDark = PastelAmberIconDark
        ),
        MoreMenuOption(
            route = AppRoutes.INVENTORY,
            title = strings.inventoryStock,
            subtitle = if (isMarathi) "बियाणे, खते आणि औषधे साठा" else "Seeds, fertilizers & stock usage",
            icon = Icons.Default.Inventory,
            iconBgLight = PastelEmeraldBgLight,
            iconTintLight = PastelEmeraldIconLight,
            iconBgDark = PastelEmeraldBgDark,
            iconTintDark = PastelEmeraldIconDark
        ),
        MoreMenuOption(
            route = AppRoutes.IRRIGATION,
            title = strings.irrigationSchedules,
            subtitle = if (isMarathi) "पाणी पाळी आणि सिंचन नोंदी" else "Irrigation logs & duration tracking",
            icon = Icons.Default.WaterDrop,
            iconBgLight = PastelSkyBgLight,
            iconTintLight = PastelSkyIconLight,
            iconBgDark = PastelSkyBgDark,
            iconTintDark = PastelSkyIconDark
        ),
        MoreMenuOption(
            route = AppRoutes.LABOUR,
            title = strings.labourAttendance,
            subtitle = if (isMarathi) "कामगार हजेरी आणि पगार" else "Workers, daily attendance & payouts",
            icon = Icons.Default.Groups,
            iconBgLight = PastelPurpleBgLight,
            iconTintLight = PastelPurpleIconLight,
            iconBgDark = PastelPurpleBgDark,
            iconTintDark = PastelPurpleIconDark
        ),
        MoreMenuOption(
            route = AppRoutes.HARVEST_SALES,
            title = strings.harvestSaleTitle,
            subtitle = if (isMarathi) "काढणी, लॉट आणि व्यापारी विक्री" else "Harvest rounds, lots & buyer sales",
            icon = Icons.Default.Agriculture,
            iconBgLight = PastelTealBgLight,
            iconTintLight = PastelTealIconLight,
            iconBgDark = PastelTealBgDark,
            iconTintDark = PastelTealIconDark
        ),
        MoreMenuOption(
            route = AppRoutes.FINANCIAL_REPORTS,
            title = strings.pdfReports,
            subtitle = if (isMarathi) "पीकनिहाय नफा-तोटा आणि PDF अहवाल" else "Financial analytics, settlement & PDF export",
            icon = Icons.Default.PictureAsPdf,
            iconBgLight = PastelRoseBgLight,
            iconTintLight = PastelRoseIconLight,
            iconBgDark = PastelRoseBgDark,
            iconTintDark = PastelRoseIconDark
        ),
        MoreMenuOption(
            route = AppRoutes.DEBUG_INFO,
            title = if (isMarathi) "फायरबेस डीबग माहिती (Debug Info)" else "Firebase & APK Debug Info",
            subtitle = if (isMarathi) "प्रोडक्शन प्रोजेक्ट ID, API Key पूर्वपद आणि Auth स्थिती" else "Verify Project ID, API Key prefix & Auth state",
            icon = Icons.Default.BugReport,
            iconBgLight = PastelEmeraldBgLight,
            iconTintLight = PastelEmeraldIconLight,
            iconBgDark = PastelEmeraldBgDark,
            iconTintDark = PastelEmeraldIconDark
        )
    )

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            AppTopBar(
                title = if (isMarathi) "प्रोफाइल आणि सेटिंग्ज" else "Profile & Settings",
                subtitle = if (isMarathi) "खाते, देखावा, भाषा आणि सर्व विभाग" else "Account, appearance, language & farm tools"
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // ================================================================
            // PROFILE HEADER CARD (Section 4.10)
            // ================================================================
            item {
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    StandardTonalCard(
                        modifier = Modifier.widthIn(max = 600.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            ProfileAvatar(
                                name = farmerName,
                                size = 58.dp
                            )
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = farmerName,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    StatusBadge(
                                        text = if (isMarathi) "शेतमालक" else "Farm Owner",
                                        status = BadgeStatus.SUCCESS,
                                        icon = Icons.Default.VerifiedUser
                                    )
                                }
                                Text(
                                    text = if (village.isNotBlank()) "📞 +91 $phone • 📍 $village" else "📞 +91 $phone",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            // ================================================================
            // 01 — Visual Theme (Deep Emerald Fintech Dark)
            // ================================================================
            item {
                NumberedFormSection(
                    number = 1,
                    title = if (isMarathi) "देखावा (Theme)" else "Visual Design System",
                    description = if (isMarathi) "डीप एमराल्ड फिनटेक डार्क थीम सक्रिय आहे" else "Deep Emerald Fintech Dark palette active globally"
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isMarathi) "डीप एमराल्ड डार्क मोड" else "Deep Emerald Dark",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = if (isMarathi) "शेती व हिशोबासाठी उच्च-कॉन्ट्रास्ट गडद देखावा" else "High-contrast dark emerald fintech styling",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        StatusBadge(
                            text = if (isMarathi) "सक्रिय" else "Active",
                            status = BadgeStatus.SUCCESS
                        )
                    }
                }
            }

            // ================================================================
            // 02 — Language (English / Marathi)
            // ================================================================
            item {
                NumberedFormSection(
                    number = 2,
                    title = if (isMarathi) "भाषा (Language)" else "Language",
                    description = if (isMarathi) "संपूर्ण ॲपची भाषा बदला" else "Select your preferred display language"
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        val languages = listOf(
                            AppLanguage.ENGLISH to "English",
                            AppLanguage.MARATHI to "मराठी (Marathi)"
                        )
                        languages.forEach { (lang, label) ->
                            val selected = authState.language == lang
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { onToggleLanguage(lang) },
                                shape = RoundedCornerShape(12.dp),
                                color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                border = BorderStroke(
                                    1.dp,
                                    if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                                )
                            ) {
                                Row(
                                    modifier = Modifier.padding(vertical = 12.dp, horizontal = 14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Language,
                                        contentDescription = null,
                                        tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // ================================================================
            // 03 — Account (Profile, Security, Logout)
            // ================================================================
            item {
                NumberedFormSection(
                    number = 3,
                    title = if (isMarathi) "खाते आणि सुरक्षा (Account)" else "Account & Security",
                    description = if (isMarathi) "नोंदणीकृत शेतकरी माहिती आणि लॉगआउट" else "Registered farmer credentials and session controls"
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Phone,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = if (isMarathi) "नोंदणीकृत मोबाईल" else "Registered Phone",
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                        Text(
                            text = "+91 $phone",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Security,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = if (isMarathi) "सुरक्षा पिन संरक्षण" else "PIN Security Status",
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                        StatusBadge(
                            text = if (isMarathi) "सक्रिय" else "Active",
                            status = BadgeStatus.SUCCESS
                        )
                    }

                    Button(
                        onClick = onLogout,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("more_logout_button"),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.errorContainer,
                            contentColor = MaterialTheme.colorScheme.error
                        )
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ExitToApp,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (isMarathi) "लॉगआउट करा (Logout)" else "Logout",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            // ================================================================
            // 04 — Application & Farm Modules
            // ================================================================
            item {
                NumberedFormSection(
                    number = 4,
                    title = if (isMarathi) "सर्व शेती साधने आणि ॲप माहिती" else "Application & Farm Modules",
                    description = if (isMarathi) "शेती आयोजक, कागदपत्रे आणि सर्व विभाग" else "Direct access to all modules and version info"
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        modules.forEachIndexed { index, option ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { onNavigate(option.route) }
                                    .padding(vertical = 10.dp, horizontal = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = if (isDark) option.iconBgDark else option.iconBgLight,
                                        modifier = Modifier.size(40.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = option.icon,
                                                contentDescription = null,
                                                tint = if (isDark) option.iconTintDark else option.iconTintLight,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }
                                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(
                                            text = option.title,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = option.subtitle,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Icon(
                                    imageVector = Icons.Default.ChevronRight,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (index < modules.lastIndex) {
                                HorizontalDivider(
                                    thickness = 1.dp,
                                    color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
                                )
                            }
                        }

                        HorizontalDivider(
                            modifier = Modifier.padding(vertical = 8.dp),
                            thickness = 1.dp,
                            color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Info,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = if (isMarathi) "माझी शेती (SmartKrushi) आवृत्ती" else "SmartKrushi Application Version",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            StatusBadge(
                                text = "v2.4.0 • M3",
                                status = BadgeStatus.INFO
                            )
                        }
                    }
                }
            }
        }
    }
}
