package com.example

import android.content.Context
import android.content.res.Configuration
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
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
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Eco
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Handshake
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Inventory
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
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
import com.example.ui.dashboard.DashboardScreen
import com.example.ui.dashboard.DashboardViewModel
import com.example.ui.expense.ExpenseIncomeScreen
import com.example.ui.expense.ExpenseIncomeViewModel
import com.example.ui.farm.FarmCropScreen
import com.example.ui.farm.FarmCropViewModel
import com.example.ui.harvest.HarvestSaleScreen
import com.example.ui.harvest.HarvestSaleViewModel
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.ThemeMode
import com.example.ui.inventory.InventoryScreen
import com.example.ui.inventory.InventoryViewModel
import com.example.ui.irrigation.IrrigationScreen
import com.example.ui.irrigation.IrrigationViewModel
import com.example.ui.labour.LabourScreen
import com.example.ui.labour.LabourViewModel
import com.example.ui.report.FinancialReportScreen
import com.example.ui.report.FinancialReportViewModel
import com.example.ui.organizer.FarmOrganizerScreen
import com.example.ui.organizer.FarmOrganizerViewModel
import com.example.ui.organizer.FarmDocumentsScreen
import com.example.ui.organizer.FarmDocumentsViewModel
import com.example.ui.organizer.ActivityTemplatesScreen
import com.example.ui.theme.KrishiMitraTheme
import com.example.ui.theme.Krushi100
import com.example.ui.theme.Krushi700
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
    const val MORE = "more"
}

enum class RootBottomTab(
    val route: String,
    val labelEn: String,
    val labelMr: String,
    val icon: ImageVector
) {
    HOME(
        route = AppRoutes.HOME,
        labelEn = "Home",
        labelMr = "मुख्यपृष्ठ",
        icon = Icons.Default.Home
    ),
    BATAI(
        route = AppRoutes.BATAI,
        labelEn = "Batai",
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

private fun updateLocaleContext(context: Context, language: AppLanguage): Context {
    val locale = Locale(language.code)
    Locale.setDefault(locale)
    val config = Configuration(context.resources.configuration)
    config.setLocale(locale)
    return context.createConfigurationContext(config)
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
        val prefs = newBase.getSharedPreferences("smart_krushi_user_prefs", Context.MODE_PRIVATE)
        val savedLanguageCode = prefs.getString("key_language", AppLanguage.MARATHI.code) ?: AppLanguage.MARATHI.code
        val language = AppLanguage.fromCode(savedLanguageCode)
        super.attachBaseContext(updateLocaleContext(newBase, language))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val authUiState by authViewModel.uiState.collectAsState()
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

            val baseContext = LocalContext.current
            val localizedContext: Context = remember(authUiState.language) {
                updateLocaleContext(baseContext, authUiState.language)
            }

            val darkTheme = when (authUiState.themeMode) {
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }

            CompositionLocalProvider(LocalContext provides localizedContext) {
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

                        fun navigateToRootTab(tab: RootBottomTab) {
                            if (currentRoute == tab.route) return
                            navController.navigate(tab.route) {
                                popUpTo(navController.graph.findStartDestination().id) {
                                    saveState = true
                                }
                                launchSingleTop = true
                                restoreState = true
                            }
                        }

                        Scaffold(
                            modifier = Modifier.fillMaxSize(),
                            containerColor = MaterialTheme.colorScheme.background,
                            bottomBar = {
                                NavigationBar(
                                    containerColor = MaterialTheme.colorScheme.surface,
                                    tonalElevation = 0.dp
                                ) {
                                    RootBottomTab.entries.forEach { tab ->
                                        val isSelected = when (tab) {
                                            RootBottomTab.HOME -> currentRoute == AppRoutes.HOME
                                            RootBottomTab.BATAI -> currentRoute == AppRoutes.BATAI
                                            RootBottomTab.MORE -> currentRoute != AppRoutes.HOME && currentRoute != AppRoutes.BATAI
                                        }
                                        val label = if (isMarathi) tab.labelMr else tab.labelEn

                                        NavigationBarItem(
                                            selected = isSelected,
                                            onClick = {
                                                navigateToRootTab(tab)
                                            },
                                            icon = {
                                                Icon(
                                                    imageVector = tab.icon,
                                                    contentDescription = label
                                                )
                                            },
                                            label = {
                                                Text(
                                                    text = label,
                                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                                )
                                            },
                                            colors = NavigationBarItemDefaults.colors(
                                                selectedIconColor = if (darkTheme) Krushi100 else Krushi800,
                                                selectedTextColor = if (darkTheme) Krushi100 else Krushi800,
                                                indicatorColor = if (darkTheme) Krushi800 else Krushi100,
                                                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                            ),
                                            modifier = Modifier.testTag("bottom_nav_${tab.route}")
                                        )
                                    }
                                }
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

    val modules = listOf(
        MoreMenuOption(
            route = AppRoutes.FARM_CROP,
            title = strings.activeCrops,
            icon = Icons.Default.Eco,
            iconBgLight = Krushi100,
            iconTintLight = Krushi800,
            iconBgDark = Krushi800,
            iconTintDark = Krushi100
        ),
        MoreMenuOption(
            route = AppRoutes.EXPENSE_INCOME,
            title = strings.sharedAgreements,
            icon = Icons.Default.AccountBalance,
            iconBgLight = PastelAmberBgLight,
            iconTintLight = PastelAmberIconLight,
            iconBgDark = PastelAmberBgDark,
            iconTintDark = PastelAmberIconDark
        ),
        MoreMenuOption(
            route = AppRoutes.INVENTORY,
            title = strings.inventoryStock,
            icon = Icons.Default.Inventory,
            iconBgLight = PastelEmeraldBgLight,
            iconTintLight = PastelEmeraldIconLight,
            iconBgDark = PastelEmeraldBgDark,
            iconTintDark = PastelEmeraldIconDark
        ),
        MoreMenuOption(
            route = AppRoutes.IRRIGATION,
            title = strings.irrigationSchedules,
            icon = Icons.Default.WaterDrop,
            iconBgLight = PastelSkyBgLight,
            iconTintLight = PastelSkyIconLight,
            iconBgDark = PastelSkyBgDark,
            iconTintDark = PastelSkyIconDark
        ),
        MoreMenuOption(
            route = AppRoutes.LABOUR,
            title = strings.labourAttendance,
            icon = Icons.Default.Groups,
            iconBgLight = PastelPurpleBgLight,
            iconTintLight = PastelPurpleIconLight,
            iconBgDark = PastelPurpleBgDark,
            iconTintDark = PastelPurpleIconDark
        ),
        MoreMenuOption(
            route = AppRoutes.HARVEST_SALES,
            title = strings.harvestSaleTitle,
            icon = Icons.Default.Agriculture,
            iconBgLight = PastelTealBgLight,
            iconTintLight = PastelTealIconLight,
            iconBgDark = PastelTealBgDark,
            iconTintDark = PastelTealIconDark
        ),
        MoreMenuOption(
            route = AppRoutes.FINANCIAL_REPORTS,
            title = strings.pdfReports,
            icon = Icons.Default.PictureAsPdf,
            iconBgLight = PastelRoseBgLight,
            iconTintLight = PastelRoseIconLight,
            iconBgDark = PastelRoseBgDark,
            iconTintDark = PastelRoseIconDark
        ),
        MoreMenuOption(
            route = AppRoutes.FARM_ORGANIZER,
            title = if (authState.language == AppLanguage.MARATHI) "स्मरणपत्रे, देणे-घेणे आणि नोंदी" else "Reminders, Give & Take, Notes",
            icon = Icons.Default.Event,
            iconBgLight = PastelSkyBgLight,
            iconTintLight = PastelSkyIconLight,
            iconBgDark = PastelSkyBgDark,
            iconTintDark = PastelSkyIconDark
        ),
        MoreMenuOption(
            route = AppRoutes.FARM_DOCUMENTS,
            title = if (authState.language == AppLanguage.MARATHI) "शेतीची कागदपत्रे" else "Farm Documents",
            icon = Icons.Default.Folder,
            iconBgLight = PastelAmberBgLight,
            iconTintLight = PastelAmberIconLight,
            iconBgDark = PastelAmberBgDark,
            iconTintDark = PastelAmberIconDark
        )
    )

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            Surface(
                color = MaterialTheme.colorScheme.background,
                tonalElevation = 0.dp,
                shadowElevation = 0.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isMarathi) "अधिक साधने आणि सेटिंग्ज" else "More Tools & Settings",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            item {
                Column(
                    modifier = Modifier.widthIn(max = 600.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // 1. Modules List Card
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            modules.forEachIndexed { index, option ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { onNavigate(option.route) }
                                        .padding(horizontal = 16.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = if (isDark) option.iconBgDark else option.iconBgLight,
                                            modifier = Modifier.size(36.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    imageVector = option.icon,
                                                    contentDescription = null,
                                                    tint = if (isDark) option.iconTintDark else option.iconTintLight,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Text(
                                            text = option.title,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                    Icon(
                                        imageVector = Icons.Default.ChevronRight,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                if (index < modules.lastIndex) {
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                }
                            }
                        }
                    }

                    // 2. Preferences & Logout Card
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Default.Language,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Text(
                                        text = if (isMarathi) "ॲपची भाषा (Language)" else "App Language",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }

                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (isDark) Krushi800 else Krushi100,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable {
                                            val next = if (isMarathi) AppLanguage.ENGLISH else AppLanguage.MARATHI
                                            onToggleLanguage(next)
                                        }
                                ) {
                                    Text(
                                        text = if (isMarathi) "मराठी → EN" else "English → मराठी",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isDark) Krushi100 else Krushi800,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                    )
                                }
                            }

                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Default.DarkMode,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Text(
                                        text = if (isMarathi) "थीम मोड (Theme)" else "Theme Mode",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }

                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable {
                                            val next = when (authState.themeMode) {
                                                ThemeMode.LIGHT -> ThemeMode.DARK
                                                ThemeMode.DARK -> ThemeMode.SYSTEM
                                                ThemeMode.SYSTEM -> ThemeMode.LIGHT
                                            }
                                            onSetThemeMode(next)
                                        }
                                ) {
                                    Text(
                                        text = authState.themeMode.name,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                    )
                                }
                            }

                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                            Button(
                                onClick = onLogout,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("more_logout_button"),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.error,
                                    contentColor = Color.White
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
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
