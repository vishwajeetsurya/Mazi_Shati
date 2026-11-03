package com.example.ui.organizer

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.SmartKrushiApp
import com.example.data.model.farm.Farm
import com.example.data.model.organizer.FarmDocument
import com.example.data.repository.FirestoreDocumentRepository
import com.example.data.repository.FirestoreFarmRepository
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.storage.FirebaseStorage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import kotlinx.coroutines.Job
import java.io.File

data class FarmDocumentsUiState(
    val ownerUid: String = "",
    val farms: List<Farm> = emptyList(),
    val documents: List<FarmDocument> = emptyList(),
    val isBusy: Boolean = false,
    val error: String? = null
)

class FarmDocumentsViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = FirestoreDocumentRepository(
        SmartKrushiApp.getFirestoreInstance(application), FirebaseStorage.getInstance()
    )
    private val farmsRepository = FirestoreFarmRepository.create(application)
    private val auth = FirebaseAuth.getInstance()
    private val _uiState = MutableStateFlow(FarmDocumentsUiState())
    val uiState = _uiState.asStateFlow()
    private var docsJob: Job? = null
    private var farmsJob: Job? = null
    private val authListener = FirebaseAuth.AuthStateListener { firebaseAuth ->
        docsJob?.cancel(); docsJob = null
        farmsJob?.cancel(); farmsJob = null
        val uid = firebaseAuth.currentUser?.uid.orEmpty()
        _uiState.update { FarmDocumentsUiState(ownerUid = uid) }
        if (uid.isBlank()) return@AuthStateListener
        docsJob = repository.observe(uid) { error ->
            _uiState.update { it.copy(error = error) }
        }.onEach { docs -> _uiState.update { it.copy(documents = docs, isBusy = false, error = null) } }
            .launchIn(viewModelScope)
        farmsJob = farmsRepository.observeFarms(uid)
            .onEach { list -> _uiState.update { it.copy(farms = list.filterNot { farm -> farm.isArchived }) } }
            .launchIn(viewModelScope)
    }

    init { auth.addAuthStateListener(authListener) }

    fun upload(uri: Uri, category: String, farm: Farm?, notes: String, onDone: (() -> Unit)? = null) {
        val state = _uiState.value
        if (state.ownerUid.isBlank() || state.isBusy) return
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, error = null) }
            runCatching {
                repository.upload(
                    uid = state.ownerUid,
                    resolver = getApplication<Application>().contentResolver,
                    uri = uri,
                    category = category,
                    farmId = farm?.id,
                    farmName = farm?.farmName,
                    notes = notes.trim()
                )
            }.onSuccess {
                _uiState.update { it.copy(isBusy = false) }
                onDone?.invoke()
            }.onFailure { error ->
                _uiState.update { it.copy(isBusy = false, error = error.localizedMessage ?: "Upload failed. Check your connection and Storage rules.") }
            }
        }
    }

    fun cacheForViewing(document: FarmDocument, onDone: (Result<File>) -> Unit) {
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, error = null) }
            val result = runCatching {
                val dir = File(getApplication<Application>().cacheDir, "documents").apply { mkdirs() }
                val safeName = document.fileName.replace(Regex("[^A-Za-z0-9._-]"), "_")
                repository.downloadToFile(document, File(dir, "${document.id}-$safeName"))
            }
            _uiState.update { it.copy(isBusy = false, error = result.exceptionOrNull()?.localizedMessage) }
            onDone(result)
        }
    }

    fun export(document: FarmDocument, destination: Uri, onDone: (Result<Unit>) -> Unit) {
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, error = null) }
            val result = runCatching {
                val bytes = repository.downloadToBytes(document)
                getApplication<Application>().contentResolver.openOutputStream(destination, "wt").use { output ->
                    requireNotNull(output) { "Unable to open the selected destination." }
                    output.write(bytes)
                    output.flush()
                }
            }
            _uiState.update { it.copy(isBusy = false, error = result.exceptionOrNull()?.localizedMessage) }
            onDone(result)
        }
    }

    fun archive(documentId: String) = runAction { repository.archive(_uiState.value.ownerUid, documentId) }

    fun rename(documentId: String, name: String, category: String, notes: String) = runAction {
        repository.rename(_uiState.value.ownerUid, documentId, name, category, notes)
    }

    private fun runAction(action: suspend () -> Unit) {
        if (_uiState.value.isBusy) return
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, error = null) }
            runCatching { action() }
                .onFailure { error -> _uiState.update { it.copy(error = error.localizedMessage ?: "Could not update document.") } }
            _uiState.update { it.copy(isBusy = false) }
        }
    }

    override fun onCleared() {
        auth.removeAuthStateListener(authListener)
        docsJob?.cancel()
        farmsJob?.cancel()
        super.onCleared()
    }
}
