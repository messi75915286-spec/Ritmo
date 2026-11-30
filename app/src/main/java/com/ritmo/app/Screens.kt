package com.ritmo.app

import android.app.AlarmManager
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.OpenableColumns
import android.provider.Settings as AndroidSettings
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

/** Guarda el permiso para leer el audio elegido y lo añade a "Mis sonidos". */
fun importSound(ctx: Context, uri: Uri): Sound? = try {
    ctx.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
    var name = "Audio importado"
    ctx.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cur ->
        if (cur.moveToFirst()) cur.getString(0)?.let { name = it }
    }
    Sound(uri.toString(), name, false).also { Repo.addSound(it) }
} catch (e: Exception) { null }

// ---------- Sonidos ----------

@Composable
fun SoundsScreen() {
    val c = LocalR.current
    val ctx = LocalContext.current
    val importer = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) importSound(ctx, uri)
    }
    val general = Repo.generalUri()
    val usingGeneral = Repo.alarms.count { it.soundUri == null }

    Box(Modifier.fillMaxSize()) {
        Box(Modifier.offset(x = (-120).dp, y = (-100).dp).size(300.dp).clip(CircleShape)
            .background(if (c.dark) Color(0xFF2A1C1A) else Color(0xFFFFE9DF)))
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).statusBarsPadding().padding(top = LocalSeasonTop.current)
                .padding(horizontal = 20.dp).padding(bottom = 130.dp),
        ) {
            Column(Modifier.padding(start = 4.dp, top = 28.dp)) {
                T("Sonidos", 30, FontWeight.ExtraBold, spacing = -0.03f)
                Spacer(Modifier.height(4.dp))
                T("Uno para todas o uno para cada alarma", 14, color = c.muted)
            }

            // General
            Column(
                Modifier.padding(top = 22.dp).fillMaxWidth()
                    .shadow(20.dp, RoundedCornerShape(28.dp), spotColor = Color(0x551C1B22))
                    .clip(RoundedCornerShape(28.dp)).background(c.hero).padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                T("SONIDO GENERAL", 12, FontWeight.Bold, c.highlight, spacing = 0.08f)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    val playing = Preview.playing == general
                    Box(
                        Modifier.size(52.dp).clip(RoundedCornerShape(18.dp)).background(c.highlight)
                            .clickable(onClickLabel = "Escuchar") { Preview.toggle(ctx, general) },
                        contentAlignment = Alignment.Center,
                    ) { Icon(if (playing) Ic.stop else Ic.play, "Escuchar", tint = Color(0xFF1C1B22), modifier = Modifier.size(18.dp)) }
                    Column {
                        T(Repo.generalName(), 19, FontWeight.ExtraBold, c.heroText, maxLines = 1)
                        T("Suena en $usingGeneral de ${Repo.alarms.size} alarmas", 13, color = c.heroMuted)
                    }
                }
                Box(
                    Modifier.fillMaxWidth().height(46.dp).clip(RoundedCornerShape(15.dp)).background(c.heroChip)
                        .clickable { Repo.applyGeneralToAll() },
                    contentAlignment = Alignment.Center,
                ) { T("Aplicar a todas las alarmas", 14, FontWeight.Bold, Color.White) }
            }

            // Importar
            Row(
                Modifier.padding(top = 14.dp).fillMaxWidth().clip(RoundedCornerShape(24.dp))
                    .border(BorderStroke(1.5.dp, c.highlight.copy(alpha = 0.7f)), RoundedCornerShape(24.dp))
                    .background(c.card).clickable { importer.launch(arrayOf("audio/*")) }.padding(18.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Box(Modifier.size(50.dp).clip(RoundedCornerShape(16.dp)).background(c.accentSoft), contentAlignment = Alignment.Center) {
                    Icon(Ic.upload, null, tint = c.accentInk, modifier = Modifier.size(22.dp))
                }
                Column {
                    T("Importar desde tu teléfono", 15, FontWeight.ExtraBold)
                    T("MP3, WAV, M4A u OGG", 12, color = c.muted)
                }
            }

            SectionTitle("Mis sonidos")
            if (Repo.sounds.isEmpty()) {
                Box(Modifier.fillMaxWidth().card(c, 24.dp, elevated = false).padding(22.dp)) {
                    T("Todavía no importaste ningún audio. Usa el botón de arriba para traer tus canciones o tonos.", 13, color = c.muted)
                }
            } else {
                Column(Modifier.fillMaxWidth().card(c, 24.dp).padding(vertical = 6.dp)) {
                    Repo.sounds.forEach { s -> SoundRow(s, general == s.uri) }
                }
            }

            SectionTitle("Incluidos")
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Repo.builtins().chunked(2).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        row.forEach { s ->
                            val sel = general == s.uri
                            val playing = Preview.playing == s.uri
                            Column(
                                Modifier.weight(1f).height(96.dp)
                                    .clip(RoundedCornerShape(22.dp))
                                    .border(BorderStroke(2.dp, if (sel) c.accentInk else Color.Transparent), RoundedCornerShape(22.dp))
                                    .background(c.card).clickable { Repo.setGeneral(s) }.padding(14.dp),
                                verticalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Box(
                                    Modifier.size(34.dp).clip(RoundedCornerShape(12.dp)).background(c.accentSoft)
                                        .clickable(onClickLabel = "Escuchar") { Preview.toggle(ctx, s.uri) },
                                    contentAlignment = Alignment.Center,
                                ) { Icon(if (playing) Ic.stop else Ic.play, "Escuchar", tint = c.accentInk, modifier = Modifier.size(13.dp)) }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    T(s.name, 14, FontWeight.Bold, modifier = Modifier.weight(1f))
                                    if (sel) Icon(Ic.check, "Elegido", tint = c.accentInk, modifier = Modifier.size(16.dp))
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
private fun SectionTitle(t: String) {
    T(t.uppercase(), 13, FontWeight.ExtraBold, LocalR.current.muted, spacing = 0.08f,
        modifier = Modifier.padding(start = 4.dp, top = 26.dp, bottom = 10.dp))
}

@Composable
private fun SoundRow(s: Sound, isGeneral: Boolean) {
    val c = LocalR.current
    val ctx = LocalContext.current
    val uses = Repo.alarms.count { it.soundUri == s.uri }
    val playing = Preview.playing == s.uri
    Row(
        Modifier.fillMaxWidth().clickable { Repo.setGeneral(s) }.padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Box(
            Modifier.size(42.dp).clip(RoundedCornerShape(14.dp)).background(c.accentSoft)
                .clickable(onClickLabel = "Escuchar") { Preview.toggle(ctx, s.uri) },
            contentAlignment = Alignment.Center,
        ) { Icon(if (playing) Ic.stop else Ic.music, "Escuchar", tint = c.accentInk, modifier = Modifier.size(18.dp)) }
        Column(Modifier.weight(1f)) {
            T(s.name, 15, FontWeight.Bold, maxLines = 1)
            T(if (isGeneral) "Sonido general" else if (uses > 0) "En $uses alarma${if (uses > 1) "s" else ""}" else "Sin usar", 12, color = c.muted)
        }
        Box(
            Modifier.size(24.dp).clip(CircleShape)
                .border(if (isGeneral) 7.dp else 2.dp, if (isGeneral) c.accentInk else c.toggleOff, CircleShape),
        )
        Box(
            Modifier.size(36.dp).clip(RoundedCornerShape(12.dp)).clickable(onClickLabel = "Quitar") { Preview.stop(); Repo.removeSound(s) },
            contentAlignment = Alignment.Center,
        ) { Icon(Ic.trash, "Quitar", tint = c.muted, modifier = Modifier.size(18.dp)) }
    }
}

// ---------- Ajustes ----------

@Composable
fun SettingsScreen(onTutorial: () -> Unit) {
    val c = LocalR.current
    val ctx = LocalContext.current
    val s = Repo.settings
    var tick by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) { while (true) { delay(2000); tick++ } }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).statusBarsPadding().padding(top = LocalSeasonTop.current)
            .padding(horizontal = 20.dp).padding(bottom = 130.dp),
    ) {
        T("Ajustes", 30, FontWeight.ExtraBold, spacing = -0.03f, modifier = Modifier.padding(start = 4.dp, top = 28.dp))

        Label("Tu nombre")
        androidx.compose.foundation.text.BasicTextField(
            value = s.userName, onValueChange = { Repo.updateSettings(Repo.settings.copy(userName = it.take(20))) },
            singleLine = true,
            textStyle = androidx.compose.ui.text.TextStyle(
                fontFamily = Manrope, fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold, color = c.text,
            ),
            cursorBrush = androidx.compose.ui.graphics.SolidColor(c.accentInk),
            keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                capitalization = androidx.compose.ui.text.input.KeyboardCapitalization.Words,
            ),
            modifier = Modifier.fillMaxWidth().height(54.dp).card(c, 18.dp, elevated = false),
            decorationBox = { inner ->
                Box(Modifier.padding(horizontal = 18.dp), contentAlignment = Alignment.CenterStart) {
                    if (s.userName.isEmpty()) T("Para saludarte en la pantalla de inicio", 15, color = c.muted)
                    inner()
                }
            },
        )

        Label("Color de la app · ${Accents[s.accent.coerceIn(0, Accents.lastIndex)].name}")
        Row(
            Modifier.fillMaxWidth().card(c, 22.dp, elevated = false).padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Accents.forEachIndexed { i, p ->
                val sel = i == s.accent
                Box(
                    Modifier.size(38.dp).clip(CircleShape)
                        .border(if (sel) 3.dp else 0.dp, if (sel) c.text else Color.Transparent, CircleShape)
                        .padding(if (sel) 5.dp else 0.dp)
                        .clip(CircleShape).background(p.accent)
                        .clickable(onClickLabel = p.name) { Repo.updateSettings(s.copy(accent = i)) },
                    contentAlignment = Alignment.Center,
                ) { if (sel) Icon(Ic.check, null, tint = Color.White, modifier = Modifier.size(14.dp)) }
            }
        }

        Label("Decoración de temporada")
        val seasonOpts = listOf("✨ Automática", "Ninguna") + Season.entries.map { "${it.icon} ${it.label}" }
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            seasonOpts.forEachIndexed { i, o -> Chip(o, s.season == i) { Repo.updateSettings(s.copy(season = i)) } }
        }
        T(
            "En automático, Ritmo se decora sola en Navidad, Año Nuevo, Halloween, San Valentín y en los cumpleaños.",
            12, color = c.muted, modifier = Modifier.padding(start = 4.dp, top = 8.dp),
        )
        SettingLine("Animaciones de fiesta", "Nieve, confeti, corazones y más", s.effects) {
            Repo.updateSettings(s.copy(effects = it))
        }

        Label("Tu cumpleaños")
        var pickBirth by remember { mutableStateOf(false) }
        Row(
            Modifier.fillMaxWidth().card(c, 18.dp, elevated = false).clickable { pickBirth = true }.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            androidx.compose.material3.Text("🎂", fontSize = 20.sp)
            Spacer(Modifier.width(12.dp))
            T(
                if (s.birthMonth == 0) "Elegir fecha (ese día habrá fiesta)"
                else java.time.LocalDate.of(2000, s.birthMonth, s.birthDay).format(java.time.format.DateTimeFormatter.ofPattern("d 'de' MMMM", Es)),
                15, FontWeight.Bold, modifier = Modifier.weight(1f),
            )
            T("Cambiar", 13, FontWeight.Bold, c.accentInk)
        }
        if (pickBirth) BirthdayDialog(s.birthMonth, s.birthDay, onPick = { m, d ->
            Repo.updateSettings(Repo.settings.copy(birthMonth = m, birthDay = d)); pickBirth = false
        }, onDismiss = { pickBirth = false })

        Label("Apariencia")
        Segmented(listOf("Sistema", "Claro", "Oscuro"), s.theme) { Repo.updateSettings(s.copy(theme = it)) }

        Label("La semana empieza el")
        Segmented(listOf("Lunes", "Domingo"), if (s.weekStartsSunday) 1 else 0) {
            Repo.updateSettings(s.copy(weekStartsSunday = it == 1))
        }

        Label("Cómo suenan las alarmas")
        Column(Modifier.fillMaxWidth().card(c, 26.dp)) {
            Column(Modifier.padding(18.dp)) {
                Row {
                    T("Volumen", 15, FontWeight.Bold, modifier = Modifier.weight(1f))
                    T("${(s.volume * 100).toInt()}%", 14, FontWeight.ExtraBold)
                }
                Slider(
                    value = s.volume, onValueChange = { Repo.updateSettings(s.copy(volume = it)) },
                    valueRange = 0.1f..1f,
                    colors = SliderDefaults.colors(
                        thumbColor = Color.White, activeTrackColor = c.accent, inactiveTrackColor = c.toggleOff,
                    ),
                )
            }
            Divider(c)
            SwitchRow("Subir volumen poco a poco", "Empieza suave durante 30 s", s.gradual) { Repo.updateSettings(s.copy(gradual = it)) }
            Divider(c)
            SwitchRow("Vibrar", null, s.vibrate) { Repo.updateSettings(s.copy(vibrate = it)) }
            Divider(c)
            Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                T("Posponer", 15, FontWeight.Bold)
                Segmented(listOf("5 min", "10 min", "15 min"), listOf(5, 10, 15).indexOf(s.snooze).coerceAtLeast(0)) {
                    Repo.updateSettings(s.copy(snooze = listOf(5, 10, 15)[it]))
                }
            }
        }

        Spacer(Modifier.height(14.dp))
        OutlineButton("Probar cómo suena", Ic.play) { AlarmActions.test(ctx) }
        Spacer(Modifier.height(10.dp))
        OutlineButton("Ver el tutorial otra vez", Ic.sun) { onTutorial() }

        // Permisos que necesita una alarma para sonar siempre
        key(tick) {
            val nm = ctx.getSystemService(NotificationManager::class.java)
            val am = ctx.getSystemService(AlarmManager::class.java)
            val pkg = Uri.parse("package:${ctx.packageName}")
            val items = buildList {
                if (!nm.areNotificationsEnabled()) add(
                    Triple("Permitir notificaciones", "Sin esto la alarma no puede avisarte",
                        Intent(AndroidSettings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(AndroidSettings.EXTRA_APP_PACKAGE, ctx.packageName)),
                )
                if (Build.VERSION.SDK_INT >= 31 && !am.canScheduleExactAlarms()) add(
                    Triple("Permitir alarmas exactas", "Para que suene justo a la hora",
                        Intent(AndroidSettings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, pkg)),
                )
                if (Build.VERSION.SDK_INT >= 34 && !nm.canUseFullScreenIntent()) add(
                    Triple("Mostrar en pantalla completa", "Para ver la alarma con el teléfono bloqueado",
                        Intent(AndroidSettings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT, pkg)),
                )
            }
            if (items.isNotEmpty()) {
                Label("Permisos pendientes")
                Column(Modifier.fillMaxWidth().card(c, 26.dp)) {
                    items.forEachIndexed { i, (t, sub, intent) ->
                        if (i > 0) Divider(c)
                        Row(
                            Modifier.fillMaxWidth().clickable {
                                try { ctx.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) } catch (_: Exception) {
                                    ctx.startActivity(Intent(AndroidSettings.ACTION_APPLICATION_DETAILS_SETTINGS, pkg).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                                }
                            }.padding(18.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(Modifier.size(10.dp).clip(CircleShape).background(Color(0xFFE5664A)))
                            Spacer(Modifier.width(14.dp))
                            Column(Modifier.weight(1f)) {
                                T(t, 15, FontWeight.Bold)
                                T(sub, 12, color = c.muted)
                            }
                            Icon(Ic.chevron, null, tint = c.muted, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }

        T("Ritmo 1.3", 12, color = c.muted, modifier = Modifier.padding(top = 26.dp).fillMaxWidth(),
            align = androidx.compose.ui.text.style.TextAlign.Center)
    }
}

@Composable
private fun Divider(c: RColors) = Box(Modifier.fillMaxWidth().height(1.dp).background(c.divider))

@Composable
private fun SwitchRow(title: String, sub: String?, on: Boolean, onChange: (Boolean) -> Unit) {
    val c = LocalR.current
    Row(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 16.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            T(title, 15, FontWeight.Bold)
            if (sub != null) T(sub, 12, color = c.muted)
        }
        Toggle(on, title, onChange)
    }
}

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
private fun BirthdayDialog(month: Int, day: Int, onPick: (Int, Int) -> Unit, onDismiss: () -> Unit) {
    val c = LocalR.current
    val init = if (month == 0) java.time.LocalDate.now() else java.time.LocalDate.of(2000, month, day)
    val state = androidx.compose.material3.rememberDatePickerState(
        initialSelectedDateMillis = init.atStartOfDay().toInstant(java.time.ZoneOffset.UTC).toEpochMilli(),
    )
    androidx.compose.material3.DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            androidx.compose.material3.TextButton(onClick = {
                state.selectedDateMillis?.let { ms ->
                    val d = java.time.Instant.ofEpochMilli(ms).atZone(java.time.ZoneOffset.UTC).toLocalDate()
                    onPick(d.monthValue, d.dayOfMonth)
                } ?: onDismiss()
            }) { T("Listo", 15, FontWeight.Bold, c.accentInk) }
        },
        dismissButton = { androidx.compose.material3.TextButton(onClick = onDismiss) { T("Cancelar", 15, FontWeight.Bold, c.muted) } },
        colors = androidx.compose.material3.DatePickerDefaults.colors(containerColor = c.card),
    ) {
        androidx.compose.material3.DatePicker(
            state,
            colors = androidx.compose.material3.DatePickerDefaults.colors(
                containerColor = c.card, selectedDayContainerColor = c.accent, todayDateBorderColor = c.accentInk,
                todayContentColor = c.accentInk, dayContentColor = c.text, weekdayContentColor = c.muted,
                titleContentColor = c.muted, headlineContentColor = c.text,
                yearContentColor = c.text, selectedYearContainerColor = c.accent,
            ),
        )
    }
}
