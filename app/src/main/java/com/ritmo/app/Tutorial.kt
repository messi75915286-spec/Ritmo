package com.ritmo.app

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import kotlin.math.cos
import kotlin.math.sin

private class Page(val title: String, val body: String, val art: @Composable () -> Unit)

/** Tutorial de bienvenida: 6 pasos con ilustraciones animadas. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun TutorialScreen(onFinish: () -> Unit) {
    val c = LocalR.current
    val pages = listOf(
        Page("Bienvenido a Ritmo", "Organiza tu día con alarmas que sí suenan y una rutina que da gusto cumplir.") { ArtLogo() },
        Page("Crea tu rutina", "Toca el botón + para añadir algo: ponle nombre, hora, tipo y los días en que se repite.") { ArtRoutine() },
        Page("Marca lo que cumples", "Toca el círculo de cada tarea para tacharla. Completa el día y suma a tu racha.") { ArtCheck() },
        Page("Sonidos a tu gusto", "Importa tus canciones. Usa uno para todas o uno distinto en cada alarma.") { ArtSound() },
        Page("Calendario y fechas", "Mira tu progreso del mes, anota cómo te fue cada día y guarda cumpleaños con cuenta regresiva.") { ArtCalendar() },
        Page("Hazla tuya", "Elige tu nombre y tu color. En Navidad, Halloween y tu cumpleaños, Ritmo se viste de fiesta.") { ArtPersonal() },
    )
    val state = rememberPagerState(pageCount = { pages.size })
    val scope = rememberCoroutineScope()
    val last = state.currentPage == pages.lastIndex

    Column(Modifier.fillMaxSize().background(c.bg).systemBarsPadding().padding(vertical = 12.dp)) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp), horizontalArrangement = Arrangement.End) {
            if (!last) T("Saltar", 14, FontWeight.Bold, c.muted,
                modifier = Modifier.clip(CircleShape).clickable(onClick = onFinish).padding(horizontal = 12.dp, vertical = 8.dp))
            else Spacer(Modifier.height(36.dp))
        }
        HorizontalPager(state, Modifier.weight(1f)) { i ->
            val p = pages[i]
            Column(
                Modifier.fillMaxSize().padding(horizontal = 28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Box(Modifier.fillMaxWidth().height(300.dp), contentAlignment = Alignment.Center) { p.art() }
                Spacer(Modifier.height(28.dp))
                T(p.title, 28, FontWeight.ExtraBold, spacing = -0.03f, align = TextAlign.Center)
                Spacer(Modifier.height(10.dp))
                T(p.body, 15, color = c.muted, align = TextAlign.Center)
            }
        }
        Row(Modifier.fillMaxWidth().padding(vertical = 16.dp), horizontalArrangement = Arrangement.Center) {
            repeat(pages.size) { i ->
                val sel = state.currentPage == i
                val w by animateDpAsState(if (sel) 26.dp else 8.dp, label = "dot")
                val col by animateColorAsState(if (sel) c.accent else c.toggleOff, label = "dotc")
                Box(Modifier.padding(horizontal = 4.dp).size(w, 8.dp).clip(CircleShape).background(col))
            }
        }
        Box(
            Modifier.padding(horizontal = 24.dp).fillMaxWidth().height(58.dp)
                .shadow(14.dp, RoundedCornerShape(20.dp), spotColor = c.accent)
                .clip(RoundedCornerShape(20.dp)).background(c.accent)
                .clickable {
                    if (last) onFinish() else scope.launch { state.animateScrollToPage(state.currentPage + 1) }
                },
            contentAlignment = Alignment.Center,
        ) { T(if (last) "¡Empezar!" else "Siguiente", 16, FontWeight.ExtraBold, Color.White) }
    }
}

@Composable
private fun loop(ms: Int, label: String): State<Float> =
    rememberInfiniteTransition(label = label).animateFloat(0f, 1f, infiniteRepeatable(tween(ms, easing = LinearEasing)), label = label)

@Composable
private fun ArtLogo() {
    val c = LocalR.current
    val t by loop(6000, "orbit")
    val pulse by rememberInfiniteTransition(label = "p").animateFloat(
        0.94f, 1.06f, infiniteRepeatable(tween(1200, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "p",
    )
    Box(contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(260.dp)) {
            val r = size.minDimension / 2.4f
            drawCircle(c.accentSoft, radius = r * 1.1f)
            listOf(c.accent, c.highlight, Color(0xFFFFB86B), Color(0xFF4CC38A)).forEachIndexed { i, col ->
                val a = (t + i / 4f) * 2f * Math.PI.toFloat()
                drawCircle(col, radius = 9.dp.toPx(), center = Offset(center.x + cos(a) * r * 1.25f, center.y + sin(a) * r * 1.25f))
            }
        }
        Box(
            Modifier.size(120.dp).scale(pulse).shadow(24.dp, RoundedCornerShape(38.dp), spotColor = c.accent)
                .clip(RoundedCornerShape(38.dp)).background(c.accent),
            contentAlignment = Alignment.Center,
        ) { Icon(Ic.snooze, null, tint = Color.White, modifier = Modifier.size(58.dp)) }
    }
}

@Composable
private fun ArtRoutine() {
    val c = LocalR.current
    val t by loop(4200, "rows")
    Column(Modifier.width(280.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        listOf(Triple(0, "Despertar", "06:30"), Triple(1, "Ejercicio", "07:00"), Triple(3, "Leer", "15:30")).forEachIndexed { i, (k, name, time) ->
            val show = ((t * 4f) - i).coerceIn(0f, 1f)
            Row(
                Modifier.alpha(show).offset(x = ((1f - show) * 60f).dp).fillMaxWidth().card(c, 20.dp).padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CategoryTile(k, 40.dp)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    T(name, 14, FontWeight.Bold)
                    T(time, 12, color = c.muted)
                }
                Toggle(true, name) {}
            }
        }
        val press = if (t > 0.82f) 0.88f else 1f
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            Box(
                Modifier.padding(top = 8.dp).size(58.dp).scale(press).clip(RoundedCornerShape(20.dp)).background(c.accent),
                contentAlignment = Alignment.Center,
            ) { Icon(Ic.plus, null, tint = Color.White, modifier = Modifier.size(26.dp)) }
        }
    }
}

@Composable
private fun ArtCheck() {
    val c = LocalR.current
    val t by loop(3600, "check")
    val p = (t * 1.4f).coerceIn(0f, 1f)
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(26.dp)) {
        Box(Modifier.size(150.dp), contentAlignment = Alignment.Center) {
            Canvas(Modifier.fillMaxSize()) {
                val sw = 14.dp.toPx()
                drawArc(c.toggleOff, 0f, 360f, false, Offset(sw / 2, sw / 2), Size(size.width - sw, size.height - sw), style = Stroke(sw))
                drawArc(c.accent, -90f, 360f * p, false, Offset(sw / 2, sw / 2), Size(size.width - sw, size.height - sw), style = Stroke(sw, cap = StrokeCap.Round))
            }
            T("${(p * 3).toInt()}/3", 30, FontWeight.ExtraBold)
        }
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            repeat(3) { i ->
                val done = p * 3f > i + 0.5f
                val sc by animateFloatAsState(if (done) 1f else 0.85f, spring(Spring.DampingRatioHighBouncy), label = "c$i")
                Box(
                    Modifier.size(38.dp).scale(sc).clip(CircleShape).background(if (done) c.accent else Color.Transparent)
                        .border(2.dp, if (done) c.accent else c.toggleOff, CircleShape),
                    contentAlignment = Alignment.Center,
                ) { if (done) Icon(Ic.check, null, tint = Color.White, modifier = Modifier.size(18.dp)) }
            }
        }
    }
}

@Composable
private fun ArtSound() {
    val c = LocalR.current
    val t by loop(1600, "eq")
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            Modifier.size(110.dp).clip(RoundedCornerShape(34.dp)).background(c.accentSoft),
            contentAlignment = Alignment.Center,
        ) { Icon(Ic.music, null, tint = c.accentInk, modifier = Modifier.size(52.dp)) }
        Spacer(Modifier.height(26.dp))
        Row(Modifier.height(70.dp), verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            repeat(13) { i ->
                val h = 0.25f + 0.75f * kotlin.math.abs(sin((t * 2f + i * 0.17f) * Math.PI.toFloat()))
                Box(Modifier.width(9.dp).fillMaxHeight(h).clip(CircleShape).background(if (i % 3 == 0) c.highlight else c.accent))
            }
        }
    }
}

@Composable
private fun ArtCalendar() {
    val c = LocalR.current
    val t by loop(5000, "cal")
    Column(Modifier.width(260.dp).card(c, 26.dp).padding(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            T("Diciembre", 16, FontWeight.ExtraBold, modifier = Modifier.weight(1f))
            Text("🎄", fontSize = 20.sp)
        }
        Spacer(Modifier.height(10.dp))
        for (r in 0 until 4) {
            Row(Modifier.fillMaxWidth().padding(vertical = 3.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                for (col in 0 until 7) {
                    val n = r * 7 + col
                    val lit = n < (t * 30f).toInt()
                    val special = n == 24
                    Box(
                        Modifier.size(28.dp).clip(CircleShape)
                            .background(if (lit && !special) c.accent else if (special) c.accentSoft else c.bg),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (special) Text("🎂", fontSize = 13.sp)
                        else T("${n + 1}", 11, FontWeight.Bold, if (lit) Color.White else c.muted)
                    }
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Moods.forEachIndexed { i, m -> Text(m, fontSize = if (i == ((t * 5).toInt() % 5)) 24.sp else 18.sp) }
        }
    }
}

@Composable
private fun ArtPersonal() {
    val c = LocalR.current
    val s = Repo.settings
    val wiggle by rememberInfiniteTransition(label = "w").animateFloat(
        -10f, 10f, infiniteRepeatable(tween(900, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "w",
    )
    Column(Modifier.width(290.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Row(horizontalArrangement = Arrangement.spacedBy(18.dp)) {
            listOf("🎄", "🎃", "🎂", "💘").forEachIndexed { i, e ->
                Text(e, fontSize = 34.sp, modifier = Modifier.rotate(if (i % 2 == 0) wiggle else -wiggle))
            }
        }
        Spacer(Modifier.height(22.dp))
        BasicTextField(
            value = s.userName, onValueChange = { Repo.updateSettings(Repo.settings.copy(userName = it.take(20))) },
            singleLine = true,
            textStyle = TextStyle(fontFamily = Manrope, fontSize = 17.sp, fontWeight = FontWeight.Bold, color = c.text, textAlign = TextAlign.Center),
            cursorBrush = SolidColor(c.accentInk),
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
            modifier = Modifier.fillMaxWidth().height(56.dp).card(c, 18.dp),
            decorationBox = { inner ->
                Box(Modifier.fillMaxSize().padding(horizontal = 16.dp), contentAlignment = Alignment.Center) {
                    if (s.userName.isEmpty()) T("¿Cómo te llamas?", 17, FontWeight.Bold, c.muted)
                    inner()
                }
            },
        )
        Spacer(Modifier.height(16.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Accents.forEachIndexed { i, p ->
                val sel = i == s.accent
                val sc by animateFloatAsState(if (sel) 1.2f else 1f, spring(Spring.DampingRatioMediumBouncy), label = "a$i")
                Box(
                    Modifier.size(34.dp).scale(sc).clip(CircleShape).background(p.accent)
                        .clickable { Repo.updateSettings(Repo.settings.copy(accent = i)) },
                    contentAlignment = Alignment.Center,
                ) { if (sel) Icon(Ic.check, null, tint = Color.White, modifier = Modifier.size(14.dp)) }
            }
        }
    }
}
