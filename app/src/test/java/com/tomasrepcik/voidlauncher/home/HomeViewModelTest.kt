package com.tomasrepcik.voidlauncher.home

import com.google.common.truth.Truth.assertThat
import com.tomasrepcik.voidlauncher.appcatalog.action.HandleAppSelection
import com.tomasrepcik.voidlauncher.launcher.ShortcutSlot
import com.tomasrepcik.voidlauncher.launcher.action.LauncherAction
import com.tomasrepcik.voidlauncher.launcher.action.TextAssistant
import com.tomasrepcik.voidlauncher.schedule.data.AppScheduleResolver
import com.tomasrepcik.voidlauncher.appcatalog.search.InstalledAppSearch
import com.tomasrepcik.voidlauncher.appcatalog.search.SearchTarget
import com.tomasrepcik.voidlauncher.launcher.LauncherRootAction
import com.tomasrepcik.voidlauncher.testing.MainDispatcherRule
import com.tomasrepcik.voidlauncher.testing.appSchedule
import com.tomasrepcik.voidlauncher.testing.installedApp
import com.tomasrepcik.voidlauncher.testing.launcherRepository
import com.tomasrepcik.voidlauncher.testing.homeAppsRepository
import com.tomasrepcik.voidlauncher.testing.installedAppsRepository
import com.tomasrepcik.voidlauncher.testing.preferencesRepository
import com.tomasrepcik.voidlauncher.testing.scheduleRepository
import com.tomasrepcik.voidlauncher.testing.shortcutRepository
import com.tomasrepcik.voidlauncher.testing.readyState
import com.tomasrepcik.voidlauncher.testing.resolvedShortcut
import com.tomasrepcik.voidlauncher.testing.startCollecting
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test
import java.time.Clock
import java.time.LocalDateTime
import java.time.ZoneOffset
import com.tomasrepcik.voidlauncher.testing.PlannedRepositoryFailures

@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @Test
    fun givenHomeNavigationActions_whenSent_thenViewModelExposesRootDestinations() =
        runTest(mainDispatcherRule.dispatcher) {
            // GIVEN
            val repository = launcherRepository()
            advanceUntilIdle()
            val subject = repository.homeViewModel()
            val navigation = async { subject.navigation.take(2).toList() }

            // WHEN
            subject.onAction(HomeAction.OpenDrawer)
            subject.onAction(HomeAction.OpenSchedules)
            advanceUntilIdle()

            // THEN
            assertThat(navigation.await()).containsExactly(
                HomeNavigationEvent.OpenDrawer,
                HomeNavigationEvent.OpenSchedules,
            ).inOrder()
        }

    @Test
    fun givenReadyRepository_whenHomeSearchRuns_thenContentSuggestionsAndActionsAreExposed() =
        runTest(mainDispatcherRule.dispatcher) {
            // GIVEN
            val spotify = installedApp("Spotify")
            val maps = installedApp("Maps")
            val shortcuts = listOf(
                resolvedShortcut(ShortcutSlot.RIGHT),
                resolvedShortcut(ShortcutSlot.LEFT),
            )
            val repository = launcherRepository(
                installedApps = listOf(spotify, maps),
                pinnedApps = listOf(spotify),
                shortcuts = shortcuts,
            )
            advanceUntilIdle()
            val subject = repository.homeViewModel()
            startCollecting(subject.uiState)

            // WHEN
            subject.onAction(HomeAction.QueryChanged("spot"))
            advanceUntilIdle()
            val suggestionsBeforeSearch = subject.uiState.value.searchSuggestions
            val action = async { subject.rootActions.first() }
            subject.onAction(HomeAction.Search(SearchTarget.BestMatch))
            advanceUntilIdle()

            // THEN
            assertThat(subject.uiState.value.homeApps).containsExactly(spotify)
            val state = subject.uiState.value
            val slots = state.shortcuts.map { it.slot }
            assertThat(slots)
                .containsExactly(ShortcutSlot.LEFT, ShortcutSlot.RIGHT).inOrder()
            val firstSuggestion = suggestionsBeforeSearch.first()
            assertThat(firstSuggestion).isEqualTo(spotify)
            assertThat(subject.uiState.value.isLoading).isFalse()
            assertThat(subject.uiState.value.query).isEmpty()
            assertThat(subject.uiState.value.searchSuggestions).isEmpty()
            assertThat(action.await()).isEqualTo(
                LauncherRootAction.Open(LauncherAction.LaunchInstalledApp(spotify))
            )
        }

    @Test
    fun givenHomeSearch_whenDefaultAssistantChanges_thenHomeReflectsTheCurrentChoice() =
        runTest(mainDispatcherRule.dispatcher) {
            // GIVEN
            val repository = launcherRepository()
            val preferences = repository.preferencesRepository()
            val subject = repository.homeViewModel()
            startCollecting(subject.uiState)
            advanceUntilIdle()

            // WHEN
            preferences.setDefaultAssistant(TextAssistant.Gemini)
            advanceUntilIdle()

            // THEN
            assertThat(subject.uiState.value.defaultAssistant).isEqualTo(TextAssistant.Gemini)

            // WHEN
            preferences.setDefaultAssistant(null)
            advanceUntilIdle()

            // THEN
            assertThat(subject.uiState.value.defaultAssistant).isNull()
        }

    @Test
    fun givenText_whenEachDestinationIsOpened_thenQueryAndSuggestionsAreCleared() =
        runTest(mainDispatcherRule.dispatcher) {
            // GIVEN
            val repository = launcherRepository()
            advanceUntilIdle()
            val subject = repository.homeViewModel()
            startCollecting(subject.uiState)
            val targets = listOf(
                SearchTarget.BestMatch,
                SearchTarget.Browser,
                SearchTarget.Maps,
                SearchTarget.PlayStore,
            )
            (targets + TextAssistant.entries.map(SearchTarget::Assistant)).forEach { target ->
                subject.onAction(HomeAction.QueryChanged("  coffee & cake  "))
                advanceUntilIdle()

                // WHEN
                subject.onAction(HomeAction.Search(target))
                advanceUntilIdle()

                // THEN
                assertThat(subject.uiState.value.query).isEmpty()
                assertThat(subject.uiState.value.searchSuggestions).isEmpty()
                assertThat(subject.rootActions.first()).isEqualTo(
                    LauncherRootAction.Open(
                        InstalledAppSearch().resolve(target, "coffee & cake", emptyList())!!,
                    ),
                )
            }
        }

    @Test
    fun givenActiveSearch_whenShortcutIsOpened_thenQueryIsCleared() =
        runTest(mainDispatcherRule.dispatcher) {
            // GIVEN
            val repository = launcherRepository()
            advanceUntilIdle()
            val subject = repository.homeViewModel()
            startCollecting(subject.uiState)
            subject.onAction(HomeAction.QueryChanged("coffee"))
            advanceUntilIdle()

            // WHEN
            subject.onAction(HomeAction.OpenShortcut(resolvedShortcut(ShortcutSlot.LEFT)))
            advanceUntilIdle()

            // THEN
            assertThat(subject.uiState.value.query).isEmpty()
        }

    @Test
    fun givenUnavailableAppCatalog_whenAssistantIsSelected_thenPromptStillOpens() =
        runTest(mainDispatcherRule.dispatcher) {
            // GIVEN
            val repository = launcherRepository(failures = PlannedRepositoryFailures(initializationCount = 1))
            advanceUntilIdle()
            val subject = repository.homeViewModel()
            subject.onAction(HomeAction.QueryChanged("Explain Kotlin"))

            // WHEN
            subject.onAction(HomeAction.Search(SearchTarget.Assistant(TextAssistant.Claude)))
            advanceUntilIdle()

            // THEN
            assertThat(subject.rootActions.first()).isEqualTo(
                LauncherRootAction.Open(
                    LauncherAction.AskAssistant(
                        TextAssistant.Claude,
                        "Explain Kotlin",
                    ),
                ),
            )
        }

    @Test
    fun givenBlankQuery_whenSearchRuns_thenFeedbackIsEmittedOutsideErrorState() =
        runTest(mainDispatcherRule.dispatcher) {
            // GIVEN
            val repository = launcherRepository()
            advanceUntilIdle()
            val subject = repository.homeViewModel()
            val feedback = async { subject.rootActions.first() }

            // WHEN
            subject.onAction(HomeAction.Search(SearchTarget.BestMatch))
            advanceUntilIdle()

            // THEN
            assertThat(feedback.await())
                .isEqualTo(LauncherRootAction.ShowMessage("Type a query first."))
        }

    @Test
    fun givenActiveSearch_whenSuggestedAppIsOpened_thenSearchIsCleared() =
        runTest(mainDispatcherRule.dispatcher) {
            // GIVEN
            val camera = installedApp("Camera")
            val repository = launcherRepository(installedApps = listOf(camera))
            advanceUntilIdle()
            val subject = repository.homeViewModel()
            startCollecting(subject.uiState)
            subject.onAction(HomeAction.QueryChanged("cam"))
            advanceUntilIdle()
            val openAction = async { subject.rootActions.first() }

            // WHEN
            subject.onAction(HomeAction.OpenApp(camera))
            advanceUntilIdle()

            // THEN
            assertThat(subject.uiState.value.query).isEmpty()
            assertThat(openAction.await()).isEqualTo(
                LauncherRootAction.Open(LauncherAction.LaunchInstalledApp(camera)),
            )
        }

    @Test
    fun givenSearchSuggestion_whenAddedToHome_thenStateAndConfirmationAreUpdated() =
        runTest(mainDispatcherRule.dispatcher) {
            // GIVEN
            val camera = installedApp("Camera")
            val repository = launcherRepository(installedApps = listOf(camera))
            advanceUntilIdle()
            val subject = repository.homeViewModel()
            val confirmation = async { subject.rootActions.first() }

            // WHEN
            subject.onAction(HomeAction.AddApp(camera))
            advanceUntilIdle()

            // THEN
            assertThat(confirmation.await()).isEqualTo(
                LauncherRootAction.ShowAppAddedConfirmation(camera.label),
            )
            assertThat(repository.readyState().launcher.pinnedAppKeys).containsExactly(camera.key)
        }

    @Test
    fun givenHomeItems_whenClickedOrUninstalled_thenLauncherActionsAreEmitted() =
        runTest(mainDispatcherRule.dispatcher) {
            // GIVEN
            val app = installedApp("Camera")
            val shortcut = resolvedShortcut(ShortcutSlot.LEFT)
            val repository = launcherRepository()
            advanceUntilIdle()
            val subject = repository.homeViewModel()
            val actions = async { subject.rootActions.take(3).toList() }

            // WHEN
            subject.onAction(HomeAction.OpenApp(app))
            subject.onAction(HomeAction.OpenShortcut(shortcut))
            subject.onAction(HomeAction.UninstallApp(app))
            advanceUntilIdle()

            // THEN
            assertThat(actions.await()).containsExactly(
                LauncherRootAction.Open(LauncherAction.LaunchInstalledApp(app)),
                LauncherRootAction.Open(LauncherAction.OpenShortcut(shortcut)),
                LauncherRootAction.Open(LauncherAction.UninstallApp(app)),
            ).inOrder()
        }

    @Test
    fun givenPinnedApps_whenRemovedRenamedAndReordered_thenRepositoryExposesUpdatedApps() =
        runTest(mainDispatcherRule.dispatcher) {
            // GIVEN
            val camera = installedApp("Camera")
            val maps = installedApp("Maps")
            val spotify = installedApp("Spotify")
            val repository = launcherRepository(
                installedApps = listOf(camera, maps, spotify),
                pinnedApps = listOf(camera, maps, spotify),
            )
            advanceUntilIdle()
            val subject = repository.homeViewModel()

            // WHEN
            subject.onAction(HomeAction.RemoveApp(camera))
            subject.onAction(HomeAction.RenameApp(maps, "Lens"))
            subject.onAction(HomeAction.ReorderApps(1, 0))
            advanceUntilIdle()

            // THEN
            val launcher = repository.readyState().launcher
            val labels = launcher.pinnedHomeApps.map { it.label }
            assertThat(labels)
                .containsExactly("Spotify", "Lens").inOrder()
        }

    @Test
    fun givenSchedule_whenTimeChanges_thenHomeShowsActiveOrDefaultApps() = runTest(mainDispatcherRule.dispatcher) {
        // GIVEN
        val mail = installedApp("Mail")
        val music = installedApp("Music")
        val schedule = appSchedule(apps = listOf(mail))
        val repository = launcherRepository(
            installedApps = listOf(mail, music),
            pinnedApps = listOf(music),
            schedules = listOf(schedule),
        )
        val currentTime = MutableStateFlow(LocalDateTime.of(2026, 8, 24, 10, 0))
        advanceUntilIdle()
        val subject = repository.homeViewModel(currentTime)

        // WHEN
        startCollecting(subject.uiState)
        advanceUntilIdle()

        // THEN
        assertThat(subject.uiState.value.homeApps).containsExactly(mail)
        assertThat(subject.uiState.value.isScheduleActive).isTrue()

        // WHEN
        currentTime.value = LocalDateTime.of(2026, 8, 24, 18, 0)
        advanceUntilIdle()

        // THEN
        assertThat(subject.uiState.value.homeApps).containsExactly(music)
        assertThat(subject.uiState.value.isScheduleActive).isFalse()
    }

    @Test
    fun givenInjectedClock_whenMinuteTicksStarts_thenClockTimeIsEmitted() = runTest {
        // GIVEN
        val expected = LocalDateTime.of(2026, 8, 26, 14, 35)
        val clock = Clock.fixed(expected.toInstant(ZoneOffset.UTC), ZoneOffset.UTC)

        // WHEN
        val currentTime = minuteTicks(clock).first()

        // THEN
        assertThat(currentTime).isEqualTo(expected)
    }
}

private fun com.tomasrepcik.voidlauncher.storage.launcher.LauncherRepository.homeViewModel(
    currentTime: kotlinx.coroutines.flow.Flow<LocalDateTime> =
        kotlinx.coroutines.flow.flowOf(LocalDateTime.now()),
) = HomeViewModel(
    installedApps = installedAppsRepository(),
    homeApps = homeAppsRepository(),
    preferences = preferencesRepository(),
    shortcuts = shortcutRepository(),
    schedules = scheduleRepository(),
    installedAppSearch = InstalledAppSearch(),
    handleAppSelection = HandleAppSelection(homeAppsRepository()),
    scheduleResolver = AppScheduleResolver(),
    currentTime = currentTime,
)
