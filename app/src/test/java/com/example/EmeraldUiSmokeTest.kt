package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.example.ui.auth.AuthScreen
import com.example.ui.auth.AuthTab
import com.example.ui.auth.AuthUiState
import com.example.ui.components.BottomNavItemData
import com.example.ui.components.EmeraldBottomNavigationBar
import com.example.ui.dashboard.DashboardScreen
import com.example.ui.dashboard.DashboardSummaryUiState
import com.example.ui.i18n.AppLanguage
import com.example.ui.theme.KrishiMitraTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w411dp-h891dp")
class EmeraldUiSmokeTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun dashboardScreen_rendersDeepEmeraldFintechHierarchy_english() {
        var clickedReports = false
        var clickedBatai = false

        val authState = AuthUiState(
            isAuthenticated = true,
            registeredFarmerName = "Vishwajeet",
            registeredPhone = "9876543210",
            registeredVillage = "Dhondi Pimpalgaon",
            language = AppLanguage.ENGLISH
        )
        val summaryState = DashboardSummaryUiState(
            totalIncome = 858379.0,
            totalExpense = 307886.0,
            netProfit = 142500.0,
            ownerIncome = 500000.0,
            ownerExpense = 200000.0,
            ownerNetProfit = 300000.0,
            bataiIncome = 358379.0,
            bataiExpense = 107886.0,
            bataiNetProfit = 250493.0,
            bataiOwnerShare = 125246.5,
            bataiPartnerShare = 125246.5,
            bataiNetSettlement = -15000.0,
            farmsCount = 2,
            ownerFarmsCount = 1,
            bataiFarmsCount = 1,
            activeCropsCount = 2,
            workersCount = 4,
            totalAcres = 27.0,
            ownerAcres = 15.0,
            bataiAcres = 12.0,
            primaryFarmLocation = "Dhondi Pimpalgaon",
            activeCropNames = listOf("Soybean", "Tur")
        )

        composeTestRule.setContent {
            KrishiMitraTheme {
                DashboardScreen(
                    state = authState,
                    dashboardSummaryState = summaryState,
                    onLogout = {},
                    onNavigateToCrops = {},
                    onNavigateToExpenses = {},
                    onNavigateToInventory = {},
                    onNavigateToLabour = {},
                    onNavigateToBatai = { clickedBatai = true },
                    onNavigateToReports = { clickedReports = true },
                    onSyncClick = {},
                    onToggleLanguage = {},
                    onSetThemeMode = {}
                )
            }
        }

        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("dashboard_menu_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("dashboard_profile_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("dashboard_scope_owner").assertIsDisplayed()
        composeTestRule.onNodeWithTag("dashboard_scope_batai").assertIsDisplayed()
        composeTestRule.onNodeWithText("SMART KRUSHI • KHARIF 2026").assertIsDisplayed()
        composeTestRule.onNodeWithText("OWNER FARMS NET PROFIT").assertIsDisplayed()
        composeTestRule.onNodeWithText("1 Owner Farms • 15 Acres").assertIsDisplayed()

        composeTestRule.onNodeWithTag("kpi_total_income_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("kpi_total_expenses_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("quick_action_reports").assertIsDisplayed()
        composeTestRule.onNodeWithTag("quick_action_bataai").assertIsDisplayed()
        composeTestRule.onNodeWithTag("quick_action_stock").assertIsDisplayed()
        composeTestRule.onNodeWithTag("quick_action_machinery").assertIsDisplayed()

        // Switch to Batai Farms mode and verify strict Batai settlement/shares view
        composeTestRule.onNodeWithTag("dashboard_scope_batai").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("BATAI NET SETTLEMENT").assertIsDisplayed()
        composeTestRule.onNodeWithTag("kpi_batai_owner_share_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("kpi_batai_partner_share_card").assertIsDisplayed()

        composeTestRule.onNodeWithTag("cycle_overview_card").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("season_summary_banner").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("Report").performScrollTo().assertIsDisplayed()

        composeTestRule.onNodeWithTag("quick_action_bataai").performScrollTo().performClick()
        composeTestRule.onNodeWithText("Report").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        assertEquals(true, clickedBatai)
        assertEquals(true, clickedReports)
    }

    @Test
    fun authScreen_rendersLoginAndRegisterTabsCleanly() {
        var selectedTab = AuthTab.LOGIN

        composeTestRule.setContent {
            KrishiMitraTheme {
                AuthScreen(
                    state = AuthUiState(
                        selectedTab = selectedTab,
                        language = AppLanguage.ENGLISH
                    ),
                    onSelectTab = { selectedTab = it },
                    onRegFarmerNameChange = {},
                    onRegPhoneChange = {},
                    onRegVillageChange = {},
                    onRegPinChange = {},
                    onRegConfirmPinChange = {},
                    onRegisterSubmit = {},
                    onLoginPhoneChange = {},
                    onLoginPinChange = {},
                    onLoginSubmit = {},
                    onToggleLanguage = {},
                    onSetThemeMode = {},
                    onShowResetDialog = {},
                    onConfirmReset = {}
                )
            }
        }

        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("tab_login").assertIsDisplayed()
        composeTestRule.onNodeWithTag("tab_register").assertIsDisplayed()
        composeTestRule.onNodeWithTag("login_phone_input").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("login_pin_input").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("login_submit_button").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("language_toggle_en").assertIsDisplayed()
        composeTestRule.onNodeWithTag("language_toggle_mr").assertIsDisplayed()
    }

    @Test
    fun emeraldBottomNavigationBar_rendersFiveRootTabs() {
        var selectedRoute = AppRoutes.HOME
        val items = RootBottomTab.entries.map { tab ->
            BottomNavItemData(
                route = tab.route,
                label = tab.labelEn,
                icon = tab.icon,
                testTag = "bottom_nav_${tab.route}"
            )
        }

        composeTestRule.setContent {
            KrishiMitraTheme {
                EmeraldBottomNavigationBar(
                    items = items,
                    selectedRoute = selectedRoute,
                    onItemSelected = { selectedRoute = it.route }
                )
            }
        }

        composeTestRule.waitForIdle()

        RootBottomTab.entries.forEach { tab ->
            composeTestRule.onNodeWithTag("bottom_nav_${tab.route}").assertIsDisplayed()
        }

        composeTestRule.onNodeWithTag("bottom_nav_${AppRoutes.BATAI}").performClick()
        composeTestRule.waitForIdle()
        assertEquals(AppRoutes.BATAI, selectedRoute)
    }
}
