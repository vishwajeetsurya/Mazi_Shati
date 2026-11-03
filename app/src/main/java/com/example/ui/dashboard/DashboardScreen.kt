package com.example.ui.dashboard

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.filled.AccountBalance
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
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.auth.AuthUiState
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
import java.util.Locale

private data class BentoNavItem(
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val iconBgLight: Color,
    val iconTintLight: Color,
    val iconBgDark: Color,
    val iconTintDark: Color,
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

    // Farm & Crop is placed FIRST in the Bento Grid so adding/managing farms is always front and center
    val bentoItems = listOf(
        BentoNavItem(
            title = strings.activeCrops,
            subtitle = if (isMarathi) {
                if (effectiveFarmsCount == 0) "प्रथम तुमचे शेत आणि पीक जोडा"
                else "शेत: $effectiveFarmsCount • पिके: ${dashboardSummaryState.activeCropsCount}"
            } else {
                if (effectiveFarmsCount == 0) "Add your farm plot & active crops"
                else "Farms: $effectiveFarmsCount • Crops: ${dashboardSummaryState.activeCropsCount}"
            },
            icon = Icons.Default.Eco,
            iconBgLight = Krushi100,
            iconTintLight = Krushi800,
            iconBgDark = Krushi800,
            iconTintDark = Krushi100,
            onClick = if (isFirstTimeNoFarm) onAddFirstFarm else onNavigateToCrops
        ),
        BentoNavItem(
            title = if (isMarathi) "बटाई करार" else "Batai Agreements",
            subtitle = if (isMarathi) "५०:५० / ६०:४० नफा वाटप आणि नियम" else "50:50 / 60:40 split & partner rules",
            icon = Icons.Default.Handshake,
            iconBgLight = PastelOrangeBgLight,
            iconTintLight = PastelOrangeIconLight,
            iconBgDark = PastelOrangeBgDark,
            iconTintDark = PastelOrangeIconDark,
            onClick = onNavigateToBatai
        ),
        BentoNavItem(
            title = strings.sharedAgreements,
            subtitle = if (isMarathi) "शेती खर्च आणि पीक वाटणी नोंदवा" else "Record farm expenses & Batai split",
            icon = Icons.Default.AccountBalance,
            iconBgLight = PastelAmberBgLight,
            iconTintLight = PastelAmberIconLight,
            iconBgDark = PastelAmberBgDark,
            iconTintDark = PastelAmberIconDark,
            onClick = onNavigateToExpenses
        ),
        BentoNavItem(
            title = strings.inventoryStock,
            subtitle = if (isMarathi) "बियाणे, खते, इंधन आणि साठा" else "Seeds, fertilizers & warehouse stock",
            icon = Icons.Default.Inventory,
            iconBgLight = PastelEmeraldBgLight,
            iconTintLight = PastelEmeraldIconLight,
            iconBgDark = PastelEmeraldBgDark,
            iconTintDark = PastelEmeraldIconDark,
            onClick = onNavigateToInventory
        ),
        BentoNavItem(
            title = strings.irrigationSchedules,
            subtitle = if (isMarathi) "पाणी नियोजन आणि सिंचन नोंदी" else "Watering schedules & water logs",
            icon = Icons.Default.WaterDrop,
            iconBgLight = PastelSkyBgLight,
            iconTintLight = PastelSkyIconLight,
            iconBgDark = PastelSkyBgDark,
            iconTintDark = PastelSkyIconDark,
            onClick = onNavigateToIrrigation
        ),
        BentoNavItem(
            title = strings.labourAttendance,
            subtitle = if (isMarathi) {
                if (dashboardSummaryState.workersCount == 0) "दैनिक हजेरी, उचल आणि पगार"
                else "कामगार: ${dashboardSummaryState.workersCount} • हजेरी व उचल"
            } else {
                if (dashboardSummaryState.workersCount == 0) "Daily attendance, advances & wages"
                else "Workers: ${dashboardSummaryState.workersCount} • Attendance & wages"
            },
            icon = Icons.Default.Groups,
            iconBgLight = PastelPurpleBgLight,
            iconTintLight = PastelPurpleIconLight,
            iconBgDark = PastelPurpleBgDark,
            iconTintDark = PastelPurpleIconDark,
            onClick = onNavigateToLabour
        ),
        BentoNavItem(
            title = strings.harvestSaleTitle,
            subtitle = if (isMarathi) "काढणी नोंदी, माल साठा व विक्री" else "Harvest rounds, lots & sales income",
            icon = Icons.Default.Agriculture,
            iconBgLight = PastelTealBgLight,
            iconTintLight = PastelTealIconLight,
            iconBgDark = PastelTealBgDark,
            iconTintDark = PastelTealIconDark,
            onClick = onNavigateToHarvestSales
        ),
        BentoNavItem(
            title = strings.pdfReports,
            subtitle = if (isMarathi) "पीकनिहाय नफा-तोटा आणि बटाई अहवाल" else "Crop-wise P&L & Batai settlement",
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
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            DashboardTopBar(
                village = state.registeredVillage,
                language = state.language,
                syncState = dashboardSummaryState.syncState,
                onSyncClick = onSyncClick,
                onToggleLanguage = onToggleLanguage
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            item {
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        modifier = Modifier.widthIn(max = 600.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // 1. Compact Farmer Greeting Header Card
                        FarmerGreetingCard(
                            farmerName = state.registeredFarmerName.ifBlank {
                                if (isMarathi) "शेतकरी मित्र" else "Farmer"
                            },
                            village = state.registeredVillage.ifBlank {
                                if (isMarathi) "महाराष्ट्र" else "Maharashtra"
                            },
                            isMarathi = isMarathi,
                            isDark = isDark,
                            onViewPnlClick = onNavigateToReports
                        )

                        // 2. First-Time Onboarding Card: Shown FIRST when the farmer has 0 farms
                        if (isFirstTimeNoFarm) {
                            FirstTimeAddFarmCard(
                                isMarathi = isMarathi,
                                isDark = isDark,
                                onAddFirstFarmClick = onAddFirstFarm
                            )
                        }

                        // 3. Gradient Hero KPI Summary Card (3 Translucent Metric Boxes)
                        HeroSeasonKpiCard(
                            totalIncome = formatInr(dashboardSummaryState.totalIncome),
                            totalExpense = formatInr(dashboardSummaryState.totalExpense),
                            netProfit = formatInr(dashboardSummaryState.netProfit),
                            incomeLabel = strings.totalIncomeLabel,
                            expenseLabel = strings.totalExpenseLabel,
                            netProfitLabel = strings.netProfitLabel,
                            isMarathi = isMarathi
                        )

                        // 4. 2-Column Bento Grid of Navigation Cards
                        Column(
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            bentoItems.chunked(2).forEach { rowItems ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    rowItems.forEach { item ->
                                        BentoModuleCard(
                                            item = item,
                                            isDark = isDark,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                    if (rowItems.size == 1) {
                                        Spacer(modifier = Modifier.weight(1f))
                                    }
                                }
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

@Composable
private fun FirstTimeAddFarmCard(
    isMarathi: Boolean,
    isDark: Boolean,
    onAddFirstFarmClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("first_time_add_farm_card"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isDark) Krushi800.copy(alpha = 0.35f) else Krushi100.copy(alpha = 0.65f)
        ),
        border = BorderStroke(1.5.dp, Krushi700),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = Krushi700
                ) {
                    Text(
                        text = if (isMarathi) "पायरी १ • प्रथम शेत जोडा" else "STEP 1 • START HERE",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }

                Icon(
                    imageVector = Icons.Default.Eco,
                    contentDescription = null,
                    tint = if (isDark) Krushi100 else Krushi800,
                    modifier = Modifier.size(22.dp)
                )
            }

            Text(
                text = if (isMarathi) "प्रथम तुमचे शेत आणि पीक जोडा" else "Add Your First Farm & Crop",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onSurface
            )

            Text(
                text = if (isMarathi) {
                    "खर्च, बटाई करार, सिंचन आणि नफा-तोटा अहवाल सुरू करण्यासाठी प्रथम तुमचे शेत आणि हंगामातील पीक नोंदवा."
                } else {
                    "Set up your farm name, total area, and season crop first to unlock expenses, Batai splits, irrigation, and reports."
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Button(
                onClick = onAddFirstFarmClick,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("btn_add_first_farm"),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Krushi700,
                    contentColor = Color.White
                )
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (isMarathi) "+ पहिले शेत आणि पीक जोडा" else "+ Add First Farm & Crop",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun DashboardTopBar(
    village: String,
    language: AppLanguage,
    syncState: SyncState,
    onSyncClick: () -> Unit,
    onToggleLanguage: (AppLanguage) -> Unit
) {
    val isMarathi = language == AppLanguage.MARATHI
    val subtitleVillage = village.ifBlank { if (isMarathi) "महाराष्ट्र" else "Maharashtra" }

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
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(id = R.string.app_name),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = if (isMarathi) "खरीप २०२६ • $subtitleVillage" else "Kharif 2026 • $subtitleVillage",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onSyncClick,
                    enabled = syncState !is SyncState.Syncing,
                    modifier = Modifier.testTag("topbar_sync_button")
                ) {
                    Icon(
                        imageVector = if (syncState is SyncState.Success) Icons.Default.CloudDone else Icons.Default.CloudSync,
                        contentDescription = "Sync Cloud",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }

                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .clickable {
                            val next = if (language == AppLanguage.MARATHI) AppLanguage.ENGLISH else AppLanguage.MARATHI
                            onToggleLanguage(next)
                        }
                        .testTag("dashboard_lang_toggle")
                ) {
                    Text(
                        text = if (language == AppLanguage.MARATHI) "EN" else "मराठी",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                    )
                }
            }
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
    Card(
        modifier = Modifier.fillMaxWidth().testTag("farm_snapshot_card"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Surface(shape = RoundedCornerShape(10.dp), color = MaterialTheme.colorScheme.primaryContainer) {
                    Icon(Icons.Default.Landscape, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(9.dp).size(20.dp))
                }
                Column {
                    Text(if (isMarathi) "शेतीची झलक" else "Farm at a glance", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    Text(if (isMarathi) "तुमच्या सध्याच्या नोंदी" else "Your current records", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                SnapshotMetric(if (isMarathi) "शेत" else "Farms", farms)
                SnapshotMetric(if (isMarathi) "सक्रिय पिके" else "Active crops", crops)
                SnapshotMetric(if (isMarathi) "कामगार" else "Workers", workers)
            }
            androidx.compose.material3.OutlinedButton(onClick = onOpenFarms, modifier = Modifier.fillMaxWidth()) {
                Text(if (isMarathi) "शेत आणि पिके व्यवस्थापित करा" else "Manage farms and crops")
            }
        }
    }
}

@Composable
private fun SnapshotMetric(label: String, value: Int) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Text(value.toString(), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun FarmerGreetingCard(
    farmerName: String,
    village: String,
    isMarathi: Boolean,
    isDark: Boolean,
    onViewPnlClick: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (isMarathi) "नमस्कार 🙏" else "Namaskar 🙏",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = farmerName,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "📍 $village",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = if (isDark) Krushi800.copy(alpha = 0.6f) else Krushi100.copy(alpha = 0.7f),
                border = BorderStroke(1.dp, if (isDark) Krushi700 else Krushi700.copy(alpha = 0.3f)),
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(onClick = onViewPnlClick)
            ) {
                Text(
                    text = if (isMarathi) "नफा-तोटा पहा →" else "View P&L →",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = if (isDark) Krushi100 else Krushi800,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                )
            }
        }
    }
}

@Composable
private fun HeroSeasonKpiCard(
    totalIncome: String,
    totalExpense: String,
    netProfit: String,
    incomeLabel: String,
    expenseLabel: String,
    netProfitLabel: String,
    isMarathi: Boolean
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(
                brush = Brush.linearGradient(
                    colors = listOf(Krushi800, Krushi700)
                )
            )
            .padding(16.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (isMarathi) "हंगाम सारांश" else "Season Overview",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = Krushi100
                )
                Surface(
                    shape = RoundedCornerShape(50),
                    color = Color.White.copy(alpha = 0.20f)
                ) {
                    Text(
                        text = if (isMarathi) "खरीप २०२६" else "Kharif 2026",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                HeroTranslucentMetricBox(
                    label = incomeLabel,
                    amount = totalIncome,
                    amountColor = Color(0xFF6EE7B7),
                    backgroundColor = Color.Black.copy(alpha = 0.18f),
                    borderColor = Color.Transparent,
                    modifier = Modifier.weight(1f)
                )
                HeroTranslucentMetricBox(
                    label = expenseLabel,
                    amount = totalExpense,
                    amountColor = Color(0xFFFCD34D),
                    backgroundColor = Color.Black.copy(alpha = 0.18f),
                    borderColor = Color.Transparent,
                    modifier = Modifier.weight(1f)
                )
                HeroTranslucentMetricBox(
                    label = netProfitLabel,
                    amount = netProfit,
                    amountColor = Color.White,
                    backgroundColor = Color.White.copy(alpha = 0.16f),
                    borderColor = Color.White.copy(alpha = 0.24f),
                    isExtraBold = true,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun HeroTranslucentMetricBox(
    label: String,
    amount: String,
    amountColor: Color,
    backgroundColor: Color,
    borderColor: Color,
    isExtraBold: Boolean = false,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(backgroundColor)
            .then(
                if (borderColor != Color.Transparent) {
                    Modifier.border(1.dp, borderColor, RoundedCornerShape(12.dp))
                } else {
                    Modifier
                }
            )
            .padding(horizontal = 10.dp, vertical = 10.dp)
    ) {
        Column {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                color = Krushi100,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = amount,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = if (isExtraBold) FontWeight.ExtraBold else FontWeight.Bold,
                color = amountColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun BentoModuleCard(
    item: BentoNavItem,
    isDark: Boolean,
    modifier: Modifier = Modifier
) {
    val iconBg = if (isDark) item.iconBgDark else item.iconBgLight
    val iconTint = if (isDark) item.iconTintDark else item.iconTintLight

    Card(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = item.onClick),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = iconBg,
                modifier = Modifier.size(38.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = item.icon,
                        contentDescription = null,
                        tint = iconTint,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = item.title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(3.dp))

            Text(
                text = item.subtitle,
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp, lineHeight = 15.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                minLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

private fun formatInr(amount: Double): String {
    val rounded = kotlin.math.round(amount).toLong()
    return "₹%,d".format(Locale("en", "IN"), rounded)
}
