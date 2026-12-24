package com.amine.anvil.ui.theme

import android.app.Activity
import androidx.compose.ui.text.font.*
import com.amine.anvil.R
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
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat


@OptIn(androidx.compose.ui.text.ExperimentalTextApi::class)
val Sans = FontFamily(Font(R.font.dm),Font(R.font.dm,weight=FontWeight.Bold,
    variationSettings=FontVariation.Settings(FontVariation.weight(720))))
val Coral = Color(0xFFCAB2FF)
val Fire = Color(0xFFCAB2FF)
val Ink = Color(0xFF121117)
val Paper = Color(0xFFF9F7FD)
val Muted = Color(0xFFAAA7B8)
val Panel = Color(0xFF211F2A)

private val Night = darkColorScheme(
    primary = Fire, onPrimary = Ink, primaryContainer = Fire, onPrimaryContainer = Ink,
    secondary = Paper, onSecondary = Ink, secondaryContainer = Color(0xFF303238),
    onSecondaryContainer = Paper, tertiary = Color(0xFFBCED95),
    tertiaryContainer = Color(0xFF243722), onTertiaryContainer = Color(0xFFBCED95),
    background = Ink, onBackground = Paper, surface = Ink, onSurface = Paper,
    surfaceContainerLowest = Ink, surfaceContainerLow = Panel,
    surfaceContainer = Panel, surfaceContainerHigh = Color(0xFF2B2836),
    surfaceContainerHighest = Color(0xFF303238), onSurfaceVariant = Muted,
    surfaceVariant = Color(0xFF292B30), outlineVariant = Color(0xFF34363A),
    outline = Muted, surfaceTint = Color.Transparent
)

private val AnvilShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(23.dp),
    extraLarge = RoundedCornerShape(26.dp),
)

private val AnvilTypography = Typography().run {
    copy(

        displayLarge = displayLarge.copy(fontFamily = Sans,fontWeight = FontWeight.Bold, fontSize = 58.sp, lineHeight = 60.sp),
        displayMedium = displayMedium.copy(fontFamily = Sans,fontWeight = FontWeight.Bold,fontSize = 44.sp),
        headlineMedium = headlineMedium.copy(fontFamily = Sans,fontWeight = FontWeight.Bold,fontSize = 32.sp,lineHeight = 43.sp),
        headlineSmall = headlineSmall.copy(fontFamily = Sans,fontWeight = FontWeight.Bold,fontSize = 32.sp,lineHeight = 36.sp),
        titleLarge = titleLarge.copy(fontFamily = Sans,fontWeight = FontWeight.Bold,fontSize = 22.sp,lineHeight = 32.sp),
        titleMedium = titleMedium.copy(fontFamily = Sans,fontWeight = FontWeight.SemiBold),
        bodyLarge = bodyLarge.copy(fontFamily = Sans),
        bodyMedium = bodyMedium.copy(fontFamily = Sans),
        labelLarge = labelLarge.copy(fontFamily = Sans,fontWeight = FontWeight.Bold),
    )
}


@Composable
fun AnvilTheme(content: @Composable () -> Unit) {
    val view = LocalView.current
    if (!view.isInEditMode) SideEffect {
        val window = (view.context as Activity).window
        WindowCompat.getInsetsController(window, view).apply {
            isAppearanceLightStatusBars = false
            isAppearanceLightNavigationBars = false
        }
    }
    MaterialTheme(colorScheme = Night, typography = AnvilTypography, shapes = AnvilShapes, content = content)
}
