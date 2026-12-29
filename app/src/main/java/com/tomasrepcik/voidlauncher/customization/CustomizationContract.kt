package com.tomasrepcik.voidlauncher.customization

import com.tomasrepcik.voidlauncher.launcher.ResolvedShortcut
import com.tomasrepcik.voidlauncher.launcher.ShortcutSlot
import com.tomasrepcik.voidlauncher.launcher.action.TextAssistant

data class CustomizationUiState(
    val shortcuts: List<ResolvedShortcut> = emptyList(),
    val defaultAssistant: TextAssistant? = null,
)

sealed interface CustomizationAction {
    data object Back : CustomizationAction
    data class EditShortcut(val slot: ShortcutSlot) : CustomizationAction
    data class SetDefaultAssistant(val assistant: TextAssistant?) : CustomizationAction
    data object OpenSchedules : CustomizationAction
    data object OpenPrivacyPolicy : CustomizationAction
    data object ShowNavigationTutorial : CustomizationAction
}
