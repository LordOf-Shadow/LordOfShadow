package com.lordofshadow.feature.gameplay.ui.mainmenu

enum class MenuDialog {
    NONE,
    NEW_GAME_CONFIRM,
    CAMPAIGN_CODEX,
    SETTINGS,
    CHARACTER_GALLERY,
    REWARDS,
    ACHIEVEMENTS,
    NOTIFICATIONS,
    STORE,
    PRIVACY_POLICY,
    TERMS_OF_SERVICE,
    SOCIAL_UNCONFIGURED,
    EXIT_CONFIRM
}

object SettingsTab {
    const val AUDIO = 0
    const val GRAPHICS = 1
    const val CONTROLS = 2
    const val LANGUAGE = 3
    const val ACCESSIBILITY = 4
    const val CREDITS = 5
}

data class MainMenuState(
    val hasSavedCheckpoint: Boolean = false,
    val isSoundEnabled: Boolean = true,
    val activeDialog: MenuDialog = MenuDialog.NONE,
    val settingsInitialTab: Int = SettingsTab.AUDIO,
    val versionText: String = "1.0.0"
)
