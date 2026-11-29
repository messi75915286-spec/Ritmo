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
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/** Cómo se mueven las decoraciones de cada temporada. */
enum class Motion { Snow, FallEmoji, FloatUp, Confetti }

enum class Season(
    val label: String,
    val icon: String,
    val pal: AccentPal,
    val gradient: List<Color>,
    val motion: Motion,
    val emojis: List<String>,
    val confetti: List<Color>,
) {
    Navidad(
        "Navidad", "🎄",
        AccentPal("Navidad", Color(0xFFB3261E), Color(0xFFFF9C8F), Color(0xFFFDE8E6), Color(0xFF3A1A18)),
        listOf(Color(0xFF14532D), Color(0xFF1E7A46)), Motion.Snow, listOf("❄️", "🎁", "⭐", "🔔"),
        listOf(Color(0xFFE53935), Color(0xFF43A047), Color(0xFFFFD54F), Color.White),
    ),
    AnioNuevo(
        "Año Nuevo", "🎆",
        AccentPal("Año Nuevo", Color(0xFF7A5A0F), Color(0xFFF5D27A), Color(0xFFFBF3DD), Color(0xFF352A12)),
        listOf(Color(0xFF1E1B4B), Color(0xFF4C1D95)), Motion.Confetti, listOf("✨", "🥂", "🎉"),
        listOf(Color(0xFFFFD54F), Color(0xFFF5F5F5), Color(0xFFB39DDB), Color(0xFFFFB74D)),
    ),
    Halloween(
        "Halloween", "🎃",
        AccentPal("Halloween", Color(0xFFC2410C), Color(0xFFFDBA74), Color(0xFFFFEDD5), Color(0xFF3A2111)),
        listOf(Color(0xFF1C1917), Color(0xFF7C2D12)), Motion.FallEmoji, listOf("🦇", "👻", "🎃", "🕸️"),
        listOf(Color(0xFFF97316), Color(0xFF7C3AED), Color(0xFF22C55E), Color(0xFF111111)),
    ),
    SanValentin(
        "San Valentín", "💘",
        AccentPal("San Valentín", Color(0xFFBE185D), Color(0xFFF9A8D4), Color(0xFFFCE7F3), Color(0xFF3B1528)),
        listOf(Color(0xFF831843), Color(0xFFDB2777)), Motion.FloatUp, listOf("💖", "💕", "💗", "🌹"),
        listOf(Color(0xFFF472B6), Color(0xFFFB7185), Color.White, Color(0xFFFDA4AF)),
    ),
    Cumple(
        "Cumpleaños", "🎂",
        AccentPal("Cumpleaños", Color(0xFF7C3AED), Color(0xFFC4B5FD), Color(0xFFEDE9FE), Color(0xFF2E1F4F)),
        listOf(Color(0xFF5B21B6), Color(0xFF9D174D)), Motion.FloatUp, listOf("🎈", "🎉", "🎁", "🎂"),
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

/** Título, subtítulo y fecha objetivo del banner de cada temporada. */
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
            364L -> BannerText("Navidad ya pasó", "¡Qué lindo fue! Ahora a cerrar el año con todo")
            else -> BannerText(faltan(n, "Navidad"), if (n == 1L) "Esta noche es Nochebuena" else "Que tu rutina brille como el árbol")
        }
        Season.AnioNuevo -> {
            val n = daysTo(1, 1)
            if (today.monthValue == 1) BannerText("¡Feliz ${today.year}!", "Año nuevo, rutina nueva. ¡Tú puedes!")
            else BannerText(faltan(n, "${today.year + 1}"), "Cierra el año cumpliendo tus metas")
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

// ---------- Partículas animadas ----------

private class Particle(
    var x: Float, var y: Float, var vx: Float, var vy: Float,
    var rot: Float, var vr: Float, var size: Float, var phase: Float,
    var color: Color, var emoji: String?, var life: Float, var burst: Boolean,
)

/**
 * Capa de decoración que se dibuja encima de la app sin bloquear los toques.
 * Cada vez que [burst] cambia, lanza una explosión de confeti y emojis.
 */
@Composable
fun FestiveLayer(season: Season, burst: Int, modifier: Modifier = Modifier) {
    if (!Repo.settings.effects) return
    val measurer = rememberTextMeasurer()
    val emojiLayouts = remember(season) {
        season.emojis.associateWith { measurer.measure(it, TextStyle(fontSize = 22.sp)) }
    }
    var area by remember { mutableStateOf(IntSize.Zero) }
    val particles = remember(season) { mutableListOf<Particle>() }
    var tick by remember { mutableLongStateOf(0L) }
    val rnd = remember { Random(System.nanoTime()) }

    fun ambient(w: Float, h: Float, anywhere: Boolean): Particle {
        val emoji = when (season.motion) {
            Motion.Snow -> if (rnd.nextFloat() < 0.12f) season.emojis.random(rnd) else null
            Motion.Confetti -> if (rnd.nextFloat() < 0.15f) season.emojis.random(rnd) else null
            else -> season.emojis.random(rnd)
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
            Motion.FallEmoji -> 35f + rnd.nextFloat() * 45f
            Motion.FloatUp -> -(35f + rnd.nextFloat() * 50f)
        }
        return Particle(
            x = rnd.nextFloat() * w, y = y, vx = 0f, vy = speed,
            rot = rnd.nextFloat() * 360f, vr = (rnd.nextFloat() - 0.5f) * 140f,
            size = if (emoji != null) 0.6f + rnd.nextFloat() * 0.6f else 2.5f + rnd.nextFloat() * 4f,
            phase = rnd.nextFloat() * 6.28f, color = season.confetti.random(rnd),
            emoji = emoji, life = 1f, burst = false,
        )
    }

    // Bucle de animación
    LaunchedEffect(season, area) {
        if (area == IntSize.Zero) return@LaunchedEffect
        val w = area.width.toFloat()
        val h = area.height.toFloat()
        val count = when (season.motion) { Motion.Snow -> 34; Motion.Confetti -> 26; else -> 12 }
        particles.removeAll { !it.burst }
        repeat(count) { particles += ambient(w, h, anywhere = true) }
        var last = 0L
        while (true) {
            withFrameNanos { t ->
                val dt = if (last == 0L) 0f else ((t - last) / 1e9f).coerceAtMost(0.05f)
                last = t
                val iter = particles.iterator()
                val respawn = mutableListOf<Particle>()
                while (iter.hasNext()) {
                    val p = iter.next()
                    p.phase += dt * 1.6f
                    if (p.burst) {
                        p.vy += 520f * dt         // gravedad
                        p.vx *= (1f - 0.9f * dt)
                        p.life -= dt * 0.45f
                    }
                    p.x += (p.vx + if (p.burst) 0f else sin(p.phase) * 18f) * dt
                    p.y += p.vy * dt
                    p.rot += p.vr * dt
                    val out = p.y > h + 60f || p.y < -80f || p.life <= 0f
                    if (out) {
                        iter.remove()
                        if (!p.burst) respawn += ambient(w, h, anywhere = false)
                    }
                }
                particles += respawn
                tick = t
            }
        }
    }

    // Explosión al tocar el banner
    LaunchedEffect(burst) {
        if (burst == 0 || area == IntSize.Zero) return@LaunchedEffect
        val cx = area.width / 2f
        val cy = area.height * 0.22f
        repeat(70) { i ->
            val a = rnd.nextFloat() * 2f * PI.toFloat()
            val sp = 300f + rnd.nextFloat() * 700f
            val emoji = if (i % 6 == 0) season.emojis.random(rnd) else null
            particles += Particle(
                x = cx, y = cy, vx = cos(a) * sp, vy = sin(a) * sp - 450f,
                rot = rnd.nextFloat() * 360f, vr = (rnd.nextFloat() - 0.5f) * 720f,
                size = if (emoji != null) 0.9f + rnd.nextFloat() * 0.5f else 4f + rnd.nextFloat() * 4f,
                phase = 0f, color = season.confetti.random(rnd), emoji = emoji, life = 1f, burst = true,
            )
        }
    }

    Canvas(modifier.fillMaxSize().onSizeChanged { area = it }) {
        @Suppress("UNUSED_EXPRESSION") tick
        particles.forEach { p ->
            val alpha = if (p.burst) p.life.coerceIn(0f, 1f) else 0.85f
            val e = p.emoji
            if (e != null) {
                val l: TextLayoutResult = emojiLayouts[e] ?: return@forEach
                translate(p.x, p.y) {
                    rotate(if (season.motion == Motion.FloatUp) sin(p.phase) * 12f else p.rot * 0.15f, Offset.Zero) {
                        scale(p.size, Offset.Zero) {
                            drawText(l, topLeft = Offset(-l.size.width / 2f, -l.size.height / 2f), alpha = alpha)
                        }
                    }
                }
            } else if (season.motion == Motion.Snow && !p.burst) {
                drawCircle(Color.White.copy(alpha = 0.75f), radius = p.size, center = Offset(p.x, p.y))
            } else {
                translate(p.x, p.y) {
                    rotate(p.rot, Offset.Zero) {
                        val wob = 0.35f + 0.65f * kotlin.math.abs(cos(p.phase * 3f))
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
    val tilt by inf.animateFloat(-8f, 8f, infiniteRepeatable(tween(1900, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "tilt")
    val shine by inf.animateFloat(0f, 1f, infiniteRepeatable(tween(3200, easing = LinearEasing)), label = "shine")
    var pressed by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(if (pressed) 0.96f else 1f, spring(dampingRatio = 0.4f), label = "press",
        finishedListener = { pressed = false })

    Row(
        modifier
            .fillMaxWidth()
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .shadow(18.dp, RoundedCornerShape(28.dp), spotColor = season.gradient.last())
            .clip(RoundedCornerShape(28.dp))
            .background(Brush.linearGradient(season.gradient))
            .drawBehind {
                // brillo que recorre la tarjeta
                val x = -size.width * 0.4f + shine * size.width * 1.8f
                drawRect(
                    Brush.linearGradient(
                        listOf(Color.Transparent, Color.White.copy(alpha = 0.16f), Color.Transparent),
                        start = Offset(x, 0f), end = Offset(x + size.width * 0.35f, size.height),
                    ),
                )
                // círculos decorativos
                drawCircle(Color.White.copy(alpha = 0.07f), radius = size.height * 0.9f, center = Offset(size.width * 0.95f, -size.height * 0.1f))
                drawCircle(Color.White.copy(alpha = 0.05f), radius = size.height * 0.5f, center = Offset(size.width * 0.1f, size.height * 1.1f))
            }
            .clickable(onClickLabel = "Celebrar") { pressed = true; onCelebrate() }
            .padding(horizontal = 20.dp, vertical = 18.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Box(
            Modifier.size(64.dp).offset(y = bob.dp).rotate(tilt).clip(RoundedCornerShape(22.dp))
                .background(Color.White.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center,
        ) { androidx.compose.material3.Text(season.icon, fontSize = 34.sp) }
        Column(Modifier.weight(1f)) {
            T(t.title, 18, FontWeight.ExtraBold, Color.White, spacing = -0.02f, maxLines = 2)
            Spacer(Modifier.height(3.dp))
            T(t.sub, 13, color = Color.White.copy(alpha = 0.85f), maxLines = 2)
            Spacer(Modifier.height(8.dp))
            Box(Modifier.clip(CircleShape).background(Color.White.copy(alpha = 0.16f)).padding(horizontal = 10.dp, vertical = 4.dp)) {
                T("Toca para celebrar", 11, FontWeight.Bold, Color.White)
            }
        }
    }
}
