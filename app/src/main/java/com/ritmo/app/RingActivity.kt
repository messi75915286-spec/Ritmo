package com.ritmo.app

import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

class RingActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= 27) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON)
        }
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        enableEdgeToEdge()
        Repo.init(this)
        setContent {
            val id = Repo.ringingId
            LaunchedEffect(id) { if (id == null) finish() }
            val alarm = id?.let { Repo.find(it) }
            RingScreen(
                title = alarm?.title?.ifBlank { "Alarma" } ?: "Prueba de alarma",
                category = alarm?.category ?: 3,
                sound = alarm?.soundName ?: Repo.generalName(),
                snooze = Repo.settings.snooze,
                onSnooze = { AlarmActions.snooze(this); finish() },
                onDone = { AlarmActions.done(this); finish() },
            )
        }
    }
}

@Composable
fun RingScreen(title: String, category: Int, sound: String, snooze: Int, onSnooze: () -> Unit, onDone: () -> Unit) {
    val bg = Color(0xFF17162A)
    val lilac = Color(0xFFA9A6FF)
    val now = rememberNow()
    val pulse = rememberInfiniteTransition(label = "pulse")
    val p1 by pulse.animateFloat(0f, 1f, infiniteRepeatable(tween(2400, easing = LinearOutSlowInEasing)), label = "p1")
    val p2 by pulse.animateFloat(0f, 1f, infiniteRepeatable(tween(2400, easing = LinearOutSlowInEasing), initialStartOffset = StartOffset(1200)), label = "p2")

    Box(
        Modifier.fillMaxSize().background(bg).drawBehind {
            drawCircle(
                Brush.radialGradient(listOf(Color(0x597C79FF), Color.Transparent), center = Offset(size.width / 2, size.height * 0.42f), radius = size.width * 0.75f),
                radius = size.width * 0.75f, center = Offset(size.width / 2, size.height * 0.42f),
            )
        },
    ) {
        Column(
            Modifier.fillMaxSize().systemBarsPadding().padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(Modifier.height(48.dp))
            T(now.format(DateTimeFormatter.ofPattern("EEEE, d 'de' MMMM", Es)).replaceFirstChar { it.uppercase() }, 14, FontWeight.SemiBold, Color(0xFFB9B7D4))
            T(now.format(DateTimeFormatter.ofPattern("HH:mm")), 92, FontWeight.ExtraBold, Color.White, spacing = -0.05f)

            Spacer(Modifier.height(36.dp))
            Box(Modifier.size(220.dp), contentAlignment = Alignment.Center) {
                listOf(p1, p2).forEach { p ->
                    Box(
                        Modifier.fillMaxSize().scale(0.7f + 0.55f * p).alpha(0.55f * (1f - p))
                            .border(2.dp, lilac, CircleShape),
                    )
                }
                Box(
                    Modifier.size(132.dp).shadow(30.dp, RoundedCornerShape(44.dp), spotColor = lilac)
                        .clip(RoundedCornerShape(44.dp)).background(lilac),
                    contentAlignment = Alignment.Center,
                ) { Icon(cat(category).icon, null, tint = bg, modifier = Modifier.size(54.dp)) }
            }

            Spacer(Modifier.height(32.dp))
            T(title, 28, FontWeight.ExtraBold, Color.White, spacing = -0.02f, maxLines = 2,
                align = androidx.compose.ui.text.style.TextAlign.Center)
            Spacer(Modifier.height(12.dp))
            Row(
                Modifier.clip(CircleShape).background(Color(0x14FFFFFF)).padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Ic.music, null, tint = lilac, modifier = Modifier.size(14.dp))
                Spacer(Modifier.width(8.dp))
                T(sound, 13, color = Color(0xFFE4E2EE), maxLines = 1)
            }

            Spacer(Modifier.weight(1f))
            Row(
                Modifier.fillMaxWidth().height(60.dp).clip(RoundedCornerShape(22.dp)).background(Color(0x1AFFFFFF))
                    .clickable(onClick = onSnooze),
                horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Ic.snooze, null, tint = Color.White, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(10.dp))
                T("Posponer $snooze min", 16, FontWeight.Bold, Color.White)
            }
            Spacer(Modifier.height(12.dp))
            Row(
                Modifier.fillMaxWidth().height(64.dp).clip(RoundedCornerShape(22.dp)).background(Color.White)
                    .clickable(onClick = onDone),
                horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Ic.check, null, tint = bg, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(10.dp))
                T("¡Hecho!", 17, FontWeight.ExtraBold, bg)
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}
