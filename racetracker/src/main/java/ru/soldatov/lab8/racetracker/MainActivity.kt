package ru.soldatov.lab8.racetracker

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.SystemBarStyle
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.DirectionsRun
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel

private val lime = Color(0xFFCAFA76)
private val sky = Color(0xFF83DBFF)
private val graphite = Color(0xFF10151C)
private val muted = Color(0xFFAFBAC8)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(SystemBarStyle.dark(0), SystemBarStyle.dark(0))
        setContent {
            MaterialTheme(colorScheme = darkColorScheme(primary = lime, onPrimary = graphite)) {
                RaceScreen(viewModel())
            }
        }
    }
}

@Composable
fun RaceScreen(race: RaceViewModel) {
    val running = race.phase == Phase.Running
    val heading = when (race.phase) {
        Phase.Ready -> "На старте"
        Phase.Running -> "Идёт забег"
        Phase.Paused -> "Пауза"
        Phase.Finished -> "Финиш"
    }
    Surface(color = graphite, contentColor = Color.White) {
        Column(
            modifier = Modifier.fillMaxSize().safeDrawingPadding()
                .verticalScroll(rememberScrollState()).padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                Modifier.widthIn(max = 540.dp).fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Flag, null, tint = lime)
                    Spacer(Modifier.width(8.dp))
                    Text("СПРИНТ  /  100 М", color = lime, fontWeight = FontWeight.Bold,
                        fontSize = 13.sp, letterSpacing = 1.8.sp)
                }
                Text(heading, fontWeight = FontWeight.Bold, fontSize = 38.sp, lineHeight = 44.sp)
                Lane(race.first, sky, race.winner == race.first.name)
                Lane(race.second, lime, race.winner == race.second.name)
                val difference = race.second.currentProgress - race.first.currentProgress
                val result = when {
                    race.winner != null -> "Победитель — ${race.winner}"
                    difference > 0 -> "Игрок 2 впереди на $difference м"
                    difference < 0 -> "Игрок 1 впереди на ${-difference} м"
                    race.phase == Phase.Ready -> "Оба игрока готовы к старту"
                    else -> "Игроки идут вровень"
                }
                Text(result, color = muted)
                Button(
                    onClick = race::toggle,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
                    shape = RoundedCornerShape(18.dp)
                ) {
                    Icon(if (running) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, null)
                    Spacer(Modifier.width(6.dp))
                    Text(when (race.phase) {
                        Phase.Paused -> "Продолжить"
                        Phase.Running -> "Пауза"
                        else -> "Старт"
                    }, fontSize = 18.sp)
                }
                OutlinedButton(
                    onClick = race::reset,
                    enabled = race.phase != Phase.Ready,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp),
                    shape = RoundedCornerShape(18.dp)
                ) {
                    Icon(Icons.Rounded.Refresh, null)
                    Spacer(Modifier.width(6.dp))
                    Text("Сброс")
                }
            }
        }
    }
}

@Composable
private fun Lane(runner: RaceParticipant, color: Color, winner: Boolean) {
    val position = runner.currentProgress
    val fraction = position.toFloat() / runner.maxProgress
    Surface(color = Color(0xFF1E2631), shape = RoundedCornerShape(22.dp)) {
        Column(Modifier.fillMaxWidth().padding(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.background(color, CircleShape).padding(8.dp)) {
                    Icon(Icons.AutoMirrored.Rounded.DirectionsRun, null, tint = graphite)
                }
                Text(runner.name, Modifier.padding(start = 12.dp).weight(1f),
                    fontWeight = FontWeight.SemiBold, fontSize = 18.sp, color = Color.White)
                if (winner) Icon(Icons.Rounded.EmojiEvents, "Победитель", tint = color)
                Text("$position%", fontSize = 26.sp, color = color, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(20.dp))
            LinearProgressIndicator(
                progress = { fraction }, modifier = Modifier.fillMaxWidth().height(10.dp),
                color = color, trackColor = Color(0xFF3B4655)
            )
            Canvas(Modifier.fillMaxWidth().padding(vertical = 6.dp).height(7.dp)) {
                for (step in 0..20) {
                    val x = size.width * step / 20
                    val height = if (step % 5 == 0) size.height else size.height * .45f
                    drawLine(muted, Offset(x, 0f), Offset(x, height), 1.dp.toPx())
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                listOf("0 м", "50 м", "100 м").forEach { Text(it, color = muted, fontSize = 12.sp) }
            }
        }
    }
}
