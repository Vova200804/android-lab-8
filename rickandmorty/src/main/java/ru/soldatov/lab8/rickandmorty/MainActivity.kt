package ru.soldatov.lab8.rickandmorty

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import kotlinx.coroutines.flow.first

private val sea = Color(0xFF006958)
private val ink = Color(0xFF102E2C)
private val gray = Color(0xFF526965)
private val mist = Color(0xFFF0F6F4)
private val mint = Color(0xFFCCEFE2)
private val shape = RoundedCornerShape(20.dp)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(SystemBarStyle.light(0, 0), SystemBarStyle.dark(0xFF102E2C.toInt()))
        val sources = (application as LabApplication).sources
        setContent {
            val people = viewModel { PeopleViewModel(sources) }
            val details = viewModel { DetailsViewModel(sources) }
            CatalogApp(people, details)
        }
    }
}

@Composable
fun CatalogApp(people: PeopleViewModel, details: DetailsViewModel) {
    val directory by people.state.collectAsStateWithLifecycle()
    val card by details.state.collectAsStateWithLifecycle()
    val person = card.person
    // Позиция списка сохраняется, пока открыта карточка.
    val scroll = key(directory.demo) { rememberLazyListState() }
    BackHandler(enabled = person != null, onBack = details::close)
    MaterialTheme(colorScheme = lightColorScheme(primary = sea, onPrimary = Color.White)) {
        Surface(color = mist, contentColor = ink) {
            Column(
                Modifier.fillMaxSize().safeDrawingPadding(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Column(Modifier.widthIn(max = 680.dp).fillMaxSize()) {
                    if (person == null) {
                        PeopleScreen(directory, scroll, people::nextPage, people::restart) {
                            details.open(it, directory.demo)
                        }
                    } else {
                        DetailsScreen(person, card, details::close) { details.open(person, card.demo) }
                    }
                }
            }
        }
    }
}

@Composable
private fun PeopleScreen(
    state: PeopleState, scroll: LazyListState, next: () -> Unit,
    restart: (Boolean) -> Unit, open: (Person) -> Unit
) {
    Row(
        Modifier.fillMaxWidth().padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text("РИК И МОРТИ", color = sea, fontSize = 12.sp,
                fontWeight = FontWeight.Bold, letterSpacing = 1.8.sp)
            Text("Персонажи", fontWeight = FontWeight.Bold, fontSize = 30.sp, lineHeight = 36.sp)
        }
        if (state.demo) {
            TextButton(onClick = { restart(false) }) { Text("В сеть") }
        } else if (state.people.isNotEmpty()) {
            IconButton(onClick = { restart(false) }) { Icon(Icons.Rounded.Refresh, "Обновить") }
        }
    }
    if (state.people.isEmpty()) {
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            if (state.loading) {
                CircularProgressIndicator()
                Text("Загружаем персонажей…", Modifier.padding(16.dp))
            } else {
                Icon(Icons.Rounded.CloudOff, null, Modifier.size(56.dp), tint = sea)
                val title = if (state.error == null) "Список пуст" else "Список недоступен"
                Text(title, Modifier.padding(top = 16.dp), fontSize = 22.sp, fontWeight = FontWeight.Bold)
                Text(state.error ?: "Попробуйте обновить список.", Modifier.padding(12.dp),
                    textAlign = TextAlign.Center, color = gray)
                Button(onClick = { restart(false) }) { Text("Повторить") }
                if (!state.demo) {
                    TextButton(onClick = { restart(true) }) { Text("Открыть примеры") }
                }
            }
        }
        return
    }

    Row(
        Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, bottom = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        val label = if (state.demo) "Примеры" else "Загружено"
        Text("$label · ${state.people.size} из ${state.count}", color = sea,
            fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
        Text("Стр. ${state.page} из ${state.totalPages}", color = gray, fontSize = 14.sp)
    }
    LazyColumn(
        state = scroll, modifier = Modifier.fillMaxSize().testTag("people"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 20.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        items(state.people, key = { it.id }) { person ->
            Surface(onClick = { open(person) }, shape = shape, color = Color.White, contentColor = ink) {
                Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Portrait(person, Modifier.size(76.dp))
                    Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                        Text(person.name, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                        Text(translate(person.species), color = gray, fontSize = 14.sp)
                        Text(translate(person.status), color = statusColor(person.status),
                            fontSize = 13.sp, fontWeight = FontWeight.Medium)
                    }
                    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = gray)
                }
            }
        }
        item(key = "footer") {
            when {
                state.loading -> Busy()
                state.error != null -> Retry(state.error, next)
                state.page == state.totalPages -> Text("Конец списка", Modifier.fillMaxWidth(),
                    color = gray, textAlign = TextAlign.Center)
            }
        }
    }
    if (!state.loading && state.error == null && state.page < state.totalPages) {
        LaunchedEffect(scroll, state.page) {
            // Следующая страница понадобится через две строки.
            snapshotFlow { scroll.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: -1 }
                .first { it >= state.people.size - 3 }
            next()
        }
    }
}

@Composable
private fun DetailsScreen(person: Person, state: DetailsState, back: () -> Unit, retry: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = back) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, "К списку") }
        Text("Персонаж № ${person.id}", fontWeight = FontWeight.Bold, fontSize = 20.sp)
        Spacer(Modifier.weight(1f))
        if (state.demo) Text("Пример", Modifier.padding(end = 12.dp), color = sea)
    }
    LazyColumn(
        modifier = Modifier.testTag("details"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Surface(color = Color.White, contentColor = ink, shape = shape) {
                Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Portrait(person, Modifier.size(98.dp))
                        Column(Modifier.padding(start = 14.dp)) {
                            Text(person.name, fontWeight = FontWeight.Bold, fontSize = 22.sp, lineHeight = 26.sp)
                            Text(translate(person.species), color = gray)
                            Text(translate(person.status), color = statusColor(person.status))
                        }
                    }
                    HorizontalDivider(color = mist, thickness = 2.dp)
                    if (person.type.isNotBlank()) Field("Тип", person.type)
                    Field("Пол", translate(person.gender))
                    Field("Происхождение", translate(person.origin.name))
                    Field("Место", translate(person.location.name))
                }
            }
        }
        item {
            Text("Эпизоды · ${person.episode.size}", fontSize = 22.sp,
                modifier = Modifier.padding(vertical = 4.dp), fontWeight = FontWeight.Bold)
        }
        when {
            state.loading -> item { Busy() }
            state.error != null -> item { Retry(state.error, retry) }
            state.episodes.isEmpty() -> item { Text("Сведений об эпизодах нет", color = gray) }
            else -> items(state.episodes, key = { it.id }) { episode ->
                Row(
                    Modifier.fillMaxWidth().background(Color.White, RoundedCornerShape(14.dp)).padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(episode.episode, color = sea, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    Text(episode.name, Modifier.padding(start = 16.dp), color = ink)
                }
            }
        }
    }
}

@Composable
private fun Portrait(person: Person, modifier: Modifier) {
    var failed by remember(person.image) { mutableStateOf(false) }
    Box(modifier.clip(RoundedCornerShape(15.dp)).background(mint), Alignment.Center) {
        if (person.image.isEmpty() || failed) {
            val initials = person.name.split(" ").take(2).joinToString("") { it.take(1) }
            Text(initials, fontSize = 24.sp, fontWeight = FontWeight.Bold, color = sea)
        } else {
            AsyncImage(
                model = person.image, contentDescription = "Портрет ${person.name}",
                modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop,
                onError = { failed = true }
            )
        }
    }
}

@Composable
private fun Field(label: String, value: String) {
    Row(Modifier.fillMaxWidth()) {
        Text(label, Modifier.weight(.46f), color = gray, fontSize = 14.sp)
        Text(value, Modifier.weight(.54f), textAlign = TextAlign.End, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun Retry(message: String, retry: () -> Unit) {
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(message, textAlign = TextAlign.Center)
        TextButton(onClick = retry) { Text("Повторить") }
    }
}

@Composable
private fun Busy() {
    Box(Modifier.fillMaxWidth().padding(12.dp), Alignment.Center) {
        CircularProgressIndicator(Modifier.size(26.dp))
    }
}

private fun statusColor(status: String) = when (status) {
    "Alive" -> sea
    "Dead" -> Color(0xFFAC3645)
    else -> gray
}

private fun translate(value: String) = when (value) {
    "Human" -> "Человек"
    "Alien" -> "Пришелец"
    "Robot" -> "Робот"
    "Humanoid" -> "Гуманоид"
    "Animal" -> "Животное"
    "Mythological Creature" -> "Мифическое существо"
    "Disease" -> "Болезнь"
    "Cronenberg" -> "Кроненберг"
    "Poopybutthole" -> "Попибатхол"
    "Male" -> "Мужской"
    "Female" -> "Женский"
    "Genderless" -> "Без пола"
    "Alive" -> "В живых"
    "Dead" -> "Мёртв"
    "unknown", "" -> "Неизвестно"
    else -> value
}
