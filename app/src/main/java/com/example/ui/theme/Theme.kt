package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val CardVaultShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun CardVaultTheme(
    brandAccentColor: Color = ElectricIndigo,
    content: @Composable () -> Unit
) {
    val colorScheme = darkColorScheme(
        primary = brandAccentColor,
        onPrimary = Color.White,
        primaryContainer = ElectricIndigoContainer,
        onPrimaryContainer = ElectricIndigoLight,
        secondary = EmeraldLiquidity,
        onSecondary = Color.White,
        secondaryContainer = EmeraldContainer,
        onSecondaryContainer = Color(0xFFA7F3D0),
        tertiary = PsaGold,
        onTertiary = Color(0xFF1E1B18),
        tertiaryContainer = PsaGoldContainer,
        onTertiaryContainer = PsaGoldLight,
        background = VaultObsidian,
        onBackground = TextPrimary,
        surface = VaultSlate,
        onSurface = TextPrimary,
        surfaceVariant = VaultSurfaceHigh,
        onSurfaceVariant = TextSecondary,
        surfaceContainerLowest = VaultObsidian,
        surfaceContainerLow = VaultSlate,
        surfaceContainer = VaultSurfaceHigh,
        surfaceContainerHigh = VaultSurfaceElevated,
        outline = VaultBorder,
        outlineVariant = Color(0xFF1E293B),
        error = RoseAlert,
        onError = Color.White,
        errorContainer = RoseContainer,
        onErrorContainer = Color(0xFFFDA4AF)
    )

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        shapes = CardVaultShapes,
        content = content
    )
}
