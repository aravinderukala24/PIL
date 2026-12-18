package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val FolioLightColorScheme = lightColorScheme(
    primary = TerracottaWax,
    onPrimary = CreamPaper,
    primaryContainer = SoftTerracotta,
    onPrimaryContainer = DeepEspresso,
    secondary = BotanicalSage,
    onSecondary = CreamPaper,
    secondaryContainer = SoftSage,
    onSecondaryContainer = DeepEspresso,
    tertiary = AntiqueGold,
    onTertiary = DeepEspresso,
    tertiaryContainer = SoftGold,
    onTertiaryContainer = DeepEspresso,
    background = WarmLinen,
    onBackground = DeepEspresso,
    surface = CreamPaper,
    onSurface = DeepEspresso,
    surfaceVariant = SoftParchment,
    onSurfaceVariant = MutedUmber,
    outline = OutlineWarm,
    outlineVariant = PaperRuledLine
)

private val ColorMixMahogany = androidx.compose.ui.graphics.Color(0xFF4E2A22)

private val FolioDarkColorScheme = darkColorScheme(
    primary = DarkTerracotta,
    onPrimary = StudyDarkBg,
    primaryContainer = ColorMixMahogany,
    onPrimaryContainer = StudyInk,
    secondary = DarkSage,
    onSecondary = StudyDarkBg,
    secondaryContainer = SageSpine,
    onSecondaryContainer = StudyInk,
    tertiary = DarkGold,
    onTertiary = StudyDarkBg,
    tertiaryContainer = MahoganySpine,
    onTertiaryContainer = StudyInk,
    background = StudyDarkBg,
    onBackground = StudyInk,
    surface = StudySurface,
    onSurface = StudyInk,
    surfaceVariant = StudySurfaceVariant,
    onSurfaceVariant = StudyMutedInk,
    outline = DarkOutline,
    outlineVariant = DarkOutline
)

val FolioShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun FolioTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) FolioDarkColorScheme else FolioLightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = FolioTypography,
        shapes = FolioShapes,
        content = content
    )
}
