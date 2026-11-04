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
import com.google.firebase.auth.FirebaseAuth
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
     * Registration Flow:
     * 1. Validates Name, 10-digit Phone, and 4-to-6 digit PIN.
     * 2. Saves hashed PIN & Farmer Profile to local UserPreferencesRepository.
     * 3. If a Google Firebase Auth session is active, syncs Farmer Profile to Firebase Auth displayName and Firestore `/users/{userId}`.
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

        _uiState.update { it.copy(isLoading = true, errorMessageRes = null, errorMessage = null) }
        viewModelScope.launch {
            try {
                val user = try { firebaseAuth.currentUser } catch (_: Exception) { null }
                val uid = user?.uid ?: "uid_$phone"

                if (user != null) {
                    try {
                        val profileUpdates = UserProfileChangeRequest.Builder()
                            .setDisplayName("$name|$village")
                            .build()
                        user.updateProfile(profileUpdates).await()
                    } catch (e: Exception) {
                        Log.w(TAG, "Optional displayName update skipped: ${e.message}")
                    }
                    repository.saveProfileToFirestore(
                        userId = uid,
                        farmerName = name,
                        phoneNumber = phone,
                        village = village,
                        pin = pin
                    )
                } else {
                    repository.saveRegistration(
                        farmerName = name,
                        phoneNumber = phone,
                        village = village,
                        pin = pin,
                        uid = uid
                    )
                }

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
            } catch (e: Exception) {
                Log.e(TAG, "Registration failed for $phone", e)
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
     * Login Flow:
     * 1. Verifies 10-digit Phone and 4-to-6 digit PIN against local cryptographic hash or active Google Firebase session.
     * 2. If a Google Firebase Auth session is active, syncs `/users/{userId}` profile from Firestore.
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

        _uiState.update { it.copy(isLoading = true, errorMessageRes = null, errorMessage = null) }

        viewModelScope.launch {
            try {
                val localProfile = repository.userProfile.value
                val currentUser = try { firebaseAuth.currentUser } catch (_: Exception) { null }

                if (localProfile.hasPin && localProfile.phoneNumber == phone) {
                    if (!repository.verifyPin(pin)) {
                        _uiState.update {
                            it.copy(
                                isLoading = false,
                                loginPinInput = "",
                                loginPinErrorRes = R.string.err_wrong_pin,
                                errorMessageRes = R.string.err_wrong_pin,
                                errorMessage = null
                            )
                        }
                        return@launch
                    }
                } else if (!localProfile.isRegistered && currentUser == null) {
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
                    return@launch
                } else if (localProfile.hasPin && !repository.verifyPin(pin)) {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            loginPinInput = "",
                            loginPinErrorRes = R.string.err_wrong_pin,
                            errorMessageRes = R.string.err_wrong_pin,
                            errorMessage = null
                        )
                    }
                    return@launch
                }

                val uid = currentUser?.uid ?: localProfile.uid.ifBlank { "uid_$phone" }
                val cloudProfile = if (currentUser != null) {
                    repository.fetchProfileFromFirestore(userId = currentUser.uid, fallbackPhone = phone)
                } else null

                val resolvedName = cloudProfile?.farmerName?.takeIf { it.isNotBlank() }
                    ?: localProfile.farmerName.takeIf { it.isNotBlank() }
                    ?: "Farmer ($phone)"
                val resolvedVillage = cloudProfile?.village?.takeIf { it.isNotBlank() }
                    ?: localProfile.village

                repository.saveRegistration(
                    farmerName = resolvedName,
                    phoneNumber = phone,
                    village = resolvedVillage,
                    pin = pin,
                    uid = uid
                )

                _uiState.update {
                    it.copy(
                        isLoading = false,
                        isRegistered = true,
                        isAuthenticated = true,
                        registeredFarmerName = resolvedName,
                        registeredPhone = phone,
                        registeredVillage = resolvedVillage,
                        loginPinInput = "",
                        errorMessageRes = null,
                        errorMessage = null
                    )
                }
            } catch (e: Exception) {
                Log.e(TAG, "PIN login failed for $phone", e)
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
