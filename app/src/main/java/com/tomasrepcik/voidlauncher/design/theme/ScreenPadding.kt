package com.tomasrepcik.voidlauncher.design.theme

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

internal val LandscapeSidePadding = 32.dp
private val PortraitSidePadding = 24.dp

@Composable
internal fun Modifier.screenSidePadding(landscape: Boolean): Modifier =
    windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
        .padding(horizontal = if (landscape) LandscapeSidePadding else PortraitSidePadding)
