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
        private const val EXPECTED_PROJECT_ID = "gen-lang-client-0975419084"
        private const val EXPECTED_APP_ID = "1:364054866398:android:1451683c4ce150233a554f"
        private const val EXPECTED_API_KEY = "AIzaSyAJvMzrdVGeWiVEmXS1f23m3aewY71vPew"
        private const val EXPECTED_STORAGE_BUCKET = "gen-lang-client-0975419084.firebasestorage.app"
        private const val EXPECTED_GCM_SENDER_ID = "364054866398"

        @Volatile
        private var firestoreConfigured = false

        private fun buildValidOptions(): FirebaseOptions {
            return FirebaseOptions.Builder()
                .setProjectId(EXPECTED_PROJECT_ID)
                .setApplicationId(EXPECTED_APP_ID)
                .setApiKey(EXPECTED_API_KEY)
                .setStorageBucket(EXPECTED_STORAGE_BUCKET)
                .setGcmSenderId(EXPECTED_GCM_SENDER_ID)
                .build()
        }

        @Synchronized
        fun ensureFirebaseInitialized(context: Context): Boolean {
            return try {
                val appContext = context.applicationContext ?: context
                val existingApps = FirebaseApp.getApps(appContext)
                if (existingApps.isEmpty()) {
                    val initializedApp = FirebaseApp.initializeApp(appContext)
                    if (initializedApp == null || initializedApp.options.apiKey != EXPECTED_API_KEY) {
                        if (initializedApp != null) {
                            Log.w(TAG, "FirebaseApp initialized with unexpected API key (${initializedApp.options.apiKey.take(10)}...); replacing with valid FirebaseOptions.")
                            runCatching { initializedApp.delete() }
                        }
                        FirebaseApp.initializeApp(appContext, buildValidOptions())
                        firestoreConfigured = false
                        Log.i(TAG, "FirebaseApp initialized via explicit FirebaseOptions.")
                    }
                } else {
                    val defaultApp = runCatching { FirebaseApp.getInstance() }.getOrNull() ?: existingApps.first()
                    if (defaultApp.options.apiKey.isBlank() || defaultApp.options.apiKey != EXPECTED_API_KEY) {
                        Log.w(TAG, "Existing FirebaseApp has invalid/dummy API key (${defaultApp.options.apiKey.take(10)}...); re-initializing [DEFAULT] with valid FirebaseOptions.")
                        runCatching { defaultApp.delete() }
                        FirebaseApp.initializeApp(appContext, buildValidOptions())
                        firestoreConfigured = false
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

        data class FirebaseDiagnosticSnapshot(
            val isInitialized: Boolean,
            val appName: String,
            val projectId: String,
            val apiKeyPrefix: String,
            val fullApiKeyMatchesExpected: Boolean,
            val projectIdMatchesExpected: Boolean,
            val applicationId: String,
            val storageBucket: String,
            val gcmSenderId: String,
            val packageName: String,
            val firestoreDatabaseId: String,
            val persistenceConfigured: Boolean,
            val expectedProjectId: String = EXPECTED_PROJECT_ID,
            val expectedApiKeyPrefix: String = "${EXPECTED_API_KEY.take(10)}...${EXPECTED_API_KEY.takeLast(4)}"
        ) {
            val isProductionCredentialsVerified: Boolean
                get() = isInitialized && fullApiKeyMatchesExpected && projectIdMatchesExpected
        }

        fun getDiagnosticSnapshot(context: Context): FirebaseDiagnosticSnapshot {
            ensureFirebaseInitialized(context)
            val appContext = context.applicationContext ?: context
            val defaultApp = runCatching { FirebaseApp.getInstance() }.getOrNull()
                ?: FirebaseApp.getApps(appContext).firstOrNull()
            val options = defaultApp?.options
            val rawApiKey = options?.apiKey.orEmpty()
            val maskedApiKey = when {
                rawApiKey.length >= 14 -> "${rawApiKey.take(10)}...${rawApiKey.takeLast(4)}"
                rawApiKey.isNotBlank() -> "${rawApiKey.take(6)}..."
                else -> "MISSING"
            }
            val actualProjectId = options?.projectId.orEmpty().ifBlank { "MISSING" }
            val dbId = runCatching {
                context.getString(R.string.firestore_database_id).ifBlank { "(default)" }
            }.getOrDefault("(default)")

            return FirebaseDiagnosticSnapshot(
                isInitialized = defaultApp != null,
                appName = defaultApp?.name ?: "UNINITIALIZED",
                projectId = actualProjectId,
                apiKeyPrefix = maskedApiKey,
                fullApiKeyMatchesExpected = rawApiKey == EXPECTED_API_KEY,
                projectIdMatchesExpected = actualProjectId == EXPECTED_PROJECT_ID,
                applicationId = options?.applicationId.orEmpty().ifBlank { "MISSING" },
                storageBucket = options?.storageBucket.orEmpty().ifBlank { "MISSING" },
                gcmSenderId = options?.gcmSenderId.orEmpty().ifBlank { "MISSING" },
                packageName = appContext.packageName,
                firestoreDatabaseId = dbId,
                persistenceConfigured = firestoreConfigured
            )
        }
    }
}
