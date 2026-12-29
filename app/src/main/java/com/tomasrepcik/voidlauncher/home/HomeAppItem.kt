package com.tomasrepcik.voidlauncher.home

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitLongPressOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.AwaitPointerEventScope
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.tomasrepcik.voidlauncher.design.components.AppIcon
import com.tomasrepcik.voidlauncher.home.content.HomeAppActionButtons
import com.tomasrepcik.voidlauncher.home.content.HomeAppMenu
import com.tomasrepcik.voidlauncher.launcher.InstalledApp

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
internal fun PortraitHomeApp(app: InstalledApp, state: HomeAppRowState, actions: HomeAppRowActions) {
    Row(
        modifier = Modifier.homeAppGestures(app, state, actions).padding(8.dp),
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun LandscapeHomeApp(app: InstalledApp, state: HomeAppRowState, actions: HomeAppRowActions) {
    val modifier = Modifier.homeAppGestures(app, state, actions) { actions.onToggleMenu(true) }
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
    HomeAppMenu(state.showMenu, actions, showRemove = true)
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun Modifier.homeAppGestures(
    app: InstalledApp,
    state: HomeAppRowState,
    actions: HomeAppRowActions,
    onHoldRelease: () -> Unit = {},
): Modifier {
    val currentActions by rememberUpdatedState(actions)
    val currentOnHoldRelease by rememberUpdatedState(onHoldRelease)
    return this
        .fillMaxWidth()
        .clip(RoundedCornerShape(16.dp))
        .clickable(enabled = !state.showActions, onClick = actions.onClick)
        .pointerInput(app.key) {
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false)
                if (awaitLongPressOrCancellation(down.id) != null) {
                    currentActions.onLongPress()
                    val dragged = try {
                        trackHomeAppDrag(down.id, viewConfiguration.touchSlop, currentActions)
                    } finally {
                        currentActions.onRelease()
                    }
                    if (!dragged) currentOnHoldRelease()
                }
            }
        }
        .testTag("home_app_${app.label}")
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
