package com.example.ui.theme

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.example.presentation.settings.ThemePreference
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * User-selectable typography comfort scale applied seamlessly across all screens.
 */
enum class FontScalePreference(
    val title: String,
    val description: String,
    val scale: Float
) {
    SMALL("صغير (مضغوط)", "يعرض محتوى أكثر في الشاشة", 0.90f),
    NORMAL("متوسط (افتراضي)", "الحجم القياسي المتوازن للقراءة", 1.00f),
    LARGE("كبير (مريح)", "خط أوضح ومريح للعين أثناء الحلقة", 1.12f),
    EXTRA_LARGE("كبير جداً", "أقصى وضوح للقراءة السريعة", 1.22f)
}

/**
 * Persistent, reactive appearance & UX preferences controller for Amjad App.
 * Defaults to DARK mode (الوضع الليلي الداكن) + NORMAL font scale + Haptics ON.
 */
object AppThemeManager {
    private const val PREFS_NAME = "amjad_app_theme_prefs"
    private const val KEY_THEME_PREF = "theme_preference"
    private const val KEY_FONT_SCALE = "font_scale_preference"
    private const val KEY_HAPTICS_ENABLED = "haptics_enabled"

    private val _themePreference = MutableStateFlow(ThemePreference.DARK)
    val themePreference: StateFlow<ThemePreference> = _themePreference.asStateFlow()

    private val _fontScalePreference = MutableStateFlow(FontScalePreference.NORMAL)
    val fontScalePreference: StateFlow<FontScalePreference> = _fontScalePreference.asStateFlow()

    private val _hapticsEnabled = MutableStateFlow(true)
    val hapticsEnabled: StateFlow<Boolean> = _hapticsEnabled.asStateFlow()

    var currentPreference by mutableStateOf(ThemePreference.DARK)
        private set

    var currentFontScale by mutableStateOf(FontScalePreference.NORMAL)
        private set

    var isHapticsEnabled by mutableStateOf(true)
        private set

    private var appContext: Context? = null

    fun init(context: Context) {
        appContext = context.applicationContext
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

        val savedTheme = prefs.getString(KEY_THEME_PREF, ThemePreference.DARK.name)
        val resolvedTheme = try {
            ThemePreference.valueOf(savedTheme ?: ThemePreference.DARK.name)
        } catch (_: Exception) {
            ThemePreference.DARK
        }
        currentPreference = resolvedTheme
        _themePreference.value = resolvedTheme
        AppThemeState.update(isDark = resolvedTheme != ThemePreference.LIGHT)

        val savedScale = prefs.getString(KEY_FONT_SCALE, FontScalePreference.NORMAL.name)
        val resolvedScale = try {
            FontScalePreference.valueOf(savedScale ?: FontScalePreference.NORMAL.name)
        } catch (_: Exception) {
            FontScalePreference.NORMAL
        }
        currentFontScale = resolvedScale
        _fontScalePreference.value = resolvedScale

        val savedHaptics = prefs.getBoolean(KEY_HAPTICS_ENABLED, true)
        isHapticsEnabled = savedHaptics
        _hapticsEnabled.value = savedHaptics
    }

    fun setThemePreference(preference: ThemePreference, context: Context? = null) {
        val ctx = context?.applicationContext ?: appContext
        currentPreference = preference
        _themePreference.value = preference
        ctx?.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            ?.edit()
            ?.putString(KEY_THEME_PREF, preference.name)
            ?.apply()
    }

    fun toggleDarkLight(currentlyDark: Boolean, context: Context? = null) {
        val next = if (currentlyDark) ThemePreference.LIGHT else ThemePreference.DARK
        setThemePreference(next, context)
    }

    fun setFontScalePreference(scalePref: FontScalePreference, context: Context? = null) {
        val ctx = context?.applicationContext ?: appContext
        currentFontScale = scalePref
        _fontScalePreference.value = scalePref
        ctx?.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            ?.edit()
            ?.putString(KEY_FONT_SCALE, scalePref.name)
            ?.apply()
    }

    fun setHapticsEnabled(enabled: Boolean, context: Context? = null) {
        val ctx = context?.applicationContext ?: appContext
        isHapticsEnabled = enabled
        _hapticsEnabled.value = enabled
        ctx?.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            ?.edit()
            ?.putBoolean(KEY_HAPTICS_ENABLED, enabled)
            ?.apply()
    }
}
