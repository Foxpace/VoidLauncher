package com.tomasrepcik.voidlauncher.home

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotFocused
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.unit.dp
import com.tomasrepcik.voidlauncher.appcatalog.search.SearchTarget
import com.tomasrepcik.voidlauncher.appearance.HomeAppearanceState
import com.tomasrepcik.voidlauncher.design.theme.VoidLauncherTheme
import com.tomasrepcik.voidlauncher.drawer.AppDrawerActions
import com.tomasrepcik.voidlauncher.drawer.AppDrawerScreen
import com.tomasrepcik.voidlauncher.drawer.DrawerUiState
import com.tomasrepcik.voidlauncher.launcher.InstalledApp
import com.tomasrepcik.voidlauncher.launcher.ShortcutSlot
import com.tomasrepcik.voidlauncher.launcher.action.TextAssistant
import com.tomasrepcik.voidlauncher.testing.installedApp
import com.tomasrepcik.voidlauncher.testing.resolvedShortcut
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class HomeScreenRobotTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun givenHomeScreen_whenSearchingAndOpeningBrowser_thenPinnedAppsAndSearchActionsAreDisplayed() {
        // GIVEN
        val robot = HomeRobot(composeRule)
        robot.launch()

        // WHEN
        robot.enterSearch("spotify")
        robot.assertSearchActionsVisible()
        robot.tapBrowser()

        // THEN
        robot.assertHomeVisible()
        robot.assertSearchUnfocused()
        assertEquals(1, robot.browserSearchRequests)
    }

    @Test
    fun givenPrompt_whenKeyboardAssistantIsTapped_thenProviderCanBeChosenAfterKeyboardCloses() {
        // GIVEN
        val robot = HomeRobot(composeRule)
        robot.launch()

        TextAssistant.entries.forEach { assistant ->
            robot.enterSearch("Explain this")

            // WHEN
            robot.tapKeyboardAssistant()
            robot.assertAssistantPickerVisible()
            robot.assertSearchUnfocused()
            robot.chooseAssistant(assistant)

            // THEN
            assertEquals(SearchTarget.Assistant(assistant), robot.searchTargets.last())
            robot.assertSearchUnfocused()
        }
    }

    @Test
    fun givenDefaultAssistant_whenAiIsTappedTwice_thenBothPromptsSkipThePicker() {
        // GIVEN
        val robot = HomeRobot(composeRule, defaultAssistant = TextAssistant.Gemini)
        robot.launch()
        robot.enterSearch("First prompt")

        // WHEN
        robot.tapKeyboardAssistant()
        robot.enterSearch("Second prompt")
        composeRule.onNodeWithTag("home_assistant_button").performClick()

        // THEN
        robot.assertSearchUnfocused()
        assertEquals(List(2) { SearchTarget.Assistant(TextAssistant.Gemini) }, robot.searchTargets)
        composeRule.onNodeWithText("Choose AI assistant").assertDoesNotExist()
    }

    @Test
    fun givenLongDrawer_whenLetterIsTapped_thenTheSectionAppearsWithinOneFrame() {
        assertLetterJump(Modifier)
    }

    @Test
    fun givenLandscapeDrawer_whenLetterIsTapped_thenTheSectionAppearsWithinOneFrame() {
        assertLetterJump(Modifier.height(300.dp))
    }

    private fun assertLetterJump(window: Modifier) {
        // GIVEN
        val robot = DrawerRobot(composeRule)
        robot.launch(apps = List(180) { installedApp("App $it") } + installedApp("Zoom"), window = window)
        composeRule.waitForIdle()
        composeRule.mainClock.autoAdvance = false

        // WHEN
        composeRule.onNode(hasText("Z") and hasAnyAncestor(hasTestTag("drawer_alphabet_rail"))).performClick()
        composeRule.mainClock.advanceTimeByFrame()

        // THEN
        composeRule.onNodeWithText("Zoom").assertIsDisplayed()
    }

    @Test
    fun givenAppDrawer_whenFilteringApps_thenMatchingAppIsDisplayedWithoutAlphabetRail() {
        // GIVEN
        val robot = DrawerRobot(composeRule)
        robot.launch()

        // WHEN
        robot.filter("cam")

        // THEN
        robot.assertDrawerVisible()
        robot.assertAlphabetRailHidden()
    }

    @Test
    fun givenHomeWithoutApps_whenEmptyStateActionsAreTapped_thenNavigationIsRequested() {
        // GIVEN
        val robot = HomeRobot(composeRule)
        robot.launch(homeApps = emptyList())

        // WHEN
        robot.assertEmptyStateVisible()
        robot.tapAddApp()
        robot.tapEditSchedules()

        // THEN
        assertEquals(1, robot.drawerOpenRequests)
        assertEquals(1, robot.scheduleOpenRequests)
    }

    @Test
    fun givenActiveScheduleWithoutApps_whenEmptyStateIsShown_thenScheduleMessageIsDisplayed() {
        // GIVEN
        val robot = HomeRobot(composeRule)

        // WHEN
        robot.launch(homeApps = emptyList(), isScheduleActive = true)

        // THEN
        robot.assertScheduledEmptyStateVisible()
    }

    @Test
    fun givenPinnedHomeApp_whenAppIsTapped_thenAppOpenIsRequested() {
        // GIVEN
        val robot = HomeRobot(composeRule)
        robot.launch()

        // WHEN
        robot.tapHomeApp("Signal")

        // THEN
        assertEquals("Signal", robot.openedAppLabel)
    }

    @Test
    fun givenBottomShortcut_whenShortcutIsTapped_thenShortcutOpenIsRequested() {
        // GIVEN
        val robot = HomeRobot(composeRule)
        robot.launch()

        // WHEN
        robot.tapLeftShortcut()

        // THEN
        assertEquals(ShortcutSlot.LEFT, robot.openedShortcutSlot)
    }

    @Test
    fun givenAppDrawer_whenAppIsTapped_thenAppOpenIsRequested() {
        // GIVEN
        val robot = DrawerRobot(composeRule)
        robot.launch()

        // WHEN
        robot.tapApp("Camera")

        // THEN
        assertEquals("Camera", robot.openedAppLabel)
    }

    @Test
    fun givenUnpinnedSearchHint_whenLongPressed_thenAppCanBeAddedToHome() {
        // GIVEN
        val robot = HomeRobot(composeRule)
        robot.launch(suggestedApps = listOf(installedApp("Camera")))
        robot.enterSearch("camera")

        // WHEN
        robot.longPressSearchSuggestion("Camera")

        // THEN
        robot.assertSearchSuggestionActionsVisible()
        robot.tapAddToHome()
        assertEquals("Camera", robot.addedHomeAppLabel)
    }
}

class LandscapeHomeTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun givenSquareHome_whenWindowBecomesWiderThanTall_thenSearchMovesBelowApps() {
        // GIVEN
        val robot = HomeRobot(composeRule)
        robot.launch(window = Modifier.size(320.dp))
        val field = composeRule.onNodeWithTag("home_search_field")
        val app = composeRule.onNodeWithTag("home_app_Signal")
        assertTrue(field.fetchSemanticsNode().boundsInRoot.bottom <= app.fetchSemanticsNode().boundsInRoot.top)

        // WHEN
        composeRule.runOnIdle { robot.windowModifier = Modifier.size(320.dp, 316.dp) }

        // THEN
        assertTrue(app.fetchSemanticsNode().boundsInRoot.bottom <= field.fetchSemanticsNode().boundsInRoot.top)
    }

    @Test
    fun givenLandscapeHome_whenHoldingAnIconWithoutDragging_thenTheMenuOpens() {
        // GIVEN
        val robot = HomeRobot(composeRule)
        robot.launch(window = Modifier.height(300.dp))

        // WHEN
        composeRule.onNodeWithTag("home_app_Signal").performTouchInput { longClick() }

        // THEN
        composeRule.onNodeWithText("Remove from Home").assertIsDisplayed()
        composeRule.onNodeWithText("Uninstall").assertIsDisplayed()
    }

    @Test
    fun givenFiveSearchMatches_whenTappingTheLastIcon_thenAllFitInOneRowAndTheAppOpens() {
        // GIVEN
        val robot = HomeRobot(composeRule)
        val labels = listOf("Mail", "Maps", "Meet", "Messages", "Music")
        robot.launch(
            window = Modifier.height(300.dp),
            suggestedApps = labels.map { installedApp(it) },
            initialQuery = "m",
        )
        val matches = labels.map { composeRule.onNodeWithTag("home_search_suggestion_$it") }
        val bounds = matches.map { it.assertIsDisplayed().fetchSemanticsNode().boundsInRoot }
        val field = composeRule.onNodeWithTag("home_search_field").fetchSemanticsNode().boundsInRoot

        // WHEN
        matches.last().performClick()

        // THEN
        assertTrue(bounds.all { it.top == bounds.first().top && it.bottom <= field.top })
        assertTrue(bounds.zipWithNext().all { (left, right) -> left.right <= right.left })
        assertEquals("Music", robot.openedAppLabel)
    }

    @Test
    fun givenLandscapeHome_whenSwipingUpFromSearch_thenGridStaysAboveFocusedField() {
        // GIVEN
        val robot = HomeRobot(composeRule)
        robot.launch(window = Modifier.height(300.dp))
        val first = composeRule.onNodeWithTag("home_app_Signal").fetchSemanticsNode().boundsInRoot
        val second = composeRule.onNodeWithTag("home_app_Spotify").fetchSemanticsNode().boundsInRoot
        val search = composeRule.onNodeWithTag("home_search_field")
        val fieldBounds = search.fetchSemanticsNode().boundsInRoot

        // WHEN
        search.performTouchInput { swipeUp() }

        // THEN
        assertTrue("$first beside $second", first.right <= second.left)
        assertEquals(first.top, second.top, 1f)
        assertTrue(first.bottom < fieldBounds.top)
        search.assertIsFocused()
    }

    @Test
    fun givenLandscapeHome_whenSwipingLeftAcrossIcons_thenDrawerOpens() {
        // GIVEN
        val robot = HomeRobot(composeRule)
        robot.launch(window = Modifier.height(300.dp))

        // WHEN
        composeRule.onNodeWithTag("home_primary_apps").performTouchInput { swipeLeft() }

        // THEN
        assertEquals(1, robot.drawerOpenRequests)
    }

    @Test
    fun givenLandscapeHome_whenDraggingAnIconLeft_thenItMovesWithoutOpeningTheDrawer() {
        // GIVEN
        val robot = HomeRobot(composeRule)
        robot.launch(window = Modifier.height(300.dp))
        val first = composeRule.onNodeWithTag("home_app_Signal").fetchSemanticsNode().boundsInRoot
        val second = composeRule.onNodeWithTag("home_app_Spotify")
        val delta = first.center - second.fetchSemanticsNode().boundsInRoot.center

        // WHEN
        second.performTouchInput {
            down(center)
            moveBy(Offset.Zero, delayMillis = 750)
            moveBy(delta / 4f)
            moveBy(delta / 4f)
            moveBy(delta / 2f)
            up()
        }

        // THEN
        composeRule.waitForIdle()
        assertEquals(1 to 0, robot.reorder)
        assertEquals(0, robot.drawerOpenRequests)
    }
}

private class HomeRobot(
    private val composeRule: androidx.compose.ui.test.junit4.ComposeContentTestRule,
    private val defaultAssistant: TextAssistant? = null,
) {
    var reorder: Pair<Int, Int>? = null
        private set
    var drawerOpenRequests = 0
        private set
    var scheduleOpenRequests = 0
        private set
    val searchTargets = mutableListOf<SearchTarget>()
    var browserSearchRequests = 0
        private set
    var openedAppLabel: String? = null
        private set
    var openedShortcutSlot: ShortcutSlot? = null
        private set
    var addedHomeAppLabel: String? = null
        private set

    var windowModifier by mutableStateOf<Modifier>(Modifier)

    fun launch(
        homeApps: List<InstalledApp> = listOf(installedApp("Signal"), installedApp("Spotify")),
        suggestedApps: List<InstalledApp> = emptyList(),
        isScheduleActive: Boolean = false,
        window: Modifier = Modifier,
        initialQuery: String = "",
    ) {
        windowModifier = window
        composeRule.setContent {
            Box(windowModifier) {
                VoidLauncherTheme {
                    var query by remember { mutableStateOf(initialQuery) }
                    HomeScreen(
                        state = HomeUiState(
                            query = query,
                            defaultAssistant = defaultAssistant,
                            homeApps = homeApps,
                            homeAppKeys = homeApps.mapTo(mutableSetOf()) { it.key },
                            searchSuggestions = suggestedApps.filter { app ->
                                app.label.contains(query, ignoreCase = true)
                            },
                            isScheduleActive = isScheduleActive,
                            isLoading = false,
                            shortcuts = listOf(
                                resolvedShortcut(ShortcutSlot.LEFT),
                                resolvedShortcut(ShortcutSlot.RIGHT),
                            ),
                        ),
                        appearance = HomeAppearanceState(),
                        actions = HomeActions(
                            onQueryChange = { query = it },
                            onSearch = { target ->
                                searchTargets += target
                                query = ""
                                if (target == SearchTarget.Browser) browserSearchRequests += 1
                            },
                            onAppClicked = { openedAppLabel = it.label },
                            onShortcutClicked = { openedShortcutSlot = it.slot },
                            onOpenDrawer = { drawerOpenRequests += 1 },
                            onOpenSchedules = { scheduleOpenRequests += 1 },
                            onAddHomeApp = { addedHomeAppLabel = it.label },
                            onRemoveHomeApp = {},
                            onRenameHomeApp = { _, _ -> },
                            onUninstallApp = {},
                            onReorderHomeApps = { from, target -> reorder = from to target },
                        ),
                    )
                }
            }
        }
    }

    fun assertHomeVisible() {
        composeRule.onNodeWithTag("home_root").assertIsDisplayed()
        composeRule.onNodeWithTag("home_primary_apps").assertIsDisplayed()
    }

    fun assertSearchActionsVisible() {
        composeRule.onNodeWithTag("home_play_store_button").assertIsDisplayed()
        composeRule.onNodeWithTag("home_maps_button").assertIsDisplayed()
        composeRule.onNodeWithTag("home_browser_button").assertIsDisplayed()
        composeRule.onNodeWithTag("home_keyboard_play_store_button").assertIsDisplayed()
        composeRule.onNodeWithTag("home_keyboard_maps_button").assertIsDisplayed()
        composeRule.onNodeWithTag("home_keyboard_browser_button").assertIsDisplayed()
    }

    fun enterSearch(text: String) {
        composeRule.onNodeWithTag("home_search_field").performClick().performTextInput(text)
    }

    fun assertSearchUnfocused() {
        composeRule.onNodeWithTag("home_search_field").assertIsNotFocused()
    }

    fun tapKeyboardAssistant() {
        val button = composeRule.onNodeWithTag("home_keyboard_assistant_button")
        composeRule.waitUntil(timeoutMillis = 5_000) { button.isDisplayed() }
        button.performClick()
    }

    fun assertAssistantPickerVisible() {
        composeRule.onNodeWithText("Choose AI assistant").assertIsDisplayed()
    }

    fun chooseAssistant(target: TextAssistant) {
        composeRule.onNodeWithTag("home_assistant_$target").performClick()
    }

    fun tapBrowser() {
        composeRule.onNodeWithTag("home_browser_button").performClick()
    }

    fun tapAddApp() {
        composeRule.onNodeWithTag("home_add_app_button").performClick()
    }

    fun longPressSearchSuggestion(label: String) {
        composeRule.onNodeWithTag("home_search_suggestion_$label").performTouchInput {
            longClick()
        }
    }

    fun assertSearchSuggestionActionsVisible() {
        composeRule.onNodeWithText("Add to Home").assertIsDisplayed()
        composeRule.onNodeWithText("Uninstall").assertIsDisplayed()
    }

    fun tapAddToHome() {
        composeRule.onNodeWithText("Add to Home").performClick()
    }

    fun assertEmptyStateVisible() {
        composeRule.onNodeWithTag("home_empty_state").assertIsDisplayed()
        composeRule.onNodeWithText("No apps to show").assertIsDisplayed()
        composeRule.onNodeWithText("Open app list").assertIsDisplayed()
        composeRule.onNodeWithText("Edit app schedules").assertIsDisplayed()
    }

    fun tapEditSchedules() {
        composeRule.onNodeWithTag("home_edit_schedules_button").performClick()
    }

    fun assertScheduledEmptyStateVisible() {
        composeRule.onNodeWithTag("home_empty_state").assertIsDisplayed()
        composeRule.onNodeWithText("This schedule has no available apps right now.")
            .assertIsDisplayed()
    }

    fun tapHomeApp(label: String) {
        composeRule.onNodeWithTag("home_app_$label").performClick()
    }

    fun tapLeftShortcut() {
        composeRule.onNodeWithTag("shortcut_LEFT").performClick()
    }
}

private class DrawerRobot(
    private val composeRule: androidx.compose.ui.test.junit4.ComposeContentTestRule,
) {
    var openedAppLabel: String? = null
        private set

    fun launch(
        apps: List<InstalledApp> = listOf(installedApp("Camera"), installedApp("Chrome"), installedApp("Signal")),
        window: Modifier = Modifier,
    ) {
        composeRule.setContent {
            VoidLauncherTheme {
                var query by remember { mutableStateOf("") }
                val visibleApps = apps.filter { app ->
                    app.label.contains(query, ignoreCase = true)
                }
                Box(window) {
                    AppDrawerScreen(
                        state = DrawerUiState(
                            query = query,
                            apps = visibleApps,
                            sectionLetters = visibleApps.associate { app ->
                                app.key to app.label.first()
                            },
                            alphabetIndex = visibleApps
                                .map { app -> app.label.first() }
                                .distinct()
                                .associateWith { letter ->
                                    visibleApps.indexOfFirst { app -> app.label.first() == letter }
                                },
                        ),
                        actions = AppDrawerActions(
                            onBack = {},
                            onOpenSettings = {},
                            onQueryChange = { query = it },
                            onAppClicked = { openedAppLabel = it.label },
                            onAddHomeApp = {},
                            onRemoveHomeApp = {},
                            onUninstallApp = {},
                        ),
                    )
                }
            }
        }
    }

    fun assertDrawerVisible() {
        composeRule.onNodeWithTag("drawer_root").assertIsDisplayed()
        composeRule.onNodeWithTag("drawer_search_field").assertIsDisplayed()
        composeRule.onNodeWithText("Camera").assertIsDisplayed()
    }

    fun filter(text: String) {
        composeRule.onNodeWithTag("drawer_search_field").performTextInput(text)
    }

    fun assertAlphabetRailHidden() {
        composeRule.onAllNodesWithTag("drawer_alphabet_rail").assertCountEquals(0)
    }

    fun tapApp(label: String) {
        composeRule.onNodeWithText(label).performClick()
    }
}
