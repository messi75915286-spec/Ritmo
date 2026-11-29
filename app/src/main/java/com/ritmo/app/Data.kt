package com.ritmo.app

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate

/**
 * Una alarma de la rutina.
 * days: 1 = lunes … 7 = domingo. Si days está vacío y date tiene valor, suena solo ese día.
 */
data class Alarm(
    val id: Long,
    val title: String,
    val hour: Int,
    val minute: Int,
    val days: Set<Int>,
    val enabled: Boolean = true,
    val category: Int = 0,
    val soundUri: String? = null,   // null = usa el sonido general
    val soundName: String? = null,
    val date: Long? = null,          // epochDay para un evento de un solo día
    val note: String = "",
    val challenge: Boolean = false,  // pedir una suma para apagarla
    val history: Set<Long> = emptySet(), // días (epochDay) en que se marcó como hecha
) {
    val minutesOfDay get() = hour * 60 + minute
    val timeText get() = "%02d:%02d".format(hour, minute)
    val isOneOff get() = days.isEmpty()

    fun isDoneOn(day: LocalDate) = day.toEpochDay() in history

    fun occursOn(day: LocalDate): Boolean = when {
        days.isNotEmpty() -> day.dayOfWeek.value in days
        date != null -> day.toEpochDay() == date
        else -> true // alarmas antiguas sin fecha
    }

    companion object {
        fun new(onDate: LocalDate? = null) = Alarm(
            id = System.currentTimeMillis(), title = "", hour = 7, minute = 0,
            days = if (onDate == null) setOf(1, 2, 3, 4, 5) else emptySet(),
            date = onDate?.toEpochDay(), category = 0,
        )
    }
}

data class Sound(val uri: String, val name: String, val builtin: Boolean)

data class Settings(
    val generalUri: String? = null,     // null = "Amanecer"
    val generalName: String? = null,
    val theme: Int = 0,                 // 0 sistema, 1 claro, 2 oscuro
    val snooze: Int = 5,
    val gradual: Boolean = true,
    val vibrate: Boolean = true,
    val volume: Float = 0.8f,
    val userName: String = "",
    val accent: Int = 0,
    val weekStartsSunday: Boolean = false,
)

/** Hechas y total de un día. */
data class DayStats(val done: Int, val total: Int) {
    val ratio get() = if (total == 0) 0f else done.toFloat() / total
    val complete get() = total > 0 && done >= total
}

object Repo {
    private lateinit var prefs: SharedPreferences
    private var pkg = "com.ritmo.app"
    private var loaded = false

    var alarms by mutableStateOf(listOf<Alarm>()); private set
    var settings by mutableStateOf(Settings()); private set
    var sounds by mutableStateOf(listOf<Sound>()); private set
    /** id de la alarma que está sonando ahora (TEST_ID para la prueba). */
    var ringingId by mutableStateOf<Long?>(null)

    const val TEST_ID = -1L

    fun init(ctx: Context) {
        if (loaded) return
        pkg = ctx.packageName
        prefs = ctx.applicationContext.getSharedPreferences("ritmo", Context.MODE_PRIVATE)
        val saved = prefs.getString("alarms", null)
        alarms = if (saved == null) seed() else parseAlarms(saved)
        settings = parseSettings(prefs.getString("settings", null))
        sounds = parseSounds(prefs.getString("sounds", null))
        loaded = true
        if (saved == null) saveAlarms()
    }

    fun builtins() = listOf(
        "amanecer" to "Amanecer", "pajaros" to "Pájaros",
        "campanas" to "Campanas", "clasico" to "Clásico",
    ).map { Sound("android.resource://$pkg/raw/${it.first}", it.second, true) }

    fun allSounds() = builtins() + sounds
    fun generalUri() = settings.generalUri ?: builtins()[0].uri
    fun generalName() = settings.generalName ?: builtins()[0].name
    fun find(id: Long) = alarms.firstOrNull { it.id == id }

    // ---------- Estadísticas ----------

    fun alarmsOn(day: LocalDate) = alarms.filter { it.occursOn(day) }.sortedBy { it.minutesOfDay }

    fun statsOn(day: LocalDate): DayStats {
        val list = alarms.filter { it.occursOn(day) && (it.enabled || it.isDoneOn(day)) }
        return DayStats(list.count { it.isDoneOn(day) }, list.size)
    }

    /** Días seguidos con toda la rutina hecha (hoy cuenta si ya está completo). */
    fun streak(today: LocalDate = LocalDate.now()): Int {
        var day = if (statsOn(today).complete) today else today.minusDays(1)
        var count = 0
        repeat(400) {
            val s = statsOn(day)
            when {
                s.total == 0 -> {}                // un día libre no rompe la racha
                s.complete -> count++
                else -> return count
            }
            day = day.minusDays(1)
        }
        return count
    }

    // ---------- Cambios ----------

    fun upsert(ctx: Context, a: Alarm) {
        alarms = (alarms.filter { it.id != a.id } + a).sortedBy { it.minutesOfDay }
        saveAlarms()
        Scheduler.schedule(ctx, a)
    }

    /** Guarda sin reprogramar (lo usa el servicio después de sonar). */
    fun replace(a: Alarm) {
        alarms = alarms.map { if (it.id == a.id) a else it }
        saveAlarms()
    }

    fun delete(ctx: Context, a: Alarm) {
        Scheduler.cancel(ctx, a)
        alarms = alarms.filter { it.id != a.id }
        saveAlarms()
    }

    fun setDone(id: Long, done: Boolean, day: LocalDate = LocalDate.now()) {
        val d = day.toEpochDay()
        alarms = alarms.map {
            if (it.id == id) it.copy(history = if (done) it.history + d else it.history - d) else it
        }
        saveAlarms()
    }

    fun updateSettings(s: Settings) {
        settings = s
        prefs.edit().putString("settings", JSONObject().apply {
            put("generalUri", s.generalUri ?: JSONObject.NULL)
            put("generalName", s.generalName ?: JSONObject.NULL)
            put("theme", s.theme); put("snooze", s.snooze)
            put("gradual", s.gradual); put("vibrate", s.vibrate)
            put("volume", s.volume.toDouble())
            put("userName", s.userName); put("accent", s.accent)
            put("weekStartsSunday", s.weekStartsSunday)
        }.toString()).apply()
    }

    fun setGeneral(s: Sound) = updateSettings(settings.copy(generalUri = s.uri, generalName = s.name))

    /** Todas las alarmas pasan a usar el sonido general. */
    fun applyGeneralToAll() {
        alarms = alarms.map { it.copy(soundUri = null, soundName = null) }
        saveAlarms()
    }

    fun addSound(s: Sound) {
        if (sounds.any { it.uri == s.uri }) return
        sounds = sounds + s
        saveSounds()
    }

    fun removeSound(s: Sound) {
        sounds = sounds.filter { it.uri != s.uri }
        saveSounds()
        if (settings.generalUri == s.uri) updateSettings(settings.copy(generalUri = null, generalName = null))
        alarms = alarms.map { if (it.soundUri == s.uri) it.copy(soundUri = null, soundName = null) else it }
        saveAlarms()
    }

    private fun seed() = listOf(
        Alarm(1, "Despertar", 6, 30, setOf(1, 2, 3, 4, 5), enabled = false, category = 0, challenge = true),
        Alarm(2, "Ejercicio", 7, 0, setOf(1, 3, 5), enabled = false, category = 1),
        Alarm(3, "Leer 20 minutos", 15, 30, (1..7).toSet(), enabled = false, category = 3),
        Alarm(4, "Desconectar pantallas", 22, 0, (1..7).toSet(), enabled = false, category = 6),
    )

    // ---------- Guardado ----------

    private fun saveAlarms() {
        val arr = JSONArray()
        alarms.forEach { a ->
            arr.put(JSONObject().apply {
                put("id", a.id); put("title", a.title); put("hour", a.hour); put("minute", a.minute)
                put("days", JSONArray(a.days.sorted())); put("enabled", a.enabled); put("category", a.category)
                put("soundUri", a.soundUri ?: JSONObject.NULL); put("soundName", a.soundName ?: JSONObject.NULL)
                put("date", a.date ?: JSONObject.NULL); put("note", a.note); put("challenge", a.challenge)
                // guardamos hasta ~1 año de historial
                put("history", JSONArray(a.history.sorted().takeLast(400)))
            })
        }
        prefs.edit().putString("alarms", arr.toString()).apply()
    }

    private fun saveSounds() {
        val arr = JSONArray()
        sounds.forEach { arr.put(JSONObject().put("uri", it.uri).put("name", it.name)) }
        prefs.edit().putString("sounds", arr.toString()).apply()
    }

    private fun JSONObject.optStr(k: String): String? = if (!has(k) || isNull(k)) null else optString(k)

    private fun parseAlarms(s: String): List<Alarm> = try {
        val arr = JSONArray(s)
        (0 until arr.length()).map { i ->
            val o = arr.getJSONObject(i)
            val d = o.getJSONArray("days")
            val hist = mutableSetOf<Long>()
            o.optJSONArray("history")?.let { h -> for (k in 0 until h.length()) hist += h.getLong(k) }
            val oldDone = o.optLong("doneDay", -1)          // versión 1.0
            if (oldDone >= 0) hist += oldDone
            Alarm(
                id = o.getLong("id"), title = o.getString("title"),
                hour = o.getInt("hour"), minute = o.getInt("minute"),
                days = (0 until d.length()).map { d.getInt(it) }.toSet(),
                enabled = o.optBoolean("enabled", true), category = o.optInt("category", 0),
                soundUri = o.optStr("soundUri"), soundName = o.optStr("soundName"),
                date = if (!o.has("date") || o.isNull("date")) null else o.getLong("date"),
                note = o.optString("note", ""), challenge = o.optBoolean("challenge", false),
                history = hist,
            )
        }.sortedBy { it.minutesOfDay }
    } catch (e: Exception) { emptyList() }

    private fun parseSettings(s: String?): Settings {
        if (s == null) return Settings()
        return try {
            val o = JSONObject(s)
            Settings(
                generalUri = o.optStr("generalUri"), generalName = o.optStr("generalName"),
                theme = o.optInt("theme", 0), snooze = o.optInt("snooze", 5),
                gradual = o.optBoolean("gradual", true), vibrate = o.optBoolean("vibrate", true),
                volume = o.optDouble("volume", 0.8).toFloat(),
                userName = o.optString("userName", ""), accent = o.optInt("accent", 0),
                weekStartsSunday = o.optBoolean("weekStartsSunday", false),
            )
        } catch (e: Exception) { Settings() }
    }

    private fun parseSounds(s: String?): List<Sound> {
        if (s == null) return emptyList()
        return try {
            val arr = JSONArray(s)
            (0 until arr.length()).map {
                val o = arr.getJSONObject(it)
                Sound(o.getString("uri"), o.getString("name"), false)
            }
        } catch (e: Exception) { emptyList() }
    }
}
