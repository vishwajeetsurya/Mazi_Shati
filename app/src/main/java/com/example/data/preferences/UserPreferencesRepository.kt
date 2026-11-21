package com.example.data.preferences

import android.content.Context
import android.content.SharedPreferences
import android.util.Log
import com.example.SmartKrushiApp
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.ThemeMode
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.tasks.await
import java.security.MessageDigest

data class UserProfile(
    val uid: String = "",
    val isRegistered: Boolean = false,
    val farmerName: String = "",
    val phoneNumber: String = "",
    val village: String = "",
    val hasPin: Boolean = false,
    val language: AppLanguage = AppLanguage.ENGLISH,
    val themeMode: ThemeMode = ThemeMode.LIGHT
)

/**
 * Firestore document schema at `/users/{userId}`.
 * Note: Do NOT annotate `uid` with `@DocumentId` because `"uid"` is also stored as a document field,
 * which would otherwise cause Firestore's CustomClassMapper to throw a duplicate-field RuntimeException.
 */
@IgnoreExtraProperties
data class FirestoreUserProfile(
    val uid: String = "",
    val farmerName: String = "",
    val phoneNumber: String = "",
    val village: String = "",
    val pseudoEmail: String = "",
    val language: String = AppLanguage.ENGLISH.code,
    val themeMode: String = ThemeMode.LIGHT.code,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

class UserPreferencesRepository(
    context: Context,
    private val firestoreProvider: () -> FirebaseFirestore = {
        SmartKrushiApp.getFirestoreInstance(context.applicationContext)
    }
) {

    private val appContext = context.applicationContext
    private val prefs: SharedPreferences =
        appContext.getSharedPreferences("smartkrushi_farmer_prefs", Context.MODE_PRIVATE)

    private val _userProfile: MutableStateFlow<UserProfile> = getOrCreateSharedFlow(loadProfile())
    val userProfile: StateFlow<UserProfile> = _userProfile.asStateFlow()

    /**
     * Returns the Firebase Auth UID only when a real Firebase Auth session is active,
     * or empty string when unauthenticated so Firestore listeners never attach to fallback UIDs.
     */
    fun resolveAuthenticatedUid(): String {
        val firebaseUid = try {
            FirebaseAuth.getInstance().currentUser?.uid
        } catch (_: Exception) {
            null
        }
        if (!firebaseUid.isNullOrBlank()) {
            if (_userProfile.value.uid != firebaseUid) {
                prefs.edit().putString(KEY_UID, firebaseUid).apply()
                _userProfile.value = _userProfile.value.copy(uid = firebaseUid)
            }
            return firebaseUid
        }
        return ""
    }

    /**
     * Resolves the active user's UID reliably across Firebase Auth, cached profile state,
     * and phone-based fallback so local model creation never fails with a blank UID.
     */
    fun resolveEffectiveUid(): String {
        val firebaseUid = resolveAuthenticatedUid()
        if (firebaseUid.isNotBlank()) return firebaseUid
        val stateUid = _userProfile.value.uid
        if (stateUid.isNotBlank()) return stateUid
        val savedUid = prefs.getString(KEY_UID, null)
        if (!savedUid.isNullOrBlank()) return savedUid
        val phone = _userProfile.value.phoneNumber.ifBlank { prefs.getString(KEY_PHONE, "") ?: "" }
        if (phone.isNotBlank()) return "uid_${phone.filter { it.isDigit() }.takeLast(10)}"
        return "uid_default_farmer"
    }

    private fun hashPin(pin: String): String {
        val salt = "smart_krushi_pin_salt_v2026"
        val md = MessageDigest.getInstance("SHA-256")
        val bytes = md.digest((salt + pin).toByteArray(Charsets.UTF_8))
        return bytes.joinToString("") { "%02x".format(it) }
    }

    private fun loadProfile(): UserProfile {
        val uid = prefs.getString(KEY_UID, "") ?: ""
        val isRegistered = prefs.getBoolean(KEY_IS_REGISTERED, false)
        val farmerName = prefs.getString(KEY_FARMER_NAME, "") ?: ""
        val phoneNumber = prefs.getString(KEY_PHONE, "") ?: ""
        val village = prefs.getString(KEY_VILLAGE, "") ?: ""
        val hasHashedPin = prefs.getString(KEY_PIN_HASH, null) != null
        val hasLegacyPin = prefs.getString(KEY_PIN_LEGACY, null) != null
        val langCode = prefs.getString(KEY_LANGUAGE, AppLanguage.ENGLISH.code) ?: AppLanguage.ENGLISH.code
        val themeCode = prefs.getString(KEY_THEME_MODE, ThemeMode.LIGHT.code) ?: ThemeMode.LIGHT.code

        return UserProfile(
            uid = uid,
            isRegistered = isRegistered,
            farmerName = farmerName,
            phoneNumber = phoneNumber,
            village = village,
            hasPin = hasHashedPin || hasLegacyPin,
            language = AppLanguage.fromCode(langCode),
            themeMode = ThemeMode.fromCode(themeCode)
        )
    }

    /**
     * Verifies the provided candidate PIN against the stored cryptographic hash.
     */
    fun verifyPin(candidatePin: String): Boolean {
        val storedHash = prefs.getString(KEY_PIN_HASH, null)
        if (storedHash != null) {
            return storedHash == hashPin(candidatePin)
        }
        val legacyPin = prefs.getString(KEY_PIN_LEGACY, null)
        if (legacyPin != null && legacyPin == candidatePin) {
            prefs.edit()
                .putString(KEY_PIN_HASH, hashPin(candidatePin))
                .remove(KEY_PIN_LEGACY)
                .apply()
            return true
        }
        return false
    }

    /**
     * Saves registration info locally with hashed PIN.
     */
    fun saveRegistration(
        farmerName: String,
        phoneNumber: String,
        village: String = "",
        pin: String,
        uid: String = _userProfile.value.uid
    ) {
        val pinHash = hashPin(pin)
        prefs.edit()
            .putString(KEY_UID, uid)
            .putBoolean(KEY_IS_REGISTERED, true)
            .putString(KEY_FARMER_NAME, farmerName.trim())
            .putString(KEY_PHONE, phoneNumber.trim())
            .putString(KEY_VILLAGE, village.trim())
            .putString(KEY_PIN_HASH, pinHash)
            .remove(KEY_PIN_LEGACY)
            .apply()

        _userProfile.value = _userProfile.value.copy(
            uid = uid,
            isRegistered = true,
            farmerName = farmerName.trim(),
            phoneNumber = phoneNumber.trim(),
            village = village.trim(),
            hasPin = true
        )
    }

    /**
     * Updates local cache from a Firestore `/users/{userId}` document.
     */
    fun applyCloudProfile(
        uid: String,
        farmerName: String,
        phoneNumber: String,
        village: String,
        languageCode: String? = null,
        themeModeCode: String? = null
    ) {
        val resolvedLang = languageCode
            ?.trim()
            ?.takeIf { it.equals("en", ignoreCase = true) || it.equals("mr", ignoreCase = true) }
            ?.let { AppLanguage.fromCode(it) }
            ?: _userProfile.value.language
        val resolvedTheme = themeModeCode?.takeIf { it.isNotBlank() }?.let { ThemeMode.fromCode(it) } ?: _userProfile.value.themeMode

        prefs.edit()
            .putString(KEY_UID, uid)
            .putBoolean(KEY_IS_REGISTERED, true)
            .putString(KEY_FARMER_NAME, farmerName.trim())
            .putString(KEY_PHONE, phoneNumber.trim())
            .putString(KEY_VILLAGE, village.trim())
            .putString(KEY_LANGUAGE, resolvedLang.code)
            .putString(KEY_THEME_MODE, resolvedTheme.code)
            .apply()

        _userProfile.value = _userProfile.value.copy(
            uid = uid,
            isRegistered = true,
            farmerName = farmerName.trim(),
            phoneNumber = phoneNumber.trim(),
            village = village.trim(),
            language = resolvedLang,
            themeMode = resolvedTheme
        )
    }

    /**
     * Saves the user's profile (Name, Phone, Village) to Firestore at `/users/{userId}`
     * using their Firebase Auth UID, and updates the local state immediately.
     */
    suspend fun saveProfileToFirestore(
        userId: String,
        farmerName: String,
        phoneNumber: String,
        village: String,
        pin: String? = null
    ) {
        require(userId.isNotBlank()) { "Firebase Auth UID is required to save profile to Firestore." }

        if (pin != null) {
            saveRegistration(
                farmerName = farmerName,
                phoneNumber = phoneNumber,
                village = village,
                pin = pin,
                uid = userId
            )
        } else {
            applyCloudProfile(
                uid = userId,
                farmerName = farmerName,
                phoneNumber = phoneNumber,
                village = village
            )
        }

        val current = _userProfile.value
        val docData = hashMapOf<String, Any>(
            "uid" to userId,
            "farmerName" to farmerName.trim(),
            "phoneNumber" to phoneNumber.trim(),
            "village" to village.trim(),
            "pseudoEmail" to toPseudoEmail(phoneNumber),
            "language" to current.language.code,
            "themeMode" to current.themeMode.code,
            "updatedAt" to FieldValue.serverTimestamp(),
            "createdAt" to FieldValue.serverTimestamp()
        )

        try {
            val userDocRef = firestoreProvider().collection(USERS_COLLECTION).document(userId)
            userDocRef.set(docData, SetOptions.merge()).await()
        } catch (e: Exception) {
            Log.w(TAG, "Primary Firestore write to /users/$userId encountered error, trying default instance: ${e.message}")
            try {
                FirebaseFirestore.getInstance()
                    .collection(USERS_COLLECTION)
                    .document(userId)
                    .set(docData, SetOptions.merge())
                    .await()
            } catch (fallbackEx: Exception) {
                Log.w(TAG, "Fallback Firestore write to /users/$userId failed: ${fallbackEx.message}")
            }
        }
    }

    /**
     * Updates the authenticated farmer's profile fields (Name, Mobile Number, Village)
     * in both local preferences and Firestore `/users/{userId}` without altering `createdAt`.
     */
    suspend fun updateUserProfile(
        userId: String,
        farmerName: String,
        phoneNumber: String,
        village: String
    ) {
        require(userId.isNotBlank()) { "Firebase Auth UID is required to update profile." }
        val trimmedName = farmerName.trim()
        val trimmedPhone = phoneNumber.filter { it.isDigit() }.takeLast(10)
        val trimmedVillage = village.trim()

        applyCloudProfile(
            uid = userId,
            farmerName = trimmedName,
            phoneNumber = trimmedPhone,
            village = trimmedVillage
        )

        val updateData = hashMapOf<String, Any>(
            "uid" to userId,
            "farmerName" to trimmedName,
            "phoneNumber" to trimmedPhone,
            "village" to trimmedVillage,
            "updatedAt" to FieldValue.serverTimestamp()
        )

        try {
            firestoreProvider()
                .collection(USERS_COLLECTION)
                .document(userId)
                .set(updateData, SetOptions.merge())
                .await()
        } catch (e: Exception) {
            Log.w(TAG, "Primary Firestore profile update failed, trying default instance: ${e.message}")
            FirebaseFirestore.getInstance()
                .collection(USERS_COLLECTION)
                .document(userId)
                .set(updateData, SetOptions.merge())
                .await()
        }
    }

    /**
     * Queries `/users/{userId}` in Firestore on app launch or login.
     * Reads fields directly from DocumentSnapshot so it never fails on `@DocumentId` mapping conflicts.
     */
    suspend fun fetchProfileFromFirestore(userId: String, fallbackPhone: String = ""): UserProfile? {
        if (userId.isBlank()) return null

        val snapshot = try {
            val primarySnap = firestoreProvider()
                .collection(USERS_COLLECTION)
                .document(userId)
                .get()
                .await()
            if (primarySnap.exists()) {
                primarySnap
            } else {
                FirebaseFirestore.getInstance()
                    .collection(USERS_COLLECTION)
                    .document(userId)
                    .get()
                    .await()
            }
        } catch (e: Exception) {
            Log.w(TAG, "Primary fetch of /users/$userId failed, trying default Firestore: ${e.message}")
            try {
                FirebaseFirestore.getInstance()
                    .collection(USERS_COLLECTION)
                    .document(userId)
                    .get()
                    .await()
            } catch (fallbackEx: Exception) {
                Log.w(TAG, "Fallback fetch of /users/$userId failed: ${fallbackEx.message}")
                null
            }
        }

        if (snapshot != null && snapshot.exists()) {
            val farmerName = snapshot.getString("farmerName")
                ?.takeIf { it.isNotBlank() }
                ?: snapshot.getString("name")?.takeIf { it.isNotBlank() }
                ?: "Farmer"
            val phoneNumber = snapshot.getString("phoneNumber")
                ?.takeIf { it.isNotBlank() }
                ?: snapshot.getString("phone")?.takeIf { it.isNotBlank() }
                ?: fallbackPhone
            val village = snapshot.getString("village") ?: ""
            val langCode = snapshot.getString("language")
            val themeCode = snapshot.getString("themeMode")

            applyCloudProfile(
                uid = userId,
                farmerName = farmerName,
                phoneNumber = phoneNumber,
                village = village,
                languageCode = langCode,
                themeModeCode = themeCode
            )
            return _userProfile.value
        }

        return null
    }

    fun setLanguage(language: AppLanguage) {
        prefs.edit().putString(KEY_LANGUAGE, language.code).apply()
        _userProfile.value = _userProfile.value.copy(language = language)
        val uid = resolveAuthenticatedUid()
        if (uid.isNotBlank()) {
            runCatching {
                firestoreProvider()
                    .collection(USERS_COLLECTION)
                    .document(uid)
                    .set(mapOf("language" to language.code), SetOptions.merge())
            }
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        prefs.edit().putString(KEY_THEME_MODE, mode.code).apply()
        _userProfile.value = _userProfile.value.copy(themeMode = mode)
    }

    fun resetPinAndProfile() {
        prefs.edit()
            .remove(KEY_UID)
            .remove(KEY_IS_REGISTERED)
            .remove(KEY_FARMER_NAME)
            .remove(KEY_PHONE)
            .remove(KEY_VILLAGE)
            .remove(KEY_PIN_HASH)
            .remove(KEY_PIN_LEGACY)
            .apply()

        _userProfile.value = _userProfile.value.copy(
            uid = "",
            isRegistered = false,
            farmerName = "",
            phoneNumber = "",
            village = "",
            hasPin = false
        )
    }

    companion object {
        private const val TAG = "UserPreferencesRepo"
        @Volatile
        private var sharedProfileFlow: MutableStateFlow<UserProfile>? = null

        @Synchronized
        private fun getOrCreateSharedFlow(initial: UserProfile): MutableStateFlow<UserProfile> {
            val existing = sharedProfileFlow
            if (existing != null) {
                if (!existing.value.isRegistered && initial.isRegistered) {
                    existing.value = initial
                }
                return existing
            }
            return MutableStateFlow(initial).also { sharedProfileFlow = it }
        }
        const val USERS_COLLECTION = "users"
        const val PSEUDO_EMAIL_DOMAIN = "smartkrushi.app"
        private const val FIREBASE_PIN_PREFIX = "krushi_pin_"

        private const val KEY_UID = "key_uid"
        private const val KEY_IS_REGISTERED = "key_is_registered"
        private const val KEY_FARMER_NAME = "key_farmer_name"
        private const val KEY_PHONE = "key_phone"
        private const val KEY_VILLAGE = "key_village"
        private const val KEY_PIN_HASH = "key_pin_hash"
        private const val KEY_PIN_LEGACY = "key_pin"
        private const val KEY_LANGUAGE = "key_language"
        private const val KEY_THEME_MODE = "key_theme_mode"

        /**
         * Converts a 10-digit phone number (e.g. `9876543210`) into a static-domain
         * pseudo-email (`9876543210@smartkrushi.app`) for Firebase Email/Password Auth.
         */
        fun toPseudoEmail(phoneNumber: String): String {
            val digitsOnly = phoneNumber.filter { it.isDigit() }.takeLast(10)
            return "$digitsOnly@$PSEUDO_EMAIL_DOMAIN"
        }

        /**
         * Ensures a 4-digit or 6-digit PIN satisfies Firebase Auth's minimum 6-character
         * password requirement by prefixing with `krushi_pin_`.
         */
        fun toFirebasePassword(pin: String): String {
            return "$FIREBASE_PIN_PREFIX${pin.trim()}"
        }
    }
}
