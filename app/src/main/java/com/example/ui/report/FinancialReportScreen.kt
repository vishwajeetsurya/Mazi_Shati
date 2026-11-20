package com.example.ui.report

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.Handshake
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.expense.ExpenseCategory
import com.example.domain.report.BataiReportSummary
import com.example.domain.report.CategorySpendSummary
import com.example.domain.report.CompleteFinancialReportData
import com.example.domain.report.CropFinancialSummary
import com.example.domain.report.FinancialCategoryChartPoint
import com.example.domain.report.FinancialChartDataEngine
import com.example.domain.report.FinancialMonthChartPoint
import com.example.domain.report.ReportPdfExporter
import com.example.domain.report.WorkerEarningsSummary
import com.example.ui.components.BadgeStatus
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.HeroKpiCard
import com.example.ui.components.KrushiFeatureTopBar
import com.example.ui.components.KrushiHeroMetric
import com.example.ui.components.ProfileAvatar
import com.example.ui.components.StandardTonalCard
import com.example.ui.components.StatusBadge
import com.example.ui.i18n.AppLanguage
import java.text.NumberFormat
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FinancialReportScreen(
    state: FinancialReportUiState,
    viewModel: FinancialReportViewModel,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var selectedTabIndex by remember { mutableIntStateOf(0) }
    val isMarathi = state.language == AppLanguage.MARATHI
    val currencyFormat = remember { NumberFormat.getCurrencyInstance(Locale("en", "IN")) }

    val pdfChooserTitle = stringResource(id = R.string.report_pdf_chooser_title)
    val pdfErrorPrefix = stringResource(id = R.string.report_pdf_error_prefix)
    val shareChooserTitle = stringResource(id = R.string.report_share_chooser_title)

    val triggerPdfExport: () -> Unit = {
        try {
            val farmName = state.farms.firstOrNull { it.id == state.selectedFarmId }?.farmName
            val pair = ReportPdfExporter.generatePdfReport(
                context = context,
                reportData = state.reportData,
                farmName = farmName,
                isMarathi = isMarathi
            )
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "application/pdf"
                putExtra(Intent.EXTRA_STREAM, pair.second)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(shareIntent, pdfChooserTitle))
        } catch (e: Exception) {
            android.widget.Toast.makeText(
                context,
                "$pdfErrorPrefix ${e.message}",
                android.widget.Toast.LENGTH_LONG
            ).show()
        }
    }

    val triggerShareText: () -> Unit = {
        val summaryText = buildReportShareText(state.reportData, currencyFormat)
        val sendIntent = Intent().apply {
            action = Intent.ACTION_SEND
            putExtra(Intent.EXTRA_TEXT, summaryText)
            type = "text/plain"
        }
        val shareIntent = Intent.createChooser(sendIntent, shareChooserTitle)
        context.startActivity(shareIntent)
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            KrushiFeatureTopBar(
                title = stringResource(id = R.string.reports_title),
                subtitle = if (isMarathi) "एकूण नफा, पीक कामगिरी आणि बटाई हिशोब" else "Analytics, P&L breakdown, Batai settlement & PDF export",
                onBack = onBackClick,
                backDescription = stringResource(id = R.string.back),
                backModifier = Modifier.testTag("report_back_button"),
                actions = {
                    IconButton(
                        onClick = triggerPdfExport,
                        modifier = Modifier.testTag("export_pdf_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.PictureAsPdf,
                            contentDescription = stringResource(id = R.string.export_pdf),
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    IconButton(
                        onClick = triggerShareText,
                        modifier = Modifier.testTag("share_report_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Share,
                            contentDescription = stringResource(id = R.string.share),
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            PrimaryTabRow(
                selectedTabIndex = selectedTabIndex,
                containerColor = MaterialTheme.colorScheme.surface
            ) {
                Tab(
                    selected = selectedTabIndex == 0,
                    onClick = { selectedTabIndex = 0 },
                    text = { Text(stringResource(id = R.string.report_tab_pnl), fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    icon = { Icon(Icons.Default.Assessment, contentDescription = null) }
                )
                Tab(
                    selected = selectedTabIndex == 1,
                    onClick = { selectedTabIndex = 1 },
                    text = { Text(stringResource(id = R.string.report_tab_crop), fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    icon = { Icon(Icons.Default.AccountBalance, contentDescription = null) }
                )
                Tab(
                    selected = selectedTabIndex == 2,
                    onClick = {
                        selectedTabIndex = 2
                        viewModel.onSelectManagementType("PARTNER_MANAGED")
                    },
                    text = { Text(stringResource(id = R.string.report_tab_batai), fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    icon = { Icon(Icons.Default.Handshake, contentDescription = null) }
                )
            }

            // Strict top-level Owner Farms vs Batai Farms mode toggle (never mixed)
            Surface(
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    val isOwnerMode = state.selectedManagementType != "PARTNER_MANAGED"
                    listOf(
                        "OWNER_MANAGED" to (if (isMarathi) "मालकीची शेती (Owner Farms)" else "Owner Farms"),
                        "PARTNER_MANAGED" to (if (isMarathi) "बटाई शेती (Batai Farms)" else "Batai Farms")
                    ).forEach { (modeKey, modeLabel) ->
                        val isSelected = if (modeKey == "OWNER_MANAGED") isOwnerMode else !isOwnerMode
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { viewModel.onSelectManagementType(modeKey) }
                                .testTag("report_mode_${if (modeKey == "OWNER_MANAGED") "owner" else "batai"}"),
                            shape = RoundedCornerShape(10.dp),
                            color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                            border = BorderStroke(
                                width = 1.dp,
                                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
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
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

            if (state.isLoading) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
            } else {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 640.dp),
                        contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 32.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        // Analytics Hero KPI Card — Strictly separated for Owner Farms vs Batai Farms
                        item {
                            val report = state.reportData
                            val isBataiMode = state.selectedManagementType == "PARTNER_MANAGED"

                            if (!isBataiMode) {
                                val roiText = report.overallRoiPercentage?.let {
                                    "${String.format(Locale.US, "%.1f", it)}%"
                                } ?: "—"
                                HeroKpiCard(
                                    title = if (isMarathi) "मालकीची शेती आर्थिक आढावा" else "Owner Farms Overview",
                                    subtitle = if (isMarathi) "फक्त मालकीच्या शेतीचे उत्पन्न, खर्च आणि निव्वळ नफा (ROI: $roiText)" else "Owner-managed Income, Expenses & Net Profit (ROI: $roiText)",
                                    badgeText = if (isMarathi) "मालकी शेती" else "Owner Only",
                                    metrics = listOf(
                                        KrushiHeroMetric(
                                            value = currencyFormat.format(report.ownerFarmsIncomePaise / 100.0).substringBefore("."),
                                            label = if (isMarathi) "एकूण उत्पन्न" else "Total Income",
                                            icon = Icons.Default.TrendingUp
                                        ),
                                        KrushiHeroMetric(
                                            value = currencyFormat.format(report.ownerFarmsExpensePaise / 100.0).substringBefore("."),
                                            label = if (isMarathi) "एकूण खर्च" else "Total Expenses",
                                            icon = Icons.Default.AccountBalanceWallet
                                        ),
                                        KrushiHeroMetric(
                                            value = currencyFormat.format(report.ownerFarmsNetProfitPaise / 100.0).substringBefore("."),
                                            label = if (isMarathi) "निव्वळ नफा" else "Net Profit",
                                            icon = Icons.Default.Assessment
                                        )
                                    )
                                )
                            } else {
                                val settlementPaise = report.bataiFarmsNetSettlementPaise
                                val settlementLabel = when {
                                    settlementPaise > 0L -> if (isMarathi) "बटाईदाराकडून येणे" else "Partner Owes"
                                    settlementPaise < 0L -> if (isMarathi) "बटाईदाराला देणे" else "Owner Owes"
                                    else -> if (isMarathi) "समतोल" else "Settled"
                                }
                                HeroKpiCard(
                                    title = if (isMarathi) "बटाई शेती आर्थिक आढावा" else "Batai Farms Overview",
                                    subtitle = if (isMarathi) "फक्त बटाई शेतीचे उत्पन्न, खर्च, वाटा आणि अंतिम हिशोब" else "Partner-managed Income, Expenses, Shares & Settlement",
                                    badgeText = if (isMarathi) "बटाई शेती" else "Batai Only",
                                    metrics = listOf(
                                        KrushiHeroMetric(
                                            value = currencyFormat.format(report.bataiFarmsIncomePaise / 100.0).substringBefore("."),
                                            label = if (isMarathi) "बटाई उत्पन्न" else "Batai Income",
                                            icon = Icons.Default.TrendingUp
                                        ),
                                        KrushiHeroMetric(
                                            value = currencyFormat.format(report.bataiFarmsExpensePaise / 100.0).substringBefore("."),
                                            label = if (isMarathi) "बटाई खर्च" else "Batai Expenses",
                                            icon = Icons.Default.AccountBalanceWallet
                                        )
                                    ),
                                    footerContent = {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            BataiHeroMiniTile(
                                                label = if (isMarathi) "मालक वाटा" else "Owner Share",
                                                value = currencyFormat.format(report.bataiFarmsOwnerSharePaise / 100.0).substringBefore("."),
                                                modifier = Modifier.weight(1f)
                                            )
                                            BataiHeroMiniTile(
                                                label = if (isMarathi) "बटाईदार वाटा" else "Bataidar Share",
                                                value = currencyFormat.format(report.bataiFarmsPartnerSharePaise / 100.0).substringBefore("."),
                                                modifier = Modifier.weight(1f)
                                            )
                                            BataiHeroMiniTile(
                                                label = settlementLabel,
                                                value = currencyFormat.format(kotlin.math.abs(settlementPaise) / 100.0).substringBefore("."),
                                                highlight = true,
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                        if (report.bataiFarmsFamilyLabourCreditPaise > 0L) {
                                            Surface(
                                                shape = RoundedCornerShape(10.dp),
                                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Text(
                                                    text = if (isMarathi) {
                                                        "बटाईदार कुटुंब मजुरी जमा: +${currencyFormat.format(report.bataiFarmsFamilyLabourCreditPaise / 100.0)} (अंतिम हिशोबात समाविष्ट)"
                                                    } else {
                                                        "Bataidar Family Labour Credit: +${currencyFormat.format(report.bataiFarmsFamilyLabourCreditPaise / 100.0)} (credited to settlement)"
                                                    },
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                                )
                                            }
                                        }
                                    }
                                )
                            }
                        }

                        // Report Filter Card + Quick Export Actions (Section 4.9)
                        item {
                            ReportFilterCard(
                                state = state,
                                viewModel = viewModel,
                                isMarathi = isMarathi,
                                onExportPdf = triggerPdfExport,
                                onShareReport = triggerShareText
                            )
                        }

                        when (selectedTabIndex) {
                            0 -> {
                                item {
                                    OverallPnlSummaryCard(
                                        report = state.reportData,
                                        currencyFormat = currencyFormat
                                    )
                                }
                                if (state.selectedManagementType != "PARTNER_MANAGED") {
                                    item {
                                        OwnedCategorySpendBreakdownCard(
                                            categories = state.reportData.ownedCategoryBreakdown,
                                            currencyFormat = currencyFormat,
                                            isMarathi = isMarathi
                                        )
                                    }
                                }
                                item {
                                    WorkerLabourEarningsCard(
                                        workers = state.reportData.workerEarningsBreakdown,
                                        currencyFormat = currencyFormat,
                                        isMarathi = isMarathi
                                    )
                                }
                                item {
                                    FinancialChartCard(
                                        title = stringResource(R.string.report_chart_cost_breakdown),
                                        points = state.reportData.costCategoryChart,
                                        currencyFormat = currencyFormat,
                                        isMarathi = isMarathi,
                                        showDonut = true
                                    )
                                }
                                item {
                                    FinancialChartCard(
                                        title = stringResource(R.string.report_chart_farm_cost),
                                        points = state.reportData.farmCostChart,
                                        currencyFormat = currencyFormat,
                                        isMarathi = isMarathi
                                    )
                                }
                                item {
                                    MonthlyTrendChartCard(
                                        points = state.reportData.monthlyTrendChart,
                                        currencyFormat = currencyFormat
                                    )
                                }
                            }
                            1 -> {
                                val cropSummaries = state.reportData.cropSummaries
                                val plotSummaries = state.reportData.plotSummaries
                                if (cropSummaries.isEmpty() && plotSummaries.isEmpty()) {
                                    item {
                                        EmptyStateCard(
                                            icon = Icons.Default.AccountBalance,
                                            title = stringResource(id = R.string.report_no_crop_data),
                                            subtitle = if (isMarathi) "पिकानिहाय खर्च आणि उत्पन्न पाहण्यासाठी पिकांची नोंद करा." else "Add crops, expenses, and sales to see crop-wise profitability."
                                        )
                                    }
                                } else {
                                    if (cropSummaries.isNotEmpty()) {
                                        item {
                                            FinancialChartCard(
                                                title = stringResource(R.string.report_chart_crop_profit),
                                                points = FinancialChartDataEngine.cropProfit(cropSummaries),
                                                currencyFormat = currencyFormat,
                                                isMarathi = isMarathi
                                            )
                                        }
                                    }
                                    if (plotSummaries.isNotEmpty()) {
                                        item {
                                            Text(
                                                text = stringResource(id = R.string.report_plot_intercrop_title),
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                        items(plotSummaries, key = { it.plotId }) { plotSummary ->
                                            PlotPnlCard(
                                                summary = plotSummary,
                                                currencyFormat = currencyFormat
                                            )
                                        }
                                        item {
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Text(
                                                text = stringResource(id = R.string.report_individual_crop_title),
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                    }
                                    items(cropSummaries, key = { it.cropId }) { cropSummary ->
                                        CropPnlCard(
                                            summary = cropSummary,
                                            currencyFormat = currencyFormat
                                        )
                                    }
                                }
                            }
                            2 -> {
                                val bataiSummaries = state.reportData.bataiSummaries
                                if (bataiSummaries.isEmpty()) {
                                    item {
                                        EmptyStateCard(
                                            icon = Icons.Default.Handshake,
                                            title = stringResource(id = R.string.report_no_batai_agreements),
                                            subtitle = if (isMarathi) "बटाईदार करार जोडल्यास येथे संपूर्ण हिशोब दिसेल." else "Create a Batai agreement to view partner revenue and settlement breakdowns."
                                        )
                                    }
                                } else {
                                    item {
                                        FinancialChartCard(
                                            title = stringResource(R.string.report_chart_batai_revenue),
                                            points = FinancialChartDataEngine.bataiRevenueShares(bataiSummaries),
                                            currencyFormat = currencyFormat,
                                            isMarathi = isMarathi
                                        )
                                    }
                                    item {
                                        FinancialChartCard(
                                            title = stringResource(R.string.report_chart_batai_responsibility),
                                            points = FinancialChartDataEngine.bataiResponsibilityComparison(bataiSummaries),
                                            currencyFormat = currencyFormat,
                                            isMarathi = isMarathi
                                        )
                                    }
                                    items(bataiSummaries, key = { it.agreementId }) { bataiSummary ->
                                        BataiSettlementCard(
                                            summary = bataiSummary,
                                            currencyFormat = currencyFormat,
                                            isMarathi = isMarathi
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
}

@Composable
private fun FinancialChartCard(
    title: String,
    points: List<FinancialCategoryChartPoint>,
    currencyFormat: NumberFormat,
    isMarathi: Boolean,
    showDonut: Boolean = false
) {
    StandardTonalCard(modifier = Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            if (points.isEmpty()) {
                Text(
                    stringResource(R.string.report_chart_no_data),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                if (showDonut) CostCategoryDonut(points, currencyFormat, isMarathi)
                val maximum = points.maxOf { kotlin.math.abs(it.amountPaise.toDouble()) }.coerceAtLeast(1.0)
                points.forEach { point ->
                    val color = when (point.series) {
                        "Partner" -> MaterialTheme.colorScheme.tertiary
                        "Owner" -> MaterialTheme.colorScheme.primary
                        else -> if (point.amountPaise < 0L) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                    }
                    ChartBarRow(
                        label = if (isMarathi && ExpenseCategory.values().any { it.name == point.category }) {
                            ExpenseCategory.valueOf(point.category).labelMr
                        } else point.label,
                        amountPaise = point.amountPaise,
                        maximum = maximum,
                        color = color,
                        currencyFormat = currencyFormat
                    )
                }
            }
        }
    }
}

@Composable
private fun CostCategoryDonut(
    points: List<FinancialCategoryChartPoint>,
    currencyFormat: NumberFormat,
    isMarathi: Boolean
) {
    val slices = points.filter { it.amountPaise > 0L }
    val total = slices.sumOf { it.amountPaise }
    if (total <= 0L) return
    val palette = listOf(
        MaterialTheme.colorScheme.primary,
        MaterialTheme.colorScheme.secondary,
        MaterialTheme.colorScheme.tertiary,
        MaterialTheme.colorScheme.error,
        androidx.compose.ui.graphics.Color(0xFF67E8F9)
    )
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(modifier = Modifier.size(144.dp), contentAlignment = Alignment.Center) {
            Canvas(Modifier.fillMaxSize()) {
                val stroke = size.minDimension * 0.18f
                val arcSize = Size(size.width - stroke, size.height - stroke)
                val topLeft = Offset(stroke / 2f, stroke / 2f)
                var startAngle = -90f
                slices.forEachIndexed { index, point ->
                    val sweep = point.amountPaise.toFloat() / total.toFloat() * 360f
                    drawArc(
                        color = palette[index % palette.size],
                        startAngle = startAngle,
                        sweepAngle = sweep,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = stroke * 0.72f)
                    )
                    startAngle += sweep
                }
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(if (isMarathi) "एकूण खर्च" else "Total cost", style = MaterialTheme.typography.labelSmall)
                Text(
                    currencyFormat.format(total / 100.0).substringBefore("."),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
            }
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            slices.take(5).forEachIndexed { index, point ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        Modifier
                            .size(10.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(palette[index % palette.size])
                    )
                    val label = if (isMarathi) {
                        ExpenseCategory.values().firstOrNull { it.name == point.category }?.labelMr ?: point.label
                    } else point.label
                    Text(label, style = MaterialTheme.typography.labelSmall, modifier = Modifier.weight(1f), maxLines = 1)
                    Text(
                        currencyFormat.format(point.amountPaise / 100.0),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
            if (slices.size > 5) {
                Text(
                    "+${slices.size - 5} ${if (isMarathi) "इतर" else "more"}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun MonthlyTrendChartCard(
    points: List<FinancialMonthChartPoint>,
    currencyFormat: NumberFormat
) {
    StandardTonalCard(modifier = Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                stringResource(R.string.report_chart_monthly_trend),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            if (points.isEmpty()) {
                Text(
                    stringResource(R.string.report_chart_no_data),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                val maximum = points.maxOf { maxOf(it.revenuePaise, it.costPaise).toDouble() }.coerceAtLeast(1.0)
                points.forEach { point ->
                    Text(point.monthLabel, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                    ChartBarRow(
                        label = stringResource(R.string.report_chart_sales),
                        amountPaise = point.revenuePaise,
                        maximum = maximum,
                        color = MaterialTheme.colorScheme.primary,
                        currencyFormat = currencyFormat
                    )
                    ChartBarRow(
                        label = stringResource(R.string.report_chart_cost),
                        amountPaise = point.costPaise,
                        maximum = maximum,
                        color = MaterialTheme.colorScheme.error,
                        currencyFormat = currencyFormat
                    )
                }
            }
        }
    }
}

@Composable
private fun ChartBarRow(
    label: String,
    amountPaise: Long,
    maximum: Double,
    color: Color,
    currencyFormat: NumberFormat
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
            Text(
                currencyFormat.format(amountPaise / 100.0),
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.SemiBold
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth((kotlin.math.abs(amountPaise.toDouble()) / maximum).toFloat().coerceIn(0f, 1f))
                    .fillMaxHeight()
                    .background(color)
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ReportFilterCard(
    state: FinancialReportUiState,
    viewModel: FinancialReportViewModel,
    isMarathi: Boolean,
    onExportPdf: () -> Unit,
    onShareReport: () -> Unit
) {
    StandardTonalCard(modifier = Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(
                text = stringResource(id = R.string.report_filters_title),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )

            var farmExpanded by remember { mutableStateOf(false) }
            val allFarmsLabel = if (isMarathi) "सर्व शेती" else "All Farms"
            val modeFarms = remember(state.farms, state.selectedManagementType) {
                val isBataiMode = state.selectedManagementType == "PARTNER_MANAGED"
                state.farms
                    .filter { farm ->
                        val matchesMode = if (isBataiMode) {
                            farm.managementType == "PARTNER_MANAGED"
                        } else {
                            farm.managementType != "PARTNER_MANAGED"
                        }
                        val trimmed = farm.farmName.trim()
                        val isAllPlaceholder = trimmed.equals(com.example.ui.i18n.EnglishStrings.allFarms, ignoreCase = true) ||
                            trimmed == com.example.ui.i18n.MarathiStrings.allFarms
                        matchesMode && !isAllPlaceholder
                    }
                    .distinctBy { it.id }
            }
            val selectedFarm = modeFarms.firstOrNull { it.id == state.selectedFarmId }

            ExposedDropdownMenuBox(
                expanded = farmExpanded,
                onExpandedChange = { farmExpanded = !farmExpanded }
            ) {
                OutlinedTextField(
                    value = selectedFarm?.farmName ?: allFarmsLabel,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text(if (isMarathi) "शेतीनुसार फिल्टर करा" else "Filter by Farm") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = farmExpanded) },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .menuAnchor()
                        .testTag("report_farm_filter")
                )
                ExposedDropdownMenu(
                    expanded = farmExpanded,
                    onDismissRequest = { farmExpanded = false }
                ) {
                    DropdownMenuItem(
                        text = { Text(allFarmsLabel) },
                        onClick = {
                            viewModel.onSelectFarm(null)
                            farmExpanded = false
                        }
                    )
                    modeFarms.forEach { farm ->
                        DropdownMenuItem(
                            text = { Text(farm.farmName) },
                            onClick = {
                                viewModel.onSelectFarm(farm.id)
                                farmExpanded = false
                            }
                        )
                    }
                }
            }

            if (state.plots.isNotEmpty()) {
                var plotExpanded by remember { mutableStateOf(false) }
                val selectedPlot = state.plots.firstOrNull { it.id == state.selectedPlotId }

                ExposedDropdownMenuBox(
                    expanded = plotExpanded,
                    onExpandedChange = { plotExpanded = !plotExpanded }
                ) {
                    OutlinedTextField(
                        value = selectedPlot?.name ?: stringResource(id = R.string.all_plots),
                        onValueChange = {},
                        readOnly = true,
                        label = { Text(stringResource(id = R.string.filter_by_plot)) },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = plotExpanded) },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor()
                    )
                    ExposedDropdownMenu(
                        expanded = plotExpanded,
                        onDismissRequest = { plotExpanded = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text(stringResource(id = R.string.all_plots)) },
                            onClick = {
                                viewModel.onSelectPlot(null)
                                plotExpanded = false
                            }
                        )
                        state.plots.forEach { plot ->
                            DropdownMenuItem(
                                text = { Text("${plot.name} (${plot.area} ${plot.unitEnum.labelEn})") },
                                onClick = {
                                    viewModel.onSelectPlot(plot.id)
                                    plotExpanded = false
                                }
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onExportPdf,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (isMarathi) "PDF अहवाल" else "Export PDF", fontWeight = FontWeight.Bold)
                }

                OutlinedButton(
                    onClick = onShareReport,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (isMarathi) "शेअर करा" else "Share Report", fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
private fun OverallPnlSummaryCard(
    report: CompleteFinancialReportData,
    currencyFormat: NumberFormat
) {
    StandardTonalCard(modifier = Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(id = R.string.report_financial_overview_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                StatusBadge(
                    label = if (report.netProfitPaise >= 0) "PROFITABLE" else "DEFICIT",
                    status = if (report.netProfitPaise >= 0) BadgeStatus.SUCCESS else BadgeStatus.ERROR
                )
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(stringResource(id = R.string.report_gross_crop_sales), style = MaterialTheme.typography.bodyMedium)
                Text(
                    text = currencyFormat.format(report.grossSalesPaise / 100.0),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold
                )
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(
                    stringResource(id = R.string.report_sales_deductions),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
                Text(
                    text = currencyFormat.format(report.salesDeductionsPaise / 100.0),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(
                    stringResource(id = R.string.report_net_crop_revenue),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = currencyFormat.format(report.netSalesPaise / 100.0),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            HorizontalDivider(modifier = Modifier.padding(vertical = 2.dp))

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(stringResource(id = R.string.report_cash_received), style = MaterialTheme.typography.bodyMedium)
                Text(
                    text = currencyFormat.format(report.cashReceivedPaise / 100.0),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold
                )
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(
                    stringResource(id = R.string.report_outstanding_receivables),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.tertiary
                )
                Text(
                    text = currencyFormat.format(report.outstandingReceivablesPaise / 100.0),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.tertiary
                )
            }

            HorizontalDivider(modifier = Modifier.padding(vertical = 2.dp))

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(stringResource(id = R.string.report_allocated_expenses), style = MaterialTheme.typography.bodyMedium)
                Text(
                    text = currencyFormat.format(report.allocatedCropExpensesPaise / 100.0),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold
                )
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(stringResource(id = R.string.report_labour_wages), style = MaterialTheme.typography.bodyMedium)
                Text(
                    text = currencyFormat.format(report.totalLabourCostPaise / 100.0),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold
                )
            }

            if (report.partnerFamilyLabourEarningsPaise > 0L) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(stringResource(id = R.string.report_partner_family_labour), style = MaterialTheme.typography.bodySmall)
                    Text(
                        text = currencyFormat.format(report.partnerFamilyLabourEarningsPaise / 100.0),
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            if (report.ownerFamilyLabourEarningsPaise > 0L) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(stringResource(id = R.string.report_owner_family_labour), style = MaterialTheme.typography.bodySmall)
                    Text(
                        text = currencyFormat.format(report.ownerFamilyLabourEarningsPaise / 100.0),
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            if (report.labourCashPayoutPaise > 0L) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(stringResource(id = R.string.report_labour_cash_paid), style = MaterialTheme.typography.bodySmall)
                    Text(
                        text = currencyFormat.format(report.labourCashPayoutPaise / 100.0),
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            if (report.unallocatedExpensesPaise > 0) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(
                        stringResource(id = R.string.report_unallocated_expenses),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = currencyFormat.format(report.unallocatedExpensesPaise / 100.0),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(
                    stringResource(id = R.string.report_total_farm_outlay),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = currencyFormat.format(report.totalCostPaise / 100.0),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.error
                )
            }

            HorizontalDivider(modifier = Modifier.padding(vertical = 2.dp))

            val isProfitable = report.netProfitPaise >= 0
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = if (isProfitable) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f) else MaterialTheme.colorScheme.errorContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = if (isProfitable) {
                                stringResource(id = R.string.report_net_farm_profit)
                            } else {
                                stringResource(id = R.string.report_net_loss)
                            },
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = currencyFormat.format(report.netProfitPaise / 100.0),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (isProfitable) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                        )
                    }

                    if (report.overallRoiPercentage != null) {
                        Text(
                            text = "${stringResource(id = R.string.report_roi_label)} ${String.format(Locale.US, "%.1f", report.overallRoiPercentage)}%",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            HorizontalDivider(modifier = Modifier.padding(vertical = 2.dp))

            Text(
                stringResource(id = R.string.report_inventory_ledger_title),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(stringResource(id = R.string.report_total_inventory_purchased), style = MaterialTheme.typography.bodySmall)
                Text(
                    currencyFormat.format(report.inventoryPurchaseValuePaise / 100.0),
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Medium
                )
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(stringResource(id = R.string.report_inventory_consumed), style = MaterialTheme.typography.bodySmall)
                Text(currencyFormat.format(report.inventoryConsumedValuePaise / 100.0), style = MaterialTheme.typography.bodySmall)
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(
                    stringResource(id = R.string.report_inventory_remaining),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.secondary
                )
                Text(
                    text = currencyFormat.format(report.inventoryRemainingValuePaise / 100.0),
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.secondary
                )
            }

            if (report.buyerSummaries.isNotEmpty()) {
                HorizontalDivider(modifier = Modifier.padding(vertical = 2.dp))

                Text(
                    stringResource(id = R.string.report_buyer_receivables_title),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                report.buyerSummaries.forEach { buyer ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(buyer.buyerName, style = MaterialTheme.typography.bodySmall)
                        Text(
                            text = "${stringResource(id = R.string.report_due_prefix)} ${currencyFormat.format(buyer.balanceDuePaise / 100.0)} (${stringResource(id = R.string.report_recv_prefix)} ${currencyFormat.format(buyer.amountReceivedPaise / 100.0)})",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = if (buyer.balanceDuePaise > 0) FontWeight.Bold else FontWeight.Normal,
                            color = if (buyer.balanceDuePaise > 0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PlotPnlCard(
    summary: com.example.domain.report.PlotFinancialSummary,
    currencyFormat: NumberFormat
) {
    StandardTonalCard(modifier = Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${stringResource(id = R.string.irrigation_plot_prefix)} ${summary.plotName}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${stringResource(id = R.string.irrigation_crop_prefix)} ${summary.cropNames.joinToString(", ")} (${summary.totalAreaAcres} ${stringResource(id = R.string.report_acres_suffix)})",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                StatusBadge(
                    label = if (summary.cropCount > 1) {
                        stringResource(id = R.string.report_intercrop_combined_badge)
                    } else {
                        stringResource(id = R.string.report_plot_total_badge)
                    },
                    status = BadgeStatus.INFO
                )
            }

            HorizontalDivider()

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(stringResource(id = R.string.report_total_combined_revenue), style = MaterialTheme.typography.bodyMedium)
                Text(currencyFormat.format(summary.grossRevenuePaise / 100.0), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(stringResource(id = R.string.report_total_combined_cost), style = MaterialTheme.typography.bodyMedium)
                Text(currencyFormat.format(summary.totalCostPaise / 100.0), style = MaterialTheme.typography.bodyMedium)
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(stringResource(id = R.string.report_net_plot_profit), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                Text(
                    text = currencyFormat.format(summary.netProfitPaise / 100.0),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    color = if (summary.netProfitPaise >= 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                )
            }
            if (summary.profitPerAcreRupees != null) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(stringResource(id = R.string.report_plot_profit_per_acre), style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
                    Text(
                        text = "${currencyFormat.format(summary.profitPerAcreRupees)}/${stringResource(id = R.string.report_acre_unit)}",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun CropPnlCard(
    summary: CropFinancialSummary,
    currencyFormat: NumberFormat
) {
    StandardTonalCard(modifier = Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = summary.cropName,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                StatusBadge(
                    label = "${summary.allocatedAreaAcres} ${stringResource(id = R.string.report_acres_suffix)}",
                    status = BadgeStatus.SUCCESS
                )
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(stringResource(id = R.string.report_gross_revenue), style = MaterialTheme.typography.bodyMedium)
                Text(currencyFormat.format(summary.grossRevenuePaise / 100.0), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(stringResource(id = R.string.report_allocated_total_cost), style = MaterialTheme.typography.bodyMedium)
                Text(
                    currencyFormat.format(summary.totalCostPaise / 100.0),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error
                )
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(stringResource(id = R.string.report_net_profit), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Text(
                    text = currencyFormat.format(summary.netProfitPaise / 100.0),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = if (summary.netProfitPaise >= 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                )
            }

            if (summary.profitPerAcreRupees != null) {
                Text(
                    text = "${stringResource(id = R.string.report_profit_per_acre)} ${currencyFormat.format(summary.profitPerAcreRupees)}",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun BataiHeroMiniTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    highlight: Boolean = false
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = if (highlight) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.75f)
        else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        border = BorderStroke(
            1.dp,
            if (highlight) MaterialTheme.colorScheme.primary.copy(alpha = 0.7f)
            else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
        )
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = if (highlight) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun OwnedCategorySpendBreakdownCard(
    categories: List<CategorySpendSummary>,
    currencyFormat: NumberFormat,
    isMarathi: Boolean
) {
    val totalSpendPaise = remember(categories) { categories.sumOf { it.amountPaise } }
    var showZeroCategories by remember { mutableStateOf(false) }
    val visibleCategories = remember(categories, showZeroCategories) {
        if (showZeroCategories) categories else categories.filter { it.amountPaise > 0L }.ifEmpty { categories }
    }

    StandardTonalCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("owned_category_breakdown_card")
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isMarathi) "मालकी शेती — वर्गवारीनुसार खर्च (१६ कामे)" else "Category-Wise Spending (16 Activities)",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (isMarathi) "एकूण मालकी शेती खर्च: ${currencyFormat.format(totalSpendPaise / 100.0)}" else "Owned Farms Total Spend: ${currencyFormat.format(totalSpendPaise / 100.0)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (categories.any { it.amountPaise == 0L } && categories.any { it.amountPaise > 0L }) {
                    OutlinedButton(
                        onClick = { showZeroCategories = !showZeroCategories },
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = if (showZeroCategories) {
                                if (isMarathi) "फक्त सक्रिय" else "Active Only"
                            } else {
                                if (isMarathi) "सर्व १६ पहा" else "Show All 16"
                            },
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                }
            }

            if (totalSpendPaise <= 0L) {
                Text(
                    text = if (isMarathi) "मालकीच्या शेतीवर अद्याप खर्च नोंदवलेला नाही." else "No expenses recorded for Owner-managed farms/plots yet.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                visibleCategories.forEach { cat ->
                    val fraction = (cat.percentageOfTotal / 100.0).toFloat().coerceIn(0f, 1f)
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${cat.emoji} ${if (isMarathi) cat.labelMr else cat.labelEn}",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = if (cat.amountPaise > 0L) FontWeight.SemiBold else FontWeight.Normal,
                                modifier = Modifier.weight(1f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${currencyFormat.format(cat.amountRupees)} (${String.format(Locale.US, "%.1f", cat.percentageOfTotal)}%)",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (cat.amountPaise > 0L) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant)
                        ) {
                            if (fraction > 0f) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(fraction.coerceAtLeast(0.02f))
                                        .fillMaxHeight()
                                        .background(MaterialTheme.colorScheme.primary)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WorkerLabourEarningsCard(
    workers: List<WorkerEarningsSummary>,
    currencyFormat: NumberFormat,
    isMarathi: Boolean
) {
    val totalOwned = remember(workers) { workers.sumOf { it.ownedFarmsEarnedPaise } }
    val totalBatai = remember(workers) { workers.sumOf { it.bataiFarmsEarnedPaise } }
    val totalCombined = remember(workers) { workers.sumOf { it.totalEarnedPaise } }
    val totalPaid = remember(workers) { workers.sumOf { it.amountPaidPaise } }
    val totalDue = remember(workers) { workers.sumOf { it.balanceDuePaise } }

    StandardTonalCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("worker_labour_earnings_card")
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                text = if (isMarathi) "कामगार व मजूर कमाई — सर्व शेती (मालकी + बटाई)" else "Labour & Worker Earnings (All Farms)",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = if (isMarathi) {
                    "रोजंदारी, मासिक आणि बटाईदार कुटुंब मजुरांची मालकी व बटाई शेतीवरील एकत्रित कमाई"
                } else {
                    "Daily-wage, monthly/contract, and Bataidar family members across Owned & Shared (Batai) farms"
                },
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (workers.isEmpty()) {
                Text(
                    text = if (isMarathi) "अद्याप कामगार हजेरी किंवा मजुरी नोंदी नाहीत." else "No worker attendance or labour earnings recorded yet.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                workers.forEach { w ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                        border = BorderStroke(
                            1.dp,
                            if (w.isBataiFamilyMember) MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)
                            else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = w.workerName,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = if (isMarathi) w.workerTypeLabelMr else w.workerTypeLabelEn,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (w.isBataiFamilyMember) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = currencyFormat.format(w.totalEarnedRupees),
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = if (isMarathi) "एकूण कमाई" else "Total Earned",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "${if (isMarathi) "मालकी शेती:" else "Owned:"} ${currencyFormat.format(w.ownedFarmsEarnedRupees)}",
                                    style = MaterialTheme.typography.labelSmall
                                )
                                Text(
                                    text = "${if (isMarathi) "बटाई शेती:" else "Batai:"} ${currencyFormat.format(w.bataiFarmsEarnedRupees)}",
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "${if (isMarathi) "दिलेले (Paid):" else "Paid:"} ${currencyFormat.format(w.amountPaidRupees)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "${if (isMarathi) "बाकी देणे:" else "Balance Due:"} ${currencyFormat.format(w.balanceDueRupees)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (w.balanceDuePaise > 0L) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }

                HorizontalDivider()
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(if (isMarathi) "एकूण मालकी + बटाई मजुरी" else "Total Combined (Owned + Batai)", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    Text(currencyFormat.format(totalCombined / 100.0), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.primary)
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(
                        "${if (isMarathi) "मालकी:" else "Owned:"} ${currencyFormat.format(totalOwned / 100.0)} | ${if (isMarathi) "बटाई:" else "Batai:"} ${currencyFormat.format(totalBatai / 100.0)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        "${if (isMarathi) "बाकी:" else "Due:"} ${currencyFormat.format(totalDue / 100.0)}",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (totalDue > 0L) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }
}

@Composable
private fun BataiSettlementCard(
    summary: BataiReportSummary,
    currencyFormat: NumberFormat,
    isMarathi: Boolean = false
) {
    StandardTonalCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("batai_settlement_card_${summary.agreementId}")
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    ProfileAvatar(name = summary.partnerName, size = 40.dp)
                    Column {
                        Text(
                            text = summary.partnerName,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        val scopeLabel = if (summary.applicablePlotNames.isNotEmpty()) {
                            "${summary.farmName} (${summary.applicablePlotNames.joinToString(", ")})"
                        } else {
                            summary.farmName
                        }
                        Text(
                            text = scopeLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                StatusBadge(
                    label = "${summary.ownerProfitPercentage.toInt()}% / ${summary.partnerProfitPercentage.toInt()}%",
                    status = BadgeStatus.INFO
                )
            }

            // Visual Revenue Share Bar
            val ownerRatio = (summary.ownerProfitPercentage.toFloat() / 100f).coerceIn(0.05f, 0.95f)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(MaterialTheme.colorScheme.tertiary.copy(alpha = 0.35f))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(ownerRatio)
                        .fillMaxHeight()
                        .background(MaterialTheme.colorScheme.primary)
                )
            }

            // ================================================================
            // SECTION A — BATAIDAR FARMING PROFIT (PURE CROP P&L)
            // ================================================================
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = if (isMarathi) "विभाग अ — बटाईदार शेती नफा (शुद्ध पीक नफा-तोटा)" else "SECTION A — BATAIDAR FARMING PROFIT (PURE CROP P&L)",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    SettlementRow(
                        label = if (isMarathi) "बटाईदार एकूण पीक विक्री वाटा (${summary.partnerProfitPercentage.toInt()}%)" else "Bataidar Gross Crop Share (${summary.partnerProfitPercentage.toInt()}%)",
                        value = currencyFormat.format(summary.partnerRevenueShareRupees)
                    )
                    SettlementRow(
                        label = if (isMarathi) "वजा: बटाईदाराचा शेती खर्च वाटा" else "Less: Bataidar's Share of Farm Expenses",
                        value = "- ${currencyFormat.format(summary.partnerExpenseResponsibilityRupees)}",
                        valueColor = MaterialTheme.colorScheme.error
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                    SettlementRow(
                        label = if (isMarathi) "= बटाईदार निव्वळ पीक नफा" else "= Bataidar Net Crop Profit",
                        value = currencyFormat.format(summary.partnerNetCropProfitRupees),
                        bold = true,
                        valueColor = if (summary.partnerNetCropProfitPaise >= 0L) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                    )
                    if (summary.partnerFamilyLabourIncomePaise > 0L) {
                        SettlementRow(
                            label = if (isMarathi) "अधिक: बटाईदार कुटुंब मजुरी उत्पन्न (बटाई + मालकी शेत)" else "Plus: Bataidar Family Labour Income (Batai + Owned)",
                            value = "+ ${currencyFormat.format(summary.partnerFamilyLabourIncomeRupees)}",
                            valueColor = MaterialTheme.colorScheme.primary
                        )
                        if (summary.partnerFamilyLabourOnBataiFarmsPaise > 0L || summary.partnerFamilyLabourOnOwnerFarmsPaise > 0L) {
                            Text(
                                text = if (isMarathi) {
                                    "   • बटाई शेत: ${currencyFormat.format(summary.partnerFamilyLabourOnBataiFarmsRupees)} | मालकी शेत: ${currencyFormat.format(summary.partnerFamilyLabourOnOwnerFarmsRupees)}"
                                } else {
                                    "   • Batai Farm: ${currencyFormat.format(summary.partnerFamilyLabourOnBataiFarmsRupees)} | Owned Farm: ${currencyFormat.format(summary.partnerFamilyLabourOnOwnerFarmsRupees)}"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                    SettlementRow(
                        label = if (isMarathi) "= बटाईदाराचा एकूण एकत्रित नफा" else "= Total Combined Profit Earned by Bataidar",
                        value = currencyFormat.format(summary.partnerTotalCombinedProfitRupees),
                        bold = true,
                        valueColor = if (summary.partnerTotalCombinedProfitPaise >= 0L) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                    )
                }
            }

            // ================================================================
            // SECTION B — FINAL CASH SETTLEMENT AFTER STOCK SALES
            // ================================================================
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = if (isMarathi) "विभाग ब — पीक विक्रीनंतरचा अंतिम रोख हिशोब" else "SECTION B — FINAL CASH SETTLEMENT AFTER STOCK SALES",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    SettlementRow(
                        label = if (isMarathi) "बटाईदार एकूण पीक विक्री वाटा" else "Bataidar Gross Crop Share",
                        value = currencyFormat.format(summary.partnerRevenueShareRupees)
                    )
                    SettlementRow(
                        label = if (isMarathi) "वजा: बटाईदाराच्या वाट्याचा मालकाने भरलेला खर्च" else "Less: Bataidar Expenses Paid by Owner",
                        value = "- ${currencyFormat.format(summary.ownerPaidOnBehalfOfPartnerRupees)}",
                        valueColor = MaterialTheme.colorScheme.error
                    )
                    SettlementRow(
                        label = if (isMarathi) "अधिक: मालकाच्या वाट्याचा बटाईदाराने भरलेला खर्च" else "Plus: Owner Expenses Paid by Bataidar",
                        value = "+ ${currencyFormat.format(summary.partnerPaidOnBehalfOfOwnerRupees)}",
                        valueColor = MaterialTheme.colorScheme.primary
                    )
                    SettlementRow(
                        label = if (isMarathi) "अधिक: बटाईदार कुटुंब थकीत मजुरी (बटाई + मालकी शेत)" else "Plus: Unpaid Bataidar Family Labour Wages",
                        value = "+ ${currencyFormat.format(summary.partnerFamilyLabourOutstandingRupees)}",
                        valueColor = MaterialTheme.colorScheme.primary
                    )
                    SettlementRow(
                        label = if (isMarathi) "वजा: मालकाने दिलेली रोख आगाऊ / उचल" else "Less: Cash Advances Given by Owner",
                        value = "- ${currencyFormat.format(summary.ownerAdvancesToPartnerRupees)}",
                        valueColor = MaterialTheme.colorScheme.error
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.primary.copy(alpha = 0.35f))

                    val payableToPartner = summary.finalStockSaleSettlementPayableToPartnerPaise
                    val payableLabel = when {
                        payableToPartner > 0L -> if (isMarathi) "मालकाने बटाईदाराला देय रक्कम" else "Owner Pays Bataidar"
                        payableToPartner < 0L -> if (isMarathi) "बटाईदाराकडून मालकाला येणे" else "Bataidar Owes Owner"
                        else -> if (isMarathi) "अंतिम हिशोब समतोल" else "Fully Settled"
                    }
                    SettlementRow(
                        label = "= $payableLabel",
                        value = currencyFormat.format(kotlin.math.abs(payableToPartner) / 100.0),
                        bold = true,
                        valueColor = if (payableToPartner >= 0L) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                    )
                }
            }

            // Owner vs Partner Actual Outlay & Receipts Audit Details
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = if (isMarathi) "खर्च व विक्री तपशील (Audit)" else "Expense & Receipt Audit Details",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold
                )
                SettlementRow(
                    label = "${stringResource(id = R.string.report_owner_revenue_share)} (${summary.ownerProfitPercentage.toInt()}%)",
                    value = currencyFormat.format(summary.ownerRevenueShareRupees)
                )
                SettlementRow(
                    label = stringResource(id = R.string.report_owner_expense_resp),
                    value = currencyFormat.format(summary.ownerExpenseResponsibilityRupees)
                )
                SettlementRow(
                    label = stringResource(id = R.string.report_owner_actual_paid),
                    value = currencyFormat.format(summary.ownerActualPaidRupees)
                )
                SettlementRow(
                    label = stringResource(id = R.string.report_partner_actual_paid),
                    value = currencyFormat.format(summary.partnerActualPaidRupees)
                )
                if (summary.ownerRevenueCashReceivedPaise > 0L || summary.partnerRevenueCashReceivedPaise > 0L) {
                    SettlementRow(
                        label = stringResource(R.string.report_owner_receipts),
                        value = currencyFormat.format(summary.ownerRevenueCashReceivedPaise / 100.0)
                    )
                    SettlementRow(
                        label = stringResource(R.string.report_partner_receipts),
                        value = currencyFormat.format(summary.partnerRevenueCashReceivedPaise / 100.0)
                    )
                }
                if (summary.ownerLabourAdvancePaise > 0L) {
                    SettlementRow(
                        label = stringResource(R.string.report_owner_labour_advance),
                        value = currencyFormat.format(summary.ownerLabourAdvancePaise / 100.0)
                    )
                }
                if (summary.partnerLabourAdvancePaise > 0L) {
                    SettlementRow(
                        label = stringResource(R.string.report_partner_labour_advance),
                        value = currencyFormat.format(summary.partnerLabourAdvancePaise / 100.0)
                    )
                }
            }

            if (!summary.isRuleConfigured) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.errorContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = stringResource(id = R.string.report_incomplete_rules_warning, summary.unconfiguredExpensesCount),
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = stringResource(id = R.string.report_net_settlement_summary),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = if (isMarathi) summary.settlementNoteMr else summary.settlementNoteEn,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }
        }
    }
}

@Composable
private fun SettlementRow(
    label: String,
    value: String,
    bold: Boolean = false,
    valueColor: Color = MaterialTheme.colorScheme.onSurface
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = if (bold) MaterialTheme.typography.bodyMedium else MaterialTheme.typography.bodySmall,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal,
            modifier = Modifier.weight(1f)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = value,
            style = if (bold) MaterialTheme.typography.bodyMedium else MaterialTheme.typography.bodySmall,
            fontWeight = if (bold) FontWeight.ExtraBold else FontWeight.SemiBold,
            color = valueColor
        )
    }
}

private fun buildReportShareText(
    pnl: CompleteFinancialReportData,
    currencyFormat: NumberFormat
): String {
    return buildString {
        appendLine("SMART KRUSHI FINANCIAL REPORT")
        appendLine("Owned Farms Income: ${currencyFormat.format(pnl.ownerFarmsIncomeRupees)}")
        appendLine("Owned Farms Expenses: ${currencyFormat.format(pnl.ownerFarmsExpenseRupees)}")
        appendLine("Owned Farms Net Profit: ${currencyFormat.format(pnl.ownerFarmsNetProfitRupees)}")
        if (pnl.overallRoiPercentage != null) {
            appendLine("ROI: ${String.format(Locale.US, "%.1f", pnl.overallRoiPercentage)}%")
        }
        val activeCats = pnl.ownedCategoryBreakdown.filter { it.amountPaise > 0L }
        if (activeCats.isNotEmpty()) {
            appendLine()
            appendLine("OWNED CATEGORY SPENDING:")
            activeCats.forEach { cat ->
                appendLine("- ${cat.labelEn}: ${currencyFormat.format(cat.amountRupees)} (${String.format(Locale.US, "%.1f", cat.percentageOfTotal)}%)")
            }
        }
        if (pnl.workerEarningsBreakdown.isNotEmpty()) {
            appendLine()
            appendLine("WORKER / LABOUR EARNINGS (ALL FARMS):")
            pnl.workerEarningsBreakdown.forEach { w ->
                appendLine("- ${w.workerName} (${w.workerTypeLabelEn}): Owned ${currencyFormat.format(w.ownedFarmsEarnedRupees)} + Batai ${currencyFormat.format(w.bataiFarmsEarnedRupees)} = Total ${currencyFormat.format(w.totalEarnedRupees)} | Paid ${currencyFormat.format(w.amountPaidRupees)} | Due ${currencyFormat.format(w.balanceDueRupees)}")
            }
        }
        if (pnl.bataiSummaries.isNotEmpty()) {
            appendLine()
            appendLine("BATAI PROFIT & STOCK SALE SETTLEMENTS:")
            pnl.bataiSummaries.forEach { bat ->
                appendLine("Partner: ${bat.partnerName} (${bat.farmName})")
                appendLine("  Section A Net Crop Profit: ${currencyFormat.format(bat.partnerNetCropProfitRupees)} | Combined Profit (incl. Family Labour): ${currencyFormat.format(bat.partnerTotalCombinedProfitRupees)}")
                val payDir = if (bat.finalStockSaleSettlementPayableToPartnerPaise >= 0L) "Owner Pays Bataidar" else "Bataidar Owes Owner"
                appendLine("  Section B Final Cash Settlement: $payDir ${currencyFormat.format(kotlin.math.abs(bat.finalStockSaleSettlementPayableToPartnerPaise) / 100.0)} (Advances: ${currencyFormat.format(bat.ownerAdvancesToPartnerRupees)})")
            }
        }
    }
}
