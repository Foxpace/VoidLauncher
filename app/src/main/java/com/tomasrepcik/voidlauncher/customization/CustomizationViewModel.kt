package com.tomasrepcik.voidlauncher.customization

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tomasrepcik.voidlauncher.customization.data.PreferencesRepository
import com.tomasrepcik.voidlauncher.launcher.LauncherRootAction
import com.tomasrepcik.voidlauncher.launcher.sendWriteResult
import com.tomasrepcik.voidlauncher.shortcuts.data.ShortcutRepository
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class CustomizationViewModel(
    shortcuts: ShortcutRepository,
    private val preferences: PreferencesRepository,
) : ViewModel() {
    private val rootActionChannel = Channel<LauncherRootAction>(Channel.BUFFERED)
    internal val rootActions = rootActionChannel.receiveAsFlow()

    private val navigationChannel = Channel<CustomizationNavigationEvent>(Channel.BUFFERED)
    internal val navigation = navigationChannel.receiveAsFlow()

    val uiState: StateFlow<CustomizationUiState> =
        combine(shortcuts.shortcuts, preferences.preferences) { currentShortcuts, settings ->
            CustomizationUiState(
                defaultAssistant = settings?.defaultAssistant,
                shortcuts = currentShortcuts.orEmpty().sortedBy { it.slot.ordinal },
            )
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = CustomizationUiState(),
        )

    fun onAction(action: CustomizationAction) {
        val event = when (action) {
            is CustomizationAction.SetDefaultAssistant -> {
                viewModelScope.launch {
                    rootActionChannel.sendWriteResult(preferences.setDefaultAssistant(action.assistant))
                }
                return
            }
            CustomizationAction.Back -> CustomizationNavigationEvent.Back
            is CustomizationAction.EditShortcut -> CustomizationNavigationEvent.EditShortcut(action.slot)
            CustomizationAction.OpenSchedules -> CustomizationNavigationEvent.OpenSchedules
            CustomizationAction.OpenPrivacyPolicy -> CustomizationNavigationEvent.OpenPrivacyPolicy
            CustomizationAction.ShowNavigationTutorial ->
                CustomizationNavigationEvent.ShowNavigationTutorial
        }
        navigationChannel.trySend(event)
    }
}
