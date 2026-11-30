package com.ritmo.app

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/*
 * Ilustraciones festivas dibujadas a mano con código, en estilo plano con contorno.
 * Cada función dibuja centrada en [c] y con tamaño aproximado [s] (medio ancho).
 */

val Ink = Color(0xFF3B2626)
private val Gold = Color(0xFFF2B33D)
private val GoldDark = Color(0xFFC98A1B)
private val XRed = Color(0xFFD93A32)
private val XGreen = Color(0xFF2E8B4E)
private val XGreenDark = Color(0xFF1F6B3A)

private fun DrawScope.filled(p: Path, fill: Color, s: Float, outline: Boolean = true) {
    drawPath(p, fill)
    if (outline) drawPath(p, Ink, style = Stroke(s * 0.07f, join = StrokeJoin.Round))
}

private fun DrawScope.disc(c: Offset, r: Float, fill: Color, s: Float, outline: Boolean = true) {
    drawCircle(fill, r, c)
    if (outline) drawCircle(Ink, r, c, style = Stroke(s * 0.07f))
}

fun starPath(c: Offset, r: Float, inner: Float = 0.45f): Path = Path().apply {
    for (i in 0 until 10) {
        val a = -PI / 2 + i * PI / 5
        val rr = if (i % 2 == 0) r else r * inner
        val x = c.x + (cos(a) * rr).toFloat()
        val y = c.y + (sin(a) * rr).toFloat()
        if (i == 0) moveTo(x, y) else lineTo(x, y)
    }
    close()
}

fun DrawScope.drawStar(c: Offset, s: Float, color: Color = Gold, outline: Boolean = true) =
    filled(starPath(c, s), color, s, outline)

fun heartPath(c: Offset, s: Float): Path = Path().apply {
    moveTo(c.x, c.y + s * 0.8f)
    cubicTo(c.x - s * 1.25f, c.y + 0.05f * s, c.x - s * 0.75f, c.y - s * 1.0f, c.x, c.y - s * 0.38f)
    cubicTo(c.x + s * 0.75f, c.y - s * 1.0f, c.x + s * 1.25f, c.y + 0.05f * s, c.x, c.y + s * 0.8f)
    close()
}

fun DrawScope.drawHeart(c: Offset, s: Float, color: Color = Color(0xFFE11D48), outline: Boolean = true) {
    filled(heartPath(c, s), color, s, outline)
    drawCircle(Color.White.copy(alpha = 0.45f), s * 0.16f, Offset(c.x - s * 0.42f, c.y - s * 0.35f))
}

fun DrawScope.drawSnowflake(c: Offset, s: Float, color: Color = Color.White) {
    for (i in 0 until 6) {
        val a = i * PI / 3
        val e = Offset(c.x + (cos(a) * s).toFloat(), c.y + (sin(a) * s).toFloat())
        drawLine(color, c, e, s * 0.14f, StrokeCap.Round)
        val m = Offset(c.x + (cos(a) * s * 0.55f).toFloat(), c.y + (sin(a) * s * 0.55f).toFloat())
        for (d in listOf(-0.6, 0.6)) {
            val b = Offset(m.x + (cos(a + d) * s * 0.3f).toFloat(), m.y + (sin(a + d) * s * 0.3f).toFloat())
            drawLine(color, m, b, s * 0.1f, StrokeCap.Round)
        }
    }
}

fun DrawScope.drawOrnament(c: Offset, s: Float, color: Color = XRed) {
    drawRoundRect(Gold, Offset(c.x - s * 0.28f, c.y - s * 1.22f), Size(s * 0.56f, s * 0.32f), CornerRadius(s * 0.08f))
    drawRoundRect(Ink, Offset(c.x - s * 0.28f, c.y - s * 1.22f), Size(s * 0.56f, s * 0.32f), CornerRadius(s * 0.08f), style = Stroke(s * 0.07f))
    disc(c, s, color, s)
    drawArc(Gold, 200f, 140f, false, Offset(c.x - s * 0.7f, c.y - s * 0.35f), Size(s * 1.4f, s * 0.7f), style = Stroke(s * 0.12f, cap = StrokeCap.Round))
    drawArc(Gold, 20f, 140f, false, Offset(c.x - s * 0.7f, c.y - s * 0.05f), Size(s * 1.4f, s * 0.7f), style = Stroke(s * 0.12f, cap = StrokeCap.Round))
    drawCircle(Color.White.copy(alpha = 0.55f), s * 0.2f, Offset(c.x - s * 0.42f, c.y - s * 0.42f))
}

fun DrawScope.drawGift(c: Offset, s: Float, box: Color = XRed, ribbon: Color = Color(0xFFFFD43B)) {
    val tl = Offset(c.x - s, c.y - s * 0.55f)
    val size = Size(s * 2f, s * 1.5f)
    drawRect(box, tl, size)
    drawRect(Color.Black.copy(alpha = 0.08f), Offset(c.x, tl.y), Size(s, size.height))
    drawRect(ribbon, Offset(c.x - s * 0.17f, tl.y), Size(s * 0.34f, size.height))
    drawRect(Ink, tl, size, style = Stroke(s * 0.07f))
    drawRect(box, Offset(c.x - s * 1.1f, c.y - s * 0.8f), Size(s * 2.2f, s * 0.38f))
    drawRect(ribbon, Offset(c.x - s * 0.17f, c.y - s * 0.8f), Size(s * 0.34f, s * 0.38f))
    drawRect(Ink, Offset(c.x - s * 1.1f, c.y - s * 0.8f), Size(s * 2.2f, s * 0.38f), style = Stroke(s * 0.07f))
    for (side in listOf(-1f, 1f)) {
        val bow = Path().apply {
            moveTo(c.x, c.y - s * 0.8f)
            cubicTo(c.x + side * s * 0.9f, c.y - s * 1.6f, c.x + side * s * 0.9f, c.y - s * 0.55f, c.x, c.y - s * 0.8f)
        }
        filled(bow, ribbon, s)
    }
}

fun DrawScope.drawTree(c: Offset, s: Float) {
    drawRect(Color(0xFF8B5A2B), Offset(c.x - s * 0.14f, c.y + s * 0.75f), Size(s * 0.28f, s * 0.35f))
    val layers = listOf(Triple(-0.15f, 0.95f, 0.55f), Triple(-0.55f, 0.78f, 0.62f), Triple(-0.95f, 0.58f, 0.62f))
    for ((top, half, h) in layers.reversed()) {
        val p = Path().apply {
            moveTo(c.x, c.y + s * (top - 0.1f))
            lineTo(c.x + s * half, c.y + s * (top + h + 0.25f))
            lineTo(c.x - s * half, c.y + s * (top + h + 0.25f))
            close()
        }
        filled(p, XGreen, s)
    }
    for ((i, o) in listOf(Offset(-0.3f, 0.55f), Offset(0.35f, 0.25f), Offset(-0.2f, -0.05f), Offset(0.25f, 0.8f)).withIndex()) {
        drawCircle(if (i % 2 == 0) XRed else Gold, s * 0.09f, Offset(c.x + o.x * s, c.y + o.y * s))
    }
    drawStar(Offset(c.x, c.y - s * 1.12f), s * 0.24f, XRed)
}

fun DrawScope.drawBell(c: Offset, s: Float) {
    val p = Path().apply {
        moveTo(c.x - s * 0.15f, c.y - s * 0.75f)
        cubicTo(c.x - s * 0.7f, c.y - s * 0.75f, c.x - s * 0.55f, c.y + s * 0.3f, c.x - s * 0.95f, c.y + s * 0.55f)
        lineTo(c.x + s * 0.95f, c.y + s * 0.55f)
        cubicTo(c.x + s * 0.55f, c.y + s * 0.3f, c.x + s * 0.7f, c.y - s * 0.75f, c.x + s * 0.15f, c.y - s * 0.75f)
        close()
    }
    disc(Offset(c.x, c.y + s * 0.68f), s * 0.16f, GoldDark, s)
    filled(p, Gold, s)
    for (side in listOf(-1f, 1f)) {
        val bow = Path().apply {
            moveTo(c.x, c.y - s * 0.8f)
            cubicTo(c.x + side * s * 0.95f, c.y - s * 1.45f, c.x + side * s * 0.95f, c.y - s * 0.4f, c.x, c.y - s * 0.8f)
        }
        filled(bow, XRed, s)
    }
}

fun DrawScope.drawCandyCane(c: Offset, s: Float) {
    val p = Path().apply {
        moveTo(c.x + s * 0.25f, c.y + s)
        lineTo(c.x + s * 0.25f, c.y - s * 0.4f)
        arcTo(Rect(c.x - s * 0.55f, c.y - s * 1.0f, c.x + s * 0.25f, c.y - s * 0.2f), 0f, -180f, false)
    }
    drawPath(p, Ink, style = Stroke(s * 0.42f, cap = StrokeCap.Round))
    drawPath(p, Color.White, style = Stroke(s * 0.3f, cap = StrokeCap.Round))
    drawPath(p, XRed, style = Stroke(s * 0.3f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(s * 0.22f, s * 0.22f))))
}

fun DrawScope.drawHolly(c: Offset, s: Float) {
    for (side in listOf(-1f, 1f)) {
        rotate(side * 35f, c) {
            val leaf = Path().apply {
                moveTo(c.x, c.y)
                cubicTo(c.x + side * s * 0.3f, c.y - s * 0.55f, c.x + side * s * 1.1f, c.y - s * 0.4f, c.x + side * s * 1.2f, c.y)
                cubicTo(c.x + side * s * 1.1f, c.y + s * 0.4f, c.x + side * s * 0.3f, c.y + s * 0.55f, c.x, c.y)
            }
            filled(leaf, XGreen, s)
        }
    }
    listOf(Offset(-0.18f, -0.15f), Offset(0.2f, -0.12f), Offset(0f, 0.18f)).forEach {
        disc(Offset(c.x + it.x * s, c.y + it.y * s), s * 0.22f, XRed, s)
    }
}

fun DrawScope.drawSnowman(c: Offset, s: Float) {
    disc(Offset(c.x, c.y + s * 0.45f), s * 0.6f, Color.White, s)
    disc(Offset(c.x, c.y - s * 0.35f), s * 0.42f, Color.White, s)
    drawRect(XRed, Offset(c.x - s * 0.42f, c.y - s * 0.08f), Size(s * 0.84f, s * 0.14f))
    drawRect(XRed, Offset(c.x + s * 0.12f, c.y - s * 0.02f), Size(s * 0.16f, s * 0.42f))
    val hat = Path().apply {
        moveTo(c.x - s * 0.38f, c.y - s * 0.62f); lineTo(c.x + s * 0.38f, c.y - s * 0.62f)
        lineTo(c.x + s * 0.1f, c.y - s * 1.15f); close()
    }
    filled(hat, XRed, s)
    drawRect(Color.White, Offset(c.x - s * 0.42f, c.y - s * 0.7f), Size(s * 0.84f, s * 0.13f))
    disc(Offset(c.x + s * 0.12f, c.y - s * 1.15f), s * 0.1f, Color.White, s)
    drawCircle(Ink, s * 0.05f, Offset(c.x - s * 0.14f, c.y - s * 0.4f))
    drawCircle(Ink, s * 0.05f, Offset(c.x + s * 0.14f, c.y - s * 0.4f))
    val nose = Path().apply { moveTo(c.x, c.y - s * 0.3f); lineTo(c.x + s * 0.32f, c.y - s * 0.24f); lineTo(c.x, c.y - s * 0.2f); close() }
    drawPath(nose, Color(0xFFF97316))
    for (i in 0..2) drawCircle(Ink, s * 0.05f, Offset(c.x, c.y + s * (0.25f + i * 0.2f)))
}

fun DrawScope.drawPumpkin(c: Offset, s: Float, face: Boolean = true, glow: Boolean = false) {
    drawRoundRect(Color(0xFF3F6212), Offset(c.x - s * 0.08f, c.y - s * 0.95f), Size(s * 0.16f, s * 0.35f), CornerRadius(s * 0.05f))
    for (dx in listOf(-0.42f, 0.42f, 0f)) {
        val w = if (dx == 0f) 0.62f else 0.58f
        drawOval(if (dx == 0f) Color(0xFFF97316) else Color(0xFFEA580C), Offset(c.x + s * (dx - w), c.y - s * 0.68f), Size(s * w * 2f, s * 1.36f))
        drawOval(Ink, Offset(c.x + s * (dx - w), c.y - s * 0.68f), Size(s * w * 2f, s * 1.36f), style = Stroke(s * 0.06f))
    }
    if (face) {
        val f = if (glow) Color(0xFFFFE08A) else Ink
        for (side in listOf(-1f, 1f)) {
            val eye = Path().apply {
                moveTo(c.x + side * s * 0.38f, c.y - s * 0.05f); lineTo(c.x + side * s * 0.12f, c.y - s * 0.05f)
                lineTo(c.x + side * s * 0.25f, c.y - s * 0.3f); close()
            }
            drawPath(eye, f)
        }
        val mouth = Path().apply {
            moveTo(c.x - s * 0.5f, c.y + s * 0.18f)
            lineTo(c.x - s * 0.3f, c.y + s * 0.3f); lineTo(c.x - s * 0.15f, c.y + s * 0.2f)
            lineTo(c.x, c.y + s * 0.32f); lineTo(c.x + s * 0.15f, c.y + s * 0.2f)
            lineTo(c.x + s * 0.3f, c.y + s * 0.3f); lineTo(c.x + s * 0.5f, c.y + s * 0.18f)
            lineTo(c.x + s * 0.3f, c.y + s * 0.45f); lineTo(c.x - s * 0.3f, c.y + s * 0.45f); close()
        }
        drawPath(mouth, f)
    }
}

fun DrawScope.drawBat(c: Offset, s: Float, flap: Float = 0f, color: Color = Color(0xFF17121F)) {
    val lift = s * 0.35f * flap
    for (side in listOf(-1f, 1f)) {
        val w = Path().apply {
            moveTo(c.x, c.y - s * 0.1f)
            quadraticBezierTo(c.x + side * s * 0.6f, c.y - s * 0.6f - lift, c.x + side * s * 1.2f, c.y - s * 0.3f - lift)
            quadraticBezierTo(c.x + side * s * 1.0f, c.y + s * 0.05f, c.x + side * s * 0.85f, c.y + s * 0.1f)
            quadraticBezierTo(c.x + side * s * 0.7f, c.y - s * 0.05f, c.x + side * s * 0.55f, c.y + s * 0.15f)
            quadraticBezierTo(c.x + side * s * 0.4f, c.y, c.x + side * s * 0.25f, c.y + s * 0.2f)
            close()
        }
        drawPath(w, color)
    }
    drawOval(color, Offset(c.x - s * 0.22f, c.y - s * 0.35f), Size(s * 0.44f, s * 0.7f))
    drawCircle(Color(0xFFFDBA74), s * 0.06f, Offset(c.x - s * 0.08f, c.y - s * 0.15f))
    drawCircle(Color(0xFFFDBA74), s * 0.06f, Offset(c.x + s * 0.08f, c.y - s * 0.15f))
}

fun DrawScope.drawGhost(c: Offset, s: Float) {
    val p = Path().apply {
        moveTo(c.x - s * 0.7f, c.y + s * 0.8f)
        lineTo(c.x - s * 0.7f, c.y - s * 0.1f)
        cubicTo(c.x - s * 0.7f, c.y - s * 1.1f, c.x + s * 0.7f, c.y - s * 1.1f, c.x + s * 0.7f, c.y - s * 0.1f)
        lineTo(c.x + s * 0.7f, c.y + s * 0.8f)
        quadraticBezierTo(c.x + s * 0.47f, c.y + s * 0.55f, c.x + s * 0.23f, c.y + s * 0.8f)
        quadraticBezierTo(c.x, c.y + s * 0.55f, c.x - s * 0.23f, c.y + s * 0.8f)
        quadraticBezierTo(c.x - s * 0.47f, c.y + s * 0.55f, c.x - s * 0.7f, c.y + s * 0.8f)
        close()
    }
    filled(p, Color(0xFFF8F7FB), s)
    drawOval(Ink, Offset(c.x - s * 0.33f, c.y - s * 0.35f), Size(s * 0.2f, s * 0.3f))
    drawOval(Ink, Offset(c.x + s * 0.13f, c.y - s * 0.35f), Size(s * 0.2f, s * 0.3f))
    drawOval(Ink, Offset(c.x - s * 0.1f, c.y + s * 0.05f), Size(s * 0.2f, s * 0.22f))
}

fun DrawScope.drawMoon(c: Offset, s: Float) {
    drawCircle(Color(0xFFF7E7B4).copy(alpha = 0.25f), s * 1.35f, c)
    drawCircle(Color(0xFFF7E7B4), s, c)
    listOf(Triple(-0.35f, -0.25f, 0.2f), Triple(0.3f, 0.2f, 0.26f), Triple(-0.1f, 0.45f, 0.14f), Triple(0.4f, -0.4f, 0.12f))
        .forEach { (x, y, r) -> drawCircle(Color(0xFFE6CF8E), s * r, Offset(c.x + s * x, c.y + s * y)) }
}

/** Silueta de castillo apoyada en [base] (línea inferior). */
fun DrawScope.drawCastle(base: Offset, s: Float, color: Color) {
    fun tower(x: Float, w: Float, h: Float, roof: Float) {
        drawRect(color, Offset(base.x + x * s, base.y - h * s), Size(w * s, h * s))
        val r = Path().apply {
            moveTo(base.x + (x - 0.06f) * s, base.y - h * s)
            lineTo(base.x + (x + w / 2) * s, base.y - (h + roof) * s)
            lineTo(base.x + (x + w + 0.06f) * s, base.y - h * s); close()
        }
        drawPath(r, color)
    }
    drawRect(color, Offset(base.x - 0.9f * s, base.y - 0.8f * s), Size(1.8f * s, 0.8f * s))
    tower(-1.15f, 0.4f, 1.2f, 0.45f)
    tower(-0.3f, 0.6f, 1.8f, 0.7f)
    tower(0.75f, 0.4f, 1.35f, 0.5f)
    listOf(Offset(-0.02f, 1.3f), Offset(-0.98f, 0.85f), Offset(0.9f, 0.95f), Offset(0.4f, 0.5f), Offset(-0.5f, 0.45f)).forEach {
        drawRect(Color(0xFFFFD27A), Offset(base.x + it.x * s, base.y - it.y * s), Size(0.09f * s, 0.14f * s))
    }
}

fun DrawScope.drawBalloon(c: Offset, s: Float, color: Color) {
    val string = Path().apply {
        moveTo(c.x, c.y + s * 1.15f)
        cubicTo(c.x - s * 0.3f, c.y + s * 1.6f, c.x + s * 0.3f, c.y + s * 1.9f, c.x - s * 0.1f, c.y + s * 2.4f)
    }
    drawPath(string, Ink.copy(alpha = 0.7f), style = Stroke(s * 0.05f))
    val knot = Path().apply { moveTo(c.x, c.y + s * 1.0f); lineTo(c.x + s * 0.14f, c.y + s * 1.2f); lineTo(c.x - s * 0.14f, c.y + s * 1.2f); close() }
    drawPath(knot, color)
    drawOval(color, Offset(c.x - s * 0.82f, c.y - s * 1.0f), Size(s * 1.64f, s * 2.04f))
    drawOval(Ink, Offset(c.x - s * 0.82f, c.y - s * 1.0f), Size(s * 1.64f, s * 2.04f), style = Stroke(s * 0.06f))
    drawOval(Color.White.copy(alpha = 0.5f), Offset(c.x - s * 0.5f, c.y - s * 0.7f), Size(s * 0.3f, s * 0.5f))
}

fun DrawScope.drawPartyHat(c: Offset, s: Float) {
    val p = Path().apply {
        moveTo(c.x, c.y - s); lineTo(c.x + s * 0.7f, c.y + s * 0.8f); lineTo(c.x - s * 0.7f, c.y + s * 0.8f); close()
    }
    drawPath(p, Color(0xFFFFB38A))
    for (i in 0..2) {
        val y = c.y + s * (-0.3f + i * 0.4f)
        drawLine(Color(0xFFFFD43B), Offset(c.x - s * 0.7f, y + s * 0.3f), Offset(c.x + s * 0.7f, y - s * 0.1f), s * 0.16f)
    }
    drawPath(p, Ink, style = Stroke(s * 0.07f, join = StrokeJoin.Round))
    disc(Offset(c.x, c.y - s * 1.05f), s * 0.2f, Color(0xFFFFE066), s)
}

fun DrawScope.drawCake(c: Offset, s: Float) {
    val base = Color(0xFFF6C48F)
    drawRoundRect(base, Offset(c.x - s, c.y), Size(s * 2f, s * 0.75f), CornerRadius(s * 0.12f))
    drawRoundRect(Ink, Offset(c.x - s, c.y), Size(s * 2f, s * 0.75f), CornerRadius(s * 0.12f), style = Stroke(s * 0.06f))
    drawRoundRect(base, Offset(c.x - s * 0.7f, c.y - s * 0.6f), Size(s * 1.4f, s * 0.65f), CornerRadius(s * 0.12f))
    drawRoundRect(Ink, Offset(c.x - s * 0.7f, c.y - s * 0.6f), Size(s * 1.4f, s * 0.65f), CornerRadius(s * 0.12f), style = Stroke(s * 0.06f))
    val wave = Path().apply {
        moveTo(c.x - s * 0.95f, c.y + s * 0.38f)
        var x = -0.95f
        while (x < 0.95f) {
            quadraticBezierTo(c.x + (x + 0.1f) * s, c.y + s * 0.26f, c.x + (x + 0.2f) * s, c.y + s * 0.38f)
            x += 0.2f
        }
    }
    drawPath(wave, Color(0xFF38BDF8), style = Stroke(s * 0.1f, cap = StrokeCap.Round))
    listOf(-0.4f, 0f, 0.4f).forEachIndexed { i, x ->
        val col = listOf(Color(0xFFF472B6), Color(0xFF34D399), Color(0xFFA78BFA))[i]
        drawRect(col, Offset(c.x + (x - 0.06f) * s, c.y - s * 1.05f), Size(s * 0.12f, s * 0.45f))
        val flame = Path().apply {
            moveTo(c.x + x * s, c.y - s * 1.35f)
            quadraticBezierTo(c.x + (x + 0.12f) * s, c.y - s * 1.12f, c.x + x * s, c.y - s * 1.07f)
            quadraticBezierTo(c.x + (x - 0.12f) * s, c.y - s * 1.12f, c.x + x * s, c.y - s * 1.35f)
        }
        drawPath(flame, Color(0xFFFFB020))
    }
}

/** Banderín triangular colgando de (x, y). */
fun DrawScope.drawFlag(top: Offset, s: Float, color: Color) {
    val p = Path().apply { moveTo(top.x - s * 0.5f, top.y); lineTo(top.x + s * 0.5f, top.y); lineTo(top.x, top.y + s); close() }
    drawPath(p, color)
}

/** Rama de pino a lo largo de una curva (para guirnaldas). */
fun DrawScope.drawPineSwag(from: Offset, to: Offset, sag: Float, thick: Float) {
    val ctrl = Offset((from.x + to.x) / 2f, (from.y + to.y) / 2f + sag)
    fun at(t: Float): Offset {
        val u = 1 - t
        return Offset(u * u * from.x + 2 * u * t * ctrl.x + t * t * to.x, u * u * from.y + 2 * u * t * ctrl.y + t * t * to.y)
    }
    val p = Path().apply { moveTo(from.x, from.y); quadraticBezierTo(ctrl.x, ctrl.y, to.x, to.y) }
    drawPath(p, XGreenDark, style = Stroke(thick, cap = StrokeCap.Round))
    val n = ((to.x - from.x) / (thick * 0.35f)).toInt().coerceAtLeast(6)
    for (i in 0..n) {
        val t = i / n.toFloat()
        val q = at(t)
        val a = (i * 47 % 360) * PI.toFloat() / 180f
        val len = thick * 0.75f
        drawLine(if (i % 3 == 0) Color(0xFF3FA866) else XGreen, q, Offset(q.x + cos(a) * len, q.y + sin(a) * len), thick * 0.16f, StrokeCap.Round)
    }
}

/** La ilustración principal de cada temporada (banner, tarjeta, botón). */
fun DrawScope.drawSeasonHero(season: Season, c: Offset, s: Float, t: Float = 0f) {
    when (season) {
        Season.Navidad -> drawTree(c, s)
        Season.AnioNuevo -> {
            drawStar(c, s, Gold)
            drawCircle(Color.White.copy(alpha = 0.6f), s * 0.12f, Offset(c.x - s * 0.2f, c.y - s * 0.2f))
        }
        Season.Halloween -> drawPumpkin(c, s, glow = false)
        Season.SanValentin -> drawHeart(c, s)
        Season.Cumple -> drawCake(Offset(c.x, c.y + s * 0.2f), s)
    }
}

/** Mini adornos que caen o flotan como partículas. */
fun DrawScope.drawSeasonMini(season: Season, kind: Int, c: Offset, s: Float, t: Float) {
    when (season) {
        Season.Navidad -> when (kind % 4) {
            0 -> drawSnowflake(c, s, Color.White)
            1 -> drawStar(c, s * 0.8f, Gold)
            2 -> drawOrnament(c, s * 0.7f, if (kind % 8 < 4) XRed else XGreen)
            else -> drawGift(c, s * 0.6f)
        }
        Season.AnioNuevo -> drawStar(c, s * 0.8f, if (kind % 2 == 0) Gold else Color(0xFFFFF1C2), outline = false)
        Season.Halloween -> when (kind % 3) {
            0 -> drawBat(c, s * 0.8f, sin(t * 14f))
            1 -> drawGhost(c, s * 0.7f)
            else -> drawPumpkin(c, s * 0.7f)
        }
        Season.SanValentin -> drawHeart(c, s * 0.7f, if (kind % 2 == 0) Color(0xFFE11D48) else Color(0xFFF472B6), outline = false)
        Season.Cumple -> drawBalloon(c, s * 0.55f, listOf(Color(0xFFF87171), Color(0xFF60A5FA), Color(0xFFFACC15), Color(0xFF34D399), Color(0xFFA78BFA))[kind % 5])
    }
}
