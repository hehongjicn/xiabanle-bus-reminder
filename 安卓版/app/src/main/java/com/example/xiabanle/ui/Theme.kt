package com.example.xiabanle.ui

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.xiabanle.model.DEFAULT_THEME_ID
import com.example.xiabanle.model.normalizeThemeId

/**
 * 一套界面风格的完整配色。
 *
 * 色值与电脑版 `web/index.html` 中的 CSS 变量一一对应，
 * 保证两端视觉一致；`_grid` / `_glow1` / `_glow2` / `_cardA` / `_cardB`
 * 在网页端是带透明度的 rgba，这里统一折算成 0xAARRGGBB 的实色。
 */
data class ThemePalette(
    val id: String,
    val name: String,
    val description: String,
    val background: Color,
    val backgroundAlt: Color,
    val panel: Color,
    val panelLight: Color,
    val border: Color,
    val cyan: Color,
    val cyanDim: Color,
    val purple: Color,
    val green: Color,
    val amber: Color,
    val red: Color,
    val blue: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val cardBorder: Color,
    val barBg: Color,
    val btnBg: Color,
    val logoBg: Color,
    val grid: Color,
    val glow1: Color,
    val glow2: Color,
    val cardA: Color,
    val cardB: Color,
    val radius: Dp,
    val radiusSmall: Dp,
) {
    /** 主题卡片展示用的四个代表色：主色 / 次色 / 成功色 / 底色。 */
    val swatches: List<Color> get() = listOf(cyan, purple, green, background)
}

/** 科技霓虹：深空蓝底 + 霓虹青紫。 */
val NeonPalette = ThemePalette(
    id = "neon",
    name = "科技霓虹",
    description = "深空蓝 · 霓虹青紫",
    background = Color(0xFF050A14),
    backgroundAlt = Color(0xFF091423),
    panel = Color(0xFF060E1B),
    panelLight = Color(0xFF060F1C),
    border = Color(0xFF1C3350),
    cyan = Color(0xFF00E5FF),
    cyanDim = Color(0xFF0089A8),
    purple = Color(0xFFA46BFF),
    green = Color(0xFF00E6A0),
    amber = Color(0xFFFFB740),
    red = Color(0xFFFF5C6C),
    blue = Color(0xFFA46BFF),
    textPrimary = Color(0xFFE8F4FF),
    textSecondary = Color(0xFF8FA8C4),
    textMuted = Color(0xFF536B88),
    cardBorder = Color(0xFF1C3350),
    barBg = Color(0xFF172B44),
    btnBg = Color(0xFF0B1524),
    logoBg = Color(0xFF0A1422),
    grid = Color(0x471A2A4A),
    glow1 = Color(0x2900E5FF),
    glow2 = Color(0x1FA46BFF),
    cardA = Color(0xF5111E33),
    cardB = Color(0xF5091424),
    radius = 16.dp,
    radiusSmall = 10.dp,
)

/** 樱粉紫：紫黑深底 + 樱粉主色。 */
val SakuraPalette = ThemePalette(
    id = "sakura",
    name = "樱粉紫",
    description = "紫黑深底 · 樱粉",
    background = Color(0xFF100A18),
    backgroundAlt = Color(0xFF160E22),
    panel = Color(0xFF191026),
    panelLight = Color(0xFF1A1127),
    border = Color(0xFF4A3168),
    cyan = Color(0xFFFF7EB6),
    cyanDim = Color(0xFFB94A80),
    purple = Color(0xFFA78BFA),
    green = Color(0xFF58E0B0),
    amber = Color(0xFFFFC44D),
    red = Color(0xFFFF6B8A),
    blue = Color(0xFFA78BFA),
    textPrimary = Color(0xFFF6E9FF),
    textSecondary = Color(0xFFB295C9),
    textMuted = Color(0xFF7A6289),
    cardBorder = Color(0xFF4A3168),
    barBg = Color(0xFF3E2958),
    btnBg = Color(0xFF241835),
    logoBg = Color(0xFF1A1026),
    grid = Color(0x47583A78),
    glow1 = Color(0x29FF7EB6),
    glow2 = Color(0x24A78BFA),
    cardA = Color(0xF5261A38),
    cardB = Color(0xF5160E22),
    radius = 16.dp,
    radiusSmall = 10.dp,
)

/** 薄荷绿：墨绿深底 + 薄荷青主色。 */
val MintPalette = ThemePalette(
    id = "mint",
    name = "薄荷绿",
    description = "墨绿深底 · 薄荷青",
    background = Color(0xFF04140F),
    backgroundAlt = Color(0xFF071A15),
    panel = Color(0xFF061A14),
    panelLight = Color(0xFF061B15),
    border = Color(0xFF17473A),
    cyan = Color(0xFF35E0A1),
    cyanDim = Color(0xFF12896A),
    purple = Color(0xFF24C8C8),
    green = Color(0xFF35E0A1),
    amber = Color(0xFFFFC44D),
    red = Color(0xFFFF6B6B),
    blue = Color(0xFF24C8C8),
    textPrimary = Color(0xFFE2F7EF),
    textSecondary = Color(0xFF7FB3A3),
    textMuted = Color(0xFF4E7D6F),
    cardBorder = Color(0xFF17473A),
    barBg = Color(0xFF133D31),
    btnBg = Color(0xFF0C241C),
    logoBg = Color(0xFF081A14),
    grid = Color(0x47185042),
    glow1 = Color(0x2635E0A1),
    glow2 = Color(0x1F24C8C8),
    cardA = Color(0xF50E2A21),
    cardB = Color(0xF5071A15),
    radius = 16.dp,
    radiusSmall = 10.dp,
)

/** 极简纯黑：无光效、克制的纯黑主题（默认）。 */
val MonoPalette = ThemePalette(
    id = "mono",
    name = "极简纯黑",
    description = "无光效 · 省电克制",
    background = Color(0xFF0A0A0A),
    backgroundAlt = Color(0xFF0E0E0E),
    panel = Color(0xFF121212),
    panelLight = Color(0xFF121212),
    border = Color(0xFF2E2E2E),
    cyan = Color(0xFFEDEDED),
    cyanDim = Color(0xFF8A8A8A),
    purple = Color(0xFFB0B0B0),
    green = Color(0xFF8FBF8F),
    amber = Color(0xFFD9C08A),
    red = Color(0xFFE0655F),
    blue = Color(0xFFB0B0B0),
    textPrimary = Color(0xFFF2F2F2),
    textSecondary = Color(0xFF9A9A9A),
    textMuted = Color(0xFF6E6E6E),
    cardBorder = Color(0xFF2E2E2E),
    barBg = Color(0xFF282828),
    btnBg = Color(0xFF1B1B1B),
    logoBg = Color(0xFF111111),
    grid = Color(0x0DFFFFFF),
    glow1 = Color(0x00000000),
    glow2 = Color(0x00000000),
    cardA = Color(0xFA1A1A1A),
    cardB = Color(0xFA0E0E0E),
    radius = 16.dp,
    radiusSmall = 10.dp,
)

/** 奶油草莓：可爱圆角 + 草莓粉主色。 */
val CutePalette = ThemePalette(
    id = "cute",
    name = "奶油草莓",
    description = "可爱圆角 · 草莓粉",
    background = Color(0xFF170D13),
    backgroundAlt = Color(0xFF200F18),
    panel = Color(0xFF27141E),
    panelLight = Color(0xFF291520),
    border = Color(0xFF5B3348),
    cyan = Color(0xFFFF8FAB),
    cyanDim = Color(0xFFD95F84),
    purple = Color(0xFFC9A7FF),
    green = Color(0xFF7ED6A5),
    amber = Color(0xFFFFD6A5),
    red = Color(0xFFFF6B8A),
    blue = Color(0xFFC9A7FF),
    textPrimary = Color(0xFFFFEEF4),
    textSecondary = Color(0xFFD5A3B6),
    textMuted = Color(0xFFA97D90),
    cardBorder = Color(0xFF5B3348),
    barBg = Color(0xFF4D2B3D),
    btnBg = Color(0xFF2F1926),
    logoBg = Color(0xFF2A1520),
    grid = Color(0x00000000),
    glow1 = Color(0x2EFF8FAB),
    glow2 = Color(0x29C9A7FF),
    cardA = Color(0xF53A1E2B),
    cardB = Color(0xF5200F18),
    radius = 22.dp,
    radiusSmall = 14.dp,
)

/** 全部可选界面风格（展示顺序即设置页中的顺序）。 */
val THEME_PALETTES: List<ThemePalette> = listOf(
    NeonPalette,
    SakuraPalette,
    MintPalette,
    MonoPalette,
    CutePalette,
)

/** 根据界面风格标识取配色，非法标识回落到默认风格。 */
fun paletteFor(themeId: String?): ThemePalette {
    val id = normalizeThemeId(themeId)
    return THEME_PALETTES.firstOrNull { it.id == id } ?: MonoPalette
}
/** 当前生效的配色，通过 CompositionLocal 向下传递。 */
val LocalThemePalette = staticCompositionLocalOf { MonoPalette }

/**
 * 配色兼容层：保留原有静态导入写法（`import ...TechColors.Cyan`），
 * 取值改为从当前主题动态读取。
 */
object TechColors {
    val Background: Color
        @Composable get() = LocalThemePalette.current.background
    val BackgroundAlt: Color
        @Composable get() = LocalThemePalette.current.backgroundAlt
    val Panel: Color
        @Composable get() = LocalThemePalette.current.panel
    val PanelLight: Color
        @Composable get() = LocalThemePalette.current.panelLight
    val Border: Color
        @Composable get() = LocalThemePalette.current.border
    val Cyan: Color
        @Composable get() = LocalThemePalette.current.cyan
    val CyanDim: Color
        @Composable get() = LocalThemePalette.current.cyanDim
    val Purple: Color
        @Composable get() = LocalThemePalette.current.purple
    val Green: Color
        @Composable get() = LocalThemePalette.current.green
    val Amber: Color
        @Composable get() = LocalThemePalette.current.amber
    val Red: Color
        @Composable get() = LocalThemePalette.current.red
    val Blue: Color
        @Composable get() = LocalThemePalette.current.blue
    val TextPrimary: Color
        @Composable get() = LocalThemePalette.current.textPrimary
    val TextSecondary: Color
        @Composable get() = LocalThemePalette.current.textSecondary
    val TextMuted: Color
        @Composable get() = LocalThemePalette.current.textMuted
    val CardBorder: Color
        @Composable get() = LocalThemePalette.current.cardBorder
    val BarBg: Color
        @Composable get() = LocalThemePalette.current.barBg
    val BtnBg: Color
        @Composable get() = LocalThemePalette.current.btnBg
    val LogoBg: Color
        @Composable get() = LocalThemePalette.current.logoBg
}

/** 由配色生成 Material3 深色方案。 */
fun colorSchemeFor(palette: ThemePalette): ColorScheme = darkColorScheme(
    primary = palette.cyan,
    onPrimary = palette.background,
    primaryContainer = palette.panelLight,
    onPrimaryContainer = palette.textPrimary,
    secondary = palette.purple,
    onSecondary = palette.background,
    tertiary = palette.green,
    background = palette.background,
    onBackground = palette.textPrimary,
    surface = palette.panel,
    onSurface = palette.textPrimary,
    surfaceVariant = palette.panelLight,
    onSurfaceVariant = palette.textSecondary,
    outline = palette.border,
    error = palette.red,
    onError = Color.White,
)

private val TechTypography = Typography(
    titleLarge = TextStyle(fontSize = 22.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.5.sp),
    titleMedium = TextStyle(fontSize = 17.sp, fontWeight = FontWeight.SemiBold),
    bodyLarge = TextStyle(fontSize = 15.sp),
    bodyMedium = TextStyle(fontSize = 13.sp),
    labelLarge = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.SemiBold),
    labelMedium = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.Medium),
    labelSmall = TextStyle(fontSize = 10.sp),
)

/**
 * 应用界面风格。
 *
 * @param themeId 界面风格标识（neon / sakura / mint / mono / cute），非法值回落到默认风格。
 */
@Composable
fun TechTheme(themeId: String = DEFAULT_THEME_ID, content: @Composable () -> Unit) {
    val palette = paletteFor(themeId)
    CompositionLocalProvider(LocalThemePalette provides palette) {
        MaterialTheme(
            colorScheme = colorSchemeFor(palette),
            typography = TechTypography,
            content = content,
        )
    }
}
