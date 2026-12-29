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
    const val GENERAL = 0
    const val GRAPHICS = 1
    const val AUDIO = 2
    const val CONTROLS = 3
    const val GAMEPLAY = 4
    const val LANGUAGE = 5
    const val ABOUT = 6
    const val ACCESSIBILITY = GENERAL
    const val CREDITS = ABOUT
}

data class MainMenuState(
    val hasSavedCheckpoint: Boolean = false,
    val isSoundEnabled: Boolean = true,
    val activeDialog: MenuDialog = MenuDialog.NONE,
    val settingsInitialTab: Int = SettingsTab.GENERAL,
    val versionText: String = "1.0.0"
)
