package com.tidepool.puzzle.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val Sand = Color(0xFFFFF8EE)
val Ink = Color(0xFF2F3A40)
val Sea = Color(0xFF1F7A8C)
val Coral = Color(0xFFE0533D)
val Mistake = Color(0xFFE53935)

/** Pool colours, one per region. Chosen to stay distinguishable next to each other. */
val RegionColors = listOf(
    Color(0xFFF7C59F), // peach
    Color(0xFFA8DADC), // aqua
    Color(0xFFF4E285), // lemon
    Color(0xFFB5E48C), // seaweed
    Color(0xFFCDB4DB), // lavender
    Color(0xFFFFAFCC), // pink
    Color(0xFF90BEDE), // sky
    Color(0xFFD4A373), // driftwood
    Color(0xFFCCD5AE), // sage
    Color(0xFFF28482), // salmon
)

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
fun TidepoolTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = Scheme, content = content)
}
