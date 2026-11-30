package com.ritmo.app

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit

fun countdownText(today: LocalDate, d: LocalDate): String = when (val n = ChronoUnit.DAYS.between(today, d)) {
    0L -> "¡Hoy!"
    1L -> "Mañana"
    in 2..6 -> "En $n días"
    in 7..60 -> "En $n días"
    else -> d.format(DateTimeFormatter.ofPattern("d 'de' MMM", Es))
}

fun dateSubtitle(sd: SpecialDate, on: LocalDate): String {
    val y = sd.yearsOn(on)
    return when {
        sd.builtin -> "Festividad"
        y != null && sd.type == 0 -> "Cumple $y años"
        y != null -> "$y años"
        else -> DateTypes.getOrNull(sd.type)?.name ?: "Fecha especial"
    }
}

// ---------- Carrusel de la pantalla de inicio ----------

@Composable
fun UpcomingDatesRow(today: LocalDate, onOpen: (SpecialDate?) -> Unit, onSeeAll: () -> Unit) {
    val c = LocalR.current
    val list = Repo.upcoming(today, 120).take(10)
    Column {
        Row(
            Modifier.padding(start = 24.dp, end = 24.dp, top = 26.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            T("Fechas especiales", 19, FontWeight.ExtraBold, spacing = -0.02f, modifier = Modifier.weight(1f))
            T("Ver todas", 13, FontWeight.Bold, c.accentInk,
                modifier = Modifier.clip(CircleShape).clickable(onClick = onSeeAll).padding(horizontal = 8.dp, vertical = 6.dp))
        }
        LazyRow(contentPadding = PaddingValues(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            items(list, key = { it.first.id }) { (sd, day) ->
                val isToday = day == today
                Column(
                    Modifier.width(132.dp)
                        .then(if (isToday) Modifier.clip(RoundedCornerShape(24.dp)).background(c.accent) else Modifier.card(c, 24.dp))
                        .clickable { if (!sd.builtin) onOpen(sd) }
                        .padding(14.dp),
                ) {
                    Text(sd.emoji, fontSize = 28.sp)
                    Spacer(Modifier.height(8.dp))
                    T(sd.title, 14, FontWeight.Bold, if (isToday) Color.White else c.text, maxLines = 1)
                    T(dateSubtitle(sd, day), 11, color = if (isToday) Color.White.copy(alpha = 0.85f) else c.muted, maxLines = 1)
                    Spacer(Modifier.height(10.dp))
                    Box(
                        Modifier.clip(CircleShape).background(if (isToday) Color.White.copy(alpha = 0.2f) else c.accentSoft)
                            .padding(horizontal = 10.dp, vertical = 4.dp),
                    ) { T(countdownText(today, day), 11, FontWeight.ExtraBold, if (isToday) Color.White else c.accentInk) }
                }
            }
            item {
                Column(
                    Modifier.width(110.dp).height(142.dp).clip(RoundedCornerShape(24.dp))
                        .border(BorderStroke(1.5.dp, c.highlight.copy(alpha = 0.7f)), RoundedCornerShape(24.dp))
                        .clickable { onOpen(null) },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Icon(Ic.plus, null, tint = c.accentInk, modifier = Modifier.size(24.dp))
                    Spacer(Modifier.height(6.dp))
                    T("Añadir fecha", 13, FontWeight.Bold, c.accentInk)
                }
            }
        }
    }
}

// ---------- Pantalla de todas las fechas ----------

@Composable
fun DatesScreen(onOpen: (SpecialDate?) -> Unit, onBack: () -> Unit) {
    val c = LocalR.current
    val today = LocalDate.now()
    val list = Repo.upcoming(today)
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 130.dp)) {
        item {
            Row(
                Modifier.statusBarsPadding().padding(top = LocalSeasonTop.current).padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconSquare(Ic.back, "Volver", onBack)
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    T("Fechas especiales", 24, FontWeight.ExtraBold, spacing = -0.03f)
                    T("Cumpleaños, aniversarios y más", 13, color = c.muted)
                }
            }
        }
        item {
            Box(Modifier.padding(horizontal = 20.dp)) {
                OutlineButton("Añadir una fecha", Ic.plus) { onOpen(null) }
            }
        }
        item {
            Row(
                Modifier.padding(start = 20.dp, end = 20.dp, top = 12.dp).fillMaxWidth().card(c, 20.dp, elevated = false)
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                T("Mostrar feriados y festividades", 14, FontWeight.Bold, modifier = Modifier.weight(1f))
                Toggle(Repo.settings.showHolidays, "Mostrar feriados") {
                    Repo.updateSettings(Repo.settings.copy(showHolidays = it))
                }
            }
        }
        if (list.isEmpty()) item {
            Box(Modifier.padding(top = 12.dp)) { EmptyState("Sin fechas todavía", "Añade el cumpleaños de alguien especial") }
        }
        var lastMonth = -1
        list.forEach { (sd, day) ->
            if (day.monthValue != lastMonth) {
                lastMonth = day.monthValue
                item(key = "m${day.year}-${day.monthValue}") {
                    T(
                        day.format(DateTimeFormatter.ofPattern("MMMM yyyy", Es)).uppercase(), 13, FontWeight.ExtraBold, c.muted,
                        spacing = 0.08f, modifier = Modifier.padding(start = 24.dp, top = 22.dp, bottom = 8.dp),
                    )
                }
            }
            item(key = sd.id) {
                Row(
                    Modifier.padding(horizontal = 20.dp, vertical = 4.dp).fillMaxWidth().card(c, 20.dp)
                        .clickable(enabled = !sd.builtin) { onOpen(sd) }.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Box(
                        Modifier.size(48.dp).clip(RoundedCornerShape(16.dp)).background(c.accentSoft),
                        contentAlignment = Alignment.Center,
                    ) { Text(sd.emoji, fontSize = 24.sp) }
                    Column(Modifier.weight(1f)) {
                        T(sd.title, 15, FontWeight.Bold, maxLines = 1)
                        T(
                            day.format(DateTimeFormatter.ofPattern("EEEE d 'de' MMMM", Es)).replaceFirstChar { it.uppercase() } +
                                " · " + dateSubtitle(sd, day),
                            12, color = c.muted, maxLines = 1,
                        )
                    }
                    T(countdownText(today, day), 12, FontWeight.ExtraBold, c.accentInk)
                }
            }
        }
    }
}

// ---------- Editor de una fecha ----------

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DateEditorDialog(initial: SpecialDate?, presetDay: LocalDate? = null, onClose: () -> Unit) {
    val c = LocalR.current
    val ctx = LocalContext.current
    val base = initial ?: SpecialDate(
        id = System.currentTimeMillis(), title = "",
        month = (presetDay ?: LocalDate.now()).monthValue, day = (presetDay ?: LocalDate.now()).dayOfMonth,
    )
    var title by remember { mutableStateOf(base.title) }
    var type by remember { mutableIntStateOf(base.type) }
    var emoji by remember { mutableStateOf(base.emoji) }
    var date by remember {
        val y = base.year ?: LocalDate.now().year
        mutableStateOf(LocalDate.of(y, base.month, minOf(base.day, java.time.YearMonth.of(y, base.month).lengthOfMonth())))
    }
    var keepYear by remember { mutableStateOf(base.year != null) }
    var remind by remember { mutableStateOf(base.remind) }
    var showPicker by remember { mutableStateOf(false) }

    Dialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Column(
            Modifier.fillMaxWidth().padding(16.dp).clip(RoundedCornerShape(30.dp)).background(c.bg)
                .heightIn(max = 680.dp).verticalScroll(rememberScrollState()).padding(20.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                val bounce by animateFloatAsState(1f, spring(Spring.DampingRatioHighBouncy), label = "e")
                Box(
                    Modifier.size(56.dp).scale(bounce).clip(RoundedCornerShape(18.dp)).background(c.accentSoft),
                    contentAlignment = Alignment.Center,
                ) { Text(emoji, fontSize = 30.sp) }
                Spacer(Modifier.width(14.dp))
                T(if (initial == null) "Nueva fecha" else "Editar fecha", 20, FontWeight.ExtraBold, modifier = Modifier.weight(1f))
                if (initial != null) IconSquare(Ic.trash, "Eliminar") { Repo.deleteDate(ctx, initial); onClose() }
            }

            Label("¿Qué se celebra?")
            BasicTextField(
                value = title, onValueChange = { title = it.take(40) }, singleLine = true,
                textStyle = TextStyle(fontFamily = Manrope, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = c.text),
                cursorBrush = SolidColor(c.accentInk),
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                modifier = Modifier.fillMaxWidth().height(54.dp).card(c, 18.dp, elevated = false),
                decorationBox = { inner ->
                    Box(Modifier.padding(horizontal = 18.dp), contentAlignment = Alignment.CenterStart) {
                        if (title.isEmpty()) T(if (type == 0) "Nombre de la persona" else "Ej.: Viaje a Cochabamba", 16, color = c.muted)
                        inner()
                    }
                },
            )

            Label("Tipo")
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                DateTypes.forEachIndexed { i, t ->
                    Chip("${t.emoji} ${t.name}", type == i) {
                        if (emoji == DateTypes.getOrNull(type)?.emoji) emoji = t.emoji
                        type = i
                    }
                }
            }

            Label("Emoji")
            Column(Modifier.fillMaxWidth().card(c, 20.dp, elevated = false).padding(10.dp)) {
                EmojiChoices.chunked(8).forEach { row ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        row.forEach { e ->
                            val sel = e == emoji
                            val sc by animateFloatAsState(if (sel) 1.2f else 1f, spring(Spring.DampingRatioMediumBouncy), label = "sc")
                            Box(
                                Modifier.size(36.dp).scale(sc).clip(CircleShape)
                                    .background(if (sel) c.accentSoft else Color.Transparent)
                                    .clickable { emoji = e },
                                contentAlignment = Alignment.Center,
                            ) { Text(e, fontSize = 20.sp) }
                        }
                    }
                }
            }

            Label("Fecha")
            Row(
                Modifier.fillMaxWidth().card(c, 18.dp, elevated = false).clickable { showPicker = true }.padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Ic.calendar, null, tint = c.accentInk, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(12.dp))
                T(
                    date.format(DateTimeFormatter.ofPattern(if (keepYear) "d 'de' MMMM 'de' yyyy" else "d 'de' MMMM", Es)),
                    15, FontWeight.Bold, modifier = Modifier.weight(1f),
                )
                T("Cambiar", 13, FontWeight.Bold, c.accentInk)
            }
            SettingLine(
                if (type == 0) "Recordar el año de nacimiento" else "Recordar el año",
                if (type == 0) "Para mostrar cuántos años cumple" else "Para contar cuántos años pasaron",
                keepYear,
            ) { keepYear = it }
            SettingLine("Avisarme ese día", "Una notificación a las 9:00", remind) { remind = it }

            Spacer(Modifier.height(18.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                PillButton("Cancelar", false, Modifier.weight(1f), onClose)
                PillButton("Guardar", true, Modifier.weight(1f)) {
                    val name = title.trim().ifBlank { DateTypes.getOrNull(type)?.name ?: "Fecha" }
                    Repo.upsertDate(
                        ctx, base.copy(
                            title = name, type = type, emoji = emoji, month = date.monthValue, day = date.dayOfMonth,
                            year = if (keepYear) date.year else null, remind = remind,
                        ),
                    )
                    onClose()
                }
            }
        }
    }

    if (showPicker) {
        val state = rememberDatePickerState(initialSelectedDateMillis = date.atStartOfDay().toInstant(ZoneOffset.UTC).toEpochMilli())
        DatePickerDialog(
            onDismissRequest = { showPicker = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let { ms -> date = Instant.ofEpochMilli(ms).atZone(ZoneOffset.UTC).toLocalDate() }
                    showPicker = false
                }) { T("Listo", 15, FontWeight.Bold, c.accentInk) }
            },
            dismissButton = { TextButton(onClick = { showPicker = false }) { T("Cancelar", 15, FontWeight.Bold, c.muted) } },
            colors = DatePickerDefaults.colors(containerColor = c.card),
        ) {
            DatePicker(
                state,
                colors = DatePickerDefaults.colors(
                    containerColor = c.card, selectedDayContainerColor = c.accent, todayDateBorderColor = c.accentInk,
                    todayContentColor = c.accentInk, dayContentColor = c.text, weekdayContentColor = c.muted,
                    titleContentColor = c.muted, headlineContentColor = c.text,
                    yearContentColor = c.text, selectedYearContainerColor = c.accent,
                ),
            )
        }
    }
}

@Composable
fun SettingLine(title: String, sub: String, on: Boolean, onChange: (Boolean) -> Unit) {
    val c = LocalR.current
    Row(
        Modifier.padding(top = 10.dp).fillMaxWidth().card(c, 18.dp, elevated = false).padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            T(title, 14, FontWeight.Bold)
            T(sub, 12, color = c.muted)
        }
        Toggle(on, title, onChange)
    }
}

// ---------- Nota y ánimo del día (calendario) ----------

@Composable
fun DayNoteCard(day: LocalDate) {
    val c = LocalR.current
    val note = Repo.noteOn(day)
    var text by remember(day) { mutableStateOf(note.text) }
    Column(
        Modifier.padding(horizontal = 20.dp, vertical = 8.dp).fillMaxWidth().card(c, 24.dp).padding(16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Ic.note, null, tint = c.accentInk, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            T("¿Cómo estuvo tu día?", 15, FontWeight.ExtraBold)
        }
        Spacer(Modifier.height(12.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Moods.forEachIndexed { i, m ->
                val sel = note.mood == i
                val sc by animateFloatAsState(if (sel) 1.25f else 1f, spring(Spring.DampingRatioHighBouncy), label = "mood")
                Box(
                    Modifier.size(50.dp).scale(sc).clip(CircleShape)
                        .background(if (sel) c.accentSoft else c.bg)
                        .border(2.dp, if (sel) c.accentInk else Color.Transparent, CircleShape)
                        .clickable(onClickLabel = "Ánimo ${i + 1}") {
                            Repo.setNote(day, note.copy(mood = if (sel) -1 else i))
                        },
                    contentAlignment = Alignment.Center,
                ) { Text(m, fontSize = if (sel) 26.sp else 22.sp) }
            }
        }
        Spacer(Modifier.height(12.dp))
        BasicTextField(
            value = text,
            onValueChange = { v -> text = v.take(300); Repo.setNote(day, Repo.noteOn(day).copy(text = text)) },
            textStyle = TextStyle(fontFamily = Manrope, fontSize = 14.sp, color = c.text),
            cursorBrush = SolidColor(c.accentInk),
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
            modifier = Modifier.fillMaxWidth().heightIn(min = 70.dp).clip(RoundedCornerShape(16.dp)).background(c.bg),
            decorationBox = { inner ->
                Box(Modifier.padding(14.dp)) {
                    if (text.isEmpty()) T("Escribe algo que quieras recordar de este día…", 14, color = c.muted)
                    inner()
                }
            },
        )
    }
}

/** Chips de las fechas especiales de un día (para el calendario). */
@Composable
fun DayDatesChips(day: LocalDate, onOpen: (SpecialDate) -> Unit) {
    val c = LocalR.current
    val list = Repo.datesOn(day)
    if (list.isEmpty()) return
    Column(Modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        list.forEach { sd ->
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(c.accentSoft)
                    .clickable(enabled = !sd.builtin) { onOpen(sd) }.padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(sd.emoji, fontSize = 22.sp)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    T(sd.title, 14, FontWeight.Bold)
                    T(dateSubtitle(sd, day), 12, color = c.muted)
                }
            }
        }
    }
}
