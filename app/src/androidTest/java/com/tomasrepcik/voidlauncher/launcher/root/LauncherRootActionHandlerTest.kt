package com.tomasrepcik.voidlauncher.launcher.root

import androidx.compose.material3.SnackbarHostState
import androidx.compose.ui.test.junit4.v2.createComposeRule
import com.tomasrepcik.voidlauncher.launcher.action.LauncherAction
import com.tomasrepcik.voidlauncher.launcher.action.LauncherActionExecutor
import com.tomasrepcik.voidlauncher.launcher.LauncherRootAction
import com.tomasrepcik.voidlauncher.testing.installedApp
import kotlinx.coroutines.flow.MutableSharedFlow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class LauncherRootActionHandlerTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val actions = MutableSharedFlow<LauncherRootAction>(extraBufferCapacity = 1)
    private val snackbar = SnackbarHostState()
    private val openedPackages = mutableListOf<String?>()

    private fun showRoot() {
        val handler = LauncherRootActionHandler(
            actionExecutor = LauncherActionExecutor(
                copyText = {},
                openApp = { openedPackages.add(it.component?.packageName) },
                installedApplicationFlags = { 0 },
            ),
            reportUnexpectedError = {},
            errorMessage = { "Something went wrong" },
            recoveryMessage = { null },
            appAddedToHomeMessage = { "Done" },
        )

        composeRule.setContent {
            HandleRootActions(
                actions = actions,
                snackbarHostState = snackbar,
                handler = handler,
            )
        }
        composeRule.waitForIdle()
    }

    @Test
    fun givenRootActionStream_whenMessageIsEmitted_thenSnackbarShowsFeedback() {
        // GIVEN
        showRoot()

        // WHEN
        composeRule.runOnIdle {
            assertTrue(actions.tryEmit(LauncherRootAction.ShowMessage("Saved")))
        }
        composeRule.waitUntil {
            snackbar.currentSnackbarData?.visuals?.message == "Saved"
        }

        // THEN
        assertEquals("Saved", snackbar.currentSnackbarData?.visuals?.message)
    }

    @Test
    fun givenVisibleConfirmation_whenAppIsTapped_thenItOpensBeforeTheConfirmationExpires() {
        // GIVEN
        showRoot()
        val app = installedApp("Example")
        composeRule.runOnIdle {
            assertTrue(actions.tryEmit(LauncherRootAction.ShowAppAddedConfirmation(app.label)))
        }
        composeRule.waitUntil { snackbar.currentSnackbarData != null }

        // WHEN
        composeRule.runOnIdle {
            assertTrue(actions.tryEmit(LauncherRootAction.Open(LauncherAction.LaunchInstalledApp(app))))
        }

        // THEN
        composeRule.runOnIdle {
            assertEquals(listOf(app.key.packageName), openedPackages)
        }
    }
}
