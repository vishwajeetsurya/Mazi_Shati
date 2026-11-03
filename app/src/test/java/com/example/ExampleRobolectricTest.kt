package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.preferences.UserPreferencesRepository
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ExampleRobolectricTest {

    private lateinit var context: Context
    private lateinit var repository: UserPreferencesRepository

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext<Context>()
        if (FirebaseApp.getApps(context).isEmpty()) {
            val testOptions = FirebaseOptions.Builder()
                .setApplicationId("1:1234567890:android:abcdef1234567890")
                .setApiKey("robolectric-test-key")
                .setProjectId("smartkrushi-robolectric-test")
                .build()
            FirebaseApp.initializeApp(context, testOptions)
        }
        repository = UserPreferencesRepository(context)
        repository.resetPinAndProfile()
    }

    @Test
    fun `read string from context`() {
        val appName = context.getString(R.string.app_name)
        assertEquals("KrishiMitra", appName)
    }

    @Test
    fun `secure registration hashes PIN and verifies correctly`() {
        assertFalse(repository.userProfile.value.isRegistered)

        // Save registration with 4-digit PIN
        repository.saveRegistration(
            farmerName = "Ramesh Kumar",
            phoneNumber = "9876543210",
            village = "Baramati",
            pin = "4321"
        )

        val profile = repository.userProfile.value
        assertTrue(profile.isRegistered)
        assertEquals("Ramesh Kumar", profile.farmerName)
        assertEquals("9876543210", profile.phoneNumber)
        assertTrue(profile.hasPin)

        // Verify correct PIN
        assertTrue(repository.verifyPin("4321"))

        // Verify incorrect PIN fails
        assertFalse(repository.verifyPin("0000"))
        assertFalse(repository.verifyPin("1234"))
    }

    @Test
    fun `plain text PIN is never stored in SharedPreferences`() {
        repository.saveRegistration(
            farmerName = "Suresh Patil",
            phoneNumber = "9123456780",
            village = "Pune",
            pin = "7890"
        )

        val prefs = context.getSharedPreferences("smartkrushi_farmer_prefs", Context.MODE_PRIVATE)
        // Verify key_pin does not exist as plain text
        assertFalse(prefs.contains("key_pin"))
        // Verify key_pin_hash exists and is a 64-char hex SHA-256 string
        assertTrue(prefs.contains("key_pin_hash"))
        val hash = prefs.getString("key_pin_hash", null)
        assertEquals(64, hash?.length)
    }

    @Test
    fun `reset profile clears registration and PIN`() {
        repository.saveRegistration(
            farmerName = "Anil More",
            phoneNumber = "9988776655",
            village = "Solapur",
            pin = "1122"
        )
        assertTrue(repository.userProfile.value.isRegistered)

        repository.resetPinAndProfile()

        val resetProfile = repository.userProfile.value
        assertFalse(resetProfile.isRegistered)
        assertEquals("", resetProfile.farmerName)
        assertFalse(resetProfile.hasPin)
        assertFalse(repository.verifyPin("1122"))
    }

    @Test
    fun `FarmCropViewModel instantiates safely without crash`() {
        val app = ApplicationProvider.getApplicationContext<android.app.Application>()
        val viewModel = com.example.ui.farm.FarmCropViewModel(app)
        org.junit.Assert.assertNotNull(viewModel)
        org.junit.Assert.assertNotNull(viewModel.uiState.value)
    }

    @Test
    fun `BataiViewModel instantiates safely without crash`() {
        val app = ApplicationProvider.getApplicationContext<android.app.Application>()
        val viewModel = com.example.ui.batai.BataiViewModel(app)
        org.junit.Assert.assertNotNull(viewModel)
        org.junit.Assert.assertNotNull(viewModel.uiState.value)
    }

    @Test
    fun `ReportPdfExporter generates readable PDF file and content Uri`() {
        val app = ApplicationProvider.getApplicationContext<android.app.Application>()
        val reportData = com.example.domain.report.CompleteFinancialReportData(
            totalExpensesPaise = 2500000L,
            allocatedCropExpensesPaise = 1800000L,
            unallocatedExpensesPaise = 700000L,
            grossSalesPaise = 5000000L,
            netProfitPaise = 2500000L
        )

        val pair = com.example.domain.report.ReportPdfExporter.generatePdfReport(
            context = app,
            reportData = reportData,
            farmName = "Ganga Sheti",
            seasonName = "Kharif 2026"
        )

        val file = pair.first
        val uri = pair.second

        assertTrue(file.exists())
        assertTrue(file.length() > 0)
        assertNotNull(uri)
    }
}
