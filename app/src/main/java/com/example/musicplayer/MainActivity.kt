package com.example.musicplayer

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import coil.compose.AsyncImage
import com.example.musicplayer.data.AppDatabase
import com.example.musicplayer.data.LyricsRepository
import com.example.musicplayer.data.SongRepository
import com.example.musicplayer.model.Song
import com.example.musicplayer.ui.theme.MusicPlayerTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {

    private lateinit var playerManager: PlayerManager

    private val audioPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted -> if (granted) scanMusic() }

    private val notifPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }

        val permission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU)
            Manifest.permission.READ_MEDIA_AUDIO
        else
            Manifest.permission.READ_EXTERNAL_STORAGE

        audioPermissionLauncher.launch(permission)

        playerManager = PlayerManager(this)

        setContent {
            MusicPlayerTheme {
                MusicApp(playerManager)
            }
        }
    }

    private fun scanMusic() {
        val dao = AppDatabase.get(this).songDao()
        kotlinx.coroutines.CoroutineScope(Dispatchers.IO).launch {
            val songs = SongRepository.scanAndSave(this@MainActivity, dao)
            withContext(Dispatchers.Main) {
                playerManager.init(songs) { }
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        playerManager.release()
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MusicApp(playerManager: PlayerManager) {
    var currentSong by remember { mutableStateOf<Song?>(null) }
    var isPlaying by remember { mutableStateOf(false) }
    var showSettings by remember { mutableStateOf(false) }
    var showPlayer by remember { mutableStateOf(false) }
    var selectedAlbum by remember { mutableStateOf<String?>(null) }
    var progress by remember { mutableStateOf(0f) }
    var songs by remember { mutableStateOf<List<Song>>(emptyList()) }
    var albums by remember { mutableStateOf<List<String>>(emptyList()) }

    val context = LocalContext.current

    LaunchedEffect(Unit) {
        val dao = AppDatabase.get(context).songDao()
        songs = dao.getAll()
        albums = dao.getAlbums()
        playerManager.addListener(object : Player.Listener {
            override fun onIsPlayingChanged(playing: Boolean) { isPlaying = playing }
            override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                currentSong = playerManager.currentSong()
            }
        })
        currentSong = playerManager.currentSong()
    }

    LaunchedEffect(isPlaying, currentSong) {
        while (isPlaying) {
            val c = playerManager.controller
            if (c != null && c.duration > 0) {
                progress = c.currentPosition.toFloat() / c.duration.toFloat()
            }
            delay(500)
        }
    }

    if (showSettings) {
        SettingsScreen(onBack = { showSettings = false }, playerManager = playerManager)
        return
    }

    if (showPlayer) {
        FullPlayer(
            playerManager = playerManager,
            currentSong = currentSong,
            isPlaying = isPlaying,
            progress = progress,
            onBack = { showPlayer = false }
        )
        return
    }

    if (selectedAlbum != null) {
        AlbumScreen(
            album = selectedAlbum!!,
            songs = songs.filter { it.album == selectedAlbum },
            playerManager = playerManager,
            currentSong = currentSong,
            onBack = { selectedAlbum = null },
            onSongClick = { song ->
                val idx = songs.indexOf(song)
                playerManager.playAt(idx)
                showPlayer = true
            }
        )
        return
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Моя музыка", fontWeight = FontWeight.Bold) },
                actions = {
                    IconButton(onClick = { showSettings = true }) {
                        Icon(Icons.Default.Settings, "Настройки")
                    }
                }
            )
        },
        bottomBar = {
            MiniPlayer(
                currentSong = currentSong,
                isPlaying = isPlaying,
                onClick = { showPlayer = true },
                onPlayPause = { playerManager.playPause() },
                onNext = { playerManager.next() }
            )
        }
    ) { padding ->
        if (songs.isEmpty()) {
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                Text("Нет песен. Разреши доступ к музыке.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            return@Scaffold
        }

        LazyColumn(Modifier.fillMaxSize().padding(padding)) {
            item {
                Text(
                    "Альбомы",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(16.dp)
                )
            }

            items(albums) { album ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { selectedAlbum = album }
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val cover = songs.firstOrNull { it.album == album }?.coverUrl ?: ""
                    CoverImage(cover, album, 56)
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(album, fontWeight = FontWeight.Medium)
                        Text(
                            "${songs.count { it.album == album }} треков",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            item {
                Text(
                    "Песни",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(16.dp)
                )
            }

            items(songs) { song ->
                SongRow(
                    song = song,
                    isCurrent = song.id == currentSong?.id,
                    onClick = {
                        val index = songs.indexOf(song)
                        playerManager.playAt(index)
                        showPlayer = true
                    }
                )
            }
        }
    }
}

@Composable
fun SongRow(song: Song, isCurrent: Boolean, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        CoverImage(song.coverUrl, song.title, 56)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                song.title,
                fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Normal,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                "${song.artist} • ${song.album}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (isCurrent) {
            Icon(Icons.Default.Equalizer, null, tint = MaterialTheme.colorScheme.primary)
        }
    }
}

@Composable
fun CoverImage(url: String, title: String, size: Int) {
    if (url.isNotEmpty()) {
        AsyncImage(
            model = url,
            contentDescription = null,
            modifier = Modifier
                .size(size.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant),
            contentScale = ContentScale.Crop
        )
    } else {
        Box(
            modifier = Modifier
                .size(size.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(Brush.linearGradient(listOf(Color(0xFF7B1FA2), Color(0xFF1976D2)))),
            contentAlignment = Alignment.Center
        ) {
            Text(title.take(1).uppercase(), color = Color.White, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
fun MiniPlayer(
    currentSong: Song?,
    isPlaying: Boolean,
    onClick: () -> Unit,
    onPlayPause: () -> Unit,
    onNext: () -> Unit
) {
    if (currentSong == null) return
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant,
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick)
    ) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            CoverImage(currentSong.coverUrl, currentSong.title, 48)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(currentSong.title, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    currentSong.artist,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.bodySmall
                )
            }
            IconButton(onClick = onPlayPause) {
                Icon(if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow, "Play/Pause")
            }
            IconButton(onClick = onNext) {
                Icon(Icons.Default.SkipNext, "Next")
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AlbumScreen(
    album: String,
    songs: List<Song>,
    playerManager: PlayerManager,
    currentSong: Song?,
    onBack: () -> Unit,
    onSongClick: (Song) -> Unit
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(album) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, "Back")
                    }
                }
            )
        }
    ) { padding ->
        LazyColumn(Modifier.fillMaxSize().padding(padding)) {
            items(songs) { song ->
                SongRow(song, song.id == currentSong?.id) { onSongClick(song) }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FullPlayer(
    playerManager: PlayerManager,
    currentSong: Song?,
    isPlaying: Boolean,
    progress: Float,
    onBack: () -> Unit
) {
    val gradient = Brush.verticalGradient(listOf(Color(0xFF1E1E2E), Color(0xFF0F0F1A)))
    Box(Modifier.fillMaxSize().background(gradient)) {
        Column(
            Modifier.fillMaxSize().padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.Default.KeyboardArrowDown, "Back", tint = Color.White)
                }
                Text(
                    "Сейчас играет",
                    color = Color.White.copy(alpha = 0.8f),
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(Modifier.weight(0.3f))

            if (currentSong != null) {
                AsyncImage(
                    model = currentSong.coverUrl,
                    contentDescription = null,
                    modifier = Modifier.size(300.dp).clip(RoundedCornerShape(24.dp)),
                    contentScale = ContentScale.Crop
                )

                Spacer(Modifier.height(32.dp))

                Text(
                    currentSong.title,
                    color = Color.White,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    currentSong.artist,
                    color = Color.White.copy(alpha = 0.7f),
                    style = MaterialTheme.typography.bodyLarge
                )

                Spacer(Modifier.height(24.dp))

                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier.fillMaxWidth(),
                    color = Color(0xFF90CAF9),
                    trackColor = Color.White.copy(alpha = 0.2f)
                )

                Spacer(Modifier.height(16.dp))

                Row(
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    IconButton(onClick = { playerManager.prev() }, modifier = Modifier.size(64.dp)) {
                        Icon(Icons.Default.SkipPrevious, "Prev", tint = Color.White, modifier = Modifier.size(40.dp))
                    }
                    IconButton(
                        onClick = { playerManager.playPause() },
                        modifier = Modifier.size(80.dp).background(Color.White, RoundedCornerShape(50))
                    ) {
                        Icon(
                            if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                            "Play/Pause",
                            tint = Color.Black,
                            modifier = Modifier.size(48.dp)
                        )
                    }
                    IconButton(onClick = { playerManager.next() }, modifier = Modifier.size(64.dp)) {
                        Icon(Icons.Default.SkipNext, "Next", tint = Color.White, modifier = Modifier.size(40.dp))
                    }
                }

                Spacer(Modifier.height(24.dp))

                val lyrics = remember(currentSong.id) { LyricsRepository.getLyrics(currentSong.id) }
                if (lyrics.isNotEmpty()) {
                    LazyColumn(
                        Modifier.fillMaxWidth().weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        items(lyrics) { line ->
                            Text(
                                line.text,
                                color = Color.White.copy(alpha = 0.6f),
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.padding(4.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
