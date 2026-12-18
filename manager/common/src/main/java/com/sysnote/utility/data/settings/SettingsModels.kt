package com.sysnote.utility.data.settings

import com.sysnote.utility.domain.model.AnimationSpeed
import kotlinx.serialization.Serializable

@Serializable
internal data class CompanionBridgeConfig(
    val address: String? = null,
    val name: String? = null,
    val secret: String? = null,
    val enabled: Boolean? = null,
    val remembered: Boolean = false,
) {
    override fun toString() = "CompanionBridgeConfig(enabled=$enabled, remembered=$remembered)"
}

@Serializable
internal data class ThemePreferences(
    val highContrast: Boolean = false,
    val mode: String = "system",
    val seedColor: Int? = null,
    val legacyColor: String? = null,
    val dynamicColor: Boolean = true,
    val colorSpec: String? = null,
    val paletteStyle: String? = null,
)

@Serializable
internal data class PlatformPreferences(
    val locale: String = "system",
    val dpi: Int? = null,
    val animationSpeed: Float = AnimationSpeed.Normal.multiplier,
    val predictiveBackAnimation: String = "",
    val predictiveBackExitDirection: String = "",
    val useAltIcon: Boolean = false,
    val useBuiltinMonoFont: Boolean = false,
    val autoJailbreak: Boolean = false,
    val useSoftReboot: Boolean = false,
    val enableSwipeDismiss: Boolean = true,
    val pagerInterceptionMode: Int = 1,
    val suCompatMode: Int? = null,
    val firstRun: Boolean = true,
    val webDebugging: Boolean = false,
    val developerOptions: Boolean = false,
    val autoSoftRebootFlash: Boolean = false,
    val intentToken: String? = null,
) {
    override fun toString() = "PlatformPreferences(locale=$locale, dpi=$dpi)"
}
