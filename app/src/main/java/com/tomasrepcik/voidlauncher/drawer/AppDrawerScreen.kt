package com.tomasrepcik.voidlauncher.drawer

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.tomasrepcik.voidlauncher.R
import com.tomasrepcik.voidlauncher.appcatalog.content.AppPicker
import com.tomasrepcik.voidlauncher.appcatalog.content.LandscapeAppPicker
import com.tomasrepcik.voidlauncher.appcatalog.content.PickerAppLabel
import com.tomasrepcik.voidlauncher.design.components.LauncherSearchField
import com.tomasrepcik.voidlauncher.design.components.LauncherSearchOptions
import com.tomasrepcik.voidlauncher.design.components.SwipeNavigationActions
import com.tomasrepcik.voidlauncher.design.components.SwipeNavigationContainer
import com.tomasrepcik.voidlauncher.design.isLandscape
import com.tomasrepcik.voidlauncher.design.theme.LandscapeSidePadding
import com.tomasrepcik.voidlauncher.design.theme.PortraitSidePadding
import com.tomasrepcik.voidlauncher.design.theme.screenSidePadding
import kotlinx.coroutines.launch

@Composable
fun AppDrawerScreen(
    state: DrawerUiState,
    actions: AppDrawerActions,
) {
    BoxWithConstraints(Modifier.fillMaxSize()) {
        if (isLandscape) {
            LandscapeDrawer(state, actions)
        } else {
            PortraitDrawer(state, actions)
        }
    }
}

@Composable
private fun LandscapeDrawer(
    state: DrawerUiState,
    actions: AppDrawerActions,
) {
    LandscapeAppPicker(
        picker = AppPicker(
            apps = state.apps,
            query = state.query,
            isLoading = state.isLoading && state.apps.isEmpty(),
            rootTag = "drawer_root",
            sidePadding = LandscapeSidePadding,
            minColumnWidth = 184.dp,
            rowSpacing = 12.dp,
            searchTag = "drawer_search_field",
            onQueryChange = actions.onQueryChange,
            onBack = actions.onBack,
        ),
        header = { grid -> LandscapeDrawerHeader(state, grid) },
        appContent = { app ->
            DrawerApp(app, app.key in state.pinnedAppKeys, actions) { modifier ->
                PickerAppLabel(app, modifier)
            }
        },
        trailingAction = { DrawerSettings(actions.onOpenSettings) },
    )
}

@Composable
private fun LandscapeDrawerHeader(state: DrawerUiState, grid: LazyGridState) {
    val scope = rememberCoroutineScope()
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = stringResource(R.string.all_apps),
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.padding(end = 16.dp),
        )
        if (state.query.isBlank()) {
            Row(Modifier.weight(1f).testTag("drawer_alphabet_rail")) {
                state.alphabetIndex.forEach { (letter, index) ->
                    Text(
                        text = letter.toString(),
                        style = MaterialTheme.typography.labelLarge,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f).clickable {
                            scope.launch { grid.animateScrollToItem(index) }
                        }.padding(vertical = 8.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun PortraitDrawer(state: DrawerUiState, actions: AppDrawerActions) {
    Surface(
        modifier = Modifier
            .fillMaxSize()
            .testTag("drawer_root"),
    ) {
        SwipeNavigationContainer(
            modifier = Modifier.fillMaxSize(),
            actions = SwipeNavigationActions(onClose = actions.onBack),
        ) {
            Column(Modifier.fillMaxSize().screenSidePadding(PortraitSidePadding)) {
                AppDrawerHeader(actions)
                AppDrawerContent(
                    state = state,
                    actions = actions,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun AppDrawerHeader(actions: AppDrawerActions) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = actions.onBack) {
            Icon(
                imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                contentDescription = stringResource(R.string.back),
            )
        }
        Text(
            text = stringResource(R.string.all_apps),
            style = MaterialTheme.typography.headlineLarge,
            modifier = Modifier.weight(1f),
        )
        DrawerSettings(actions.onOpenSettings)
    }
}

@Composable
private fun DrawerSettings(onOpenSettings: () -> Unit) {
    IconButton(onClick = onOpenSettings) {
        Icon(
            imageVector = Icons.Outlined.Settings,
            contentDescription = stringResource(R.string.customize_launcher),
        )
    }
}

@Composable
private fun AppDrawerContent(
    state: DrawerUiState,
    actions: AppDrawerActions,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .navigationBarsPadding()
            .padding(vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        LauncherSearchField(
            value = state.query,
            onValueChange = actions.onQueryChange,
            modifier = Modifier.fillMaxWidth(),
            placeholderText = stringResource(R.string.filter_apps),
            options = LauncherSearchOptions(testTag = "drawer_search_field"),
        )

        if (state.isLoading && state.apps.isEmpty()) {
            LinearProgressIndicator(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("drawer_loading_indicator"),
            )
        }

        DrawerAppBrowser(
            state = state,
            actions = actions,
            modifier = Modifier.fillMaxSize(),
        )
    }
}
