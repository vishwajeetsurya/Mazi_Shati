package com.example.ui.auth

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Eco
import androidx.compose.material.icons.filled.Handshake
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.SettingsBrightness
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.components.NumberedFormSection
import com.example.ui.components.StandardTonalCard
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.ThemeMode
import com.example.ui.theme.Krushi100
import com.example.ui.theme.Krushi700
import com.example.ui.theme.Krushi800
import com.example.ui.theme.Krushi900
import com.example.ui.theme.PastelEmeraldBgDark
import com.example.ui.theme.PastelEmeraldBgLight
import com.example.ui.theme.PastelEmeraldIconDark
import com.example.ui.theme.PastelEmeraldIconLight
import com.example.ui.theme.PastelRoseBgDark
import com.example.ui.theme.PastelRoseBgLight
import com.example.ui.theme.PastelRoseIconDark
import com.example.ui.theme.PastelRoseIconLight

@Composable
fun AuthScreen(
    state: AuthUiState,
    onSelectTab: (AuthTab) -> Unit,
    // Registration Callbacks
    onRegFarmerNameChange: (String) -> Unit,
    onRegPhoneChange: (String) -> Unit,
    onRegVillageChange: (String) -> Unit = {},
    onRegPinChange: (String) -> Unit,
    onRegConfirmPinChange: (String) -> Unit,
    onRegisterSubmit: () -> Unit,
    // Login Callbacks
    onLoginPhoneChange: (String) -> Unit,
    onLoginPinChange: (String) -> Unit,
    onLoginSubmit: () -> Unit,
    // System & Settings Callbacks
    onToggleLanguage: (AppLanguage) -> Unit,
    onSetThemeMode: (ThemeMode) -> Unit,
    onShowResetDialog: (Boolean) -> Unit,
    onConfirmReset: () -> Unit,
    onGoogleAuthSuccess: () -> Unit = {},
    onGoogleAuthError: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val focusManager = LocalFocusManager.current
    val strings = state.strings
    val isMarathi = state.language == AppLanguage.MARATHI
    val isDark = when (state.themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    val resolvedError = state.errorMessageRes?.let { stringResource(id = it) } ?: state.errorMessage
    val resolvedSuccess = state.successMessageRes?.let { stringResource(id = it) } ?: state.successMessage

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            AuthTopBar(
                currentLanguage = state.language,
                themeMode = state.themeMode,
                onToggleLanguage = onToggleLanguage,
                onSetThemeMode = onSetThemeMode
            )
        }
    ) { innerPadding ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 520.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // 1. Centered Brand Logo, App Name & Welcome Heading
                AuthBrandHeader(
                    isRegister = state.selectedTab == AuthTab.REGISTER,
                    isMarathi = isMarathi
                )

                // 2. Segmented Mode Switch Tabs (Login / Register)
                AuthSegmentedTabs(
                    selectedTab = state.selectedTab,
                    loginLabel = if (isMarathi) "लॉगिन करा" else "Sign In",
                    registerLabel = if (isMarathi) "नवीन खाते" else "Create Account",
                    isDark = isDark,
                    onTabSelected = { tab ->
                        focusManager.clearFocus()
                        onSelectTab(tab)
                    }
                )

                // 3. Feedback Banners (Error / Success)
                AnimatedVisibility(
                    visible = resolvedError != null,
                    enter = fadeIn(),
                    exit = fadeOut()
                ) {
                    resolvedError?.let { msg ->
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("auth_error_banner"),
                            color = if (isDark) PastelRoseBgDark else PastelRoseBgLight,
                            border = BorderStroke(
                                1.dp,
                                if (isDark) PastelRoseIconDark.copy(alpha = 0.4f) else PastelRoseIconLight.copy(alpha = 0.3f)
                            ),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = msg,
                                    color = if (isDark) PastelRoseIconDark else PastelRoseIconLight,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.weight(1f)
                                )
                                if (state.errorMessageRes == R.string.err_phone_already_registered && state.selectedTab == AuthTab.REGISTER) {
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = Krushi700,
                                        modifier = Modifier.clickable {
                                            focusManager.clearFocus()
                                            onSelectTab(AuthTab.LOGIN)
                                        }
                                    ) {
                                        Text(
                                            text = if (isMarathi) "लॉगिन करा →" else "Login Now →",
                                            color = Color.White,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                AnimatedVisibility(
                    visible = resolvedSuccess != null,
                    enter = fadeIn(),
                    exit = fadeOut()
                ) {
                    resolvedSuccess?.let { msg ->
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("auth_success_banner"),
                            color = if (isDark) PastelEmeraldBgDark else PastelEmeraldBgLight,
                            border = BorderStroke(
                                1.dp,
                                if (isDark) PastelEmeraldIconDark.copy(alpha = 0.4f) else PastelEmeraldIconLight.copy(alpha = 0.3f)
                            ),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Text(
                                text = msg,
                                color = if (isDark) PastelEmeraldIconDark else PastelEmeraldIconLight,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(14.dp),
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }

                // 4. Active Screen Form (Login vs Numbered Registration Sections)
                when (state.selectedTab) {
                    AuthTab.LOGIN -> {
                        LoginScreenCard(
                            state = state,
                            isMarathi = isMarathi,
                            onLoginPhoneChange = onLoginPhoneChange,
                            onLoginPinChange = onLoginPinChange,
                            onLoginSubmit = onLoginSubmit,
                            onSwitchToRegister = {
                                focusManager.clearFocus()
                                onSelectTab(AuthTab.REGISTER)
                            },
                            onShowResetDialog = { onShowResetDialog(true) }
                        )
                    }
                    AuthTab.REGISTER -> {
                        RegisterScreenCard(
                            state = state,
                            isMarathi = isMarathi,
                            onRegFarmerNameChange = onRegFarmerNameChange,
                            onRegPhoneChange = onRegPhoneChange,
                            onRegVillageChange = onRegVillageChange,
                            onRegPinChange = onRegPinChange,
                            onRegConfirmPinChange = onRegConfirmPinChange,
                            onRegisterSubmit = onRegisterSubmit,
                            onSwitchToLogin = {
                                focusManager.clearFocus()
                                onSelectTab(AuthTab.LOGIN)
                            }
                        )
                    }
                }

                // Compact Footer
                Text(
                    text = if (isMarathi) {
                        "माझी शेती • सुरक्षित क्लाउड आणि ऑफलाईन शेती व्यवस्थापन"
                    } else {
                        "SmartKrushi • Secure Cloud & Offline Agriculture Management"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = 4.dp, bottom = 12.dp)
                )
            }
        }
    }

    if (state.showResetDialog) {
        AlertDialog(
            onDismissRequest = { onShowResetDialog(false) },
            shape = RoundedCornerShape(20.dp),
            containerColor = MaterialTheme.colorScheme.surface,
            title = {
                Text(
                    text = strings.resetPinDialogTitle,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = strings.resetPinDialogMessage,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            confirmButton = {
                Button(
                    onClick = onConfirmReset,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier.testTag("confirm_reset_pin_button")
                ) {
                    Text(strings.resetConfirmButton, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                OutlinedButton(
                    onClick = { onShowResetDialog(false) },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.testTag("cancel_reset_pin_button")
                ) {
                    Text(stringResource(id = R.string.cancel))
                }
            }
        )
    }
}

@Composable
private fun AuthTopBar(
    currentLanguage: AppLanguage,
    themeMode: ThemeMode,
    onToggleLanguage: (AppLanguage) -> Unit,
    onSetThemeMode: (ThemeMode) -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.background,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.size(32.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.Eco,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                Text(
                    text = stringResource(id = R.string.app_name),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Row(
                        modifier = Modifier.padding(2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        LanguageChip(
                            title = "EN",
                            isSelected = currentLanguage == AppLanguage.ENGLISH,
                            testTag = "language_toggle_en",
                            onClick = { onToggleLanguage(AppLanguage.ENGLISH) }
                        )
                        LanguageChip(
                            title = "मराठी",
                            isSelected = currentLanguage == AppLanguage.MARATHI,
                            testTag = "language_toggle_mr",
                            onClick = { onToggleLanguage(AppLanguage.MARATHI) }
                        )
                    }
                }

                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.size(38.dp)
                ) {
                    IconButton(
                        onClick = {
                            val next = when (themeMode) {
                                ThemeMode.LIGHT -> ThemeMode.DARK
                                ThemeMode.DARK -> ThemeMode.SYSTEM
                                ThemeMode.SYSTEM -> ThemeMode.LIGHT
                            }
                            onSetThemeMode(next)
                        },
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("theme_toggle_button")
                    ) {
                        when (themeMode) {
                            ThemeMode.LIGHT -> Icon(
                                imageVector = Icons.Default.LightMode,
                                contentDescription = "Light Mode",
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(18.dp)
                            )
                            ThemeMode.DARK -> Icon(
                                imageVector = Icons.Default.DarkMode,
                                contentDescription = "Dark Mode",
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(18.dp)
                            )
                            ThemeMode.SYSTEM -> Icon(
                                imageVector = Icons.Default.SettingsBrightness,
                                contentDescription = "System Theme",
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LanguageChip(
    title: String,
    isSelected: Boolean,
    testTag: String,
    onClick: () -> Unit
) {
    val bgColor by animateColorAsState(
        targetValue = if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent,
        label = "chip_bg"
    )
    val textColor by animateColorAsState(
        targetValue = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
        label = "chip_txt"
    )

    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(16.dp))
            .background(bgColor)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 4.dp)
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = title,
            color = textColor,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun AuthBrandHeader(
    isRegister: Boolean,
    isMarathi: Boolean
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp, bottom = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .size(64.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(
                    brush = Brush.linearGradient(
                        colors = listOf(Krushi700, Krushi800, Krushi900)
                    )
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.Eco,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(34.dp)
            )
        }

        Text(
            text = if (isRegister) {
                if (isMarathi) "नवीन शेतकरी खाते तयार करा" else "Create Farmer Account"
            } else {
                if (isMarathi) "पुन्हा स्वागत आहे, शेतकरी मित्र" else "Welcome Back to SmartKrushi"
            },
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center
        )

        Text(
            text = if (isRegister) {
                if (isMarathi) "तुमच्या शेतीचे संपूर्ण नियोजन, खर्च आणि बटाई हिशोब एकाच ठिकाणी" else "Set up your farm profile, security PIN, and account configuration"
            } else {
                if (isMarathi) "तुमचा १०-अंकी मोबाईल नंबर आणि ४-अंकी सुरक्षा पिन टाकून प्रवेश करा" else "Sign in with your 10-digit mobile number and 4-digit security PIN"
            },
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun AuthSegmentedTabs(
    selectedTab: AuthTab,
    loginLabel: String,
    registerLabel: String,
    isDark: Boolean,
    onTabSelected: (AuthTab) -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val isLogin = selectedTab == AuthTab.LOGIN
            val loginBg by animateColorAsState(
                targetValue = if (isLogin) MaterialTheme.colorScheme.surface else Color.Transparent,
                label = "tab_login_bg"
            )
            val loginTextCol by animateColorAsState(
                targetValue = if (isLogin) {
                    if (isDark) Krushi100 else Krushi800
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                label = "tab_login_txt"
            )

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxSize()
                    .clip(RoundedCornerShape(10.dp))
                    .background(loginBg)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = { onTabSelected(AuthTab.LOGIN) }
                    )
                    .testTag("tab_login"),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = loginLabel,
                    color = loginTextCol,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
            }

            val isRegister = selectedTab == AuthTab.REGISTER
            val regBg by animateColorAsState(
                targetValue = if (isRegister) MaterialTheme.colorScheme.surface else Color.Transparent,
                label = "tab_reg_bg"
            )
            val regTextCol by animateColorAsState(
                targetValue = if (isRegister) {
                    if (isDark) Krushi100 else Krushi800
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                label = "tab_reg_txt"
            )

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxSize()
                    .clip(RoundedCornerShape(10.dp))
                    .background(regBg)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = { onTabSelected(AuthTab.REGISTER) }
                    )
                    .testTag("tab_register"),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = registerLabel,
                    color = regTextCol,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun LoginScreenCard(
    state: AuthUiState,
    isMarathi: Boolean,
    onLoginPhoneChange: (String) -> Unit,
    onLoginPinChange: (String) -> Unit,
    onLoginSubmit: () -> Unit,
    onSwitchToRegister: () -> Unit,
    onShowResetDialog: () -> Unit
) {
    val strings = state.strings
    val focusManager = LocalFocusManager.current
    var pinVisible by remember { mutableStateOf(false) }
    var rememberMe by remember { mutableStateOf(true) }

    StandardTonalCard(
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = if (isMarathi) "खाते लॉगिन" else "Account Sign In",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = if (isMarathi) "नोंदणीकृत मोबाईल नंबर आणि पिन प्रविष्ट करा" else "Enter your registered phone number and PIN",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            HorizontalDivider(
                thickness = 1.dp,
                color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
            )

            OutlinedTextField(
                value = state.loginPhoneInput,
                onValueChange = onLoginPhoneChange,
                label = { Text(stringResource(id = R.string.farmer_phone_label)) },
                placeholder = { Text(strings.phoneHint) },
                prefix = {
                    Text(
                        text = "+91 ",
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.Phone,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                },
                isError = state.loginPhoneErrorRes != null,
                supportingText = state.loginPhoneErrorRes?.let { errRes ->
                    {
                        Text(
                            text = stringResource(id = errRes),
                            color = MaterialTheme.colorScheme.error,
                            fontWeight = FontWeight.Medium
                        )
                    }
                },
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Phone,
                    imeAction = ImeAction.Next
                ),
                keyboardActions = KeyboardActions(
                    onNext = { focusManager.moveFocus(FocusDirection.Down) }
                ),
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("login_phone_input"),
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outline
                )
            )

            OutlinedTextField(
                value = state.loginPinInput,
                onValueChange = onLoginPinChange,
                label = { Text(stringResource(id = R.string.security_pin_label)) },
                placeholder = { Text("••••") },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.Lock,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                },
                trailingIcon = {
                    IconButton(
                        onClick = { pinVisible = !pinVisible },
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            imageVector = if (pinVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                            contentDescription = if (pinVisible) "Hide PIN" else "Show PIN",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                visualTransformation = if (pinVisible) VisualTransformation.None else PasswordVisualTransformation(),
                isError = state.loginPinErrorRes != null,
                supportingText = state.loginPinErrorRes?.let { errRes ->
                    {
                        Text(
                            text = stringResource(id = errRes),
                            color = MaterialTheme.colorScheme.error,
                            fontWeight = FontWeight.Medium
                        )
                    }
                },
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.NumberPassword,
                    imeAction = ImeAction.Done
                ),
                keyboardActions = KeyboardActions(
                    onDone = {
                        focusManager.clearFocus()
                        onLoginSubmit()
                    }
                ),
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("login_pin_input"),
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outline
                )
            )

            // Remember-me & Forgot PIN row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.clickable { rememberMe = !rememberMe }
                ) {
                    Checkbox(
                        checked = rememberMe,
                        onCheckedChange = { rememberMe = it },
                        colors = CheckboxDefaults.colors(
                            checkedColor = MaterialTheme.colorScheme.primary
                        )
                    )
                    Text(
                        text = if (isMarathi) "लक्षात ठेवा" else "Remember me",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                TextButton(
                    onClick = onShowResetDialog,
                    modifier = Modifier.testTag("reset_pin_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Security,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = stringResource(id = R.string.forgot_pin),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            Button(
                onClick = {
                    focusManager.clearFocus()
                    onLoginSubmit()
                },
                enabled = !state.isLoading,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("login_submit_button"),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Krushi700,
                    contentColor = Color.White
                )
            ) {
                if (state.isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(22.dp),
                        color = Color.White,
                        strokeWidth = 2.5.dp
                    )
                } else {
                    Text(
                        text = stringResource(id = R.string.login_button),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            HorizontalDivider(
                thickness = 1.dp,
                color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
            )

            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                TextButton(
                    onClick = onSwitchToRegister,
                    modifier = Modifier.testTag("switch_to_register_button")
                ) {
                    Text(
                        text = strings.notRegisteredPrompt,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun RegisterScreenCard(
    state: AuthUiState,
    isMarathi: Boolean,
    onRegFarmerNameChange: (String) -> Unit,
    onRegPhoneChange: (String) -> Unit,
    onRegVillageChange: (String) -> Unit,
    onRegPinChange: (String) -> Unit,
    onRegConfirmPinChange: (String) -> Unit,
    onRegisterSubmit: () -> Unit,
    onSwitchToLogin: () -> Unit
) {
    val strings = state.strings
    val focusManager = LocalFocusManager.current
    var pinVisible by remember { mutableStateOf(false) }
    var confirmPinVisible by remember { mutableStateOf(false) }
    var selectedRole by remember { mutableStateOf("OWNER") }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // ====================================================================
        // 01 — Personal Information
        // ====================================================================
        NumberedFormSection(
            number = 1,
            title = if (isMarathi) "वैयक्तिक माहिती (Personal Information)" else "Personal Information",
            description = if (isMarathi) "शेतकऱ्याचे पूर्ण नाव आणि मोबाईल नंबर" else "Your full name and 10-digit mobile number"
        ) {
            OutlinedTextField(
                value = state.regFarmerNameInput,
                onValueChange = onRegFarmerNameChange,
                label = { Text(stringResource(id = R.string.farmer_name_label)) },
                placeholder = { Text(strings.farmerNameHint) },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.Person,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                },
                isError = state.regFarmerNameErrorRes != null,
                supportingText = state.regFarmerNameErrorRes?.let { errRes ->
                    { Text(text = stringResource(id = errRes), color = MaterialTheme.colorScheme.error) }
                },
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Text,
                    imeAction = ImeAction.Next
                ),
                keyboardActions = KeyboardActions(
                    onNext = { focusManager.moveFocus(FocusDirection.Down) }
                ),
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("reg_farmer_name_input"),
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outline
                )
            )

            OutlinedTextField(
                value = state.regPhoneInput,
                onValueChange = onRegPhoneChange,
                label = { Text(stringResource(id = R.string.farmer_phone_label)) },
                placeholder = { Text(strings.phoneHint) },
                prefix = {
                    Text(
                        text = "+91 ",
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.Phone,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                },
                isError = state.regPhoneErrorRes != null,
                supportingText = state.regPhoneErrorRes?.let { errRes ->
                    {
                        Text(
                            text = stringResource(id = errRes),
                            color = MaterialTheme.colorScheme.error,
                            fontWeight = FontWeight.Bold
                        )
                    }
                },
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Phone,
                    imeAction = ImeAction.Next
                ),
                keyboardActions = KeyboardActions(
                    onNext = { focusManager.moveFocus(FocusDirection.Down) }
                ),
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("reg_phone_input"),
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outline
                )
            )
        }

        // ====================================================================
        // 02 — Account Security
        // ====================================================================
        NumberedFormSection(
            number = 2,
            title = if (isMarathi) "खाते सुरक्षा (Account Security)" else "Account Security",
            description = if (isMarathi) "४-अंकी सुरक्षा पिन सेट करा आणि पुष्टी करा" else "Create and confirm your 4-digit security PIN"
        ) {
            OutlinedTextField(
                value = state.regPinInput,
                onValueChange = onRegPinChange,
                label = { Text(stringResource(id = R.string.security_pin_label)) },
                placeholder = { Text("••••") },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.Lock,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                },
                trailingIcon = {
                    IconButton(
                        onClick = { pinVisible = !pinVisible },
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            imageVector = if (pinVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                visualTransformation = if (pinVisible) VisualTransformation.None else PasswordVisualTransformation(),
                isError = state.regPinErrorRes != null,
                supportingText = state.regPinErrorRes?.let { errRes ->
                    {
                        Text(
                            text = stringResource(id = errRes),
                            color = MaterialTheme.colorScheme.error,
                            fontWeight = FontWeight.Medium
                        )
                    }
                },
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.NumberPassword,
                    imeAction = ImeAction.Next
                ),
                keyboardActions = KeyboardActions(
                    onNext = { focusManager.moveFocus(FocusDirection.Down) }
                ),
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("reg_pin_input"),
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outline
                )
            )

            OutlinedTextField(
                value = state.regConfirmPinInput,
                onValueChange = onRegConfirmPinChange,
                label = { Text(stringResource(id = R.string.confirm_pin_label)) },
                placeholder = { Text("••••") },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.Security,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                },
                trailingIcon = {
                    IconButton(
                        onClick = { confirmPinVisible = !confirmPinVisible },
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            imageVector = if (confirmPinVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                visualTransformation = if (confirmPinVisible) VisualTransformation.None else PasswordVisualTransformation(),
                isError = state.regConfirmPinErrorRes != null,
                supportingText = state.regConfirmPinErrorRes?.let { errRes ->
                    { Text(text = stringResource(id = errRes), color = MaterialTheme.colorScheme.error) }
                },
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.NumberPassword,
                    imeAction = ImeAction.Done
                ),
                keyboardActions = KeyboardActions(
                    onDone = {
                        focusManager.clearFocus()
                        onRegisterSubmit()
                    }
                ),
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("reg_confirm_pin_input"),
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outline
                )
            )
        }

        // ====================================================================
        // 03 — Account Configuration
        // ====================================================================
        NumberedFormSection(
            number = 3,
            title = if (isMarathi) "खाते स्वरूप (Account Configuration)" else "Account Configuration",
            description = if (isMarathi) "तुमचे गाव आणि भूमिका निवडा" else "Select your village location and primary role"
        ) {
            OutlinedTextField(
                value = state.regVillageInput,
                onValueChange = onRegVillageChange,
                label = { Text(stringResource(id = R.string.farmer_village_label)) },
                placeholder = { Text(strings.villageHint) },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.LocationOn,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                },
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Text,
                    imeAction = ImeAction.Next
                ),
                keyboardActions = KeyboardActions(
                    onNext = { focusManager.moveFocus(FocusDirection.Down) }
                ),
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("reg_village_input"),
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outline
                )
            )

            Text(
                text = if (isMarathi) "तुमची भूमिका (Role)" else "Account Role",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                val roles = listOf(
                    Triple("OWNER", if (isMarathi) "शेतमालक (Owner)" else "Farm Owner", Icons.Default.Eco),
                    Triple("PARTNER", if (isMarathi) "बटाई भागीदार" else "Batai Partner", Icons.Default.Handshake)
                )
                roles.forEach { (roleCode, label, icon) ->
                    val isSelected = selectedRole == roleCode
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { selectedRole = roleCode },
                        shape = RoundedCornerShape(12.dp),
                        color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        border = BorderStroke(
                            1.dp,
                            if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                        )
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        // Submit & Switch to Login Card
        StandardTonalCard {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = {
                        focusManager.clearFocus()
                        onRegisterSubmit()
                    },
                    enabled = !state.isLoading,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("register_submit_button"),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Krushi700,
                        contentColor = Color.White
                    )
                ) {
                    if (state.isLoading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(22.dp),
                            color = Color.White,
                            strokeWidth = 2.5.dp
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(id = R.string.register_button),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    TextButton(
                        onClick = onSwitchToLogin,
                        modifier = Modifier.testTag("switch_to_login_button")
                    ) {
                        Text(
                            text = strings.alreadyRegisteredPrompt,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}
