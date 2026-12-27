package com.tomasrepcik.voidlauncher.home

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.tomasrepcik.voidlauncher.R
import com.tomasrepcik.voidlauncher.appcatalog.search.SearchTarget
import com.tomasrepcik.voidlauncher.design.components.LauncherSearchField
import com.tomasrepcik.voidlauncher.design.components.LauncherSearchOptions
import com.tomasrepcik.voidlauncher.home.content.SearchActionButtons
import com.tomasrepcik.voidlauncher.home.content.SearchOverlayResults
import com.tomasrepcik.voidlauncher.home.content.ShortcutIconButton
import com.tomasrepcik.voidlauncher.launcher.AppKey
import com.tomasrepcik.voidlauncher.launcher.InstalledApp
import com.tomasrepcik.voidlauncher.launcher.ResolvedShortcut
import com.tomasrepcik.voidlauncher.launcher.ShortcutSlot

@Composable
internal fun LandscapeSearchBar(
    state: HomeUiState,
    actions: HomeActions,
    searchFocusRequester: FocusRequester,
    onChooseAssistant: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth().testTag("home_shortcuts"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (state.query.isBlank()) {
            HomeShortcut(state.shortcuts, ShortcutSlot.LEFT, actions.onShortcutClicked)
        }
        HomeSearchField(state, actions, searchFocusRequester, Modifier.weight(1f), compact = true)
        if (state.query.isBlank()) {
            HomeShortcut(state.shortcuts, ShortcutSlot.RIGHT, actions.onShortcutClicked)
        } else {
            SearchActionButtons(actions.onSearch, onChooseAssistant, "home", compact = true)
        }
    }
}

@Composable
internal fun BoxScope.HomeShortcuts(
    shortcuts: List<ResolvedShortcut>,
    onShortcutClicked: (ResolvedShortcut) -> Unit,
) {
    Row(
        modifier = Modifier
            .align(Alignment.BottomCenter)
            .fillMaxWidth()
            .testTag("home_shortcuts"),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        HomeShortcut(shortcuts, ShortcutSlot.LEFT, onShortcutClicked)
        HomeShortcut(shortcuts, ShortcutSlot.RIGHT, onShortcutClicked)
    }
}

@Composable
private fun HomeShortcut(
    shortcuts: List<ResolvedShortcut>,
    slot: ShortcutSlot,
    onShortcutClicked: (ResolvedShortcut) -> Unit,
) {
    val shortcut = shortcuts.firstOrNull { it.slot == slot }
    ShortcutIconButton(shortcut) { shortcut?.let(onShortcutClicked) }
}

@Composable
internal fun BoxScope.HomeSearch(
    state: HomeUiState,
    actions: HomeActions,
    searchFocusRequester: FocusRequester,
    onChooseAssistant: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .align(Alignment.TopCenter)
            .padding(horizontal = 4.dp, vertical = 8.dp)
            .zIndex(1f),
    ) {
        HomeSearchField(state, actions, searchFocusRequester, Modifier.fillMaxWidth())
        AnimatedVisibility(
            visible = state.query.isNotBlank(),
            enter = expandVertically(),
            exit = shrinkVertically(),
        ) {
            HomeSuggestions(state, actions, onChooseAssistant, landscape = false)
        }
    }
}

@Composable
private fun HomeSearchField(
    state: HomeUiState,
    actions: HomeActions,
    searchFocusRequester: FocusRequester,
    modifier: Modifier,
    compact: Boolean = false,
) {
    LauncherSearchField(
        value = state.query,
        onValueChange = actions.onQueryChange,
        modifier = modifier,
        placeholderText = stringResource(R.string.search_apps_or_web),
        options = LauncherSearchOptions(
            compact = compact,
            focusRequester = searchFocusRequester,
            testTag = "home_search_field",
            onSubmit = { actions.onSearch(SearchTarget.BestMatch) },
        ),
    )
}

internal data class SearchOverlayState(
    val isLoading: Boolean,
    val suggestions: List<InstalledApp>,
    val homeAppKeys: Set<AppKey>,
)

internal data class SearchOverlayActions(
    val onSuggestionClicked: (InstalledApp) -> Unit,
    val onAddToHome: (InstalledApp) -> Unit,
    val onRemoveFromHome: (InstalledApp) -> Unit,
    val onUninstall: (InstalledApp) -> Unit,
)

@Composable
internal fun HomeSuggestions(
    state: HomeUiState,
    actions: HomeActions,
    onChooseAssistant: () -> Unit,
    landscape: Boolean,
) {
    val results = SearchOverlayState(state.isLoading, state.searchSuggestions, state.homeAppKeys)
    val resultActions = SearchOverlayActions(
        onSuggestionClicked = actions.onAppClicked,
        onAddToHome = actions.onAddHomeApp,
        onRemoveFromHome = actions.onRemoveHomeApp,
        onUninstall = actions.onUninstallApp,
    )
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = if (landscape) 0.dp else 4.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.97f),
        shape = RoundedCornerShape(20.dp),
        tonalElevation = 4.dp,
        shadowElevation = 8.dp,
    ) {
        Column(
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .padding(vertical = if (landscape) 0.dp else 8.dp),
        ) {
            if (!landscape) {
                SearchActionButtons(actions.onSearch, onChooseAssistant, "home")
                HorizontalDivider(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                )
            }
            SearchOverlayResults(state = results, actions = resultActions, compact = landscape)
        }
    }
}
