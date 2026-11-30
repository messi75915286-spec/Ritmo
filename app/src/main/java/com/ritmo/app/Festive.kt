package com.ritmo.app

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/** Cómo se mueven las decoraciones de cada temporada. */
enum class Motion { Snow, Fall, FloatUp, Confetti }

private fun scheme(
    dark: Boolean, bg: Long, card: Long, text: Long, muted: Long, accent: Long, soft: Long, ink: Long,
    hero: Long, heroMuted: Long, heroChip: Long, heroTrack: Long, hi: Long, off: Long, div: Long, nav: Long,
) = RColors(
    dark = dark, bg = Color(bg), card = Color(card), text = Color(text), muted = Color(muted),
    accent = Color(accent), accentSoft = Color(soft), accentInk = Color(ink),
    hero = Color(hero), heroText = Color.White, heroMuted = Color(heroMuted), heroChip = Color(heroChip), heroTrack = Color(heroTrack),
    highlight = Color(hi), toggleOff = Color(off), divider = Color(div), navIcon = Color(nav), blob = Color(soft),
)

enum class Season(
    val label: String,
    val icon: String,
    val colors: RColors,
    val gradient: List<Color>,
    val motion: Motion,
    val confetti: List<Color>,
) {
    Navidad(
        "Navidad", "🎄",
        scheme(false, 0xFFFBF5EC, 0xFFFFFFFF, 0xFF2B1B17, 0xFF6E5A52, 0xFFB3261E, 0xFFFBE4E1, 0xFFB3261E,
            0xFF14532D, 0xFFCFE8D6, 0xFF1E6B3F, 0xFF2C7A4D, 0xFFFFD166, 0xFFE7DCD0, 0xFFF1E8DD, 0xFF8C7A70),
        listOf(Color(0xFF0F4024), Color(0xFF1E7A46)), Motion.Snow,
        listOf(Color(0xFFE53935), Color(0xFF43A047), Color(0xFFFFD54F), Color.White),
    ),
    AnioNuevo(
        "Año Nuevo", "🎆",
        scheme(true, 0xFF0E0D14, 0xFF1A1822, 0xFFF7F1E3, 0xFFB3AA98, 0xFF8A6514, 0xFF2E2615, 0xFFF5D27A,
            0xFF1F1A10, 0xFFD8CBA8, 0xFF2E2615, 0xFF3A3220, 0xFFF5D27A, 0xFF3A3646, 0xFF24212D, 0xFF8E8798),
        listOf(Color(0xFF15120C), Color(0xFF3D2F12)), Motion.Confetti,
        listOf(Color(0xFFFFD54F), Color(0xFFFFF3C4), Color(0xFFE0B04A), Color(0xFFFFB74D)),
    ),
    Halloween(
        "Halloween", "🎃",
        scheme(true, 0xFF140F1A, 0xFF211A2B, 0xFFF6EEE8, 0xFFB4A6B8, 0xFFC2410C, 0xFF3A2111, 0xFFFDBA74,
            0xFF2B1636, 0xFFD9C6E0, 0xFF3B2150, 0xFF45285C, 0xFFFDBA74, 0xFF3A3046, 0xFF2A2234, 0xFF8E7E99),
        listOf(Color(0xFF2B1636), Color(0xFF9A3412)), Motion.Fall,
        listOf(Color(0xFFF97316), Color(0xFF7C3AED), Color(0xFF22C55E), Color(0xFFFDBA74)),
    ),
    SanValentin(
        "San Valentín", "💘",
        scheme(false, 0xFFFFF3F6, 0xFFFFFFFF, 0xFF3A1426, 0xFF7A5566, 0xFFBE185D, 0xFFFCE7F3, 0xFFBE185D,
            0xFF831843, 0xFFF9C9DC, 0xFF9D174D, 0xFFA3305E, 0xFFF9A8D4, 0xFFF0D9E2, 0xFFF8E6ED, 0xFFA0798A),
        listOf(Color(0xFF831843), Color(0xFFDB2777)), Motion.FloatUp,
        listOf(Color(0xFFF472B6), Color(0xFFFB7185), Color.White, Color(0xFFFDA4AF)),
    ),
    Cumple(
        "Cumpleaños", "🎂",
        scheme(false, 0xFFFFF9EE, 0xFFFFFFFF, 0xFF2A1F3D, 0xFF6D6280, 0xFF7C3AED, 0xFFEDE9FE, 0xFF7C3AED,
            0xFF5B21B6, 0xFFDDD0FF, 0xFF6D33CC, 0xFF7444D4, 0xFFFFD166, 0xFFE6DFF0, 0xFFF3ECDD, 0xFF8E86A0),
        listOf(Color(0xFF5B21B6), Color(0xFFC026D3)), Motion.FloatUp,
        listOf(Color(0xFFF472B6), Color(0xFF60A5FA), Color(0xFFFACC15), Color(0xFF34D399), Color(0xFFA78BFA)),
    );

    companion object {
        /** La temporada que toca hoy (según los ajustes y el calendario), o null. */
        fun current(today: LocalDate = LocalDate.now()): Season? {
            val st = Repo.settings
            if (st.season == 1) return null
            if (st.season >= 2) return entries.getOrNull(st.season - 2)
            val m = today.monthValue
            val d = today.dayOfMonth
            return when {
                st.birthMonth == m && st.birthDay == d -> Cumple
                Repo.dates.any { it.type == 0 && it.occursOn(today) } -> Cumple
                (m == 12 && d >= 27) || (m == 1 && d <= 2) -> AnioNuevo
                m == 12 -> Navidad
                (m == 10 && d >= 15) || (m == 11 && d <= 2) -> Halloween
                m == 2 && d in 7..14 -> SanValentin
                else -> null
            }
        }
    }
}

/** Espacio extra arriba de cada pantalla para que se luzca la decoración. */
val LocalSeasonTop = staticCompositionLocalOf { 0.dp }

data class BannerText(val title: String, val sub: String)

fun bannerFor(s: Season, today: LocalDate): BannerText {
    val name = Repo.settings.userName.trim()
    fun daysTo(m: Int, d: Int): Long {
        var t = LocalDate.of(today.year, m, d)
        if (t.isBefore(today)) t = t.plusYears(1)
        return ChronoUnit.DAYS.between(today, t)
    }
    fun faltan(n: Long, what: String) = if (n == 1L) "¡Mañana es $what!" else "Faltan $n días para $what"
    return when (s) {
        Season.Navidad -> when (val n = daysTo(12, 25)) {
            0L -> BannerText("¡Feliz Navidad${if (name.isNotEmpty()) ", $name" else ""}!", "Que hoy sea un día lleno de abrazos")
            in 300..400 -> BannerText("¡Qué linda Navidad!", "Ahora a cerrar el año con todo")
            else -> BannerText(faltan(n, "Navidad"), if (n == 1L) "Esta noche es Nochebuena" else "Que tu rutina brille como el árbol")
        }
        Season.AnioNuevo -> {
            val n = daysTo(1, 1)
            if (today.monthValue == 1) BannerText("¡Feliz ${today.year}!", "Año nuevo, rutina nueva. ¡Tú puedes!")
            else BannerText(faltan(n, "el ${today.year + 1}"), "Sueña alto, planea y hazlo realidad")
        }
        Season.Halloween -> when (val n = daysTo(10, 31)) {
            0L -> BannerText("¡Feliz Halloween!", "Dulce o truco… ¡pero primero la rutina!")
            else -> if (n > 300) BannerText("Noche de Todos Santos", "Un día para recordar con cariño")
            else BannerText(faltan(n, "Halloween"), "Que ningún pendiente te asuste")
        }
        Season.SanValentin -> when (val n = daysTo(2, 14)) {
            0L -> BannerText("¡Feliz San Valentín!", "Quiérete mucho: cumple tu rutina")
            else -> BannerText(faltan(n, "San Valentín"), "Mucho amor para tus metas")
        }
        Season.Cumple -> {
            val st = Repo.settings
            val mine = st.birthMonth == today.monthValue && st.birthDay == today.dayOfMonth
            val other = Repo.dates.firstOrNull { it.type == 0 && it.occursOn(today) }
            when {
                mine -> BannerText("¡Feliz cumpleaños${if (name.isNotEmpty()) ", $name" else ""}!", "Hoy es tu día. ¡A celebrarlo!")
                other != null -> {
                    val y = other.yearsOn(today)
                    BannerText("Hoy cumple ${other.title}", if (y != null) "¡$y años! No olvides saludar" else "¡No olvides saludar!")
                }
                else -> BannerText("¡Día de fiesta!", "Toca para celebrar")
            }
        }
    }
}

// ---------- Escenario de fondo (arriba y abajo) ----------

@Composable
fun SeasonBackdrop(season: Season, modifier: Modifier = Modifier) {
    val inf = rememberInfiniteTransition(label = "fondo")
    val t by inf.animateFloat(0f, 1f, infiniteRepeatable(tween(8000, easing = LinearEasing)), label = "t")
    val ph = t * 2f * PI.toFloat()

    Box(modifier.fillMaxSize()) {
        // Arriba
        Canvas(Modifier.fillMaxWidth().height(150.dp).align(Alignment.TopCenter)) {
            val w = size.width
            val u = 1.dp.toPx()
            when (season) {
                Season.Navidad -> {
                    val swags = 3
                    val seg = w / swags
                    for (i in 0 until swags) {
                        drawPineSwag(Offset(i * seg - 6 * u, 26 * u), Offset((i + 1) * seg + 6 * u, 26 * u), 46 * u, 15 * u)
                    }
                    for (i in 0 until swags) {
                        val x = i * seg + seg / 2
                        val sway = sin(ph + i) * 6f
                        val len = 30 * u + (i % 2) * 12 * u
                        rotate(sway, Offset(x, 50 * u)) {
                            drawLine(Ink.copy(alpha = 0.6f), Offset(x, 50 * u), Offset(x, 50 * u + len), 1.5f * u)
                            drawOrnament(
                                Offset(x, 50 * u + len + 13 * u), 11 * u,
                                listOf(Color(0xFFD93A32), Color(0xFFF2B33D), Color(0xFF2E8B4E))[i % 3],
                            )
                        }
                    }
                    for (i in 0..swags) drawHolly(Offset(i * seg, 24 * u), 11 * u)
                    repeat(10) { i ->
                        val tw = (sin(ph * 3 + i * 1.7f) + 1f) / 2f
                        drawStar(
                            Offset((i * 97 % 100) / 100f * w, (60 + (i * 37 % 60)) * u), (2 + tw * 2.5f) * u,
                            Color(0xFFF2B33D).copy(alpha = 0.3f + 0.6f * tw), outline = false,
                        )
                    }
                }
                Season.AnioNuevo -> {
                    val xs = listOf(0.1f, 0.3f, 0.62f, 0.85f)
                    val lens = listOf(70f, 40f, 95f, 55f)
                    xs.forEachIndexed { i, fx ->
                        val x = fx * w
                        val sway = sin(ph + i * 1.3f) * 7f
                        rotate(sway, Offset(x, 0f)) {
                            drawLine(Color(0xFFE0B04A).copy(alpha = 0.7f), Offset(x, 0f), Offset(x, lens[i] * u), 1.2f * u)
                            drawCircle(Color(0xFFFFF3C4).copy(alpha = 0.22f), 26 * u, Offset(x, lens[i] * u + 14 * u))
                            drawStar(Offset(x, lens[i] * u + 14 * u), 15 * u, Color(0xFFF2B33D))
                        }
                    }
                    repeat(14) { i ->
                        val tw = (sin(ph * 4 + i * 2.1f) + 1f) / 2f
                        drawStar(
                            Offset((i * 61 % 100) / 100f * w, (10 + (i * 29 % 130)) * u), (1.5f + tw * 3f) * u,
                            Color(0xFFFFF3C4).copy(alpha = tw), outline = false,
                        )
                    }
                }
                Season.Halloween -> {
                    drawMoon(Offset(w - 62 * u, 62 * u), 38 * u)
                    repeat(3) { i ->
                        val bx = ((t + i / 3f) % 1f) * (w + 80 * u) - 40 * u
                        val by = (40 + i * 26) * u + sin(ph * 2 + i) * 8 * u
                        drawBat(Offset(bx, by), (9 + i * 2) * u, sin(ph * 18 + i), Color(0xFF0B0810))
                    }
                    // telaraña en la esquina
                    for (k in 0..4) {
                        val a = k * (PI.toFloat() / 2f) / 4f
                        drawLine(Color.White.copy(alpha = 0.3f), Offset.Zero, Offset(cos(a) * 110 * u, sin(a) * 110 * u), 1.2f * u)
                    }
                    for (r in 1..4) {
                        val path = Path()
                        for (k in 0..4) {
                            val a = k * (PI.toFloat() / 2f) / 4f
                            val px = cos(a) * r * 26 * u
                            val py = sin(a) * r * 26 * u
                            if (k == 0) path.moveTo(px, py)
                            else path.quadraticBezierTo(cos(a - 0.2f) * r * 22 * u, sin(a - 0.2f) * r * 22 * u, px, py)
                        }
                        drawPath(path, Color.White.copy(alpha = 0.28f), style = Stroke(1.1f * u))
                    }
                    val sy = 70 * u + sin(ph * 2) * 14 * u
                    drawLine(Color.White.copy(alpha = 0.5f), Offset(58 * u, 0f), Offset(58 * u, sy), 1f * u)
                    for (k in 0..3) for (sd in listOf(-1f, 1f)) {
                        drawLine(Color(0xFF0B0810), Offset(58 * u, sy + 6 * u), Offset(58 * u + sd * 12 * u, sy + (k * 4 - 2) * u), 1.4f * u)
                    }
                    drawCircle(Color(0xFF0B0810), 7 * u, Offset(58 * u, sy + 6 * u))
                }
                Season.SanValentin -> {
                    val xs = listOf(0.12f, 0.34f, 0.55f, 0.78f, 0.93f)
                    xs.forEachIndexed { i, fx ->
                        val x = fx * w
                        val len = (30 + (i * 23 % 50)) * u
                        rotate(sin(ph + i) * 8f, Offset(x, 0f)) {
                            drawLine(Color(0xFFBE185D).copy(alpha = 0.5f), Offset(x, 0f), Offset(x, len), 1.2f * u)
                            drawHeart(Offset(x, len + 12 * u), (10 + (i % 3) * 3) * u, if (i % 2 == 0) Color(0xFFE11D48) else Color(0xFFF472B6))
                        }
                    }
                }
                Season.Cumple -> {
                    for (row in 0..1) {
                        val y0 = (14 + row * 26) * u
                        val sag = 22 * u
                        val n = 9
                        val path = Path().apply { moveTo(0f, y0); quadraticBezierTo(w / 2, y0 + sag * 2, w, y0) }
                        drawPath(path, Ink.copy(alpha = 0.5f), style = Stroke(1.4f * u))
                        for (k in 0 until n) {
                            val tt = (k + 0.5f + row * 0.5f) / (n + 0.5f)
                            val y = (1 - tt) * (1 - tt) * y0 + 2 * (1 - tt) * tt * (y0 + sag * 2) + tt * tt * y0
                            drawFlag(Offset(tt * w, y), 18 * u, season.confetti[(k + row) % season.confetti.size])
                        }
                    }
                    listOf(Color(0xFFF87171), Color(0xFF60A5FA), Color(0xFFFACC15)).forEachIndexed { i, col ->
                        val x = w - (34 + i * 22) * u
                        val y = (70 + (i % 2) * 18) * u + sin(ph + i) * 6 * u
                        drawBalloon(Offset(x, y), 15 * u, col)
                    }
                }
            }
        }

        // Abajo (queda detrás de la barra de navegación)
        Canvas(Modifier.fillMaxWidth().height(170.dp).align(Alignment.BottomCenter)) {
            val w = size.width
            val h = size.height
            val u = 1.dp.toPx()
            when (season) {
                Season.Navidad -> {
                    val back = Path().apply {
                        moveTo(0f, h * 0.45f); quadraticBezierTo(w * 0.3f, h * 0.25f, w * 0.6f, h * 0.45f)
                        quadraticBezierTo(w * 0.85f, h * 0.6f, w, h * 0.4f); lineTo(w, h); lineTo(0f, h); close()
                    }
                    drawPath(back, Color(0xFFE6EEF5))
                    drawTree(Offset(w * 0.12f, h * 0.36f), 20 * u)
                    drawTree(Offset(w * 0.24f, h * 0.42f), 14 * u)
                    drawSnowman(Offset(w * 0.86f, h * 0.38f), 22 * u)
                    val front = Path().apply {
                        moveTo(0f, h * 0.62f); quadraticBezierTo(w * 0.45f, h * 0.48f, w, h * 0.66f)
                        lineTo(w, h); lineTo(0f, h); close()
                    }
                    drawPath(front, Color.White)
                    drawGift(Offset(w * 0.7f, h * 0.55f), 11 * u)
                    drawCandyCane(Offset(w * 0.4f, h * 0.5f), 12 * u)
                }
                Season.AnioNuevo -> {
                    val ribbon = Path().apply {
                        moveTo(-20f, h * 0.7f)
                        cubicTo(w * 0.3f, h * 0.2f, w * 0.6f, h * 1.1f, w + 20f, h * 0.45f)
                    }
                    drawPath(
                        ribbon, Brush.linearGradient(listOf(Color(0xFF8A6514), Color(0xFFF5D27A), Color(0xFFB8862B))),
                        style = Stroke(16 * u),
                    )
                    repeat(30) { i ->
                        val tw = (sin(ph * 3 + i) + 1f) / 2f
                        drawCircle(
                            Color(0xFFF5D27A).copy(alpha = 0.2f + 0.6f * tw), (1 + (i % 3)) * u,
                            Offset((i * 53 % 100) / 100f * w, h * (0.3f + (i * 31 % 70) / 100f)),
                        )
                    }
                }
                Season.Halloween -> {
                    drawCastle(Offset(w * 0.3f, h * 0.48f), 30 * u, Color(0xFF0B0810))
                    val hill = Path().apply {
                        moveTo(0f, h * 0.55f); quadraticBezierTo(w * 0.35f, h * 0.3f, w * 0.7f, h * 0.5f)
                        quadraticBezierTo(w * 0.9f, h * 0.62f, w, h * 0.5f); lineTo(w, h); lineTo(0f, h); close()
                    }
                    drawPath(hill, Color(0xFF0B0810))
                    val tx = w * 0.82f
                    drawLine(Color(0xFF0B0810), Offset(tx, h), Offset(tx, h * 0.25f), 7 * u)
                    drawLine(Color(0xFF0B0810), Offset(tx, h * 0.45f), Offset(tx - 30 * u, h * 0.2f), 4 * u)
                    drawLine(Color(0xFF0B0810), Offset(tx, h * 0.38f), Offset(tx + 26 * u, h * 0.14f), 4 * u)
                    drawLine(Color(0xFF0B0810), Offset(tx - 18 * u, h * 0.3f), Offset(tx - 30 * u, h * 0.32f), 3 * u)
                    listOf(0.1f, 0.55f, 0.68f).forEachIndexed { i, fx ->
                        drawPumpkin(Offset(w * fx, h * 0.72f), (16 - i * 2) * u, glow = true)
                    }
                }
                Season.SanValentin -> {
                    repeat(9) { i ->
                        val y = h * (0.45f + (i * 23 % 50) / 100f) + sin(ph + i) * 4 * u
                        drawHeart(Offset((i * 41 % 100) / 100f * w, y), (6 + i % 4 * 3) * u, Color(0xFFF472B6).copy(alpha = 0.55f), outline = false)
                    }
                }
                Season.Cumple -> {
                    drawGift(Offset(w * 0.1f, h * 0.62f), 14 * u, Color(0xFF7C83FD), Color(0xFFFACC15))
                    drawCake(Offset(w * 0.9f, h * 0.6f), 18 * u)
                    drawPartyHat(Offset(w * 0.25f, h * 0.6f), 12 * u)
                    repeat(24) { i ->
                        val x = (i * 47 % 100) / 100f * w
                        val y = h * (0.35f + (i * 19 % 60) / 100f)
                        rotate(i * 33f + t * 90f, Offset(x, y)) {
                            drawRect(season.confetti[i % season.confetti.size], Offset(x - 3 * u, y - 1.5f * u), Size(6 * u, 3 * u))
                        }
                    }
                }
            }
        }
    }
}

// ---------- Partículas animadas ----------

private class Particle(
    var x: Float, var y: Float, var vx: Float, var vy: Float,
    var rot: Float, var vr: Float, var size: Float, var phase: Float,
    var color: Color, var kind: Int?, var life: Float, var burst: Boolean,
)

/**
 * Capa de decoración que se dibuja encima de la app sin bloquear los toques.
 * Cada vez que [burst] cambia, lanza una explosión de confeti y adornos.
 */
@Composable
fun FestiveLayer(season: Season, burst: Int, modifier: Modifier = Modifier) {
    if (!Repo.settings.effects) return
    var area by remember { mutableStateOf(IntSize.Zero) }
    val particles = remember(season) { mutableListOf<Particle>() }
    var tick by remember { mutableLongStateOf(0L) }
    var clock by remember { mutableFloatStateOf(0f) }
    val rnd = remember { Random(System.nanoTime()) }

    fun ambient(w: Float, h: Float, anywhere: Boolean): Particle {
        val kind: Int? = when (season.motion) {
            Motion.Snow -> if (rnd.nextFloat() < 0.18f) rnd.nextInt(1, 8) else null
            Motion.Confetti -> if (rnd.nextFloat() < 0.25f) rnd.nextInt(0, 8) else null
            else -> rnd.nextInt(0, 12)
        }
        val up = season.motion == Motion.FloatUp
        val y = when {
            anywhere -> rnd.nextFloat() * h
            up -> h + 40f
            else -> -40f
        }
        val speed = when (season.motion) {
            Motion.Snow -> 40f + rnd.nextFloat() * 60f
            Motion.Confetti -> 70f + rnd.nextFloat() * 90f
            Motion.Fall -> 30f + rnd.nextFloat() * 40f
            Motion.FloatUp -> -(35f + rnd.nextFloat() * 50f)
        }
        return Particle(
            x = rnd.nextFloat() * w, y = y, vx = 0f, vy = speed,
            rot = rnd.nextFloat() * 360f, vr = (rnd.nextFloat() - 0.5f) * 140f,
            size = if (kind != null) 9f + rnd.nextFloat() * 9f else 2.5f + rnd.nextFloat() * 4f,
            phase = rnd.nextFloat() * 6.28f, color = season.confetti.random(rnd),
            kind = kind, life = 1f, burst = false,
        )
    }

    LaunchedEffect(season, area) {
        if (area == IntSize.Zero) return@LaunchedEffect
        val w = area.width.toFloat()
        val h = area.height.toFloat()
        val count = when (season.motion) { Motion.Snow -> 34; Motion.Confetti -> 26; else -> 10 }
        particles.removeAll { !it.burst }
        repeat(count) { particles += ambient(w, h, anywhere = true) }
        var last = 0L
        while (true) {
            withFrameNanos { now ->
                val dt = if (last == 0L) 0f else ((now - last) / 1e9f).coerceAtMost(0.05f)
                last = now
                clock += dt
                val iter = particles.iterator()
                val respawn = mutableListOf<Particle>()
                while (iter.hasNext()) {
                    val p = iter.next()
                    p.phase += dt * 1.6f
                    if (p.burst) {
                        p.vy += 520f * dt
                        p.vx *= (1f - 0.9f * dt)
                        p.life -= dt * 0.45f
                    }
                    p.x += (p.vx + if (p.burst) 0f else sin(p.phase) * 18f) * dt
                    p.y += p.vy * dt
                    p.rot += p.vr * dt
                    if (p.y > h + 60f || p.y < -80f || p.life <= 0f) {
                        iter.remove()
                        if (!p.burst) respawn += ambient(w, h, anywhere = false)
                    }
                }
                particles += respawn
                tick = now
            }
        }
    }

    LaunchedEffect(burst) {
        if (burst == 0 || area == IntSize.Zero) return@LaunchedEffect
        val cx = area.width / 2f
        val cy = area.height * 0.25f
        repeat(80) { i ->
            val a = rnd.nextFloat() * 2f * PI.toFloat()
            val sp = 300f + rnd.nextFloat() * 700f
            val kind = if (i % 5 == 0) rnd.nextInt(0, 12) else null
            particles += Particle(
                x = cx, y = cy, vx = cos(a) * sp, vy = sin(a) * sp - 450f,
                rot = rnd.nextFloat() * 360f, vr = (rnd.nextFloat() - 0.5f) * 720f,
                size = if (kind != null) 14f + rnd.nextFloat() * 10f else 4f + rnd.nextFloat() * 4f,
                phase = 0f, color = season.confetti.random(rnd), kind = kind, life = 1f, burst = true,
            )
        }
    }

    Canvas(modifier.fillMaxSize().onSizeChanged { area = it }) {
        @Suppress("UNUSED_EXPRESSION") tick
        val d = density
        particles.forEach { p ->
            val k = p.kind
            if (k != null) {
                rotate(if (season.motion == Motion.FloatUp) sin(p.phase) * 12f else p.rot * 0.15f, Offset(p.x, p.y)) {
                    drawSeasonMini(season, k, Offset(p.x, p.y), p.size * d * 0.5f, clock)
                }
            } else if (season.motion == Motion.Snow && !p.burst) {
                drawCircle(Color.White.copy(alpha = 0.8f), radius = p.size, center = Offset(p.x, p.y))
            } else {
                val alpha = if (p.burst) p.life.coerceIn(0f, 1f) else 0.85f
                translate(p.x, p.y) {
                    rotate(p.rot, Offset.Zero) {
                        val wob = 0.35f + 0.65f * abs(cos(p.phase * 3f))
                        drawRect(
                            p.color.copy(alpha = alpha),
                            topLeft = Offset(-p.size, -p.size * 0.6f * wob),
                            size = Size(p.size * 2f, p.size * 1.2f * wob),
                        )
                    }
                }
            }
        }
    }
}

// ---------- Banner de temporada ----------

@Composable
fun FestiveBanner(season: Season, today: LocalDate, onCelebrate: () -> Unit, modifier: Modifier = Modifier) {
    val t = bannerFor(season, today)
    val inf = rememberInfiniteTransition(label = "banner")
    val bob by inf.animateFloat(-5f, 5f, infiniteRepeatable(tween(1400, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "bob")
    val tilt by inf.animateFloat(-7f, 7f, infiniteRepeatable(tween(1900, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "tilt")
    val shine by inf.animateFloat(0f, 1f, infiniteRepeatable(tween(3200, easing = LinearEasing)), label = "shine")
    var pressed by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(if (pressed) 0.95f else 1f, spring(dampingRatio = 0.4f), label = "press",
        finishedListener = { pressed = false })

    Row(
        modifier
            .fillMaxWidth()
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .shadow(18.dp, RoundedCornerShape(28.dp), spotColor = season.gradient.last())
            .clip(RoundedCornerShape(28.dp))
            .background(Brush.linearGradient(season.gradient))
            .drawBehind {
                val x = -size.width * 0.4f + shine * size.width * 1.8f
                drawRect(
                    Brush.linearGradient(
                        listOf(Color.Transparent, Color.White.copy(alpha = 0.16f), Color.Transparent),
                        start = Offset(x, 0f), end = Offset(x + size.width * 0.35f, size.height),
                    ),
                )
                drawCircle(Color.White.copy(alpha = 0.07f), radius = size.height * 0.9f, center = Offset(size.width * 0.95f, -size.height * 0.1f))
                drawCircle(Color.White.copy(alpha = 0.05f), radius = size.height * 0.5f, center = Offset(size.width * 0.1f, size.height * 1.1f))
            }
            .clickable(onClickLabel = "Celebrar") { pressed = true; onCelebrate() }
            .padding(horizontal = 18.dp, vertical = 18.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Box(
            Modifier.size(76.dp).clip(RoundedCornerShape(24.dp)).background(Color.White.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center,
        ) {
            Canvas(Modifier.size(60.dp).offset(y = bob.dp)) {
                rotate(tilt, center) { drawSeasonHero(season, center, size.minDimension * 0.4f) }
            }
        }
        Column(Modifier.weight(1f)) {
            T(t.title, 18, FontWeight.ExtraBold, Color.White, spacing = -0.02f, maxLines = 2)
            Spacer(Modifier.height(3.dp))
            T(t.sub, 13, color = Color.White.copy(alpha = 0.88f), maxLines = 2)
            Spacer(Modifier.height(8.dp))
            Box(Modifier.clip(CircleShape).background(Color.White.copy(alpha = 0.18f)).padding(horizontal = 10.dp, vertical = 4.dp)) {
                T("Toca para celebrar", 11, FontWeight.Bold, Color.White)
            }
        }
    }
}

// ---------- Botón + y barra de navegación con estilo de fiesta ----------

/** Fondo decorado del botón + (esfera, calabaza, corazón, globo o estrella). */
fun DrawScope.drawFestiveFab(season: Season) {
    val c = center
    val r = size.minDimension / 2f
    when (season) {
        Season.Navidad -> {
            drawRoundRect(Color(0xFFF2B33D), Offset(c.x - r * 0.3f, 0f), Size(r * 0.6f, r * 0.3f), CornerRadius(r * 0.08f))
            drawCircle(Color(0xFFB3261E), r * 0.86f, Offset(c.x, c.y + r * 0.1f))
            drawArc(Color(0xFFF2B33D), 200f, 140f, false, Offset(c.x - r * 0.6f, c.y - r * 0.25f), Size(r * 1.2f, r * 0.6f), style = Stroke(r * 0.08f))
            drawCircle(Color.White.copy(alpha = 0.35f), r * 0.16f, Offset(c.x - r * 0.4f, c.y - r * 0.3f))
        }
        Season.Halloween -> drawPumpkin(Offset(c.x, c.y + r * 0.12f), r * 0.86f, face = false)
        Season.SanValentin -> drawHeart(Offset(c.x, c.y + r * 0.05f), r * 0.95f, Color(0xFFBE185D), outline = false)
        Season.Cumple -> {
            drawCircle(Brush.linearGradient(listOf(Color(0xFF7C3AED), Color(0xFFDB2777))), r * 0.9f, c)
            drawCircle(Color.White.copy(alpha = 0.3f), r * 0.16f, Offset(c.x - r * 0.4f, c.y - r * 0.4f))
        }
        Season.AnioNuevo -> {
            drawCircle(Color(0xFFF5D27A).copy(alpha = 0.25f), r, c)
            drawCircle(Brush.linearGradient(listOf(Color(0xFFB8862B), Color(0xFF7A5A0F))), r * 0.86f, c)
            drawStar(Offset(c.x + r * 0.55f, c.y - r * 0.55f), r * 0.22f, Color(0xFFFFF3C4), outline = false)
        }
    }
}

/** Franja decorativa en el borde superior de la barra de abajo. */
fun DrawScope.drawNavStripe(season: Season) {
    val w = size.width
    val hgt = 5.dp.toPx()
    when (season) {
        Season.Navidad -> {
            var x = -hgt
            var i = 0
            while (x < w + hgt) {
                drawRect(if (i % 2 == 0) Color(0xFFD93A32) else Color.White, Offset(x, 0f), Size(hgt * 1.6f, hgt * 0.8f))
                x += hgt * 1.6f; i++
            }
        }
        Season.AnioNuevo -> drawRect(
            Brush.horizontalGradient(listOf(Color(0xFF8A6514), Color(0xFFF5D27A), Color(0xFF8A6514))), size = Size(w, hgt * 0.7f),
        )
        Season.Halloween -> {
            var x = 0f
            var i = 0
            while (x < w) {
                drawRect(if (i % 2 == 0) Color(0xFFF97316) else Color(0xFF7C3AED), Offset(x, 0f), Size(hgt * 3, hgt * 0.7f))
                x += hgt * 3; i++
            }
        }
        Season.SanValentin -> {
            var x = hgt * 2
            while (x < w) { drawHeart(Offset(x, hgt * 0.8f), hgt * 0.7f, Color(0xFFF472B6), outline = false); x += hgt * 5 }
        }
        Season.Cumple -> {
            val cols = Season.Cumple.confetti
            val seg = w / 12f
            for (i in 0 until 12) drawRect(cols[i % cols.size], Offset(i * seg, 0f), Size(seg, hgt * 0.7f))
        }
    }
}
