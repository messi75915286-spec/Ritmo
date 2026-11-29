package com.ritmo.app

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import java.time.LocalDateTime
import java.time.ZoneId

const val EXTRA_ID = "alarm_id"
const val ACTION_SNOOZE = "com.ritmo.app.SNOOZE"
const val ACTION_DONE = "com.ritmo.app.DONE"

object Scheduler {
    private fun code(id: Long) = (id xor (id ushr 32)).toInt()

    /** Próxima vez que debe sonar, estrictamente después de [from]; null si ya pasó. */
    fun nextTrigger(a: Alarm, from: LocalDateTime = LocalDateTime.now()): LocalDateTime? {
        if (a.days.isEmpty()) {
            val d = a.date
            if (d != null) {
                val t = java.time.LocalDate.ofEpochDay(d).atTime(a.hour, a.minute)
                return if (t.isAfter(from)) t else null
            }
            val base = from.toLocalDate().atTime(a.hour, a.minute)
            return if (base.isAfter(from)) base else base.plusDays(1)
        }
        val base = from.toLocalDate().atTime(a.hour, a.minute)
        for (i in 0..7) {
            val c = base.plusDays(i.toLong())
            if (c.dayOfWeek.value in a.days && c.isAfter(from)) return c
        }
        return base.plusDays(7)
    }

    private fun pending(ctx: Context, id: Long, req: Int): PendingIntent =
        PendingIntent.getBroadcast(
            ctx, req,
            Intent(ctx, AlarmReceiver::class.java).putExtra(EXTRA_ID, id),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

    private fun setAt(ctx: Context, millis: Long, pi: PendingIntent) {
        val am = ctx.getSystemService(AlarmManager::class.java)
        val show = PendingIntent.getActivity(
            ctx, 0, Intent(ctx, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        try {
            if (Build.VERSION.SDK_INT < 31 || am.canScheduleExactAlarms()) {
                am.setAlarmClock(AlarmManager.AlarmClockInfo(millis, show), pi)
            } else {
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, millis, pi)
            }
        } catch (e: SecurityException) {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, millis, pi)
        }
    }

    fun schedule(ctx: Context, a: Alarm, from: LocalDateTime = LocalDateTime.now()) {
        val next = if (a.enabled) nextTrigger(a, from) else null
        if (next == null) { cancel(ctx, a); return }
        val t = next.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        setAt(ctx, t, pending(ctx, a.id, code(a.id)))
    }

    fun snooze(ctx: Context, id: Long, minutes: Int) {
        val t = System.currentTimeMillis() + minutes * 60_000L
        setAt(ctx, t, pending(ctx, id, code(id) + 7))
    }

    fun cancel(ctx: Context, a: Alarm) {
        val am = ctx.getSystemService(AlarmManager::class.java)
        am.cancel(pending(ctx, a.id, code(a.id)))
        am.cancel(pending(ctx, a.id, code(a.id) + 7))
    }

    fun rescheduleAll(ctx: Context) {
        Repo.alarms.forEach { schedule(ctx, it) }
        Repo.dates.forEach { scheduleDate(ctx, it) }
    }

    // ---------- Avisos de fechas especiales (9:00 de ese día) ----------

    private fun datePending(ctx: Context, d: SpecialDate): PendingIntent = PendingIntent.getBroadcast(
        ctx, ("fecha" + d.id).hashCode(),
        Intent(ctx, ReminderReceiver::class.java).putExtra(EXTRA_ID, d.id),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    fun scheduleDate(ctx: Context, d: SpecialDate, from: LocalDateTime = LocalDateTime.now()) {
        if (!d.remind || d.builtin) { cancelDate(ctx, d); return }
        var at = d.next(from.toLocalDate()).atTime(9, 0)
        if (!at.isAfter(from)) at = d.next(from.toLocalDate().plusDays(1)).atTime(9, 0)
        val ms = at.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        val am = ctx.getSystemService(AlarmManager::class.java)
        am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, ms, datePending(ctx, d))
    }

    fun cancelDate(ctx: Context, d: SpecialDate) {
        ctx.getSystemService(AlarmManager::class.java).cancel(datePending(ctx, d))
    }
}

class AlarmReceiver : BroadcastReceiver() {
    override fun onReceive(ctx: Context, intent: Intent) {
        val id = intent.getLongExtra(EXTRA_ID, 0L)
        ContextCompat.startForegroundService(
            ctx, Intent(ctx, AlarmService::class.java).putExtra(EXTRA_ID, id),
        )
    }
}

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(ctx: Context, intent: Intent) {
        Repo.init(ctx)
        val d = Repo.dates.firstOrNull { it.id == intent.getLongExtra(EXTRA_ID, 0L) } ?: return
        val nm = ctx.getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(NotificationChannel("fechas", "Fechas especiales", NotificationManager.IMPORTANCE_DEFAULT))
        val today = java.time.LocalDate.now()
        val years = d.yearsOn(today)
        val title = when (d.type) {
            0 -> "${d.emoji} Hoy es el cumpleaños de ${d.title}"
            1 -> "${d.emoji} Hoy es el aniversario: ${d.title}"
            else -> "${d.emoji} Hoy: ${d.title}"
        }
        val text = when {
            years != null && d.type == 0 -> "Cumple $years años. ¡No olvides saludar!"
            years != null -> "Se cumplen $years años"
            else -> "Toca para ver tus fechas"
        }
        val open = PendingIntent.getActivity(
            ctx, 5, Intent(ctx, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val n = NotificationCompat.Builder(ctx, "fechas")
            .setSmallIcon(R.drawable.ic_stat_alarm)
            .setContentTitle(title).setContentText(text)
            .setContentIntent(open).setAutoCancel(true)
            .build()
        try { nm.notify(("fecha" + d.id).hashCode(), n) } catch (_: SecurityException) {}
        Scheduler.scheduleDate(ctx, d, LocalDateTime.now().plusHours(1))
    }
}

class ActionReceiver : BroadcastReceiver() {
    override fun onReceive(ctx: Context, intent: Intent) {
        Repo.init(ctx)
        when (intent.action) {
            ACTION_SNOOZE -> AlarmActions.snooze(ctx)
            ACTION_DONE -> AlarmActions.done(ctx)
        }
    }
}

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(ctx: Context, intent: Intent) {
        Repo.init(ctx)
        Scheduler.rescheduleAll(ctx)
    }
}

object AlarmActions {
    fun snooze(ctx: Context) {
        val id = Repo.ringingId
        if (id != null && id != Repo.TEST_ID) Scheduler.snooze(ctx, id, Repo.settings.snooze)
        stop(ctx)
    }

    fun done(ctx: Context) {
        val id = Repo.ringingId
        if (id != null && id != Repo.TEST_ID) Repo.setDone(id, true)
        stop(ctx)
    }

    fun stop(ctx: Context) {
        ctx.stopService(Intent(ctx, AlarmService::class.java))
        Repo.ringingId = null
    }

    fun test(ctx: Context) {
        ContextCompat.startForegroundService(
            ctx, Intent(ctx, AlarmService::class.java).putExtra(EXTRA_ID, Repo.TEST_ID),
        )
    }
}

class AlarmService : Service() {
    private var player: MediaPlayer? = null
    private var vibrator: Vibrator? = null
    private val handler = Handler(Looper.getMainLooper())

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        Repo.init(this)
        ring(intent?.getLongExtra(EXTRA_ID, 0L) ?: 0L)
        return START_NOT_STICKY
    }

    private fun ring(id: Long) {
        val test = id == Repo.TEST_ID
        val alarm = if (test) null else Repo.find(id)
        val title = alarm?.title?.ifBlank { "Alarma" } ?: "Prueba de alarma"

        startForegroundNow(title, alarm?.timeText ?: "", alarm?.challenge == true)
        if (!test && alarm == null) { stopSelf(); return }
        Repo.ringingId = id

        // Deja lista la próxima vez que debe sonar.
        if (alarm != null) {
            if (alarm.days.isEmpty() && alarm.date == null) Repo.replace(alarm.copy(enabled = false))
            else Scheduler.schedule(this, alarm, LocalDateTime.now().plusMinutes(1))
        }

        play(alarm?.soundUri ?: Repo.generalUri())
        if (Repo.settings.vibrate) vibrate()
        // Se calla sola después de 10 minutos.
        handler.postDelayed({ AlarmActions.stop(this) }, 10 * 60_000L)
    }

    private fun startForegroundNow(title: String, time: String, challenge: Boolean) {
        val nm = getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(
            NotificationChannel("alarmas", "Alarmas", NotificationManager.IMPORTANCE_HIGH).apply {
                setSound(null, null)
                enableVibration(false)
                lockscreenVisibility = android.app.Notification.VISIBILITY_PUBLIC
            },
        )
        val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        val full = PendingIntent.getActivity(
            this, 1,
            Intent(this, RingActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_USER_ACTION),
            flags,
        )
        val snooze = PendingIntent.getBroadcast(
            this, 2, Intent(this, ActionReceiver::class.java).setAction(ACTION_SNOOZE), flags,
        )
        val done = PendingIntent.getBroadcast(
            this, 3, Intent(this, ActionReceiver::class.java).setAction(ACTION_DONE), flags,
        )
        val b = NotificationCompat.Builder(this, "alarmas")
            .setSmallIcon(R.drawable.ic_stat_alarm)
            .setContentTitle(title)
            .setContentText(
                when {
                    challenge -> "Abre la alarma y resuelve la suma para apagarla"
                    time.isNotEmpty() -> "Son las $time"
                    else -> "Así sonará tu alarma"
                },
            )
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOngoing(true)
            .setFullScreenIntent(full, true)
            .setContentIntent(full)
            .addAction(0, "Posponer ${Repo.settings.snooze} min", snooze)
        if (!challenge) b.addAction(0, "¡Hecho!", done)
        val n = b.build()
        if (Build.VERSION.SDK_INT >= 29) {
            startForeground(42, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK)
        } else {
            startForeground(42, n)
        }
    }

    private fun createPlayer(uri: String): MediaPlayer? = try {
        MediaPlayer().apply {
            setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ALARM)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build(),
            )
            setDataSource(this@AlarmService, Uri.parse(uri))
            isLooping = true
            prepare()
        }
    } catch (e: Exception) { null }

    private fun play(uri: String) {
        player?.release()
        val p = createPlayer(uri) ?: createPlayer(Repo.builtins()[0].uri) ?: return
        player = p
        val target = Repo.settings.volume.coerceIn(0.05f, 1f)
        if (Repo.settings.gradual) {
            var step = 0
            val steps = 30
            p.setVolume(target / steps, target / steps)
            val r = object : Runnable {
                override fun run() {
                    step++
                    val v = target * minOf(1f, step.toFloat() / steps)
                    try { player?.setVolume(v, v) } catch (_: Exception) {}
                    if (step < steps) handler.postDelayed(this, 1000)
                }
            }
            handler.postDelayed(r, 1000)
        } else {
            p.setVolume(target, target)
        }
        p.start()
    }

    private fun vibrate() {
        val v = if (Build.VERSION.SDK_INT >= 31) {
            getSystemService(VibratorManager::class.java).defaultVibrator
        } else {
            @Suppress("DEPRECATION") getSystemService(Vibrator::class.java)
        }
        vibrator = v
        v.vibrate(VibrationEffect.createWaveform(longArrayOf(0, 600, 800), 0))
    }

    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)
        try { player?.stop() } catch (_: Exception) {}
        player?.release(); player = null
        vibrator?.cancel()
        Repo.ringingId = null
        super.onDestroy()
    }
}

/** Reproduce un sonido para escucharlo antes de elegirlo. */
object Preview {
    private var mp: MediaPlayer? = null
    var playing by mutableStateOf<String?>(null); private set

    fun toggle(ctx: Context, uri: String) {
        if (playing == uri) { stop(); return }
        stop()
        try {
            mp = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build(),
                )
                setDataSource(ctx, Uri.parse(uri))
                setOnCompletionListener { stop() }
                prepare()
                start()
            }
            playing = uri
        } catch (e: Exception) { stop() }
    }

    fun stop() {
        try { mp?.release() } catch (_: Exception) {}
        mp = null
        playing = null
    }
}
