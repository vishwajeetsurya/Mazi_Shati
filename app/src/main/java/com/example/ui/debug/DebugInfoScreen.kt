package com.example.ui.debug

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.SmartKrushiApp
import com.example.ui.auth.AuthUiState
import com.example.ui.components.BadgeStatus
import com.example.ui.components.EmeraldCard
import com.example.ui.components.EmeraldIconBadge
import com.example.ui.components.KrushiFeatureTopBar
import com.example.ui.components.NumberedFormSection
import com.example.ui.components.StatusBadge
import com.example.ui.i18n.AppLanguage
import com.example.ui.theme.EmeraldBackground
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldMintAccent
import com.example.ui.theme.EmeraldOnMint
import com.example.ui.theme.EmeraldOutline
import com.example.ui.theme.EmeraldPrimaryText
import com.example.ui.theme.EmeraldSecondaryText
import com.example.ui.theme.EmeraldSurface
import com.example.ui.theme.StatusErrorBgDark
import com.example.ui.theme.StatusErrorBorderDark
import com.example.ui.theme.StatusErrorTextDark
import com.example.ui.theme.StatusSuccessBgDark
import com.example.ui.theme.StatusSuccessBorderDark
import com.example.ui.theme.StatusSuccessTextDark
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.Source
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

@Composable
fun DebugInfoScreen(
    authState: AuthUiState,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBackClick() }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val isMarathi = authState.language == AppLanguage.MARATHI

    var refreshTrigger by remember { mutableIntStateOf(0) }
    var isProbingFirestore by remember { mutableStateOf(false) }
    var firestoreProbeResult by remember { mutableStateOf<String?>(null) }
    var firestoreProbeSuccess by remember { mutableStateOf<Boolean?>(null) }

    val snapshot = remember(context, refreshTrigger) {
        SmartKrushiApp.getDiagnosticSnapshot(context)
    }

    val firebaseUser = remember(refreshTrigger, authState.isAuthenticated, authState.registeredPhone) {
        runCatching {
            SmartKrushiApp.ensureFirebaseInitialized(context)
            FirebaseAuth.getInstance().currentUser
        }.getOrNull()
    }

    val isFirebaseSignedIn = firebaseUser != null
    val authStatusText = when {
        isFirebaseSignedIn && authState.isAuthenticated ->
            if (isMarathi) "प्रमाणित (Firebase + App Session)" else "AUTHENTICATED (Firebase + App Session)"
        isFirebaseSignedIn ->
            if (isMarathi) "फायरबेस सत्र सक्रिय" else "FIREBASE SESSION ACTIVE"
        authState.isAuthenticated ->
            if (isMarathi) "स्थानिक सत्र सक्रिय" else "APP SESSION ACTIVE"
        else ->
            if (isMarathi) "लॉगआउट (Signed Out)" else "SIGNED OUT"
    }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .testTag("debug_info_screen"),
        containerColor = EmeraldBackground,
        topBar = {
            KrushiFeatureTopBar(
                title = if (isMarathi) "फायरबेस डीबग माहिती" else "Firebase & APK Debug Info",
                subtitle = if (isMarathi) "प्रोडक्शन क्रेडेन्शियल्स आणि ऑथेंटिकेशन तपासणी" else "Verify production Firebase credentials & auth state",
                onBack = onBackClick,
                backDescription = if (isMarathi) "मागे" else "Back",
                backModifier = Modifier.testTag("debug_info_back_button")
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 600.dp),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // ============================================================
                // HERO VERIFICATION BANNER
                // ============================================================
                item {
                    val isVerified = snapshot.isProductionCredentialsVerified
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("debug_credentials_status_banner"),
                        shape = RoundedCornerShape(16.dp),
                        color = if (isVerified) StatusSuccessBgDark else StatusErrorBgDark,
                        border = BorderStroke(
                            1.dp,
                            if (isVerified) StatusSuccessBorderDark else StatusErrorBorderDark
                        )
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Icon(
                                    imageVector = if (isVerified) Icons.Default.CheckCircle else Icons.Default.Warning,
                                    contentDescription = null,
                                    tint = if (isVerified) StatusSuccessTextDark else StatusErrorTextDark,
                                    modifier = Modifier.size(28.dp)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (isVerified) {
                                            if (isMarathi) "प्रोडक्शन फायरबेस क्रेडेन्शियल्स सक्रिय"
                                            else "PRODUCTION CREDENTIALS ACTIVE"
                                        } else {
                                            if (isMarathi) "क्रेडेन्शियल तफावत आढळली"
                                            else "CREDENTIAL MISMATCH DETECTED"
                                        },
                                        color = if (isVerified) StatusSuccessTextDark else StatusErrorTextDark,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 15.sp
                                    )
                                    Text(
                                        text = if (isVerified) {
                                            if (isMarathi) "हे APK अधिकृत google-services.json प्रोडक्शन प्रोजेक्टशी जोडलेले आहे."
                                            else "This APK is connected to production project ${snapshot.projectId} with the valid API key."
                                        } else {
                                            if (isMarathi) "अपेक्षित प्रोजेक्ट (${snapshot.expectedProjectId}) किंवा API की जुळत नाही."
                                            else "Expected project ${snapshot.expectedProjectId} and key ${snapshot.expectedApiKeyPrefix}."
                                        },
                                        color = EmeraldPrimaryText,
                                        fontSize = 12.sp,
                                        lineHeight = 17.sp
                                    )
                                }
                                StatusBadge(
                                    text = if (isVerified) "VERIFIED" else "CHECK",
                                    status = if (isVerified) BadgeStatus.SUCCESS else BadgeStatus.ERROR
                                )
                            }
                        }
                    }
                }

                // ============================================================
                // 01 — FIREBASE PROJECT & API KEY CREDENTIALS
                // ============================================================
                item {
                    NumberedFormSection(
                        number = 1,
                        title = if (isMarathi) "फायरबेस प्रोजेक्ट आणि API Key" else "Firebase Project & API Key",
                        description = if (isMarathi) "सध्याच्या APK मधील सक्रिय FirebaseApp पर्याय" else "Live FirebaseOptions loaded inside the running APK"
                    ) {
                        DiagnosticRow(
                            icon = Icons.Default.CloudDone,
                            label = if (isMarathi) "फायरबेस प्रोजेक्ट ID" else "Firebase Project ID",
                            value = snapshot.projectId,
                            valueTestTag = "debug_project_id_value",
                            badgeText = if (snapshot.projectIdMatchesExpected) "PRODUCTION" else "MISMATCH",
                            badgeStatus = if (snapshot.projectIdMatchesExpected) BadgeStatus.SUCCESS else BadgeStatus.ERROR
                        )

                        HorizontalDivider(color = EmeraldOutline.copy(alpha = 0.6f))

                        DiagnosticRow(
                            icon = Icons.Default.Key,
                            label = if (isMarathi) "API Key पूर्वपद (Prefix)" else "API Key Prefix",
                            value = snapshot.apiKeyPrefix,
                            valueTestTag = "debug_api_key_prefix_value",
                            badgeText = if (snapshot.fullApiKeyMatchesExpected) "VALID KEY" else "INVALID",
                            badgeStatus = if (snapshot.fullApiKeyMatchesExpected) BadgeStatus.SUCCESS else BadgeStatus.ERROR
                        )

                        HorizontalDivider(color = EmeraldOutline.copy(alpha = 0.6f))

                        DiagnosticRow(
                            icon = Icons.Default.BugReport,
                            label = if (isMarathi) "मोबाईल SDK App ID" else "Mobile SDK App ID",
                            value = snapshot.applicationId,
                            valueTestTag = "debug_app_id_value"
                        )

                        HorizontalDivider(color = EmeraldOutline.copy(alpha = 0.6f))

                        DiagnosticRow(
                            icon = Icons.Default.Storage,
                            label = if (isMarathi) "स्टोरेज बकेट" else "Storage Bucket",
                            value = snapshot.storageBucket,
                            valueTestTag = "debug_storage_bucket_value"
                        )

                        HorizontalDivider(color = EmeraldOutline.copy(alpha = 0.6f))

                        DiagnosticRow(
                            icon = Icons.Default.Security,
                            label = if (isMarathi) "GCM प्रेषक ID / पॅकेज" else "GCM Sender ID • Package",
                            value = "${snapshot.gcmSenderId} • ${snapshot.packageName}",
                            valueTestTag = "debug_package_name_value"
                        )
                    }
                }

                // ============================================================
                // 02 — AUTHENTICATION & USER SESSION STATE
                // ============================================================
                item {
                    NumberedFormSection(
                        number = 2,
                        title = if (isMarathi) "ऑथेंटिकेशन आणि सत्र स्थिती" else "Authentication & Session State",
                        description = if (isMarathi) "सध्याचा FirebaseAuth वापरकर्ता आणि UID" else "Current FirebaseAuth instance & active farmer session"
                    ) {
                        DiagnosticRow(
                            icon = Icons.Default.VerifiedUser,
                            label = if (isMarathi) "ऑथेंटिकेशन स्थिती" else "Authentication State",
                            value = authStatusText,
                            valueTestTag = "debug_auth_state_value",
                            badgeText = if (isFirebaseSignedIn || authState.isAuthenticated) "ACTIVE" else "SIGNED OUT",
                            badgeStatus = if (isFirebaseSignedIn || authState.isAuthenticated) BadgeStatus.SUCCESS else BadgeStatus.WARNING
                        )

                        HorizontalDivider(color = EmeraldOutline.copy(alpha = 0.6f))

                        DiagnosticRow(
                            icon = Icons.Default.Key,
                            label = if (isMarathi) "फायरबेस Auth UID" else "Firebase Auth UID",
                            value = firebaseUser?.uid ?: "None (Not Signed In)",
                            valueTestTag = "debug_firebase_uid_value"
                        )

                        HorizontalDivider(color = EmeraldOutline.copy(alpha = 0.6f))

                        DiagnosticRow(
                            icon = Icons.Default.Security,
                            label = if (isMarathi) "फायरबेस Auth ईमेल" else "Firebase Auth Identity",
                            value = firebaseUser?.email ?: "—",
                            valueTestTag = "debug_firebase_email_value"
                        )

                        HorizontalDivider(color = EmeraldOutline.copy(alpha = 0.6f))

                        DiagnosticRow(
                            icon = Icons.Default.VerifiedUser,
                            label = if (isMarathi) "नोंदणीकृत शेतकरी प्रोफाइल" else "Farmer Profile & Phone",
                            value = buildString {
                                append(authState.registeredFarmerName.ifBlank { "—" })
                                if (authState.registeredPhone.isNotBlank()) {
                                    append(" (+91 ${authState.registeredPhone})")
                                }
                            },
                            valueTestTag = "debug_farmer_profile_value"
                        )
                    }
                }

                // ============================================================
                // 03 — CLOUD FIRESTORE & LIVE CONNECTIVITY PROBE
                // ============================================================
                item {
                    NumberedFormSection(
                        number = 3,
                        title = if (isMarathi) "क्लाउड फायरस्टोअर आणि कनेक्शन तपासणी" else "Cloud Firestore & Live Probe",
                        description = if (isMarathi) "डेटाबेस राउटिंग आणि थेट कनेक्शन चाचणी" else "Database routing & live production connectivity check"
                    ) {
                        DiagnosticRow(
                            icon = Icons.Default.Storage,
                            label = if (isMarathi) "फायरस्टोअर डेटाबेस ID" else "Firestore Database ID",
                            value = snapshot.firestoreDatabaseId,
                            valueTestTag = "debug_firestore_db_id_value",
                            badgeText = if (snapshot.firestoreDatabaseId == "(default)") "DEFAULT DB" else "CUSTOM",
                            badgeStatus = if (snapshot.firestoreDatabaseId == "(default)") BadgeStatus.SUCCESS else BadgeStatus.WARNING
                        )

                        HorizontalDivider(color = EmeraldOutline.copy(alpha = 0.6f))

                        DiagnosticRow(
                            icon = Icons.Default.CloudSync,
                            label = if (isMarathi) "ऑफलाईन कॅशे सेटिंग" else "Offline Cache Settings",
                            value = if (snapshot.persistenceConfigured) "PersistentCacheSettings (Enabled)" else "Default Cache",
                            valueTestTag = "debug_firestore_cache_value"
                        )

                        firestoreProbeResult?.let { resultMsg ->
                            val isSuccess = firestoreProbeSuccess == true
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("debug_firestore_probe_result"),
                                shape = RoundedCornerShape(12.dp),
                                color = if (isSuccess) StatusSuccessBgDark else StatusErrorBgDark,
                                border = BorderStroke(
                                    1.dp,
                                    if (isSuccess) StatusSuccessBorderDark else StatusErrorBorderDark
                                )
                            ) {
                                Text(
                                    text = resultMsg,
                                    color = if (isSuccess) StatusSuccessTextDark else StatusErrorTextDark,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = {
                                    if (isProbingFirestore) return@Button
                                    isProbingFirestore = true
                                    firestoreProbeResult = null
                                    scope.launch {
                                        val startMs = System.currentTimeMillis()
                                        try {
                                            SmartKrushiApp.ensureFirebaseInitialized(context)
                                            val db = SmartKrushiApp.getFirestoreInstance(context)
                                            val uid = firebaseUser?.uid ?: "probe_check"
                                            db.collection("users")
                                                .document(uid)
                                                .get(Source.DEFAULT)
                                                .await()
                                            val elapsed = System.currentTimeMillis() - startMs
                                            firestoreProbeSuccess = true
                                            firestoreProbeResult = if (isMarathi) {
                                                "✓ फायरस्टोअर (${snapshot.firestoreDatabaseId}) कनेक्शन यशस्वी (${elapsed}ms)"
                                            } else {
                                                "✓ Connected to Firestore '${snapshot.firestoreDatabaseId}' on ${snapshot.projectId} (${elapsed}ms)"
                                            }
                                        } catch (e: Exception) {
                                            val elapsed = System.currentTimeMillis() - startMs
                                            val msg = e.message.orEmpty()
                                            // If PERMISSION_DENIED when unauthenticated, that actually proves the API key & project reached production Firestore!
                                            if (msg.contains("PERMISSION_DENIED", ignoreCase = true) && firebaseUser == null) {
                                                firestoreProbeSuccess = true
                                                firestoreProbeResult = if (isMarathi) {
                                                    "✓ प्रोडक्शन फायरस्टोअर सर्व्हरशी संपर्क झाला (${elapsed}ms) • डेटा वाचण्यासाठी लॉगिन करा."
                                                } else {
                                                    "✓ Reached production Firestore server (${elapsed}ms) • API Key accepted (Sign in to read user docs)."
                                                }
                                            } else {
                                                firestoreProbeSuccess = false
                                                firestoreProbeResult = "✕ Probe error: ${msg.ifBlank { e.javaClass.simpleName }}"
                                            }
                                        } finally {
                                            isProbingFirestore = false
                                            refreshTrigger++
                                        }
                                    }
                                },
                                enabled = !isProbingFirestore,
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = EmeraldMintAccent,
                                    contentColor = EmeraldOnMint
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("debug_verify_firestore_button")
                            ) {
                                if (isProbingFirestore) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        color = EmeraldOnMint,
                                        strokeWidth = 2.dp
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Default.CloudDone,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = if (isMarathi) "कनेक्शन तपासा" else "Test Connection",
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }

                            OutlinedButton(
                                onClick = {
                                    SmartKrushiApp.ensureFirebaseInitialized(context)
                                    refreshTrigger++
                                    Toast.makeText(
                                        context,
                                        if (isMarathi) "फायरबेस क्रेडेन्शियल्स पुन्हा तपासले" else "Firebase credentials re-verified",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                },
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, EmeraldOutline),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("debug_reinit_firebase_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Refresh,
                                    contentDescription = null,
                                    tint = EmeraldMintAccent,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (isMarathi) "पुन्हा तपासा" else "Re-Verify SDK",
                                    color = EmeraldPrimaryText,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }

                // ============================================================
                // COPY DIAGNOSTIC REPORT BUTTON
                // ============================================================
                item {
                    EmeraldCard(
                        cornerRadius = 16.dp,
                        containerColor = EmeraldSurface,
                        borderColor = EmeraldOutline
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (isMarathi) "डीबग अहवाल कॉपी करा" else "Copy Diagnostic Summary",
                                    color = EmeraldPrimaryText,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp
                                )
                                Text(
                                    text = if (isMarathi) "प्रोजेक्ट ID, API Key Prefix आणि UID क्लिपबोर्डवर कॉपी करा" else "Copy Project ID, API Key Prefix & Auth status to clipboard",
                                    color = EmeraldSecondaryText,
                                    fontSize = 12.sp
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            OutlinedButton(
                                onClick = {
                                    val reportText = buildString {
                                        appendLine("=== SMART KRUSHI FIREBASE DEBUG INFO ===")
                                        appendLine("Production Verified: ${snapshot.isProductionCredentialsVerified}")
                                        appendLine("Project ID: ${snapshot.projectId}")
                                        appendLine("API Key Prefix: ${snapshot.apiKeyPrefix}")
                                        appendLine("Mobile SDK App ID: ${snapshot.applicationId}")
                                        appendLine("Storage Bucket: ${snapshot.storageBucket}")
                                        appendLine("GCM Sender ID: ${snapshot.gcmSenderId}")
                                        appendLine("Package Name: ${snapshot.packageName}")
                                        appendLine("Firestore DB: ${snapshot.firestoreDatabaseId}")
                                        appendLine("Auth Status: $authStatusText")
                                        appendLine("Firebase Auth UID: ${firebaseUser?.uid ?: "None"}")
                                        appendLine("Firebase Auth Email: ${firebaseUser?.email ?: "None"}")
                                    }
                                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                    clipboard?.setPrimaryClip(ClipData.newPlainText("SmartKrushi Debug Info", reportText))
                                    Toast.makeText(
                                        context,
                                        if (isMarathi) "डीबग माहिती कॉपी केली" else "Debug info copied to clipboard",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                },
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, EmeraldMintAccent),
                                modifier = Modifier.testTag("debug_copy_report_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.ContentCopy,
                                    contentDescription = null,
                                    tint = EmeraldMintAccent,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (isMarathi) "कॉपी" else "Copy",
                                    color = EmeraldMintAccent,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DiagnosticRow(
    icon: ImageVector,
    label: String,
    value: String,
    valueTestTag: String,
    badgeText: String? = null,
    badgeStatus: BadgeStatus = BadgeStatus.INFO
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        EmeraldIconBadge(
            icon = icon,
            size = 36.dp,
            iconSize = 18.dp,
            cornerRadius = 10.dp
        )
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = label,
                color = EmeraldSecondaryText,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium
            )
            Text(
                text = value,
                color = EmeraldPrimaryText,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace,
                modifier = Modifier.testTag(valueTestTag)
            )
        }
        if (badgeText != null) {
            StatusBadge(
                text = badgeText,
                status = badgeStatus
            )
        }
    }
}
