package ru.soldatov.lab8.racetracker

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DirectionsWalk
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent { RaceTrackerApp(viewModel()) }
    }
}

@Composable
fun RaceTrackerApp(race: RaceViewModel) {
    if (race.raceInProgress) {
        val runId = race.runId
        LaunchedEffect(race.first, race.second, runId) { race.runRace(runId) }
    }
    val colors = if (isSystemInDarkTheme()) {
        darkColorScheme(primary = Color(0xFFFFB695), onPrimary = Color(0xFF571F00),
            surface = Color(0xFF201A18), onSurface = Color(0xFFEDE0DB),
            surfaceVariant = Color(0xFF52443D))
    } else {
        lightColorScheme(primary = Color(0xFFA23F00), onPrimary = Color.White,
            surface = Color(0xFFFFFBFF), onSurface = Color(0xFF201A18),
            surfaceVariant = Color(0xFFF4DED5))
    }
    MaterialTheme(colorScheme = colors) {
        Surface(modifier = Modifier.fillMaxSize()) {
            RaceTrackerScreen(race)
        }
    }
}

@Composable
private fun RaceTrackerScreen(race: RaceViewModel) {
    val firstName = stringResource(R.string.player_one_name)
    val secondName = stringResource(R.string.player_two_name)
    Column(
        modifier = Modifier.fillMaxSize().safeDrawingPadding()
            .verticalScroll(rememberScrollState()).padding(horizontal = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(stringResource(R.string.run_a_race), style = MaterialTheme.typography.headlineSmall)
        Column(Modifier.fillMaxWidth().padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                Icons.AutoMirrored.Filled.DirectionsWalk, contentDescription = null,
                modifier = Modifier.padding(16.dp).size(200.dp)
            )
            Lane(firstName, race.first)
            Spacer(Modifier.height(24.dp))
            Lane(secondName, race.second)
            Spacer(Modifier.height(24.dp))
            if (race.phase == Phase.Finished) {
                val name = if (race.winner == race.first.name) firstName else secondName
                Text(stringResource(R.string.winner, name))
            }
            Spacer(Modifier.height(16.dp))
            Button(onClick = race::toggle, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(if (race.raceInProgress) R.string.pause else R.string.start))
            }
            Spacer(Modifier.height(16.dp))
            OutlinedButton(onClick = race::reset, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.reset))
            }
        }
    }
}

@Composable
private fun Lane(name: String, player: RaceParticipant) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(name)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            LinearProgressIndicator(
                progress = { player.progressFactor },
                modifier = Modifier.fillMaxWidth().height(16.dp).clip(RoundedCornerShape(4.dp)),
                trackColor = MaterialTheme.colorScheme.surfaceVariant,
                strokeCap = StrokeCap.Butt, gapSize = 0.dp, drawStopIndicator = {}
            )
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("${player.currentProgress}%")
                Text("${player.maxProgress}%")
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun LanePreview() {
    val name = stringResource(R.string.player_one_name)
    Lane(name, RaceParticipant(name, initialProgress = 40))
}
