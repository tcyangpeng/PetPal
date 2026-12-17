package com.tcyangpeng.petpal.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.tcyangpeng.petpal.game.Species

data class SpeciesPalette(
    val primary: Color,
    val secondary: Color,
    val accent: Color,
    val bgTop: Color,
    val bgBottom: Color,
    val cardTop: Color,
    val cardBottom: Color,
    val darkTop: Color,
    val darkBottom: Color,
    val onPrimary: Color = Color.White,
)

fun speciesPalette(species: Species): SpeciesPalette = when (species) {
    Species.DRAGON -> SpeciesPalette(
        primary = Color(0xFF2BAE9B),
        secondary = Color(0xFF7FD8C8),
        accent = Color(0xFFF2B441),
        bgTop = Color(0xFFE4F6F2),
        bgBottom = Color(0xFFFFF6E6),
        cardTop = Color(0xFFD6F2EB),
        cardBottom = Color(0xFFF0FBF8),
        darkTop = Color(0xFF06201C),
        darkBottom = Color(0xFF145247),
    )
    Species.PHOENIX -> SpeciesPalette(
        primary = Color(0xFFE8603C),
        secondary = Color(0xFFFFB36B),
        accent = Color(0xFFF6A623),
        bgTop = Color(0xFFFFF1E6),
        bgBottom = Color(0xFFFFE4D8),
        cardTop = Color(0xFFFFE7D3),
        cardBottom = Color(0xFFFFF8F1),
        darkTop = Color(0xFF2B0D06),
        darkBottom = Color(0xFF7A2C0E),
    )
}

private val PetPalColors = lightColorScheme(
    primary = Color(0xFF2BAE9B),
    onPrimary = Color.White,
    secondary = Color(0xFFF2B441),
    onSecondary = Color(0xFF3A2A00),
    background = Color(0xFFFFF8F0),
    onBackground = Color(0xFF2D2A32),
    surface = Color.White,
    onSurface = Color(0xFF2D2A32),
    surfaceVariant = Color(0xFFF4EFF6),
    onSurfaceVariant = Color(0xFF6B6475),
    outline = Color(0xFFD9D2E0),
)

@Composable
fun PetPalTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = PetPalColors,
        content = content,
    )
}
