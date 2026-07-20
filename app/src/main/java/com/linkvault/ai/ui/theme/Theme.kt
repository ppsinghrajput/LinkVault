package com.linkvault.ai.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.linkvault.ai.data.settings.ThemeMode

// Brand palette — "Save Once. Find Forever."
val BrandBlue = Color(0xFF2563EB)
val BrandBlueLight = Color(0xFF8FB0F6)
val BrandGreen = Color(0xFF22C55E)
val LightBackground = Color(0xFFF8FAFC)
val DarkBackground = Color(0xFF0F172A)

private val LightColors = lightColorScheme(
    primary = BrandBlue,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFDBE7FE),
    onPrimaryContainer = Color(0xFF14316E),
    secondary = BrandGreen,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFD7F5E2),
    onSecondaryContainer = Color(0xFF0D4A26),
    background = LightBackground,
    onBackground = Color(0xFF0F172A),
    surface = Color.White,
    onSurface = Color(0xFF0F172A),
    surfaceVariant = Color(0xFFE9EEF6),
    onSurfaceVariant = Color(0xFF44506A),
    outline = Color(0xFF74809A)
)

private val DarkColors = darkColorScheme(
    primary = BrandBlueLight,
    onPrimary = Color(0xFF0B2454),
    primaryContainer = Color(0xFF1E3F86),
    onPrimaryContainer = Color(0xFFDBE7FE),
    secondary = Color(0xFF7FE0A4),
    onSecondary = Color(0xFF04351A),
    secondaryContainer = Color(0xFF14532D),
    onSecondaryContainer = Color(0xFFD7F5E2),
    background = DarkBackground,
    onBackground = Color(0xFFE2E8F0),
    surface = Color(0xFF16223D),
    onSurface = Color(0xFFE2E8F0),
    surfaceVariant = Color(0xFF243355),
    onSurfaceVariant = Color(0xFFB6C0D4),
    outline = Color(0xFF8892A8)
)

val LinkVaultShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

val LinkVaultTypography = Typography(
    headlineSmall = Typography().headlineSmall.copy(fontWeight = FontWeight.Bold),
    titleLarge = Typography().titleLarge.copy(fontWeight = FontWeight.Bold),
    titleMedium = Typography().titleMedium.copy(fontWeight = FontWeight.SemiBold),
    labelSmall = Typography().labelSmall.copy(letterSpacing = 0.4.sp)
)

@Composable
fun LinkVaultTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val darkTheme = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> DarkColors
        else -> LightColors
    }
    MaterialTheme(
        colorScheme = colorScheme,
        shapes = LinkVaultShapes,
        typography = LinkVaultTypography,
        content = content
    )
}
