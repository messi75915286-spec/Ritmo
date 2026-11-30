package com.ritmo.app

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter

@Composable
fun CalendarScreen(
    onEdit: (Alarm) -> Unit, onAdd: (LocalDate) -> Unit,
    onOpenDate: (SpecialDate) -> Unit, onAddDate: (LocalDate) -> Unit,
) {
    val c = LocalR.current
    val today = rememberNow().toLocalDate()
    var month by remember { mutableStateOf(YearMonth.from(today)) }
    var selected by remember { mutableStateOf(today) }
    val sundayFirst = Repo.settings.weekStartsSunday

    // Estadísticas del mes visible (hasta hoy)
    var perfect = 0
    var done = 0
    var total = 0
    for (d in 1..month.lengthOfMonth()) {
        val day = month.atDay(d)
        if (day.isAfter(today)) break
        val s = Repo.statsOn(day)
        done += s.done; total += s.total
        if (s.complete) perfect++
    }
    val monthPct = if (total == 0) 0 else done * 100 / total

    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 130.dp)) {
        item {
            Column(Modifier.statusBarsPadding().padding(top = LocalSeasonTop.current).padding(start = 24.dp, end = 24.dp, top = 28.dp)) {
                T("Calendario", 30, FontWeight.ExtraBold, spacing = -0.03f)
                Spacer(Modifier.height(4.dp))
                T("Desliza para cambiar de mes", 14, color = c.muted)
            }
        }

        // Tarjetas de progreso
        item {
            Row(
                Modifier.padding(start = 20.dp, end = 20.dp, top = 20.dp).fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                StatCard(Ic.flame, "${Repo.streak(today)}", "días de racha", Modifier.weight(1f), hero = true)
                StatCard(Ic.check, "$monthPct%", "del mes hecho", Modifier.weight(1f))
                StatCard(Ic.trophy, "$perfect", "días perfectos", Modifier.weight(1f))
            }
        }

        // Mes
        item {
            Column(
                Modifier.padding(start = 20.dp, end = 20.dp, top = 16.dp).fillMaxWidth().card(c, 28.dp)
                    .pointerInput(Unit) {
                        var drag = 0f
                        detectHorizontalDragGestures(
                            onDragEnd = {
                                if (drag < -90f) month = month.plusMonths(1)
                                else if (drag > 90f) month = month.minusMonths(1)
                                drag = 0f
                            },
                            onDragCancel = { drag = 0f },
                        ) { _, dx -> drag += dx }
                    }
                    .padding(16.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    RoundIcon(Ic.back, "Mes anterior") { month = month.minusMonths(1) }
                    T(
                        month.format(DateTimeFormatter.ofPattern("MMMM yyyy", Es)).replaceFirstChar { it.uppercase() },
                        18, FontWeight.ExtraBold, modifier = Modifier.weight(1f),
                        align = androidx.compose.ui.text.style.TextAlign.Center,
                    )
                    RoundIcon(Ic.chevron, "Mes siguiente") { month = month.plusMonths(1) }
                }
                if (month != YearMonth.from(today) || selected != today) {
                    Box(Modifier.fillMaxWidth().padding(top = 8.dp), contentAlignment = Alignment.Center) {
                        Box(
                            Modifier.clip(CircleShape).background(c.accentSoft)
                                .clickable { month = YearMonth.from(today); selected = today }
                                .padding(horizontal = 14.dp, vertical = 6.dp),
                        ) { T("Volver a hoy", 12, FontWeight.Bold, c.accentInk) }
                    }
                }
                Spacer(Modifier.height(14.dp))
                val labels = if (sundayFirst) listOf("D", "L", "M", "X", "J", "V", "S") else listOf("L", "M", "X", "J", "V", "S", "D")
                Row(Modifier.fillMaxWidth()) {
                    labels.forEach { T(it, 12, FontWeight.Bold, c.muted, modifier = Modifier.weight(1f), align = androidx.compose.ui.text.style.TextAlign.Center) }
                }
                Spacer(Modifier.height(6.dp))
                AnimatedContent(
                    targetState = month,
                    transitionSpec = {
                        if (targetState > initialState) {
                            (slideInHorizontally { it / 3 } + fadeIn()) togetherWith (slideOutHorizontally { -it / 3 } + fadeOut())
                        } else {
                            (slideInHorizontally { -it / 3 } + fadeIn()) togetherWith (slideOutHorizontally { it / 3 } + fadeOut())
                        }
                    },
                    label = "mes",
                ) { m ->
                    MonthGrid(m, today, selected, sundayFirst) { selected = it; if (YearMonth.from(it) != m) month = YearMonth.from(it) }
                }
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Legend(c.accent, "Completo")
                    Legend(c.accent.copy(alpha = 0.35f), "A medias")
                    Legend(c.toggleOff, "Pendiente")
                }
            }
        }

        // Día elegido
        item {
            val s = Repo.statsOn(selected)
            val title = when (selected) {
                today -> "Hoy"
                today.plusDays(1) -> "Mañana"
                today.minusDays(1) -> "Ayer"
                else -> selected.format(DateTimeFormatter.ofPattern("EEEE d 'de' MMMM", Es)).replaceFirstChar { it.uppercase() }
            }
            Column(Modifier.padding(start = 24.dp, end = 24.dp, top = 26.dp, bottom = 12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    T(title, 19, FontWeight.ExtraBold, spacing = -0.02f, modifier = Modifier.weight(1f))
                    if (s.total > 0 && !selected.isAfter(today)) T("${s.done} de ${s.total} hechas", 13, FontWeight.Bold, c.muted)
                }
                if (s.total > 0 && !selected.isAfter(today)) {
                    val p by animateFloatAsState(s.ratio, label = "p")
                    Box(Modifier.padding(top = 10.dp).fillMaxWidth().height(8.dp).clip(CircleShape).background(c.toggleOff)) {
                        Box(Modifier.fillMaxWidth(p).fillMaxHeight().clip(CircleShape).background(c.accent))
                    }
                }
            }
        }
        item { DayDatesChips(selected, onOpenDate) }
        val list = Repo.alarmsOn(selected)
        if (list.isEmpty()) item { EmptyState("Día libre", "No hay nada programado para este día") }
        items(list, key = { it.id }) { a ->
            AlarmRow(
                a, day = selected, highlight = false, onClick = { onEdit(a) },
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 5.dp),
            )
        }
        item {
            Box(Modifier.padding(horizontal = 20.dp, vertical = 10.dp)) {
                OutlineButton(
                    if (selected == today) "Añadir algo para hoy"
                    else "Añadir algo el " + selected.format(DateTimeFormatter.ofPattern("d 'de' MMMM", Es)),
                    Ic.plus,
                ) { onAdd(selected) }
            }
        }
        item {
            Box(Modifier.padding(horizontal = 20.dp)) {
                OutlineButton("Guardar una fecha especial aquí", Ic.calendar) { onAddDate(selected) }
            }
        }
        if (!selected.isAfter(today)) item { DayNoteCard(selected) }
    }
}

@Composable
private fun MonthGrid(month: YearMonth, today: LocalDate, selected: LocalDate, sundayFirst: Boolean, onPick: (LocalDate) -> Unit) {
    val c = LocalR.current
    val first = month.atDay(1)
    val offset = if (sundayFirst) first.dayOfWeek.value % 7 else first.dayOfWeek.value - 1
    val start = first.minusDays(offset.toLong())
    val rows = (offset + month.lengthOfMonth() + 6) / 7

    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        for (r in 0 until rows) {
            Row(Modifier.fillMaxWidth()) {
                for (col in 0..6) {
                    val day = start.plusDays((r * 7 + col).toLong())
                    val inMonth = YearMonth.from(day) == month
                    val isSel = day == selected
                    val isToday = day == today
                    val s = Repo.statsOn(day)
                    val past = !day.isAfter(today)

                    val fill = when {
                        isSel -> c.accent
                        past && s.complete -> if (c.dark) c.accent.copy(alpha = 0.6f) else c.accent
                        past && s.done > 0 -> c.accent.copy(alpha = 0.3f)
                        else -> Color.Transparent
                    }
                    val textColor = when {
                        isSel || (past && s.complete) -> Color.White
                        else -> c.text
                    }
                    Column(
                        Modifier.weight(1f).height(56.dp).clip(RoundedCornerShape(14.dp)).clickable { onPick(day) },
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Box(
                            Modifier.size(34.dp).clip(CircleShape).background(fill)
                                .then(if (isToday && !isSel) Modifier.border(2.dp, c.accentInk, CircleShape) else Modifier),
                            contentAlignment = Alignment.Center,
                        ) {
                            T(
                                day.dayOfMonth.toString(), 14,
                                if (isToday || isSel) FontWeight.ExtraBold else FontWeight.SemiBold,
                                if (inMonth) textColor else c.muted.copy(alpha = 0.5f),
                            )
                        }
                        Spacer(Modifier.height(2.dp))
                        val special = if (inMonth) Repo.datesOn(day).firstOrNull() else null
                        val mood = if (inMonth) Repo.noteOn(day).mood else -1
                        Box(Modifier.height(12.dp), contentAlignment = Alignment.Center) {
                            when {
                                special != null -> androidx.compose.material3.Text(special.emoji, fontSize = 10.sp)
                                mood >= 0 -> androidx.compose.material3.Text(Moods[mood], fontSize = 10.sp)
                                else -> {
                                    // Puntitos de colores: uno por tipo de tarea (máx. 3)
                                    val cats = Repo.alarmsOn(day).filter { it.enabled }.map { it.category }.distinct().take(3)
                                    Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                        if (inMonth) cats.forEach { k ->
                                            val cc = cat(k)
                                            Box(Modifier.size(5.dp).clip(CircleShape).background(if (c.dark) cc.inkD else cc.inkL))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatCard(icon: ImageVector, value: String, label: String, modifier: Modifier, hero: Boolean = false) {
    val c = LocalR.current
    Column(
        modifier.then(
            if (hero) Modifier.clip(RoundedCornerShape(22.dp)).background(c.hero) else Modifier.card(c, 22.dp),
        ).padding(14.dp),
    ) {
        Box(
            Modifier.size(32.dp).clip(RoundedCornerShape(11.dp)).background(if (hero) c.heroChip else c.accentSoft),
            contentAlignment = Alignment.Center,
        ) { Icon(icon, null, tint = if (hero) Color(0xFFFFB86B) else c.accentInk, modifier = Modifier.size(17.dp)) }
        Spacer(Modifier.height(10.dp))
        T(value, 22, FontWeight.ExtraBold, if (hero) c.heroText else c.text, spacing = -0.02f)
        T(label, 11, FontWeight.SemiBold, if (hero) c.heroMuted else c.muted, maxLines = 1)
    }
}

@Composable
private fun Legend(color: Color, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(10.dp).clip(CircleShape).background(color))
        Spacer(Modifier.width(6.dp))
        T(text, 11, FontWeight.SemiBold, LocalR.current.muted)
    }
}

@Composable
fun RoundIcon(icon: ImageVector, label: String, onClick: () -> Unit) {
    val c = LocalR.current
    Box(
        Modifier.size(40.dp).clip(CircleShape).background(c.bg).clickable(onClickLabel = label, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { Icon(icon, label, tint = c.text, modifier = Modifier.size(18.dp)) }
}
