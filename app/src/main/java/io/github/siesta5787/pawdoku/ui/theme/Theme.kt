package io.github.siesta5787.pawdoku.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val Sand = Color(0xFFFFF8EE)
val Ink = Color(0xFF2F3A40)
val Sea = Color(0xFF1F7A8C)
val Coral = Color(0xFFE0533D)
val Mistake = Color(0xFFE53935)

private val Scheme = lightColorScheme(
    primary = Sea,
    onPrimary = Color.White,
    secondary = Coral,
    background = Sand,
    surface = Sand,
    onBackground = Ink,
    onSurface = Ink,
)

@Composable
fun PawdokuTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = Scheme, content = content)
}
