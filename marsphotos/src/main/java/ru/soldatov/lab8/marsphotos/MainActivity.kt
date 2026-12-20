package ru.soldatov.lab8.marsphotos

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import coil.request.ImageRequest

private val rust = Color(0xFFA03C23)
private val paper = Color(0xFFFCF6EF)
private val ink = Color(0xFF30231E)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(SystemBarStyle.light(0, 0), SystemBarStyle.dark(0xFF30231E.toInt()))
        val repository = (application as LabApplication).container.repository
        setContent {
            val model = viewModel { MarsViewModel(repository) }
            val state by model.state.collectAsStateWithLifecycle()
            MaterialTheme(colorScheme = lightColorScheme(primary = rust)) {
                MarsScreen(state, model::retry)
            }
        }
    }
}

@Composable
fun MarsScreen(state: MarsState, retry: () -> Unit) {
    var selected by rememberSaveable { mutableStateOf<String?>(null) }
    val photos = (state as? MarsState.Gallery)?.photos.orEmpty()
    val open = selected?.let { id -> photos.find { it.id == id } }
    val grid = rememberLazyGridState()
    BackHandler(enabled = open != null) { selected = null }
    Surface(color = paper, contentColor = ink) {
        Column(Modifier.fillMaxSize().safeDrawingPadding()) {
            Row(
                Modifier.fillMaxWidth().padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (open == null) {
                    Box(Modifier.background(rust, CircleShape).padding(10.dp)) {
                        Icon(Icons.Rounded.Public, null, tint = Color.White, modifier = Modifier.size(26.dp))
                    }
                } else {
                    IconButton(onClick = { selected = null }) {
                        Icon(Icons.Rounded.Close, "К галерее")
                    }
                }
                Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                    Text("MARS PHOTOS", color = rust, fontWeight = FontWeight.Bold,
                        fontSize = 12.sp, letterSpacing = 1.8.sp)
                    Text(if (open == null) "Снимки Марса" else "Снимок № ${open.id}",
                        fontSize = 24.sp, lineHeight = 28.sp, fontWeight = FontWeight.Bold)
                }
                if (open == null && photos.isNotEmpty()) {
                    IconButton(onClick = retry) { Icon(Icons.Rounded.Refresh, "Обновить") }
                }
            }
            when {
                state is MarsState.Loading -> Box(Modifier.fillMaxSize(), Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator()
                        Spacer(Modifier.height(20.dp))
                        Text("Загружаем галерею…")
                    }
                }
                state is MarsState.Error -> Notice("Галерея недоступна", state.message, retry)
                photos.isEmpty() -> Notice("Галерея пуста", "На сервере пока нет снимков.", retry)
                open != null -> PhotoImage(open, Modifier.fillMaxSize().padding(12.dp), ContentScale.Fit)
                else -> PhotosGrid(photos, grid) { selected = it }
            }
        }
    }
}

@Composable
private fun Notice(title: String, body: String, retry: () -> Unit) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(Icons.Rounded.BrokenImage, null, Modifier.size(52.dp), tint = rust)
        Spacer(Modifier.height(16.dp))
        Text(title, fontSize = 21.sp, fontWeight = FontWeight.SemiBold)
        Text(body, Modifier.padding(vertical = 12.dp), textAlign = TextAlign.Center)
        Button(onClick = retry) { Text("Повторить") }
    }
}

@Composable
private fun PhotosGrid(photos: List<MarsPhoto>, grid: LazyGridState, show: (String) -> Unit) {
    LazyVerticalGrid(
        columns = GridCells.Adaptive(150.dp), state = grid,
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(span = { GridItemSpan(maxLineSpan) }) {
            Text("Снимков в архиве · ${photos.size}", color = Color(0xFF755C50), fontSize = 14.sp)
        }
        items(photos, key = { it.id }) { photo ->
            Card(
                onClick = { show(photo.id) },
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFFEDE2D6)),
                elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
            ) {
                Box {
                    PhotoImage(photo, Modifier.fillMaxWidth().aspectRatio(1.5f), ContentScale.Crop)
                    Text("№ ${photo.id}", color = Color.White, fontSize = 12.sp,
                        modifier = Modifier.align(Alignment.BottomStart).padding(6.dp)
                            .background(Color.Black.copy(alpha = .64f), CircleShape)
                            .padding(horizontal = 8.dp, vertical = 2.dp))
                }
            }
        }
    }
}

@Composable
private fun PhotoImage(photo: MarsPhoto, modifier: Modifier, scale: ContentScale) {
    val context = LocalContext.current
    var attempt by remember(photo) { mutableIntStateOf(0) }
    Box(modifier, contentAlignment = Alignment.Center) {
        key(photo, attempt) {
            var loading by remember { mutableStateOf(true) }
            var failed by remember { mutableStateOf(false) }
            val request = remember(context) {
                ImageRequest.Builder(context).data(photo.imgSrc).crossfade(true).build()
            }
            AsyncImage(
                model = request, contentDescription = "Снимок Марса № ${photo.id}",
                modifier = Modifier.fillMaxSize(), contentScale = scale,
                onSuccess = { loading = false },
                onError = {
                    loading = false
                    failed = true
                }
            )
            if (loading) CircularProgressIndicator(Modifier.size(24.dp), strokeWidth = 2.dp)
            if (failed) {
                IconButton(onClick = { attempt++ }) {
                    Icon(Icons.Rounded.BrokenImage, "Загрузить снимок ${photo.id} повторно", tint = rust)
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun MarsGalleryPreview() {
    MarsScreen(MarsState.Gallery(List(10) { MarsPhoto(it.toString(), "") }), retry = {})
}
