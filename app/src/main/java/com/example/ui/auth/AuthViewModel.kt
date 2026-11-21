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
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.UserProfileChangeRequest
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.SetOptions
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

    private val _uiState = MutableStateFlow(buildInitialAuthState())
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    private fun buildInitialAuthState(): AuthUiState {
        val profile = repository.userProfile.value
        val currentUser = runCatching { firebaseAuth.currentUser }.getOrNull()
        return if (currentUser != null) {
            val emailPhone = currentUser.email
                ?.substringBefore("@")
                ?.filter { it.isDigit() }
                ?.takeLast(10)
                .orEmpty()
            val displayNamePart = currentUser.displayName?.split("|")?.getOrNull(0)?.takeIf { it.isNotBlank() }
            AuthUiState(
                isAuthenticated = true,
                isRegistered = true,
                isLoading = false,
                registeredFarmerName = profile.farmerName.ifBlank { displayNamePart ?: "Farmer" },
                registeredPhone = profile.phoneNumber.ifBlank { emailPhone },
                registeredVillage = profile.village,
                loginPhoneInput = profile.phoneNumber.ifBlank { emailPhone },
                language = profile.language,
                themeMode = profile.themeMode
            )
        } else {
            AuthUiState(
                isAuthenticated = false,
                isRegistered = profile.isRegistered,
                registeredFarmerName = profile.farmerName,
                registeredPhone = profile.phoneNumber,
                registeredVillage = profile.village,
                loginPhoneInput = profile.phoneNumber,
                language = profile.language,
                themeMode = profile.themeMode
            )
        }
    }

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
                    isRegistered = profile.isRegistered || current.isRegistered,
                    registeredFarmerName = profile.farmerName.ifBlank { current.registeredFarmerName },
                    registeredPhone = profile.phoneNumber.ifBlank { current.registeredPhone },
                    registeredVillage = profile.village.ifBlank { current.registeredVillage },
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

        // App Launch Check: If a Firebase user session is active, refresh `/users/{userId}` silently in background
        // while keeping isAuthenticated = true so the Login screen never flashes.
        checkExistingSessionAndLoadProfile()
    }

    /**
     * Refreshes `/users/{userId}` on app launch in the background while keeping logged-in users directly on Dashboard.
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

        val displayParts = currentUser.displayName?.split("|") ?: emptyList()
        val immediateName = repository.userProfile.value.farmerName.ifBlank {
            displayParts.getOrNull(0)?.takeIf { it.isNotBlank() } ?: "Farmer"
        }
        val immediatePhone = repository.userProfile.value.phoneNumber.ifBlank { emailPhone }

        _uiState.update {
            it.copy(
                isLoading = false,
                isRegistered = true,
                isAuthenticated = true,
                registeredFarmerName = immediateName,
                registeredPhone = immediatePhone,
                errorMessageRes = null,
                errorMessage = null
            )
        }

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
     * 2. Creates the user account in Firebase Authentication using pseudo-email + password.
     * 3. Saves/syncs the user document to Firestore `/users/{uid}` and caches registration locally.
     */
    fun onRegisterSubmit() {
        val current = _uiState.value
        if (current.isLoading) return

        val name = current.regFarmerNameInput.trim()
        val phone = current.regPhoneInput.trim()
        val village = ""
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

        if (pin.length != 6) {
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
                val appContext = getApplication<Application>()
                if (!SmartKrushiApp.ensureFirebaseInitialized(appContext)) {
                    throw IllegalStateException("Firebase initialization failed. Check google-services.json configuration.")
                }

                val email = UserPreferencesRepository.toPseudoEmail(phone)
                val password = UserPreferencesRepository.toFirebasePassword(pin)

                // Check if this mobile number is already registered before creating a duplicate account
                @Suppress("DEPRECATION")
                val existingMethods = runCatching {
                    firebaseAuth.fetchSignInMethodsForEmail(email).await().signInMethods.orEmpty()
                }.getOrDefault(emptyList())

                if (existingMethods.isNotEmpty()) {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            isAuthenticated = false,
                            regPhoneErrorRes = R.string.err_phone_already_registered,
                            errorMessageRes = R.string.err_phone_already_registered,
                            errorMessage = null
                        )
                    }
                    return@launch
                }

                val authResult = firebaseAuth.createUserWithEmailAndPassword(email, password).await()
                val user = authResult.user ?: firebaseAuth.currentUser
                val uid = user?.uid?.takeIf { it.isNotBlank() }
                    ?: throw IllegalStateException("Authentication did not return a valid account.")

                repository.saveRegistration(
                    farmerName = name,
                    phoneNumber = phone,
                    village = village,
                    pin = pin,
                    uid = uid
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

                // Run displayName update and Firestore `/users/{uid}` sync in background without blocking Dashboard navigation
                viewModelScope.launch {
                    try {
                        val profileUpdates = UserProfileChangeRequest.Builder()
                            .setDisplayName(name)
                            .build()
                        user.updateProfile(profileUpdates).await()
                    } catch (e: Exception) {
                        Log.w(TAG, "Optional displayName update skipped: ${e.message}")
                    }
                    try {
                        val db = SmartKrushiApp.getFirestoreInstance(appContext)
                        val userDocData = hashMapOf<String, Any>(
                            "uid" to uid,
                            "farmerName" to name,
                            "phoneNumber" to phone,
                            "village" to village,
                            "role" to "OWNER",
                            "pseudoEmail" to email,
                            "language" to current.language.code,
                            "themeMode" to current.themeMode.code,
                            "updatedAt" to FieldValue.serverTimestamp(),
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                        db.collection(UserPreferencesRepository.USERS_COLLECTION)
                            .document(uid)
                            .set(userDocData, SetOptions.merge())
                            .await()
                    } catch (e: Exception) {
                        Log.w(TAG, "Background user profile sync failed: ${e.message}")
                    }
                }
            } catch (e: FirebaseAuthUserCollisionException) {
                Log.w(TAG, "Duplicate mobile registration blocked for $phone", e)
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        isAuthenticated = false,
                        regPhoneErrorRes = R.string.err_phone_already_registered,
                        errorMessageRes = R.string.err_phone_already_registered,
                        errorMessage = null
                    )
                }
            } catch (e: Exception) {
                Log.e(TAG, "Firebase registration failed for $phone", e)
                val isDuplicate = (e as? FirebaseAuthException)?.errorCode == "ERROR_EMAIL_ALREADY_IN_USE" ||
                    e.message?.contains("already in use", ignoreCase = true) == true
                if (isDuplicate) {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            isAuthenticated = false,
                            regPhoneErrorRes = R.string.err_phone_already_registered,
                            errorMessageRes = R.string.err_phone_already_registered,
                            errorMessage = null
                        )
                    }
                } else {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            isAuthenticated = false,
                            errorMessageRes = null,
                            errorMessage = formatAuthError(e, isLogin = false)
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
     * Login Flow:
     * 1. Signs in against Firebase Authentication using pseudo-email + PIN password.
     * 2. Fetches or initializes `/users/{uid}` in Firestore and caches the profile locally.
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

        if (pin.length != 6) {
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
                val appContext = getApplication<Application>()
                if (!SmartKrushiApp.ensureFirebaseInitialized(appContext)) {
                    throw IllegalStateException("Firebase initialization failed. Check google-services.json configuration.")
                }

                val email = UserPreferencesRepository.toPseudoEmail(phone)
                val password = UserPreferencesRepository.toFirebasePassword(pin)

                val authResult = firebaseAuth.signInWithEmailAndPassword(email, password).await()
                val user = authResult.user ?: firebaseAuth.currentUser
                val uid = user?.uid?.takeIf { it.isNotBlank() }
                    ?: throw IllegalStateException("Firebase Authentication did not return a valid user UID.")

                val displayParts = user.displayName?.split("|") ?: emptyList()
                val localProfile = repository.userProfile.value
                val immediateName = localProfile.farmerName.takeIf { it.isNotBlank() && localProfile.phoneNumber == phone }
                    ?: displayParts.getOrNull(0)?.takeIf { it.isNotBlank() }
                    ?: "Farmer ($phone)"
                val immediateVillage = localProfile.village.takeIf { it.isNotBlank() && localProfile.phoneNumber == phone }
                    ?: displayParts.getOrNull(1)?.takeIf { it.isNotBlank() }
                    ?: ""

                repository.saveRegistration(
                    farmerName = immediateName,
                    phoneNumber = phone,
                    village = immediateVillage,
                    pin = pin,
                    uid = uid
                )

                // Immediately transition to Dashboard once FirebaseAuth succeeds
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        isRegistered = true,
                        isAuthenticated = true,
                        registeredFarmerName = immediateName,
                        registeredPhone = phone,
                        registeredVillage = immediateVillage,
                        loginPinInput = "",
                        errorMessageRes = null,
                        errorMessage = null
                    )
                }

                // Sync `/users/{uid}` in Firestore in the background
                viewModelScope.launch {
                    try {
                        val db = SmartKrushiApp.getFirestoreInstance(appContext)
                        val userDocRef = db.collection(UserPreferencesRepository.USERS_COLLECTION).document(uid)
                        val snapshot = userDocRef.get().await()

                        if (snapshot.exists()) {
                            val cloudProfile = repository.fetchProfileFromFirestore(userId = uid, fallbackPhone = phone)
                            if (cloudProfile != null) {
                                _uiState.update {
                                    it.copy(
                                        registeredFarmerName = cloudProfile.farmerName.ifBlank { immediateName },
                                        registeredPhone = cloudProfile.phoneNumber.ifBlank { phone },
                                        registeredVillage = cloudProfile.village
                                    )
                                }
                            }
                        } else {
                            val userDocData = hashMapOf<String, Any>(
                                "uid" to uid,
                                "farmerName" to immediateName,
                                "phoneNumber" to phone,
                                "village" to immediateVillage,
                                "role" to "OWNER",
                                "pseudoEmail" to email,
                                "language" to current.language.code,
                                "themeMode" to current.themeMode.code,
                                "updatedAt" to FieldValue.serverTimestamp(),
                                "createdAt" to FieldValue.serverTimestamp()
                            )
                            userDocRef.set(userDocData, SetOptions.merge()).await()
                        }
                    } catch (e: Exception) {
                        Log.w(TAG, "Background Firestore profile sync after login failed: ${e.message}")
                    }
                }
            } catch (e: FirebaseAuthInvalidUserException) {
                Log.w(TAG, "Login failed — unregistered mobile number: $phone", e)
                val isMr = _uiState.value.language == AppLanguage.MARATHI
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        isAuthenticated = false,
                        loginPinInput = "",
                        loginPinErrorRes = null,
                        errorMessageRes = null,
                        errorMessage = if (isMr) {
                            "या मोबाईल नंबरवर कोणतेही खाते आढळले नाही. कृपया नवीन खाते तयार करा."
                        } else {
                            "No account found with this mobile number. Please create an account."
                        }
                    )
                }
            } catch (e: FirebaseAuthInvalidCredentialsException) {
                Log.w(TAG, "Login failed — invalid credentials for $phone", e)
                val isMr = _uiState.value.language == AppLanguage.MARATHI
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        isAuthenticated = false,
                        loginPinInput = "",
                        loginPinErrorRes = null,
                        errorMessageRes = null,
                        errorMessage = if (isMr) {
                            "चुकीचा मोबाईल नंबर किंवा ६-अंकी पिन. कृपया तपासा आणि पुन्हा प्रयत्न करा."
                        } else {
                            "Incorrect mobile number or 6-digit PIN. Please check and try again."
                        }
                    )
                }
            } catch (e: Exception) {
                Log.e(TAG, "Firebase login failed for $phone", e)
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        isAuthenticated = false,
                        loginPinInput = "",
                        loginPinErrorRes = null,
                        errorMessageRes = null,
                        errorMessage = formatAuthError(e, isLogin = true)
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

    /**
     * Updates the signed-in farmer's profile (Full Name, Mobile Number, Village)
     * in Firestore `/users/{uid}`, local `UserPreferencesRepository`, and Firebase Auth displayName.
     */
    fun updateUserProfile(
        farmerName: String,
        phoneNumber: String,
        village: String = _uiState.value.registeredVillage,
        onResult: (Boolean, String?) -> Unit = { _, _ -> }
    ) {
        val trimmedName = farmerName.trim()
        val digitsPhone = phoneNumber.filter { it.isDigit() }.takeLast(10)
        val trimmedVillage = village.trim()
        val isMr = _uiState.value.language == AppLanguage.MARATHI

        if (trimmedName.isBlank()) {
            onResult(false, if (isMr) "कृपया तुमचे पूर्ण नाव प्रविष्ट करा." else "Please enter your full name.")
            return
        }
        if (digitsPhone.length != 10) {
            onResult(false, if (isMr) "कृपया वैध १०-अंकी मोबाईल नंबर प्रविष्ट करा." else "Please enter a valid 10-digit mobile number.")
            return
        }

        val currentUser = runCatching { firebaseAuth.currentUser }.getOrNull()
        val uid = currentUser?.uid?.takeIf { it.isNotBlank() } ?: repository.resolveEffectiveUid()

        viewModelScope.launch {
            try {
                repository.updateUserProfile(
                    userId = uid,
                    farmerName = trimmedName,
                    phoneNumber = digitsPhone,
                    village = trimmedVillage
                )

                currentUser?.let { user ->
                    runCatching {
                        val updates = UserProfileChangeRequest.Builder()
                            .setDisplayName(trimmedName)
                            .build()
                        user.updateProfile(updates).await()
                    }
                }

                _uiState.update {
                    it.copy(
                        registeredFarmerName = trimmedName,
                        registeredPhone = digitsPhone,
                        registeredVillage = trimmedVillage,
                        loginPhoneInput = digitsPhone
                    )
                }

                val loginEmailPhone = currentUser?.email
                    ?.substringBefore("@")
                    ?.filter { it.isDigit() }
                    ?.takeLast(10)
                    .orEmpty()
                val note = if (loginEmailPhone.isNotBlank() && loginEmailPhone != digitsPhone) {
                    if (isMr) {
                        "प्रोफाइल जतन झाले. लॉगिनसाठी नोंदणीकृत नंबर +91 $loginEmailPhone हाच राहील."
                    } else {
                        "Profile saved. Your sign-in mobile remains +91 $loginEmailPhone."
                    }
                } else {
                    if (isMr) "प्रोफाइल यशस्वीरित्या अद्यतनित झाले." else "Profile updated successfully."
                }
                onResult(true, note)
            } catch (e: Exception) {
                Log.e(TAG, "Profile update failed", e)
                onResult(
                    false,
                    if (isMr) "प्रोफाइल जतन करताना त्रुटी आली. पुन्हा प्रयत्न करा."
                    else "Could not save profile changes. Please try again."
                )
            }
        }
    }

    private fun formatAuthError(e: Exception, isLogin: Boolean): String {
        val isMr = _uiState.value.language == AppLanguage.MARATHI
        val code = (e as? FirebaseAuthException)?.errorCode.orEmpty()
        return when {
            e is FirebaseAuthInvalidUserException || code == "ERROR_USER_NOT_FOUND" -> {
                if (isMr) "या मोबाईल नंबरवर कोणतेही खाते आढळले नाही. कृपया नवीन खाते तयार करा."
                else "No account found with this mobile number. Please create an account."
            }
            e is FirebaseAuthInvalidCredentialsException ||
                code == "ERROR_WRONG_PASSWORD" ||
                code == "ERROR_INVALID_CREDENTIAL" -> {
                if (isMr) "चुकीचा मोबाईल नंबर किंवा ६-अंकी पिन. कृपया तपासा आणि पुन्हा प्रयत्न करा."
                else "Incorrect mobile number or 6-digit PIN. Please check and try again."
            }
            e is FirebaseAuthUserCollisionException || code == "ERROR_EMAIL_ALREADY_IN_USE" -> {
                if (isMr) "हा मोबाईल नंबर आधीच नोंदणीकृत आहे. कृपया लॉगिन करा."
                else "This mobile number is already registered. Please sign in instead."
            }
            code == "ERROR_NETWORK_REQUEST_FAILED" ||
                e.message?.contains("network", ignoreCase = true) == true -> {
                if (isMr) "इंटरनेट कनेक्शन तपासा आणि पुन्हा प्रयत्न करा."
                else "Please check your internet connection and try again."
            }
            code == "ERROR_TOO_MANY_REQUESTS" -> {
                if (isMr) "अनेक वेळा प्रयत्न झाले आहेत. कृपया काही वेळाने पुन्हा प्रयत्न करा."
                else "Too many attempts. Please wait a moment and try again."
            }
            isLogin -> {
                if (isMr) "लॉगिन अयशस्वी झाले. कृपया तुमचा मोबाईल नंबर आणि पिन तपासा."
                else "Sign-in failed. Please check your mobile number and 6-digit PIN."
            }
            else -> {
                if (isMr) "खाते तयार करताना त्रुटी आली. कृपया पुन्हा प्रयत्न करा."
                else "Could not create your account. Please try again."
            }
        }
    }

    companion object {
        private const val TAG = "AuthViewModel"
    }
}
