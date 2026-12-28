package com.virtualap.app.ui.theme

import android.content.SharedPreferences
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.virtualap.app.util.Constants
import com.virtualap.app.util.PreferencesManager

/**
 * State holder for theme preferences that updates reactively.
 * This allows instant theme changes without app restart.
 *
 * Uses SharedPreferences.OnSharedPreferenceChangeListener to detect
 * preference changes and update state reactively.
 * Based on KernelSU-Next's theme system.
 */
@Composable
fun rememberThemeState(): ThemeState {
    val prefsManager = PreferencesManager

    // Use mutableStateOf to hold theme state - this triggers recomposition when changed
    var followSystemTheme by remember { mutableStateOf(prefsManager.followSystemTheme) }
    var darkTheme by remember { mutableStateOf(prefsManager.darkTheme) }
    var amoledMode by remember { mutableStateOf(prefsManager.amoledMode) }
    var useDynamicColor by remember { mutableStateOf(prefsManager.useDynamicColor) }
    var themePalette by remember {
        mutableStateOf(ThemePalette.fromName(prefsManager.themePalette))
    }
    var useSystemFont by remember { mutableStateOf(prefsManager.useSystemFont) }

    // Register SharedPreferences listener to detect changes
    DisposableEffect(prefsManager) {
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
            // Update state when theme-related preferences change
            when (key) {
                Constants.KEY_FOLLOW_SYSTEM_THEME -> followSystemTheme = prefsManager.followSystemTheme
                Constants.KEY_DARK_THEME -> darkTheme = prefsManager.darkTheme
                Constants.KEY_AMOLED_MODE -> amoledMode = prefsManager.amoledMode
                Constants.KEY_USE_DYNAMIC_COLOR -> useDynamicColor = prefsManager.useDynamicColor
                Constants.KEY_THEME_PALETTE -> themePalette = ThemePalette.fromName(prefsManager.themePalette)
                Constants.KEY_USE_SYSTEM_FONT -> useSystemFont = prefsManager.useSystemFont
            }
        }

        // Get the underlying SharedPreferences and register listener
        prefsManager.prefs.registerOnSharedPreferenceChangeListener(listener)

        // Cleanup: unregister listener when composable is disposed
        onDispose {
            prefsManager.prefs.unregisterOnSharedPreferenceChangeListener(listener)
        }
    }

    val systemDark = isSystemInDarkTheme()
    val effectiveDarkTheme = if (followSystemTheme) systemDark else darkTheme

    // Return state that triggers recomposition when any theme preference changes
    return remember(followSystemTheme, darkTheme, amoledMode, useDynamicColor, systemDark, themePalette, useSystemFont) {
        ThemeState(
            followSystemTheme = followSystemTheme,
            darkTheme = effectiveDarkTheme,
            amoledMode = amoledMode,
            useDynamicColor = useDynamicColor,
            themePalette = themePalette,
            useSystemFont = useSystemFont
        )
    }
}

data class ThemeState(
    val followSystemTheme: Boolean,
    val darkTheme: Boolean,
    val amoledMode: Boolean,
    val useDynamicColor: Boolean,
    val themePalette: ThemePalette,
    val useSystemFont: Boolean
)
