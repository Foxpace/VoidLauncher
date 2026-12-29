package com.tomasrepcik.voidlauncher.home

import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.center
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.toOffset
import androidx.compose.ui.zIndex
import com.tomasrepcik.voidlauncher.R
import com.tomasrepcik.voidlauncher.appcatalog.search.SearchTarget
import com.tomasrepcik.voidlauncher.appearance.HomeAppearanceState
import com.tomasrepcik.voidlauncher.appearance.HomeBackgroundContainer
import com.tomasrepcik.voidlauncher.design.components.AssistantPickerDialog
import com.tomasrepcik.voidlauncher.design.components.SwipeNavigationActions
import com.tomasrepcik.voidlauncher.design.components.SwipeNavigationConfig
import com.tomasrepcik.voidlauncher.design.components.SwipeNavigationContainer
import com.tomasrepcik.voidlauncher.design.isLandscape
import com.tomasrepcik.voidlauncher.home.content.KeyboardSearchActions
import com.tomasrepcik.voidlauncher.home.content.LandscapeHomeEmptyState
import com.tomasrepcik.voidlauncher.home.content.PortraitHomeEmptyState
import com.tomasrepcik.voidlauncher.home.content.RenameAppDialog
import com.tomasrepcik.voidlauncher.launcher.AppKey
import com.tomasrepcik.voidlauncher.launcher.InstalledApp

private const val LANDSCAPE_HOME_COLUMNS = 6
private val BottomSwipeActivationZone = 96.dp
private val BottomSwipeFocusThreshold = 24.dp

@Composable
fun HomeScreen(
    state: HomeUiState,
    appearance: HomeAppearanceState,
    actions: HomeActions,
) {
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val controller = rememberHomeScreenController()
    var isAssistantPickerVisible by rememberSaveable { mutableStateOf(false) }
    val bottomSwipeInset = WindowInsets.safeDrawing.asPaddingValues().calculateBottomPadding()
    fun dismissSearch() {
        focusManager.clearFocus(force = true)
        keyboardController?.hide()
    }

    val screenActions = actions.copy(
        onSearch = { target ->
            dismissSearch()
            actions.onSearch(target)
        },
        onAppClicked = { app ->
            dismissSearch()
            actions.onAppClicked(app)
        },
        onShortcutClicked = { shortcut ->
            dismissSearch()
            actions.onShortcutClicked(shortcut)
        },
    )

    LaunchedEffect(state.homeApps) {
        controller.retainApps(state.homeApps)
    }

    HomeBackgroundContainer(state = appearance) {
        SwipeNavigationContainer(
            modifier = Modifier
                .fillMaxSize()
                .testTag("home_root"),
            config = SwipeNavigationConfig(
                bottomActivationZone = BottomSwipeActivationZone,
                bottomThreshold = BottomSwipeFocusThreshold,
                bottomInset = bottomSwipeInset,
            ),
            actions = SwipeNavigationActions(
                canNavigate = { !controller.isHoldingApp },
                onOpen = actions.onOpenDrawer,
                onBottomSwipeUp = {
                    controller.searchFocusRequester.requestFocus()
                    keyboardController?.show()
                },
            ),
        ) {
            HomeContent(
                state = state,
                actions = screenActions,
                controller = controller,
                onChooseAssistant = {
                    val assistant = state.defaultAssistant
                    if (assistant == null) {
                        dismissSearch()
                        isAssistantPickerVisible = true
                    } else {
                        screenActions.onSearch(SearchTarget.Assistant(assistant))
                    }
                },
            )
        }

        if (isAssistantPickerVisible) {
            AssistantPickerDialog(
                onDismiss = { isAssistantPickerVisible = false },
                onSelect = { assistant ->
                    isAssistantPickerVisible = false
                    screenActions.onSearch(SearchTarget.Assistant(assistant))
                },
            )
        }

        controller.renamingApp?.let { app ->
            RenameAppDialog(
                app = app,
                onDismiss = controller::dismissRename,
                onSave = { newLabel ->
                    actions.onRenameHomeApp(app, newLabel)
                    controller.finishRename()
                },
            )
        }
    }
}

@Composable
private fun HomeContent(
    state: HomeUiState,
    actions: HomeActions,
    controller: HomeScreenController,
    onChooseAssistant: () -> Unit,
) {
    val focusManager = LocalFocusManager.current
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val contentModifier = Modifier
            .fillMaxSize()
            .displayCutoutPadding()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 24.dp)
            .pointerInput(state.query) {
                detectTapGestures {
                    if (state.query.isNotBlank()) actions.onQueryChange("")
                    controller.clearSelection()
                    focusManager.clearFocus()
                }
            }
        if (isLandscape) {
            LandscapeHome(state, actions, controller, onChooseAssistant, contentModifier)
        } else {
            PortraitHome(state, actions, controller, onChooseAssistant, contentModifier)
        }
    }
}

@Composable
private fun PortraitHome(
    state: HomeUiState,
    actions: HomeActions,
    controller: HomeScreenController,
    onChooseAssistant: () -> Unit,
    modifier: Modifier,
) {
    Box(modifier.padding(vertical = 12.dp)) {
        when {
            state.homeApps.isNotEmpty() -> LazyVerticalGrid(
                columns = GridCells.Fixed(1),
                state = controller.gridState,
                modifier = Modifier.padding(top = 88.dp, bottom = 96.dp).testTag("home_primary_apps"),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                homeApps(state.homeApps, actions, controller) { app, row, events ->
                    PortraitHomeApp(app, row, events)
                }
            }
            state.isLoading -> HomeLoadingState(Modifier.fillMaxWidth().padding(top = 104.dp))
            else -> PortraitHomeEmptyState(state.isScheduleActive, actions)
        }
        HomeShortcuts(state.shortcuts, actions.onShortcutClicked)
        PortraitSearchBar(state, actions, controller.searchFocusRequester, onChooseAssistant)
        KeyboardSearchActions(state.query, actions, onChooseAssistant)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LandscapeHome(
    state: HomeUiState,
    actions: HomeActions,
    controller: HomeScreenController,
    onChooseAssistant: () -> Unit,
    modifier: Modifier,
) {
    val keyboardVisible = WindowInsets.isImeVisible
    Column(
        modifier = modifier
            .imePadding()
            .padding(vertical = if (keyboardVisible) 0.dp else 12.dp),
        verticalArrangement = Arrangement.spacedBy(if (keyboardVisible) 2.dp else 8.dp),
    ) {
        Box(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentAlignment = Alignment.BottomCenter,
        ) {
            when {
                state.query.isNotBlank() -> LandscapeSearchResults(state, actions)
                state.homeApps.isNotEmpty() -> LazyVerticalGrid(
                    columns = GridCells.Fixed(LANDSCAPE_HOME_COLUMNS),
                    state = controller.gridState,
                    modifier = Modifier.fillMaxSize().testTag("home_primary_apps"),
                    verticalArrangement = Arrangement.spacedBy(
                        space = if (keyboardVisible) 8.dp else 16.dp,
                        alignment = Alignment.CenterVertically,
                    ),
                ) {
                    homeApps(state.homeApps, actions, controller) { app, row, events ->
                        LandscapeHomeApp(app, row, events)
                    }
                }
                state.isLoading -> HomeLoadingState(
                    Modifier.align(Alignment.TopStart).fillMaxWidth().padding(top = 16.dp),
                )
                else -> LandscapeHomeEmptyState(state.isScheduleActive, actions)
            }
        }
        LandscapeSearchBar(state, actions, controller.searchFocusRequester, onChooseAssistant)
    }
}

private fun LazyGridScope.homeApps(
    apps: List<InstalledApp>,
    actions: HomeActions,
    controller: HomeScreenController,
    content: @Composable (InstalledApp, HomeAppRowState, HomeAppRowActions) -> Unit,
) {
    itemsIndexed(
        items = apps,
        key = { _, app -> "${app.key.packageName}:${app.key.activityName}" },
    ) { index, app ->
        val row = controller.rowState(app)
        val modifier = when {
            row.isDragging -> Modifier.draggedApp(controller.dragOffset)
            !controller.isDragging -> Modifier.animateItem()
            else -> Modifier
        }
        Box(modifier) {
            content(app, row, controller.rowActions(app, index, actions))
        }
    }
}

private fun Modifier.draggedApp(offset: Offset): Modifier =
    zIndex(1f)
        .graphicsLayer {
            translationX = offset.x
            translationY = offset.y
        }
        .shadow(8.dp, RoundedCornerShape(16.dp))

@Composable
private fun rememberHomeScreenController(): HomeScreenController {
    val gridState = rememberLazyGridState()
    return remember(gridState) { HomeScreenController(gridState) }
}

private class HomeScreenController(
    val gridState: LazyGridState,
) {
    val searchFocusRequester = FocusRequester()
    private var draggedIndex by mutableIntStateOf(-1)
    private var draggedAppKey by mutableStateOf<AppKey?>(null)
    private var activeAppKey by mutableStateOf<AppKey?>(null)
    private var menuAppKey by mutableStateOf<AppKey?>(null)
    var dragOffset by mutableStateOf(Offset.Zero)
        private set
    var renamingApp by mutableStateOf<InstalledApp?>(null)
        private set

    var isHoldingApp = false
        private set

    val isDragging: Boolean
        get() = draggedAppKey != null

    fun retainApps(apps: List<InstalledApp>) {
        val keys = apps.map(InstalledApp::key).toSet()
        activeAppKey = activeAppKey.takeIf { it in keys }
        menuAppKey = menuAppKey.takeIf { it in keys }
        renamingApp = renamingApp?.takeIf { it.key in keys }
        if (draggedAppKey !in keys) finishDrag()
    }

    fun clearSelection() {
        activeAppKey = null
        menuAppKey = null
    }

    fun dismissRename() {
        renamingApp = null
    }

    fun finishRename() {
        renamingApp = null
        clearSelection()
    }

    fun rowState(app: InstalledApp): HomeAppRowState = HomeAppRowState(
        showActions = (!isDragging && activeAppKey == app.key) || menuAppKey == app.key,
        showMenu = menuAppKey == app.key,
        isDragging = draggedAppKey == app.key,
    )

    fun rowActions(app: InstalledApp, index: Int, actions: HomeActions) = HomeAppRowActions(
        onClick = { actions.onAppClicked(app) },
        onRemove = {
            clearSelection()
            actions.onRemoveHomeApp(app)
        },
        onRename = {
            menuAppKey = null
            renamingApp = app
        },
        onUninstall = {
            clearSelection()
            actions.onUninstallApp(app)
        },
        onToggleMenu = { expanded ->
            activeAppKey = app.key.takeIf { expanded }
            menuAppKey = app.key.takeIf { expanded }
        },
        onLongPress = {
            isHoldingApp = true
            activeAppKey = app.key
            menuAppKey = null
        },
        onDragStart = {
            activeAppKey = app.key
            menuAppKey = null
            draggedAppKey = app.key
            draggedIndex = index
            dragOffset = Offset.Zero
        },
        onDrag = { amount -> moveDraggedApp(amount, actions.onReorderHomeApps) },
        onRelease = {
            isHoldingApp = false
            finishDrag()
        },
    )

    private fun moveDraggedApp(amount: Offset, reorder: (Int, Int) -> Unit) {
        val items = gridState.layoutInfo.visibleItemsInfo
        val dragged = items.find { it.index == draggedIndex } ?: return
        val singleColumn = gridState.layoutInfo.maxSpan == 1
        dragOffset += if (singleColumn) Offset(0f, amount.y) else amount
        val center = dragged.offset.toOffset() + dragged.size.center.toOffset() + dragOffset
        val target = items.find { item ->
            val relative = center - item.offset.toOffset()
            relative.x >= 0 && relative.x < item.size.width && relative.y >= 0 && relative.y < item.size.height
        } ?: return
        if (target.index != draggedIndex) {
            reorder(draggedIndex, target.index)
            dragOffset -= (target.offset - dragged.offset).toOffset()
            draggedIndex = target.index
        }
    }

    private fun finishDrag() {
        if (isDragging) clearSelection()
        draggedAppKey = null
        draggedIndex = -1
        dragOffset = Offset.Zero
    }
}

@Composable
private fun HomeLoadingState(
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        LinearProgressIndicator(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("home_loading_indicator"),
        )
        Text(
            text = stringResource(R.string.loading_apps),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.secondary,
        )
    }
}
