package com.tomasrepcik.voidlauncher.customization

import com.tomasrepcik.voidlauncher.launcher.ShortcutSlot

internal sealed interface CustomizationNavigationEvent {
    data object Back : CustomizationNavigationEvent
    data class EditShortcut(val slot: ShortcutSlot) : CustomizationNavigationEvent
    data object OpenSchedules : CustomizationNavigationEvent
    data object OpenPrivacyPolicy : CustomizationNavigationEvent
    data object ShowNavigationTutorial : CustomizationNavigationEvent
}
