package com.example.ui.batai

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Agriculture
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Handshake
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Divider
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SecondaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.batai.AgreementStatus
import com.example.data.model.batai.AssignmentScope
import com.example.data.model.batai.BataiAgreement
import com.example.data.model.batai.ExpenseResponsibilityRule
import com.example.data.model.batai.ExpenseWorkCategory
import com.example.data.model.batai.Partner
import com.example.data.model.batai.ResponsibilityType
import com.example.data.model.farm.Farm
import com.example.data.model.farm.Plot
import com.example.ui.auth.GoogleSignInButton
import com.example.ui.components.KrushiFeatureTopBar
import com.example.ui.components.NumberedFormSection
import com.example.ui.i18n.AppLanguage
import com.example.ui.theme.Krushi700
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BataiScreen(
    state: BataiUiState,
    viewModel: BataiViewModel,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler {
        if (state.currentTab == BataiTab.CREATE_AGREEMENT) {
            viewModel.selectTab(BataiTab.AGREEMENTS)
        } else {
            onBackClick()
        }
    }

    val isMarathi = state.language == AppLanguage.MARATHI

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            KrushiFeatureTopBar(
                title = if (isMarathi) "बटाईदार व करार" else "Bataidar & Agreements",
                onBack = {
                    if (state.currentTab == BataiTab.CREATE_AGREEMENT) viewModel.selectTab(BataiTab.AGREEMENTS)
                    else onBackClick()
                },
                backModifier = Modifier.testTag("batai_back_button"),
                actions = {
                    if (state.currentTab != BataiTab.CREATE_AGREEMENT) {
                        Button(
                            onClick = { viewModel.startCreateAgreementFlow() },
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                            modifier = Modifier.testTag("btn_new_agreement")
                        ) {
                            Icon(imageVector = Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = if (isMarathi) "नवीन करार" else "New Agreement",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            )
        },
        floatingActionButton = {
            if (state.currentTab == BataiTab.PARTNERS) {
                FloatingActionButton(
                    onClick = { viewModel.openCreatePartnerDialog() },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.testTag("fab_add_partner")
                ) {
                    Icon(imageVector = Icons.Default.Add, contentDescription = "Add Partner")
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // Tab Selector
            if (state.currentTab != BataiTab.CREATE_AGREEMENT) {
                SecondaryTabRow(
                    selectedTabIndex = if (state.currentTab == BataiTab.AGREEMENTS) 0 else 1,
                    containerColor = MaterialTheme.colorScheme.surface
                ) {
                    Tab(
                        selected = state.currentTab == BataiTab.AGREEMENTS,
                        onClick = { viewModel.selectTab(BataiTab.AGREEMENTS) },
                        text = {
                            Text(
                                text = if (isMarathi) "करार (${state.agreements.size})" else "Agreements (${state.agreements.size})",
                                fontWeight = if (state.currentTab == BataiTab.AGREEMENTS) FontWeight.Bold else FontWeight.Normal
                            )
                        },
                        modifier = Modifier.testTag("tab_agreements")
                    )
                    Tab(
                        selected = state.currentTab == BataiTab.PARTNERS,
                        onClick = { viewModel.selectTab(BataiTab.PARTNERS) },
                        text = {
                            Text(
                                text = if (isMarathi) "बटाईदार (${state.partners.size})" else "Partners (${state.partners.size})",
                                fontWeight = if (state.currentTab == BataiTab.PARTNERS) FontWeight.Bold else FontWeight.Normal
                            )
                        },
                        modifier = Modifier.testTag("tab_partners")
                    )
                }
            }

            // Notification / Feedback Banners
            state.errorMessage?.let { error ->
                BataiFeedbackBanner(message = error, isError = true, onDismiss = { viewModel.clearFeedback() })
            }
            state.successMessage?.let { success ->
                BataiFeedbackBanner(message = success, isError = false, onDismiss = { viewModel.clearFeedback() })
            }



            // Main Tab Content
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .weight(1f)
            ) {
                when (state.currentTab) {
                    BataiTab.AGREEMENTS -> {
                        AgreementsListView(
                            state = state,
                            viewModel = viewModel,
                            onNewAgreementClick = { viewModel.startCreateAgreementFlow() }
                        )
                    }
                    BataiTab.PARTNERS -> {
                        PartnersListView(
                            state = state,
                            viewModel = viewModel
                        )
                    }
                    BataiTab.CREATE_AGREEMENT -> {
                        CreateAgreementWizardView(
                            state = state,
                            viewModel = viewModel
                        )
                    }
                }

                if (state.isActionLoading) {
                    Surface(
                        color = Color.Black.copy(alpha = 0.4f),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Card(
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                            ) {
                                Row(
                                    modifier = Modifier.padding(20.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    CircularProgressIndicator(modifier = Modifier.size(28.dp))
                                    Spacer(modifier = Modifier.width(16.dp))
                                    Text(
                                        text = if (isMarathi) "प्रक्रिया सुरू आहे..." else "Processing...",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Dialogs
    if (state.partnerDialog.isOpen) {
        PartnerFormDialog(
            dialogState = state.partnerDialog,
            isMarathi = isMarathi,
            onNameChange = { viewModel.onPartnerNameChange(it) },
            onPhoneChange = { viewModel.onPartnerPhoneChange(it) },
            onVillageChange = { viewModel.onPartnerVillageChange(it) },
            onNotesChange = { viewModel.onPartnerNotesChange(it) },
            onDismiss = { viewModel.closePartnerDialog() },
            onSave = { viewModel.savePartner() }
        )
    }

    state.confirmAction?.let { action ->
        ConfirmActionDialog(
            action = action,
            isMarathi = isMarathi,
            onDismiss = { viewModel.dismissConfirmAction() },
            onConfirm = { viewModel.executeConfirmAction() }
        )
    }

    state.selectedAgreement?.let { agreement ->
        AgreementDetailDialog(
            agreement = agreement,
            farm = state.farms.firstOrNull { it.id == agreement.farmId },
            plots = state.farmPlotsMap[agreement.farmId] ?: emptyList(),
            isMarathi = isMarathi,
            onDismiss = { viewModel.selectAgreement(null) },
            onEndClick = {
                viewModel.selectAgreement(null)
                viewModel.promptEndAgreement(agreement)
            },
            onCancelClick = {
                viewModel.selectAgreement(null)
                viewModel.promptCancelAgreement(agreement)
            }
        )
    }
}

// =================================================================
// 1. AGREEMENTS LIST VIEW
// =================================================================

@Composable
fun AgreementsListView(
    state: BataiUiState,
    viewModel: BataiViewModel,
    onNewAgreementClick: () -> Unit
) {
    val isMarathi = state.language == AppLanguage.MARATHI
    var filterStatus by remember { mutableStateOf<AgreementStatus?>(null) }
    var agreementToEdit by remember { mutableStateOf<BataiAgreement?>(null) }

    val filteredAgreements = state.agreements.filter { agreement ->
        if (filterStatus == null) true else agreement.statusEnum == filterStatus
    }

    if (state.agreements.isEmpty()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.size(72.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.Handshake,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(36.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = if (isMarathi) "अद्याप बटाई करार नाहीत" else "No Batai Agreements Yet",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = if (isMarathi)
                        "शेतीसाठी बटाईदार भागीदार नियुक्त करा आणि नफा व खर्च वाटणीचे स्पष्ट नियम निश्चित करा."
                    else
                        "Assign a trusted Bataidar partner for your farm or selected plots with explicit profit-sharing and expense rules.",
                    style = MaterialTheme.typography.bodyMedium,
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
                Spacer(modifier = Modifier.height(20.dp))
                Button(
                    onClick = onNewAgreementClick,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.testTag("btn_empty_new_agreement")
                ) {
                    Icon(imageVector = Icons.Default.Add, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(text = if (isMarathi) "पहिला बटाई करार तयार करा" else "Create First Batai Agreement")
                }
            }
        }
    } else {
        Column(modifier = Modifier.fillMaxSize()) {
            // Filter chips row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = filterStatus == null,
                    onClick = { filterStatus = null },
                    label = { Text(if (isMarathi) "सर्व" else "All") }
                )
                FilterChip(
                    selected = filterStatus == AgreementStatus.ACTIVE,
                    onClick = { filterStatus = AgreementStatus.ACTIVE },
                    label = { Text(if (isMarathi) "सक्रिय" else "Active") }
                )
                FilterChip(
                    selected = filterStatus == AgreementStatus.ENDED,
                    onClick = { filterStatus = AgreementStatus.ENDED },
                    label = { Text(if (isMarathi) "समाप्त" else "Ended") }
                )
                FilterChip(
                    selected = filterStatus == AgreementStatus.CANCELLED,
                    onClick = { filterStatus = AgreementStatus.CANCELLED },
                    label = { Text(if (isMarathi) "रद्द" else "Cancelled") }
                )
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 80.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(filteredAgreements, key = { it.id }) { agreement ->
                    val farm = state.farms.firstOrNull { it.id == agreement.farmId }
                    val plots = state.farmPlotsMap[agreement.farmId] ?: emptyList()
                    AgreementCard(
                        agreement = agreement,
                        farm = farm,
                        plots = plots,
                        isMarathi = isMarathi,
                        onClick = { viewModel.selectAgreement(agreement) },
                        onEditClick = { agreementToEdit = agreement },
                        onDeleteClick = { viewModel.deleteAgreement(agreement) },
                        onEndClick = { viewModel.promptEndAgreement(agreement) },
                        onCancelClick = { viewModel.promptCancelAgreement(agreement) }
                    )
                }
            }
        }

        agreementToEdit?.let { agr ->
            var ownerPct by remember(agr.id) { mutableStateOf(agr.ownerProfitPercentage.toInt().toString()) }
            var partnerPct by remember(agr.id) { mutableStateOf(agr.partnerProfitPercentage.toInt().toString()) }
            var editNotes by remember(agr.id) { mutableStateOf(agr.notes) }
            AlertDialog(
                onDismissRequest = { agreementToEdit = null },
                title = { Text(if (isMarathi) "बटाई करार संपादित करा" else "Edit Batai Agreement", fontWeight = FontWeight.Bold) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = ownerPct,
                            onValueChange = {
                                ownerPct = it
                                val o = it.toDoubleOrNull()
                                if (o != null && o in 0.0..100.0) partnerPct = (100.0 - o).toInt().toString()
                            },
                            label = { Text(if (isMarathi) "मालक नफा हिस्सा (%)" else "Owner Profit Share (%)") },
                            singleLine = true
                        )
                        OutlinedTextField(
                            value = partnerPct,
                            onValueChange = { partnerPct = it },
                            label = { Text(if (isMarathi) "बटाईदार नफा हिस्सा (%)" else "Bataidar Profit Share (%)") },
                            singleLine = true
                        )
                        OutlinedTextField(
                            value = editNotes,
                            onValueChange = { editNotes = it },
                            label = { Text(if (isMarathi) "नोंद / अटी" else "Agreement Notes") }
                        )
                    }
                },
                confirmButton = {
                    Button(onClick = {
                        val o = ownerPct.toDoubleOrNull() ?: agr.ownerProfitPercentage
                        val p = partnerPct.toDoubleOrNull() ?: agr.partnerProfitPercentage
                        viewModel.updateAgreementDetails(agr, o, p, editNotes)
                        agreementToEdit = null
                    }) {
                        Text(if (isMarathi) "जतन करा" else "Save")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { agreementToEdit = null }) {
                        Text(if (isMarathi) "रद्द करा" else "Cancel")
                    }
                }
            )
        }
    }
}

@Composable
fun AgreementCard(
    agreement: BataiAgreement,
    farm: Farm?,
    plots: List<Plot>,
    isMarathi: Boolean,
    onClick: () -> Unit,
    onEditClick: () -> Unit = {},
    onDeleteClick: () -> Unit = {},
    onEndClick: () -> Unit,
    onCancelClick: () -> Unit
) {
    val statusColor = when (agreement.statusEnum) {
        AgreementStatus.ACTIVE -> Color(0xFF2E7D32)
        AgreementStatus.DRAFT -> Color(0xFFE65100)
        AgreementStatus.ENDED -> Color(0xFF616161)
        AgreementStatus.CANCELLED -> MaterialTheme.colorScheme.error
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .testTag("agreement_card_${agreement.id}"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            // Header Row: Farm name + Status Badge
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Default.Agriculture,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = farm?.farmName ?: (if (isMarathi) "शेत ID: ${agreement.farmId}" else "Farm ID: ${agreement.farmId}"),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = statusColor.copy(alpha = 0.12f),
                    modifier = Modifier.padding(start = 8.dp)
                ) {
                    Text(
                        text = if (isMarathi) agreement.statusEnum.labelMr else agreement.statusEnum.labelEn,
                        color = statusColor,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Partner Info Row
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    modifier = Modifier.size(28.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.Person,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                    Text(
                        text = "${if (isMarathi) "बटाईदार:" else "Partner:"} ${agreement.partnerName}",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Scope & Applicable Plots
            val scopeText = if (agreement.scopeEnum == AssignmentScope.ENTIRE_FARM) {
                if (isMarathi) "व्याप्ती: संपूर्ण शेत (${farm?.totalArea ?: 0.0} ${farm?.unitEnum?.labelMr ?: "एकर"})"
                else "Scope: Entire Farm (${farm?.totalArea ?: 0.0} ${farm?.unitEnum?.labelEn ?: "Acres"})"
            } else {
                val selectedPlotsNames = plots.filter { agreement.applicablePlotIds.contains(it.id) }.map { it.name }
                val plotsStr = if (selectedPlotsNames.isNotEmpty()) selectedPlotsNames.joinToString(", ") else "${agreement.applicablePlotIds.size} plots"
                if (isMarathi) "व्याप्ती: निवडक गट ($plotsStr)" else "Scope: Selected Plots ($plotsStr)"
            }

            Text(
                text = scopeText,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(8.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
            Spacer(modifier = Modifier.height(8.dp))

            // Profit & Expense Rule summary
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = if (isMarathi) "नफा वाटणी" else "Profit Split",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "${agreement.ownerProfitPercentage.toInt()}% ${if (isMarathi) "मालक" else "Owner"} / ${agreement.partnerProfitPercentage.toInt()}% ${if (isMarathi) "बटाई" else "Batai"}",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                val configuredRulesCount = agreement.expenseRules.count { it.respTypeEnum != ResponsibilityType.UNCONFIGURED }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = if (isMarathi) "खर्च नियम" else "Expense Rules",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = if (isMarathi) "$configuredRulesCount/12 निश्चित" else "$configuredRulesCount/12 configured",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        color = if (configuredRulesCount > 0) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.outline
                    )
                }
            }

            // Quick actions (Edit, End, Cancel/Delete)
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onEditClick, modifier = Modifier.size(32.dp)) {
                    Icon(Icons.Default.Edit, contentDescription = "Edit Agreement", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                }
                IconButton(onClick = onDeleteClick, modifier = Modifier.size(32.dp)) {
                    Icon(Icons.Default.Delete, contentDescription = "Delete Agreement", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                }
                if (agreement.statusEnum == AgreementStatus.ACTIVE) {
                    Spacer(modifier = Modifier.width(6.dp))
                    OutlinedButton(
                        onClick = onEndClick,
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                        modifier = Modifier.height(34.dp)
                    ) {
                        Text(if (isMarathi) "करार समाप्त करा" else "End Agreement", style = MaterialTheme.typography.labelSmall)
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    OutlinedButton(
                        onClick = onCancelClick,
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                        modifier = Modifier.height(34.dp)
                    ) {
                        Text(if (isMarathi) "रद्द करा" else "Cancel", style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }
    }
}

// =================================================================
// 2. PARTNERS LIST VIEW
// =================================================================

@Composable
fun PartnersListView(
    state: BataiUiState,
    viewModel: BataiViewModel
) {
    val isMarathi = state.language == AppLanguage.MARATHI

    if (state.partners.isEmpty()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    modifier = Modifier.size(72.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(imageVector = Icons.Default.Person, contentDescription = null, modifier = Modifier.size(36.dp))
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = if (isMarathi) "अद्याप बटाईदार नोंदवलेले नाहीत" else "No Partners Registered",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = if (isMarathi) "तुमच्या शेतीतील बटाईदारांचे नाव व संपर्क जतन करा." else "Save contact details of your farming partners / Bataidars.",
                    style = MaterialTheme.typography.bodyMedium,
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(16.dp))
                Button(
                    onClick = { viewModel.openCreatePartnerDialog() },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.testTag("btn_empty_add_partner")
                ) {
                    Icon(imageVector = Icons.Default.Add, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (isMarathi) "नवीन बटाईदार जोडा" else "Add New Partner")
                }
            }
        }
    } else {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 80.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(state.partners, key = { it.id }) { partner ->
                val activeAgreementsCount = state.agreements.count { it.partnerId == partner.id && it.statusEnum == AgreementStatus.ACTIVE }

                PartnerCard(
                    partner = partner,
                    activeAgreementsCount = activeAgreementsCount,
                    isMarathi = isMarathi,
                    onEditClick = { viewModel.openEditPartnerDialog(partner) },
                    onArchiveClick = { viewModel.promptArchivePartner(partner) }
                )
            }
        }
    }
}

@Composable
fun PartnerCard(
    partner: Partner,
    activeAgreementsCount: Int,
    isMarathi: Boolean,
    onEditClick: () -> Unit,
    onArchiveClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("partner_card_${partner.id}"),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.size(44.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.Person,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = partner.name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )

                if (partner.phoneNumber.isNotBlank()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(imageVector = Icons.Default.Phone, contentDescription = null, modifier = Modifier.size(13.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = partner.phoneNumber,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                if (partner.village.isNotBlank()) {
                    Text(
                        text = "${if (isMarathi) "गाव:" else "Village:"} ${partner.village}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = if (activeAgreementsCount > 0) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.padding(top = 4.dp)
                ) {
                    Text(
                        text = if (isMarathi) "सक्रिय करार: $activeAgreementsCount" else "Active Agreements: $activeAgreementsCount",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }

            IconButton(onClick = onEditClick) {
                Icon(imageVector = Icons.Default.Edit, contentDescription = "Edit Partner", tint = MaterialTheme.colorScheme.primary)
            }

            IconButton(onClick = onArchiveClick) {
                Icon(imageVector = Icons.Default.Delete, contentDescription = "Archive Partner", tint = MaterialTheme.colorScheme.error)
            }
        }
    }
}

// =================================================================
// 3. CREATE AGREEMENT WIZARD
// =================================================================

@Composable
fun CreateAgreementWizardView(
    state: BataiUiState,
    viewModel: BataiViewModel
) {
    val isMarathi = state.language == AppLanguage.MARATHI
    val flow = state.createFlow
    val currentStep = flow.currentStep

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        // Step progress header
        WizardProgressBar(currentStep = currentStep, isMarathi = isMarathi)

        Spacer(modifier = Modifier.height(14.dp))

        flow.validationError?.let { err ->
            Surface(
                color = MaterialTheme.colorScheme.errorContainer,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp)
            ) {
                Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(imageVector = Icons.Default.Warning, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(text = err, color = MaterialTheme.colorScheme.onErrorContainer, style = MaterialTheme.typography.bodySmall)
                }
            }
        }

        Box(modifier = Modifier
            .weight(1f)
            .fillMaxWidth()
        ) {
            when (currentStep) {
                CreateAgreementStep.SELECT_FARM -> {
                    Step1SelectFarm(
                        state = state,
                        flow = flow,
                        isMarathi = isMarathi,
                        onSelectFarm = { viewModel.selectWizardFarm(it) }
                    )
                }
                CreateAgreementStep.SELECT_PARTNER -> {
                    Step2SelectPartner(
                        state = state,
                        flow = flow,
                        isMarathi = isMarathi,
                        onSelectPartner = { viewModel.selectWizardPartner(it) },
                        onAddNewPartner = { viewModel.openCreatePartnerDialog() }
                    )
                }
                CreateAgreementStep.ASSIGNMENT_SCOPE -> {
                    Step3AssignmentScope(
                        state = state,
                        flow = flow,
                        isMarathi = isMarathi,
                        onSetScope = { viewModel.setWizardScope(it) },
                        onTogglePlot = { viewModel.toggleWizardPlotSelection(it) }
                    )
                }
                CreateAgreementStep.RULES_CONFIGURATION -> {
                    Step4RulesConfiguration(
                        flow = flow,
                        isMarathi = isMarathi,
                        onProfitSharingChange = { o, p -> viewModel.setWizardProfitSharing(o, p) },
                        onExpenseRuleChange = { cat, resp, o, p, notes -> viewModel.setWizardExpenseRule(cat, resp, o, p, notes) },
                        onLabourRuleChange = { resp, o, p, notes -> viewModel.setWizardLabourRule(resp, o, p, notes) }
                    )
                }
                CreateAgreementStep.REVIEW -> {
                    Step5ReviewAndActivate(
                        state = state,
                        flow = flow,
                        isMarathi = isMarathi,
                        onNotesChange = { viewModel.setWizardNotes(it) }
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Navigation controls
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            if (currentStep != CreateAgreementStep.SELECT_FARM) {
                OutlinedButton(
                    onClick = { viewModel.prevWizardStep() },
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.testTag("wizard_prev_btn")
                ) {
                    Text(if (isMarathi) "मागे" else "Previous")
                }
            } else {
                OutlinedButton(
                    onClick = { viewModel.selectTab(BataiTab.AGREEMENTS) },
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text(if (isMarathi) "रद्द करा" else "Cancel")
                }
            }

            if (currentStep == CreateAgreementStep.REVIEW) {
                Button(
                    onClick = { viewModel.submitAgreement() },
                    enabled = !flow.isSubmitting,
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                    modifier = Modifier.testTag("wizard_activate_btn")
                ) {
                    Icon(imageVector = Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (flow.isSubmitting) (if (isMarathi) "सक्रिय करत आहे..." else "Activating...")
                        else (if (isMarathi) "करार सक्रिय करा" else "Activate Agreement"),
                        fontWeight = FontWeight.Bold
                    )
                }
            } else {
                Button(
                    onClick = { viewModel.nextWizardStep() },
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.testTag("wizard_next_btn")
                ) {
                    Text(if (isMarathi) "पुढे" else "Next")
                }
            }
        }
    }
}

@Composable
fun WizardProgressBar(currentStep: CreateAgreementStep, isMarathi: Boolean) {
    val steps = listOf(
        CreateAgreementStep.SELECT_FARM to if (isMarathi) "१. शेत" else "1. Farm",
        CreateAgreementStep.SELECT_PARTNER to if (isMarathi) "२. बटाईदार" else "2. Partner",
        CreateAgreementStep.ASSIGNMENT_SCOPE to if (isMarathi) "३. व्याप्ती" else "3. Scope",
        CreateAgreementStep.RULES_CONFIGURATION to if (isMarathi) "४. नियम" else "4. Rules",
        CreateAgreementStep.REVIEW to if (isMarathi) "५. पडताळणी" else "5. Review"
    )

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        steps.forEach { (step, label) ->
            val isCurrent = step == currentStep
            val isPassed = step.ordinal < currentStep.ordinal
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Surface(
                    shape = CircleShape,
                    color = when {
                        isPassed -> MaterialTheme.colorScheme.primary
                        isCurrent -> MaterialTheme.colorScheme.primaryContainer
                        else -> MaterialTheme.colorScheme.surfaceVariant
                    },
                    modifier = Modifier.size(24.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        if (isPassed) {
                            Icon(imageVector = Icons.Default.Check, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(14.dp))
                        } else {
                            Text(
                                text = "${step.ordinal + 1}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (isCurrent) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.outline
                            )
                        }
                    }
                }
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isCurrent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Normal
                )
            }
        }
    }
}

// Wizard Step 1: Select Farm
@Composable
fun Step1SelectFarm(
    state: BataiUiState,
    flow: CreateAgreementFlowState,
    isMarathi: Boolean,
    onSelectFarm: (String) -> Unit
) {
    Column(modifier = Modifier
        .fillMaxSize()
        .verticalScroll(rememberScrollState())) {
        Text(
            text = if (isMarathi) "पायरी १: करार लागू करायचे शेत निवडा" else "Step 1: Select Farm for Batai Agreement",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = if (isMarathi) "कायद्यानुसार शेत मालक म्हणून तुम्हीच राहाल. बटाईदार हा शेती व्यवस्थापक असेल."
            else "Every farm remains legally owned by you. The Bataidar acts as farm manager/partner.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(modifier = Modifier.height(14.dp))

        if (state.farms.isEmpty()) {
            Text(
                text = if (isMarathi) "नोंदणीकृत शेत सापडले नाही. कृपया आधी शेत तयार करा." else "No farms registered yet. Please add a farm first.",
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodyMedium
            )
        } else {
            state.farms.forEach { farm ->
                val isSelected = farm.id == flow.selectedFarmId
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                        .clickable { onSelectFarm(farm.id) }
                        .testTag("farm_radio_${farm.id}"),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f) else MaterialTheme.colorScheme.surface
                    ),
                    border = BorderStroke(if (isSelected) 2.dp else 1.dp, if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = isSelected,
                            onClick = { onSelectFarm(farm.id) }
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(text = farm.farmName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text(
                                text = "${farm.totalArea} ${if (isMarathi) farm.unitEnum.labelMr else farm.unitEnum.labelEn} • ${farm.plotCount} ${if (isMarathi) "प्लॉट" else "Plots"} • ${farm.location}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

// Wizard Step 2: Select Partner
@Composable
fun Step2SelectPartner(
    state: BataiUiState,
    flow: CreateAgreementFlowState,
    isMarathi: Boolean,
    onSelectPartner: (String) -> Unit,
    onAddNewPartner: () -> Unit
) {
    Column(modifier = Modifier
        .fillMaxSize()
        .verticalScroll(rememberScrollState())) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (isMarathi) "पायरी २: बटाईदार निवडा" else "Step 2: Select Bataidar Partner",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = if (isMarathi) "अस्तित्वातील बटाईदार निवडा किंवा नवीन नोंदवा." else "Select an existing partner or register a new one.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            TextButton(onClick = onAddNewPartner, modifier = Modifier.testTag("btn_wizard_add_partner")) {
                Icon(imageVector = Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text(if (isMarathi) "नवीन बटाईदार" else "Add New")
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        if (state.partners.isEmpty()) {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = if (isMarathi) "अद्याप बटाईदार नोंदवलेले नाहीत" else "No partners registered yet",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Button(onClick = onAddNewPartner) {
                        Text(if (isMarathi) "बटाईदार नोंदवा" else "Register Partner")
                    }
                }
            }
        } else {
            state.partners.forEach { partner ->
                val isSelected = partner.id == flow.selectedPartnerId
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                        .clickable { onSelectPartner(partner.id) }
                        .testTag("partner_radio_${partner.id}"),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f) else MaterialTheme.colorScheme.surface
                    ),
                    border = BorderStroke(if (isSelected) 2.dp else 1.dp, if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = isSelected,
                            onClick = { onSelectPartner(partner.id) }
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(text = partner.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            if (partner.phoneNumber.isNotBlank()) {
                                Text(text = partner.phoneNumber, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            if (partner.village.isNotBlank()) {
                                Text(text = "${if (isMarathi) "गाव:" else "Village:"} ${partner.village}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        }
    }
}

// Wizard Step 3: Assignment Scope
@Composable
fun Step3AssignmentScope(
    state: BataiUiState,
    flow: CreateAgreementFlowState,
    isMarathi: Boolean,
    onSetScope: (AssignmentScope) -> Unit,
    onTogglePlot: (String) -> Unit
) {
    val farmPlots = state.farmPlotsMap[flow.selectedFarmId] ?: emptyList()

    Column(modifier = Modifier
        .fillMaxSize()
        .verticalScroll(rememberScrollState())) {
        Text(
            text = if (isMarathi) "पायरी ३: बटाई कराराची व्याप्ती" else "Step 3: Assignment Scope",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = if (isMarathi) "बटाईदाराला संपूर्ण शेत द्यायचे आहे की काही निवडक प्लॉट?" else "Assign partner to the entire farm or selected plots.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(modifier = Modifier.height(14.dp))

        // Option A: Entire Farm
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onSetScope(AssignmentScope.ENTIRE_FARM) },
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(
                containerColor = if (flow.scope == AssignmentScope.ENTIRE_FARM) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f) else MaterialTheme.colorScheme.surface
            ),
            border = BorderStroke(if (flow.scope == AssignmentScope.ENTIRE_FARM) 2.dp else 1.dp, if (flow.scope == AssignmentScope.ENTIRE_FARM) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant)
        ) {
            Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                RadioButton(
                    selected = flow.scope == AssignmentScope.ENTIRE_FARM,
                    onClick = { onSetScope(AssignmentScope.ENTIRE_FARM) }
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                    Text(
                        text = if (isMarathi) "संपूर्ण शेत (Entire Farm)" else "Entire Farm",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (isMarathi) "शेतातील सर्व गट व पिकांसाठी हा बटाईदार व्यवस्थापक असेल." else "Bataidar manages all plots and sessions across the farm.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Option B: Selected Plots
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onSetScope(AssignmentScope.SELECTED_PLOTS) },
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(
                containerColor = if (flow.scope == AssignmentScope.SELECTED_PLOTS) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f) else MaterialTheme.colorScheme.surface
            ),
            border = BorderStroke(if (flow.scope == AssignmentScope.SELECTED_PLOTS) 2.dp else 1.dp, if (flow.scope == AssignmentScope.SELECTED_PLOTS) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    RadioButton(
                        selected = flow.scope == AssignmentScope.SELECTED_PLOTS,
                        onClick = { onSetScope(AssignmentScope.SELECTED_PLOTS) }
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = if (isMarathi) "निवडक प्लॉट / गट (Selected Plots)" else "Selected Plots Only",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (isMarathi) "फक्त निवडलेल्या प्लॉटपुरताच बटाई करार लागू राहील." else "Batai agreement is limited to chosen plots only.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                if (flow.scope == AssignmentScope.SELECTED_PLOTS) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = if (isMarathi) "लागू असलेले प्लॉट निवडा:" else "Check applicable plots:",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(6.dp))

                    if (farmPlots.isEmpty()) {
                        Text(
                            text = if (isMarathi) "या शेतात कोणतेही प्लॉट जोडलेले नाहीत." else "No plots configured on this farm.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    } else {
                        farmPlots.forEach { plot ->
                            val isChecked = flow.selectedPlotIds.contains(plot.id)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp)
                                    .clickable { onTogglePlot(plot.id) },
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                androidx.compose.material3.Checkbox(
                                    checked = isChecked,
                                    onCheckedChange = { onTogglePlot(plot.id) }
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "${plot.name} (${plot.area} ${if (isMarathi) plot.unitEnum.labelMr else plot.unitEnum.labelEn})",
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

// Wizard Step 4: Rules Configuration
@Composable
fun Step4RulesConfiguration(
    flow: CreateAgreementFlowState,
    isMarathi: Boolean,
    onProfitSharingChange: (String, String) -> Unit,
    onExpenseRuleChange: (ExpenseWorkCategory, ResponsibilityType, Double, Double, String) -> Unit,
    onLabourRuleChange: (ResponsibilityType, Double, Double, String) -> Unit
) {
    Column(modifier = Modifier
        .fillMaxSize()
        .verticalScroll(rememberScrollState())) {
        Text(
            text = if (isMarathi) "पायरी ४: नफा व खर्च वाटणीचे नियम" else "Step 4: Profit & Expense Sharing Rules",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = if (isMarathi)
                "नफा आणि खर्च नियम वेगळे असू शकतात. ज्या कामाचा नियम निश्चित नाही तो अस्पष्ट न राहता 'अनिश्चित' राहील (५०:५० गृहीत धरले जाणार नाही)."
            else
                "Profit and expenses are distinct business rules. Missing rules remain explicitly unconfigured (not assumed 50:50).",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(modifier = Modifier.height(14.dp))

        // Numbered sections keep the financial agreement steps easy to review.
        NumberedFormSection(number = 1, title = if (isMarathi) "नफा वाटणी" else "Profit sharing") {
            Column(modifier = Modifier.fillMaxWidth()) {
                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedTextField(
                        value = flow.ownerProfitPercentage,
                        onValueChange = { onProfitSharingChange(it, flow.partnerProfitPercentage) },
                        label = { Text(if (isMarathi) "मालक नफा %" else "Owner Profit %") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("input_owner_profit_percent")
                    )
                    OutlinedTextField(
                        value = flow.partnerProfitPercentage,
                        onValueChange = { onProfitSharingChange(flow.ownerProfitPercentage, it) },
                        label = { Text(if (isMarathi) "बटाईदार नफा %" else "Partner Profit %") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("input_partner_profit_percent")
                    )
                }

                // Quick presets
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(text = if (isMarathi) "जलद पर्याय:" else "Presets:", style = MaterialTheme.typography.labelSmall)
                    listOf("50" to "50", "60" to "40", "70" to "30", "40" to "60").forEach { (o, p) ->
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                            modifier = Modifier.clickable { onProfitSharingChange(o, p) }
                        ) {
                            Text(
                                text = "$o:$p",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        NumberedFormSection(
            number = 2,
            title = if (isMarathi) "खर्च जबाबदारी" else "Expense responsibilities",
            description = if (isMarathi) "१२ प्रकारच्या खर्चासाठी जबाबदार व्यक्ती किंवा वाटणी निवडा" else "Choose who pays each of the 12 expense categories"
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                ExpenseWorkCategory.values().forEach { category ->
                    val rule = flow.expenseRules[category] ?: ExpenseResponsibilityRule(category = category.code)
                    CategoryExpenseRuleCard(
                        category = category,
                        rule = rule,
                        isMarathi = isMarathi,
                        onChange = { resp, o, p, notes ->
                            onExpenseRuleChange(category, resp, o, p, notes)
                        }
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        NumberedFormSection(number = 3, title = if (isMarathi) "मजुरी जबाबदारी" else "Labour responsibility") {
            CategoryLabourRuleCard(
                labourRule = flow.labourRule,
                isMarathi = isMarathi,
                onChange = onLabourRuleChange
            )
        }
    }
}

@Composable
fun CategoryExpenseRuleCard(
    category: ExpenseWorkCategory,
    rule: ExpenseResponsibilityRule,
    isMarathi: Boolean,
    onChange: (ResponsibilityType, Double, Double, String) -> Unit
) {
    Card(
        shape = RoundedCornerShape(10.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Text(
                text = if (isMarathi) category.labelMr else category.labelEn,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(6.dp))

            // Responsibility Type Chips
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                listOf(
                    ResponsibilityType.UNCONFIGURED to if (isMarathi) "अनिश्चित" else "Unset",
                    ResponsibilityType.OWNER_FULL to if (isMarathi) "१००% मालक" else "Owner 100%",
                    ResponsibilityType.PARTNER_FULL to if (isMarathi) "१००% बटाई" else "Partner 100%",
                    ResponsibilityType.SHARED_PERCENTAGE to if (isMarathi) "वाटणी %" else "Shared %"
                ).forEach { (type, label) ->
                    val isSelected = rule.respTypeEnum == type
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier
                            .weight(1f)
                            .clickable {
                                when (type) {
                                    ResponsibilityType.UNCONFIGURED -> onChange(type, 0.0, 0.0, rule.notes)
                                    ResponsibilityType.OWNER_FULL -> onChange(type, 100.0, 0.0, rule.notes)
                                    ResponsibilityType.PARTNER_FULL -> onChange(type, 0.0, 100.0, rule.notes)
                                    ResponsibilityType.SHARED_PERCENTAGE -> onChange(type, 50.0, 50.0, rule.notes)
                                }
                            }
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall,
                            textAlign = TextAlign.Center,
                            color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                            modifier = Modifier.padding(vertical = 6.dp)
                        )
                    }
                }
            }

            // If shared percentage, show number inputs
            if (rule.respTypeEnum == ResponsibilityType.SHARED_PERCENTAGE) {
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = if (rule.ownerPercentage > 0) rule.ownerPercentage.toInt().toString() else "",
                        onValueChange = {
                            val v = it.toDoubleOrNull() ?: 0.0
                            val partnerV = (100.0 - v).coerceAtLeast(0.0)
                            onChange(rule.respTypeEnum, v, partnerV, rule.notes)
                        },
                        label = { Text(if (isMarathi) "मालक %" else "Owner %", style = MaterialTheme.typography.labelSmall) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = if (rule.partnerPercentage > 0) rule.partnerPercentage.toInt().toString() else "",
                        onValueChange = {
                            val v = it.toDoubleOrNull() ?: 0.0
                            val ownerV = (100.0 - v).coerceAtLeast(0.0)
                            onChange(rule.respTypeEnum, ownerV, v, rule.notes)
                        },
                        label = { Text(if (isMarathi) "बटाईदार %" else "Partner %", style = MaterialTheme.typography.labelSmall) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
fun CategoryLabourRuleCard(
    labourRule: com.example.data.model.batai.LabourResponsibilityRule,
    isMarathi: Boolean,
    onChange: (ResponsibilityType, Double, Double, String) -> Unit
) {
    Card(
        shape = RoundedCornerShape(10.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                listOf(
                    ResponsibilityType.UNCONFIGURED to if (isMarathi) "अनिश्चित" else "Unset",
                    ResponsibilityType.OWNER_FULL to if (isMarathi) "१००% मालक" else "Owner 100%",
                    ResponsibilityType.PARTNER_FULL to if (isMarathi) "१००% बटाई" else "Partner 100%",
                    ResponsibilityType.SHARED_PERCENTAGE to if (isMarathi) "वाटणी %" else "Shared %"
                ).forEach { (type, label) ->
                    val isSelected = labourRule.respTypeEnum == type
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier
                            .weight(1f)
                            .clickable {
                                when (type) {
                                    ResponsibilityType.UNCONFIGURED -> onChange(type, 0.0, 0.0, labourRule.notes)
                                    ResponsibilityType.OWNER_FULL -> onChange(type, 100.0, 0.0, labourRule.notes)
                                    ResponsibilityType.PARTNER_FULL -> onChange(type, 0.0, 100.0, labourRule.notes)
                                    ResponsibilityType.SHARED_PERCENTAGE -> onChange(type, 50.0, 50.0, labourRule.notes)
                                }
                            }
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall,
                            textAlign = TextAlign.Center,
                            color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                            modifier = Modifier.padding(vertical = 6.dp)
                        )
                    }
                }
            }

            if (labourRule.respTypeEnum == ResponsibilityType.SHARED_PERCENTAGE) {
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = if (labourRule.ownerPercentage > 0) labourRule.ownerPercentage.toInt().toString() else "",
                        onValueChange = {
                            val v = it.toDoubleOrNull() ?: 0.0
                            val partnerV = (100.0 - v).coerceAtLeast(0.0)
                            onChange(labourRule.respTypeEnum, v, partnerV, labourRule.notes)
                        },
                        label = { Text(if (isMarathi) "मालक %" else "Owner %", style = MaterialTheme.typography.labelSmall) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = if (labourRule.partnerPercentage > 0) labourRule.partnerPercentage.toInt().toString() else "",
                        onValueChange = {
                            val v = it.toDoubleOrNull() ?: 0.0
                            val ownerV = (100.0 - v).coerceAtLeast(0.0)
                            onChange(labourRule.respTypeEnum, ownerV, v, labourRule.notes)
                        },
                        label = { Text(if (isMarathi) "बटाईदार %" else "Partner %", style = MaterialTheme.typography.labelSmall) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

// Wizard Step 5: Review & Activate
@Composable
fun Step5ReviewAndActivate(
    state: BataiUiState,
    flow: CreateAgreementFlowState,
    isMarathi: Boolean,
    onNotesChange: (String) -> Unit
) {
    val farm = state.farms.firstOrNull { it.id == flow.selectedFarmId }
    val partner = state.partners.firstOrNull { it.id == flow.selectedPartnerId }
    val plots = state.farmPlotsMap[flow.selectedFarmId] ?: emptyList()

    Column(modifier = Modifier
        .fillMaxSize()
        .verticalScroll(rememberScrollState())) {
        Text(
            text = if (isMarathi) "पायरी ५: कराराची अंतिम पडताळणी" else "Step 5: Review & Confirmation",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = if (isMarathi) "सर्व अटी तपासा आणि करार सक्रिय करण्यासाठी पुष्टी करा." else "Verify all terms before activating this Batai agreement.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(modifier = Modifier.height(14.dp))

        Card(
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                ReviewItemRow(
                    label = if (isMarathi) "शेत (Farm):" else "Farm:",
                    value = farm?.farmName ?: flow.selectedFarmId
                )
                ReviewItemRow(
                    label = if (isMarathi) "बटाईदार भागीदार:" else "Bataidar Partner:",
                    value = partner?.name ?: flow.selectedPartnerId
                )
                ReviewItemRow(
                    label = if (isMarathi) "व्याप्ती (Scope):" else "Scope:",
                    value = if (flow.scope == AssignmentScope.ENTIRE_FARM) {
                        if (isMarathi) "संपूर्ण शेत (${farm?.totalArea} ${farm?.unitEnum?.labelMr ?: "एकर"})"
                        else "Entire Farm (${farm?.totalArea} ${farm?.unitEnum?.labelEn ?: "Acres"})"
                    } else {
                        val names = plots.filter { flow.selectedPlotIds.contains(it.id) }.map { it.name }
                        if (isMarathi) "निवडक गट: ${names.joinToString(", ")}" else "Selected Plots: ${names.joinToString(", ")}"
                    }
                )
                ReviewItemRow(
                    label = if (isMarathi) "नफा वाटणी:" else "Profit Split:",
                    value = "${flow.ownerProfitPercentage}% ${if (isMarathi) "मालक" else "Owner"} / ${flow.partnerProfitPercentage}% ${if (isMarathi) "बटाईदार" else "Partner"}"
                )

                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

                Text(
                    text = if (isMarathi) "निश्चित केलेले खर्च नियम:" else "Configured Expense Rules:",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(4.dp))

                val configuredRules = flow.expenseRules.filter { it.value.respTypeEnum != ResponsibilityType.UNCONFIGURED }
                if (configuredRules.isEmpty()) {
                    Text(
                        text = if (isMarathi) "कोणतेही खर्च नियम निश्चित केलेले नाहीत (सर्व अनिश्चित)" else "No expense rules configured (all left unconfigured).",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.outline
                    )
                } else {
                    configuredRules.forEach { (cat, rule) ->
                        val respText = when (rule.respTypeEnum) {
                            ResponsibilityType.OWNER_FULL -> if (isMarathi) "१००% मालक" else "100% Owner"
                            ResponsibilityType.PARTNER_FULL -> if (isMarathi) "१००% बटाई" else "100% Partner"
                            ResponsibilityType.SHARED_PERCENTAGE -> "${rule.ownerPercentage.toInt()}% : ${rule.partnerPercentage.toInt()}%"
                            ResponsibilityType.UNCONFIGURED -> if (isMarathi) "अनिश्चित" else "Unconfigured"
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 2.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = if (isMarathi) cat.labelMr else cat.labelEn,
                                style = MaterialTheme.typography.bodySmall
                            )
                            Text(
                                text = respText,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        OutlinedTextField(
            value = flow.notes,
            onValueChange = onNotesChange,
            label = { Text(if (isMarathi) "कराराच्या इतर अटी व नोंदी (पर्यायी)" else "Additional Agreement Notes (Optional)") },
            modifier = Modifier.fillMaxWidth(),
            minLines = 2
        )
    }
}

@Composable
fun ReviewItemRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(text = value, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
    }
}

// =================================================================
// 4. DIALOGS & COMPONENTS
// =================================================================

@Composable
fun PartnerFormDialog(
    dialogState: PartnerDialogState,
    isMarathi: Boolean,
    onNameChange: (String) -> Unit,
    onPhoneChange: (String) -> Unit,
    onVillageChange: (String) -> Unit,
    onNotesChange: (String) -> Unit,
    onDismiss: () -> Unit,
    onSave: () -> Unit
) {
    val nameValid = dialogState.name.isNotBlank()
    val phoneValid = dialogState.phone.isBlank() || Partner.isValidPhoneNumber(dialogState.phone.trim())
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (dialogState.partnerId == null) {
                    if (isMarathi) "नवीन बटाईदार नोंदणी" else "Register Bataidar Partner"
                } else {
                    if (isMarathi) "बटाईदार माहिती संपादन" else "Edit Partner Details"
                },
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            NumberedFormSection(
                number = 1,
                title = if (isMarathi) "बटाईदार माहिती" else "Partner details",
                description = if (isMarathi) "नाव आणि संपर्क माहिती भरा" else "Enter the partner name and contact details"
            ) {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                dialogState.error?.let { err ->
                    Text(text = err, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                    Spacer(modifier = Modifier.height(8.dp))
                }

                OutlinedTextField(
                    value = dialogState.name,
                    onValueChange = onNameChange,
                    label = { Text(if (isMarathi) "बटाईदाराचे संपूर्ण नाव *" else "Partner Full Name *") },
                    isError = dialogState.error != null && !nameValid,
                    supportingText = if (dialogState.error != null && !nameValid) {
                        { Text(if (isMarathi) "नाव आवश्यक आहे" else "Name is required") }
                    } else null,
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("input_partner_name")
                )

                Spacer(modifier = Modifier.height(10.dp))

                OutlinedTextField(
                    value = dialogState.phone,
                    onValueChange = onPhoneChange,
                    label = { Text(if (isMarathi) "मोबाईल नंबर (१० अंकी)" else "Mobile Number (10 digits)") },
                    isError = dialogState.error != null && !phoneValid,
                    supportingText = if (dialogState.error != null && !phoneValid) {
                        { Text(if (isMarathi) "१० अंकी वैध मोबाईल क्रमांक द्या" else "Enter a valid 10-digit mobile number") }
                    } else null,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("input_partner_phone")
                )

                Spacer(modifier = Modifier.height(10.dp))

                OutlinedTextField(
                    value = dialogState.village,
                    onValueChange = onVillageChange,
                    label = { Text(if (isMarathi) "गाव / तालुका" else "Village / Taluka") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(10.dp))

                OutlinedTextField(
                    value = dialogState.notes,
                    onValueChange = onNotesChange,
                    label = { Text(if (isMarathi) "नोंदी" else "Notes") },
                    modifier = Modifier.fillMaxWidth(),
                    maxLines = 3
                )
            }
            }
        },
        confirmButton = {
            Button(
                onClick = onSave,
                enabled = !dialogState.isSaving && nameValid && phoneValid,
                modifier = Modifier.testTag("btn_save_partner")
            ) {
                Text(
                    if (dialogState.isSaving) (if (isMarathi) "जतन करत आहे..." else "Saving...")
                    else (if (isMarathi) "जतन करा" else "Save")
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(if (isMarathi) "रद्द करा" else "Cancel")
            }
        }
    )
}

@Composable
fun ConfirmActionDialog(
    action: ConfirmAction,
    isMarathi: Boolean,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    val title = when (action) {
        is ConfirmAction.EndAgreement -> if (isMarathi) "करार समाप्त करायचा का?" else "End Batai Agreement?"
        is ConfirmAction.CancelAgreement -> if (isMarathi) "करार रद्द करायचा का?" else "Cancel Batai Agreement?"
        is ConfirmAction.ArchivePartner -> if (isMarathi) "बटाईदार हटवायचा का?" else "Archive Partner?"
    }

    val message = when (action) {
        is ConfirmAction.EndAgreement -> if (isMarathi)
            "हा करार 'समाप्त' म्हणून चिन्हांकित केला जाईल. सर्व ऐतिहासिक नोंदी जतन राहतील."
        else
            "This agreement will be marked as Ended. All historical agreements and financial records will be preserved."
        is ConfirmAction.CancelAgreement -> if (isMarathi)
            "हा करार रद्द केला जाईल. ऐतिहासिक नोंदी कायम राहतील."
        else
            "This agreement will be marked as Cancelled. Record history will be preserved."
        is ConfirmAction.ArchivePartner -> if (isMarathi)
            "या बटाईदाराची नोंद अभिलेखात जमा केली जाईल."
        else
            "This partner will be archived safely."
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = title, fontWeight = FontWeight.Bold) },
        text = { Text(text = message, style = MaterialTheme.typography.bodyMedium) },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (action is ConfirmAction.CancelAgreement) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                )
            ) {
                Text(if (isMarathi) "होय, पुष्टी करा" else "Yes, Confirm")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(if (isMarathi) "नाही" else "Cancel")
            }
        }
    )
}

@Composable
fun AgreementDetailDialog(
    agreement: BataiAgreement,
    farm: Farm?,
    plots: List<Plot>,
    isMarathi: Boolean,
    onDismiss: () -> Unit,
    onEndClick: () -> Unit,
    onCancelClick: () -> Unit
) {
    val dateFormat = SimpleDateFormat("dd MMM yyyy", Locale.getDefault())

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "${if (isMarathi) "करार तपशील:" else "Agreement:"} ${farm?.farmName ?: agreement.farmId}",
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                ReviewItemRow(
                    label = if (isMarathi) "बटाईदार:" else "Partner:",
                    value = agreement.partnerName
                )
                ReviewItemRow(
                    label = if (isMarathi) "स्थिती:" else "Status:",
                    value = if (isMarathi) agreement.statusEnum.labelMr else agreement.statusEnum.labelEn
                )
                ReviewItemRow(
                    label = if (isMarathi) "सुरू तारीख:" else "Start Date:",
                    value = dateFormat.format(Date(agreement.effectiveStartDateMillis))
                )
                if (agreement.effectiveEndDateMillis != null) {
                    ReviewItemRow(
                        label = if (isMarathi) "समाप्ती तारीख:" else "End Date:",
                        value = dateFormat.format(Date(agreement.effectiveEndDateMillis))
                    )
                }
                ReviewItemRow(
                    label = if (isMarathi) "नफा वाटणी:" else "Profit Split:",
                    value = "${agreement.ownerProfitPercentage.toInt()}% ${if (isMarathi) "मालक" else "Owner"} / ${agreement.partnerProfitPercentage.toInt()}% ${if (isMarathi) "बटाईदार" else "Partner"}"
                )

                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

                Text(
                    text = if (isMarathi) "खर्च जबाबदारी नियम:" else "Expense Responsibility Rules:",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(4.dp))

                agreement.expenseRules.forEach { rule ->
                    val respLabel = when (rule.respTypeEnum) {
                        ResponsibilityType.OWNER_FULL -> if (isMarathi) "१००% मालक" else "100% Owner"
                        ResponsibilityType.PARTNER_FULL -> if (isMarathi) "१००% बटाईदार" else "100% Partner"
                        ResponsibilityType.SHARED_PERCENTAGE -> "${rule.ownerPercentage.toInt()}% : ${rule.partnerPercentage.toInt()}%"
                        ResponsibilityType.UNCONFIGURED -> if (isMarathi) "अनिश्चित" else "Unconfigured"
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 2.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = if (isMarathi) rule.categoryEnum.labelMr else rule.categoryEnum.labelEn,
                            style = MaterialTheme.typography.bodySmall
                        )
                        Text(
                            text = respLabel,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                if (agreement.notes.isNotBlank()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "${if (isMarathi) "नोंदी:" else "Notes:"} ${agreement.notes}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(if (isMarathi) "बंद करा" else "Close")
            }
        }
    )
}

@Composable
fun BataiFeedbackBanner(message: String, isError: Boolean, onDismiss: () -> Unit) {
    Surface(
        color = if (isError) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.primaryContainer,
        shape = RoundedCornerShape(10.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .testTag(if (isError) "batai_error_banner" else "batai_success_banner")
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = if (isError) Icons.Default.Warning else Icons.Default.CheckCircle,
                contentDescription = null,
                tint = if (isError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = message,
                color = if (isError) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onPrimaryContainer,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = onDismiss, modifier = Modifier.size(24.dp)) {
                Icon(imageVector = Icons.Default.Close, contentDescription = "Dismiss", modifier = Modifier.size(16.dp))
            }
        }
    }
}
