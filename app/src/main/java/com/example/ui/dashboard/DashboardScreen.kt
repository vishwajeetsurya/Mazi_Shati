package com.example.ui.dashboard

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
import androidx.compose.material.icons.automirrored.filled.TrendingDown
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Agriculture
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.Eco
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Handshake
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Timeline
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.auth.AuthUiState
import com.example.ui.components.BadgeStatus
import com.example.ui.components.EmeraldCard
import com.example.ui.components.EmeraldComparisonProgressCard
import com.example.ui.components.EmeraldDashboardTopBar
import com.example.ui.components.EmeraldHeroKpiSection
import com.example.ui.components.EmeraldIconBadge
import com.example.ui.components.EmeraldKpiSummaryCard
import com.example.ui.components.EmeraldPrimaryButton
import com.example.ui.components.EmeraldQuickActionTile
import com.example.ui.components.EmeraldSummaryBannerCard
import com.example.ui.components.ListItemCard
import com.example.ui.components.ProfileAvatar
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusBadge
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.ThemeMode
import com.example.ui.theme.EmeraldBackground
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldMintAccent
import com.example.ui.theme.EmeraldOutline
import com.example.ui.theme.EmeraldPrimaryText
import com.example.ui.theme.EmeraldSecondaryText
import com.example.ui.theme.EmeraldSurface
import com.example.ui.theme.StatusErrorTextDark
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private data class DrawerNavOption(
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val onClick: () -> Unit
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    state: AuthUiState,
    dashboardSummaryState: DashboardSummaryUiState,
    farmsCount: Int = dashboardSummaryState.farmsCount,
    onLogout: () -> Unit,
    onNavigateToCrops: () -> Unit,
    onAddFirstFarm: () -> Unit = onNavigateToCrops,
    onNavigateToExpenses: () -> Unit,
    onNavigateToInventory: () -> Unit,
    onNavigateToLabour: () -> Unit,
    onNavigateToBatai: () -> Unit = {},
    onNavigateToHarvestSales: () -> Unit = {},
    onNavigateToIrrigation: () -> Unit = {},
    onNavigateToReports: () -> Unit = {},
    onNavigateToOrganizer: () -> Unit = {},
    onNavigateToDocuments: () -> Unit = {},
    onNavigateToDebugInfo: () -> Unit = {},
    onSyncClick: () -> Unit,
    onToggleLanguage: (AppLanguage) -> Unit,
    @Suppress("UNUSED_PARAMETER") onSetThemeMode: (ThemeMode) -> Unit,
    modifier: Modifier = Modifier
) {
    val isMarathi = state.language == AppLanguage.MARATHI
    var showMenuSheet by remember { mutableStateOf(false) }
    var showProfileSheet by remember { mutableStateOf(false) }
    var selectedFarmMode by remember { mutableStateOf("OWNER") } // Strict separation: "OWNER" or "BATAI"
    val isBataiMode = selectedFarmMode == "BATAI"

    val displayedIncome = if (isBataiMode) {
        dashboardSummaryState.bataiIncome
    } else {
        dashboardSummaryState.ownerIncome
    }
    val displayedExpense = if (isBataiMode) {
        dashboardSummaryState.bataiExpense
    } else {
        dashboardSummaryState.ownerExpense
    }
    val displayedNetProfit = if (isBataiMode) {
        dashboardSummaryState.bataiNetProfit
    } else {
        dashboardSummaryState.ownerNetProfit
    }
    val filteredActivities = remember(dashboardSummaryState.recentActivities, isBataiMode) {
        dashboardSummaryState.recentActivities
            .filter { it.isBataiFarm == isBataiMode }
            .take(5)
    }

    val effectiveFarmsCount = maxOf(farmsCount, dashboardSummaryState.farmsCount)
    val isFirstTimeNoFarm = effectiveFarmsCount == 0 && dashboardSummaryState.activeCropsCount == 0

    val farmerName = state.registeredFarmerName.ifBlank {
        if (isMarathi) "शेतकरी मित्र" else "Farmer"
    }
    val village = dashboardSummaryState.primaryFarmLocation.ifBlank {
        state.registeredVillage.ifBlank {
            if (isMarathi) "महाराष्ट्र" else "Maharashtra"
        }
    }
    val modeAcres = if (isBataiMode) dashboardSummaryState.bataiAcres else dashboardSummaryState.ownerAcres
    val formattedAcres = remember(modeAcres) {
        if (modeAcres % 1.0 == 0.0) modeAcres.toLong().toString()
        else String.format(Locale.US, "%.1f", modeAcres)
    }

    val topBarTitle = if (isMarathi) "स्मार्ट कृषी • खरीप २०२६" else "SMART KRUSHI • KHARIF 2026"
    val topBarSubtitle = if (isMarathi) {
        "$formattedAcres एकर • $village"
    } else {
        "$formattedAcres Acres • $village"
    }

    val cropSummarySubtitle = remember(
        modeAcres,
        isBataiMode,
        dashboardSummaryState.ownerFarmsCount,
        dashboardSummaryState.bataiFarmsCount,
        dashboardSummaryState.bataiNetSettlement,
        isMarathi
    ) {
        if (isBataiMode) {
            val settlement = dashboardSummaryState.bataiNetSettlement
            when {
                dashboardSummaryState.bataiFarmsCount == 0 ->
                    if (isMarathi) "बटाई शेती उपलब्ध नाही" else "No Batai-managed farms yet"
                settlement > 0.0 ->
                    if (isMarathi) "बटाईदाराकडून येणे: ${formatInr(settlement)}" else "Partner owes Owner: ${formatInr(settlement)}"
                settlement < 0.0 ->
                    if (isMarathi) "बटाईदाराला देणे: ${formatInr(kotlin.math.abs(settlement))}" else "Owner owes Partner: ${formatInr(kotlin.math.abs(settlement))}"
                else ->
                    if (isMarathi) "${dashboardSummaryState.bataiFarmsCount} बटाई शेत • $formattedAcres एकर" else "${dashboardSummaryState.bataiFarmsCount} Batai Farms • $formattedAcres Acres"
            }
        } else {
            when {
                dashboardSummaryState.ownerFarmsCount > 0 ->
                    if (isMarathi) "${dashboardSummaryState.ownerFarmsCount} मालकीची शेती • $formattedAcres एकर" else "${dashboardSummaryState.ownerFarmsCount} Owner Farms • $formattedAcres Acres"
                else ->
                    if (isMarathi) "० एकर सक्रिय • तुमचे पहिले शेत जोडा" else "0 Acres Active • Add your first farm"
            }
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = EmeraldBackground
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            item {
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 600.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        // ====================================================
                        // 1. TOP APP BAR
                        // ====================================================
                        EmeraldDashboardTopBar(
                            title = topBarTitle,
                            subtitle = topBarSubtitle,
                            onMenuClick = { showMenuSheet = true },
                            onProfileClick = { showProfileSheet = true }
                        )

                        // ====================================================
                        // 1B. STRICT OWNER FARMS vs BATAI FARMS MODE TOGGLE
                        // ====================================================
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            listOf(
                                "OWNER" to (if (isMarathi) "मालकीची शेती (${dashboardSummaryState.ownerFarmsCount})" else "Owner Farms (${dashboardSummaryState.ownerFarmsCount})"),
                                "BATAI" to (if (isMarathi) "बटाई शेती (${dashboardSummaryState.bataiFarmsCount})" else "Batai Farms (${dashboardSummaryState.bataiFarmsCount})")
                            ).forEach { (modeKey, modeLabel) ->
                                val isSelected = selectedFarmMode == modeKey
                                Surface(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable { selectedFarmMode = modeKey }
                                        .testTag("dashboard_scope_${modeKey.lowercase()}"),
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (isSelected) EmeraldContainer else EmeraldSurface,
                                    border = BorderStroke(
                                        1.dp,
                                        if (isSelected) EmeraldMintAccent else EmeraldOutline
                                    )
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 10.dp, vertical = 10.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = modeLabel,
                                            color = if (isSelected) EmeraldMintAccent else EmeraldSecondaryText,
                                            fontSize = 12.sp,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }

                        // ====================================================
                        // 2. UNBOXED HERO KPI SECTION (Directly on #071917)
                        // ====================================================
                        EmeraldHeroKpiSection(
                            overline = if (isBataiMode) {
                                if (isMarathi) "बटाई अंतिम हिशोब (NET SETTLEMENT)" else "BATAI NET SETTLEMENT"
                            } else {
                                if (isMarathi) "मालकी शेती निव्वळ नफा" else "OWNER FARMS NET PROFIT"
                            },
                            heroAmount = if (isBataiMode) {
                                formatInr(kotlin.math.abs(dashboardSummaryState.bataiNetSettlement))
                            } else {
                                formatInr(displayedNetProfit)
                            },
                            subtitle = cropSummarySubtitle
                        )

                        // ====================================================
                        // 3. 2-COLUMN KPI SUMMARY ROW
                        // ====================================================
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            EmeraldKpiSummaryCard(
                                label = if (isBataiMode) {
                                    if (isMarathi) "बटाई उत्पन्न" else "BATAI INCOME"
                                } else {
                                    if (isMarathi) "मालकी उत्पन्न" else "OWNER INCOME"
                                },
                                value = formatInr(displayedIncome),
                                subtitle = if (isBataiMode) {
                                    if (isMarathi) "फक्त बटाई शेती विक्री" else "Batai Farms Only"
                                } else {
                                    if (isMarathi) "फक्त मालकी शेती विक्री" else "Owner Farms Only"
                                },
                                icon = Icons.AutoMirrored.Filled.TrendingUp,
                                onClick = onNavigateToHarvestSales,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("kpi_total_income_card")
                            )
                            EmeraldKpiSummaryCard(
                                label = if (isBataiMode) {
                                    if (isMarathi) "बटाई खर्च" else "BATAI EXPENSES"
                                } else {
                                    if (isMarathi) "मालकी खर्च" else "OWNER EXPENSES"
                                },
                                value = formatInr(displayedExpense),
                                subtitle = if (isBataiMode) {
                                    if (isMarathi) "फक्त बटाई शेती खर्च" else "Batai Farms Only"
                                } else {
                                    if (isMarathi) "फक्त मालकी शेती खर्च" else "Owner Farms Only"
                                },
                                icon = Icons.AutoMirrored.Filled.TrendingDown,
                                onClick = onNavigateToExpenses,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("kpi_total_expenses_card")
                            )
                        }

                        // ====================================================
                        // 3B. BATAI SHARES & FAMILY LABOUR CREDIT STRIP (Batai Mode Only)
                        // ====================================================
                        if (isBataiMode) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                EmeraldKpiSummaryCard(
                                    label = if (isMarathi) "मालक वाटा" else "OWNER SHARE",
                                    value = formatInr(dashboardSummaryState.bataiOwnerShare),
                                    subtitle = if (isMarathi) "बटाई निव्वळ वाटा" else "Owner net share",
                                    icon = Icons.Default.AccountBalance,
                                    onClick = onNavigateToReports,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("kpi_batai_owner_share_card")
                                )
                                EmeraldKpiSummaryCard(
                                    label = if (isMarathi) "बटाईदार वाटा" else "BATAIDAR SHARE",
                                    value = formatInr(dashboardSummaryState.bataiPartnerShare),
                                    subtitle = if (dashboardSummaryState.bataiFamilyLabourCredit > 0.0) {
                                        if (isMarathi) "+कुटुंब मजुरी ${formatInr(dashboardSummaryState.bataiFamilyLabourCredit)}"
                                        else "+Family Labour ${formatInr(dashboardSummaryState.bataiFamilyLabourCredit)}"
                                    } else {
                                        if (isMarathi) "बटाईदार निव्वळ वाटा" else "Partner net share"
                                    },
                                    icon = Icons.Default.Handshake,
                                    onClick = onNavigateToBatai,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("kpi_batai_partner_share_card")
                                )
                            }
                        }

                        // ====================================================
                        // 4. 4-COLUMN QUICK ACTION GRID
                        // ====================================================
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            EmeraldQuickActionTile(
                                label = if (isMarathi) "अहवाल" else "Reports",
                                icon = Icons.Default.BarChart,
                                onClick = onNavigateToReports,
                                testTag = "quick_action_reports",
                                modifier = Modifier.weight(1f)
                            )
                            EmeraldQuickActionTile(
                                label = if (isMarathi) "बटाई" else "Bataai",
                                icon = Icons.Default.Handshake,
                                onClick = onNavigateToBatai,
                                testTag = "quick_action_bataai",
                                modifier = Modifier.weight(1f)
                            )
                            EmeraldQuickActionTile(
                                label = if (isMarathi) "साठा" else "Stock",
                                icon = Icons.Default.Inventory2,
                                onClick = onNavigateToInventory,
                                testTag = "quick_action_stock",
                                modifier = Modifier.weight(1f)
                            )
                            EmeraldQuickActionTile(
                                label = if (isMarathi) "यंत्रसामग्री" else "Machinery",
                                icon = Icons.Default.Agriculture,
                                onClick = onNavigateToExpenses,
                                testTag = "quick_action_machinery",
                                modifier = Modifier.weight(1f)
                            )
                        }

                        // ====================================================
                        // 5. COMPARISON PROGRESS CARD ("Current Cycle Overview")
                        // ====================================================
                        EmeraldComparisonProgressCard(
                            title = if (isBataiMode) {
                                if (isMarathi) "बटाई हंगाम आढावा" else "Batai Farms Cycle Overview"
                            } else {
                                if (isMarathi) "मालकी शेती हंगाम आढावा" else "Owner Farms Cycle Overview"
                            },
                            subtitle = if (isMarathi) "उत्पन्न आणि खर्चाचे प्रमाण" else "Income vs. Expense ratio",
                            headerIcon = Icons.Default.Timeline,
                            incomeLabel = if (isMarathi) "उत्पन्न" else "Income",
                            incomeFormatted = formatInr(displayedIncome),
                            incomeAmount = displayedIncome,
                            expenseLabel = if (isMarathi) "खर्च" else "Expenses",
                            expenseFormatted = formatInr(displayedExpense),
                            expenseAmount = displayedExpense,
                            onClick = onNavigateToReports,
                            modifier = Modifier.testTag("cycle_overview_card")
                        )

                        // ====================================================
                        // 6. BOTTOM SUMMARY BANNER CARD
                        // ====================================================
                        EmeraldSummaryBannerCard(
                            title = if (isMarathi) "हा हंगाम आतापर्यंत" else "This season so far",
                            subtitle = if (isBataiMode) {
                                if (isMarathi) "फक्त बटाई शेती व करार हिशोब" else "Batai farms & partner settlement ledger"
                            } else {
                                if (isMarathi) "फक्त मालकीच्या शेतीचा हिशोब" else "Owner-managed farms ledger"
                            },
                            actionText = if (isMarathi) "अहवाल" else "Report",
                            onActionClick = onNavigateToReports,
                            icon = Icons.Default.GridView,
                            modifier = Modifier.testTag("season_summary_banner")
                        )

                        // First-Time Onboarding Prompt (when 0 farms exist, below the 6 core fintech cards)
                        if (isFirstTimeNoFarm) {
                            FirstTimeAddFarmBanner(
                                isMarathi = isMarathi,
                                onAddFirstFarmClick = onAddFirstFarm
                            )
                        }

                        // Recent Activity Section (strictly scoped to active Owner vs Batai mode)
                        if (filteredActivities.isNotEmpty()) {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                SectionHeader(
                                    title = if (isBataiMode) {
                                        if (isMarathi) "बटाई शेती व्यवहार" else "Batai Farms Ledger"
                                    } else {
                                        if (isMarathi) "मालकी शेती व्यवहार" else "Owner Farms Ledger"
                                    },
                                    subtitle = if (isMarathi) "ताजे खर्च आणि विक्री नोंदी" else "Latest recorded farm entries",
                                    actionLabel = if (isMarathi) "सर्व पहा" else "View All",
                                    onActionClick = onNavigateToExpenses
                                )

                                filteredActivities.forEach { activity ->
                                    val dateStr = remember(activity.dateMillis) {
                                        SimpleDateFormat("dd MMM", Locale.getDefault()).format(Date(activity.dateMillis))
                                    }
                                    ListItemCard(
                                        title = activity.title,
                                        subtitle = activity.subtitle.ifBlank { dateStr },
                                        supportingText = dateStr,
                                        icon = if (activity.isIncome) Icons.Default.Agriculture else Icons.Default.AccountBalance,
                                        iconBgColor = EmeraldContainer,
                                        iconTintColor = EmeraldMintAccent,
                                        trailingTitle = (if (activity.isIncome) "+" else "-") + formatInr(activity.amountRupees),
                                        trailingTitleColor = if (activity.isIncome) EmeraldMintAccent else EmeraldPrimaryText,
                                        badgeText = if (activity.isIncome) {
                                            if (isMarathi) "विक्री" else "Income"
                                        } else {
                                            if (isMarathi) "खर्च" else "Expense"
                                        },
                                        badgeStatus = if (activity.isIncome) BadgeStatus.SUCCESS else BadgeStatus.WARNING,
                                        onClick = if (activity.isIncome) onNavigateToHarvestSales else onNavigateToExpenses
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // ========================================================================
    // DRAWER NAVIGATION BOTTOM SHEET (Left Hamburger Menu)
    // ========================================================================
    if (showMenuSheet) {
        val menuOptions = listOf(
            DrawerNavOption(
                title = if (isMarathi) "शेत आणि पिके" else "Farms & Crops",
                subtitle = if (isMarathi) "$effectiveFarmsCount शेत • ${dashboardSummaryState.activeCropsCount} पिके" else "$effectiveFarmsCount Farms • ${dashboardSummaryState.activeCropsCount} Crops",
                icon = Icons.Default.Eco,
                onClick = { showMenuSheet = false; onNavigateToCrops() }
            ),
            DrawerNavOption(
                title = if (isMarathi) "खर्च व्यवस्थापन" else "Farm Expenses",
                subtitle = if (isMarathi) "बियाणे, खते, यंत्रसामग्री व वाटप" else "Seeds, fertilizer, machinery & splits",
                icon = Icons.Default.ReceiptLong,
                onClick = { showMenuSheet = false; onNavigateToExpenses() }
            ),
            DrawerNavOption(
                title = if (isMarathi) "बटाई करार आणि भागीदार" else "Bataai Partners & Agreements",
                subtitle = if (isMarathi) "नफा-खर्च वाटणी नियम" else "Profit & expense split rules",
                icon = Icons.Default.Handshake,
                onClick = { showMenuSheet = false; onNavigateToBatai() }
            ),
            DrawerNavOption(
                title = if (isMarathi) "साठा व्यवस्थापन (Inventory)" else "Inventory & Stock",
                subtitle = if (isMarathi) "खते, बियाणे व कीटकनाशके साठा" else "Seeds, fertilizers & stock levels",
                icon = Icons.Default.Inventory2,
                onClick = { showMenuSheet = false; onNavigateToInventory() }
            ),
            DrawerNavOption(
                title = if (isMarathi) "कामगार आणि हजेरी" else "Workers & Labour",
                subtitle = if (isMarathi) "${dashboardSummaryState.workersCount} मजूर • हजेरी व उचल" else "${dashboardSummaryState.workersCount} Workers • Attendance & payouts",
                icon = Icons.Default.Groups,
                onClick = { showMenuSheet = false; onNavigateToLabour() }
            ),
            DrawerNavOption(
                title = if (isMarathi) "सिंचन नोंदी" else "Irrigation Logs",
                subtitle = if (isMarathi) "पाणी पाळी आणि वेळ" else "Watering schedules & duration",
                icon = Icons.Default.WaterDrop,
                onClick = { showMenuSheet = false; onNavigateToIrrigation() }
            ),
            DrawerNavOption(
                title = if (isMarathi) "काढणी व विक्री" else "Harvest & Sales",
                subtitle = if (isMarathi) "उत्पादन लॉट आणि व्यापारी विक्री" else "Harvest lots, buyers & revenue",
                icon = Icons.Default.Agriculture,
                onClick = { showMenuSheet = false; onNavigateToHarvestSales() }
            ),
            DrawerNavOption(
                title = if (isMarathi) "आर्थिक अहवाल व PDF" else "Financial Reports & PDF",
                subtitle = if (isMarathi) "नफा-तोटा, ROI व बटाई हिशोब" else "P&L analytics, settlement & export",
                icon = Icons.Default.PictureAsPdf,
                onClick = { showMenuSheet = false; onNavigateToReports() }
            ),
            DrawerNavOption(
                title = if (isMarathi) "शेती आयोजक" else "Farm Organizer",
                subtitle = if (isMarathi) "स्मरणपत्रे व देणे-घेणे" else "Activity calendar & field notes",
                icon = Icons.Default.Event,
                onClick = { showMenuSheet = false; onNavigateToOrganizer() }
            ),
            DrawerNavOption(
                title = if (isMarathi) "कागदपत्रे (Vault)" else "Farm Documents",
                subtitle = if (isMarathi) "७/१२ उतारा, करार व पावत्या" else "Land records, bills & agreements",
                icon = Icons.Default.Folder,
                onClick = { showMenuSheet = false; onNavigateToDocuments() }
            ),
            DrawerNavOption(
                title = if (isMarathi) "फायरबेस डीबग माहिती" else "Firebase Debug Info",
                subtitle = if (isMarathi) "प्रोडक्शन प्रोजेक्ट ID, API Key आणि Auth तपासणी" else "Verify Project ID, API Key prefix & Auth state",
                icon = Icons.Default.BugReport,
                onClick = { showMenuSheet = false; onNavigateToDebugInfo() }
            )
        )

        ModalBottomSheet(
            onDismissRequest = { showMenuSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = EmeraldSurface,
            contentColor = EmeraldPrimaryText
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                contentPadding = PaddingValues(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    Text(
                        text = if (isMarathi) "स्मार्ट कृषी विभाग" else "Smart Krushi Modules",
                        color = EmeraldPrimaryText,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(bottom = 6.dp)
                    )
                }
                items(menuOptions.size) { index ->
                    val opt = menuOptions[index]
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable(onClick = opt.onClick),
                        shape = RoundedCornerShape(14.dp),
                        color = EmeraldBackground,
                        border = BorderStroke(1.dp, EmeraldOutline)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            EmeraldIconBadge(
                                icon = opt.icon,
                                size = 38.dp,
                                iconSize = 19.dp,
                                cornerRadius = 10.dp
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = opt.title,
                                    color = EmeraldPrimaryText,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = opt.subtitle,
                                    color = EmeraldSecondaryText,
                                    fontSize = 12.sp
                                )
                            }
                            Icon(
                                imageVector = Icons.Default.ChevronRight,
                                contentDescription = null,
                                tint = EmeraldSecondaryText
                            )
                        }
                    }
                }
            }
        }
    }

    // ========================================================================
    // PROFILE & ACCOUNT BOTTOM SHEET (Right Profile Icon)
    // ========================================================================
    if (showProfileSheet) {
        ModalBottomSheet(
            onDismissRequest = { showProfileSheet = false },
            containerColor = EmeraldSurface,
            contentColor = EmeraldPrimaryText
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    ProfileAvatar(
                        name = farmerName,
                        size = 54.dp,
                        containerColor = EmeraldContainer,
                        contentColor = EmeraldMintAccent
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = farmerName,
                            color = EmeraldPrimaryText,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "+91 ${state.registeredPhone.ifBlank { "-" }} • $village",
                            color = EmeraldSecondaryText,
                            fontSize = 13.sp
                        )
                    }
                    StatusBadge(
                        text = if (isMarathi) "मालक" else "Owner",
                        status = BadgeStatus.SUCCESS
                    )
                }

                HorizontalDivider(color = EmeraldOutline)

                // Cloud Sync Row
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { onSyncClick() },
                    shape = RoundedCornerShape(14.dp),
                    color = EmeraldBackground,
                    border = BorderStroke(1.dp, EmeraldOutline)
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        EmeraldIconBadge(
                            icon = if (dashboardSummaryState.syncState is SyncState.Success) Icons.Default.CloudDone else Icons.Default.CloudSync,
                            size = 36.dp,
                            iconSize = 18.dp
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isMarathi) "क्लाउड सिंक स्थिती" else "Cloud Firestore Sync",
                                color = EmeraldPrimaryText,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = when (val s = dashboardSummaryState.syncState) {
                                    is SyncState.Success -> s.message
                                    is SyncState.Syncing -> if (isMarathi) "सिंक सुरू आहे..." else "Syncing..."
                                    is SyncState.Error -> s.error
                                    else -> if (isMarathi) "रिअल-टाइम डेटा सक्रिय" else "Real-time cloud persistence active"
                                },
                                color = EmeraldSecondaryText,
                                fontSize = 12.sp
                            )
                        }
                    }
                }

                // Language Switch Row
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable {
                            val next = if (isMarathi) AppLanguage.ENGLISH else AppLanguage.MARATHI
                            onToggleLanguage(next)
                        },
                    shape = RoundedCornerShape(14.dp),
                    color = EmeraldBackground,
                    border = BorderStroke(1.dp, EmeraldOutline)
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        EmeraldIconBadge(
                            icon = Icons.Default.Language,
                            size = 36.dp,
                            iconSize = 18.dp
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isMarathi) "भाषा बदला (English / मराठी)" else "App Language (English / मराठी)",
                                color = EmeraldPrimaryText,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = if (isMarathi) "सध्याची भाषा: मराठी" else "Current: English",
                                color = EmeraldSecondaryText,
                                fontSize = 12.sp
                            )
                        }
                        StatusBadge(
                            text = if (isMarathi) "EN करा" else "मराठी",
                            status = BadgeStatus.SUCCESS
                        )
                    }
                }

                // Firebase Debug Info Row
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable {
                            showProfileSheet = false
                            onNavigateToDebugInfo()
                        }
                        .testTag("dashboard_sheet_debug_info_button"),
                    shape = RoundedCornerShape(14.dp),
                    color = EmeraldBackground,
                    border = BorderStroke(1.dp, EmeraldOutline)
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        EmeraldIconBadge(
                            icon = Icons.Default.BugReport,
                            size = 36.dp,
                            iconSize = 18.dp
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isMarathi) "फायरबेस डीबग माहिती (Debug Info)" else "Firebase & APK Debug Info",
                                color = EmeraldPrimaryText,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = if (isMarathi) "प्रोजेक्ट ID, API Key पूर्वपद आणि Auth स्थिती" else "Verify Project ID, API Key prefix & Auth state",
                                color = EmeraldSecondaryText,
                                fontSize = 12.sp
                            )
                        }
                        Icon(
                            imageVector = Icons.Default.ChevronRight,
                            contentDescription = null,
                            tint = EmeraldSecondaryText
                        )
                    }
                }

                Button(
                    onClick = {
                        showProfileSheet = false
                        onLogout()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("dashboard_sheet_logout_button"),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer,
                        contentColor = StatusErrorTextDark
                    ),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.45f))
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ExitToApp,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (isMarathi) "लॉगआउट करा (Logout)" else "Sign Out",
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun FirstTimeAddFarmBanner(
    isMarathi: Boolean,
    onAddFirstFarmClick: () -> Unit
) {
    EmeraldCard(
        modifier = Modifier.testTag("first_time_add_farm_card"),
        cornerRadius = 16.dp,
        containerColor = EmeraldSurface,
        borderColor = EmeraldMintAccent.copy(alpha = 0.45f)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            StatusBadge(
                text = if (isMarathi) "पायरी ०१ • येथून सुरुवात करा" else "STEP 01 • GET STARTED",
                status = BadgeStatus.SUCCESS,
                icon = Icons.Default.Eco
            )
            Text(
                text = if (isMarathi) "प्रथम तुमचे शेत आणि पीक जोडा" else "Set Up Your First Farm & Crop",
                color = EmeraldPrimaryText,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = if (isMarathi) {
                    "खर्च, बटाई करार, सिंचन आणि नफा-तोटा अहवाल सुरू करण्यासाठी प्रथम तुमचे शेत आणि हंगामातील पीक नोंदवा."
                } else {
                    "Configure your farm name, land area, and seasonal crop to unlock expenses, Batai splits, and analytics."
                },
                color = EmeraldSecondaryText,
                fontSize = 13.sp,
                lineHeight = 18.sp
            )
            EmeraldPrimaryButton(
                text = if (isMarathi) "पहिले शेत आणि पीक जोडा" else "Add First Farm & Crop",
                onClick = onAddFirstFarmClick,
                icon = Icons.Default.Add,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("btn_add_first_farm")
            )
        }
    }
}

private fun formatInr(amount: Double): String {
    val rounded = kotlin.math.round(amount).toLong()
    return if (rounded < 0) {
        "-₹%,d".format(Locale("en", "IN"), kotlin.math.abs(rounded))
    } else {
        "₹%,d".format(Locale("en", "IN"), rounded)
    }
}
