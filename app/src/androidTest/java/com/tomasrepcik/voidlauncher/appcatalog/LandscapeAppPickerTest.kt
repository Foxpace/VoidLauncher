package com.tomasrepcik.voidlauncher.appcatalog

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertHeightIsEqualTo
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeRight
import androidx.compose.ui.unit.dp
import com.tomasrepcik.voidlauncher.design.theme.VoidLauncherTheme
import com.tomasrepcik.voidlauncher.drawer.AppDrawerActions
import com.tomasrepcik.voidlauncher.drawer.AppDrawerScreen
import com.tomasrepcik.voidlauncher.drawer.DrawerUiState
import com.tomasrepcik.voidlauncher.launcher.ShortcutSlot
import com.tomasrepcik.voidlauncher.schedule.editor.ScheduleEditorAction
import com.tomasrepcik.voidlauncher.schedule.editor.ScheduleEditorScreen
import com.tomasrepcik.voidlauncher.schedule.editor.ScheduleEditorUiState
import com.tomasrepcik.voidlauncher.shortcuts.picker.ShortcutPickerActions
import com.tomasrepcik.voidlauncher.shortcuts.picker.ShortcutPickerScreen
import com.tomasrepcik.voidlauncher.shortcuts.picker.ShortcutPickerUiState
import com.tomasrepcik.voidlauncher.testing.installedApp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class LandscapeAppPickerTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val camera = installedApp("Camera")
    private val apps = listOf(camera, installedApp("Calendar"))

    @Test
    fun givenDrawer_whenSwipingRightAcrossResults_thenDrawerCloses() {
        // GIVEN
        var closed = false
        landscape {
            AppDrawerScreen(
                state = DrawerUiState(apps = apps, isLoading = false),
                actions = AppDrawerActions(
                    onBack = { closed = true },
                    onOpenSettings = {},
                    onQueryChange = {},
                    onAppClicked = {},
                    onAddHomeApp = {},
                    onRemoveHomeApp = {},
                    onUninstallApp = {},
                ),
            )
        }

        // WHEN
        assertCompactFilter("drawer_search_field")
        composeRule.onNodeWithTag("picker_apps").performTouchInput { swipeRight() }

        // THEN
        assertTrue(closed)
    }

    @Test
    fun givenSchedulePicker_whenChoosingAnAppAndFinishing_thenSelectionAndCloseAreRequested() {
        // GIVEN
        val actions = mutableListOf<ScheduleEditorAction>()
        landscape {
            ScheduleEditorScreen(
                state = ScheduleEditorUiState(isAppPickerOpen = true, installedApps = apps, isLoading = false),
                onBack = {},
                onAction = { actions.add(it) },
            )
        }

        // WHEN
        assertCompactFilter("schedule_app_search")
        composeRule.onNodeWithText("Camera").performClick()
        composeRule.onNodeWithTag("schedule_app_picker_done").performClick()

        // THEN
        assertEquals(listOf(ScheduleEditorAction.ToggleApp(camera.key), ScheduleEditorAction.CloseAppPicker), actions)
    }

    @Test
    fun givenShortcutPicker_whenTypingInTheBottomField_thenTheQueryIsSent() {
        // GIVEN
        var query = ""
        landscape {
            ShortcutPickerScreen(
                slot = ShortcutSlot.LEFT,
                state = ShortcutPickerUiState(apps = apps, isLoading = false),
                actions = ShortcutPickerActions(
                    onBack = {},
                    onQueryChange = { query = it },
                    onContactsSelected = {},
                    onCameraSelected = {},
                    onAppSelected = {},
                ),
            )
        }

        // WHEN
        assertCompactFilter("shortcut_app_search")
        composeRule.onNodeWithTag("shortcut_app_search").performTextInput("ca")

        // THEN
        assertEquals("ca", query)
    }

    private fun landscape(content: @Composable () -> Unit) {
        composeRule.setContent {
            Box(Modifier.height(300.dp)) {
                VoidLauncherTheme(content)
            }
        }
    }

    private fun assertCompactFilter(tag: String) {
        val field = composeRule.onNodeWithTag(tag).assertIsDisplayed().assertHeightIsEqualTo(48.dp)
        val grid = composeRule.onNodeWithTag("picker_apps").assertIsDisplayed()
        assertTrue(grid.fetchSemanticsNode().boundsInRoot.bottom <= field.fetchSemanticsNode().boundsInRoot.top)
    }
}
