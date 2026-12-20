@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package ru.soldatov.lab8.marsphotos

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import coil.request.ImageRequest
import ru.soldatov.lab8.marsphotos.model.MarsPhoto

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(SystemBarStyle.dark(0))
        setContent {
            val model: MarsViewModel = viewModel(factory = MarsViewModel.Factory)
            MarsPhotosApp(model.marsUiState, model::getMarsPhotos)
        }
    }
}

@Composable
fun MarsPhotosApp(state: MarsUiState, retry: () -> Unit) {
    val colors = if (isSystemInDarkTheme()) {
        darkColorScheme(primary = Color(0xFFD0BCFF))
    } else {
        lightColorScheme(primary = Color(0xFF6650A4), surface = Color(0xFFFFFBFE))
    }
    MaterialTheme(colorScheme = colors, shapes = Shapes(medium = RoundedCornerShape(16.dp))) {
        var selected by rememberSaveable { mutableStateOf<String?>(null) }
        val photos = (state as? MarsUiState.Success)?.photos.orEmpty()
        val open = selected?.let { id -> photos.find { it.id == id } }
        val grid = rememberLazyGridState()
        val scroll = TopAppBarDefaults.enterAlwaysScrollBehavior()
        BackHandler(enabled = open != null) { selected = null }
        Column(Modifier.fillMaxSize()) {
            // Отдельный фон строки состояния работает и при обязательном edge-to-edge.
            Spacer(Modifier.fillMaxWidth().windowInsetsTopHeight(WindowInsets.statusBars)
                .background(if (isSystemInDarkTheme()) Color(0xFF4F378B) else colors.primary))
            Scaffold(
                modifier = if (open == null) Modifier.nestedScroll(scroll.nestedScrollConnection) else Modifier,
                containerColor = colors.surface,
                topBar = {
                    CenterAlignedTopAppBar(
                        title = {
                            Text(stringResource(R.string.app_name), style = MaterialTheme.typography.headlineSmall)
                        },
                        navigationIcon = {
                            if (open != null) {
                                IconButton(onClick = { selected = null }, modifier = Modifier.testTag("back")) {
                                    Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.back))
                                }
                            }
                        },
                        windowInsets = WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal),
                        scrollBehavior = if (open == null) scroll else null
                    )
                }
            ) { padding ->
                if (open != null) {
                    PhotoImage(open, Modifier.padding(padding).fillMaxSize().testTag("viewer"), ContentScale.Fit)
                } else {
                    HomeScreen(state, retry, grid, padding) { selected = it }
                }
            }
        }
    }
}

@Composable
private fun HomeScreen(
    state: MarsUiState, retry: () -> Unit, grid: LazyGridState,
    padding: PaddingValues, show: (String) -> Unit
) {
    val body = Modifier.fillMaxSize().padding(padding)
    when (state) {
        MarsUiState.Loading -> LoadingScreen(body)
        MarsUiState.Error -> ErrorScreen(retry, body)
        is MarsUiState.Success -> if (state.photos.isEmpty()) {
            ErrorScreen(retry, body, stringResource(R.string.empty))
        } else {
            PhotosGridScreen(state.photos, grid, padding, show)
        }
    }
}

@Composable
private fun LoadingScreen(modifier: Modifier) {
    Box(modifier, contentAlignment = Alignment.Center) {
        Image(
            painterResource(R.drawable.loading_img), stringResource(R.string.loading),
            Modifier.size(200.dp).loadingRotation()
        )
    }
}

@Composable
private fun ErrorScreen(
    retry: () -> Unit, modifier: Modifier, message: String = stringResource(R.string.loading_failed)
) {
    Column(
        modifier.verticalScroll(rememberScrollState()).padding(vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(Icons.Filled.CloudOff, null, Modifier.size(100.dp), tint = Color(0xFFA9A9AC))
        Text(message, Modifier.padding(16.dp))
        Button(onClick = retry, modifier = Modifier.testTag("retry")) {
            Text(stringResource(R.string.retry))
        }
    }
}

@Composable
private fun PhotosGridScreen(
    photos: List<MarsPhoto>, grid: LazyGridState, padding: PaddingValues, show: (String) -> Unit
) {
    LazyVerticalGrid(
        columns = GridCells.Adaptive(150.dp), state = grid,
        modifier = Modifier.fillMaxSize().padding(horizontal = 4.dp),
        contentPadding = padding
    ) {
        items(photos, key = { it.id }) { photo ->
            MarsPhotoCard(
                photo, Modifier.padding(4.dp).fillMaxWidth().aspectRatio(1.5f),
                onOpen = { show(photo.id) }
            )
        }
    }
}

@Composable
private fun MarsPhotoCard(photo: MarsPhoto, modifier: Modifier, onOpen: () -> Unit) {
    Card(
        modifier = modifier.testTag("photo-${photo.id}"), onClick = onOpen,
        elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
    ) {
        PhotoImage(photo, Modifier.fillMaxSize(), ContentScale.Crop)
    }
}

@Composable
private fun PhotoImage(photo: MarsPhoto, modifier: Modifier, scale: ContentScale) {
    val context = LocalContext.current
    var attempt by remember(photo) { mutableIntStateOf(0) }
    key(photo, attempt) {
        var loading by remember { mutableStateOf(true) }
        var failed by remember { mutableStateOf(false) }
        val request = remember(context) {
            ImageRequest.Builder(context).data(photo.imgSrc).crossfade(true).build()
        }
        val canRetry = failed && scale == ContentScale.Fit
        val imageModifier = when {
            loading -> modifier.loadingRotation()
            canRetry -> modifier.clickable(onClickLabel = stringResource(R.string.retry_photo, photo.id)) {
                attempt++
            }
            else -> modifier
        }
        AsyncImage(
            model = request, modifier = imageModifier, contentScale = scale,
            contentDescription = stringResource(R.string.mars_photo, photo.id),
            placeholder = painterResource(R.drawable.loading_img),
            error = painterResource(R.drawable.ic_broken_image),
            onSuccess = { loading = false },
            onError = {
                loading = false
                failed = true
            }
        )
    }
}

@Composable
private fun Modifier.loadingRotation(): Modifier {
    val angle = rememberInfiniteTransition(label = "loading").animateFloat(
        initialValue = 0f, targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(1000, easing = LinearEasing)),
        label = "angle"
    )
    return graphicsLayer { rotationZ = angle.value }
}

@Preview(showBackground = true)
@Composable
private fun PhotosGridScreenPreview() {
    val samples = List(10) { MarsPhoto(it.toString(), "") }
    MarsPhotosApp(MarsUiState.Success(samples), retry = {})
}
