package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val DailyQuestColorScheme = darkColorScheme(
    primary = PlayerOnePink,
    onPrimary = TwilightDeep,
    primaryContainer = TwilightPanelBgSolid,
    onPrimaryContainer = StarlightWhite,
    secondary = PlayerTwoBlue,
    onSecondary = TwilightDeep,
    secondaryContainer = PlayerTwoBarTrack,
    onSecondaryContainer = StarlightWhite,
    tertiary = QuestGold,
    onTertiary = TwilightDeep,
    background = TwilightDeep,
    onBackground = StarlightWhite,
    surface = TwilightPanelBgSolid,
    onSurface = StarlightWhite,
    surfaceVariant = TwilightPanelDark,
    onSurfaceVariant = LavenderMuted,
    outline = LavenderBorder,
    outlineVariant = LavenderBorderSoft,
    error = ErrorCoral,
    onError = TwilightDeep,
)

private val DailyQuestShapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp),
)

@Composable
fun DailyQuestTheme(
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = DailyQuestColorScheme,
        typography = DailyQuestTypography,
        shapes = DailyQuestShapes,
        content = content,
    )
}
