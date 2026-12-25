package com.ramagro.ai.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ramagro.ai.R
import com.ramagro.ai.data.model.ThemeMode

@Immutable
data class AgroExtendedColors(
    val bg: Color,
    val surface: Color,
    val surface2: Color,
    val text: Color,
    val text2: Color,
    val textMuted: Color,
    val primary: Color,
    val primaryDark: Color,
    val greenTint: Color,
    val sageCard: Color,
    val mintCard: Color,
    val pistachioCard: Color,
    val yellowCard: Color,
    val yellowPale: Color,
    val sand: Color,
    val skyCard: Color,
    val info: Color,
    val peach: Color,
    val btnDark: Color,
    val btnDarkFg: Color,
    val border: Color,
    val divider: Color,
    val success: Color,
    val successBg: Color,
    val warning: Color,
    val warningBg: Color,
    val error: Color,
    val errorBg: Color,
    val priceUp: Color,
    val priceDown: Color,
    val priceFlat: Color,
    val wxClearBg: Color,
    val wxSunnyBg: Color,
    val wxCloudyBg: Color,
    val wxRainBg: Color,
    val wxNightBg: Color,
    val wxNightFg: Color,
    val isDark: Boolean
)

val LightAgroColors = AgroExtendedColors(
    bg = Color(0xFFFAF9F4),
    surface = Color(0xFFFFFFFF),
    surface2 = Color(0xFFF3F6EE),
    text = Color(0xFF17211B),
    text2 = Color(0xFF4B5549),
    textMuted = Color(0xFF687266),
    primary = Color(0xFF3A5626),
    primaryDark = Color(0xFF2B451D),
    greenTint = Color(0xFFEBF3E3),
    sageCard = Color(0xFFE7F2DF),
    mintCard = Color(0xFFE6F4EC),
    pistachioCard = Color(0xFFEDF4DF),
    yellowCard = Color(0xFFFFF6D6),
    yellowPale = Color(0xFFFFFBEF),
    sand = Color(0xFFF3EFE4),
    skyCard = Color(0xFFE8F2FC),
    info = Color(0xFF1E5B94),
    peach = Color(0xFFFCEFE5),
    btnDark = Color(0xFF2F4D20),
    btnDarkFg = Color(0xFFFFFFFF),
    border = Color(0xFFDFE5D8),
    divider = Color(0xFFECEFE8),
    success = Color(0xFF1E6B38),
    successBg = Color(0xFFE6F4EA),
    warning = Color(0xFF9A6700),
    warningBg = Color(0xFFFFF3CC),
    error = Color(0xFFB42318),
    errorBg = Color(0xFFFDE8E6),
    priceUp = Color(0xFF166F39),
    priceDown = Color(0xFFBC2F2B),
    priceFlat = Color(0xFF687266),
    wxClearBg = Color(0xFFE8F2FC),
    wxSunnyBg = Color(0xFFFFF8DF),
    wxCloudyBg = Color(0xFFF1F4EE),
    wxRainBg = Color(0xFFE2F0F9),
    wxNightBg = Color(0xFF1B2B1C),
    wxNightFg = Color(0xFFF5F8F1),
    isDark = false
)

val DarkAgroColors = AgroExtendedColors(
    bg = Color(0xFF101511),
    surface = Color(0xFF18201B),
    surface2 = Color(0xFF202A23),
    text = Color(0xFFF3F6EF),
    text2 = Color(0xFFC4CEC5),
    textMuted = Color(0xFFA0ABA2),
    primary = Color(0xFF78D6A1),
    primaryDark = Color(0xFF2E4B1E),
    greenTint = Color(0xFF1E3122),
    sageCard = Color(0xFF1E3021),
    mintCard = Color(0xFF1A2F26),
    pistachioCard = Color(0xFF22341F),
    yellowCard = Color(0xFF342E18),
    yellowPale = Color(0xFF292414),
    sand = Color(0xFF23251E),
    skyCard = Color(0xFF182B3A),
    info = Color(0xFF7DD3FC),
    peach = Color(0xFF30241A),
    btnDark = Color(0xFF78D6A1),
    btnDarkFg = Color(0xFF102016),
    border = Color(0xFF2C3930),
    divider = Color(0xFF232F27),
    success = Color(0xFF78D6A1),
    successBg = Color(0xFF1A3123),
    warning = Color(0xFFF5C557),
    warningBg = Color(0xFF352A12),
    error = Color(0xFFF8857D),
    errorBg = Color(0xFF3A1D1B),
    priceUp = Color(0xFF78D6A1),
    priceDown = Color(0xFFF8857D),
    priceFlat = Color(0xFFA0ABA2),
    wxClearBg = Color(0xFF182B3A),
    wxSunnyBg = Color(0xFF2F2914),
    wxCloudyBg = Color(0xFF1C2421),
    wxRainBg = Color(0xFF142736),
    wxNightBg = Color(0xFF0C140F),
    wxNightFg = Color(0xFFF3F6EF),
    isDark = true
)

val LocalAgroColors = staticCompositionLocalOf { LightAgroColors }

val AppFontFamily = FontFamily(
    Font(R.font.inter, FontWeight.Normal),
    Font(R.font.inter, FontWeight.Medium),
    Font(R.font.inter, FontWeight.SemiBold),
    Font(R.font.inter, FontWeight.Bold)
)

val DevanagariFontFamily = FontFamily(
    Font(R.font.noto_sans_devanagari, FontWeight.Normal),
    Font(R.font.noto_sans_devanagari, FontWeight.Medium),
    Font(R.font.noto_sans_devanagari, FontWeight.SemiBold),
    Font(R.font.noto_sans_devanagari, FontWeight.Bold)
)

private val RamAgroTypography = Typography(
    headlineMedium = TextStyle(
        fontFamily = DevanagariFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 22.sp,
        lineHeight = 30.sp
    ),
    titleLarge = TextStyle(
        fontFamily = DevanagariFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 18.sp,
        lineHeight = 26.sp
    ),
    titleMedium = TextStyle(
        fontFamily = DevanagariFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp,
        lineHeight = 22.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = DevanagariFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 23.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = DevanagariFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 13.5.sp,
        lineHeight = 20.sp
    ),
    labelLarge = TextStyle(
        fontFamily = DevanagariFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    labelMedium = TextStyle(
        fontFamily = DevanagariFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp
    ),
    labelSmall = TextStyle(
        fontFamily = AppFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 14.sp
    )
)

private val RamAgroShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(22.dp)
)

@Composable
fun RamAgroTheme(
    themeMode: ThemeMode = ThemeMode.LIGHT,
    content: @Composable () -> Unit
) {
    val useDark = when (themeMode) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    val agro = if (useDark) DarkAgroColors else LightAgroColors
    val m3Scheme = if (useDark) {
        darkColorScheme(
            primary = agro.primary,
            onPrimary = Color(0xFF06281E),
            secondary = agro.info,
            background = agro.bg,
            onBackground = agro.text,
            surface = agro.surface,
            onSurface = agro.text,
            surfaceVariant = agro.surface2,
            onSurfaceVariant = agro.text2,
            outline = agro.border,
            error = agro.error
        )
    } else {
        lightColorScheme(
            primary = agro.primary,
            onPrimary = Color.White,
            secondary = agro.info,
            background = agro.bg,
            onBackground = agro.text,
            surface = agro.surface,
            onSurface = agro.text,
            surfaceVariant = agro.surface2,
            onSurfaceVariant = agro.text2,
            outline = agro.border,
            error = agro.error
        )
    }
    CompositionLocalProvider(LocalAgroColors provides agro) {
        MaterialTheme(
            colorScheme = m3Scheme,
            typography = RamAgroTypography,
            shapes = RamAgroShapes,
            content = content
        )
    }
}

object AgroTheme {
    val colors: AgroExtendedColors
        @Composable get() = LocalAgroColors.current
}
