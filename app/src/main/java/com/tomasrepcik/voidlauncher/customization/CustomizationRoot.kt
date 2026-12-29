package com.tomasrepcik.voidlauncher.customization

import android.widget.Toast
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import com.tomasrepcik.voidlauncher.R
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tomasrepcik.voidlauncher.appearance.HomeAppearanceActions
import com.tomasrepcik.voidlauncher.appearance.HomeAppearanceAction
import com.tomasrepcik.voidlauncher.appearance.HomeAppearanceViewModel
import com.tomasrepcik.voidlauncher.appearance.rememberSystemImageSelector
import com.tomasrepcik.voidlauncher.launcher.navigation.LauncherNavigator
import com.tomasrepcik.voidlauncher.launcher.navigation.ScheduleListRoute
import com.tomasrepcik.voidlauncher.launcher.navigation.ShortcutPickerRoute
import com.tomasrepcik.voidlauncher.launcher.root.HandleRootActions
import com.tomasrepcik.voidlauncher.onboarding.NavigationTutorial
import org.koin.androidx.compose.koinViewModel

private const val PRIVACY_POLICY_URL = "https://tomasrepcik.dev/voidlauncher/privacy-policy"

@Composable
internal fun CustomizationRoot(
    navigator: LauncherNavigator,
    snackbarHostState: SnackbarHostState,
    appearanceViewModel: HomeAppearanceViewModel,
    viewModel: CustomizationViewModel = koinViewModel(),
) {
    HandleRootActions(viewModel.rootActions, snackbarHostState)
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val appearance by appearanceViewModel.state.collectAsStateWithLifecycle()
    var showNavigationTutorial by rememberSaveable { mutableStateOf(false) }
    val imageSelector = rememberSystemImageSelector { uri ->
        appearanceViewModel.onAction(HomeAppearanceAction.SelectBackground(uri))
    }
    val appearanceActions = remember(appearanceViewModel, imageSelector) {
        HomeAppearanceActions(
            onChooseBackground = imageSelector::chooseImage,
            onRestoreDefault = {
                appearanceViewModel.onAction(HomeAppearanceAction.RestoreDefaultBackground)
            },
            onUseBackgroundColorsChange = {
                appearanceViewModel.onAction(HomeAppearanceAction.SetUseBackgroundColors(it))
            },
        )
    }
    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current
    LaunchedEffect(viewModel, navigator, uriHandler, context) {
        viewModel.navigation.collect { destination ->
            when (destination) {
                CustomizationNavigationEvent.Back -> navigator.goBack()
                is CustomizationNavigationEvent.EditShortcut -> {
                    navigator.open(ShortcutPickerRoute(destination.slot))
                }
                CustomizationNavigationEvent.OpenSchedules -> navigator.open(ScheduleListRoute)
                CustomizationNavigationEvent.OpenPrivacyPolicy -> {
                    try {
                        uriHandler.openUri(PRIVACY_POLICY_URL)
                    } catch (_: IllegalArgumentException) {
                        Toast.makeText(context, R.string.error_destination_unavailable, Toast.LENGTH_SHORT).show()
                    }
                }
                CustomizationNavigationEvent.ShowNavigationTutorial -> {
                    showNavigationTutorial = true
                }
            }
        }
    }
    CustomizationScreen(
        state = state,
        appearance = appearance,
        appearanceActions = appearanceActions,
        actions = CustomizationActions(
            onBack = { viewModel.onAction(CustomizationAction.Back) },
            onSetDefaultAssistant = { viewModel.onAction(CustomizationAction.SetDefaultAssistant(it)) },
            onEditShortcut = { viewModel.onAction(CustomizationAction.EditShortcut(it)) },
            onOpenSchedules = { viewModel.onAction(CustomizationAction.OpenSchedules) },
            onOpenPrivacyPolicy = { viewModel.onAction(CustomizationAction.OpenPrivacyPolicy) },
            onShowNavigationTutorial = {
                viewModel.onAction(CustomizationAction.ShowNavigationTutorial)
            },
        ),
    )
    if (showNavigationTutorial) {
        NavigationTutorial(onFinish = { showNavigationTutorial = false })
    }
}
