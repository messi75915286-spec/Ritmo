package com.ritmo.app

import android.Manifest
import android.app.Activity
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import kotlinx.coroutines.delay
import java.time.DayOfWeek
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        Repo.init(this)
        Scheduler.rescheduleAll(this)
        if (Build.VERSION.SDK_INT >= 33 &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 1)
        }
        setContent { RitmoApp() }
    }
}

enum class Tab { Hoy, Rutinas, Sonidos, Ajustes }

val Es: Locale = Locale("es")

@Composable
fun RitmoApp() {
    val dark = when (Repo.settings.theme) {
        1 -> false
        2 -> true
        else -> isSystemInDarkTheme()
    }
    val view = LocalView.current
    SideEffect {
        val w = (view.context as Activity).window
        WindowCompat.getInsetsController(w, view).apply {
            isAppearanceLightStatusBars = !dark
            isAppearanceLightNavigationBars = !dark
        }
    }
    RitmoTheme(dark) {
        val c = LocalR.current
        var tab by rememberSaveable { mutableStateOf(Tab.Hoy) }
        var editing by remember { mutableStateOf<Alarm?>(null) }

        Box(Modifier.fillMaxSize().background(c.bg)) {
            when (tab) {
                Tab.Hoy -> HomeScreen(onEdit = { editing = it })
                Tab.Rutinas -> RoutinesScreen(onEdit = { editing = it })
                Tab.Sonidos -> SoundsScreen()
                Tab.Ajustes -> SettingsScreen()
            }
            FloatingNav(
                tab, onTab = { tab = it }, onAdd = { editing = Alarm.new() },
                Modifier.align(Alignment.BottomCenter),
            )
            AnimatedVisibility(
                visible = editing != null,
                enter = slideInVertically { it / 6 } + fadeIn(),
                exit = slideOutVertically { it / 6 } + fadeOut(),
            ) {
                var last by remember { mutableStateOf(editing) }
                if (editing != null) last = editing
                last?.let { EditorScreen(it, onClose = { editing = null }) }
            }
        }
        BackHandler(enabled = editing != null) { editing = null }
    }
}

// ---------- Navegación flotante ----------

@Composable
fun FloatingNav(tab: Tab, onTab: (Tab) -> Unit, onAdd: () -> Unit, modifier: Modifier = Modifier) {
    val c = LocalR.current
    Box(modifier.navigationBarsPadding().padding(start = 20.dp, end = 20.dp, bottom = 16.dp)) {
        Row(
            Modifier
                .fillMaxWidth()
                .height(72.dp)
                .shadow(18.dp, RoundedCornerShape(26.dp), spotColor = Color(0x331C1B22))
                .clip(RoundedCornerShape(26.dp))
                .background(c.card)
                .padding(horizontal = 8.dp),
            horizontalArrangement = Arrangement.SpaceAround,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            NavItem(Ic.home, "Hoy", tab == Tab.Hoy) { onTab(Tab.Hoy) }
            NavItem(Ic.list, "Rutinas", tab == Tab.Rutinas) { onTab(Tab.Rutinas) }
            Spacer(Modifier.width(58.dp))
            NavItem(Ic.music, "Sonidos", tab == Tab.Sonidos) { onTab(Tab.Sonidos) }
            NavItem(Ic.sliders, "Ajustes", tab == Tab.Ajustes) { onTab(Tab.Ajustes) }
        }
        Box(
            Modifier
                .align(Alignment.TopCenter)
                .offset(y = (-22).dp)
                .size(58.dp)
                .shadow(14.dp, RoundedCornerShape(20.dp), spotColor = c.accent)
                .clip(RoundedCornerShape(20.dp))
                .background(c.accent)
                .clickable(onClickLabel = "Nueva alarma") { onAdd() },
            contentAlignment = Alignment.Center,
        ) {
            Icon(Ic.plus, "Nueva alarma", tint = Color.White, modifier = Modifier.size(26.dp))
        }
    }
}

@Composable
private fun NavItem(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, selected: Boolean, onClick: () -> Unit) {
    val c = LocalR.current
    Box(
        Modifier
            .size(48.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(if (selected) c.accentSoft else Color.Transparent)
            .clickable(onClickLabel = label, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, label, tint = if (selected) c.accentInk else c.navIcon, modifier = Modifier.size(22.dp))
    }
}

// ---------- Hoy ----------

fun untilText(now: LocalDateTime, t: LocalDateTime): String {
    val m = Duration.between(now, t).toMinutes().coerceAtLeast(0)
    val d = m / 1440
    val h = (m % 1440) / 60
    val min = m % 60
    return when {
        d > 0 -> "en $d d $h h"
        h > 0 -> "en $h h $min min"
        else -> "en $min min"
    }
}

@Composable
fun rememberNow(): LocalDateTime {
    var now by remember { mutableStateOf(LocalDateTime.now()) }
    LaunchedEffect(Unit) {
        while (true) { delay(15_000); now = LocalDateTime.now() }
    }
    return now
}

@Composable
fun HomeScreen(onEdit: (Alarm) -> Unit) {
    val c = LocalR.current
    val now = rememberNow()
    val today = now.toLocalDate()
    var selected by remember { mutableStateOf(today) }
    val monday = today.with(DayOfWeek.MONDAY)

    val alarms = Repo.alarms
    val todays = alarms.filter { it.days.isEmpty() || today.dayOfWeek.value in it.days }
    val doneCount = todays.count { it.isDoneOn(today) }
    val shown = alarms.filter { it.days.isEmpty() || selected.dayOfWeek.value in it.days }
    val next = alarms.filter { it.enabled }
        .map { it to Scheduler.nextTrigger(it, now) }
        .minByOrNull { it.second }

    Box(Modifier.fillMaxSize()) {
        Box(
            Modifier.offset(x = 210.dp, y = (-120).dp).size(280.dp).clip(CircleShape).background(c.blob.copy(alpha = 0.8f)),
        )
        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 130.dp),
        ) {
            item {
                val greet = when (now.hour) { in 5..11 -> "Buenos días"; in 12..18 -> "Buenas tardes"; else -> "Buenas noches" }
                val date = today.format(DateTimeFormatter.ofPattern("EEEE, d 'de' MMMM", Es)).replaceFirstChar { it.uppercase() }
                Column(Modifier.statusBarsPadding().padding(start = 24.dp, end = 24.dp, top = 28.dp)) {
                    T(date, 13, FontWeight.SemiBold, c.muted, spacing = 0.02f)
                    Spacer(Modifier.height(4.dp))
                    T(greet, 30, FontWeight.ExtraBold, spacing = -0.03f)
                }
            }
            item { HeroCard(todays.size, doneCount, next, now) }
            item {
                Row(
                    Modifier.padding(start = 20.dp, end = 20.dp, top = 22.dp).fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    val letters = listOf("L", "M", "M", "J", "V", "S", "D")
                    for (i in 0..6) {
                        val d = monday.plusDays(i.toLong())
                        val sel = d == selected
                        Column(
                            Modifier
                                .weight(1f)
                                .height(64.dp)
                                .then(if (sel && !c.dark) Modifier.shadow(10.dp, RoundedCornerShape(18.dp)) else Modifier)
                                .clip(RoundedCornerShape(18.dp))
                                .background(if (sel) (if (c.dark) Color(0xFF8E8BFF) else c.text) else c.card)
                                .clickable { selected = d },
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                        ) {
                            val fg = if (sel) (if (c.dark) Color(0xFF121118) else Color.White) else c.text
                            T(letters[i], 11, FontWeight.SemiBold, fg.copy(alpha = 0.7f))
                            Spacer(Modifier.height(4.dp))
                            T(d.dayOfMonth.toString(), 16, FontWeight.ExtraBold, fg)
                        }
                    }
                }
            }
            item {
                val label = if (selected == today) "Tu rutina de hoy"
                else "Rutina del " + selected.format(DateTimeFormatter.ofPattern("EEEE d", Es))
                T(label, 19, FontWeight.ExtraBold, spacing = -0.02f,
                    modifier = Modifier.padding(start = 24.dp, end = 24.dp, top = 28.dp, bottom = 12.dp))
            }
            if (shown.isEmpty()) {
                item { EmptyState("Nada programado para este día", "Toca + para añadir algo a tu rutina") }
            }
            items(shown, key = { it.id }) { a ->
                val isNext = next?.first?.id == a.id && selected == today
                AlarmRow(
                    a, showDone = selected == today && a.isDoneOn(today), highlight = isNext,
                    onClick = { onEdit(a) },
                    onDone = { Repo.setDone(a.id, !a.isDoneOn(today)) },
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 5.dp),
                )
            }
        }
    }
}

@Composable
private fun HeroCard(total: Int, done: Int, next: Pair<Alarm, LocalDateTime>?, now: LocalDateTime) {
    val c = LocalR.current
    Row(
        Modifier
            .padding(start = 20.dp, end = 20.dp, top = 24.dp)
            .fillMaxWidth()
            .shadow(20.dp, RoundedCornerShape(28.dp), spotColor = Color(0x551C1B22))
            .clip(RoundedCornerShape(28.dp))
            .background(c.hero)
            .padding(22.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        Box(Modifier.size(92.dp), contentAlignment = Alignment.Center) {
            val p = if (total == 0) 0f else done.toFloat() / total
            Canvas(Modifier.fillMaxSize()) {
                val sw = 9.dp.toPx()
                val tl = Offset(sw / 2, sw / 2)
                val sz = Size(size.width - sw, size.height - sw)
                drawArc(c.heroTrack, 0f, 360f, false, tl, sz, style = Stroke(sw))
                if (p > 0f) drawArc(c.highlight, -90f, 360f * p, false, tl, sz, style = Stroke(sw, cap = StrokeCap.Round))
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                T("$done/$total", 24, FontWeight.ExtraBold, c.heroText, spacing = -0.02f)
                T("hechas", 11, FontWeight.SemiBold, c.heroMuted)
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            T("PRÓXIMA ALARMA", 12, FontWeight.Bold, c.highlight, spacing = 0.08f)
            if (next == null) {
                T("Sin alarmas activas", 19, FontWeight.Bold, c.heroText)
                T("Activa una o toca + para crear", 13, color = c.heroMuted)
            } else {
                val (a, t) = next
                T(a.title.ifBlank { "Alarma" }, 20, FontWeight.Bold, c.heroText, maxLines = 2, spacing = -0.02f)
                T("${a.timeText} · ${untilText(now, t)}", 13, color = c.heroMuted)
                Row(
                    Modifier.padding(top = 4.dp).clip(CircleShape).background(c.heroChip).padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Ic.music, null, tint = c.highlight, modifier = Modifier.size(13.dp))
                    Spacer(Modifier.width(6.dp))
                    T(a.soundName ?: Repo.generalName(), 12, color = Color(0xFFE4E2EE), maxLines = 1)
                }
            }
        }
    }
}

@Composable
fun EmptyState(title: String, sub: String) {
    val c = LocalR.current
    Column(
        Modifier.fillMaxWidth().padding(horizontal = 20.dp).card(c, elevated = false).padding(28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        T(title, 15, FontWeight.Bold)
        Spacer(Modifier.height(4.dp))
        T(sub, 13, color = c.muted)
    }
}

fun daysText(days: Set<Int>): String = when {
    days.isEmpty() -> "Una vez"
    days.size == 7 -> "Todos los días"
    days == setOf(1, 2, 3, 4, 5) -> "Lunes a viernes"
    days == setOf(6, 7) -> "Fines de semana"
    else -> days.sorted().joinToString(" ") { listOf("L", "M", "X", "J", "V", "S", "D")[it - 1] }
}

@Composable
fun AlarmRow(
    a: Alarm, showDone: Boolean, highlight: Boolean, onClick: () -> Unit, onDone: () -> Unit,
    modifier: Modifier = Modifier, subtitle: String? = null,
) {
    val c = LocalR.current
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val shape = RoundedCornerShape(22.dp)
    Row(
        modifier
            .fillMaxWidth()
            .then(
                if (highlight) Modifier.shadow(14.dp, shape, spotColor = Color(0x555B5BD6))
                    .background(c.highlight, shape).padding(2.dp)
                else Modifier,
            )
            .card(c, if (highlight) 20.dp else 22.dp, elevated = !highlight)
            .clickable(onClick = onClick)
            .alpha(if (showDone) 0.55f else if (!a.enabled) 0.8f else 1f)
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        CategoryTile(a.category)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            T(
                a.title.ifBlank { "Alarma" }, 15, FontWeight.Bold, maxLines = 1,
                decoration = if (showDone) TextDecoration.LineThrough else null,
            )
            T(subtitle ?: "${a.timeText} · ${a.soundName ?: "Sonido general"}", 12, color = c.muted, maxLines = 1)
        }
        if (showDone) {
            Box(
                Modifier.size(28.dp).clip(CircleShape).background(if (c.dark) c.hero else c.text).clickable(onClickLabel = "Desmarcar") { onDone() },
                contentAlignment = Alignment.Center,
            ) { Icon(Ic.check, "Hecha", tint = Color.White, modifier = Modifier.size(14.dp)) }
        } else {
            Toggle(a.enabled, "Activar ${a.title}") { on -> Repo.upsert(ctx, a.copy(enabled = on)) }
        }
    }
}

// ---------- Rutinas (todas) ----------

@Composable
fun RoutinesScreen(onEdit: (Alarm) -> Unit) {
    val c = LocalR.current
    val today = LocalDate.now()
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 130.dp)) {
        item {
            Column(Modifier.statusBarsPadding().padding(start = 24.dp, end = 24.dp, top = 28.dp, bottom = 18.dp)) {
                T("Rutinas", 30, FontWeight.ExtraBold, spacing = -0.03f)
                Spacer(Modifier.height(4.dp))
                T("${Repo.alarms.count { it.enabled }} activas de ${Repo.alarms.size}", 14, color = c.muted)
            }
        }
        if (Repo.alarms.isEmpty()) item { EmptyState("Aún no tienes alarmas", "Toca + para crear la primera") }
        items(Repo.alarms, key = { it.id }) { a ->
            AlarmRow(
                a, showDone = false, highlight = false,
                onClick = { onEdit(a) }, onDone = {},
                subtitle = "${a.timeText} · ${daysText(a.days)}",
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 5.dp),
            )
        }
    }
}
