package com.tomasrepcik.voidlauncher.home.content

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.tomasrepcik.voidlauncher.R
import com.tomasrepcik.voidlauncher.appcatalog.content.InstalledAppActionMenu
import com.tomasrepcik.voidlauncher.appcatalog.content.InstalledAppMenuActions
import com.tomasrepcik.voidlauncher.design.components.AppIcon
import com.tomasrepcik.voidlauncher.home.HomeActions
import com.tomasrepcik.voidlauncher.home.HomeAppRowActions
import com.tomasrepcik.voidlauncher.home.HomeAppRowState
import com.tomasrepcik.voidlauncher.home.HomeUiState
import com.tomasrepcik.voidlauncher.launcher.InstalledApp

@Composable
private fun EmptySearchResults(isLoading: Boolean) {
    if (isLoading) {
        LinearProgressIndicator(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
        )
    } else {
        Text(
            text = stringResource(R.string.no_matching_apps),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f),
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
        )
    }
}

private enum class SuggestionLayout { ListItem, Inline, IconOnly }

@Composable
internal fun PortraitSuggestions(state: HomeUiState, actions: HomeActions) {
    if (state.searchSuggestions.isEmpty()) {
        EmptySearchResults(state.isLoading)
        return
    }
    state.searchSuggestions.forEach { app ->
        key(app.key) {
            SearchSuggestion(app, state, actions, SuggestionLayout.ListItem)
        }
    }
}

@Composable
internal fun LandscapeSuggestions(state: HomeUiState, actions: HomeActions) {
    if (state.searchSuggestions.isEmpty()) {
        EmptySearchResults(state.isLoading)
        return
    }
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val cellWidth = maxWidth / state.searchSuggestions.size
        val layout = if (cellWidth < 112.dp) SuggestionLayout.IconOnly else SuggestionLayout.Inline
        Row(Modifier.fillMaxWidth()) {
            state.searchSuggestions.forEach { app ->
                key(app.key) {
                    SearchSuggestion(app, state, actions, layout, Modifier.weight(1f))
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun SearchSuggestion(
    app: InstalledApp,
    state: HomeUiState,
    actions: HomeActions,
    layout: SuggestionLayout,
    modifier: Modifier = Modifier,
) {
    var showMenu by remember { mutableStateOf(false) }
    Box(modifier) {
        SuggestionContent(
            app = app,
            layout = layout,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("home_search_suggestion_${app.label}")
                .combinedClickable(
                    onClick = { actions.onAppClicked(app) },
                    onLongClick = { showMenu = true },
                ),
        )
        InstalledAppActionMenu(
            expanded = showMenu,
            isOnHome = app.key in state.homeAppKeys,
            onDismissRequest = { showMenu = false },
            actions = InstalledAppMenuActions(
                onAddToHome = { actions.onAddHomeApp(app) },
                onRemoveFromHome = { actions.onRemoveHomeApp(app) },
                onUninstall = { actions.onUninstallApp(app) },
            ),
        )
    }
}

@Composable
private fun SuggestionContent(app: InstalledApp, layout: SuggestionLayout, modifier: Modifier) {
    val compact = layout != SuggestionLayout.ListItem
    val padding = if (compact) PaddingValues(8.dp) else PaddingValues(horizontal = 16.dp, vertical = 10.dp)
    val arrangement = when (layout) {
        SuggestionLayout.ListItem -> Arrangement.spacedBy(12.dp)
        SuggestionLayout.Inline -> Arrangement.spacedBy(8.dp)
        SuggestionLayout.IconOnly -> Arrangement.Center
    }
    Row(
        modifier = modifier.padding(padding),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = arrangement,
    ) {
        AppIcon(
            app = app,
            modifier = Modifier.size(if (compact) 32.dp else 36.dp).clip(RoundedCornerShape(10.dp)),
        )
        when (layout) {
            SuggestionLayout.ListItem -> Text(app.label, style = MaterialTheme.typography.bodyLarge)
            SuggestionLayout.Inline -> Text(
                text = app.label,
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            SuggestionLayout.IconOnly -> Unit
        }
    }
}

@Composable
internal fun HomeAppActionButtons(
    appLabel: String,
    state: HomeAppRowState,
    actions: HomeAppRowActions,
) {
    AnimatedVisibility(visible = state.showActions) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(
                onClick = actions.onRemove,
                modifier = Modifier.testTag("home_app_remove_$appLabel"),
            ) {
                Icon(
                    imageVector = Icons.Filled.Close,
                    contentDescription = stringResource(R.string.remove_from_home),
                )
            }
            Box {
                IconButton(
                    onClick = { actions.onToggleMenu(true) },
                    modifier = Modifier.testTag("home_app_more_$appLabel"),
                ) {
                    Icon(
                        imageVector = Icons.Filled.MoreVert,
                        contentDescription = stringResource(R.string.more_options),
                    )
                }
                HomeAppMenu(state.showMenu, actions)
            }
        }
    }
}

@Composable
internal fun HomeAppMenu(
    expanded: Boolean,
    actions: HomeAppRowActions,
    showRemove: Boolean = false,
) {
    DropdownMenu(
        expanded = expanded,
        onDismissRequest = { actions.onToggleMenu(false) },
    ) {
        if (showRemove) {
            DropdownMenuItem(
                text = { Text(stringResource(R.string.remove_from_home)) },
                onClick = actions.onRemove,
            )
        }
        DropdownMenuItem(
            text = { Text(stringResource(R.string.rename)) },
            onClick = {
                actions.onToggleMenu(false)
                actions.onRename()
            },
        )
        DropdownMenuItem(
            text = { Text(stringResource(R.string.uninstall)) },
            onClick = {
                actions.onToggleMenu(false)
                actions.onUninstall()
            },
        )
    }
}
