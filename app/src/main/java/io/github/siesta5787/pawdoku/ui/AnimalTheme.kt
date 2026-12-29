package io.github.siesta5787.pawdoku.ui

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate

/** A visual + wording theme. The puzzle rules are identical across themes. */
enum class AnimalTheme(
    val label: String,
    val piece: String,
    val pieces: String,
    val region: String,
    val regions: String,
    val tagline: String,
    val apartRule: String,
    /** Theme-flavoured win titles; mixed with the general ones in [Cheers]. */
    val winTitles: List<String>,
    val loseTexts: List<String>,
    /** Region colours; at least as many as the largest grid size. */
    val palette: List<Color>,
) {
    DOGS(
        label = "Dogs",
        piece = "dog", pieces = "dogs",
        region = "yard", regions = "yards",
        tagline = "Give every dog a yard of its own.",
        apartRule = "Dogs guard their turf: no two may touch, not even diagonally.",
        winTitles = listOf(
            "Every dog has its yard!",
            "Pawsome!",
            "Fetch-tastic!",
            "Tail-waggingly good!",
            "You're the top dog!",
            "Bark-tacular!",
            "Who's a good puzzler? You are!",
            "Paws-itively brilliant!",
        ),
        loseTexts = listOf(
            "Ruff luck! Try this puzzle again?",
            "Paws for thought… want another go?",
            "Even top dogs slip up. Try again?",
        ),
        palette = listOf(
            Color(0xFFB5D99C), // grass
            Color(0xFF9CC9E8), // sky
            Color(0xFFF3DE8A), // straw
            Color(0xFFEBA88A), // terracotta
            Color(0xFFC9B6E4), // lilac
            Color(0xFF8FD3C1), // teal
            Color(0xFFD2B48C), // bark
            Color(0xFFF4B6C2), // rose
            Color(0xFFB8C4CE), // slate
            Color(0xFFF7C076), // orange
        ),
    ),
    CATS(
        label = "Cats",
        piece = "cat", pieces = "cats",
        region = "rug", regions = "rugs",
        tagline = "Give every cat a rug of its own.",
        apartRule = "Cats won't share: no two may touch, not even diagonally.",
        winTitles = listOf(
            "Every cat has its rug!",
            "Purr-fect!",
            "Claw-some!",
            "Feline fine!",
            "Whisker-licking good!",
            "You've got cat-titude!",
            "The cat's pyjamas!",
            "Fur-midable!",
        ),
        loseTexts = listOf(
            "Cat-astrophe! Try this puzzle again?",
            "Hiss! Out of lives. Another go?",
            "Cats get nine lives, you get three. Try again?",
        ),
        palette = listOf(
            Color(0xFFF9C6C9), // blush
            Color(0xFFD7C6F2), // lavender
            Color(0xFFBDE8D4), // mint
            Color(0xFFF8E3A1), // butter
            Color(0xFFB9D7F3), // powder blue
            Color(0xFFF8CBA6), // peach
            Color(0xFFCBD5B0), // sage
            Color(0xFFE3B7D8), // mauve
            Color(0xFFE6D3B8), // sand
            Color(0xFFA8E0E3), // aqua
        ),
    );

    /** Fill `{piece}`, `{pieces}`, `{region}`, `{regions}` placeholders. */
    fun fill(text: String) = text
        .replace("{pieces}", pieces).replace("{piece}", piece)
        .replace("{regions}", regions).replace("{region}", region)

    fun regionColor(region: Int) = palette[region % palette.size]

    fun drawPiece(scope: DrawScope, center: Offset, s: Float) = when (this) {
        DOGS -> scope.drawDog(center, s)
        CATS -> scope.drawCat(center, s)
    }
}

val LocalAnimalTheme = staticCompositionLocalOf { AnimalTheme.DOGS }

@Composable
fun AnimalPiece(theme: AnimalTheme, modifier: Modifier = Modifier) {
    Canvas(modifier) { theme.drawPiece(this, center, size.minDimension) }
}

private val Ink = Color(0xFF2B2B2B)

/** Floppy-eared pup face, fitting a square of side [s] centred on [c]. */
private fun DrawScope.drawDog(c: Offset, s: Float) {
    val fur = Color(0xFFD9A066)
    val ear = Color(0xFF8B5A3C)
    val muzzle = Color(0xFFF6E3C6)

    for (side in listOf(-1f, 1f)) {
        val earCenter = c + Offset(side * 0.25f * s, -0.04f * s)
        rotate(degrees = side * -18f, pivot = earCenter) {
            drawOval(ear, topLeft = earCenter - Offset(0.09f * s, 0.2f * s), size = Size(0.18f * s, 0.38f * s))
        }
    }
    drawCircle(fur, 0.26f * s, c + Offset(0f, 0.02f * s))
    // Patch over one eye.
    drawOval(ear.copy(alpha = 0.55f), topLeft = c + Offset(0.03f * s, -0.12f * s), size = Size(0.15f * s, 0.14f * s))
    drawOval(muzzle, topLeft = c + Offset(-0.15f * s, 0.04f * s), size = Size(0.3f * s, 0.21f * s))

    for (side in listOf(-1f, 1f)) {
        val eye = c + Offset(side * 0.1f * s, -0.04f * s)
        drawCircle(Ink, 0.034f * s, eye)
        drawCircle(Color.White, 0.012f * s, eye + Offset(-0.01f * s, -0.012f * s))
    }
    drawOval(Ink, topLeft = c + Offset(-0.05f * s, 0.06f * s), size = Size(0.1f * s, 0.07f * s))
    val line = 0.022f * s
    drawLine(Ink, c + Offset(0f, 0.12f * s), c + Offset(0f, 0.16f * s), line, StrokeCap.Round)
    drawArc(Ink, 0f, 180f, false, topLeft = c + Offset(-0.07f * s, 0.12f * s), size = Size(0.07f * s, 0.07f * s), style = Stroke(line, cap = StrokeCap.Round))
    drawArc(Ink, 0f, 180f, false, topLeft = c + Offset(0f, 0.12f * s), size = Size(0.07f * s, 0.07f * s), style = Stroke(line, cap = StrokeCap.Round))
    drawOval(Color(0xFFEF7C8E), topLeft = c + Offset(-0.03f * s, 0.18f * s), size = Size(0.06f * s, 0.06f * s))
}

/** Grey tabby face with pointed ears, fitting a square of side [s] centred on [c]. */
private fun DrawScope.drawCat(c: Offset, s: Float) {
    val fur = Color(0xFF9AA5B1)
    val stripe = Color(0xFF6E7B88)
    val pink = Color(0xFFF2A7B5)

    for (side in listOf(-1f, 1f)) {
        val outer = Path().apply {
            moveTo(c.x + side * 0.26f * s, c.y - 0.02f * s)
            lineTo(c.x + side * 0.24f * s, c.y - 0.33f * s)
            lineTo(c.x + side * 0.04f * s, c.y - 0.2f * s)
            close()
        }
        drawPath(outer, fur)
        val inner = Path().apply {
            moveTo(c.x + side * 0.22f * s, c.y - 0.08f * s)
            lineTo(c.x + side * 0.215f * s, c.y - 0.27f * s)
            lineTo(c.x + side * 0.1f * s, c.y - 0.19f * s)
            close()
        }
        drawPath(inner, pink)
    }
    drawOval(fur, topLeft = c + Offset(-0.29f * s, -0.22f * s), size = Size(0.58f * s, 0.5f * s))

    val line = 0.025f * s
    for (dx in listOf(-0.06f, 0f, 0.06f)) {
        drawLine(stripe, c + Offset(dx * s, -0.2f * s), c + Offset(dx * s, -0.13f * s), line, StrokeCap.Round)
    }
    for (side in listOf(-1f, 1f)) {
        val eye = c + Offset(side * 0.11f * s, -0.01f * s)
        drawOval(Color(0xFF8FD18A), topLeft = eye - Offset(0.05f * s, 0.055f * s), size = Size(0.1f * s, 0.11f * s))
        drawOval(Ink, topLeft = eye - Offset(0.015f * s, 0.045f * s), size = Size(0.03f * s, 0.09f * s))
    }
    val nose = Path().apply {
        moveTo(c.x - 0.035f * s, c.y + 0.08f * s)
        lineTo(c.x + 0.035f * s, c.y + 0.08f * s)
        lineTo(c.x, c.y + 0.12f * s)
        close()
    }
    drawPath(nose, pink)
    drawArc(Ink, 0f, 180f, false, topLeft = c + Offset(-0.06f * s, 0.1f * s), size = Size(0.06f * s, 0.06f * s), style = Stroke(line * 0.9f, cap = StrokeCap.Round))
    drawArc(Ink, 0f, 180f, false, topLeft = c + Offset(0f, 0.1f * s), size = Size(0.06f * s, 0.06f * s), style = Stroke(line * 0.9f, cap = StrokeCap.Round))
    for (side in listOf(-1f, 1f)) {
        for (dy in listOf(-0.03f, 0.02f)) {
            drawLine(
                Ink.copy(alpha = 0.6f),
                c + Offset(side * 0.12f * s, (0.1f + dy * 0.5f) * s),
                c + Offset(side * 0.34f * s, (0.08f + dy * 1.5f) * s),
                line * 0.6f, StrokeCap.Round,
            )
        }
    }
}
