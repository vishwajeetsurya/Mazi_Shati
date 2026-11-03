package com.example.ui.organizer

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.SmartKrushiApp
import com.example.data.model.organizer.FarmActivityReminder
import com.example.data.model.organizer.FarmNote
import com.example.data.model.organizer.FarmActivityTemplate
import com.example.data.model.organizer.ActivityTemplateValidator
import com.example.data.model.organizer.GiveTakeRecord
import com.example.data.model.farm.Farm
import com.example.data.model.farm.FarmSession
import com.example.data.model.farm.Plot
import com.example.data.model.farm.SessionCrop
import com.example.data.model.organizer.NoteAssociationValidator
import com.example.data.repository.FirestoreFarmRepository
import com.example.data.repository.FirestoreOrganizerRepository
import com.example.domain.organizer.ActivityScheduleEngine
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuth.AuthStateListener
import com.google.firebase.firestore.ListenerRegistration
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

data class FarmOrganizerUiState(
    val ownerUid: String = "",
    val notes: List<FarmNote> = emptyList(),
    val reminders: List<FarmActivityReminder> = emptyList(),
    val templates: List<FarmActivityTemplate> = emptyList(),
    val giveTakeRecords: List<GiveTakeRecord> = emptyList(),
    val farms: List<Farm> = emptyList(),
    val plots: List<Plot> = emptyList(),
    val sessions: List<FarmSession> = emptyList(),
    val crops: List<SessionCrop> = emptyList(),
    val saving: Boolean = false,
    val error: String? = null
)

class FarmOrganizerViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = FirestoreOrganizerRepository(SmartKrushiApp.getFirestoreInstance(application))
    private val farmRepository = FirestoreFarmRepository.create(application)
    private val auth = FirebaseAuth.getInstance()
    private val _uiState = MutableStateFlow(FarmOrganizerUiState())
    val uiState = _uiState.asStateFlow()
    private var registrations: List<ListenerRegistration> = emptyList()
    private val contextJobs = mutableListOf<Job>()
    private val plotJobs = mutableMapOf<String, Job>()
    private val plotsByFarm = mutableMapOf<String, List<Plot>>()
    private val authListener = AuthStateListener { firebaseAuth ->
        val uid = firebaseAuth.currentUser?.uid.orEmpty()
        registrations.forEach { it.remove() }
        registrations = emptyList()
        contextJobs.forEach { it.cancel() }
        contextJobs.clear()
        plotJobs.values.forEach { it.cancel() }
        plotJobs.clear()
        plotsByFarm.clear()
        _uiState.update { it.copy(ownerUid = uid, notes = emptyList(), reminders = emptyList(), templates = emptyList(), giveTakeRecords = emptyList(), farms = emptyList(), plots = emptyList(), sessions = emptyList(), crops = emptyList()) }
        if (uid.isNotBlank()) {
            registrations = repository.observe(
                uid,
                onNotes = { value -> _uiState.update { it.copy(notes = value) } },
                onReminders = { value ->
                    _uiState.update { it.copy(reminders = value) }
                    value.filter { it.status == "PENDING" }
                        .forEach { reminder ->
                            val notifyAt = reminder.notifyAtMillis.takeIf { it > 0L } ?: reminder.dueAtMillis
                            FarmNotificationScheduler.schedule(getApplication(), reminder.id, reminder.title, reminder.notes, notifyAt)
                        }
                },
                onGiveTake = { value ->
                    _uiState.update { it.copy(giveTakeRecords = value) }
                    value.filter { it.status == "PENDING" && it.expectedReturnAtMillis > System.currentTimeMillis() }
                        .forEach { rec -> FarmNotificationScheduler.schedule(getApplication(), "give_${rec.id}", "Return ${rec.item}", rec.personName, rec.expectedReturnAtMillis) }
                }
            )
            contextJobs += farmRepository.observeFarms(uid).onEach { farms ->
                val activeFarms = farms.filterNot { it.isArchived }
                _uiState.update { it.copy(farms = activeFarms) }
                plotJobs.values.forEach { it.cancel() }
                plotJobs.clear()
                plotsByFarm.clear()
                activeFarms.forEach { farm ->
                    plotJobs[farm.id] = farmRepository.observePlots(uid, farm.id).onEach { plots ->
                        plotsByFarm[farm.id] = plots.filterNot { it.isArchived }
                        _uiState.update { it.copy(plots = plotsByFarm.values.flatten()) }
                    }.launchIn(viewModelScope)
                }
            }.launchIn(viewModelScope)
            contextJobs += farmRepository.observeSessions(uid).onEach { sessions ->
                _uiState.update { it.copy(sessions = sessions.filterNot { session -> session.isArchived }) }
            }.launchIn(viewModelScope)
            contextJobs += farmRepository.observeAllSessionCrops(uid).onEach { crops ->
                _uiState.update { it.copy(crops = crops.filterNot { crop -> crop.isArchived }) }
            }.launchIn(viewModelScope)
            contextJobs += repository.observeTemplates(uid).onEach { templates ->
                _uiState.update { it.copy(templates = templates) }
            }.launchIn(viewModelScope)
        }
    }

    init { auth.addAuthStateListener(authListener) }

    fun saveNote(note: FarmNote, onDone: (() -> Unit)? = null) {
        val validation = NoteAssociationValidator.validate(note.farmId, note.plotId, note.sessionId, note.cropId)
        if (validation != null) {
            _uiState.update { it.copy(error = validation) }
            return
        }
        performSave(onDone) { uid -> repository.saveNote(uid, note) }
    }

    fun archiveNote(noteId: String) = performSave { uid -> repository.archiveNote(uid, noteId) }

    fun saveReminder(reminder: FarmActivityReminder, onDone: (() -> Unit)? = null) = performSave(onDone) { uid ->
        val rescheduled = reminder.copy(notifyAtMillis = reminder.notifyAtMillis.takeIf { it > 0L } ?: reminder.dueAtMillis)
        val id = repository.saveReminder(uid, rescheduled)
        FarmNotificationScheduler.cancel(getApplication(), id)
        if (rescheduled.status == "PENDING") FarmNotificationScheduler.schedule(getApplication(), id, rescheduled.title, rescheduled.notes, rescheduled.notifyAtMillis)
        id
    }

    fun postponeReminder(reminder: FarmActivityReminder, days: Long = 1L) {
        val postponed = runCatching { ActivityScheduleEngine.postpone(reminder, days) }.getOrElse { error ->
            _uiState.update { it.copy(error = error.message ?: "Unable to postpone this activity.") }
            return
        }
        saveReminder(postponed)
    }

    fun saveTemplate(template: FarmActivityTemplate, onDone: (() -> Unit)? = null) {
        val validation = ActivityTemplateValidator.validate(template)
        if (validation != null) {
            _uiState.update { it.copy(error = validation) }
            return
        }
        performSave(onDone) { uid -> repository.saveTemplate(uid, template) }
    }

    fun archiveTemplate(templateId: String) = performSave { uid -> repository.archiveTemplate(uid, templateId) }

    fun generateReminder(template: FarmActivityTemplate, crop: SessionCrop, onDone: (() -> Unit)? = null) {
        val state = _uiState.value
        val farm = state.farms.firstOrNull { it.id == crop.farmId }
        val session = state.sessions.firstOrNull { it.id == crop.sessionId }
        if (state.ownerUid.isBlank() || farm == null || session == null) {
            _uiState.update { it.copy(error = "The crop's farm or session could not be found.") }
            return
        }
        val plot = state.plots.firstOrNull { it.id == crop.plotId }
        val reminder = runCatching {
            ActivityScheduleEngine.buildReminder(
                ownerUid = state.ownerUid,
                template = template,
                cropId = crop.id,
                cropName = crop.cropName,
                farmId = farm.id,
                farmName = farm.farmName,
                sessionId = session.id,
                sessionName = session.sessionName,
                plotId = plot?.id,
                plotName = plot?.name,
                sowingDateMillis = crop.sowingDateMillis
            )
        }.getOrElse { error ->
            _uiState.update { it.copy(error = error.message ?: "Unable to calculate activity dates.") }
            return
        }
        performSave(onDone) { uid ->
            val id = repository.saveReminder(uid, reminder)
            FarmNotificationScheduler.schedule(getApplication(), id, reminder.title, reminder.notes, reminder.notifyAtMillis)
            id
        }
    }

    fun setReminderStatus(reminder: FarmActivityReminder, status: String) = performSave { uid ->
        repository.saveReminder(uid, reminder.copy(status = status))
        FarmNotificationScheduler.cancel(getApplication(), reminder.id)
    }

    fun saveGiveTake(record: GiveTakeRecord, onDone: (() -> Unit)? = null) = performSave(onDone) { uid ->
        val id = repository.saveGiveTake(uid, record)
        if (record.status == "PENDING" && record.expectedReturnAtMillis > 0L) {
            FarmNotificationScheduler.schedule(getApplication(), "give_$id", "Return ${record.item}", record.personName, record.expectedReturnAtMillis)
        }
        id
    }

    fun setGiveTakeStatus(record: GiveTakeRecord, status: String, returnedQuantity: Double = record.returnedQuantity) = performSave { uid ->
        repository.saveGiveTake(uid, record.copy(status = status, returnedQuantity = returnedQuantity))
        if (status == "RETURNED" || status == "COMPLETED") FarmNotificationScheduler.cancel(getApplication(), "give_${record.id}")
    }

    private fun performSave(onDone: (() -> Unit)? = null, action: suspend (String) -> Any) {
        val uid = _uiState.value.ownerUid
        if (uid.isBlank() || _uiState.value.saving) return
        viewModelScope.launch {
            _uiState.update { it.copy(saving = true, error = null) }
            runCatching { action(uid) }
                .onSuccess { _uiState.update { it.copy(saving = false) }; onDone?.invoke() }
                .onFailure { error -> _uiState.update { it.copy(saving = false, error = error.localizedMessage ?: "Could not save. Check your connection and try again.") } }
        }
    }

    override fun onCleared() {
        auth.removeAuthStateListener(authListener)
        registrations.forEach { it.remove() }
        contextJobs.forEach { it.cancel() }
        plotJobs.values.forEach { it.cancel() }
        super.onCleared()
    }
}
