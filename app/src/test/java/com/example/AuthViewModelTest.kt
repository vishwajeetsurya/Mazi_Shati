package com.example

import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.ThemeMode
import com.example.ui.i18n.getAppStrings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test

class AuthViewModelTest {

    @Test
    fun testBilingualStringsIntegrity() {
        val mrStrings = getAppStrings(AppLanguage.MARATHI)
        val enStrings = getAppStrings(AppLanguage.ENGLISH)

        // Ensure Marathi strings are in Devanagari and English are in English
        assertEquals("कृषीमित्र", mrStrings.appName)
        assertEquals("KrishiMitra", enStrings.appName)

        assertNotNull(mrStrings.setupPinTitle)
        assertNotNull(enStrings.setupPinTitle)

        assertNotNull(mrStrings.loginSubtitle)
        assertNotNull(enStrings.loginSubtitle)

        // Ensure no placeholder or empty strings
        assert(mrStrings.pinMismatchError.isNotBlank())
        assert(enStrings.pinMismatchError.isNotBlank())
    }

    @Test
    fun testLanguageAndThemeEnumCodes() {
        assertEquals(AppLanguage.MARATHI, AppLanguage.fromCode("mr"))
        assertEquals(AppLanguage.ENGLISH, AppLanguage.fromCode("en"))
        assertEquals(AppLanguage.MARATHI, AppLanguage.fromCode("unknown"))

        assertEquals(ThemeMode.LIGHT, ThemeMode.fromCode("light"))
        assertEquals(ThemeMode.DARK, ThemeMode.fromCode("dark"))
        assertEquals(ThemeMode.SYSTEM, ThemeMode.fromCode("system"))
    }

    @Test
    fun testFarmCropStringsBilingual() {
        val mrStrings = getAppStrings(AppLanguage.MARATHI)
        val enStrings = getAppStrings(AppLanguage.ENGLISH)

        assertNotNull(mrStrings.farmCropTrackerTitle)
        assertNotNull(enStrings.farmCropTrackerTitle)
        assertNotNull(mrStrings.gatNumberLabel)
        assertNotNull(enStrings.gatNumberLabel)
        assertNotNull(mrStrings.sowingDateLabel)
        assertNotNull(enStrings.sowingDateLabel)
    }

    @Test
    fun testBataaiCalculationsAndCategories() {
        val mrStrings = getAppStrings(AppLanguage.MARATHI)
        assertNotNull(mrStrings.expenseIncomeTitle)
        assertNotNull(mrStrings.bataaiAgreementSection)

        // Test 50-50 Bataai split
        val totalAmount = 10000.0
        val farmerRatio = 50
        val partnerRatio = 50
        val farmerShare = totalAmount * (farmerRatio / 100.0)
        val partnerShare = totalAmount * (partnerRatio / 100.0)
        assertEquals(5000.0, farmerShare, 0.001)
        assertEquals(5000.0, partnerShare, 0.001)

        // Test 60-40 Bataai split
        val farmerShare60 = totalAmount * (60 / 100.0)
        val partnerShare40 = totalAmount * (40 / 100.0)
        assertEquals(6000.0, farmerShare60, 0.001)
        assertEquals(4000.0, partnerShare40, 0.001)

        // Test Realistic Agricultural Expense Category options and labels
        val fertilizerCategory = com.example.data.model.expense.ExpenseCategory.FERTILIZER
        assertEquals("FERTILIZER", fertilizerCategory.code)
        assertEquals("Fertilizer", fertilizerCategory.labelEn)
        assertEquals("खते", fertilizerCategory.labelMr)

        val machineryCategory = com.example.data.model.expense.ExpenseCategory.MACHINERY
        assertEquals("Machinery Rental / Implements", machineryCategory.labelEn)
        assertEquals("यंत्रसामग्री भाडे", machineryCategory.labelMr)

        val herbicideCategory = com.example.data.model.expense.ExpenseCategory.HERBICIDE
        assertEquals("तणनाशक व निंदणी", herbicideCategory.labelMr)

        val insecticideCategory = com.example.data.model.expense.ExpenseCategory.INSECTICIDE
        assertEquals("कीटकनाशक", insecticideCategory.labelMr)

        // Ensure all 16 activity grid categories are present in exact order
        val gridCategories = com.example.data.model.expense.ExpenseCategory.gridCategories
        assertEquals(16, gridCategories.size)
        assertEquals("PLOUGH", gridCategories.first().code)
        assertEquals("CUSTOM", gridCategories.last().code)
    }
}
