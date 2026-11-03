package com.example.data.repository

import com.example.data.model.organizer.FarmActivityReminder
import com.example.data.model.organizer.FarmActivityTemplate
import com.example.data.model.organizer.FarmNote
import com.example.data.model.organizer.GiveTakeRecord
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

class FirestoreOrganizerRepository(private val db: FirebaseFirestore) {
    fun observe(
        uid: String,
        onNotes: (List<FarmNote>) -> Unit,
        onReminders: (List<FarmActivityReminder>) -> Unit,
        onGiveTake: (List<GiveTakeRecord>) -> Unit
    ): List<ListenerRegistration> {
        val root = db.collection("users").document(uid)
        val notes = root.collection("farmNotes").addSnapshotListener { snapshot, _ ->
            onNotes(snapshot?.documents.orEmpty().mapNotNull { doc ->
                doc.toObject(FarmNote::class.java)?.copy(id = doc.id)
            }.filterNot { it.archived }.sortedByDescending { it.updatedAtMillis })
        }
        val reminders = root.collection("farmReminders").addSnapshotListener { snapshot, _ ->
            onReminders(snapshot?.documents.orEmpty().mapNotNull { doc ->
                doc.toObject(FarmActivityReminder::class.java)?.copy(id = doc.id)
            }.sortedBy { it.dueAtMillis })
        }
        val records = root.collection("giveTakeRecords").addSnapshotListener { snapshot, _ ->
            onGiveTake(snapshot?.documents.orEmpty().mapNotNull { doc ->
                doc.toObject(GiveTakeRecord::class.java)?.copy(id = doc.id)
            }.sortedByDescending { it.transactionAtMillis })
        }
        return listOfNotNull(notes, reminders, records)
    }

    fun observeTemplates(uid: String): Flow<List<FarmActivityTemplate>> = callbackFlow {
        val registration = db.collection("users").document(uid).collection("farmActivityTemplates")
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                trySend(snapshot?.documents.orEmpty().mapNotNull { doc ->
                    doc.toObject(FarmActivityTemplate::class.java)?.copy(id = doc.id)
                }.filterNot { it.archived }.sortedBy { it.title.lowercase() })
            }
        awaitClose { registration.remove() }
    }

    suspend fun saveNote(uid: String, note: FarmNote): String {
        val collection = db.collection("users").document(uid).collection("farmNotes")
        val ref = if (note.id.isBlank()) collection.document() else collection.document(note.id)
        ref.set(note.copy(id = ref.id, ownerUid = uid, updatedAtMillis = System.currentTimeMillis())).await()
        return ref.id
    }

    suspend fun archiveNote(uid: String, noteId: String) {
        db.collection("users").document(uid).collection("farmNotes").document(noteId)
            .update(mapOf("archived" to true, "updatedAtMillis" to System.currentTimeMillis())).await()
    }

    suspend fun saveReminder(uid: String, reminder: FarmActivityReminder): String {
        val collection = db.collection("users").document(uid).collection("farmReminders")
        val ref = if (reminder.id.isBlank()) collection.document() else collection.document(reminder.id)
        ref.set(reminder.copy(id = ref.id, ownerUid = uid)).await()
        return ref.id
    }

    suspend fun saveTemplate(uid: String, template: FarmActivityTemplate): String {
        val collection = db.collection("users").document(uid).collection("farmActivityTemplates")
        val ref = if (template.id.isBlank()) collection.document() else collection.document(template.id)
        ref.set(template.copy(id = ref.id, ownerUid = uid, updatedAtMillis = System.currentTimeMillis())).await()
        return ref.id
    }

    suspend fun archiveTemplate(uid: String, templateId: String) {
        db.collection("users").document(uid).collection("farmActivityTemplates").document(templateId)
            .update(mapOf("archived" to true, "updatedAtMillis" to System.currentTimeMillis())).await()
    }

    suspend fun saveGiveTake(uid: String, record: GiveTakeRecord): String {
        val collection = db.collection("users").document(uid).collection("giveTakeRecords")
        val ref = if (record.id.isBlank()) collection.document() else collection.document(record.id)
        ref.set(record.copy(id = ref.id, ownerUid = uid)).await()
        return ref.id
    }
}
