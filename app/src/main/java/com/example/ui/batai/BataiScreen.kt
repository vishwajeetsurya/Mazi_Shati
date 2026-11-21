package com.example.ui.batai

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Agriculture
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Handshake
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.rememberDatePickerState
import com.example.data.model.batai.AgreementStatus
import com.example.data.model.batai.AssignmentScope
import com.example.data.model.batai.BataiAdvance
import com.example.data.model.batai.BataiAgreement
import com.example.data.model.batai.CustomWorkRule
import com.example.data.model.batai.ExpenseResponsibilityRule
import com.example.data.model.batai.ExpenseWorkCategory
import com.example.data.model.batai.Partner
import com.example.data.model.batai.ResponsibilityType
import com.example.data.model.batai.StandardWorkRuleCategory
import com.example.data.model.batai.WorkExpensePayer
import com.example.data.model.farm.Farm
import com.example.data.model.farm.Plot
import com.example.ui.components.BadgeStatus
import com.example.ui.components.ConfirmationDialog
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.FilterChips
import com.example.ui.components.KrushiFeatureTopBar
import com.example.ui.components.KrushiFloatingActionButton
import com.example.ui.components.KrushiSearchBar
import com.example.ui.components.NumberedFormSection
import com.example.ui.components.ProfileAvatar
import com.example.ui.components.StandardTonalCard
import com.example.ui.components.StatusBadge
import com.example.ui.i18n.AppLanguage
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
                title = if (isMarathi) "बटाईदार व करार" else "Batai Partners & Agreements",
                onBack = {
                    if (state.currentTab == BataiTab.CREATE_AGREEMENT) viewModel.selectTab(BataiTab.AGREEMENTS)
                    else onBackClick()
                },
                backModifier = Modifier.testTag("batai_back_button"),
                actions = {
                    if (state.currentTab != BataiTab.CREATE_AGREEMENT) {
                        Button(
                            onClick = { viewModel.startCreateAgreementFlow() },
                            shape = RoundedCornerShape(12.dp),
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
            when (state.currentTab) {
                BataiTab.PARTNERS -> {
                    KrushiFloatingActionButton(
                        onClick = { viewModel.openCreatePartnerDialog() },
                        contentDescription = "Add Partner",
                        text = if (isMarathi) "नवीन बटाईदार" else "Add Partner",
                        modifier = Modifier.testTag("fab_add_partner")
                    )
                }
                BataiTab.ADVANCES -> {
                    KrushiFloatingActionButton(
                        onClick = { viewModel.openAddAdvanceDialog() },
                        contentDescription = "Record Cash Advance",
                        text = if (isMarathi) "रोख आगाऊ नोंद" else "Give Advance",
                        modifier = Modifier.testTag("fab_add_advance")
                    )
                }
                else -> {}
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            if (state.currentTab != BataiTab.CREATE_AGREEMENT) {
                val tabIndex = when (state.currentTab) {
                    BataiTab.AGREEMENTS -> 0
                    BataiTab.PARTNERS -> 1
                    BataiTab.ADVANCES -> 2
                    BataiTab.CREATE_AGREEMENT -> 0
                }
                SecondaryTabRow(
                    selectedTabIndex = tabIndex,
                    containerColor = MaterialTheme.colorScheme.surface
                ) {
                    Tab(
                        selected = state.currentTab == BataiTab.AGREEMENTS,
                        onClick = { viewModel.selectTab(BataiTab.AGREEMENTS) },
                        text = {
                            Text(
                                text = if (isMarathi) "करार (${state.agreements.size})" else "Agreements (${state.agreements.size})",
                                fontWeight = if (state.currentTab == BataiTab.AGREEMENTS) FontWeight.Bold else FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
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
                                fontWeight = if (state.currentTab == BataiTab.PARTNERS) FontWeight.Bold else FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        modifier = Modifier.testTag("tab_partners")
                    )
                    Tab(
                        selected = state.currentTab == BataiTab.ADVANCES,
                        onClick = { viewModel.selectTab(BataiTab.ADVANCES) },
                        text = {
                            Text(
                                text = if (isMarathi) "आगाऊ (${state.advances.size})" else "Advances (${state.advances.size})",
                                fontWeight = if (state.currentTab == BataiTab.ADVANCES) FontWeight.Bold else FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        modifier = Modifier.testTag("tab_advances")
                    )
                }
            }

            state.errorMessage?.let { error ->
                BataiFeedbackBanner(message = error, isError = true, onDismiss = { viewModel.clearFeedback() })
            }
            state.successMessage?.let { success ->
                BataiFeedbackBanner(message = success, isError = false, onDismiss = { viewModel.clearFeedback() })
            }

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
                    BataiTab.ADVANCES -> {
                        BataiAdvancesListView(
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
                        color = Color.Black.copy(alpha = 0.35f),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            StandardTonalCard(modifier = Modifier.widthIn(max = 280.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                                ) {
                                    CircularProgressIndicator(modifier = Modifier.size(26.dp))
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

    if (state.advanceDialog.isOpen) {
        AdvanceFormDialog(
            dialogState = state.advanceDialog,
            agreements = state.agreements,
            partners = state.partners,
            farms = state.farms,
            isMarathi = isMarathi,
            onAgreementChange = { viewModel.onAdvanceAgreementChange(it) },
            onPartnerChange = { viewModel.onAdvancePartnerChange(it) },
            onAmountChange = { viewModel.onAdvanceAmountChange(it) },
            onDateChange = { viewModel.onAdvanceDateChange(it) },
            onNoteChange = { viewModel.onAdvanceNoteChange(it) },
            onDismiss = { viewModel.closeAdvanceDialog() },
            onSave = { viewModel.saveAdvance() }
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
            onEditClick = {
                viewModel.selectAgreement(null)
                viewModel.startEditAgreementFlow(agreement)
            },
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

// ============================================================================
// 1. AGREEMENTS LIST VIEW
// ============================================================================

@Composable
fun AgreementsListView(
    state: BataiUiState,
    viewModel: BataiViewModel,
    onNewAgreementClick: () -> Unit
) {
    val isMarathi = state.language == AppLanguage.MARATHI
    var filterStatus by remember { mutableStateOf<AgreementStatus?>(null) }
    var searchQuery by remember { mutableStateOf("") }
    var agreementToEdit by remember { mutableStateOf<BataiAgreement?>(null) }

    if (state.agreements.isEmpty()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            EmptyStateCard(
                title = if (isMarathi) "अद्याप बटाई करार नाहीत" else "No Batai Agreements Yet",
                message = if (isMarathi) {
                    "शेतीसाठी बटाईदार भागीदार नियुक्त करा आणि नफा व खर्च वाटणीचे स्पष्ट नियम निश्चित करा."
                } else {
                    "Assign a trusted Bataidar partner for your farm or selected plots with explicit profit-sharing and expense rules."
                },
                icon = Icons.Default.Handshake,
                actionLabel = if (isMarathi) "पहिला बटाई करार तयार करा" else "Create First Batai Agreement",
                actionTestTag = "btn_empty_new_agreement",
                onAction = onNewAgreementClick,
                modifier = Modifier.widthIn(max = 520.dp)
            )
        }
    } else {
        val filteredAgreements = remember(state.agreements, filterStatus, searchQuery, state.farms) {
            state.agreements.filter { agreement ->
                val matchesStatus = filterStatus == null || agreement.statusEnum == filterStatus
                val farmName = state.farms.firstOrNull { it.id == agreement.farmId }?.farmName.orEmpty()
                val matchesSearch = searchQuery.isBlank() ||
                    agreement.partnerName.contains(searchQuery, ignoreCase = true) ||
                    farmName.contains(searchQuery, ignoreCase = true)
                matchesStatus && matchesSearch
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 88.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            item {
                Column(
                    modifier = Modifier.widthIn(max = 600.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    KrushiSearchBar(
                        query = searchQuery,
                        onQueryChange = { searchQuery = it },
                        placeholder = if (isMarathi) "बटाईदार किंवा शेत शोधा..." else "Search partner or farm name..."
                    )
                    FilterChips(
                        items = listOf(null, AgreementStatus.ACTIVE, AgreementStatus.ENDED, AgreementStatus.CANCELLED),
                        selectedItem = filterStatus,
                        itemLabel = { status ->
                            when (status) {
                                null -> if (isMarathi) "सर्व करार" else "All"
                                AgreementStatus.ACTIVE -> if (isMarathi) "सक्रिय" else "Active"
                                AgreementStatus.ENDED -> if (isMarathi) "समाप्त" else "Ended"
                                AgreementStatus.CANCELLED -> if (isMarathi) "रद्द" else "Cancelled"
                                else -> status.name
                            }
                        },
                        onItemSelected = { filterStatus = it }
                    )
                }
            }

            items(filteredAgreements, key = { it.id }) { agreement ->
                val farm = state.farms.firstOrNull { it.id == agreement.farmId }
                val plots = state.farmPlotsMap[agreement.farmId] ?: emptyList()
                AgreementCard(
                    agreement = agreement,
                    farm = farm,
                    plots = plots,
                    isMarathi = isMarathi,
                    onClick = { viewModel.selectAgreement(agreement) },
                    onEditClick = { viewModel.startEditAgreementFlow(agreement) },
                    onDeleteClick = { viewModel.deleteAgreement(agreement) },
                    onEndClick = { viewModel.promptEndAgreement(agreement) },
                    onCancelClick = { viewModel.promptCancelAgreement(agreement) }
                )
            }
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
    val badgeStatus = when (agreement.statusEnum) {
        AgreementStatus.ACTIVE -> BadgeStatus.SUCCESS
        AgreementStatus.DRAFT -> BadgeStatus.WARNING
        AgreementStatus.ENDED -> BadgeStatus.NEUTRAL
        AgreementStatus.CANCELLED -> BadgeStatus.ERROR
    }

    StandardTonalCard(
        modifier = Modifier
            .widthIn(max = 600.dp)
            .testTag("agreement_card_${agreement.id}"),
        onClick = onClick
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
                    ProfileAvatar(name = agreement.partnerName, size = 44.dp)
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = farm?.farmName ?: (if (isMarathi) "शेत ID: ${agreement.farmId}" else "Farm ID: ${agreement.farmId}"),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${if (isMarathi) "बटाईदार:" else "Partner:"} ${agreement.partnerName}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                StatusBadge(
                    text = if (isMarathi) agreement.statusEnum.labelMr else agreement.statusEnum.labelEn,
                    status = badgeStatus
                )
            }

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

            // Visual Profit Split Bar
            val ownerFloat = (agreement.ownerProfitPercentage.toFloat() / 100f).coerceIn(0.05f, 0.95f)
            val partnerFloat = (1f - ownerFloat).coerceIn(0.05f, 0.95f)

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${agreement.ownerProfitPercentage.toInt()}% ${if (isMarathi) "मालक" else "Owner"} / ${agreement.partnerProfitPercentage.toInt()}% ${if (isMarathi) "बटाईदार" else "Partner"}",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    val totalWorkRules = StandardWorkRuleCategory.values().size + agreement.customWorkRules.size
                    Text(
                        text = if (isMarathi) "$totalWorkRules कामाचे नियम" else "$totalWorkRules work rules set",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(CircleShape)
                ) {
                    Box(
                        modifier = Modifier
                            .weight(ownerFloat)
                            .fillMaxHeight()
                            .background(MaterialTheme.colorScheme.primary)
                    )
                    Box(
                        modifier = Modifier
                            .weight(partnerFloat)
                            .fillMaxHeight()
                            .background(Color(0xFFFBBF24))
                    )
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onEditClick, modifier = Modifier.size(34.dp)) {
                    Icon(Icons.Default.Edit, contentDescription = "Edit Agreement", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                }
                IconButton(onClick = onDeleteClick, modifier = Modifier.size(34.dp)) {
                    Icon(Icons.Default.Delete, contentDescription = "Delete Agreement", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                }
                if (agreement.statusEnum == AgreementStatus.ACTIVE) {
                    Spacer(modifier = Modifier.width(6.dp))
                    OutlinedButton(
                        onClick = onEndClick,
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                        modifier = Modifier.height(34.dp)
                    ) {
                        Text(if (isMarathi) "करार समाप्त करा" else "End Agreement", style = MaterialTheme.typography.labelSmall)
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    OutlinedButton(
                        onClick = onCancelClick,
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                        shape = RoundedCornerShape(10.dp),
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

// ============================================================================
// 2. PARTNERS LIST VIEW (Section 4.4: Search bar + Partner Cards with Avatar, Phone, Assigned Farms, Status Badge)
// ============================================================================

@Composable
fun PartnersListView(
    state: BataiUiState,
    viewModel: BataiViewModel
) {
    val isMarathi = state.language == AppLanguage.MARATHI
    var searchQuery by remember { mutableStateOf("") }

    if (state.partners.isEmpty()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            EmptyStateCard(
                title = if (isMarathi) "अद्याप बटाईदार नोंदवलेले नाहीत" else "No Partners Registered",
                message = if (isMarathi) "तुमच्या शेतीतील बटाईदारांचे नाव व संपर्क जतन करा." else "Save contact details of your farming partners / Bataidars.",
                icon = Icons.Default.Person,
                actionLabel = if (isMarathi) "नवीन बटाईदार जोडा" else "Add New Partner",
                actionTestTag = "btn_empty_add_partner",
                onAction = { viewModel.openCreatePartnerDialog() },
                modifier = Modifier.widthIn(max = 520.dp)
            )
        }
    } else {
        val filteredPartners = remember(state.partners, searchQuery) {
            state.partners.filter { partner ->
                searchQuery.isBlank() ||
                    partner.name.contains(searchQuery, ignoreCase = true) ||
                    partner.phoneNumber.contains(searchQuery, ignoreCase = true) ||
                    partner.village.contains(searchQuery, ignoreCase = true)
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 88.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            item {
                KrushiSearchBar(
                    query = searchQuery,
                    onQueryChange = { searchQuery = it },
                    placeholder = if (isMarathi) "बटाईदाराचे नाव, मोबाईल किंवा गाव शोधा..." else "Search partner by name, phone, or village...",
                    modifier = Modifier.widthIn(max = 600.dp)
                )
            }

            items(filteredPartners, key = { it.id }) { partner ->
                val activeAgreements = state.agreements.filter { it.partnerId == partner.id && it.statusEnum == AgreementStatus.ACTIVE }
                val assignedFarmsNames = activeAgreements.mapNotNull { agr ->
                    state.farms.firstOrNull { it.id == agr.farmId }?.farmName
                }.distinct()

                PartnerCard(
                    partner = partner,
                    activeAgreementsCount = activeAgreements.size,
                    assignedFarmsText = assignedFarmsNames.joinToString(", "),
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
    assignedFarmsText: String,
    isMarathi: Boolean,
    onEditClick: () -> Unit,
    onArchiveClick: () -> Unit
) {
    StandardTonalCard(
        modifier = Modifier
            .widthIn(max = 600.dp)
            .testTag("partner_card_${partner.id}")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            ProfileAvatar(
                name = partner.name,
                size = 48.dp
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
                        text = partner.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    StatusBadge(
                        text = if (activeAgreementsCount > 0) {
                            if (isMarathi) "सक्रिय ($activeAgreementsCount)" else "Active ($activeAgreementsCount)"
                        } else {
                            if (isMarathi) "नोंदणीकृत" else "Partner"
                        },
                        status = if (activeAgreementsCount > 0) BadgeStatus.SUCCESS else BadgeStatus.NEUTRAL
                    )
                }

                if (partner.phoneNumber.isNotBlank()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Phone,
                            contentDescription = null,
                            modifier = Modifier.size(14.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = partner.phoneNumber,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                val metaLine = listOfNotNull(
                    partner.village.takeIf { it.isNotBlank() }?.let { "📍 $it" },
                    assignedFarmsText.takeIf { it.isNotBlank() }?.let { "🌾 $it" }
                ).joinToString(" • ")

                if (metaLine.isNotBlank()) {
                    Text(
                        text = metaLine,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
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

// ============================================================================
// 3. CREATE AGREEMENT WIZARD
// ============================================================================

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
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(modifier = Modifier.fillMaxWidth().widthIn(max = 600.dp)) {
            WizardProgressBar(
                currentStep = currentStep,
                isMarathi = isMarathi,
                onStepClick = { viewModel.setWizardStep(it) }
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        flow.validationError?.let { err ->
            Surface(
                color = MaterialTheme.colorScheme.errorContainer,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 600.dp)
                    .padding(bottom = 12.dp)
            ) {
                Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(imageVector = Icons.Default.Warning, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(text = err, color = MaterialTheme.colorScheme.onErrorContainer, style = MaterialTheme.typography.bodySmall)
                }
            }
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .widthIn(max = 600.dp)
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
                        onWorkDivisionRuleChange = { cat, payer -> viewModel.setWizardWorkDivisionRule(cat, payer) },
                        onAddCustomWorkRule = { viewModel.addCustomWorkRule() },
                        onUpdateCustomWorkRuleTitle = { id, title -> viewModel.updateCustomWorkRuleTitle(id, title) },
                        onUpdateCustomWorkRulePayer = { id, payer -> viewModel.updateCustomWorkRulePayer(id, payer) },
                        onRemoveCustomWorkRule = { id -> viewModel.removeCustomWorkRule(id) }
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

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 600.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (currentStep != CreateAgreementStep.SELECT_FARM) {
                OutlinedButton(
                    onClick = { viewModel.prevWizardStep() },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("wizard_prev_btn")
                ) {
                    Text(if (isMarathi) "मागे" else "Previous", fontWeight = FontWeight.SemiBold)
                }
            } else {
                OutlinedButton(
                    onClick = { viewModel.selectTab(BataiTab.AGREEMENTS) },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                ) {
                    Text(if (isMarathi) "रद्द करा" else "Cancel", fontWeight = FontWeight.SemiBold)
                }
            }

            if (currentStep == CreateAgreementStep.REVIEW) {
                Button(
                    onClick = { viewModel.submitAgreement() },
                    enabled = !flow.isSubmitting,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                    modifier = Modifier
                        .weight(1.4f)
                        .height(50.dp)
                        .testTag("wizard_activate_btn")
                ) {
                    Icon(imageVector = Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    val actionLabel = when {
                        flow.isSubmitting -> if (isMarathi) "जतन करत आहे..." else "Saving..."
                        flow.isEditMode -> if (isMarathi) "बदल जतन करा" else "Save Changes"
                        else -> if (isMarathi) "करार सक्रिय करा" else "Activate Agreement"
                    }
                    Text(
                        text = actionLabel,
                        fontWeight = FontWeight.Bold
                    )
                }
            } else {
                Button(
                    onClick = { viewModel.nextWizardStep() },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1.4f)
                        .height(50.dp)
                        .testTag("wizard_next_btn")
                ) {
                    Text(if (isMarathi) "पुढे" else "Next", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
fun WizardProgressBar(
    currentStep: CreateAgreementStep,
    isMarathi: Boolean,
    onStepClick: (CreateAgreementStep) -> Unit = {}
) {
    val steps = listOf(
        CreateAgreementStep.SELECT_FARM to if (isMarathi) "०१. शेत" else "01. Farm",
        CreateAgreementStep.SELECT_PARTNER to if (isMarathi) "०२. बटाईदार" else "02. Partner",
        CreateAgreementStep.ASSIGNMENT_SCOPE to if (isMarathi) "०३. व्याप्ती" else "03. Scope",
        CreateAgreementStep.RULES_CONFIGURATION to if (isMarathi) "०४. नियम" else "04. Rules",
        CreateAgreementStep.REVIEW to if (isMarathi) "०५. पडताळणी" else "05. Review"
    )

    StandardTonalCard(contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            steps.forEach { (step, label) ->
                val isCurrent = step == currentStep
                val isPassed = step.ordinal < currentStep.ordinal
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { onStepClick(step) }
                        .padding(horizontal = 4.dp, vertical = 2.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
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
                                    color = if (isCurrent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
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
}

@Composable
fun Step1SelectFarm(
    state: BataiUiState,
    flow: CreateAgreementFlowState,
    isMarathi: Boolean,
    onSelectFarm: (String) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        NumberedFormSection(
            number = 1,
            title = if (isMarathi) "करार लागू करायचे शेत निवडा" else "Select Farm for Batai Agreement",
            description = if (isMarathi) "कायद्यानुसार शेत मालक म्हणून तुम्हीच राहाल. बटाईदार हा शेती व्यवस्थापक असेल." else "Every farm remains legally owned by you. The Bataidar acts as farm partner."
        ) {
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
                            .clickable { onSelectFarm(farm.id) }
                            .testTag("farm_radio_${farm.id}"),
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f) else MaterialTheme.colorScheme.surface
                        ),
                        border = BorderStroke(if (isSelected) 1.5.dp else 1.dp, if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline)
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
}

@Composable
fun Step2SelectPartner(
    state: BataiUiState,
    flow: CreateAgreementFlowState,
    isMarathi: Boolean,
    onSelectPartner: (String) -> Unit,
    onAddNewPartner: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        NumberedFormSection(
            number = 2,
            title = if (isMarathi) "बटाईदार भागीदार निवडा" else "Select Bataidar Partner",
            description = if (isMarathi) "अस्तित्वातील बटाईदार निवडा किंवा नवीन नोंदवा." else "Select an existing partner or register a new one."
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                TextButton(onClick = onAddNewPartner, modifier = Modifier.testTag("btn_wizard_add_partner")) {
                    Icon(imageVector = Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(if (isMarathi) "नवीन बटाईदार" else "Add New")
                }
            }

            if (state.partners.isEmpty()) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = if (isMarathi) "अद्याप बटाईदार नोंदवलेले नाहीत" else "No partners registered yet",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Button(onClick = onAddNewPartner, shape = RoundedCornerShape(12.dp)) {
                        Text(if (isMarathi) "बटाईदार नोंदवा" else "Register Partner")
                    }
                }
            } else {
                state.partners.forEach { partner ->
                    val isSelected = partner.id == flow.selectedPartnerId
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelectPartner(partner.id) }
                            .testTag("partner_radio_${partner.id}"),
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f) else MaterialTheme.colorScheme.surface
                        ),
                        border = BorderStroke(if (isSelected) 1.5.dp else 1.dp, if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline)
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
}

@Composable
fun Step3AssignmentScope(
    state: BataiUiState,
    flow: CreateAgreementFlowState,
    isMarathi: Boolean,
    onSetScope: (AssignmentScope) -> Unit,
    onTogglePlot: (String) -> Unit
) {
    val farmPlots = state.farmPlotsMap[flow.selectedFarmId].orEmpty().filter { !it.isArchived }
    val hasPlots = farmPlots.isNotEmpty()

    LaunchedEffect(flow.selectedFarmId, hasPlots) {
        if (!hasPlots && flow.scope != AssignmentScope.ENTIRE_FARM) {
            onSetScope(AssignmentScope.ENTIRE_FARM)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        NumberedFormSection(
            number = 3,
            title = if (isMarathi) "बटाई कराराची व्याप्ती" else "Assignment Scope",
            description = if (hasPlots) {
                if (isMarathi) "बटाईदाराला संपूर्ण शेत द्यायचे आहे की काही निवडक प्लॉट?" else "Assign partner to the entire farm or selected plots."
            } else {
                if (isMarathi) "या शेतात स्वतंत्र प्लॉट नसल्याने संपूर्ण शेत बटाईदाराला नेमले जाईल." else "This farm has no separate plots, so the entire farm will be assigned."
            }
        ) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onSetScope(AssignmentScope.ENTIRE_FARM) }
                    .testTag("batai_scope_entire_farm"),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (flow.scope == AssignmentScope.ENTIRE_FARM || !hasPlots) {
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
                    } else {
                        MaterialTheme.colorScheme.surface
                    }
                ),
                border = BorderStroke(
                    if (flow.scope == AssignmentScope.ENTIRE_FARM || !hasPlots) 1.5.dp else 1.dp,
                    if (flow.scope == AssignmentScope.ENTIRE_FARM || !hasPlots) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                )
            ) {
                Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    RadioButton(
                        selected = flow.scope == AssignmentScope.ENTIRE_FARM || !hasPlots,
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
                            text = if (isMarathi) "शेतातील सर्व पिके व हंगामासाठी हा बटाईदार व्यवस्थापक असेल." else "Bataidar manages all crops and sessions across the entire farm.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            if (hasPlots) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onSetScope(AssignmentScope.SELECTED_PLOTS) }
                        .testTag("batai_scope_selected_plots"),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (flow.scope == AssignmentScope.SELECTED_PLOTS) {
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
                        } else {
                            MaterialTheme.colorScheme.surface
                        }
                    ),
                    border = BorderStroke(
                        if (flow.scope == AssignmentScope.SELECTED_PLOTS) 1.5.dp else 1.dp,
                        if (flow.scope == AssignmentScope.SELECTED_PLOTS) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                    )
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
                                text = if (isMarathi) "लागू असलेले प्लॉट निवडा:" else "Select applicable plots:",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(6.dp))

                            farmPlots.forEach { plot ->
                                val isChecked = flow.selectedPlotIds.contains(plot.id)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 4.dp)
                                        .clickable { onTogglePlot(plot.id) },
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Checkbox(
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
}

// ============================================================================
// Wizard Step 4: Work Responsibility Configuration (Section 4.4: Clear Selectable Pills in Structured Rows)
// ============================================================================

@Composable
fun Step4RulesConfiguration(
    flow: CreateAgreementFlowState,
    isMarathi: Boolean,
    onProfitSharingChange: (String, String) -> Unit,
    onWorkDivisionRuleChange: (StandardWorkRuleCategory, WorkExpensePayer) -> Unit,
    onAddCustomWorkRule: () -> Unit,
    onUpdateCustomWorkRuleTitle: (String, String) -> Unit,
    onUpdateCustomWorkRulePayer: (String, WorkExpensePayer) -> Unit,
    onRemoveCustomWorkRule: (String) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        NumberedFormSection(
            number = 1,
            title = if (isMarathi) "नफा वाटणी (Profit Sharing)" else "Profit Sharing Split",
            description = if (isMarathi) "शेतीतील नफा मालक आणि बटाईदार यांच्यात कसा वाटला जाईल" else "Configure net profit split between Owner and Partner"
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = flow.ownerProfitPercentage,
                    onValueChange = { onProfitSharingChange(it, flow.partnerProfitPercentage) },
                    label = { Text(if (isMarathi) "मालक नफा %" else "Owner Profit %") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("input_owner_profit_percent")
                )
                OutlinedTextField(
                    value = flow.partnerProfitPercentage,
                    onValueChange = { onProfitSharingChange(flow.ownerProfitPercentage, it) },
                    label = { Text(if (isMarathi) "बटाईदार नफा %" else "Partner Profit %") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("input_partner_profit_percent")
                )
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(text = if (isMarathi) "जलद पर्याय:" else "Presets:", style = MaterialTheme.typography.labelSmall)
                listOf("50" to "50", "60" to "40", "70" to "30", "40" to "60").forEach { (o, p) ->
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)),
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable { onProfitSharingChange(o, p) }
                    ) {
                        Text(
                            text = "$o:$p",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }

        NumberedFormSection(
            number = 2,
            title = if (isMarathi) "कामाची व खर्चाची जबाबदारी (WORK DIVISION RULES)" else "WORK DIVISION RULES",
            description = if (isMarathi) "या खर्चाची रक्कम कोण भरेल? (Who will pay for these expenses?)" else "Who will pay for these expenses?"
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                StandardWorkRuleCategory.values().forEachIndexed { index, category ->
                    val currentPayer = flow.workDivisionRules[category] ?: category.defaultPayer
                    StandardWorkRuleRow(
                        number = index + 1,
                        category = category,
                        selectedPayer = currentPayer,
                        isMarathi = isMarathi,
                        onSelectPayer = { payer -> onWorkDivisionRuleChange(category, payer) }
                    )
                }

                flow.customWorkRules.forEach { customRule ->
                    CustomWorkRuleRow(
                        rule = customRule,
                        isMarathi = isMarathi,
                        onTitleChange = { title -> onUpdateCustomWorkRuleTitle(customRule.id, title) },
                        onSelectPayer = { payer -> onUpdateCustomWorkRulePayer(customRule.id, payer) },
                        onDelete = { onRemoveCustomWorkRule(customRule.id) }
                    )
                }

                OutlinedButton(
                    onClick = onAddCustomWorkRule,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = MaterialTheme.colorScheme.primary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("btn_add_custom_work_rule")
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (isMarathi) "+ नवीन कामाचा नियम जोडा (ADD CUSTOM WORK RULE)" else "+ ADD CUSTOM WORK RULE",
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
fun StandardWorkRuleRow(
    number: Int,
    category: StandardWorkRuleCategory,
    selectedPayer: WorkExpensePayer,
    isMarathi: Boolean,
    onSelectPayer: (WorkExpensePayer) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("work_rule_${category.code}")
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = category.emoji,
                    style = MaterialTheme.typography.titleMedium
                )
                Text(
                    text = "$number. ${if (isMarathi) category.titleMr else category.titleEn}",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            WorkPayerSegmentedToggle(
                selectedPayer = selectedPayer,
                isMarathi = isMarathi,
                onSelectPayer = onSelectPayer
            )
        }
    }
}

@Composable
fun CustomWorkRuleRow(
    rule: CustomWorkRule,
    isMarathi: Boolean,
    onTitleChange: (String) -> Unit,
    onSelectPayer: (WorkExpensePayer) -> Unit,
    onDelete: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("custom_work_rule_${rule.id}")
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "📌",
                    style = MaterialTheme.typography.titleMedium
                )
                OutlinedTextField(
                    value = rule.title,
                    onValueChange = onTitleChange,
                    placeholder = {
                        Text(
                            if (isMarathi) "कामाचे नाव (उदा. ताडपत्री, पोती)" else "CUSTOM WORK (e.g. BAGGS FOR STORAGES, TADPATRI)",
                            style = MaterialTheme.typography.bodySmall
                        )
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = if (isMarathi) "हटवा" else "Delete Custom Rule",
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            WorkPayerSegmentedToggle(
                selectedPayer = rule.payerEnum,
                isMarathi = isMarathi,
                onSelectPayer = onSelectPayer
            )
        }
    }
}

@Composable
fun WorkPayerSegmentedToggle(
    selectedPayer: WorkExpensePayer,
    isMarathi: Boolean,
    onSelectPayer: (WorkExpensePayer) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        WorkExpensePayer.values().forEach { payer ->
            val isSelected = selectedPayer == payer
            val label = when (payer) {
                WorkExpensePayer.OWNER -> if (isMarathi) "OWNER (मालक)" else "OWNER"
                WorkExpensePayer.PARTNER -> if (isMarathi) "PARTNER (बटाईदार)" else "PARTNER"
                WorkExpensePayer.BOTH -> if (isMarathi) "BOTH (दोघे)" else "BOTH"
            }
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                border = BorderStroke(
                    width = 1.dp,
                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                ),
                modifier = Modifier
                    .weight(1f)
                    .height(38.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { onSelectPayer(payer) }
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    if (isSelected) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                    }
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                        color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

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

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        NumberedFormSection(
            number = 1,
            title = if (isMarathi) "कराराची अंतिम पडताळणी" else "Agreement Summary",
            description = if (isMarathi) "सर्व अटी तपासा आणि करार जतन करा" else "Verify all terms before saving this Batai agreement"
        ) {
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

            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

            Text(
                text = if (isMarathi) "कामाची व खर्चाची जबाबदारी (Work Division Rules):" else "Work Division Rules:",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold
            )

            StandardWorkRuleCategory.values().forEach { cat ->
                val payer = flow.workDivisionRules[cat] ?: cat.defaultPayer
                val respText = when (payer) {
                    WorkExpensePayer.OWNER -> if (isMarathi) "मालक (OWNER)" else "OWNER"
                    WorkExpensePayer.PARTNER -> if (isMarathi) "बटाईदार (PARTNER)" else "PARTNER"
                    WorkExpensePayer.BOTH -> if (isMarathi) "दोघे (BOTH)" else "BOTH"
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "${cat.emoji} ${if (isMarathi) cat.titleMr else cat.titleEn}",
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

            flow.customWorkRules.filter { it.title.isNotBlank() }.forEach { customRule ->
                val respText = when (customRule.payerEnum) {
                    WorkExpensePayer.OWNER -> if (isMarathi) "मालक (OWNER)" else "OWNER"
                    WorkExpensePayer.PARTNER -> if (isMarathi) "बटाईदार (PARTNER)" else "PARTNER"
                    WorkExpensePayer.BOTH -> if (isMarathi) "दोघे (BOTH)" else "BOTH"
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "📌 ${customRule.title.uppercase()}",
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

        NumberedFormSection(
            number = 2,
            title = if (isMarathi) "अतिरिक्त नोंदी" else "Additional Notes"
        ) {
            OutlinedTextField(
                value = flow.notes,
                onValueChange = onNotesChange,
                label = { Text(if (isMarathi) "कराराच्या इतर अटी व नोंदी (पर्यायी)" else "Additional Agreement Notes (Optional)") },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                minLines = 2
            )
        }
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

// ============================================================================
// 4. PARTNER FORM DIALOG (Section 4.4: 01 Personal Details, 02 Partnership Details, 03 Access Configuration)
// ============================================================================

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
    var canViewExpenses by remember { mutableStateOf(true) }
    var canAddExpenses by remember { mutableStateOf(true) }
    var canViewReports by remember { mutableStateOf(true) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .widthIn(max = 580.dp)
                .clip(RoundedCornerShape(24.dp)),
            color = MaterialTheme.colorScheme.background,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            Column(
                modifier = Modifier
                    .padding(18.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (dialogState.partnerId == null) {
                            if (isMarathi) "नवीन बटाईदार नोंदणी" else "Register Bataidar Partner"
                        } else {
                            if (isMarathi) "बटाईदार माहिती संपादन" else "Edit Partner Details"
                        },
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Close")
                    }
                }

                dialogState.error?.let { err ->
                    Text(text = err, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }

                // 01 — Personal Details
                NumberedFormSection(
                    number = 1,
                    title = if (isMarathi) "वैयक्तिक माहिती (Personal Details)" else "Personal Details",
                    description = if (isMarathi) "बटाईदाराचे नाव, मोबाईल आणि गाव" else "Partner full name, phone number & village"
                ) {
                    OutlinedTextField(
                        value = dialogState.name,
                        onValueChange = onNameChange,
                        label = { Text(if (isMarathi) "बटाईदाराचे संपूर्ण नाव *" else "Partner Full Name *") },
                        isError = dialogState.error != null && !nameValid,
                        supportingText = if (dialogState.error != null && !nameValid) {
                            { Text(if (isMarathi) "नाव आवश्यक आहे" else "Name is required") }
                        } else null,
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("input_partner_name")
                    )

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
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("input_partner_phone")
                    )

                    OutlinedTextField(
                        value = dialogState.village,
                        onValueChange = onVillageChange,
                        label = { Text(if (isMarathi) "गाव / तालुका" else "Village / Taluka") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                // 02 — Partnership Details
                NumberedFormSection(
                    number = 2,
                    title = if (isMarathi) "भागीदारी तपशील (Partnership Details)" else "Partnership Details",
                    description = if (isMarathi) "भागीदारी प्रकार आणि नोंदी" else "Partnership notes and default terms"
                ) {
                    OutlinedTextField(
                        value = dialogState.notes,
                        onValueChange = onNotesChange,
                        label = { Text(if (isMarathi) "नोंदी / अटी" else "Partnership Notes") },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth(),
                        maxLines = 3
                    )
                }

                // 03 — Access Configuration
                NumberedFormSection(
                    number = 3,
                    title = if (isMarathi) "प्रवेश परवानग्या (Access Configuration)" else "Access Configuration",
                    description = if (isMarathi) "बटाईदारासाठी परवानग्या" else "Configure visibility permissions for this partner"
                ) {
                    AccessToggleRow(
                        label = if (isMarathi) "खर्च पाहण्याची परवानगी" else "Can view farm expenses",
                        checked = canViewExpenses,
                        onCheckedChange = { canViewExpenses = it }
                    )
                    AccessToggleRow(
                        label = if (isMarathi) "खर्च नोंदवण्याची परवानगी" else "Can record shared expenses",
                        checked = canAddExpenses,
                        onCheckedChange = { canAddExpenses = it }
                    )
                    AccessToggleRow(
                        label = if (isMarathi) "अहवाल पाहण्याची परवानगी" else "Can view settlement reports",
                        checked = canViewReports,
                        onCheckedChange = { canViewReports = it }
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                    ) {
                        Text(if (isMarathi) "रद्द करा" else "Cancel")
                    }
                    Button(
                        onClick = onSave,
                        enabled = !dialogState.isSaving && nameValid && phoneValid,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1.3f)
                            .height(50.dp)
                            .testTag("btn_save_partner")
                    ) {
                        Text(
                            if (dialogState.isSaving) (if (isMarathi) "जतन करत आहे..." else "Saving...")
                            else (if (isMarathi) "जतन करा" else "Save"),
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AccessToggleRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.weight(1f)
        )
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange
        )
    }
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
        is ConfirmAction.DeleteAdvance -> if (isMarathi) "आगाऊ नोंद हटवायची का?" else "Remove Cash Advance?"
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
        is ConfirmAction.DeleteAdvance -> if (isMarathi)
            "₹${action.advance.amountRupees} ची रोख आगाऊ नोंद रद्द केली जाईल व अंतिम हिशोबातून वगळली जाईल."
        else
            "The cash advance of ₹${action.advance.amountRupees} to ${action.advance.partnerName} will be voided and excluded from settlement."
    }

    ConfirmationDialog(
        title = title,
        message = message,
        confirmText = if (isMarathi) "होय, पुष्टी करा" else "Yes, Confirm",
        dismissText = if (isMarathi) "नाही" else "Cancel",
        isDestructive = action is ConfirmAction.CancelAgreement || action is ConfirmAction.DeleteAdvance,
        onConfirm = onConfirm,
        onDismiss = onDismiss
    )
}

// ============================================================================
// ADVANCES GIVEN BY OWNER TO BATAIDAR
// ============================================================================

@Composable
fun BataiAdvancesListView(
    state: BataiUiState,
    viewModel: BataiViewModel
) {
    val isMarathi = state.language == AppLanguage.MARATHI
    val dateFormat = remember { SimpleDateFormat("dd MMM yyyy", Locale.getDefault()) }
    val totalAdvancesPaise = remember(state.advances) { state.advances.sumOf { it.amountPaise } }

    if (state.advances.isEmpty()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            EmptyStateCard(
                title = if (isMarathi) "अद्याप रोख आगाऊ नोंदी नाहीत" else "No Cash Advances Recorded",
                message = if (isMarathi) {
                    "मालकाने बटाईदाराला दिलेली उचल / रोख आगाऊ रक्कम येथे नोंदवा. पीक विक्रीनंतरच्या अंतिम हिशोबातून ती आपोआप वजा होईल."
                } else {
                    "Record cash advances given by the Owner to a Bataidar partner. They are automatically deducted in Final Cash Settlement after harvest sales."
                },
                icon = Icons.Default.AccountBalanceWallet,
                actionLabel = if (isMarathi) "पहिली रोख आगाऊ नोंद करा" else "Record Cash Advance",
                actionTestTag = "btn_empty_record_advance",
                onAction = { viewModel.openAddAdvanceDialog() },
                modifier = Modifier.widthIn(max = 520.dp)
            )
        }
    } else {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color(0xFF0B2E26),
                    border = BorderStroke(1.dp, Color(0xFF00E699).copy(alpha = 0.45f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 600.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = if (isMarathi) "मालकाने दिलेली एकूण उचल / आगाऊ" else "Total Advances Given by Owner",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color(0xFF94C5B6)
                            )
                            Text(
                                text = "₹${String.format(Locale.US, "%,.0f", totalAdvancesPaise / 100.0)}",
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color(0xFF00E699)
                            )
                            Text(
                                text = if (isMarathi) "${state.advances.size} नोंदी • पीक विक्री हिशोबात वजा" else "${state.advances.size} entries • Deducted in harvest settlement",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFFE6FFF7)
                            )
                        }
                        Icon(
                            imageVector = Icons.Default.AccountBalanceWallet,
                            contentDescription = null,
                            tint = Color(0xFF00E699),
                            modifier = Modifier.size(34.dp)
                        )
                    }
                }
            }

            items(state.advances, key = { it.id }) { advance ->
                val farmName = advance.farmName.ifBlank {
                    state.farms.firstOrNull { it.id == advance.farmId }?.farmName.orEmpty()
                }
                StandardTonalCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 600.dp)
                        .testTag("advance_card_${advance.id}")
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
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
                                ProfileAvatar(name = advance.partnerName.ifBlank { "B" }, size = 40.dp)
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = advance.partnerName.ifBlank { "Bataidar" },
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = buildString {
                                            append(dateFormat.format(Date(advance.advanceDateMillis)))
                                            if (farmName.isNotBlank()) append(" • $farmName")
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Text(
                                text = "₹${String.format(Locale.US, "%,.0f", advance.amountRupees)}",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }

                        if (advance.note.isNotBlank()) {
                            Text(
                                text = advance.note,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(
                                onClick = { viewModel.openEditAdvanceDialog(advance) },
                                modifier = Modifier.size(36.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Edit,
                                    contentDescription = "Edit Advance",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            IconButton(
                                onClick = { viewModel.promptDeleteAdvance(advance) },
                                modifier = Modifier.size(36.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Delete,
                                    contentDescription = "Delete Advance",
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdvanceFormDialog(
    dialogState: AdvanceDialogState,
    agreements: List<BataiAgreement>,
    partners: List<Partner>,
    farms: List<Farm>,
    isMarathi: Boolean,
    onAgreementChange: (String) -> Unit,
    onPartnerChange: (String) -> Unit,
    onAmountChange: (String) -> Unit,
    onDateChange: (Long) -> Unit,
    onNoteChange: (String) -> Unit,
    onDismiss: () -> Unit,
    onSave: () -> Unit
) {
    val dateFormat = remember { SimpleDateFormat("dd MMM yyyy", Locale.getDefault()) }
    var showDatePicker by remember { mutableStateOf(false) }
    var agreementExpanded by remember { mutableStateOf(false) }
    var partnerExpanded by remember { mutableStateOf(false) }

    val selectedAgreement = agreements.firstOrNull { it.id == dialogState.agreementId }
    val selectedPartner = partners.firstOrNull { it.id == dialogState.partnerId }
    val darkSurface = Color(0xFF041E19)
    val cardSurface = Color(0xFF0B2E26)
    val emerald = Color(0xFF00E699)

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = emerald,
        unfocusedBorderColor = Color(0xFF1F5A4C),
        focusedLabelColor = emerald,
        unfocusedLabelColor = Color(0xFF94C5B6),
        focusedTextColor = Color.White,
        unfocusedTextColor = Color.White,
        focusedContainerColor = cardSurface,
        unfocusedContainerColor = cardSurface,
        cursorColor = emerald
    )

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = darkSurface,
            border = BorderStroke(1.dp, emerald.copy(alpha = 0.4f)),
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .widthIn(max = 520.dp)
        ) {
            Column(
                modifier = Modifier
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = if (dialogState.advanceId == null) {
                        if (isMarathi) "मालकाने दिलेली रोख आगाऊ नोंद" else "Record Cash Advance to Bataidar"
                    } else {
                        if (isMarathi) "रोख आगाऊ नोंद बदला" else "Edit Cash Advance"
                    },
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )

                if (agreements.isNotEmpty()) {
                    ExposedDropdownMenuBox(
                        expanded = agreementExpanded,
                        onExpandedChange = { agreementExpanded = !agreementExpanded }
                    ) {
                        val agLabel = selectedAgreement?.let { ag ->
                            val farmLabel = farms.firstOrNull { it.id == ag.farmId }?.farmName ?: "Farm"
                            "${ag.partnerName} — $farmLabel"
                        } ?: (if (isMarathi) "बटाई करार निवडा" else "Select Batai Agreement")
                        OutlinedTextField(
                            value = agLabel,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text(if (isMarathi) "बटाई करार" else "Batai Agreement") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = agreementExpanded) },
                            colors = fieldColors,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .menuAnchor()
                        )
                        ExposedDropdownMenu(
                            expanded = agreementExpanded,
                            onDismissRequest = { agreementExpanded = false }
                        ) {
                            agreements.forEach { ag ->
                                val farmLabel = farms.firstOrNull { it.id == ag.farmId }?.farmName ?: "Farm"
                                DropdownMenuItem(
                                    text = { Text("${ag.partnerName} — $farmLabel (${ag.statusEnum.labelEn})") },
                                    onClick = {
                                        onAgreementChange(ag.id)
                                        agreementExpanded = false
                                    }
                                )
                            }
                        }
                    }
                }

                if (partners.isNotEmpty()) {
                    ExposedDropdownMenuBox(
                        expanded = partnerExpanded,
                        onExpandedChange = { partnerExpanded = !partnerExpanded }
                    ) {
                        OutlinedTextField(
                            value = selectedPartner?.name ?: selectedAgreement?.partnerName.orEmpty(),
                            onValueChange = {},
                            readOnly = true,
                            label = { Text(if (isMarathi) "बटाईदार भागीदार *" else "Bataidar Partner *") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = partnerExpanded) },
                            colors = fieldColors,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .menuAnchor()
                        )
                        ExposedDropdownMenu(
                            expanded = partnerExpanded,
                            onDismissRequest = { partnerExpanded = false }
                        ) {
                            partners.forEach { p ->
                                DropdownMenuItem(
                                    text = { Text(p.name) },
                                    onClick = {
                                        onPartnerChange(p.id)
                                        partnerExpanded = false
                                    }
                                )
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = dialogState.amountRupees,
                    onValueChange = onAmountChange,
                    label = { Text(if (isMarathi) "आगाऊ रक्कम (₹) *" else "Advance Amount (₹) *") },
                    placeholder = { Text("e.g. 5000") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    colors = fieldColors,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("input_advance_amount")
                )

                OutlinedTextField(
                    value = dateFormat.format(Date(dialogState.advanceDateMillis)),
                    onValueChange = {},
                    readOnly = true,
                    label = { Text(if (isMarathi) "दिलेली तारीख" else "Advance Date") },
                    trailingIcon = {
                        IconButton(onClick = { showDatePicker = true }) {
                            Icon(Icons.Default.CalendarMonth, contentDescription = "Pick Date", tint = emerald)
                        }
                    },
                    colors = fieldColors,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showDatePicker = true }
                )

                OutlinedTextField(
                    value = dialogState.note,
                    onValueChange = onNoteChange,
                    label = { Text(if (isMarathi) "कारण / टीप (ऐच्छिक)" else "Note / Reason (Optional)") },
                    placeholder = { Text(if (isMarathi) "उदा. सणासाठी उचल, घरखर्च" else "e.g. Festival advance, mid-season cash") },
                    colors = fieldColors,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("input_advance_note")
                )

                dialogState.error?.let { err ->
                    Text(
                        text = err,
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFFFF8A80)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = onDismiss) {
                        Text(if (isMarathi) "रद्द करा" else "Cancel", color = Color(0xFF94C5B6))
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = onSave,
                        enabled = !dialogState.isSaving,
                        colors = ButtonDefaults.buttonColors(containerColor = emerald, contentColor = darkSurface),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.testTag("btn_save_advance")
                    ) {
                        Text(
                            text = if (isMarathi) "जतन करा" else "Save Advance",
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = dialogState.advanceDateMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    datePickerState.selectedDateMillis?.let { onDateChange(it) }
                    showDatePicker = false
                }) {
                    Text(if (isMarathi) "निवडा" else "OK")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text(if (isMarathi) "रद्द" else "Cancel")
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }
}

@Composable
fun AgreementDetailDialog(
    agreement: BataiAgreement,
    farm: Farm?,
    plots: List<Plot>,
    isMarathi: Boolean,
    onDismiss: () -> Unit,
    onEditClick: () -> Unit = {},
    onEndClick: () -> Unit,
    onCancelClick: () -> Unit
) {
    val dateFormat = SimpleDateFormat("dd MMM yyyy", Locale.getDefault())

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(20.dp),
        containerColor = MaterialTheme.colorScheme.surface,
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
                    text = if (isMarathi) "कामाची व खर्चाची जबाबदारी (Work Division Rules):" else "Work Division Rules:",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(4.dp))

                StandardWorkRuleCategory.values().forEach { cat ->
                    val payer = agreement.resolvePayerForActivity(cat.code) ?: cat.defaultPayer
                    val respLabel = when (payer) {
                        WorkExpensePayer.OWNER -> if (isMarathi) "मालक (OWNER)" else "OWNER"
                        WorkExpensePayer.PARTNER -> if (isMarathi) "बटाईदार (PARTNER)" else "PARTNER"
                        WorkExpensePayer.BOTH -> if (isMarathi) "दोघे (BOTH)" else "BOTH"
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 2.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "${cat.emoji} ${if (isMarathi) cat.titleMr else cat.titleEn}",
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

                agreement.customWorkRules.forEach { customRule ->
                    val respLabel = when (customRule.payerEnum) {
                        WorkExpensePayer.OWNER -> if (isMarathi) "मालक (OWNER)" else "OWNER"
                        WorkExpensePayer.PARTNER -> if (isMarathi) "बटाईदार (PARTNER)" else "PARTNER"
                        WorkExpensePayer.BOTH -> if (isMarathi) "दोघे (BOTH)" else "BOTH"
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 2.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "📌 ${customRule.title.uppercase()}",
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
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = onEditClick,
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(if (isMarathi) "करार बदला" else "Edit Full Agreement")
                }
                TextButton(onClick = onDismiss) {
                    Text(if (isMarathi) "बंद करा" else "Close")
                }
            }
        }
    )
}

@Composable
fun BataiFeedbackBanner(message: String, isError: Boolean, onDismiss: () -> Unit) {
    Surface(
        color = if (isError) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.primaryContainer,
        shape = RoundedCornerShape(12.dp),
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
