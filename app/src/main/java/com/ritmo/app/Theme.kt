package com.ritmo.app

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.animateColorAsState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp

// ---------- Colores ----------

data class RColors(
    val dark: Boolean,
    val bg: Color, val card: Color, val text: Color, val muted: Color,
    val accent: Color, val accentSoft: Color, val accentInk: Color,
    val hero: Color, val heroText: Color, val heroMuted: Color, val heroChip: Color, val heroTrack: Color,
    val highlight: Color, val toggleOff: Color, val divider: Color, val navIcon: Color, val blob: Color,
)

val LightColors = RColors(
    dark = false,
    bg = Color(0xFFF5F3EE), card = Color.White, text = Color(0xFF1C1B22), muted = Color(0xFF6B6975),
    accent = Color(0xFF4B4BC8), accentSoft = Color(0xFFF0EFFF), accentInk = Color(0xFF4B4BC8),
    hero = Color(0xFF1C1B22), heroText = Color.White, heroMuted = Color(0xFFB9B7C4),
    heroChip = Color(0xFF2B2A33), heroTrack = Color(0xFF34323D),
    highlight = Color(0xFFA9A6FF), toggleOff = Color(0xFFDCDAE3), divider = Color(0xFFF1EFEA),
    navIcon = Color(0xFF8E8C98), blob = Color(0xFFE9E7FF),
)

val DarkColors = RColors(
    dark = true,
    bg = Color(0xFF121118), card = Color(0xFF1C1B24), text = Color(0xFFF2F1F7), muted = Color(0xFF9C9AA8),
    accent = Color(0xFF4B4BC8), accentSoft = Color(0xFF262552), accentInk = Color(0xFFA9A6FF),
    hero = Color(0xFF2A2840), heroText = Color.White, heroMuted = Color(0xFFB9B7C4),
    heroChip = Color(0xFF34324F), heroTrack = Color(0xFF3A3856),
    highlight = Color(0xFFA9A6FF), toggleOff = Color(0xFF3A3844), divider = Color(0xFF26252F),
    navIcon = Color(0xFF7D7B89), blob = Color(0xFF221F45),
)

/** Colores de acento que el usuario puede elegir en Ajustes. */
class AccentPal(val name: String, val accent: Color, val hi: Color, val softL: Color, val softD: Color)

val Accents = listOf(
    AccentPal("Índigo", Color(0xFF4B4BC8), Color(0xFFA9A6FF), Color(0xFFF0EFFF), Color(0xFF262552)),
    AccentPal("Bosque", Color(0xFF23744F), Color(0xFF8FD8B4), Color(0xFFE3F4EC), Color(0xFF15352A)),
    AccentPal("Océano", Color(0xFF1F68A8), Color(0xFF9CCBF5), Color(0xFFE3EFFA), Color(0xFF152B40)),
    AccentPal("Coral", Color(0xFFC0412A), Color(0xFFFFB09C), Color(0xFFFFEAE4), Color(0xFF3A211B)),
    AccentPal("Uva", Color(0xFF7A3BBE), Color(0xFFCFA8F5), Color(0xFFF3EAFC), Color(0xFF2E2044)),
    AccentPal("Rosa", Color(0xFFB8336A), Color(0xFFF5A8C8), Color(0xFFFCE8F0), Color(0xFF3A1C2A)),
    AccentPal("Grafito", Color(0xFF3A3946), Color(0xFFC9C7D4), Color(0xFFECEBF0), Color(0xFF2A2933)),
)

fun colorsFor(dark: Boolean, accent: Int, season: Season? = null): RColors {
    if (season != null) return season.colors
    val p = Accents[accent.coerceIn(0, Accents.lastIndex)]
    val base = if (dark) DarkColors else LightColors
    return base.copy(
        accent = p.accent,
        accentSoft = if (dark) p.softD else p.softL,
        accentInk = if (dark) p.hi else p.accent,
        highlight = p.hi,
        blob = if (dark) p.softD else p.softL,
    )
}

val LocalR = staticCompositionLocalOf { LightColors }

val Manrope = FontFamily(
    Font(R.font.manrope_regular, FontWeight.Normal),
    Font(R.font.manrope_semibold, FontWeight.SemiBold),
    Font(R.font.manrope_bold, FontWeight.Bold),
    Font(R.font.manrope_extrabold, FontWeight.ExtraBold),
)

@Composable
fun RitmoTheme(dark: Boolean, accent: Int = 0, season: Season? = null, content: @Composable () -> Unit) {
    val c = colorsFor(dark, accent, season)
    val scheme = if (c.dark) {
        darkColorScheme(primary = c.highlight, onPrimary = Color(0xFF17162A), primaryContainer = c.accentSoft,
            onPrimaryContainer = c.text, secondaryContainer = c.accentSoft, onSurface = c.text, onSurfaceVariant = c.muted,
            surfaceContainerHigh = c.card, surface = c.card, background = c.bg)
    } else {
        lightColorScheme(primary = c.accent, onPrimary = Color.White, primaryContainer = c.accentSoft,
            onPrimaryContainer = c.text, secondaryContainer = c.accentSoft, onSurface = c.text, onSurfaceVariant = c.muted,
            surfaceContainerHigh = c.card, surface = c.card, background = c.bg)
    }
    CompositionLocalProvider(LocalR provides c) {
        MaterialTheme(colorScheme = scheme, content = content)
    }
}

// ---------- Categorías ----------

class Category(
    val name: String, val icon: ImageVector,
    val tintL: Color, val inkL: Color, val tintD: Color, val inkD: Color,
)

// ---------- Iconos de trazo (los mismos del diseño) ----------

private fun circle(cx: Float, cy: Float, r: Float) =
    "M${cx - r},${cy}a$r,$r 0 1,0 ${2 * r},0a$r,$r 0 1,0 ${-2 * r},0"

private fun strokeIcon(vararg paths: String): ImageVector =
    ImageVector.Builder(defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 24f, viewportHeight = 24f)
        .apply {
            paths.forEach {
                addPath(
                    pathData = addPathNodes(it), stroke = SolidColor(Color.Black), strokeLineWidth = 2f,
                    strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round,
                )
            }
        }.build()

private fun fillIcon(path: String): ImageVector =
    ImageVector.Builder(defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 24f, viewportHeight = 24f)
        .apply { addPath(pathData = addPathNodes(path), fill = SolidColor(Color.Black)) }.build()

object Ic {
    val sun = strokeIcon(circle(12f, 12f, 4f), "M12 2v2M12 20v2M4.9 4.9l1.4 1.4M17.7 17.7l1.4 1.4M2 12h2M20 12h2M4.9 19.1l1.4-1.4M17.7 6.3l1.4-1.4")
    val move = strokeIcon("M6 7v10M18 7v10M3 10v4M21 10v4M6 12h12")
    val food = strokeIcon("M4 9h13v5a5 5 0 0 1-5 5H9a5 5 0 0 1-5-5z", "M17 11h1.5a2.5 2.5 0 0 1 0 5H17M8 3v3M12 3v3")
    val book = strokeIcon("M2 5h6a4 4 0 0 1 4 4v11a3 3 0 0 0-3-3H2zM22 5h-6a4 4 0 0 0-4 4v11a3 3 0 0 1 3-3h7z")
    val pencil = strokeIcon("M12 20h9M16.5 3.5a2.1 2.1 0 0 1 3 3L7 19l-4 1 1-4z")
    val drop = strokeIcon("M12 3s6 6.5 6 11a6 6 0 0 1-12 0c0-4.5 6-11 6-11z")
    val moon = strokeIcon("M20 14.5A8 8 0 1 1 9.5 4a6.5 6.5 0 0 0 10.5 10.5z")
    val home = strokeIcon("M3 10l9-7 9 7v10a1 1 0 0 1-1 1h-5v-6H9v6H4a1 1 0 0 1-1-1z")
    val list = strokeIcon("M8 6h13M8 12h13M8 18h13M3 6h.01M3 12h.01M3 18h.01")
    val plus = strokeIcon("M12 5v14M5 12h14")
    val music = strokeIcon("M9 18V5l12-2v13", circle(6f, 18f, 3f), circle(18f, 16f, 3f))
    val sliders = strokeIcon("M4 21v-7M4 10V3M12 21v-9M12 8V3M20 21v-5M20 12V3M1 14h6M9 8h6M17 16h6")
    val check = strokeIcon("M5 12l5 5L20 7")
    val back = strokeIcon("M15 18l-6-6 6-6")
    val calendar = strokeIcon("M4 6a2 2 0 0 1 2-2h12a2 2 0 0 1 2 2v13a2 2 0 0 1-2 2H6a2 2 0 0 1-2-2z", "M4 10h16M8 2v4M16 2v4")
    val flame = strokeIcon("M12 22c4 0 7-3 7-7 0-5-5-7-5-12-3 2-5 5-5 8-1-1-2-2-2-4-2 2-2 5-2 8 0 4 3 7 7 7z")
    val note = strokeIcon("M5 4h14v16H5z", "M9 9h6M9 13h6M9 17h3")
    val brain = strokeIcon("M5 4h14v16H5z", "M8 8h8M9 12h2M13 12h2M9 16h2M13 16h2")
    val trophy = strokeIcon("M8 21h8M12 17v4M7 4h10v5a5 5 0 0 1-10 0z", "M7 6H4a3 3 0 0 0 3 4M17 6h3a3 3 0 0 1-3 4")
    val backspace = strokeIcon("M21 5H9l-6 7 6 7h12z", "M12 9l6 6M18 9l-6 6")
    val chevron = strokeIcon("M9 18l6-6-6-6")
    val upload = strokeIcon("M12 15V3M7 8l5-5 5 5M4 15v4a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2v-4")
    val trash = strokeIcon("M3 6h18M8 6V4h8v2M6 6l1 14h10l1-14")
    val snooze = strokeIcon(circle(12f, 13f, 8f), "M12 9v4l2 2M5 3L2 6M22 6l-3-3")
    val close = strokeIcon("M18 6L6 18M6 6l12 12")
    val play = fillIcon("M7 4l13 8-13 8z")
    val stop = fillIcon("M6 6h12v12H6z")
}

val Categories = listOf(
    Category("Despertar", Ic.sun, Color(0xFFFFF1D6), Color(0xFFC9851E), Color(0xFF3A2F1A), Color(0xFFF0B04A)),
    Category("Ejercicio", Ic.move, Color(0xFFE1F3EA), Color(0xFF2A8A5F), Color(0xFF17352A), Color(0xFF4CC38A)),
    Category("Comida", Ic.food, Color(0xFFFFE6DE), Color(0xFFD2553A), Color(0xFF3A221C), Color(0xFFFF8A6E)),
    Category("Lectura", Ic.book, Color(0xFFE9E7FF), Color(0xFF4B4BC8), Color(0xFF262552), Color(0xFFA9A6FF)),
    Category("Estudio", Ic.pencil, Color(0xFFE1ECFF), Color(0xFF2F6FCF), Color(0xFF1A2B47), Color(0xFF6FA4F5)),
    Category("Agua", Ic.drop, Color(0xFFDDF3F7), Color(0xFF1C8AA0), Color(0xFF15343B), Color(0xFF5CC6DB)),
    Category("Descanso", Ic.moon, Color(0xFFEFE7FA), Color(0xFF7E4FC4), Color(0xFF2E2342), Color(0xFFB48CF0)),
)

fun cat(i: Int) = Categories[i.coerceIn(0, Categories.lastIndex)]

// ---------- Piezas reutilizables ----------

@Composable
fun T(
    text: String, size: Int, weight: FontWeight = FontWeight.Normal,
    color: Color = LocalR.current.text, modifier: Modifier = Modifier,
    decoration: TextDecoration? = null, spacing: Float = 0f, maxLines: Int = Int.MAX_VALUE,
    align: TextAlign? = null,
) = Text(
    text, modifier, color = color, fontSize = size.sp, fontWeight = weight, fontFamily = Manrope,
    textDecoration = decoration, letterSpacing = spacing.em, maxLines = maxLines,
    overflow = TextOverflow.Ellipsis, textAlign = align,
)

fun Modifier.card(c: RColors, radius: Dp = 22.dp, elevated: Boolean = true): Modifier {
    val shape = RoundedCornerShape(radius)
    val base = if (elevated && !c.dark) {
        this.shadow(10.dp, shape, ambientColor = Color(0x141C1B22), spotColor = Color(0x1F1C1B22))
    } else this
    return base.clip(shape).background(c.card)
}

@Composable
fun Toggle(on: Boolean, label: String, onChange: (Boolean) -> Unit) {
    val c = LocalR.current
    val x by animateDpAsState(if (on) 20.dp else 0.dp, label = "knob")
    val bg by animateColorAsState(if (on) c.accent else c.toggleOff, label = "track")
    Box(
        Modifier
            .size(50.dp, 30.dp)
            .clip(CircleShape)
            .background(bg)
            .clickable(role = Role.Switch, onClickLabel = label) { onChange(!on) }
            .padding(3.dp),
    ) {
        Box(
            Modifier
                .padding(start = x)
                .size(24.dp)
                .shadow(2.dp, CircleShape)
                .clip(CircleShape)
                .background(Color.White)
                .align(Alignment.CenterStart),
        )
    }
}

@Composable
fun CategoryTile(i: Int, size: Dp = 46.dp) {
    val c = LocalR.current
    val k = cat(i)
    Box(
        Modifier.size(size).clip(RoundedCornerShape(size * 0.33f)).background(if (c.dark) k.tintD else k.tintL),
        contentAlignment = Alignment.Center,
    ) {
        androidx.compose.material3.Icon(
            k.icon, contentDescription = null, tint = if (c.dark) k.inkD else k.inkL,
            modifier = Modifier.size(size * 0.48f),
        )
    }
}
