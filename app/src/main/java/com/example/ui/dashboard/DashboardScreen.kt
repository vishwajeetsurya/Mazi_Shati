package com.example.ui.dashboard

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingDown
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Agriculture
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.Eco
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Handshake
import androidx.compose.material.icons.filled.Inventory
import androidx.compose.material.icons.filled.Landscape
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.auth.AuthUiState
import com.example.ui.components.BadgeStatus
import com.example.ui.components.BentoNavigationCard
import com.example.ui.components.GreetingHeader
import com.example.ui.components.HeroKpiCard
import com.example.ui.components.HeroMetricItem
import com.example.ui.components.ListItemCard
import com.example.ui.components.PrimaryButton
import com.example.ui.components.SecondaryButton
import com.example.ui.components.SectionHeader
import com.example.ui.components.StandardTonalCard
import com.example.ui.components.StatusBadge
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.ThemeMode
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
import com.example.ui.theme.PastelOrangeBgDark
import com.example.ui.theme.PastelOrangeBgLight
import com.example.ui.theme.PastelOrangeIconDark
import com.example.ui.theme.PastelOrangeIconLight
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
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private data class BentoNavItem(
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val iconBgLight: Color,
    val iconTintLight: Color,
    val iconBgDark: Color,
    val iconTintDark: Color,
    val badgeText: String? = null,
    val onClick: () -> Unit
)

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
    onSyncClick: () -> Unit,
    onToggleLanguage: (AppLanguage) -> Unit,
    onSetThemeMode: (ThemeMode) -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = state.strings
    val isMarathi = state.language == AppLanguage.MARATHI
    val isDark = when (state.themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    val effectiveFarmsCount = maxOf(farmsCount, dashboardSummaryState.farmsCount)
    val isFirstTimeNoFarm = effectiveFarmsCount == 0 && dashboardSummaryState.activeCropsCount == 0

    val formattedDate = remember(isMarathi) {
        val locale = if (isMarathi) Locale("mr", "IN") else Locale.ENGLISH
        SimpleDateFormat("EEE, dd MMM yyyy", locale).format(Date())
    }

    val farmerName = state.registeredFarmerName.ifBlank {
        if (isMarathi) "शेतकरी मित्र" else "Farmer"
    }
    val village = state.registeredVillage.ifBlank {
        if (isMarathi) "महाराष्ट्र" else "Maharashtra"
    }

    // Section 3: Responsive 2-column Bento Grid of Core Modules
    val bentoItems = listOf(
        BentoNavItem(
            title = strings.activeCrops,
            subtitle = if (isMarathi) {
                if (effectiveFarmsCount == 0) "शेत आणि हंगामी पिके जोडा"
                else "शेत: $effectiveFarmsCount • पिके: ${dashboardSummaryState.activeCropsCount}"
            } else {
                if (effectiveFarmsCount == 0) "Add farms & seasonal crops"
                else "Farms: $effectiveFarmsCount • Crops: ${dashboardSummaryState.activeCropsCount}"
            },
            icon = Icons.Default.Eco,
            iconBgLight = Krushi100,
            iconTintLight = Krushi800,
            iconBgDark = Krushi800,
            iconTintDark = Krushi100,
            badgeText = if (effectiveFarmsCount > 0) "$effectiveFarmsCount" else null,
            onClick = if (isFirstTimeNoFarm) onAddFirstFarm else onNavigateToCrops
        ),
        BentoNavItem(
            title = if (isMarathi) "बटाई करार" else "Batai Partners",
            subtitle = if (isMarathi) "५०:५० / ६०:४० नफा आणि खर्च नियम" else "50:50 / 60:40 split & partner rules",
            icon = Icons.Default.Handshake,
            iconBgLight = PastelOrangeBgLight,
            iconTintLight = PastelOrangeIconLight,
            iconBgDark = PastelOrangeBgDark,
            iconTintDark = PastelOrangeIconDark,
            onClick = onNavigateToBatai
        ),
        BentoNavItem(
            title = strings.sharedAgreements,
            subtitle = if (isMarathi) "शेती खर्च आणि पीक वाटणी" else "Track farm & crop expenses",
            icon = Icons.Default.AccountBalance,
            iconBgLight = PastelAmberBgLight,
            iconTintLight = PastelAmberIconLight,
            iconBgDark = PastelAmberBgDark,
            iconTintDark = PastelAmberIconDark,
            onClick = onNavigateToExpenses
        ),
        BentoNavItem(
            title = strings.inventoryStock,
            subtitle = if (isMarathi) "बियाणे, खते आणि माल साठा" else "Seeds, fertilizers & stock",
            icon = Icons.Default.Inventory,
            iconBgLight = PastelEmeraldBgLight,
            iconTintLight = PastelEmeraldIconLight,
            iconBgDark = PastelEmeraldBgDark,
            iconTintDark = PastelEmeraldIconDark,
            onClick = onNavigateToInventory
        ),
        BentoNavItem(
            title = strings.labourAttendance,
            subtitle = if (isMarathi) {
                if (dashboardSummaryState.workersCount == 0) "हजेरी, उचल आणि पगार"
                else "कामगार: ${dashboardSummaryState.workersCount} • हजेरी व पगार"
            } else {
                if (dashboardSummaryState.workersCount == 0) "Attendance, advances & wages"
                else "Workers: ${dashboardSummaryState.workersCount} • Attendance"
            },
            icon = Icons.Default.Groups,
            iconBgLight = PastelPurpleBgLight,
            iconTintLight = PastelPurpleIconLight,
            iconBgDark = PastelPurpleBgDark,
            iconTintDark = PastelPurpleIconDark,
            badgeText = if (dashboardSummaryState.workersCount > 0) "${dashboardSummaryState.workersCount}" else null,
            onClick = onNavigateToLabour
        ),
        BentoNavItem(
            title = strings.irrigationSchedules,
            subtitle = if (isMarathi) "पाणी नियोजन आणि सिंचन नोंदी" else "Watering schedules & logs",
            icon = Icons.Default.WaterDrop,
            iconBgLight = PastelSkyBgLight,
            iconTintLight = PastelSkyIconLight,
            iconBgDark = PastelSkyBgDark,
            iconTintDark = PastelSkyIconDark,
            onClick = onNavigateToIrrigation
        ),
        BentoNavItem(
            title = strings.harvestSaleTitle,
            subtitle = if (isMarathi) "काढणी नोंदी, लॉट आणि विक्री" else "Harvest lots, buyers & sales",
            icon = Icons.Default.Agriculture,
            iconBgLight = PastelTealBgLight,
            iconTintLight = PastelTealIconLight,
            iconBgDark = PastelTealBgDark,
            iconTintDark = PastelTealIconDark,
            onClick = onNavigateToHarvestSales
        ),
        BentoNavItem(
            title = strings.pdfReports,
            subtitle = if (isMarathi) "पीक नफा-तोटा आणि बटाई हिशोब" else "Analytics, P&L & PDF reports",
            icon = Icons.Default.PictureAsPdf,
            iconBgLight = PastelRoseBgLight,
            iconTintLight = PastelRoseIconLight,
            iconBgDark = PastelRoseBgDark,
            iconTintDark = PastelRoseIconDark,
            onClick = onNavigateToReports
        )
    )

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            item {
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        modifier = Modifier.widthIn(max = 600.dp),
                        verticalArrangement = Arrangement.spacedBy(20.dp)
                    ) {
                        // ====================================================
                        // SECTION 1 — Greeting Header
                        // ====================================================
                        GreetingHeader(
                            greeting = if (isMarathi) "नमस्कार" else "Namaskar",
                            userName = farmerName,
                            currentDate = "$formattedDate • 📍 $village",
                            actions = {
                                IconButton(
                                    onClick = onSyncClick,
                                    enabled = dashboardSummaryState.syncState !is SyncState.Syncing,
                                    modifier = Modifier
                                        .size(42.dp)
                                        .testTag("topbar_sync_button")
                                ) {
                                    Icon(
                                        imageVector = if (dashboardSummaryState.syncState is SyncState.Success) {
                                            Icons.Default.CloudDone
                                        } else {
                                            Icons.Default.CloudSync
                                        },
                                        contentDescription = "Sync Cloud",
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }

                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .clickable {
                                            val next = if (state.language == AppLanguage.MARATHI) {
                                                AppLanguage.ENGLISH
                                            } else {
                                                AppLanguage.MARATHI
                                            }
                                            onToggleLanguage(next)
                                        }
                                        .testTag("dashboard_lang_toggle")
                                ) {
                                    Text(
                                        text = if (state.language == AppLanguage.MARATHI) "EN" else "मराठी",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        )

                        // First-Time Onboarding Prompt (when 0 farms exist)
                        if (isFirstTimeNoFarm) {
                            FirstTimeAddFarmBanner(
                                isMarathi = isMarathi,
                                isDark = isDark,
                                onAddFirstFarmClick = onAddFirstFarm
                            )
                        }

                        // ====================================================
                        // SECTION 2 — Hero KPI Card (24dp Radius, 3 Translucent Metric Boxes)
                        // ====================================================
                        HeroKpiCard(
                            title = if (isMarathi) "हंगाम आर्थिक सारांश" else "Season Financial Summary",
                            primaryValue = formatInr(dashboardSummaryState.netProfit),
                            subtitle = if (isMarathi) {
                                "${strings.netProfitLabel} • $effectiveFarmsCount शेत • ${dashboardSummaryState.activeCropsCount} सक्रिय पिके"
                            } else {
                                "${strings.netProfitLabel} • $effectiveFarmsCount Farms • ${dashboardSummaryState.activeCropsCount} Active Crops"
                            },
                            badgeText = if (isMarathi) "खरीप २०२६" else "Kharif 2026",
                            metrics = listOf(
                                HeroMetricItem(
                                    icon = Icons.AutoMirrored.Filled.TrendingUp,
                                    value = formatInr(dashboardSummaryState.totalIncome),
                                    label = strings.totalIncomeLabel
                                ),
                                HeroMetricItem(
                                    icon = Icons.AutoMirrored.Filled.TrendingDown,
                                    value = formatInr(dashboardSummaryState.totalExpense),
                                    label = strings.totalExpenseLabel
                                ),
                                HeroMetricItem(
                                    icon = Icons.Default.AccountBalanceWallet,
                                    value = formatInr(dashboardSummaryState.netProfit),
                                    label = strings.netProfitLabel
                                )
                            )
                        )

                        // ====================================================
                        // SECTION 3 — Bento Grid (Responsive 2-Column Navigation Cards)
                        // ====================================================
                        Column(
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            SectionHeader(
                                title = if (isMarathi) "शेती व्यवस्थापन विभाग" else "Farm Management Modules",
                                subtitle = if (isMarathi) "सर्व प्रमुख साधने एकाच ठिकाणी" else "Quick access to core operations",
                                actionLabel = if (isMarathi) "अहवाल पहा →" else "Analytics →",
                                onActionClick = onNavigateToReports
                            )

                            bentoItems.chunked(2).forEach { rowItems ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    rowItems.forEach { item ->
                                        BentoNavigationCard(
                                            title = item.title,
                                            subtitle = item.subtitle,
                                            icon = item.icon,
                                            iconBgColor = if (isDark) item.iconBgDark else item.iconBgLight,
                                            iconTintColor = if (isDark) item.iconTintDark else item.iconTintLight,
                                            badgeText = item.badgeText,
                                            onClick = item.onClick,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                    if (rowItems.size == 1) {
                                        Spacer(modifier = Modifier.weight(1f))
                                    }
                                }
                            }
                        }

                        // ====================================================
                        // SECTION 4 — Recent Activity & Farm Snapshot
                        // ====================================================
                        Column(
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            SectionHeader(
                                title = if (isMarathi) "अलीकडील घडामोडी" else "Recent Activity",
                                subtitle = if (isMarathi) "ताजे खर्च आणि विक्री व्यवहार" else "Latest recorded farm expenses and crop sales",
                                actionLabel = if (isMarathi) "सर्व खर्च" else "View All",
                                onActionClick = onNavigateToExpenses
                            )

                            if (dashboardSummaryState.recentActivities.isEmpty()) {
                                StandardTonalCard(
                                    onClick = onNavigateToExpenses
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Surface(
                                            modifier = Modifier.size(42.dp),
                                            shape = RoundedCornerShape(12.dp),
                                            color = MaterialTheme.colorScheme.primaryContainer
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    imageVector = Icons.Default.ReceiptLong,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                            }
                                        }
                                        Column(
                                            modifier = Modifier.weight(1f),
                                            verticalArrangement = Arrangement.spacedBy(2.dp)
                                        ) {
                                            Text(
                                                text = if (isMarathi) "अद्याप कोणताही व्यवहार नोंदवलेला नाही" else "No recent transactions yet",
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                            Text(
                                                text = if (isMarathi) "पहिला शेती खर्च किंवा विक्री नोंदवण्यासाठी येथे टॅप करा" else "Tap to record your first farm expense or crop sale",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            } else {
                                dashboardSummaryState.recentActivities.forEach { activity ->
                                    val dateStr = remember(activity.dateMillis) {
                                        SimpleDateFormat("dd MMM", Locale.getDefault()).format(Date(activity.dateMillis))
                                    }
                                    ListItemCard(
                                        title = activity.title,
                                        subtitle = activity.subtitle.ifBlank { dateStr },
                                        supportingText = dateStr,
                                        icon = if (activity.isIncome) Icons.Default.Agriculture else Icons.Default.AccountBalance,
                                        iconBgColor = if (activity.isIncome) {
                                            if (isDark) PastelEmeraldBgDark else PastelEmeraldBgLight
                                        } else {
                                            if (isDark) PastelAmberBgDark else PastelAmberBgLight
                                        },
                                        iconTintColor = if (activity.isIncome) {
                                            if (isDark) PastelEmeraldIconDark else PastelEmeraldIconLight
                                        } else {
                                            if (isDark) PastelAmberIconDark else PastelAmberIconLight
                                        },
                                        trailingTitle = (if (activity.isIncome) "+" else "-") + formatInr(activity.amountRupees),
                                        trailingTitleColor = if (activity.isIncome) Krushi700 else MaterialTheme.colorScheme.onSurface,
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

                            FarmSnapshotCard(
                                farms = effectiveFarmsCount,
                                crops = dashboardSummaryState.activeCropsCount,
                                workers = dashboardSummaryState.workersCount,
                                isMarathi = isMarathi,
                                onOpenFarms = onNavigateToCrops
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FirstTimeAddFarmBanner(
    isMarathi: Boolean,
    isDark: Boolean,
    onAddFirstFarmClick: () -> Unit
) {
    StandardTonalCard(
        modifier = Modifier.testTag("first_time_add_farm_card"),
        containerColor = if (isDark) Krushi800.copy(alpha = 0.28f) else Krushi100.copy(alpha = 0.55f),
        borderColor = Krushi700
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                StatusBadge(
                    text = if (isMarathi) "पायरी ०१ • येथून सुरुवात करा" else "STEP 01 • GET STARTED",
                    status = BadgeStatus.SUCCESS,
                    icon = Icons.Default.Eco
                )
            }
            Text(
                text = if (isMarathi) "प्रथम तुमचे शेत आणि पीक जोडा" else "Set Up Your First Farm & Crop",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = if (isMarathi) {
                    "खर्च, बटाई करार, सिंचन आणि नफा-तोटा अहवाल सुरू करण्यासाठी प्रथम तुमचे शेत आणि हंगामातील पीक नोंदवा."
                } else {
                    "Configure your farm name, land area, and seasonal crop to unlock expenses, Batai splits, and analytics."
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            PrimaryButton(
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

@Composable
private fun FarmSnapshotCard(
    farms: Int,
    crops: Int,
    workers: Int,
    isMarathi: Boolean,
    onOpenFarms: () -> Unit
) {
    StandardTonalCard(
        modifier = Modifier.testTag("farm_snapshot_card")
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.size(40.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.Landscape,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Column {
                    Text(
                        text = if (isMarathi) "शेतीची झलक" else "Farm Overview",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = if (isMarathi) "तुमच्या सक्रिय नोंदींचा सारांश" else "Active operational summary",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SnapshotStatTile(
                    label = if (isMarathi) "शेत" else "Farms",
                    value = farms.toString(),
                    modifier = Modifier.weight(1f)
                )
                SnapshotStatTile(
                    label = if (isMarathi) "सक्रिय पिके" else "Active Crops",
                    value = crops.toString(),
                    modifier = Modifier.weight(1f)
                )
                SnapshotStatTile(
                    label = if (isMarathi) "कामगार" else "Workers",
                    value = workers.toString(),
                    modifier = Modifier.weight(1f)
                )
            }
            SecondaryButton(
                text = if (isMarathi) "शेत आणि पिके व्यवस्थापित करा" else "Manage Farms & Crops",
                onClick = onOpenFarms,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun SnapshotStatTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

private fun formatInr(amount: Double): String {
    val rounded = kotlin.math.round(amount).toLong()
    return "₹%,d".format(Locale("en", "IN"), rounded)
}
