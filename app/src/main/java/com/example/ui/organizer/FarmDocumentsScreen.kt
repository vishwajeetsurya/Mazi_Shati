package com.example.ui.organizer

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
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
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import com.example.ui.components.KrushiFeatureTopBar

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
        if (uri != null) viewModel.upload(uri, category, selectedFarm, notes) { notes = "" }
    }
    val exportPicker = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        val destination = result.data?.data
        val document = exportDocument
        if (destination != null && document != null) viewModel.export(document, destination) { exportDocument = null }
    }

    Scaffold(topBar = {
        KrushiFeatureTopBar(
            title = if (isMarathi) "शेतीची कागदपत्रे" else "Farm Documents",
            onBack = onBackClick,
            backDescription = if (isMarathi) "मागे" else "Back"
        )
    }) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(if (isMarathi) "नवीन दस्तऐवज जोडा" else "Add a document", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            OutlinedButton(onClick = { farmMenu = true }, modifier = Modifier.weight(1f)) {
                                Text(selectedFarm?.farmName ?: if (isMarathi) "शेत निवडा (ऐच्छिक)" else "Link a farm (optional)")
                            }
                            DropdownMenu(expanded = farmMenu, onDismissRequest = { farmMenu = false }) {
                                DropdownMenuItem(text = { Text(if (isMarathi) "शेताशी जोडू नका" else "No farm link") }, onClick = { selectedFarm = null; farmMenu = false })
                                state.farms.forEach { farm -> DropdownMenuItem(text = { Text(farm.farmName) }, onClick = { selectedFarm = farm; farmMenu = false }) }
                            }
                        }
                        OutlinedTextField(value = category, onValueChange = { category = it }, label = { Text(if (isMarathi) "दस्तऐवज प्रकार" else "Category") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                        OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text(if (isMarathi) "टीप (ऐच्छिक)" else "Notes (optional)") }, modifier = Modifier.fillMaxWidth(), minLines = 2)
                        Button(onClick = { uploadPicker.launch(arrayOf("*/*")) }, enabled = !state.isBusy, modifier = Modifier.fillMaxWidth()) {
                            Icon(Icons.Default.UploadFile, contentDescription = null); Spacer(Modifier.padding(horizontal = 4.dp)); Text(if (isMarathi) "फाइल निवडा आणि अपलोड करा" else "Choose file and upload")
                        }
                        Text(if (isMarathi) "PDF, प्रतिमा किंवा Office फाइल; कमाल 15 MB." else "PDF, images, or Office documents; 15 MB maximum.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            if (state.isBusy) item { CircularProgressIndicator(Modifier.padding(8.dp)) }
            if (state.error != null) item { Text(state.error, color = MaterialTheme.colorScheme.error) }
            if (state.documents.isEmpty()) item { Text(if (isMarathi) "अजून दस्तऐवज नाहीत." else "No documents uploaded yet.", color = MaterialTheme.colorScheme.onSurfaceVariant) }
            items(state.documents, key = { it.id }) { document ->
                DocumentCard(
                    document = document,
                    isMarathi = isMarathi,
                    onOpen = {
                        viewModel.cacheForViewing(document) { result ->
                            result.onSuccess { file ->
                                runCatching {
                                    val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
                                    context.startActivity(Intent(Intent.ACTION_VIEW).setDataAndType(uri, document.mimeType).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION))
                                }.onFailure { android.widget.Toast.makeText(context, if (isMarathi) "या फाइलसाठी दर्शक उपलब्ध नाही." else "No viewer is installed for this file.", android.widget.Toast.LENGTH_SHORT).show() }
                            }
                        }
                    },
                    onDownload = {
                        exportDocument = document
                        val intent = Intent(Intent.ACTION_CREATE_DOCUMENT).apply {
                            addCategory(Intent.CATEGORY_OPENABLE)
                            type = document.mimeType
                            putExtra(Intent.EXTRA_TITLE, document.fileName)
                        }
                        exportPicker.launch(intent)
                    },
                    onEdit = { editDocument = document },
                    onArchive = { archiveDocument = document }
                )
            }
        }
    }

    editDocument?.let { current ->
        var name by remember(current.id) { mutableStateOf(current.fileName) }
        var categoryEdit by remember(current.id) { mutableStateOf(current.category) }
        var notesEdit by remember(current.id) { mutableStateOf(current.notes) }
        AlertDialog(
            onDismissRequest = { editDocument = null },
            title = { Text(if (isMarathi) "दस्तऐवज तपशील बदला" else "Edit document details") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(name, { name = it }, label = { Text(if (isMarathi) "नाव" else "Name") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(categoryEdit, { categoryEdit = it }, label = { Text(if (isMarathi) "प्रकार" else "Category") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(notesEdit, { notesEdit = it }, label = { Text(if (isMarathi) "नोंदी" else "Notes") }, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = { TextButton(onClick = { viewModel.rename(current.id, name, categoryEdit, notesEdit); editDocument = null }) { Text(if (isMarathi) "जतन" else "Save") } },
            dismissButton = { TextButton(onClick = { editDocument = null }) { Text(if (isMarathi) "रद्द" else "Cancel") } }
        )
    }
    archiveDocument?.let { current ->
        AlertDialog(
            onDismissRequest = { archiveDocument = null },
            title = { Text(if (isMarathi) "दस्तऐवज संग्रहित करायचा?" else "Archive document?") },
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
    Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Folder, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text(document.fileName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f).padding(start = 8.dp))
                IconButton(onClick = onEdit) { Text(if (isMarathi) "बदला" else "Edit", style = MaterialTheme.typography.labelSmall) }
                IconButton(onClick = onArchive) { Icon(Icons.Default.Archive, contentDescription = if (isMarathi) "संग्रहित करा" else "Archive") }
            }
            Text("${document.category} · ${formatBytes(document.sizeBytes)}${document.farmName?.let { " · $it" }.orEmpty()}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (document.notes.isNotBlank()) Text(document.notes, style = MaterialTheme.typography.bodySmall)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(onClick = onOpen) { Icon(Icons.Default.OpenInNew, null); Text(if (isMarathi) "पहा" else "View") }
                TextButton(onClick = onDownload) { Icon(Icons.Default.Download, null); Text(if (isMarathi) "डाउनलोड" else "Download") }
            }
        }
    }
}

private fun formatBytes(bytes: Long): String = when {
    bytes >= 1024L * 1024L -> "%.1f MB".format(bytes / (1024.0 * 1024.0))
    bytes >= 1024L -> "%.0f KB".format(bytes / 1024.0)
    else -> "$bytes B"
}
