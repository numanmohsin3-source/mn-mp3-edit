package com.mn.mp3edit.ui.theme

import android.content.Context
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color

/**
 * MN Music Player display themes. Switching a theme recolors the entire MN Mp3 Edit UI
 * immediately and persists the choice locally in SharedPreferences.
 */
enum class MnThemeOption(
    val displayName: String,
    val emoji: String,
    val bg: Color,
    val surface: Color,
    val surfaceAlt: Color,
    val primary: Color,
    val secondary: Color,
    val glowTop: Color
) {
    NEON_NIGHT("Neon Night", "🌃", Color(0xFF080B14), Color(0xFF111726), Color(0xFF1A2236), Color(0xFF25F4EE), Color(0xFFFE2C55), Color(0xFF141E30)),
    AMOLED_BLACK("AMOLED Black", "🖤", Color(0xFF000000), Color(0xFF0D0D0D), Color(0xFF1A1A1A), Color(0xFFE5E7EB), Color(0xFF22D3EE), Color(0xFF111111)),
    OCEAN_BLUE("Ocean Blue", "🌊", Color(0xFF06111F), Color(0xFF0C1C30), Color(0xFF132A45), Color(0xFF38BDF8), Color(0xFF818CF8), Color(0xFF0B2545)),
    ROYAL_PURPLE("Royal Purple", "💜", Color(0xFF0D0717), Color(0xFF181026), Color(0xFF241838), Color(0xFFC084FC), Color(0xFFF472B6), Color(0xFF2A1450)),
    SUNSET_GOLD("Sunset Gold", "🌅", Color(0xFF120A08), Color(0xFF1E1311), Color(0xFF2B1B17), Color(0xFFFFB84D), Color(0xFFFF5E62), Color(0xFF3A1C12)),
    EMERALD("Emerald", "🌿", Color(0xFF04120D), Color(0xFF0A1E17), Color(0xFF123026), Color(0xFF34D399), Color(0xFFA3E635), Color(0xFF0C3326)),
    ROSE_GOLD("Rose Gold", "🌸", Color(0xFF14090D), Color(0xFF211217), Color(0xFF301C23), Color(0xFFFDA4AF), Color(0xFFFBBF24), Color(0xFF3B1622))
}

object MnThemeState {
    private const val PREFS = "mn_mp3_edit_theme_prefs"
    private const val KEY = "theme"
    private var appContext: Context? = null

    var current by mutableStateOf(MnThemeOption.NEON_NIGHT)
        private set

    fun init(context: Context) {
        appContext = context.applicationContext
        val saved = appContext!!.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, null)
        current = MnThemeOption.entries.firstOrNull { it.name == saved } ?: MnThemeOption.NEON_NIGHT
    }

    fun set(option: MnThemeOption) {
        current = option
        appContext?.getSharedPreferences(PREFS, Context.MODE_PRIVATE)?.edit()?.putString(KEY, option.name)?.apply()
    }
}

val MnCyan: Color get() = MnThemeState.current.primary
val MnPink: Color get() = MnThemeState.current.secondary
val MnBg: Color get() = MnThemeState.current.bg
val MnSurface: Color get() = MnThemeState.current.surface
val MnSurfaceAlt: Color get() = MnThemeState.current.surfaceAlt
val MnGlowTop: Color get() = MnThemeState.current.glowTop

@Composable
fun MnMp3EditTheme(content: @Composable () -> Unit) {
    val t = MnThemeState.current
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = t.primary,
            onPrimary = Color(0xFF041C1E),
            primaryContainer = t.primary.copy(alpha = 0.20f),
            onPrimaryContainer = t.primary,
            secondary = t.secondary,
            onSecondary = Color.White,
            secondaryContainer = t.secondary.copy(alpha = 0.20f),
            onSecondaryContainer = t.secondary,
            tertiary = t.primary,
            onTertiary = Color(0xFF041C1E),
            tertiaryContainer = t.surfaceAlt,
            onTertiaryContainer = t.primary,
            background = t.bg,
            onBackground = Color(0xFFF8FAFC),
            surface = t.surface,
            onSurface = Color(0xFFF8FAFC),
            surfaceVariant = t.surfaceAlt,
            onSurfaceVariant = Color(0xFFCBD5E1),
            outline = Color(0xFF334155),
            error = Color(0xFFFF6B81),
            onError = Color(0xFF3B0812),
            errorContainer = Color(0xFF4C111E),
            onErrorContainer = Color(0xFFFFD6DC)
        ),
        typography = Typography,
        content = content
    )
}
