package com.example.ui.organizer

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.farm.Farm
import com.example.data.model.organizer.FarmDocument
import com.example.data.repository.FirestoreDocumentRepository
import com.example.data.repository.FirestoreFarmRepository
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File

data class FarmDocumentsUiState(
    val ownerUid: String = "",
    val farms: List<Farm> = emptyList(),
    val documents: List<FarmDocument> = emptyList(),
    val isBusy: Boolean = false,
    val error: String? = null
)

class FarmDocumentsViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = FirestoreDocumentRepository.create(application)
    private val farmsRepository = FirestoreFarmRepository.create(application)
    private val auth = FirebaseAuth.getInstance()
    private val _uiState = MutableStateFlow(FarmDocumentsUiState())
    val uiState = _uiState.asStateFlow()
    private var docsJob: Job? = null
    private var farmsJob: Job? = null

    private val authListener = FirebaseAuth.AuthStateListener { firebaseAuth ->
        docsJob?.cancel()
        docsJob = null
        farmsJob?.cancel()
        farmsJob = null
        val uid = firebaseAuth.currentUser?.uid.orEmpty()
        _uiState.update { FarmDocumentsUiState(ownerUid = uid) }
        if (uid.isBlank()) return@AuthStateListener
        docsJob = repository.observe(uid) { error ->
            _uiState.update { it.copy(error = error) }
        }.onEach { docs ->
            _uiState.update { it.copy(documents = docs, isBusy = false, error = null) }
        }.launchIn(viewModelScope)
        farmsJob = farmsRepository.observeFarms(uid)
            .onEach { list -> _uiState.update { it.copy(farms = list.filterNot { farm -> farm.isArchived }) } }
            .launchIn(viewModelScope)
    }

    init {
        auth.addAuthStateListener(authListener)
    }

    fun upload(uri: Uri, category: String, farm: Farm?, notes: String, onDone: (() -> Unit)? = null) {
        val uid = auth.currentUser?.uid?.takeIf { it.isNotBlank() } ?: _uiState.value.ownerUid
        if (uid.isBlank() || _uiState.value.isBusy) return
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, error = null) }
            runCatching {
                repository.upload(
                    context = getApplication(),
                    uid = uid,
                    uri = uri,
                    category = category,
                    farmId = farm?.id,
                    farmName = farm?.farmName,
                    notes = notes.trim()
                )
            }.onSuccess { saved ->
                _uiState.update { state ->
                    val updated = (state.documents.filterNot { it.id == saved.id } + saved)
                        .sortedByDescending { it.createdAtMillis }
                    state.copy(documents = updated, isBusy = false, error = null)
                }
                onDone?.invoke()
            }.onFailure { error ->
                _uiState.update {
                    it.copy(
                        isBusy = false,
                        error = error.localizedMessage ?: "Upload failed. Please try selecting the file again."
                    )
                }
            }
        }
    }

    fun cacheForViewing(document: FarmDocument, onDone: (Result<File>) -> Unit) {
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, error = null) }
            val result = runCatching {
                repository.resolveLocalFileForViewing(getApplication(), document)
            }
            _uiState.update { it.copy(isBusy = false, error = result.exceptionOrNull()?.localizedMessage) }
            onDone(result)
        }
    }

    fun export(document: FarmDocument, destination: Uri, onDone: (Result<Unit>) -> Unit) {
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, error = null) }
            val result = runCatching {
                val bytes = repository.downloadToBytes(getApplication(), document)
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

    fun archive(documentId: String) = runAction { uid ->
        repository.archive(uid, documentId)
        _uiState.update { state -> state.copy(documents = state.documents.filterNot { it.id == documentId }) }
    }

    fun rename(documentId: String, name: String, category: String, notes: String) = runAction { uid ->
        repository.rename(uid, documentId, name, category, notes)
        _uiState.update { state ->
            state.copy(
                documents = state.documents.map { doc ->
                    if (doc.id == documentId) {
                        doc.copy(
                            fileName = name.trim(),
                            category = category.trim(),
                            notes = notes.trim(),
                            updatedAtMillis = System.currentTimeMillis()
                        )
                    } else doc
                }
            )
        }
    }

    private fun runAction(action: suspend (String) -> Unit) {
        val uid = auth.currentUser?.uid?.takeIf { it.isNotBlank() } ?: _uiState.value.ownerUid
        if (uid.isBlank() || _uiState.value.isBusy) return
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, error = null) }
            runCatching { action(uid) }
                .onFailure { error ->
                    _uiState.update { it.copy(error = error.localizedMessage ?: "Could not update document.") }
                }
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
