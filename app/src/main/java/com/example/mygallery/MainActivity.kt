package com.example.mygallery

import android.Manifest
import android.app.Activity
import android.app.UiModeManager
import android.content.ContentUris
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import android.text.format.Formatter
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.browser.customtabs.CustomTabColorSchemeParams
import androidx.browser.customtabs.CustomTabsIntent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.PlayCircleFilled
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.core.content.ContextCompat
import coil.ImageLoader
import coil.compose.AsyncImage
import coil.decode.VideoFrameDecoder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

data class MediaItem(
    val id: Long,
    val uri: Uri,
    val name: String,
    val folderName: String,
    val dateAdded: Long,
    val size: Long,
    val width: Int,
    val height: Int,
    val durationMs: Long,
    val isVideo: Boolean
)

private val GoogleDarkScheme = darkColorScheme(
    primary = Color(0xFF8AB4F8),
    onPrimary = Color(0xFF002D6F),
    primaryContainer = Color(0xFF1F3760),
    onPrimaryContainer = Color(0xFFD2E3FC),
    background = Color(0xFF121316),
    surface = Color(0xFF121316),
    surfaceVariant = Color(0xFF1E2025),
    onBackground = Color(0xFFE3E3E3),
    onSurface = Color(0xFFE3E3E3),
    onSurfaceVariant = Color(0xFF9AA0A6)
)

fun isTvDevice(context: Context): Boolean {
    val uiModeManager = context.getSystemService(Context.UI_MODE_SERVICE) as? UiModeManager
    return uiModeManager?.currentModeType == Configuration.UI_MODE_TYPE_TELEVISION
}

fun openGooglePhotos(context: Context) {
    val url = Uri.parse("https://photos.google.com")
    try {
        val colorParams = CustomTabColorSchemeParams.Builder()
            .setToolbarColor(android.graphics.Color.parseColor("#121316"))
            .build()
        val customTabsIntent = CustomTabsIntent.Builder()
            .setDefaultColorSchemeParams(colorParams)
            .setShowTitle(true)
            .build()
        customTabsIntent.launchUrl(context, url)
    } catch (e: Exception) {
        try {
            context.startActivity(Intent(Intent.ACTION_VIEW, url))
        } catch (ex: Exception) {
            Toast.makeText(context, "Browser nathi malyu", Toast.LENGTH_SHORT).show()
        }
    }
}

fun formatDateHeader(timestampSec: Long): String {
    val itemCal = Calendar.getInstance().apply { timeInMillis = timestampSec * 1000L }
    val todayCal = Calendar.getInstance()
    val yesterdayCal = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -1) }

    return when {
        itemCal.get(Calendar.YEAR) == todayCal.get(Calendar.YEAR) &&
                itemCal.get(Calendar.DAY_OF_YEAR) == todayCal.get(Calendar.DAY_OF_YEAR) -> "Today"
        itemCal.get(Calendar.YEAR) == yesterdayCal.get(Calendar.YEAR) &&
                itemCal.get(Calendar.DAY_OF_YEAR) == yesterdayCal.get(Calendar.DAY_OF_YEAR) -> "Yesterday"
        itemCal.get(Calendar.YEAR) == todayCal.get(Calendar.YEAR) ->
            SimpleDateFormat("EEE, d MMM", Locale.getDefault()).format(Date(timestampSec * 1000L))
        else ->
            SimpleDateFormat("d MMM yyyy", Locale.getDefault()).format(Date(timestampSec * 1000L))
    }
}

fun formatDuration(ms: Long): String {
    val totalSec = ms / 1000
    val min = totalSec / 60
    val sec = totalSec % 60
    return String.format(Locale.getDefault(), "%d:%02d", min, sec)
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(colorScheme = GoogleDarkScheme) {
                GalleryApp()
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GalleryApp() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val isTv = remember { isTvDevice(context) }

    val imageLoader = remember {
        ImageLoader.Builder(context)
            .components { add(VideoFrameDecoder.Factory()) }
            .build()
    }

    val permissions = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        arrayOf(Manifest.permission.READ_MEDIA_IMAGES, Manifest.permission.READ_MEDIA_VIDEO)
    } else {
        arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE)
    }

    var hasPermission by remember {
        mutableStateOf(
            permissions.all {
                ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED
            }
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        hasPermission = result.values.any { it }
    }

    var allMedia by remember { mutableStateOf<List<MediaItem>>(emptyList()) }
    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Photos, 1 = Folders
    var selectedFolder by remember { mutableStateOf<String?>(null) }
    var viewerItems by remember { mutableStateOf<List<MediaItem>?>(null) }
    var viewerStartIndex by remember { mutableIntStateOf(0) }

    fun refreshMedia() {
        scope.launch {
            allMedia = loadAllMedia(context)
        }
    }

    LaunchedEffect(hasPermission) {
        if (hasPermission) refreshMedia()
    }

    val deleteLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            Toast.makeText(context, "Deleted", Toast.LENGTH_SHORT).show()
            viewerItems = null
            refreshMedia()
        }
    }

    fun deleteMedia(item: MediaItem) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val pi = MediaStore.createDeleteRequest(context.contentResolver, listOf(item.uri))
            deleteLauncher.launch(IntentSenderRequest.Builder(pi.intentSender).build())
        } else {
            try {
                context.contentResolver.delete(item.uri, null, null)
                Toast.makeText(context, "Deleted", Toast.LENGTH_SHORT).show()
                viewerItems = null
                refreshMedia()
            } catch (e: Exception) {
                Toast.makeText(context, "Delete failed", Toast.LENGTH_SHORT).show()
            }
        }
    }

    if (viewerItems != null) {
        BackHandler { viewerItems = null }
        FullScreenViewer(
            items = viewerItems!!,
            startIndex = viewerStartIndex,
            imageLoader = imageLoader,
            onClose = { viewerItems = null },
            onDelete = { deleteMedia(it) }
        )
        return
    }

    if (selectedFolder != null) {
        BackHandler { selectedFolder = null }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                ),
                title = {
                    Text(
                        text = selectedFolder ?: if (selectedTab == 0) "Gallery" else "Folders",
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Medium
                    )
                },
                navigationIcon = {
                    if (selectedFolder != null) {
                        IconButton(onClick = { selectedFolder = null }) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                        }
                    }
                },
                actions = {
                    IconButton(onClick = { openGooglePhotos(context) }) {
                        Icon(
                            imageVector = Icons.Default.Cloud,
                            contentDescription = "Google Backup Photos",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            )
        },
        bottomBar = {
            if (selectedFolder == null) {
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                    tonalElevation = 0.dp
                ) {
                    NavigationBarItem(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        icon = { Icon(Icons.Default.PhotoLibrary, contentDescription = "Photos") },
                        label = { Text("Photos") }
                    )
                    NavigationBarItem(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        icon = { Icon(Icons.Default.Folder, contentDescription = "Folders") },
                        label = { Text("Folders") }
                    )
                    NavigationBarItem(
                        selected = false,
                        onClick = { openGooglePhotos(context) },
                        icon = { Icon(Icons.Default.Cloud, contentDescription = "Google Backup") },
                        label = { Text("Google Backup") }
                    )
                }
            }
        }
    ) { padding ->
        if (!hasPermission) {
            Box(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Default.PhotoLibrary,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(64.dp)
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Text("Photos & Videos jova permission aapo", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(modifier = Modifier.height(20.dp))
                    Button(onClick = { permissionLauncher.launch(permissions) }) {
                        Text("Allow Access")
                    }
                }
            }
        } else if (selectedFolder != null) {
            val folderMedia = remember(allMedia, selectedFolder) {
                allMedia.filter { it.folderName == selectedFolder }
            }
            DateGroupedMediaGrid(
                items = folderMedia,
                imageLoader = imageLoader,
                columns = if (isTv) 6 else 4,
                modifier = Modifier.padding(padding),
                onItemClick = { clickedItem ->
                    val idx = folderMedia.indexOfFirst { it.uri == clickedItem.uri }.coerceAtLeast(0)
                    viewerItems = folderMedia
                    viewerStartIndex = idx
                }
            )
        } else if (selectedTab == 0) {
            DateGroupedMediaGrid(
                items = allMedia,
                imageLoader = imageLoader,
                columns = if (isTv) 6 else 4,
                modifier = Modifier.padding(padding),
                onItemClick = { clickedItem ->
                    val idx = allMedia.indexOfFirst { it.uri == clickedItem.uri }.coerceAtLeast(0)
                    viewerItems = allMedia
                    viewerStartIndex = idx
                }
            )
        } else {
            val folders = remember(allMedia) {
                allMedia.groupBy { it.folderName }.entries.toList()
            }
            LazyVerticalGrid(
                columns = GridCells.Fixed(if (isTv) 4 else 2),
                modifier = Modifier.fillMaxSize().padding(padding),
                contentPadding = PaddingValues(16.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                items(folders, key = { it.key }) { (folderName, items) ->
                    var isFocused by remember { mutableStateOf(false) }
                    Column(
                        modifier = Modifier
                            .zIndex(if (isFocused) 1f else 0f)
                            .graphicsLayer(
                                scaleX = if (isFocused) 1.04f else 1f,
                                scaleY = if (isFocused) 1.04f else 1f
                            )
                            .clip(RoundedCornerShape(16.dp))
                            .border(
                                width = if (isFocused) 3.dp else 0.dp,
                                color = if (isFocused) MaterialTheme.colorScheme.primary else Color.Transparent,
                                shape = RoundedCornerShape(16.dp)
                            )
                            .onFocusChanged { isFocused = it.isFocused }
                            .clickable { selectedFolder = folderName }
                            .padding(4.dp)
                    ) {
                        AsyncImage(
                            model = items.first().uri,
                            imageLoader = imageLoader,
                            contentDescription = folderName,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(1f)
                                .clip(RoundedCornerShape(14.dp))
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = folderName,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 4.dp)
                        )
                        Text(
                            text = "${items.size} items",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 4.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun DateGroupedMediaGrid(
    items: List<MediaItem>,
    imageLoader: ImageLoader,
    columns: Int,
    modifier: Modifier = Modifier,
    onItemClick: (MediaItem) -> Unit
) {
    val grouped = remember(items) {
        items.groupBy { formatDateHeader(it.dateAdded) }
    }

    LazyVerticalGrid(
        columns = GridCells.Fixed(columns),
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 2.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        grouped.forEach { (dateLabel, groupItems) ->
            item(
                key = "header_$dateLabel",
                span = { GridItemSpan(maxLineSpan) }
            ) {
                Text(
                    text = dateLabel,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(start = 12.dp, top = 14.dp, bottom = 8.dp)
                )
            }

            items(groupItems, key = { it.uri.toString() }) { item ->
                var isFocused by remember { mutableStateOf(false) }
                Box(
                    modifier = Modifier
                        .aspectRatio(1f)
                        .zIndex(if (isFocused) 1f else 0f)
                        .graphicsLayer(
                            scaleX = if (isFocused) 1.06f else 1f,
                            scaleY = if (isFocused) 1.06f else 1f
                        )
                        .border(
                            width = if (isFocused) 3.dp else 0.dp,
                            color = if (isFocused) MaterialTheme.colorScheme.primary else Color.Transparent
                        )
                        .onFocusChanged { isFocused = it.isFocused }
                        .clickable { onItemClick(item) }
                ) {
                    AsyncImage(
                        model = item.uri,
                        imageLoader = imageLoader,
                        contentDescription = item.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    if (item.isVideo) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(4.dp)
                                .background(Color.Black.copy(alpha = 0.65f), RoundedCornerShape(4.dp))
                                .padding(horizontal = 5.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = formatDuration(item.durationMs),
                                color = Color.White,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FullScreenViewer(
    items: List<MediaItem>,
    startIndex: Int,
    imageLoader: ImageLoader,
    onClose: () -> Unit,
    onDelete: (MediaItem) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val pagerState = rememberPagerState(initialPage = startIndex, pageCount = { items.size })
    val currentItem = items.getOrNull(pagerState.currentPage)
    val focusRequester = remember { FocusRequester() }
    var showBars by remember { mutableStateOf(true) }
    var showInfoSheet by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
    }

    fun playVideo(item: MediaItem) {
        val playIntent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(item.uri, "video/*")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(playIntent)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        HorizontalPager(
            state = pagerState,
            modifier = Modifier
                .fillMaxSize()
                .focusRequester(focusRequester)
                .focusable()
                .onPreviewKeyEvent { event ->
                    if (event.type == KeyEventType.KeyDown) {
                        when (event.key) {
                            Key.DirectionRight -> {
                                if (pagerState.currentPage < items.lastIndex) {
                                    scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
                                }
                                true
                            }
                            Key.DirectionLeft -> {
                                if (pagerState.currentPage > 0) {
                                    scope.launch { pagerState.animateScrollToPage(pagerState.currentPage - 1) }
                                }
                                true
                            }
                            Key.DirectionCenter, Key.Enter -> {
                                if (currentItem?.isVideo == true) {
                                    playVideo(currentItem)
                                    true
                                } else {
                                    showBars = !showBars
                                    true
                                }
                            }
                            else -> false
                        }
                    } else false
                }
        ) { page ->
            val item = items[page]
            var scale by remember { mutableFloatStateOf(1f) }
            var offset by remember { mutableStateOf(Offset.Zero) }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(Unit) {
                        detectTapGestures(
                            onTap = { showBars = !showBars },
                            onDoubleTap = {
                                scale = if (scale > 1f) 1f else 2.5f
                                offset = Offset.Zero
                            }
                        )
                    }
                    .pointerInput(Unit) {
                        awaitEachGesture {
                            awaitFirstDown(requireUnconsumed = false)
                            do {
                                val event = awaitPointerEvent()
                                val zoomChange = event.calculateZoom()
                                val panChange = event.calculatePan()
                                if (zoomChange != 1f || scale > 1f) {
                                    val newScale = (scale * zoomChange).coerceIn(1f, 4f)
                                    scale = newScale
                                    offset = if (newScale > 1f) offset + panChange else Offset.Zero
                                    event.changes.forEach { it.consume() }
                                }
                            } while (event.changes.any { it.pressed })
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                AsyncImage(
                    model = item.uri,
                    imageLoader = imageLoader,
                    contentDescription = item.name,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer(
                            scaleX = scale,
                            scaleY = scale,
                            translationX = offset.x,
                            translationY = offset.y
                        )
                )
                if (item.isVideo) {
                    IconButton(
                        onClick = { playVideo(item) },
                        modifier = Modifier.size(76.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.PlayCircleFilled,
                            contentDescription = "Play Video",
                            tint = Color.White.copy(alpha = 0.9f),
                            modifier = Modifier.size(68.dp)
                        )
                    }
                }
            }
        }

        // Top Overlay Bar
        AnimatedVisibility(
            visible = showBars,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.TopCenter)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            listOf(Color.Black.copy(alpha = 0.75f), Color.Transparent)
                        )
                    )
                    .statusBarsPadding()
                    .padding(horizontal = 8.dp, vertical = 10.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onClose) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
                    }
                    Column(modifier = Modifier.weight(1f).padding(horizontal = 8.dp)) {
                        Text(
                            text = currentItem?.let { formatDateHeader(it.dateAdded) } ?: "",
                            color = Color.White,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = currentItem?.name ?: "",
                            color = Color.White.copy(alpha = 0.75f),
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        // Bottom Action Bar
        AnimatedVisibility(
            visible = showBars && currentItem != null,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.BottomCenter)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            listOf(Color.Transparent, Color.Black.copy(alpha = 0.8f))
                        )
                    )
                    .navigationBarsPadding()
                    .padding(vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.clickable {
                        currentItem?.let { item ->
                            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                type = if (item.isVideo) "video/*" else "image/*"
                                putExtra(Intent.EXTRA_STREAM, item.uri)
                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                            }
                            context.startActivity(Intent.createChooser(shareIntent, "Share via"))
                        }
                    }.padding(horizontal = 16.dp, vertical = 4.dp)
                ) {
                    Icon(Icons.Default.Share, contentDescription = "Share", tint = Color.White)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text("Share", color = Color.White, fontSize = 12.sp)
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.clickable { showInfoSheet = true }
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                ) {
                    Icon(Icons.Default.Info, contentDescription = "Details", tint = Color.White)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text("Details", color = Color.White, fontSize = 12.sp)
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.clickable { currentItem?.let { onDelete(it) } }
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                ) {
                    Icon(Icons.Default.DeleteOutline, contentDescription = "Delete", tint = Color.White)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text("Delete", color = Color.White, fontSize = 12.sp)
                }
            }
        }

        // Photo Details Bottom Sheet
        if (showInfoSheet && currentItem != null) {
            ModalBottomSheet(
                onDismissRequest = { showInfoSheet = false },
                containerColor = MaterialTheme.colorScheme.surfaceVariant
            ) {
                val dateFormatted = remember(currentItem.dateAdded) {
                    SimpleDateFormat("EEE, d MMM yyyy • hh:mm a", Locale.getDefault())
                        .format(Date(currentItem.dateAdded * 1000L))
                }
                val sizeFormatted = remember(currentItem.size) {
                    Formatter.formatShortFileSize(context, currentItem.size)
                }
                Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 12.dp)) {
                    Text("Details", fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                    Spacer(modifier = Modifier.height(16.dp))
                    DetailRow("File name", currentItem.name)
                    DetailRow("Folder", currentItem.folderName)
                    DetailRow("Date", dateFormatted)
                    DetailRow("Size", sizeFormatted)
                    if (currentItem.width > 0 && currentItem.height > 0) {
                        DetailRow("Resolution", "${currentItem.width} × ${currentItem.height}")
                    }
                    Spacer(modifier = Modifier.height(24.dp))
                }
            }
        }
    }
}

@Composable
fun DetailRow(label: String, value: String) {
    Column(modifier = Modifier.padding(vertical = 6.dp)) {
        Text(label, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, fontSize = 15.sp, color = MaterialTheme.colorScheme.onSurface)
    }
}

suspend fun loadAllMedia(context: Context): List<MediaItem> = withContext(Dispatchers.IO) {
    val list = mutableListOf<MediaItem>()

    fun queryUri(collection: Uri, isVideo: Boolean) {
        val projection = if (isVideo) {
            arrayOf(
                MediaStore.MediaColumns._ID,
                MediaStore.MediaColumns.DISPLAY_NAME,
                MediaStore.MediaColumns.BUCKET_DISPLAY_NAME,
                MediaStore.MediaColumns.DATE_ADDED,
                MediaStore.MediaColumns.SIZE,
                MediaStore.MediaColumns.WIDTH,
                MediaStore.MediaColumns.HEIGHT,
                MediaStore.Video.Media.DURATION
            )
        } else {
            arrayOf(
                MediaStore.MediaColumns._ID,
                MediaStore.MediaColumns.DISPLAY_NAME,
                MediaStore.MediaColumns.BUCKET_DISPLAY_NAME,
                MediaStore.MediaColumns.DATE_ADDED,
                MediaStore.MediaColumns.SIZE,
                MediaStore.MediaColumns.WIDTH,
                MediaStore.MediaColumns.HEIGHT
            )
        }

        context.contentResolver.query(
            collection,
            projection,
            null,
            null,
            "${MediaStore.MediaColumns.DATE_ADDED} DESC"
        )?.use { cursor ->
            val idCol = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns._ID)
            val nameCol = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.DISPLAY_NAME)
            val folderCol = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.BUCKET_DISPLAY_NAME)
            val dateCol = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.DATE_ADDED)
            val sizeCol = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.SIZE)
            val widthCol = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.WIDTH)
            val heightCol = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.HEIGHT)
            val durationCol = if (isVideo) cursor.getColumnIndex(MediaStore.Video.Media.DURATION) else -1

            while (cursor.moveToNext()) {
                val id = cursor.getLong(idCol)
                val name = cursor.getString(nameCol) ?: "Unknown"
                val folder = cursor.getString(folderCol) ?: "Other"
                val date = cursor.getLong(dateCol)
                val size = cursor.getLong(sizeCol)
                val width = cursor.getInt(widthCol)
                val height = cursor.getInt(heightCol)
                val duration = if (durationCol >= 0) cursor.getLong(durationCol) else 0L
                val uri = ContentUris.withAppendedId(collection, id)
                list.add(MediaItem(id, uri, name, folder, date, size, width, height, duration, isVideo))
            }
        }
    }

    queryUri(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, isVideo = false)
    queryUri(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, isVideo = true)

    list.sortedByDescending { it.dateAdded }
}
