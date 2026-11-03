package com.example

import android.app.Application
import android.content.Context
import android.util.Log
import com.google.firebase.FirebaseApp
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreSettings
import com.google.firebase.firestore.PersistentCacheSettings

class SmartKrushiApp : Application() {

    override fun onCreate() {
        super.onCreate()
        ensureFirebaseInitialized(this)
    }

    companion object {
        private const val TAG = "SmartKrushiApp"
        @Volatile
        private var firestoreConfigured = false

        @Synchronized
        fun ensureFirebaseInitialized(context: Context): Boolean {
            return try {
                if (FirebaseApp.getApps(context).isEmpty()) {
                    Log.e(TAG, "Firebase is not configured. Add a valid google-services.json for this app.")
                    return false
                }
                configureFirestoreOfflinePersistence(context)
                true
            } catch (e: Exception) {
                Log.w(TAG, "FirebaseApp initialization check/fallback encountered: ${e.message}")
                false
            }
        }

        @Synchronized
        fun getFirestoreInstance(context: Context): FirebaseFirestore {
            ensureFirebaseInitialized(context)
            return try {
                val dbId = context.getString(R.string.firestore_database_id)
                if (dbId.isNotBlank() && dbId != "(default)") {
                    FirebaseFirestore.getInstance(dbId)
                } else {
                    FirebaseFirestore.getInstance()
                }
            } catch (e: Exception) {
                FirebaseFirestore.getInstance()
            }
        }

        private fun configureFirestoreOfflinePersistence(context: Context) {
            if (firestoreConfigured) return
            try {
                val db = try {
                    val dbId = context.getString(R.string.firestore_database_id)
                    if (dbId.isNotBlank() && dbId != "(default)") {
                        FirebaseFirestore.getInstance(dbId)
                    } else {
                        FirebaseFirestore.getInstance()
                    }
                } catch (e: Exception) {
                    FirebaseFirestore.getInstance()
                }

                // Use PersistentCacheSettings exclusively (do not combine with deprecated setPersistenceEnabled
                // on the same Builder, which throws IllegalStateException in Firestore SDK).
                val settings = FirebaseFirestoreSettings.Builder(db.firestoreSettings)
                    .setLocalCacheSettings(PersistentCacheSettings.newBuilder().build())
                    .build()
                db.firestoreSettings = settings
                firestoreConfigured = true
                Log.i(TAG, "Firestore offline persistence enabled via PersistentCacheSettings")
            } catch (e: Exception) {
                Log.w(TAG, "Firestore settings already applied or unavailable in test environment: ${e.message}")
            }
        }
    }
}
