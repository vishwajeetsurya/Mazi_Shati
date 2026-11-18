package com.example

import android.app.Application
import android.content.Context
import android.util.Log
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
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
                val appContext = context.applicationContext ?: context
                if (FirebaseApp.getApps(appContext).isEmpty()) {
                    val initializedApp = FirebaseApp.initializeApp(appContext)
                    if (initializedApp == null) {
                        val options = FirebaseOptions.Builder()
                            .setProjectId("gen-lang-client-0975419084")
                            .setApplicationId("1:364054866398:android:1451683c4ce150233a554f")
                            .setApiKey("AIzaSyAJvMzrdVGeWiVEmXS1f23m3aewY71vPew")
                            .setStorageBucket("gen-lang-client-0975419084.firebasestorage.app")
                            .setGcmSenderId("364054866398")
                            .build()
                        FirebaseApp.initializeApp(appContext, options)
                        Log.i(TAG, "FirebaseApp initialized via explicit FirebaseOptions fallback.")
                    }
                }
                configureFirestoreOfflinePersistence(appContext)
                true
            } catch (e: Exception) {
                Log.e(TAG, "FirebaseApp initialization failed: ${e.message}", e)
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
