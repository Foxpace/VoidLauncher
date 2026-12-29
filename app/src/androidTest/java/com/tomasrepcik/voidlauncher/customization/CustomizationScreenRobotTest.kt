package com.tomasrepcik.voidlauncher.customization

import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import com.tomasrepcik.voidlauncher.appearance.HomeAppearanceActions
import com.tomasrepcik.voidlauncher.appearance.HomeAppearanceState
import com.tomasrepcik.voidlauncher.design.theme.VoidLauncherTheme
import com.tomasrepcik.voidlauncher.launcher.action.TextAssistant
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class CustomizationScreenRobotTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun givenCustomizationScreen_whenSettingsActionsAreUsed_thenNavigationAndLicensesRemainAvailable() {
        // GIVEN
        var backRequests = 0
        var scheduleRequests = 0
        var privacyRequests = 0
        var tutorialRequests = 0
        composeRule.setContent {
            VoidLauncherTheme {
                CustomizationScreen(
                    state = CustomizationUiState(),
                    appearance = HomeAppearanceState(),
                    appearanceActions = HomeAppearanceActions(),
                    actions = CustomizationActions(
                        onBack = { backRequests += 1 },
                        onSetDefaultAssistant = {},
                        onEditShortcut = {},
                        onOpenSchedules = { scheduleRequests += 1 },
                        onOpenPrivacyPolicy = { privacyRequests += 1 },
                        onShowNavigationTutorial = { tutorialRequests += 1 },
                    ),
                )
            }
        }

        // WHEN
        composeRule.onNodeWithTag("customization_back_button")
            .assertIsDisplayed()
            .performClick()
        composeRule.onNodeWithTag("open_schedules_button")
            .assertIsDisplayed()
            .assertHasClickAction()
            .performClick()
        composeRule.onNodeWithTag("customization_root")
            .performScrollToNode(hasTestTag("show_navigation_tutorial_button"))
        composeRule.onNodeWithTag("show_navigation_tutorial_button")
            .assertIsDisplayed()
            .assertHasClickAction()
            .performClick()
        composeRule.onNodeWithTag("app_version")
            .performScrollTo()
            .assertIsDisplayed()
        composeRule.onNodeWithText("1.0 (1)")
            .assertIsDisplayed()
        composeRule.onNodeWithTag("privacy_policy_button")
            .performScrollTo()
            .assertIsDisplayed()
            .performClick()
        composeRule.onNodeWithTag("open_source_licenses_button")
            .performScrollTo()
            .assertIsDisplayed()
            .assertHasClickAction()
            .performClick()
        composeRule.onNodeWithTag("open_source_licenses_dialog").assertIsDisplayed()
        composeRule.onNodeWithText("VoidLauncher").assertIsDisplayed()
        composeRule.onNodeWithText("MIT License").assertIsDisplayed()
        composeRule.onNodeWithText("AndroidX").assertIsDisplayed()
        composeRule.onAllNodesWithText("Apache License 2.0").assertCountEquals(3)
        composeRule.onNodeWithText("Close").performClick()

        // THEN
        assertEquals(1, backRequests)
        assertEquals(1, scheduleRequests)
        assertEquals(1, privacyRequests)
        assertEquals(1, tutorialRequests)
    }

    @Test
    fun givenAssistantSettings_whenProviderIsChosenThenReset_thenTheCurrentChoiceIsShown() {
        // GIVEN
        val assistant = mutableStateOf<TextAssistant?>(null)
        composeRule.setContent {
            VoidLauncherTheme {
                CustomizationScreen(
                    state = CustomizationUiState(defaultAssistant = assistant.value),
                    appearance = HomeAppearanceState(),
                    appearanceActions = HomeAppearanceActions(),
                    actions = CustomizationActions(
                        onBack = {},
                        onSetDefaultAssistant = { assistant.value = it },
                        onEditShortcut = {},
                        onOpenSchedules = {},
                        onOpenPrivacyPolicy = {},
                        onShowNavigationTutorial = {},
                    ),
                )
            }
        }
        composeRule.onNodeWithTag("customization_root")
            .performScrollToNode(hasTestTag("default_assistant_button"))

        // WHEN
        composeRule.onNodeWithTag("default_assistant_button").performClick()
        composeRule.onNodeWithText("Claude").performClick()

        // THEN
        composeRule.onNodeWithText("Claude").assertIsDisplayed()
        assertEquals(TextAssistant.Claude, assistant.value)

        // WHEN
        composeRule.onNodeWithTag("default_assistant_button").performClick()
        composeRule.onNode(hasText("Ask every time") and hasAnyAncestor(isDialog())).performClick()

        // THEN
        composeRule.onNodeWithText("Ask every time").assertIsDisplayed()
        assertEquals(null, assistant.value)
    }

    @Test
    fun givenCustomBackground_whenColorsAreEnabledAndDefaultIsRestored_thenAppearanceChangesAreRequested() {
        // GIVEN
        var backgroundUri: String? = "unchanged"
        var useBackgroundColors = false
        composeRule.setContent {
            VoidLauncherTheme {
                CustomizationScreen(
                    state = CustomizationUiState(),
                    appearance = HomeAppearanceState(
                        backgroundUri = "content://images/background",
                    ),
                    appearanceActions = HomeAppearanceActions(
                        onRestoreDefault = { backgroundUri = null },
                        onUseBackgroundColorsChange = { useBackgroundColors = it },
                    ),
                    actions = CustomizationActions(
                        onBack = {},
                        onSetDefaultAssistant = {},
                        onEditShortcut = {},
                        onOpenSchedules = {},
                        onOpenPrivacyPolicy = {},
                        onShowNavigationTutorial = {},
                    ),
                )
            }
        }

        // WHEN
        composeRule.onNodeWithTag("use_background_colors_switch")
            .performScrollTo()
            .assertIsEnabled()
            .performClick()
        composeRule.onNodeWithTag("restore_default_background_button")
            .performScrollTo()
            .performClick()

        // THEN
        assertEquals(null, backgroundUri)
        assertEquals(true, useBackgroundColors)
    }
}
