package com.tomasrepcik.voidlauncher.customization

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.tomasrepcik.voidlauncher.R
import com.tomasrepcik.voidlauncher.appearance.HomeAppearanceActions
import com.tomasrepcik.voidlauncher.appearance.HomeAppearanceState
import com.tomasrepcik.voidlauncher.customization.settings.CustomizationHeader
import com.tomasrepcik.voidlauncher.customization.settings.CustomizationSettings
import com.tomasrepcik.voidlauncher.customization.settings.OpenSourceLicensesDialog
import com.tomasrepcik.voidlauncher.design.components.SwipeNavigationActions
import com.tomasrepcik.voidlauncher.design.components.SwipeNavigationContainer
import com.tomasrepcik.voidlauncher.design.isLandscape
import com.tomasrepcik.voidlauncher.design.theme.LandscapeSidePadding
import com.tomasrepcik.voidlauncher.design.theme.PortraitSidePadding
import com.tomasrepcik.voidlauncher.design.theme.screenSidePadding
import com.tomasrepcik.voidlauncher.launcher.ShortcutSlot
import com.tomasrepcik.voidlauncher.launcher.action.TextAssistant

@Composable
fun CustomizationScreen(
    state: CustomizationUiState,
    appearance: HomeAppearanceState,
    appearanceActions: HomeAppearanceActions,
    actions: CustomizationActions,
) {
    var showOpenSourceLicenses by rememberSaveable { mutableStateOf(false) }

    Surface(modifier = Modifier.fillMaxSize()) {
        SwipeNavigationContainer(
            modifier = Modifier.fillMaxSize(),
            actions = SwipeNavigationActions(onClose = actions.onBack),
        ) {
            BoxWithConstraints(Modifier.fillMaxSize()) {
                val sidePadding = if (isLandscape) LandscapeSidePadding else PortraitSidePadding
                Column(Modifier.fillMaxSize().screenSidePadding(sidePadding)) {
                    CustomizationHeader(
                        title = stringResource(R.string.customize_launcher),
                        onBack = actions.onBack,
                    )
                    CustomizationSettings(
                        state = state,
                        appearance = appearance,
                        appearanceActions = appearanceActions,
                        actions = actions,
                        onOpenLicenses = { showOpenSourceLicenses = true },
                    )
                }
            }
        }
    }

    if (showOpenSourceLicenses) {
        OpenSourceLicensesDialog(
            onDismiss = { showOpenSourceLicenses = false },
        )
    }
}

data class CustomizationActions(
    val onBack: () -> Unit,
    val onSetDefaultAssistant: (TextAssistant?) -> Unit,
    val onEditShortcut: (ShortcutSlot) -> Unit,
    val onOpenSchedules: () -> Unit,
    val onOpenPrivacyPolicy: () -> Unit,
    val onShowNavigationTutorial: () -> Unit,
)
