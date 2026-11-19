package com.example.ui.organizer

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.example.data.model.farm.Farm
import com.example.data.model.organizer.FarmDocument
import com.example.ui.components.BadgeStatus
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.KrushiFeatureTopBar
import com.example.ui.components.NumberedFormSection
import com.example.ui.components.PrimaryButton
import com.example.ui.components.StandardTonalCard
import com.example.ui.components.StatusBadge

private val documentCategories = listOf("Land document", "Agreement", "Bill / Invoice", "Crop record", "Insurance", "Other")

@Composable
fun FarmDocumentsScreen(
    state: FarmDocumentsUiState,
    viewModel: FarmDocumentsViewModel,
    isMarathi: Boolean,
    onBackClick: () -> Unit
) {
    val context = LocalContext.current
    var category by remember { mutableStateOf(documentCategories.last()) }
    var notes by remember { mutableStateOf("") }
    var selectedFarm by remember { mutableStateOf<Farm?>(null) }
    var farmMenu by remember { mutableStateOf(false) }
    var editDocument by remember { mutableStateOf<FarmDocument?>(null) }
    var archiveDocument by remember { mutableStateOf<FarmDocument?>(null) }
    var exportDocument by remember { mutableStateOf<FarmDocument?>(null) }
    val uploadPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            try {
                context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            } catch (_: Exception) {
                // Handled by immediate local copy inside vault_docs in FirestoreDocumentRepository
            }
            viewModel.upload(uri, category, selectedFarm, notes) { notes = "" }
        }
    }
    val exportPicker = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        val destination = result.data?.data
        val document = exportDocument
        if (destination != null && document != null) {
            viewModel.export(document, destination) { exportResult ->
                exportDocument = null
                val msg = if (exportResult.isSuccess) {
                    if (isMarathi) "दस्तऐवज जतन झाला." else "Document exported successfully."
                } else {
                    if (isMarathi) "दस्तऐवज जतन करता आला नाही." else "Could not export this document."
                }
                android.widget.Toast.makeText(context, msg, android.widget.Toast.LENGTH_SHORT).show()
            }
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            KrushiFeatureTopBar(
                title = if (isMarathi) "शेतीची कागदपत्रे" else "Farm Documents",
                subtitle = if (isMarathi) "७/१२ उतारा, करार, बिले आणि विमा कागदपत्रे" else "Store land records, agreements, invoices & insurance",
                onBack = onBackClick,
                backDescription = if (isMarathi) "मागे" else "Back"
            )
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 640.dp),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item {
                    NumberedFormSection(
                        number = 1,
                        title = if (isMarathi) "नवीन दस्तऐवज जोडा" else "Upload Farm Document",
                        description = if (isMarathi) "PDF, प्रतिमा किंवा Office फाइल; कमाल 15 MB." else "PDF, images, or Office documents; 15 MB maximum."
                    ) {
                        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                OutlinedButton(
                                    onClick = { farmMenu = true },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(selectedFarm?.farmName ?: if (isMarathi) "शेत निवडा (ऐच्छिक)" else "Link a farm (optional)")
                                }
                                DropdownMenu(expanded = farmMenu, onDismissRequest = { farmMenu = false }) {
                                    DropdownMenuItem(text = { Text(if (isMarathi) "शेताशी जोडू नका" else "No farm link") }, onClick = { selectedFarm = null; farmMenu = false })
                                    state.farms.forEach { farm -> DropdownMenuItem(text = { Text(farm.farmName) }, onClick = { selectedFarm = farm; farmMenu = false }) }
                                }
                            }
                            OutlinedTextField(
                                value = category,
                                onValueChange = { category = it },
                                label = { Text(if (isMarathi) "दस्तऐवज प्रकार" else "Category") },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth(),
                                singleLine = true
                            )
                            OutlinedTextField(
                                value = notes,
                                onValueChange = { notes = it },
                                label = { Text(if (isMarathi) "टीप (ऐच्छिक)" else "Notes (optional)") },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth(),
                                minLines = 2
                            )
                            PrimaryButton(
                                text = if (isMarathi) "फाइल निवडा आणि अपलोड करा" else "Choose file and upload",
                                icon = Icons.Default.UploadFile,
                                enabled = !state.isBusy,
                                loading = state.isBusy,
                                onClick = { uploadPicker.launch(arrayOf("*/*")) }
                            )
                        }
                    }
                }
                if (state.isBusy) item { CircularProgressIndicator(Modifier.padding(8.dp)) }
                if (state.error != null) item { Text(state.error, color = MaterialTheme.colorScheme.error) }
                if (state.documents.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Default.Folder,
                            title = if (isMarathi) "अजून दस्तऐवज नाहीत" else "No Documents Uploaded Yet",
                            subtitle = if (isMarathi) "तुमची ७/१२ कागदपत्रे, बिले आणि करार सुरक्षितपणे साठवा." else "Upload land titles, Batai contracts, or purchase bills for quick access."
                        )
                    }
                }
                items(state.documents, key = { it.id }) { document ->
                    DocumentCard(
                        document = document,
                        isMarathi = isMarathi,
                        onOpen = {
                            viewModel.cacheForViewing(document) { result ->
                                result.onSuccess { file ->
                                    try {
                                        val contentUri = FileProvider.getUriForFile(
                                            context,
                                            "${context.packageName}.fileprovider",
                                            file
                                        )
                                        val mime = document.mimeType.ifBlank { "*/*" }
                                        val viewIntent = Intent(Intent.ACTION_VIEW).apply {
                                            setDataAndType(contentUri, mime)
                                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                        }
                                        val chooserTitle = if (isMarathi) "दस्तऐवज उघडा" else "Open document"
                                        val chooser = Intent.createChooser(viewIntent, chooserTitle).apply {
                                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                        }
                                        context.startActivity(chooser)
                                    } catch (e: Exception) {
                                        android.widget.Toast.makeText(
                                            context,
                                            if (isMarathi) "ही फाइल उघडण्यासाठी योग्य ॲप उपलब्ध नाही."
                                            else "Unable to open file. No compatible viewer installed.",
                                            android.widget.Toast.LENGTH_SHORT
                                        ).show()
                                    }
                                }.onFailure { error ->
                                    android.widget.Toast.makeText(
                                        context,
                                        error.localizedMessage ?: if (isMarathi) "फाइल उघडता आली नाही." else "Could not open this document.",
                                        android.widget.Toast.LENGTH_SHORT
                                    ).show()
                                }
                            }
                        },
                        onDownload = {
                            try {
                                exportDocument = document
                                val intent = Intent(Intent.ACTION_CREATE_DOCUMENT).apply {
                                    addCategory(Intent.CATEGORY_OPENABLE)
                                    type = document.mimeType.ifBlank { "application/octet-stream" }
                                    putExtra(Intent.EXTRA_TITLE, document.fileName)
                                }
                                exportPicker.launch(intent)
                            } catch (e: Exception) {
                                exportDocument = null
                                android.widget.Toast.makeText(
                                    context,
                                    if (isMarathi) "फाइल सेव्ह डायलॉग उघडता आला नाही." else "Could not open file save dialog.",
                                    android.widget.Toast.LENGTH_SHORT
                                ).show()
                            }
                        },
                        onEdit = { editDocument = document },
                        onArchive = { archiveDocument = document }
                    )
                }
            }
        }
    }

    editDocument?.let { current ->
        var name by remember(current.id) { mutableStateOf(current.fileName) }
        var categoryEdit by remember(current.id) { mutableStateOf(current.category) }
        var notesEdit by remember(current.id) { mutableStateOf(current.notes) }
        AlertDialog(
            onDismissRequest = { editDocument = null },
            shape = RoundedCornerShape(24.dp),
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text(if (isMarathi) "दस्तऐवज तपशील बदला" else "Edit document details", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(name, { name = it }, label = { Text(if (isMarathi) "नाव" else "Name") }, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(categoryEdit, { categoryEdit = it }, label = { Text(if (isMarathi) "प्रकार" else "Category") }, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(notesEdit, { notesEdit = it }, label = { Text(if (isMarathi) "नोंदी" else "Notes") }, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = { TextButton(onClick = { viewModel.rename(current.id, name, categoryEdit, notesEdit); editDocument = null }) { Text(if (isMarathi) "जतन" else "Save") } },
            dismissButton = { TextButton(onClick = { editDocument = null }) { Text(if (isMarathi) "रद्द" else "Cancel") } }
        )
    }
    archiveDocument?.let { current ->
        AlertDialog(
            onDismissRequest = { archiveDocument = null },
            shape = RoundedCornerShape(24.dp),
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text(if (isMarathi) "दस्तऐवज संग्रहित करायचा?" else "Archive document?", fontWeight = FontWeight.Bold) },
            text = { Text(current.fileName) },
            confirmButton = { TextButton(onClick = { viewModel.archive(current.id); archiveDocument = null }) { Text(if (isMarathi) "संग्रहित करा" else "Archive") } },
            dismissButton = { TextButton(onClick = { archiveDocument = null }) { Text(if (isMarathi) "रद्द" else "Cancel") } }
        )
    }
}

@Composable
private fun DocumentCard(
    document: FarmDocument,
    isMarathi: Boolean,
    onOpen: () -> Unit,
    onDownload: () -> Unit,
    onEdit: () -> Unit,
    onArchive: () -> Unit
) {
    StandardTonalCard(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Folder, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text(
                    document.fileName,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .weight(1f)
                        .padding(start = 8.dp)
                )
                IconButton(onClick = onEdit) {
                    Text(if (isMarathi) "बदला" else "Edit", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                }
                IconButton(onClick = onArchive) {
                    Icon(Icons.Default.Archive, contentDescription = if (isMarathi) "संग्रहित करा" else "Archive")
                }
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StatusBadge(label = document.category, status = BadgeStatus.INFO)
                Text(
                    "${formatBytes(document.sizeBytes)}${document.farmName?.let { " · $it" }.orEmpty()}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (document.notes.isNotBlank()) Text(document.notes, style = MaterialTheme.typography.bodySmall)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(onClick = onOpen) {
                    Icon(Icons.Default.OpenInNew, null)
                    Spacer(Modifier.padding(horizontal = 3.dp))
                    Text(if (isMarathi) "पहा" else "View")
                }
                TextButton(onClick = onDownload) {
                    Icon(Icons.Default.Download, null)
                    Spacer(Modifier.padding(horizontal = 3.dp))
                    Text(if (isMarathi) "डाउनलोड" else "Download")
                }
            }
        }
    }
}

private fun formatBytes(bytes: Long): String = when {
    bytes >= 1024L * 1024L -> "%.1f MB".format(bytes / (1024.0 * 1024.0))
    bytes >= 1024L -> "%.0f KB".format(bytes / 1024.0)
    else -> "$bytes B"
}
