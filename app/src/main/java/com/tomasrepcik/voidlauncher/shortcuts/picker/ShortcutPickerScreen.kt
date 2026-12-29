package com.tomasrepcik.voidlauncher.shortcuts.picker

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.tomasrepcik.voidlauncher.R
import com.tomasrepcik.voidlauncher.appcatalog.content.AppPicker
import com.tomasrepcik.voidlauncher.appcatalog.content.LandscapeAppPicker
import com.tomasrepcik.voidlauncher.appcatalog.content.PickerAppLabel
import com.tomasrepcik.voidlauncher.customization.settings.CustomizationHeader
import com.tomasrepcik.voidlauncher.customization.settings.displayName
import com.tomasrepcik.voidlauncher.design.components.SwipeNavigationActions
import com.tomasrepcik.voidlauncher.design.components.SwipeNavigationContainer
import com.tomasrepcik.voidlauncher.design.isLandscape
import com.tomasrepcik.voidlauncher.launcher.ShortcutSlot

@Composable
fun ShortcutPickerScreen(
    slot: ShortcutSlot,
    state: ShortcutPickerUiState,
    actions: ShortcutPickerActions,
) {
    val title = stringResource(R.string.pick_shortcut_title, slot.displayName())
    BoxWithConstraints(Modifier.fillMaxSize()) {
        if (isLandscape) {
            LandscapeShortcutPicker(title, state, actions)
        } else {
            PortraitShortcutPicker(title, state, actions)
        }
    }
}

@Composable
private fun LandscapeShortcutPicker(
    title: String,
    state: ShortcutPickerUiState,
    actions: ShortcutPickerActions,
) {
    LandscapeAppPicker(
        picker = AppPicker(
            apps = state.apps,
            query = state.query,
            isLoading = state.isSaving || (state.isLoading && state.apps.isEmpty()),
            rootTag = "shortcut_picker_root",
            searchTag = "shortcut_app_search",
            onQueryChange = actions.onQueryChange,
            onBack = actions.onBack,
        ),
        header = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(title, style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                SystemShortcutButtons(actions.onContactsSelected, actions.onCameraSelected, !state.isSaving)
            }
        },
        appContent = { app ->
            PickerAppLabel(
                app = app,
                modifier = Modifier.clickable(enabled = !state.isSaving) { actions.onAppSelected(app) },
            )
        },
    )
}

@Composable
private fun PortraitShortcutPicker(
    title: String,
    state: ShortcutPickerUiState,
    actions: ShortcutPickerActions,
) {
    Surface(modifier = Modifier.fillMaxSize()) {
        SwipeNavigationContainer(
            modifier = Modifier.fillMaxSize(),
            actions = SwipeNavigationActions(onClose = actions.onBack),
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                CustomizationHeader(
                    title = title,
                    modifier = Modifier.padding(start = 4.dp, end = 20.dp),
                    onBack = actions.onBack,
                )
                ShortcutPickerContent(
                    state = state,
                    actions = actions,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}
