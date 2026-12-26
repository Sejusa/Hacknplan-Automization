package com.sejusa.hacknplanfeedback.ui

import android.os.Build
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.LocalActivity
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sejusa.hacknplanfeedback.R
import com.sejusa.hacknplanfeedback.data.Style

/** Para las piezas propias de un estilo que no se pueden cambiar desde el tema de Material. */
val LocalStyle = staticCompositionLocalOf { Style.Roninraver }

private val Smoke = Color(0xFF060A08)
private val Bone = Color(0xFFE4ECE7)
private val Ash = Color(0xFF9FADA5)
private val Mint = Color(0xFF1AFF8C)
private val DarkMint = Color(0xFF123A27)
private val Blood = Color(0xFF570812)

/** Los colores de los menús del juego: humo casi negro, texto hueso o gris y menta como luz. La sangre avisa. */
internal val RoninraverColors = darkColorScheme(
    primary = Mint,
    onPrimary = Color(0xFF03140B),
    primaryContainer = DarkMint,
    onPrimaryContainer = Bone,
    inversePrimary = Color(0xFF006D38),
    secondary = Ash,
    onSecondary = Smoke,
    secondaryContainer = DarkMint,
    onSecondaryContainer = Bone,
    background = Smoke,
    onBackground = Bone,
    surface = Smoke,
    onSurface = Bone,
    onSurfaceVariant = Ash,
    surfaceContainer = Color(0xFF121B16),
    surfaceContainerHigh = Color(0xFF16211B),
    surfaceContainerHighest = Color(0xFF1A2720),
    inverseSurface = Bone,
    inverseOnSurface = Smoke,
    error = Color(0xFFFF6B78),
    onError = Color(0xFF2B0206),
    errorContainer = Blood,
    onErrorContainer = Color(0xFFFFDADC),
    outline = Color(0xFF6B7A72),
    outlineVariant = Color(0xFF34443B),
)

private val RoninraverShapes = Shapes(
    extraSmall = CutCornerShape(topEnd = 8.dp, bottomStart = 8.dp),
    small = CutCornerShape(topEnd = 6.dp, bottomStart = 6.dp),
    medium = CutCornerShape(topEnd = 12.dp, bottomStart = 12.dp),
    large = CutCornerShape(topEnd = 16.dp, bottomStart = 16.dp),
    extraLarge = CutCornerShape(topEnd = 24.dp, bottomStart = 24.dp),
)

private val Gothic = FontFamily(Font(R.font.pirata_one))
private val Sans =
    FontFamily(Font(R.font.saira_medium, FontWeight.Medium), Font(R.font.saira_semibold, FontWeight.SemiBold))

/** Como en el juego: la gótica para títulos y lo que se elige, y la estrecha para todo lo que hay que leer. */
private val RoninraverTypography = with(Typography()) {
    copy(
        headlineMedium = headlineMedium.copy(fontFamily = Gothic, fontSize = 34.sp),
        headlineSmall = headlineSmall.copy(fontFamily = Gothic, fontSize = 28.sp),
        titleLarge = titleLarge.copy(fontFamily = Gothic, fontSize = 28.sp, lineHeight = 32.sp),
        titleMedium = titleMedium.copy(fontFamily = Gothic, fontSize = 21.sp, letterSpacing = 0.4.sp),
        bodyLarge = bodyLarge.copy(fontFamily = Sans, fontSize = 18.sp, letterSpacing = 0.2.sp),
        bodyMedium = bodyMedium.copy(fontFamily = Sans, fontSize = 16.sp, letterSpacing = 0.2.sp),
        bodySmall = bodySmall.copy(fontFamily = Sans, fontSize = 14.sp, letterSpacing = 0.2.sp),
        labelLarge = labelLarge.copy(fontFamily = Sans, fontWeight = FontWeight.SemiBold, fontSize = 16.sp),
        labelMedium = labelMedium.copy(fontFamily = Sans, fontWeight = FontWeight.SemiBold, fontSize = 14.sp),
        labelSmall = labelSmall.copy(fontFamily = Sans, fontWeight = FontWeight.SemiBold, fontSize = 12.sp),
    )
}

@Composable
fun AppTheme(style: Style, content: @Composable () -> Unit) {
    val roninraver = style == Style.Roninraver

    // El estilo del juego es oscuro aunque el móvil esté en modo claro: los iconos de las barras tienen que ser claros.
    val activity = LocalActivity.current as? ComponentActivity
    LaunchedEffect(activity, roninraver) {
        val dark = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        if (roninraver) activity?.enableEdgeToEdge(dark, dark) else activity?.enableEdgeToEdge()
    }

    CompositionLocalProvider(LocalStyle provides style) {
        MaterialTheme(
            colorScheme = if (roninraver) RoninraverColors else systemColors(),
            shapes = if (roninraver) RoninraverShapes else MaterialTheme.shapes,
            typography = if (roninraver) RoninraverTypography else MaterialTheme.typography,
            content = content,
        )
    }
}

@Composable
private fun systemColors(): ColorScheme {
    val dark = isSystemInDarkTheme()
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return if (dark) darkColorScheme() else lightColorScheme()
    val context = LocalContext.current
    return if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
}
