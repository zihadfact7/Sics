package com.example.ui.theme

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.example.ui.i18n.AppLanguage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class AppThemeMode(val code: String) {
    DARK("dark"),
    LIGHT("light"),
    SYSTEM("system");

    companion object {
        fun fromCode(code: String?): AppThemeMode =
            entries.firstOrNull { it.code == code } ?: DARK // Default is Auto Dark
    }
}

class ThemePreferences(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val _themeMode = MutableStateFlow(
        AppThemeMode.fromCode(prefs.getString(KEY_THEME_MODE, AppThemeMode.DARK.code))
    )
    val themeMode: StateFlow<AppThemeMode> = _themeMode.asStateFlow()

    fun setThemeMode(mode: AppThemeMode) {
        prefs.edit().putString(KEY_THEME_MODE, mode.code).apply()
        _themeMode.value = mode
    }

    companion object {
        private const val PREFS_NAME = "sics_prefs"
        private const val KEY_THEME_MODE = "app_theme_mode"
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

@Immutable
data class AppSemanticColors(
    val success: Color,
    val onSuccess: Color,
    val successContainer: Color,
    val onSuccessContainer: Color,
    val warning: Color,
    val onWarning: Color,
    val warningContainer: Color,
    val onWarningContainer: Color,
    val danger: Color,
    val onDanger: Color,
    val dangerContainer: Color,
    val onDangerContainer: Color,
    val info: Color,
    val onInfo: Color,
    val infoContainer: Color,
    val onInfoContainer: Color,
    val cardBorder: Color,
    val elevatedSurface: Color,
    val podiumGoldSurface: Color,
    val glassSurface: Color,
    val glassBorder: Color
)

private val LightSemanticColors = AppSemanticColors(
    success = SuccessGreenLight,
    onSuccess = OnSuccessLight,
    successContainer = SuccessContainerLight,
    onSuccessContainer = OnSuccessContainerLight,
    warning = SlateWarning,
    onWarning = OnWarningLight,
    warningContainer = SlateWarningContainer,
    onWarningContainer = OnWarningContainerLight,
    danger = ExpenseCrimson,
    onDanger = OnExpenseLight,
    dangerContainer = ExpenseContainer,
    onDangerContainer = OnExpenseContainer,
    info = JadeTertiary,
    onInfo = OnJadeTertiary,
    infoContainer = JadeTertiaryContainer,
    onInfoContainer = OnJadeTertiaryContainer,
    cardBorder = OutlineSubtle,
    elevatedSurface = SurfaceCardWhite,
    podiumGoldSurface = PodiumGoldBgLight,
    glassSurface = GlassLightSurface,
    glassBorder = GlassLightBorder
)

private val DarkSemanticColors = AppSemanticColors(
    success = DarkSuccessGreen,
    onSuccess = OnDarkSuccess,
    successContainer = DarkSuccessContainer,
    onSuccessContainer = OnDarkSuccessContainer,
    warning = DarkWarningAmber,
    onWarning = OnDarkWarning,
    warningContainer = DarkWarningContainer,
    onWarningContainer = OnDarkWarningContainer,
    danger = DarkExpenseCoral,
    onDanger = OnDarkExpense,
    dangerContainer = DarkExpenseContainer,
    onDangerContainer = OnDarkExpenseContainer,
    info = DarkSapphireTertiary,
    onInfo = OnDarkSapphireTertiary,
    infoContainer = DarkSapphireContainer,
    onInfoContainer = OnDarkSapphireContainer,
    cardBorder = DarkOutlineSubtle,
    elevatedSurface = DarkSurfaceCard,
    podiumGoldSurface = PodiumGoldBgDark,
    glassSurface = GlassDarkSurface,
    glassBorder = GlassDarkBorder
)

val LocalIsDarkTheme = compositionLocalOf { true }
val LocalAppColors = compositionLocalOf { DarkSemanticColors }

private val LightColorScheme = lightColorScheme(
    primary = EmeraldPrimary,
    onPrimary = OnEmeraldPrimary,
    primaryContainer = EmeraldPrimaryContainer,
    onPrimaryContainer = OnEmeraldPrimaryContainer,
    secondary = GoldSecondary,
    onSecondary = OnGoldSecondary,
    secondaryContainer = GoldSecondaryContainer,
    onSecondaryContainer = OnGoldSecondaryContainer,
    tertiary = JadeTertiary,
    onTertiary = OnJadeTertiary,
    tertiaryContainer = JadeTertiaryContainer,
    onTertiaryContainer = OnJadeTertiaryContainer,
    error = ExpenseCrimson,
    onError = OnExpenseLight,
    errorContainer = ExpenseContainer,
    onErrorContainer = OnExpenseContainer,
    background = IvoryBackground,
    onBackground = OnIvoryBackground,
    surface = IvorySurface,
    onSurface = OnIvoryBackground,
    surfaceVariant = SurfaceContainerLow,
    onSurfaceVariant = OnSurfaceVariantText,
    surfaceContainerLowest = SurfaceCardWhite,
    surfaceContainerLow = SurfaceContainerLow,
    surfaceContainer = SurfaceCardWhite,
    surfaceContainerHigh = SurfaceContainerHigh,
    outline = OutlineDefault,
    outlineVariant = OutlineSubtle
)

private val DarkColorScheme = darkColorScheme(
    primary = DarkEmeraldPrimary,
    onPrimary = OnDarkEmeraldPrimary,
    primaryContainer = DarkEmeraldPrimaryContainer,
    onPrimaryContainer = OnDarkEmeraldPrimaryContainer,
    secondary = DarkGoldSecondary,
    onSecondary = OnDarkGoldSecondary,
    secondaryContainer = DarkGoldSecondaryContainer,
    onSecondaryContainer = OnDarkGoldSecondaryContainer,
    tertiary = DarkSapphireTertiary,
    onTertiary = OnDarkSapphireTertiary,
    tertiaryContainer = DarkSapphireContainer,
    onTertiaryContainer = OnDarkSapphireContainer,
    error = DarkExpenseCoral,
    onError = OnDarkExpense,
    errorContainer = DarkExpenseContainer,
    onErrorContainer = OnDarkExpenseContainer,
    background = DarkBackground,
    onBackground = OnDarkBackground,
    surface = DarkBackground,
    onSurface = OnDarkBackground,
    surfaceVariant = DarkSurfaceContainerHigh,
    onSurfaceVariant = DarkOnSurfaceVariant,
    surfaceContainerLowest = DarkSurfaceCard,
    surfaceContainerLow = DarkSurfaceCard,
    surfaceContainer = DarkSurfaceCard,
    surfaceContainerHigh = DarkSurfaceContainerHigh,
    outline = DarkOutlineDefault,
    outlineVariant = DarkOutlineSubtle
)

private val AppShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun SomitiKhataTheme(
    themeMode: AppThemeMode = AppThemeMode.DARK,
    language: AppLanguage = AppLanguage.BN,
    darkTheme: Boolean = when (themeMode) {
        AppThemeMode.DARK -> true
        AppThemeMode.LIGHT -> false
        AppThemeMode.SYSTEM -> isSystemInDarkTheme()
    },
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val semanticColors = if (darkTheme) DarkSemanticColors else LightSemanticColors
    val appTypography = typographyFor(language)
    val view = LocalView.current

    if (!view.isInEditMode) {
        SideEffect {
            val window = view.context.findActivity()?.window ?: return@SideEffect
            val insetsController = WindowCompat.getInsetsController(window, view)
            // Light theme needs dark icons; dark theme needs light icons.
            insetsController.isAppearanceLightStatusBars = !darkTheme
            insetsController.isAppearanceLightNavigationBars = !darkTheme
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                window.isStatusBarContrastEnforced = false
                window.isNavigationBarContrastEnforced = false
            }
        }
    }

    CompositionLocalProvider(
        LocalIsDarkTheme provides darkTheme,
        LocalAppColors provides semanticColors
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = appTypography,
            shapes = AppShapes,
            content = content
        )
    }
}
