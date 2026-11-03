package com.example.ui.auth

import android.app.Application
import android.util.Log
import androidx.annotation.StringRes
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.R
import com.example.SmartKrushiApp
import com.example.data.preferences.UserPreferencesRepository
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.AppStrings
import com.example.ui.i18n.ThemeMode
import com.example.ui.i18n.getAppStrings
import com.google.firebase.auth.AuthResult
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.UserProfileChangeRequest
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

enum class AuthTab {
    LOGIN,
    REGISTER
}

data class AuthUiState(
    val selectedTab: AuthTab = AuthTab.LOGIN,
    val isRegistered: Boolean = false,
    val isLoading: Boolean = false,
    // Registration Fields
    val regFarmerNameInput: String = "",
    val regPhoneInput: String = "",
    val regVillageInput: String = "",
    val regPinInput: String = "",
    val regConfirmPinInput: String = "",
    // Field-level Validation Error Resource IDs (Localization via R.string.*)
    @StringRes val regFarmerNameErrorRes: Int? = null,
    @StringRes val regPhoneErrorRes: Int? = null,
    @StringRes val regPinErrorRes: Int? = null,
    @StringRes val regConfirmPinErrorRes: Int? = null,
    // Login Fields
    val loginPhoneInput: String = "",
    val loginPinInput: String = "",
    @StringRes val loginPhoneErrorRes: Int? = null,
    @StringRes val loginPinErrorRes: Int? = null,
    // Registered farmer profile info from Firestore / preferences
    val registeredFarmerName: String = "",
    val registeredPhone: String = "",
    val registeredVillage: String = "",
    // Feedback and State (Resource IDs + optional dynamic error string from Firebase)
    @StringRes val errorMessageRes: Int? = null,
    val errorMessage: String? = null,
    @StringRes val successMessageRes: Int? = null,
    val successMessage: String? = null,
    val isAuthenticated: Boolean = false,
    val showResetDialog: Boolean = false,
    val language: AppLanguage = AppLanguage.ENGLISH,
    val themeMode: ThemeMode = ThemeMode.LIGHT
) {
    val strings: AppStrings
        get() = getAppStrings(language)
}

class AuthViewModel(application: Application) : AndroidViewModel(application) {

    init {
        SmartKrushiApp.ensureFirebaseInitialized(application)
    }

    private val repository = UserPreferencesRepository(application)
    private val firebaseAuth: FirebaseAuth by lazy {
        SmartKrushiApp.ensureFirebaseInitialized(application)
        FirebaseAuth.getInstance()
    }

    private val _uiState = MutableStateFlow(AuthUiState())
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    init {
        repository.userProfile.onEach { profile ->
            _uiState.update { current ->
                val defaultTab = if (profile.isRegistered) AuthTab.LOGIN else AuthTab.LOGIN
                current.copy(
                    selectedTab = if (current.regFarmerNameInput.isEmpty() && current.loginPinInput.isEmpty() && !current.isRegistered && profile.isRegistered) {
                        defaultTab
                    } else {
                        current.selectedTab
                    },
                    isRegistered = profile.isRegistered,
                    registeredFarmerName = profile.farmerName,
                    registeredPhone = profile.phoneNumber,
                    registeredVillage = profile.village,
                    loginPhoneInput = if (current.loginPhoneInput.isEmpty() && profile.phoneNumber.isNotEmpty()) {
                        profile.phoneNumber
                    } else {
                        current.loginPhoneInput
                    },
                    language = profile.language,
                    themeMode = profile.themeMode
                )
            }
        }.launchIn(viewModelScope)

        // App Launch Check: If a Firebase user session is active, query `/users/{userId}`.
        // If the document exists (or Firebase Auth session is active), load profile and route to dashboard.
        checkExistingSessionAndLoadProfile()
    }

    /**
     * Queries `/users/{userId}` on app launch.
     * Even if app data was cleared or Firestore document needs recovery from FirebaseAuth displayName,
     * restores local state and routes directly to Dashboard.
     */
    fun checkExistingSessionAndLoadProfile() {
        val currentUser = try {
            firebaseAuth.currentUser
        } catch (e: Exception) {
            null
        } ?: return

        val emailPhone = currentUser.email
            ?.substringBefore("@")
            ?.filter { it.isDigit() }
            ?.takeLast(10)
            .orEmpty()

        _uiState.update { it.copy(isLoading = true) }
        viewModelScope.launch {
            val cloudProfile = repository.fetchProfileFromFirestore(
                userId = currentUser.uid,
                fallbackPhone = emailPhone
            )
            if (cloudProfile != null) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        isRegistered = true,
                        isAuthenticated = true,
                        registeredFarmerName = cloudProfile.farmerName,
                        registeredPhone = cloudProfile.phoneNumber.ifBlank { emailPhone },
                        registeredVillage = cloudProfile.village,
                        errorMessageRes = null,
                        errorMessage = null
                    )
                }
            } else {
                // Recover from FirebaseAuth displayName ("Name|Village") if Firestore doc wasn't found yet
                val displayParts = currentUser.displayName?.split("|") ?: emptyList()
                val recoveredName = displayParts.getOrNull(0)?.takeIf { it.isNotBlank() } ?: "Farmer"
                val recoveredVillage = displayParts.getOrNull(1)?.takeIf { it.isNotBlank() } ?: ""
                repository.applyCloudProfile(
                    uid = currentUser.uid,
                    farmerName = recoveredName,
                    phoneNumber = emailPhone,
                    village = recoveredVillage
                )
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        isRegistered = true,
                        isAuthenticated = true,
                        registeredFarmerName = recoveredName,
                        registeredPhone = emailPhone,
                        registeredVillage = recoveredVillage,
                        errorMessageRes = null,
                        errorMessage = null
                    )
                }
            }
        }
    }

    fun selectTab(tab: AuthTab) {
        _uiState.update {
            it.copy(
                selectedTab = tab,
                errorMessageRes = null,
                errorMessage = null,
                successMessageRes = null,
                successMessage = null,
                regFarmerNameErrorRes = null,
                regPhoneErrorRes = null,
                regPinErrorRes = null,
                regConfirmPinErrorRes = null,
                loginPhoneErrorRes = null,
                loginPinErrorRes = null
            )
        }
    }

    // --- Registration input handlers ---
    fun onRegFarmerNameChange(name: String) {
        _uiState.update {
            it.copy(
                regFarmerNameInput = name,
                regFarmerNameErrorRes = null,
                errorMessageRes = null,
                errorMessage = null
            )
        }
    }

    fun onRegPhoneChange(phone: String) {
        val filtered = phone.filter { it.isDigit() }.take(10)
        _uiState.update {
            it.copy(
                regPhoneInput = filtered,
                regPhoneErrorRes = null,
                errorMessageRes = null,
                errorMessage = null
            )
        }
    }

    fun onRegVillageChange(village: String) {
        _uiState.update {
            it.copy(
                regVillageInput = village,
                errorMessageRes = null,
                errorMessage = null
            )
        }
    }

    fun onRegPinChange(pin: String) {
        val filtered = pin.filter { it.isDigit() }.take(6)
        _uiState.update {
            it.copy(
                regPinInput = filtered,
                regPinErrorRes = null,
                errorMessageRes = null,
                errorMessage = null
            )
        }
    }

    fun onRegConfirmPinChange(pin: String) {
        val filtered = pin.filter { it.isDigit() }.take(6)
        _uiState.update {
            it.copy(
                regConfirmPinInput = filtered,
                regConfirmPinErrorRes = null,
                errorMessageRes = null,
                errorMessage = null
            )
        }
    }

    /**
     * Registration Flow (Pseudo-Email Workaround + Firestore `/users/{userId}` Migration):
     * 1. Validates Name, 10-digit Phone, and 4-to-6 digit PIN.
     * 2. Converts Phone (`9876543210`) -> Pseudo-Email (`9876543210@smartkrushi.app`).
     * 3. Converts PIN to a Firebase-compliant >=6 char password (`toFirebasePassword(pin)`).
     * 4. Registers with Firebase `createUserWithEmailAndPassword(pseudoEmail, firebasePassword)`.
     * 5. If mobile number is already registered (`FirebaseAuthUserCollisionException`), shows a clear
     *    "This mobile number is already registered. Please log in with your PIN." message and pre-fills login phone.
     * 6. Saves User Profile (Name, Phone, Village) to both Firebase Auth `displayName` and Firestore `/users/{userId}`.
     */
    fun onRegisterSubmit() {
        val current = _uiState.value
        if (current.isLoading) return

        val name = current.regFarmerNameInput.trim()
        val phone = current.regPhoneInput.trim()
        val village = current.regVillageInput.trim()
        val pin = current.regPinInput.trim()
        val confirmPin = current.regConfirmPinInput.trim()

        var hasError = false
        var nameErrRes: Int? = null
        var phoneErrRes: Int? = null
        var pinErrRes: Int? = null
        var confirmPinErrRes: Int? = null

        if (name.isEmpty()) {
            nameErrRes = R.string.err_enter_full_name
            hasError = true
        }

        if (phone.length != 10) {
            phoneErrRes = R.string.err_invalid_phone
            hasError = true
        }

        if (pin.length !in 4..6) {
            pinErrRes = R.string.err_invalid_pin
            hasError = true
        }

        if (confirmPin.isEmpty() || confirmPin != pin) {
            confirmPinErrRes = R.string.err_pin_mismatch
            hasError = true
        }

        if (hasError) {
            _uiState.update {
                it.copy(
                    regFarmerNameErrorRes = nameErrRes,
                    regPhoneErrorRes = phoneErrRes,
                    regPinErrorRes = pinErrRes,
                    regConfirmPinErrorRes = confirmPinErrRes,
                    errorMessageRes = R.string.err_fill_all_fields
                )
            }
            return
        }

        val pseudoEmail = UserPreferencesRepository.toPseudoEmail(phone)
        val firebasePassword = UserPreferencesRepository.toFirebasePassword(pin)

        _uiState.update { it.copy(isLoading = true, errorMessageRes = null, errorMessage = null) }
        viewModelScope.launch {
            try {
                // 1. Register using Firebase Email/Password Auth with pseudo-email and derived PIN password
                val authResult = firebaseAuth
                    .createUserWithEmailAndPassword(pseudoEmail, firebasePassword)
                    .await()

                val user = authResult.user ?: firebaseAuth.currentUser
                val uid = user?.uid
                    ?: throw IllegalStateException("Firebase Auth UID unavailable after registration.")

                // 2. Also store Name|Village in FirebaseAuth displayName as an instant cloud backup
                try {
                    val profileUpdates = UserProfileChangeRequest.Builder()
                        .setDisplayName("$name|$village")
                        .build()
                    user.updateProfile(profileUpdates).await()
                } catch (e: Exception) {
                    Log.w(TAG, "Optional displayName update skipped: ${e.message}")
                }

                // 3. Save profile (Name, Phone, Village) to Firestore `/users/{userId}` and local cache
                repository.saveProfileToFirestore(
                    userId = uid,
                    farmerName = name,
                    phoneNumber = phone,
                    village = village,
                    pin = pin
                )

                _uiState.update {
                    it.copy(
                        isLoading = false,
                        isRegistered = true,
                        isAuthenticated = true,
                        registeredFarmerName = name,
                        registeredPhone = phone,
                        registeredVillage = village,
                        regPinInput = "",
                        regConfirmPinInput = "",
                        loginPinInput = "",
                        errorMessageRes = null,
                        errorMessage = null,
                        successMessageRes = R.string.msg_registration_success
                    )
                }
            } catch (e: FirebaseAuthUserCollisionException) {
                Log.w(TAG, "Mobile number $phone ($pseudoEmail) is already registered in Firebase Auth", e)
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        regPhoneErrorRes = R.string.err_phone_already_registered,
                        errorMessageRes = R.string.err_phone_already_registered,
                        errorMessage = null,
                        loginPhoneInput = phone
                    )
                }
            } catch (e: Exception) {
                val isAlreadyInUse = e.message?.contains("already in use", ignoreCase = true) == true ||
                    e.message?.contains("EMAIL_EXISTS", ignoreCase = true) == true
                if (isAlreadyInUse) {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            regPhoneErrorRes = R.string.err_phone_already_registered,
                            errorMessageRes = R.string.err_phone_already_registered,
                            errorMessage = null,
                            loginPhoneInput = phone
                        )
                    }
                } else {
                    Log.e(TAG, "Firebase pseudo-email registration failed for $pseudoEmail", e)
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessageRes = R.string.err_auth_failed,
                            errorMessage = e.localizedMessage
                        )
                    }
                }
            }
        }
    }

    // --- Login input handlers ---
    fun onLoginPhoneChange(phone: String) {
        val filtered = phone.filter { it.isDigit() }.take(10)
        _uiState.update {
            it.copy(
                loginPhoneInput = filtered,
                loginPhoneErrorRes = null,
                errorMessageRes = null,
                errorMessage = null
            )
        }
    }

    fun onLoginPinChange(pin: String) {
        val filtered = pin.filter { it.isDigit() }.take(6)
        _uiState.update {
            it.copy(
                loginPinInput = filtered,
                loginPinErrorRes = null,
                errorMessageRes = null,
                errorMessage = null
            )
        }
    }

    /**
     * Attempts sign-in using `toFirebasePassword(pin)` first, and if the user previously registered
     * before prefixing (with a raw 6-digit PIN), automatically falls back to raw `pin`.
     */
    private suspend fun signInWithPinFallback(pseudoEmail: String, rawPin: String): AuthResult {
        val prefixedPassword = UserPreferencesRepository.toFirebasePassword(rawPin)
        return try {
            firebaseAuth.signInWithEmailAndPassword(pseudoEmail, prefixedPassword).await()
        } catch (e: FirebaseAuthInvalidCredentialsException) {
            if (rawPin.length >= 6) {
                // Fallback for accounts registered with raw 6-digit PIN
                firebaseAuth.signInWithEmailAndPassword(pseudoEmail, rawPin).await()
            } else {
                throw e
            }
        }
    }

    /**
     * Login Flow (Pseudo-Email Workaround + Firestore `/users/{userId}` Lookup & Auto-Recovery):
     * 1. Converts Phone (`9876543210`) -> Pseudo-Email (`9876543210@smartkrushi.app`).
     * 2. Authenticates via Firebase `signInWithPinFallback(pseudoEmail, pin)`.
     * 3. Queries `/users/{userId}` in Firestore.
     * 4. Even if app data was cleared and `/users/{userId}` was missing or unreachable, recovers
     *    profile from FirebaseAuth `displayName` or phone number, repairs `/users/{userId}` in Firestore,
     *    and routes directly to the Dashboard (NEVER falsely says "No account found" once Firebase Auth succeeds).
     */
    fun onLoginSubmit() {
        val current = _uiState.value
        if (current.isLoading) return

        val phone = current.loginPhoneInput.trim()
        val pin = current.loginPinInput.trim()

        var hasError = false
        var phoneErrRes: Int? = null
        var pinErrRes: Int? = null

        if (phone.length != 10) {
            phoneErrRes = R.string.err_invalid_phone
            hasError = true
        }

        if (pin.length !in 4..6) {
            pinErrRes = R.string.err_invalid_pin
            hasError = true
        }

        if (hasError) {
            _uiState.update {
                it.copy(
                    loginPhoneErrorRes = phoneErrRes,
                    loginPinErrorRes = pinErrRes
                )
            }
            return
        }

        val pseudoEmail = UserPreferencesRepository.toPseudoEmail(phone)
        _uiState.update { it.copy(isLoading = true, errorMessageRes = null, errorMessage = null) }

        viewModelScope.launch {
            try {
                // 1. Sign in via Firebase Email/Password Auth (supports both prefixed and legacy 6-digit PINs)
                val authResult = signInWithPinFallback(pseudoEmail, pin)
                val user = authResult.user ?: firebaseAuth.currentUser
                val uid = user?.uid
                    ?: throw IllegalStateException("Firebase Auth UID unavailable after login.")

                // 2. Query `/users/{userId}` document from Firestore
                val cloudProfile = repository.fetchProfileFromFirestore(
                    userId = uid,
                    fallbackPhone = phone
                )

                if (cloudProfile != null) {
                    // Cache hashed PIN locally and route directly to dashboard
                    repository.saveRegistration(
                        farmerName = cloudProfile.farmerName,
                        phoneNumber = cloudProfile.phoneNumber.ifBlank { phone },
                        village = cloudProfile.village,
                        pin = pin,
                        uid = uid
                    )
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            isRegistered = true,
                            isAuthenticated = true,
                            registeredFarmerName = cloudProfile.farmerName,
                            registeredPhone = cloudProfile.phoneNumber.ifBlank { phone },
                            registeredVillage = cloudProfile.village,
                            loginPinInput = "",
                            errorMessageRes = null,
                            errorMessage = null
                        )
                    }
                } else {
                    // Firebase Auth succeeded, so this account DOES exist!
                    // Recover name & village from FirebaseAuth displayName or local profile, sync to Firestore, and log in!
                    val displayParts = user.displayName?.split("|") ?: emptyList()
                    val localProfile = repository.userProfile.value
                    val recoveredName = displayParts.getOrNull(0)?.takeIf { it.isNotBlank() }
                        ?: localProfile.farmerName.takeIf { it.isNotBlank() }
                        ?: "Farmer ($phone)"
                    val recoveredVillage = displayParts.getOrNull(1)?.takeIf { it.isNotBlank() }
                        ?: localProfile.village

                    repository.saveProfileToFirestore(
                        userId = uid,
                        farmerName = recoveredName,
                        phoneNumber = phone,
                        village = recoveredVillage,
                        pin = pin
                    )

                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            isRegistered = true,
                            isAuthenticated = true,
                            registeredFarmerName = recoveredName,
                            registeredPhone = phone,
                            registeredVillage = recoveredVillage,
                            loginPinInput = "",
                            errorMessageRes = null,
                            errorMessage = null
                        )
                    }
                }
            } catch (e: FirebaseAuthInvalidUserException) {
                // Only when Firebase Auth explicitly says USER_NOT_FOUND do we guide to Register
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        selectedTab = AuthTab.REGISTER,
                        regPhoneInput = phone,
                        loginPinInput = "",
                        errorMessageRes = R.string.err_no_account_found,
                        errorMessage = null
                    )
                }
            } catch (e: FirebaseAuthInvalidCredentialsException) {
                Log.w(TAG, "Invalid PIN or credentials for $pseudoEmail", e)
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        loginPinInput = "",
                        loginPinErrorRes = R.string.err_wrong_pin,
                        errorMessageRes = R.string.err_wrong_pin,
                        errorMessage = null
                    )
                }
            } catch (e: Exception) {
                Log.e(TAG, "Firebase pseudo-email sign-in failed for $pseudoEmail", e)
                val msg = e.message.orEmpty()
                val isUserNotFound = msg.contains("USER_NOT_FOUND", ignoreCase = true) ||
                    msg.contains("no user record", ignoreCase = true)
                if (isUserNotFound) {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            selectedTab = AuthTab.REGISTER,
                            regPhoneInput = phone,
                            loginPinInput = "",
                            errorMessageRes = R.string.err_no_account_found,
                            errorMessage = null
                        )
                    }
                } else {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            loginPinInput = "",
                            loginPinErrorRes = R.string.err_wrong_pin,
                            errorMessageRes = R.string.err_wrong_pin,
                            errorMessage = null
                        )
                    }
                }
            }
        }
    }

    fun toggleLanguage(language: AppLanguage) {
        repository.setLanguage(language)
    }

    fun setThemeMode(mode: ThemeMode) {
        repository.setThemeMode(mode)
    }

    fun showResetDialog(show: Boolean) {
        _uiState.update { it.copy(showResetDialog = show) }
    }

    fun confirmReset() {
        try {
            firebaseAuth.signOut()
        } catch (_: Exception) {}
        repository.resetPinAndProfile()
        _uiState.update {
            it.copy(
                selectedTab = AuthTab.REGISTER,
                isRegistered = false,
                regFarmerNameInput = "",
                regPhoneInput = "",
                regVillageInput = "",
                regPinInput = "",
                regConfirmPinInput = "",
                loginPhoneInput = "",
                loginPinInput = "",
                isAuthenticated = false,
                showResetDialog = false,
                errorMessageRes = null,
                errorMessage = null,
                successMessageRes = null,
                successMessage = null,
                regFarmerNameErrorRes = null,
                regPhoneErrorRes = null,
                regPinErrorRes = null,
                regConfirmPinErrorRes = null,
                loginPhoneErrorRes = null,
                loginPinErrorRes = null
            )
        }
    }

    fun onGoogleAuthSuccess(userName: String?, email: String?) {
        val currentUser = try { firebaseAuth.currentUser } catch (_: Exception) { null }
        if (currentUser == null) {
            _uiState.update {
                it.copy(
                    isAuthenticated = false,
                    isLoading = false,
                    errorMessageRes = R.string.err_auth_failed,
                    errorMessage = null
                )
            }
            return
        }

        _uiState.update { it.copy(isLoading = true, errorMessageRes = null, errorMessage = null) }
        viewModelScope.launch {
            try {
                val existingCloud = repository.fetchProfileFromFirestore(currentUser.uid)
                val localProfile = repository.userProfile.value
                val name = existingCloud?.farmerName?.takeIf { it.isNotBlank() }
                    ?: userName?.takeIf { it.isNotBlank() }
                    ?: currentUser.displayName?.takeIf { it.isNotBlank() }
                    ?: email?.substringBefore("@")?.takeIf { it.isNotBlank() }
                    ?: currentUser.email?.substringBefore("@")?.takeIf { it.isNotBlank() }
                    ?: "Farmer"
                val phone = existingCloud?.phoneNumber?.takeIf { it.isNotBlank() }
                    ?: currentUser.phoneNumber.orEmpty()
                val village = existingCloud?.village ?: localProfile.village

                if (existingCloud == null) {
                    repository.saveProfileToFirestore(
                        userId = currentUser.uid,
                        farmerName = name,
                        phoneNumber = phone,
                        village = village
                    )
                }

                _uiState.update {
                    it.copy(
                        isAuthenticated = true,
                        isRegistered = true,
                        isLoading = false,
                        registeredFarmerName = name,
                        registeredPhone = phone,
                        registeredVillage = village,
                        errorMessageRes = null,
                        errorMessage = null,
                        successMessageRes = R.string.msg_google_linked
                    )
                }
            } catch (e: Exception) {
                Log.e(TAG, "Google account profile setup failed", e)
                _uiState.update {
                    it.copy(
                        isAuthenticated = false,
                        isLoading = false,
                        errorMessageRes = R.string.err_auth_failed,
                        errorMessage = e.localizedMessage
                    )
                }
            }
        }
    }

    fun setErrorMessage(msg: String) {
        _uiState.update { it.copy(errorMessage = msg) }
    }

    fun logout() {
        try {
            firebaseAuth.signOut()
        } catch (_: Exception) {}
        _uiState.update {
            it.copy(
                isAuthenticated = false,
                loginPinInput = "",
                regPinInput = "",
                regConfirmPinInput = "",
                errorMessageRes = null,
                errorMessage = null,
                successMessageRes = null,
                successMessage = null
            )
        }
    }

    companion object {
        private const val TAG = "AuthViewModel"
    }
}
