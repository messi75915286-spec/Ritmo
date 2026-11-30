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
import androidx.compose.foundation.border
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.animation.core.*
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
import java.time.temporal.TemporalAdjusters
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

enum class Tab { Hoy, Calendario, Sonidos, Ajustes, Rutinas, Fechas }

val Es: Locale = Locale("es")

@Composable
fun RitmoApp() {
    val dark = when (Repo.settings.theme) {
        1 -> false
        2 -> true
        else -> isSystemInDarkTheme()
    }
    val today = rememberNow().toLocalDate()
    val season = Season.current(today)
    val barsDark = season?.colors?.dark ?: dark
    val view = LocalView.current
    SideEffect {
        val w = (view.context as Activity).window
        WindowCompat.getInsetsController(w, view).apply {
            isAppearanceLightStatusBars = !barsDark
            isAppearanceLightNavigationBars = !barsDark
        }
    }
    RitmoTheme(dark, Repo.settings.accent, season) {
      CompositionLocalProvider(LocalSeasonTop provides if (season != null) 46.dp else 0.dp) {
        val c = LocalR.current
        var tab by rememberSaveable { mutableStateOf(Tab.Hoy) }
        var editing by remember { mutableStateOf<Alarm?>(null) }
        // Editor de fechas: null = cerrado; Pair(fecha o null si es nueva, día sugerido)
        var dateEdit by remember { mutableStateOf<Pair<SpecialDate?, LocalDate?>?>(null) }
        var burst by remember { mutableIntStateOf(0) }
        val openDate: (SpecialDate?) -> Unit = { dateEdit = it to null }

        Box(Modifier.fillMaxSize().background(c.bg)) {
            if (season != null) SeasonBackdrop(season)
            when (tab) {
                Tab.Hoy -> HomeScreen(
                    season = season, onCelebrate = { burst++ },
                    onEdit = { editing = it }, onSeeAll = { tab = Tab.Rutinas },
                    onOpenDate = openDate, onSeeDates = { tab = Tab.Fechas },
                )
                Tab.Calendario -> CalendarScreen(
                    onEdit = { editing = it }, onAdd = { editing = Alarm.new(it) },
                    onOpenDate = openDate, onAddDate = { dateEdit = null to it },
                )
                Tab.Rutinas -> RoutinesScreen(onEdit = { editing = it }, onBack = { tab = Tab.Hoy })
                Tab.Fechas -> DatesScreen(onOpen = openDate, onBack = { tab = Tab.Hoy })
                Tab.Sonidos -> SoundsScreen()
                Tab.Ajustes -> SettingsScreen(onTutorial = {
                    Repo.updateSettings(Repo.settings.copy(tutorialSeen = false))
                })
            }
            if (season != null) FestiveLayer(season, burst)
            FloatingNav(
                tab, onTab = { tab = it }, onAdd = { editing = Alarm.new() },
                Modifier.align(Alignment.BottomCenter), season,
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
            AnimatedVisibility(visible = !Repo.settings.tutorialSeen, enter = fadeIn(), exit = fadeOut()) {
                TutorialScreen(onFinish = { Repo.updateSettings(Repo.settings.copy(tutorialSeen = true)) })
            }
        }
        dateEdit?.let { (d, preset) -> DateEditorDialog(d, preset, onClose = { dateEdit = null }) }
        BackHandler(enabled = editing != null) { editing = null }
        BackHandler(enabled = editing == null && tab != Tab.Hoy) { tab = Tab.Hoy }
      }
    }
}

// ---------- Navegación flotante ----------

@Composable
fun FloatingNav(tab: Tab, onTab: (Tab) -> Unit, onAdd: () -> Unit, modifier: Modifier = Modifier, season: Season? = null) {
    val c = LocalR.current
    Box(modifier.navigationBarsPadding().padding(start = 20.dp, end = 20.dp, bottom = 16.dp)) {
        Row(
            Modifier
                .fillMaxWidth()
                .height(72.dp)
                .shadow(18.dp, RoundedCornerShape(26.dp), spotColor = Color(0x331C1B22))
                .clip(RoundedCornerShape(26.dp))
                .background(c.card)
                .drawBehind { if (season != null) drawNavStripe(season) }
                .padding(horizontal = 8.dp),
            horizontalArrangement = Arrangement.SpaceAround,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            NavItem(Ic.home, "Hoy", tab == Tab.Hoy || tab == Tab.Rutinas || tab == Tab.Fechas) { onTab(Tab.Hoy) }
            NavItem(Ic.calendar, "Calendario", tab == Tab.Calendario) { onTab(Tab.Calendario) }
            Spacer(Modifier.width(58.dp))
            NavItem(Ic.music, "Sonidos", tab == Tab.Sonidos) { onTab(Tab.Sonidos) }
            NavItem(Ic.sliders, "Ajustes", tab == Tab.Ajustes) { onTab(Tab.Ajustes) }
        }
        if (season == null) {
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
        } else {
            val bounce by rememberInfiniteTransition(label = "fab").animateFloat(
                -2f, 2f, infiniteRepeatable(tween(1100, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "fab",
            )
            Box(
                Modifier
                    .align(Alignment.TopCenter)
                    .offset(y = (-26 + bounce).dp)
                    .size(66.dp)
                    .clip(CircleShape)
                    .clickable(onClickLabel = "Nueva alarma") { onAdd() }
                    .drawBehind { drawFestiveFab(season) },
                contentAlignment = Alignment.Center,
            ) {
                Icon(Ic.plus, "Nueva alarma", tint = Color.White, modifier = Modifier.size(26.dp).offset(y = 3.dp))
            }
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

fun untilText(now: LocalDateTime, t: LocalDateTime?): String {
    if (t == null) return "ya pasó"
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

fun weekStart(day: LocalDate): LocalDate =
    if (Repo.settings.weekStartsSunday) day.with(TemporalAdjusters.previousOrSame(DayOfWeek.SUNDAY))
    else day.with(DayOfWeek.MONDAY)

@Composable
fun HomeScreen(
    season: Season?, onCelebrate: () -> Unit,
    onEdit: (Alarm) -> Unit, onSeeAll: () -> Unit,
    onOpenDate: (SpecialDate?) -> Unit, onSeeDates: () -> Unit,
) {
    val c = LocalR.current
    val now = rememberNow()
    val today = now.toLocalDate()
    var selected by remember { mutableStateOf(today) }
    val first = weekStart(today)

    val todayStats = Repo.statsOn(today)
    val shown = Repo.alarmsOn(selected)
    val next = Repo.alarms.filter { it.enabled }
        .mapNotNull { a -> Scheduler.nextTrigger(a, now)?.let { a to it } }
        .minByOrNull { it.second }
    val streak = Repo.streak(today)
    val name = Repo.settings.userName.trim()

    Box(Modifier.fillMaxSize()) {
        if (season == null) Box(
            Modifier.offset(x = 210.dp, y = (-120).dp).size(280.dp).clip(CircleShape).background(c.blob.copy(alpha = 0.8f)),
        )
        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 130.dp),
        ) {
            item {
                val greet = when (now.hour) { in 5..11 -> "Buenos días"; in 12..18 -> "Buenas tardes"; else -> "Buenas noches" }
                val date = today.format(DateTimeFormatter.ofPattern("EEEE, d 'de' MMMM", Es)).replaceFirstChar { it.uppercase() }
                Row(
                    Modifier.statusBarsPadding().padding(top = LocalSeasonTop.current).padding(start = 24.dp, end = 24.dp, top = 28.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        T(date, 13, FontWeight.SemiBold, c.muted, spacing = 0.02f)
                        Spacer(Modifier.height(4.dp))
                        T(if (name.isEmpty()) greet else "$greet, $name", 28, FontWeight.ExtraBold, spacing = -0.03f, maxLines = 2)
                    }
                    Row(
                        Modifier.clip(CircleShape).background(c.card).padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Ic.flame, "Racha", tint = if (streak > 0) Color(0xFFE8833A) else c.muted, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        T("$streak", 15, FontWeight.ExtraBold)
                    }
                }
            }
            if (season != null) item {
                FestiveBanner(season, today, onCelebrate, Modifier.padding(start = 20.dp, end = 20.dp, top = 20.dp))
            }
            item { HeroCard(todayStats, next, now, season) }
            item { UpcomingDatesRow(today, onOpen = onOpenDate, onSeeAll = onSeeDates) }
            item {
                Row(
                    Modifier.padding(start = 20.dp, end = 20.dp, top = 22.dp).fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    for (i in 0..6) {
                        val d = first.plusDays(i.toLong())
                        val sel = d == selected
                        val s = Repo.statsOn(d)
                        Column(
                            Modifier
                                .weight(1f)
                                .height(70.dp)
                                .then(if (sel && !c.dark) Modifier.shadow(10.dp, RoundedCornerShape(18.dp)) else Modifier)
                                .clip(RoundedCornerShape(18.dp))
                                .background(if (sel) (if (c.dark) c.highlight else c.text) else c.card)
                                .clickable { selected = d },
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                        ) {
                            val fg = if (sel) (if (c.dark) Color(0xFF121118) else Color.White) else c.text
                            val letter = d.format(DateTimeFormatter.ofPattern("EEEEE", Es)).uppercase()
                            T(letter, 11, FontWeight.SemiBold, fg.copy(alpha = 0.7f))
                            Spacer(Modifier.height(3.dp))
                            T(d.dayOfMonth.toString(), 16, FontWeight.ExtraBold, fg)
                            Spacer(Modifier.height(4.dp))
                            val dot = when {
                                d.isAfter(today) || s.total == 0 -> Color.Transparent
                                s.complete -> if (sel) fg else c.accentInk
                                else -> fg.copy(alpha = 0.3f)
                            }
                            Box(Modifier.size(5.dp).clip(CircleShape).background(dot))
                        }
                    }
                }
            }
            item {
                val label = if (selected == today) "Tu rutina de hoy"
                else "Rutina del " + selected.format(DateTimeFormatter.ofPattern("EEEE d", Es))
                Row(
                    Modifier.padding(start = 24.dp, end = 24.dp, top = 28.dp, bottom = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    T(label, 19, FontWeight.ExtraBold, spacing = -0.02f, modifier = Modifier.weight(1f))
                    T("Ver todas", 13, FontWeight.Bold, c.accentInk,
                        modifier = Modifier.clip(CircleShape).clickable(onClick = onSeeAll).padding(horizontal = 8.dp, vertical = 6.dp))
                }
            }
            if (shown.isEmpty()) {
                item { EmptyState("Nada programado para este día", "Toca + para añadir algo a tu rutina") }
            }
            items(shown, key = { it.id }) { a ->
                AlarmRow(
                    a, day = selected, highlight = next?.first?.id == a.id && selected == today,
                    onClick = { onEdit(a) },
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 5.dp),
                )
            }
        }
    }
}

@Composable
private fun HeroCard(stats: DayStats, next: Pair<Alarm, LocalDateTime>?, now: LocalDateTime, season: Season? = null) {
    val c = LocalR.current
    val p by androidx.compose.animation.core.animateFloatAsState(stats.ratio, label = "anillo")
    Row(
        Modifier
            .padding(start = 20.dp, end = 20.dp, top = 22.dp)
            .fillMaxWidth()
            .shadow(20.dp, RoundedCornerShape(28.dp), spotColor = Color(0x551C1B22))
            .clip(RoundedCornerShape(28.dp))
            .then(
                if (season != null) Modifier.background(androidx.compose.ui.graphics.Brush.linearGradient(season.gradient))
                    .drawBehind {
                        drawCircle(Color.White.copy(alpha = 0.06f), size.height * 0.8f, Offset(size.width * 0.98f, size.height * 0.1f))
                        drawSeasonHero(season, Offset(size.width - 34.dp.toPx(), size.height - 30.dp.toPx()), 22.dp.toPx())
                    }
                else Modifier.background(c.hero),
            )
            .padding(22.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        Box(Modifier.size(92.dp), contentAlignment = Alignment.Center) {
            Canvas(Modifier.fillMaxSize()) {
                val sw = 9.dp.toPx()
                val tl = Offset(sw / 2, sw / 2)
                val sz = Size(size.width - sw, size.height - sw)
                drawArc(c.heroTrack, 0f, 360f, false, tl, sz, style = Stroke(sw))
                if (p > 0f) drawArc(c.highlight, -90f, 360f * p, false, tl, sz, style = Stroke(sw, cap = StrokeCap.Round))
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                T("${stats.done}/${stats.total}", 24, FontWeight.ExtraBold, c.heroText, spacing = -0.02f)
                T(if (stats.complete) "¡listo!" else "hechas", 11, FontWeight.SemiBold, c.heroMuted)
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

fun daysText(a: Alarm): String = when {
    a.days.isEmpty() && a.date != null ->
        LocalDate.ofEpochDay(a.date).format(DateTimeFormatter.ofPattern("EEE d 'de' MMM", Es))
    a.days.isEmpty() -> "Una vez"
    else -> daysText(a.days)
}

fun daysText(days: Set<Int>): String = when {
    days.isEmpty() -> "Solo una fecha"
    days.size == 7 -> "Todos los días"
    days == setOf(1, 2, 3, 4, 5) -> "Lunes a viernes"
    days == setOf(6, 7) -> "Fines de semana"
    else -> days.sorted().joinToString(" ") { listOf("L", "M", "X", "J", "V", "S", "D")[it - 1] }
}

/**
 * Fila de una alarma. Si [day] es hoy o un día pasado, el botón de la derecha marca la tarea como hecha;
 * si es futuro (o null) muestra el interruptor para activarla.
 */
@Composable
fun AlarmRow(
    a: Alarm, day: LocalDate?, highlight: Boolean, onClick: () -> Unit,
    modifier: Modifier = Modifier, subtitle: String? = null,
) {
    val c = LocalR.current
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val shape = RoundedCornerShape(22.dp)
    val checkable = day != null && !day.isAfter(LocalDate.now())
    val done = day != null && a.isDoneOn(day)
    Row(
        modifier
            .fillMaxWidth()
            .then(
                if (highlight) Modifier.shadow(14.dp, shape, spotColor = c.accent)
                    .background(c.highlight, shape).padding(2.dp)
                else Modifier,
            )
            .card(c, if (highlight) 20.dp else 22.dp, elevated = !highlight)
            .clickable(onClick = onClick)
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Box(Modifier.alpha(if (done) 0.5f else 1f)) { CategoryTile(a.category) }
        Column(Modifier.weight(1f).alpha(if (done) 0.55f else 1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            T(
                a.title.ifBlank { "Alarma" }, 15, FontWeight.Bold, maxLines = 1,
                decoration = if (done) TextDecoration.LineThrough else null,
            )
            val sub = subtitle ?: buildString {
                append(a.timeText)
                if (!a.enabled) append(" · Apagada")
                else append(" · ").append(a.soundName ?: "Sonido general")
            }
            T(sub, 12, color = c.muted, maxLines = 1)
            if (a.note.isNotBlank()) T(a.note, 12, color = c.muted, maxLines = 1)
        }
        if (checkable && day != null) {
            val bg by androidx.compose.animation.animateColorAsState(if (done) c.accent else Color.Transparent, label = "check")
            Box(
                Modifier.size(32.dp).clip(CircleShape).background(bg)
                    .border(2.dp, if (done) c.accent else c.toggleOff, CircleShape)
                    .clickable(onClickLabel = if (done) "Desmarcar" else "Marcar como hecha") { Repo.setDone(a.id, !done, day) },
                contentAlignment = Alignment.Center,
            ) { if (done) Icon(Ic.check, "Hecha", tint = Color.White, modifier = Modifier.size(16.dp)) }
        } else {
            Toggle(a.enabled, "Activar ${a.title}") { on -> Repo.upsert(ctx, a.copy(enabled = on)) }
        }
    }
}

// ---------- Rutinas (todas) ----------

@Composable
fun RoutinesScreen(onEdit: (Alarm) -> Unit, onBack: () -> Unit) {
    val c = LocalR.current
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 130.dp)) {
        item {
            Row(
                Modifier.statusBarsPadding().padding(top = LocalSeasonTop.current).padding(start = 20.dp, end = 24.dp, top = 20.dp, bottom = 18.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconSquare(Ic.back, "Volver", onBack)
                Spacer(Modifier.width(14.dp))
                Column {
                    T("Todas tus rutinas", 24, FontWeight.ExtraBold, spacing = -0.03f)
                    T("${Repo.alarms.count { it.enabled }} activas de ${Repo.alarms.size}", 13, color = c.muted)
                }
            }
        }
        if (Repo.alarms.isEmpty()) item { EmptyState("Aún no tienes alarmas", "Toca + para crear la primera") }
        items(Repo.alarms, key = { it.id }) { a ->
            AlarmRow(
                a, day = null, highlight = false, onClick = { onEdit(a) },
                subtitle = "${a.timeText} · ${daysText(a)}",
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 5.dp),
            )
        }
    }
}
