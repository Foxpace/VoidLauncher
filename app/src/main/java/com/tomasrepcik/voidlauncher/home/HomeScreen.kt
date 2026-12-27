package com.tomasrepcik.voidlauncher.home

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitLongPressOrCancellation
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.grid.GridCells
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
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.AwaitPointerEventScope
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.center
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.toOffset
import androidx.compose.ui.zIndex
import com.tomasrepcik.voidlauncher.R
import com.tomasrepcik.voidlauncher.appearance.HomeAppearanceState
import com.tomasrepcik.voidlauncher.appearance.HomeBackgroundContainer
import com.tomasrepcik.voidlauncher.design.components.AppIcon
import com.tomasrepcik.voidlauncher.design.components.SwipeNavigationActions
import com.tomasrepcik.voidlauncher.design.components.SwipeNavigationConfig
import com.tomasrepcik.voidlauncher.design.components.SwipeNavigationContainer
import com.tomasrepcik.voidlauncher.home.content.AssistantPickerDialog
import com.tomasrepcik.voidlauncher.home.content.HomeAppActionButtons
import com.tomasrepcik.voidlauncher.home.content.HomeAppMenu
import com.tomasrepcik.voidlauncher.home.content.HomeEmptyState
import com.tomasrepcik.voidlauncher.home.content.KeyboardSearchActions
import com.tomasrepcik.voidlauncher.home.content.RenameAppDialog
import com.tomasrepcik.voidlauncher.launcher.AppKey
import com.tomasrepcik.voidlauncher.launcher.InstalledApp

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
    val searchFocusRequester = remember { FocusRequester() }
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
                    searchFocusRequester.requestFocus()
                    keyboardController?.show()
                },
            ),
        ) {
            HomeContent(
                state = state,
                actions = screenActions,
                controller = controller,
                searchFocusRequester = searchFocusRequester,
                onChooseAssistant = {
                    dismissSearch()
                    isAssistantPickerVisible = true
                },
            )
        }

        if (isAssistantPickerVisible) {
            AssistantPickerDialog(
                onDismiss = { isAssistantPickerVisible = false },
                onSelect = { target ->
                    isAssistantPickerVisible = false
                    screenActions.onSearch(target)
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
    searchFocusRequester: FocusRequester,
    onChooseAssistant: () -> Unit,
) {
    val focusManager = LocalFocusManager.current
    BoxWithConstraints(
        modifier = Modifier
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
            },
    ) {
        if (maxWidth > maxHeight) {
            LandscapeHome(state, actions, controller, searchFocusRequester, onChooseAssistant)
        } else {
            Box(Modifier.fillMaxSize().padding(vertical = 12.dp)) {
                HomeApps(state, actions, controller, landscape = false)
                HomeShortcuts(state.shortcuts, actions.onShortcutClicked)
                HomeSearch(state, actions, searchFocusRequester, onChooseAssistant)
                KeyboardSearchActions(state.query, actions, onChooseAssistant)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LandscapeHome(
    state: HomeUiState,
    actions: HomeActions,
    controller: HomeScreenController,
    searchFocusRequester: FocusRequester,
    onChooseAssistant: () -> Unit,
) {
    val keyboardVisible = WindowInsets.isImeVisible
    Column(
        modifier = Modifier
            .fillMaxSize()
            .imePadding()
            .padding(vertical = if (keyboardVisible) 0.dp else 12.dp),
        verticalArrangement = Arrangement.spacedBy(if (keyboardVisible) 2.dp else 8.dp),
    ) {
        Box(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentAlignment = Alignment.BottomCenter,
        ) {
            if (state.query.isBlank()) {
                HomeApps(state, actions, controller, landscape = true)
            } else {
                HomeSuggestions(state, actions, onChooseAssistant, landscape = true)
            }
        }
        LandscapeSearchBar(state, actions, searchFocusRequester, onChooseAssistant)
    }
}

@Composable
private fun BoxScope.HomeApps(
    state: HomeUiState,
    actions: HomeActions,
    controller: HomeScreenController,
    landscape: Boolean,
) {
    when {
        state.isLoading && state.homeApps.isEmpty() -> HomeLoadingState(
            modifier = Modifier
                .align(Alignment.TopStart)
                .fillMaxWidth()
                .padding(top = if (landscape) 16.dp else 104.dp),
        )
        state.homeApps.isEmpty() -> HomeEmptyState(
            isScheduleActive = state.isScheduleActive,
            landscape = landscape,
            onOpenDrawer = actions.onOpenDrawer,
            onOpenSchedules = actions.onOpenSchedules,
        )
        else -> HomeAppGrid(state.homeApps, actions, controller, landscape)
    }
}

@Composable
private fun BoxScope.HomeAppGrid(
    apps: List<InstalledApp>,
    actions: HomeActions,
    controller: HomeScreenController,
    landscape: Boolean,
) {
    LazyVerticalGrid(
        columns = if (landscape) GridCells.Adaptive(100.dp) else GridCells.Fixed(1),
        state = controller.gridState,
        modifier = Modifier
            .align(Alignment.TopStart)
            .then(if (landscape) Modifier.fillMaxSize() else Modifier.padding(top = 88.dp, bottom = 96.dp))
            .testTag("home_primary_apps"),
        verticalArrangement = if (landscape) {
            Arrangement.spacedBy(8.dp, Alignment.CenterVertically)
        } else {
            Arrangement.spacedBy(4.dp)
        },
    ) {
        itemsIndexed(
            items = apps,
            key = { _, app -> "${app.key.packageName}:${app.key.activityName}" },
        ) { index, app ->
            val rowState = controller.rowState(app)
            HomeApp(
                landscape = landscape,
                app = app,
                state = rowState,
                actions = controller.rowActions(app, index, actions),
                modifier = when {
                    rowState.isDragging -> Modifier.draggedApp(controller.dragOffset)
                    !controller.isDragging -> Modifier.animateItem()
                    else -> Modifier
                },
            )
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

internal data class HomeAppRowState(
    val showActions: Boolean,
    val showMenu: Boolean,
    val isDragging: Boolean,
)

internal data class HomeAppRowActions(
    val onClick: () -> Unit,
    val onRemove: () -> Unit,
    val onRename: () -> Unit,
    val onUninstall: () -> Unit,
    val onToggleMenu: (Boolean) -> Unit,
    val onLongPress: () -> Unit,
    val onDragStart: () -> Unit,
    val onDrag: (Offset) -> Unit,
    val onRelease: () -> Unit,
)

@Composable
private fun rememberHomeScreenController(): HomeScreenController {
    val gridState = rememberLazyGridState()
    return remember(gridState) { HomeScreenController(gridState) }
}

private class HomeScreenController(
    val gridState: LazyGridState,
) {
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

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun HomeApp(
    app: InstalledApp,
    state: HomeAppRowState,
    actions: HomeAppRowActions,
    landscape: Boolean,
    modifier: Modifier = Modifier,
) {
    val currentActions by rememberUpdatedState(actions)
    val item = Modifier
        .fillMaxWidth()
        .clip(RoundedCornerShape(16.dp))
        .clickable(enabled = !state.showActions, onClick = actions.onClick)
        .pointerInput(app.key, landscape) {
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false)
                if (awaitLongPressOrCancellation(down.id) != null) {
                    currentActions.onLongPress()
                    val dragged = try {
                        trackHomeAppDrag(down.id, viewConfiguration.touchSlop, currentActions)
                    } finally {
                        currentActions.onRelease()
                    }
                    if (landscape && !dragged) currentActions.onToggleMenu(true)
                }
            }
        }
        .testTag("home_app_${app.label}")
    Box(modifier = modifier) {
        if (landscape) {
            LandscapeAppIcon(app, item)
            HomeAppMenu(state.showMenu, actions, showRemove = true)
        } else {
            Row(
                modifier = item.padding(8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                AppIcon(app, Modifier.size(42.dp).clip(RoundedCornerShape(12.dp)))
                Text(
                    text = app.label,
                    style = MaterialTheme.typography.bodyLarge,
                    maxLines = 1,
                    modifier = Modifier.weight(1f),
                )
                HomeAppActionButtons(app.label, state, actions)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LandscapeAppIcon(app: InstalledApp, modifier: Modifier) {
    val compact = WindowInsets.isImeVisible
    Column(
        modifier = modifier.padding(if (compact) 4.dp else 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        AppIcon(app, Modifier.size(if (compact) 40.dp else 48.dp).clip(RoundedCornerShape(12.dp)))
        if (!compact) {
            Text(
                text = app.label,
                style = MaterialTheme.typography.labelLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

private suspend fun AwaitPointerEventScope.trackHomeAppDrag(
    pointerId: PointerId,
    touchSlop: Float,
    actions: HomeAppRowActions,
): Boolean {
    var isDragging = false
    var totalDelta = Offset.Zero
    var change = awaitPointerEvent().changes.firstOrNull { it.id == pointerId }
    while (change?.pressed == true) {
        val dragAmount = change.positionChange()
        totalDelta += dragAmount
        if (!isDragging && totalDelta.getDistance() > touchSlop) {
            isDragging = true
            actions.onDragStart()
        }
        if (isDragging) {
            actions.onDrag(dragAmount)
            change.consume()
        }
        change = awaitPointerEvent().changes.firstOrNull { it.id == pointerId }
    }
    change?.consume()
    return isDragging
}
