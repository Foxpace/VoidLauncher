package com.tomasrepcik.voidlauncher.design

import androidx.compose.foundation.layout.BoxWithConstraintsScope

internal val BoxWithConstraintsScope.isLandscape: Boolean
    get() = maxWidth > maxHeight
