package com.tidepool.puzzle.ui

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke

private val ShellColor = Color(0xFFE8A04B)
private val ShellLine = Color(0xFFB86E1F)
private val BodyColor = Color(0xFFE0533D)
private val EyeInk = Color(0xFF3A2A1E)

/** Placeholder hermit crab, drawn to fit a square of side [s] centred on [center]. */
fun DrawScope.drawHermitCrab(center: Offset, s: Float) {
    val body = center + Offset(-0.12f * s, 0.14f * s)
    val line = 0.045f * s

    for (i in 0..2) {
        val x = body.x - 0.1f * s + i * 0.09f * s
        drawLine(BodyColor, Offset(x, body.y), Offset(x - 0.04f * s, body.y + 0.2f * s), line, StrokeCap.Round)
    }
    drawOval(BodyColor, topLeft = body - Offset(0.19f * s, 0.11f * s), size = Size(0.38f * s, 0.22f * s))
    drawCircle(BodyColor, 0.08f * s, body + Offset(-0.23f * s, 0.05f * s))

    val shell = center + Offset(0.14f * s, -0.04f * s)
    val r = 0.28f * s
    drawCircle(ShellColor, r, shell)
    drawCircle(ShellLine, r, shell, style = Stroke(line))
    drawArc(
        ShellLine, 0f, 270f, false,
        topLeft = shell - Offset(r * 0.62f, r * 0.62f), size = Size(r * 1.24f, r * 1.24f),
        style = Stroke(line, cap = StrokeCap.Round),
    )
    drawArc(
        ShellLine, 90f, 270f, false,
        topLeft = shell - Offset(r * 0.28f, r * 0.28f), size = Size(r * 0.56f, r * 0.56f),
        style = Stroke(line, cap = StrokeCap.Round),
    )

    val eye1 = body + Offset(-0.17f * s, -0.27f * s)
    val eye2 = body + Offset(-0.05f * s, -0.31f * s)
    drawLine(BodyColor, body + Offset(-0.1f * s, -0.06f * s), eye1, line * 0.8f, StrokeCap.Round)
    drawLine(BodyColor, body + Offset(-0.04f * s, -0.07f * s), eye2, line * 0.8f, StrokeCap.Round)
    for (e in listOf(eye1, eye2)) {
        drawCircle(Color.White, 0.055f * s, e)
        drawCircle(EyeInk, 0.028f * s, e)
    }
}

@Composable
fun HermitCrab(modifier: Modifier = Modifier) {
    Canvas(modifier) { drawHermitCrab(center, size.minDimension) }
}
