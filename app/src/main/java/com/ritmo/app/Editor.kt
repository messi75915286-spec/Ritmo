package com.ritmo.app

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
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
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.Icon
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TimePickerDefaults
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditorScreen(initial: Alarm, onClose: () -> Unit) {
    val c = LocalR.current
    val ctx = LocalContext.current
    val exists = Repo.alarms.any { it.id == initial.id }

    var title by remember(initial.id) { mutableStateOf(initial.title) }
    var hour by remember(initial.id) { mutableIntStateOf(initial.hour) }
    var minute by remember(initial.id) { mutableIntStateOf(initial.minute) }
    var days by remember(initial.id) { mutableStateOf(initial.days) }
    var date by remember(initial.id) {
        mutableStateOf(initial.date?.let { LocalDate.ofEpochDay(it) } ?: LocalDate.now())
    }
    var note by remember(initial.id) { mutableStateOf(initial.note) }
    var challenge by remember(initial.id) { mutableStateOf(initial.challenge) }
    var showDate by remember { mutableStateOf(false) }
    var category by remember(initial.id) { mutableIntStateOf(initial.category) }
    var own by remember(initial.id) { mutableStateOf(initial.soundUri != null) }
    var soundUri by remember(initial.id) { mutableStateOf(initial.soundUri) }
    var soundName by remember(initial.id) { mutableStateOf(initial.soundName) }
    var showTime by remember { mutableStateOf(false) }
    var showPicker by remember { mutableStateOf(false) }

    val importer = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            val s = importSound(ctx, uri)
            if (s != null) { soundUri = s.uri; soundName = s.name; own = true }
        }
    }

    val draft = initial.copy(
        title = title.trim(), hour = hour, minute = minute, days = days, category = category,
        soundUri = if (own) soundUri else null, soundName = if (own) soundName else null, enabled = true,
        date = if (days.isEmpty()) date.toEpochDay() else null, note = note.trim(), challenge = challenge,
    )
    val now = rememberNow()

    Box(Modifier.fillMaxSize().background(c.bg)) {
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .statusBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 120.dp),
        ) {
            // Barra superior
            Row(Modifier.fillMaxWidth().padding(top = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                IconSquare(Ic.back, "Volver", onClose)
                T(if (exists) "Editar alarma" else "Nueva alarma", 17, FontWeight.ExtraBold,
                    modifier = Modifier.weight(1f), align = androidx.compose.ui.text.style.TextAlign.Center)
                if (exists) IconSquare(Ic.trash, "Eliminar") { Repo.delete(ctx, initial); onClose() }
                else Spacer(Modifier.size(44.dp))
            }

            // Hora
            Column(
                Modifier.padding(top = 22.dp).fillMaxWidth().card(c, 28.dp).clickable(onClickLabel = "Cambiar hora") { showTime = true }
                    .padding(vertical = 26.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TimeColumn(hour, 23)
                    T(":", 52, FontWeight.ExtraBold, c.accentInk, modifier = Modifier.padding(horizontal = 10.dp))
                    TimeColumn(minute, 59)
                }
                Spacer(Modifier.height(8.dp))
                val nt = Scheduler.nextTrigger(draft, now)
                T(if (nt == null) "Esa hora ya pasó · toca para cambiar" else "Sonará ${untilText(now, nt)} · toca para cambiar",
                    13, FontWeight.SemiBold, if (nt == null) Color(0xFFE5664A) else c.muted)
            }

            // Nombre
            Label("¿Qué vas a hacer?")
            BasicTextField(
                value = title, onValueChange = { title = it.take(40) }, singleLine = true,
                textStyle = TextStyle(fontFamily = Manrope, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = c.text),
                cursorBrush = SolidColor(c.accentInk),
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                modifier = Modifier.fillMaxWidth().height(54.dp).card(c, 18.dp, elevated = false),
                decorationBox = { inner ->
                    Box(Modifier.padding(horizontal = 18.dp), contentAlignment = Alignment.CenterStart) {
                        if (title.isEmpty()) T("Ej.: Meditar y estirar", 16, color = c.muted)
                        inner()
                    }
                },
            )

            // Categoría
            Label("Tipo")
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Categories.forEachIndexed { i, k ->
                    val sel = i == category
                    Column(
                        Modifier
                            .clip(RoundedCornerShape(18.dp))
                            .border(BorderStroke(2.dp, if (sel) c.accentInk else Color.Transparent), RoundedCornerShape(18.dp))
                            .background(c.card)
                            .clickable { category = i }
                            .padding(10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        CategoryTile(i, 40.dp)
                        Spacer(Modifier.height(6.dp))
                        T(k.name, 11, FontWeight.Bold, if (sel) c.text else c.muted)
                    }
                }
            }

            // Días
            Label("Repetir · ${daysText(days)}")
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("L", "M", "X", "J", "V", "S", "D").forEachIndexed { i, l ->
                    val d = i + 1
                    val on = d in days
                    Box(
                        Modifier.weight(1f).height(44.dp).clip(RoundedCornerShape(14.dp))
                            .background(if (on) c.accent else c.card)
                            .clickable { days = if (on) days - d else days + d },
                        contentAlignment = Alignment.Center,
                    ) { T(l, 14, FontWeight.ExtraBold, if (on) Color.White else c.muted) }
                }
            }
            Row(Modifier.padding(top = 10.dp).horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Chip("Todos los días", days.size == 7) { days = (1..7).toSet() }
                Chip("Lunes a viernes", days == setOf(1, 2, 3, 4, 5)) { days = setOf(1, 2, 3, 4, 5) }
                Chip("Fines de semana", days == setOf(6, 7)) { days = setOf(6, 7) }
                Chip("Solo una fecha", days.isEmpty()) { days = emptySet() }
            }
            if (days.isEmpty()) {
                val today = LocalDate.now()
                Label("Fecha")
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Chip("Hoy", date == today) { date = today }
                    Chip("Mañana", date == today.plusDays(1)) { date = today.plusDays(1) }
                    val other = date != today && date != today.plusDays(1)
                    Chip(
                        if (other) date.format(DateTimeFormatter.ofPattern("EEE d 'de' MMM", Es)) else "Elegir fecha…",
                        other,
                    ) { showDate = true }
                }
            }

            // Nota
            Label("Nota (opcional)")
            BasicTextField(
                value = note, onValueChange = { note = it.take(120) },
                textStyle = TextStyle(fontFamily = Manrope, fontSize = 15.sp, color = c.text),
                cursorBrush = SolidColor(c.accentInk),
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                modifier = Modifier.fillMaxWidth().heightIn(min = 54.dp).card(c, 18.dp, elevated = false),
                decorationBox = { inner ->
                    Box(Modifier.padding(horizontal = 18.dp, vertical = 16.dp)) {
                        if (note.isEmpty()) T("Ej.: Llevar la botella de agua", 15, color = c.muted)
                        inner()
                    }
                },
            )

            // Reto para apagar
            Row(
                Modifier.padding(top = 14.dp).fillMaxWidth().card(c, 22.dp, elevated = false).padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Box(Modifier.size(42.dp).clip(RoundedCornerShape(14.dp)).background(c.accentSoft), contentAlignment = Alignment.Center) {
                    Icon(Ic.brain, null, tint = c.accentInk, modifier = Modifier.size(20.dp))
                }
                Column(Modifier.weight(1f)) {
                    T("Reto para apagarla", 15, FontWeight.Bold)
                    T("Resolver una suma: ideal para no volver a dormirte", 12, color = c.muted)
                }
                Toggle(challenge, "Reto para apagarla") { challenge = it }
            }

            // Sonido
            Column(
                Modifier.padding(top = 24.dp).fillMaxWidth().card(c, 26.dp).padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                T("Sonido", 16, FontWeight.ExtraBold)
                Segmented(listOf("Sonido general", "Solo esta alarma"), if (own) 1 else 0) { own = it == 1 }
                if (!own) {
                    SoundCard(Repo.generalUri(), Repo.generalName(), "El mismo para todas tus alarmas", soft = false)
                } else {
                    val uri = soundUri
                    if (uri != null) {
                        SoundCard(uri, soundName ?: "Sonido", "Toca para elegir otro", soft = true, onClick = { showPicker = true })
                    } else {
                        OutlineButton("Elegir un sonido", Ic.music) { showPicker = true }
                    }
                    OutlineButton("Importar audio del teléfono", Ic.upload) { importer.launch(arrayOf("audio/*")) }
                }
            }
        }

        // Guardar
        Box(
            Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(20.dp).fillMaxWidth().height(58.dp)
                .shadow(16.dp, RoundedCornerShape(20.dp))
                .clip(RoundedCornerShape(20.dp))
                .background(if (c.dark) c.accent else c.text)
                .clickable {
                    Preview.stop()
                    Repo.upsert(ctx, draft.copy(title = draft.title.ifBlank { cat(category).name }))
                    onClose()
                },
            contentAlignment = Alignment.Center,
        ) { T("Guardar alarma", 16, FontWeight.ExtraBold, Color.White) }
    }

    if (showTime) {
        val state = rememberTimePickerState(hour, minute, is24Hour = true)
        Dialog(onDismissRequest = { showTime = false }) {
            Column(
                Modifier.clip(RoundedCornerShape(28.dp)).background(c.card).padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                T("Elige la hora", 17, FontWeight.ExtraBold, modifier = Modifier.padding(bottom = 16.dp))
                TimePicker(
                    state,
                    colors = TimePickerDefaults.colors(
                        clockDialColor = c.bg, selectorColor = c.accent,
                        timeSelectorSelectedContainerColor = c.accentSoft,
                        timeSelectorSelectedContentColor = c.accentInk,
                        timeSelectorUnselectedContainerColor = c.bg,
                        timeSelectorUnselectedContentColor = c.text,
                        clockDialUnselectedContentColor = c.text,
                        clockDialSelectedContentColor = Color.White,
                    ),
                )
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    PillButton("Cancelar", false, Modifier.weight(1f)) { showTime = false }
                    PillButton("Listo", true, Modifier.weight(1f)) {
                        hour = state.hour; minute = state.minute; showTime = false
                    }
                }
            }
        }
    }

    if (showDate) {
        val state = rememberDatePickerState(
            initialSelectedDateMillis = date.atStartOfDay().toInstant(ZoneOffset.UTC).toEpochMilli(),
        )
        DatePickerDialog(
            onDismissRequest = { showDate = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let { ms -> date = Instant.ofEpochMilli(ms).atZone(ZoneOffset.UTC).toLocalDate() }
                    showDate = false
                }) { T("Listo", 15, FontWeight.Bold, c.accentInk) }
            },
            dismissButton = { TextButton(onClick = { showDate = false }) { T("Cancelar", 15, FontWeight.Bold, c.muted) } },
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

    if (showPicker) {
        SoundPickerDialog(
            current = soundUri,
            onPick = { s -> soundUri = s.uri; soundName = s.name; own = true; showPicker = false },
            onImport = { showPicker = false; importer.launch(arrayOf("audio/*")) },
            onDismiss = { showPicker = false; Preview.stop() },
        )
    }
}

@Composable
private fun TimeColumn(v: Int, max: Int) {
    val c = LocalR.current
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        T("%02d".format(if (v == 0) max else v - 1), 24, FontWeight.Bold, c.toggleOff)
        T("%02d".format(v), 64, FontWeight.ExtraBold, spacing = -0.04f)
        T("%02d".format(if (v == max) 0 else v + 1), 24, FontWeight.Bold, c.toggleOff)
    }
}

@Composable
fun Label(text: String) {
    T(text, 13, FontWeight.Bold, LocalR.current.muted, modifier = Modifier.padding(start = 4.dp, top = 20.dp, bottom = 10.dp))
}

@Composable
fun IconSquare(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, onClick: () -> Unit) {
    val c = LocalR.current
    Box(
        Modifier.size(44.dp).card(c, 14.dp).clickable(onClickLabel = label, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { Icon(icon, label, tint = c.text, modifier = Modifier.size(20.dp)) }
}

@Composable
fun Segmented(options: List<String>, selected: Int, onSelect: (Int) -> Unit) {
    val c = LocalR.current
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(if (c.dark) c.bg else Color(0xFFF1EFEA)).padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        options.forEachIndexed { i, o ->
            val sel = i == selected
            Box(
                Modifier.weight(1f).height(40.dp)
                    .then(if (sel && !c.dark) Modifier.shadow(3.dp, RoundedCornerShape(12.dp)) else Modifier)
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (sel) c.card else Color.Transparent)
                    .clickable { onSelect(i) },
                contentAlignment = Alignment.Center,
            ) { T(o, 13, FontWeight.Bold, if (sel) c.text else c.muted, maxLines = 1) }
        }
    }
}

@Composable
fun SoundCard(uri: String, name: String, sub: String, soft: Boolean, onClick: (() -> Unit)? = null) {
    val c = LocalR.current
    val ctx = LocalContext.current
    val playing = Preview.playing == uri
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp))
            .background(if (soft) c.accentSoft else c.bg)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            Modifier.size(44.dp).clip(RoundedCornerShape(14.dp)).background(c.accent)
                .clickable(onClickLabel = if (playing) "Detener" else "Escuchar") { Preview.toggle(ctx, uri) },
            contentAlignment = Alignment.Center,
        ) { Icon(if (playing) Ic.stop else Ic.play, if (playing) "Detener" else "Escuchar", tint = Color.White, modifier = Modifier.size(16.dp)) }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            T(name, 14, FontWeight.Bold, maxLines = 1)
            T(sub, 12, color = c.muted, maxLines = 1)
        }
        if (onClick != null) Icon(Ic.chevron, null, tint = c.muted, modifier = Modifier.size(18.dp))
    }
}

@Composable
fun OutlineButton(text: String, icon: androidx.compose.ui.graphics.vector.ImageVector, onClick: () -> Unit) {
    val c = LocalR.current
    Row(
        Modifier.fillMaxWidth().height(50.dp).clip(RoundedCornerShape(16.dp))
            .border(BorderStroke(1.5.dp, c.highlight.copy(alpha = 0.7f)), RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
        horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, tint = c.accentInk, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        T(text, 14, FontWeight.Bold, c.accentInk)
    }
}

@Composable
fun PillButton(text: String, primary: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val c = LocalR.current
    Box(
        modifier.height(48.dp).clip(RoundedCornerShape(16.dp))
            .background(if (primary) c.accent else c.bg).clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { T(text, 15, FontWeight.Bold, if (primary) Color.White else c.text) }
}

@Composable
fun SoundPickerDialog(current: String?, onPick: (Sound) -> Unit, onImport: () -> Unit, onDismiss: () -> Unit) {
    val c = LocalR.current
    val ctx = LocalContext.current
    Dialog(onDismissRequest = onDismiss) {
        Column(
            Modifier.clip(RoundedCornerShape(28.dp)).background(c.card).padding(vertical = 18.dp)
                .heightIn(max = 560.dp).verticalScroll(rememberScrollState()),
        ) {
            T("Elige un sonido", 17, FontWeight.ExtraBold, modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp))
            Repo.allSounds().forEach { s ->
                val sel = s.uri == current
                Row(
                    Modifier.fillMaxWidth().clickable { Preview.stop(); onPick(s) }.padding(horizontal = 20.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    val playing = Preview.playing == s.uri
                    Box(
                        Modifier.size(40.dp).clip(RoundedCornerShape(13.dp)).background(c.accentSoft)
                            .clickable(onClickLabel = "Escuchar") { Preview.toggle(ctx, s.uri) },
                        contentAlignment = Alignment.Center,
                    ) { Icon(if (playing) Ic.stop else Ic.play, "Escuchar", tint = c.accentInk, modifier = Modifier.size(14.dp)) }
                    Column(Modifier.weight(1f)) {
                        T(s.name, 15, FontWeight.Bold, maxLines = 1)
                        T(if (s.builtin) "Incluido" else "Importado", 12, color = c.muted)
                    }
                    Box(
                        Modifier.size(22.dp).clip(CircleShape)
                            .border(if (sel) 7.dp else 2.dp, if (sel) c.accentInk else c.toggleOff, CircleShape),
                    )
                }
            }
            Box(Modifier.padding(horizontal = 20.dp, vertical = 8.dp)) { OutlineButton("Importar audio del teléfono", Ic.upload, onImport) }
        }
    }
}

@Composable
fun Chip(text: String, selected: Boolean, onClick: () -> Unit) {
    val c = LocalR.current
    Box(
        Modifier.clip(RoundedCornerShape(14.dp))
            .background(if (selected) c.accentSoft else c.card)
            .border(BorderStroke(1.5.dp, if (selected) c.accentInk else Color.Transparent), RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 10.dp),
    ) { T(text, 13, FontWeight.Bold, if (selected) c.accentInk else c.muted) }
}
