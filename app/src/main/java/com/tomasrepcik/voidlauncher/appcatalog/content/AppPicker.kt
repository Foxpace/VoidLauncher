package com.tomasrepcik.voidlauncher.appcatalog.content

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.tomasrepcik.voidlauncher.R
import com.tomasrepcik.voidlauncher.design.components.AppIcon
import com.tomasrepcik.voidlauncher.design.components.LauncherSearchField
import com.tomasrepcik.voidlauncher.design.components.LauncherSearchOptions
import com.tomasrepcik.voidlauncher.design.components.SwipeNavigationActions
import com.tomasrepcik.voidlauncher.design.components.SwipeNavigationContainer
import com.tomasrepcik.voidlauncher.launcher.InstalledApp

internal data class AppPicker(
    val apps: List<InstalledApp>,
    val query: String,
    val isLoading: Boolean,
    val searchTag: String,
    val rootTag: String,
    val onQueryChange: (String) -> Unit,
    val onBack: () -> Unit,
    val landscapeSidePadding: Dp = 20.dp,
)

@Composable
internal fun AppPickerLayout(
    picker: AppPicker,
    header: @Composable (LazyGridState) -> Unit,
    appContent: @Composable (InstalledApp) -> Unit,
    trailingAction: @Composable () -> Unit = {},
    portrait: @Composable () -> Unit,
) {
    BoxWithConstraints(Modifier.fillMaxSize()) {
        if (maxWidth > maxHeight) {
            Surface(Modifier.fillMaxSize().testTag(picker.rootTag)) {
                SwipeNavigationContainer(
                    modifier = Modifier.fillMaxSize(),
                    actions = SwipeNavigationActions(onClose = picker.onBack),
                ) {
                    LandscapeAppPicker(picker, header, appContent, trailingAction)
                }
            }
        } else {
            portrait()
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LandscapeAppPicker(
    picker: AppPicker,
    header: @Composable (LazyGridState) -> Unit,
    appContent: @Composable (InstalledApp) -> Unit,
    trailingAction: @Composable () -> Unit,
) {
    val keyboardVisible = WindowInsets.isImeVisible
    val grid = rememberLazyGridState()
    LaunchedEffect(picker.query) { grid.requestScrollToItem(0) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .safeDrawingPadding()
            .padding(horizontal = picker.landscapeSidePadding, vertical = if (keyboardVisible) 0.dp else 12.dp),
        verticalArrangement = Arrangement.spacedBy(if (keyboardVisible) 2.dp else 8.dp),
    ) {
        if (!keyboardVisible) header(grid)
        if (picker.isLoading) LinearProgressIndicator(Modifier.fillMaxWidth())
        Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
            PickerResults(picker, grid, keyboardVisible, appContent)
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = picker.onBack) {
                Icon(Icons.AutoMirrored.Outlined.ArrowBack, stringResource(R.string.back))
            }
            LauncherSearchField(
                value = picker.query,
                onValueChange = picker.onQueryChange,
                modifier = Modifier.weight(1f),
                placeholderText = stringResource(R.string.filter_apps),
                options = LauncherSearchOptions(testTag = picker.searchTag, compact = true),
            )
            trailingAction()
        }
    }
}

@Composable
private fun PickerResults(
    picker: AppPicker,
    grid: LazyGridState,
    keyboardVisible: Boolean,
    appContent: @Composable (InstalledApp) -> Unit,
) {
    if (picker.apps.isEmpty() && !picker.isLoading) {
        Text(stringResource(R.string.no_matching_apps), color = MaterialTheme.colorScheme.secondary)
    } else {
        LazyVerticalGrid(
            columns = GridCells.Adaptive(148.dp),
            state = grid,
            modifier = Modifier.fillMaxSize().testTag("picker_apps"),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(if (keyboardVisible) 12.dp else 6.dp),
        ) {
            items(picker.apps, key = { "${it.key.packageName}:${it.key.activityName}" }) { app ->
                appContent(app)
            }
        }
    }
}

@Composable
internal fun PickerAppLabel(
    app: InstalledApp,
    modifier: Modifier = Modifier,
    trailing: @Composable () -> Unit = {},
) {
    Row(
        modifier = modifier.fillMaxWidth().padding(8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        AppIcon(app, Modifier.size(32.dp).clip(RoundedCornerShape(10.dp)))
        Text(
            text = app.label,
            style = MaterialTheme.typography.bodyMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        trailing()
    }
}
