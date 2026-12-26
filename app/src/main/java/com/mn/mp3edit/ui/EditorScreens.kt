package com.mn.mp3edit.ui

import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.media.MediaPlayer
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.CallSplit
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.Equalizer
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Merge
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.mn.mp3edit.R
import com.mn.mp3edit.data.AudioFile
import com.mn.mp3edit.ui.components.OfflineSecurityBanner
import com.mn.mp3edit.ui.theme.MnCyan
import com.mn.mp3edit.ui.theme.MnPink
import com.mn.mp3edit.ui.theme.MnSurface
import com.mn.mp3edit.ui.theme.MnSurfaceAlt
import com.mn.mp3edit.ui.theme.MnThemeOption
import com.mn.mp3edit.ui.theme.MnThemeState
import com.mn.mp3edit.viewmodel.EditorState
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

fun formatDuration(millis: Long): String {
    val s = (millis / 1000) % 60
    val m = (millis / 1000) / 60
    return "%d:%02d".format(m, s)
}

fun formatTimeMs(ms: Long): String {
    val minutes = ms / 60000
    val seconds = (ms % 60000) / 1000
    val millis = ms % 1000
    return "%02d:%02d.%03d".format(minutes, seconds, millis)
}

fun parseTimeMs(text: String): Long? = try {
    val parts = text.split(":")
    if (parts.size != 2) null else {
        val minutes = parts[0].toLong()
        val secMsParts = parts[1].split(".")
        val seconds = secMsParts[0].toLong()
        val millis = if (secMsParts.size > 1) secMsParts[1].toLong() else 0L
        minutes * 60000 + seconds * 1000 + millis
    }
} catch (_: Exception) {
    null
}

@Composable
fun FadeInItem(delayMs: Int, content: @Composable () -> Unit) {
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { visible = true }
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(240, delayMillis = delayMs)) +
            slideInVertically(tween(240, delayMillis = delayMs)) { it / 10 }
    ) { content() }
}

@Composable
fun HomeScreen(
    state: EditorState,
    onTrimClick: () -> Unit,
    onTrimLosslessClick: () -> Unit,
    onMergeClick: () -> Unit,
    onConvertClick: () -> Unit,
    onSplitClick: () -> Unit,
    onEffectsClick: () -> Unit,
    onMetadataClick: () -> Unit,
    onHistoryClick: () -> Unit,
    onAddClick: () -> Unit,
    onRemoveFile: (String) -> Unit
) {
    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item { OfflineSecurityBanner() }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.home_loaded_files),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MnCyan
                    )
                    FilledTonalButton(onClick = onAddClick) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.home_add))
                    }
                }
            }

            if (state.selectedFiles.isEmpty()) {
                item {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onAddClick() },
                        colors = CardDefaults.cardColors(containerColor = MnSurface),
                        border = BorderStroke(1.dp, MnCyan.copy(alpha = 0.25f))
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(Icons.Default.MusicNote, null, tint = MnCyan, modifier = Modifier.size(48.dp))
                            Spacer(Modifier.height(10.dp))
                            Text(stringResource(R.string.home_no_files), color = Color.White, fontWeight = FontWeight.SemiBold)
                            Text(stringResource(R.string.home_no_files_hint), color = Color(0xFF94A3B8), fontSize = 12.sp)
                        }
                    }
                }
            }

            items(state.selectedFiles, key = { it.id }) { file ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MnSurface),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.08f))
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(MnCyan.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.AudioFile, null, tint = MnCyan)
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(file.name, style = MaterialTheme.typography.titleSmall, color = Color.White)
                            Text(formatDuration(file.duration), style = MaterialTheme.typography.bodySmall, color = Color(0xFF94A3B8))
                        }
                        IconButton(onClick = { onRemoveFile(file.id) }) {
                            Icon(Icons.Default.Close, stringResource(R.string.home_remove), tint = Color(0xFF94A3B8))
                        }
                    }
                }
            }

            item {
                Text(
                    text = stringResource(R.string.home_tools),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MnCyan,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ToolCard(Icons.Default.ContentCut, stringResource(R.string.tool_trim_title), stringResource(R.string.tool_trim_desc), onTrimClick, accent = MnCyan)
                    ToolCard(Icons.Default.ContentCut, stringResource(R.string.tool_lossless_title), stringResource(R.string.tool_lossless_desc), onTrimLosslessClick, accent = MnPink)
                    ToolCard(Icons.Default.Merge, stringResource(R.string.tool_merge_title), stringResource(R.string.tool_merge_desc), onMergeClick, accent = MnCyan)
                    ToolCard(Icons.Default.SwapHoriz, stringResource(R.string.tool_conv_title), stringResource(R.string.tool_conv_desc), onConvertClick, accent = MnPink)
                    ToolCard(Icons.AutoMirrored.Filled.CallSplit, stringResource(R.string.tool_split_title), stringResource(R.string.tool_split_desc), onSplitClick, accent = MnCyan)
                    ToolCard(Icons.Default.AutoAwesome, stringResource(R.string.tool_fx_title), stringResource(R.string.tool_fx_desc), onEffectsClick, accent = MnPink)
                    ToolCard(Icons.Default.EditNote, stringResource(R.string.tool_meta_title), stringResource(R.string.tool_meta_desc), onMetadataClick, accent = MnCyan)
                    ToolCard(Icons.Default.History, stringResource(R.string.tool_hist_title), "${state.history.size} ${stringResource(R.string.hist_entries)}", onHistoryClick, accent = MnPink)
                }
            }
        }

        FloatingActionButton(
            onClick = onAddClick,
            containerColor = MnCyan,
            contentColor = Color(0xFF041C1E),
            modifier = Modifier.align(Alignment.BottomEnd).padding(20.dp)
        ) {
            Icon(Icons.Default.Add, stringResource(R.string.home_add))
        }
    }
}

@Composable
fun ToolCard(
    icon: ImageVector,
    title: String,
    description: String,
    onClick: () -> Unit,
    accent: Color = MnCyan
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        onClick = onClick,
        colors = CardDefaults.cardColors(containerColor = MnSurface),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.08f))
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = accent.copy(alpha = 0.16f),
                modifier = Modifier.size(46.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(icon, null, tint = accent)
                }
            }
            Spacer(Modifier.width(14.dp))
            Column {
                Text(title, style = MaterialTheme.typography.titleMedium, color = Color.White, fontWeight = FontWeight.SemiBold)
                Text(description, style = MaterialTheme.typography.bodySmall, color = Color(0xFF94A3B8))
            }
        }
    }
}

/**
 * Shared lifecycle-safe MediaPlayer state for trim screens.
 * Automatically pauses playback & stops position polling on ON_PAUSE / ON_STOP
 * so idle/background battery usage stays 0%.
 */
private class TrimPlayerState(
    val player: MediaPlayer?,
    val totalDuration: Long,
    val startMs: Long,
    val endMs: Long,
    val positionMs: Long,
    val isPlaying: Boolean,
    val startTimeText: String,
    val endTimeText: String,
    val applyStart: (Long) -> Unit,
    val applyEnd: (Long) -> Unit,
    val onSeek: (Long) -> Unit,
    val onTogglePlay: () -> Unit,
    val onStop: () -> Unit
)

@Composable
private fun rememberLifecycleAwareTrimPlayer(
    file: AudioFile?,
    onUpdateTrim: (Long, Long) -> Unit
): TrimPlayerState {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val player = remember(file?.id) {
        if (file != null) {
            try {
                MediaPlayer().apply {
                    setDataSource(context, file.uri)
                    prepare()
                }
            } catch (_: Exception) {
                null
            }
        } else null
    }
    DisposableEffect(player) {
        onDispose { player?.release() }
    }

    val totalDuration = player?.duration?.toLong() ?: file?.duration ?: 0L
    var startMs by remember(file?.id) { mutableLongStateOf(0L) }
    var endMs by remember(file?.id) { mutableLongStateOf(totalDuration) }
    var positionMs by remember(file?.id) { mutableLongStateOf(0L) }
    var isPlaying by remember(file?.id) { mutableStateOf(false) }
    var startTimeText by remember(file?.id) { mutableStateOf(formatTimeMs(0L)) }
    var endTimeText by remember(file?.id) { mutableStateOf(formatTimeMs(totalDuration)) }

    // 0% background battery: immediately pause & halt polling loop on ON_PAUSE / ON_STOP.
    DisposableEffect(lifecycleOwner, player) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE || event == Lifecycle.Event.ON_STOP) {
                if (isPlaying) {
                    runCatching { player?.pause() }
                    isPlaying = false
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(player, isPlaying) {
        if (player != null && isPlaying) {
            while (isPlaying) {
                val pos = player.currentPosition.toLong()
                positionMs = pos
                if (pos >= endMs) {
                    player.pause()
                    player.seekTo(startMs.toInt())
                    isPlaying = false
                    positionMs = startMs
                    break
                }
                if (!player.isPlaying) {
                    isPlaying = false
                    break
                }
                delay(30)
            }
        }
    }

    LaunchedEffect(file?.id) {
        onUpdateTrim(0L, totalDuration)
    }

    val applyStart: (Long) -> Unit = { ms ->
        val v = ms.coerceIn(0L, (endMs - 1).coerceAtLeast(0L))
        startMs = v
        startTimeText = formatTimeMs(v)
        onUpdateTrim(v, endMs)
        if (!isPlaying) player?.seekTo(v.toInt())
    }

    val applyEnd: (Long) -> Unit = { ms ->
        val v = ms.coerceIn(startMs + 1, totalDuration.coerceAtLeast(1L))
        endMs = v
        endTimeText = formatTimeMs(v)
        onUpdateTrim(startMs, v)
        val cur = player?.currentPosition?.toLong() ?: 0L
        if (!isPlaying && (cur < startMs || cur >= endMs)) {
            player?.seekTo(startMs.toInt())
        }
    }

    return TrimPlayerState(
        player = player,
        totalDuration = totalDuration,
        startMs = startMs,
        endMs = endMs,
        positionMs = positionMs,
        isPlaying = isPlaying,
        startTimeText = startTimeText,
        endTimeText = endTimeText,
        applyStart = applyStart,
        applyEnd = applyEnd,
        onSeek = { ms ->
            positionMs = ms
            player?.seekTo(ms.toInt())
        },
        onTogglePlay = {
            if (player != null) {
                if (isPlaying) {
                    player.pause()
                    isPlaying = false
                } else {
                    val cur = player.currentPosition.toLong()
                    if (cur < startMs || cur >= endMs) {
                        player.seekTo(startMs.toInt())
                    }
                    player.start()
                    isPlaying = true
                }
            }
        },
        onStop = {
            player?.pause()
            player?.seekTo(startMs.toInt())
            isPlaying = false
            positionMs = startMs
        }
    )
}

@Composable
private fun TrimSelectionAndPlaybackCards(ps: TrimPlayerState) {
    var startEditText by remember(ps.startTimeText) { mutableStateOf(ps.startTimeText) }
    var endEditText by remember(ps.endTimeText) { mutableStateOf(ps.endTimeText) }

    FadeInItem(100) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MnSurface)
        ) {
            Column(Modifier.padding(16.dp)) {
                Text(stringResource(R.string.trim_selection), style = MaterialTheme.typography.titleSmall, color = Color.White)
                Spacer(Modifier.height(8.dp))
                TrimTimeline(
                    totalDuration = ps.totalDuration,
                    startMs = ps.startMs,
                    endMs = ps.endMs,
                    onStartChange = ps.applyStart,
                    onEndChange = ps.applyEnd
                )
                Spacer(Modifier.height(12.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(stringResource(R.string.trim_start), style = MaterialTheme.typography.labelSmall)
                        OutlinedTextField(
                            value = startEditText,
                            onValueChange = { txt ->
                                startEditText = txt
                                parseTimeMs(txt)?.let { ps.applyStart(it) }
                            },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodySmall
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(stringResource(R.string.trim_end), style = MaterialTheme.typography.labelSmall)
                        OutlinedTextField(
                            value = endEditText,
                            onValueChange = { txt ->
                                endEditText = txt
                                parseTimeMs(txt)?.let { ps.applyEnd(it) }
                            },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodySmall
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    "${stringResource(R.string.trim_fragment)} ${formatTimeMs((ps.endMs - ps.startMs).coerceAtLeast(0L))}",
                    color = MnCyan,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }

    FadeInItem(160) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MnSurface)
        ) {
            Column(Modifier.padding(16.dp)) {
                Text(stringResource(R.string.trim_playback), style = MaterialTheme.typography.titleSmall, color = Color.White)
                Spacer(Modifier.height(8.dp))
                Slider(
                    value = ps.positionMs.toFloat(),
                    onValueChange = { ps.onSeek(it.toLong()) },
                    valueRange = 0f..ps.totalDuration.toFloat().coerceAtLeast(1f)
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(formatTimeMs(ps.positionMs), style = MaterialTheme.typography.bodySmall)
                    Spacer(Modifier.weight(1f))
                    Text(formatTimeMs(ps.totalDuration), style = MaterialTheme.typography.bodySmall)
                }
                Spacer(Modifier.height(8.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                    IconButton(onClick = ps.onTogglePlay) {
                        Icon(if (ps.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow, null, tint = MnCyan)
                    }
                    IconButton(onClick = ps.onStop) {
                        Icon(Icons.Default.Stop, stringResource(R.string.trim_stop), tint = MnPink)
                    }
                }
            }
        }
    }
}

@Composable
fun TrimScreen(
    state: EditorState,
    onUpdateTrim: (Long, Long) -> Unit,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onSaveSnapshot: () -> Unit,
    onSetFadeIn: (Int) -> Unit,
    onSetFadeOut: (Int) -> Unit,
    onSetFadeInEnabled: (Boolean) -> Unit,
    onSetFadeOutEnabled: (Boolean) -> Unit,
    onSetVolume: (Float) -> Unit,
    onSetSpeed: (Float) -> Unit,
    onSetEqGain: (Int, Float) -> Unit,
    onSetSaveName: (String) -> Unit,
    onSetTrimFormat: (String) -> Unit,
    onSetTitle: (String) -> Unit,
    onSetArtist: (String) -> Unit,
    onSetAlbum: (String) -> Unit,
    onSetYear: (Int) -> Unit,
    onPrefill: (String, String, String, Int) -> Unit,
    onSave: () -> Unit,
    onBackClick: () -> Unit
) {
    BackHandler { onBackClick() }
    val file = state.selectedFiles.firstOrNull()
    val context = LocalContext.current
    val ps = rememberLifecycleAwareTrimPlayer(file, onUpdateTrim)

    LaunchedEffect(file?.id) {
        if (file != null) {
            val r = MediaMetadataRetriever()
            try {
                r.setDataSource(context, file.uri)
                val title = r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE) ?: ""
                val artist = r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST)
                    ?: r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_AUTHOR) ?: ""
                val album = r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ALBUM) ?: ""
                val year = r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DATE)?.toIntOrNull() ?: 0
                onPrefill(title, artist, album, year)
            } catch (_: Exception) {
            } finally {
                r.release()
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (file == null || ps.player == null) {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)) {
                Text(stringResource(R.string.need_file), modifier = Modifier.padding(16.dp))
            }
        } else {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { onSaveSnapshot(); onUndo() }, modifier = Modifier.weight(1f)) {
                    Icon(Icons.AutoMirrored.Filled.Undo, null)
                    Spacer(Modifier.width(4.dp))
                    Text(stringResource(R.string.trim_undo))
                }
                OutlinedButton(onClick = onRedo, modifier = Modifier.weight(1f)) {
                    Icon(Icons.AutoMirrored.Filled.Redo, null)
                    Spacer(Modifier.width(4.dp))
                    Text(stringResource(R.string.trim_redo))
                }
            }

            FadeInItem(0) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MnSurface)
                ) {
                    Column(Modifier.padding(16.dp)) {
                        Text(file.name, style = MaterialTheme.typography.titleMedium, color = Color.White)
                        Text("${stringResource(R.string.trim_duration)} ${formatTimeMs(ps.totalDuration)}", color = Color(0xFF94A3B8))
                    }
                }
            }

            FadeInItem(50) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MnSurface)
                ) {
                    Column(Modifier.padding(16.dp)) {
                        Text(stringResource(R.string.trim_presets), style = MaterialTheme.typography.titleSmall, color = Color.White)
                        Spacer(Modifier.height(8.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(15, 30, 45).forEach { sec ->
                                FilledTonalButton(
                                    onClick = { ps.applyEnd((ps.startMs + sec * 1000L).coerceAtMost(ps.totalDuration)) },
                                    modifier = Modifier.weight(1f)
                                ) { Text(stringResource(R.string.trim_sec, sec), maxLines = 1, softWrap = false) }
                            }
                        }
                    }
                }
            }

            TrimSelectionAndPlaybackCards(ps)

            FadeInItem(220) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MnSurface)
                ) {
                    Column(Modifier.padding(16.dp)) {
                        Text(stringResource(R.string.trim_effects), style = MaterialTheme.typography.titleSmall, color = Color.White)
                        Spacer(Modifier.height(8.dp))
                        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(stringResource(R.string.trim_fadein))
                                Text("Smooth volume ramp at start", style = MaterialTheme.typography.bodySmall, color = Color(0xFF94A3B8))
                            }
                            Switch(checked = state.fadeInEnabled, onCheckedChange = onSetFadeInEnabled)
                        }
                        if (state.fadeInEnabled) {
                            Text(stringResource(R.string.trim_fade_dur, state.fadeInSec))
                            Slider(value = state.fadeInSec.toFloat(), onValueChange = { onSetFadeIn(it.toInt()) }, valueRange = 1f..10f)
                        }
                        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(stringResource(R.string.trim_fadeout))
                                Text("Smooth fade out at end", style = MaterialTheme.typography.bodySmall, color = Color(0xFF94A3B8))
                            }
                            Switch(checked = state.fadeOutEnabled, onCheckedChange = onSetFadeOutEnabled)
                        }
                        if (state.fadeOutEnabled) {
                            Text(stringResource(R.string.trim_fade_dur, state.fadeOutSec))
                            Slider(value = state.fadeOutSec.toFloat(), onValueChange = { onSetFadeOut(it.toInt()) }, valueRange = 1f..10f)
                        }
                        Text("${stringResource(R.string.trim_volume)} ${"%.2f".format(state.volumeMultiplier)}x")
                        Slider(value = state.volumeMultiplier, onValueChange = onSetVolume, valueRange = 0.1f..3.0f)
                        Text("${stringResource(R.string.trim_speed)} ${"%.2f".format(state.speedMultiplier)}x")
                        Slider(value = state.speedMultiplier, onValueChange = onSetSpeed, valueRange = 0.5f..2.0f)
                    }
                }
            }

            FadeInItem(280) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MnSurface)
                ) {
                    Column(Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Equalizer, null, tint = MnCyan)
                            Spacer(Modifier.width(8.dp))
                            Text(stringResource(R.string.trim_eq), style = MaterialTheme.typography.titleSmall, color = Color.White)
                        }
                        Spacer(Modifier.height(8.dp))
                        val labels = listOf("60Hz", "230Hz", "910Hz", "3.6kHz", "14kHz")
                        labels.forEachIndexed { i, label ->
                            Text("$label: ${state.eqGains[i].toInt()} dB", style = MaterialTheme.typography.labelSmall)
                            Slider(value = state.eqGains[i], onValueChange = { onSetEqGain(i, it) }, valueRange = -12f..12f)
                        }
                    }
                }
            }

            FadeInItem(340) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MnSurface)
                ) {
                    Column(Modifier.padding(16.dp)) {
                        Text(stringResource(R.string.trim_meta_copy), style = MaterialTheme.typography.titleSmall, color = Color.White)
                        Text(stringResource(R.string.trim_meta_hint), style = MaterialTheme.typography.bodySmall, color = Color(0xFF94A3B8))
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(
                            value = state.metadata.title,
                            onValueChange = onSetTitle,
                            label = { Text(stringResource(R.string.meta_title)) },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true
                        )
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(
                            value = state.metadata.artist,
                            onValueChange = onSetArtist,
                            label = { Text(stringResource(R.string.meta_artist)) },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true
                        )
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(
                            value = state.metadata.album,
                            onValueChange = onSetAlbum,
                            label = { Text(stringResource(R.string.meta_album)) },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true
                        )
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(
                            value = if (state.metadata.year == 0) "" else state.metadata.year.toString(),
                            onValueChange = { txt -> onSetYear(txt.toIntOrNull() ?: 0) },
                            label = { Text(stringResource(R.string.meta_year)) },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                        )
                    }
                }
            }

            FadeInItem(400) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MnSurface)
                ) {
                    Column(Modifier.padding(16.dp)) {
                        Text(stringResource(R.string.trim_out_format), style = MaterialTheme.typography.titleSmall, color = Color.White)
                        Spacer(Modifier.height(8.dp))
                        listOf("mp3", "wav", "m4a", "ogg", "flac").forEach { f ->
                            Row(
                                Modifier
                                    .fillMaxWidth()
                                    .clickable { onSetTrimFormat(f) }
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(selected = state.trimOutputFormat == f, onClick = { onSetTrimFormat(f) })
                                Text(
                                    f.uppercase() + stringResource(
                                        when (f) {
                                            "mp3" -> R.string.fmt_desc_mp3
                                            "wav" -> R.string.fmt_desc_wav
                                            "m4a" -> R.string.fmt_desc_m4a
                                            "ogg" -> R.string.fmt_desc_ogg
                                            else -> R.string.fmt_desc_flac
                                        }
                                    ),
                                    modifier = Modifier.padding(start = 8.dp)
                                )
                            }
                        }
                    }
                }
            }

            FadeInItem(460) {
                Column {
                    OutlinedTextField(
                        value = state.saveFileName,
                        onValueChange = onSetSaveName,
                        label = { Text(stringResource(R.string.save_name)) },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                    Spacer(Modifier.height(8.dp))
                    Button(
                        onClick = { onSaveSnapshot(); onSave() },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = ps.endMs > ps.startMs,
                        colors = ButtonDefaults.buttonColors(containerColor = MnCyan, contentColor = Color(0xFF041C1E))
                    ) {
                        Icon(Icons.Default.Save, null)
                        Spacer(Modifier.width(8.dp))
                        Text("${stringResource(R.string.save_as)} ${state.trimOutputFormat.uppercase()}", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
fun TrimLosslessScreen(
    state: EditorState,
    onUpdateTrim: (Long, Long) -> Unit,
    onSetSaveName: (String) -> Unit,
    onSave: () -> Unit,
    onBackClick: () -> Unit
) {
    BackHandler { onBackClick() }
    val file = state.selectedFiles.firstOrNull()
    val ps = rememberLifecycleAwareTrimPlayer(file, onUpdateTrim)
    val fileExt = remember(file?.name) { file?.name?.substringAfterLast('.', "mp3")?.uppercase() ?: "MP3" }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (file == null || ps.player == null) {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)) {
                Text(stringResource(R.string.need_file), modifier = Modifier.padding(16.dp))
            }
        } else {
            FadeInItem(0) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MnSurfaceAlt),
                    border = BorderStroke(1.dp, MnCyan.copy(alpha = 0.35f))
                ) {
                    Column(Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.ContentCut, null, tint = MnCyan)
                            Spacer(Modifier.width(8.dp))
                            Text(stringResource(R.string.lossless_mode), style = MaterialTheme.typography.titleMedium, color = MnCyan)
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(
                            stringResource(R.string.lossless_desc, fileExt),
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFCBD5E1)
                        )
                    }
                }
            }

            FadeInItem(50) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MnSurface)
                ) {
                    Column(Modifier.padding(16.dp)) {
                        Text(file.name, style = MaterialTheme.typography.titleMedium, color = Color.White)
                        Text("${stringResource(R.string.trim_duration)} ${formatTimeMs(ps.totalDuration)}")
                        Text(stringResource(R.string.lossless_src, fileExt), style = MaterialTheme.typography.bodySmall, color = Color(0xFF94A3B8))
                    }
                }
            }

            TrimSelectionAndPlaybackCards(ps)

            FadeInItem(220) {
                Column {
                    OutlinedTextField(
                        value = state.saveFileName,
                        onValueChange = onSetSaveName,
                        label = { Text(stringResource(R.string.save_name)) },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                    Spacer(Modifier.height(8.dp))
                    Button(
                        onClick = onSave,
                        modifier = Modifier.fillMaxWidth(),
                        enabled = ps.endMs > ps.startMs,
                        colors = ButtonDefaults.buttonColors(containerColor = MnCyan, contentColor = Color(0xFF041C1E))
                    ) {
                        Icon(Icons.Default.Save, null)
                        Spacer(Modifier.width(8.dp))
                        Text("${stringResource(R.string.save_lossless)} ($fileExt)", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
fun TrimTimeline(
    totalDuration: Long,
    startMs: Long,
    endMs: Long,
    onStartChange: (Long) -> Unit,
    onEndChange: (Long) -> Unit
) {
    val curStart by rememberUpdatedState(startMs)
    val curEnd by rememberUpdatedState(endMs)
    var active by remember { mutableStateOf(-1) }
    val total = totalDuration.coerceAtLeast(1L)
    val startF = (curStart.toFloat() / total).coerceIn(0f, 1f)
    val endF = (curEnd.toFloat() / total).coerceIn(0f, 1f)
    val selF = (endF - startF).coerceAtLeast(0f)
    val eps = 0.001f
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(64.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(MnSurfaceAlt)
            .pointerInput(total) {
                val w = size.width.toFloat().coerceAtLeast(1f)
                detectHorizontalDragGestures(
                    onDragStart = { off ->
                        val sx = curStart.toFloat() / total * w
                        val ex = curEnd.toFloat() / total * w
                        active = if (kotlin.math.abs(off.x - sx) <= kotlin.math.abs(off.x - ex)) 0 else 1
                    },
                    onDragEnd = { active = -1 },
                    onDragCancel = { active = -1 },
                    onHorizontalDrag = { change, _ ->
                        change.consume()
                        val ms = (change.position.x / w * total).toLong()
                        if (active == 0) onStartChange(ms) else if (active == 1) onEndChange(ms)
                    }
                )
            },
        verticalAlignment = Alignment.CenterVertically
    ) {
        Spacer(modifier = Modifier.weight(startF.coerceAtLeast(eps)))
        Box(modifier = Modifier.width(8.dp).fillMaxHeight().background(MnCyan))
        Box(
            modifier = Modifier
                .weight(selF.coerceAtLeast(eps))
                .fillMaxHeight()
                .background(MnCyan.copy(alpha = 0.25f))
        )
        Box(modifier = Modifier.width(8.dp).fillMaxHeight().background(MnPink))
        Spacer(modifier = Modifier.weight((1f - endF).coerceAtLeast(eps)))
    }
}

@Composable
fun MergeScreen(
    state: EditorState,
    onSetCrossfadeEnabled: (Boolean) -> Unit,
    onSetCrossfadeDuration: (Int) -> Unit,
    onMove: (Int, Int) -> Unit,
    onAddMore: () -> Unit,
    onSave: () -> Unit,
    onBackClick: () -> Unit
) {
    BackHandler { onBackClick() }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        FadeInItem(0) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MnSurface)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(stringResource(R.string.merge_files), style = MaterialTheme.typography.titleMedium, color = Color.White)
                        Text(stringResource(R.string.merge_selected, state.selectedFiles.size), style = MaterialTheme.typography.bodySmall, color = Color(0xFF94A3B8))
                    }
                    FilledTonalButton(onClick = onAddMore) {
                        Icon(Icons.Default.Add, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(stringResource(R.string.merge_add_more))
                    }
                }
            }
        }

        state.selectedFiles.forEachIndexed { index, file ->
            FadeInItem(40 * index) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MnSurface)
                ) {
                    Row(
                        Modifier.fillMaxWidth().padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text("${index + 1}. ${file.name}", color = Color.White)
                            Text(formatDuration(file.duration), style = MaterialTheme.typography.bodySmall, color = Color(0xFF94A3B8))
                        }
                        Column {
                            IconButton(onClick = { onMove(index, index - 1) }, enabled = index > 0) {
                                Icon(Icons.Default.KeyboardArrowUp, stringResource(R.string.merge_up))
                            }
                            IconButton(
                                onClick = { onMove(index, index + 1) },
                                enabled = index < state.selectedFiles.lastIndex
                            ) {
                                Icon(Icons.Default.KeyboardArrowDown, stringResource(R.string.merge_down))
                            }
                        }
                    }
                }
            }
        }

        FadeInItem(60) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MnSurface)
            ) {
                Column(Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(stringResource(R.string.merge_crossfade), style = MaterialTheme.typography.titleSmall, color = Color.White)
                            Text(stringResource(R.string.merge_crossfade_sub), style = MaterialTheme.typography.bodySmall, color = Color(0xFF94A3B8))
                        }
                        Switch(checked = state.crossfadeEnabled, onCheckedChange = onSetCrossfadeEnabled)
                    }
                    if (state.crossfadeEnabled) {
                        Spacer(Modifier.height(8.dp))
                        Text(stringResource(R.string.merge_crossfade_dur, state.crossfadeDuration))
                        Slider(
                            value = state.crossfadeDuration.toFloat(),
                            onValueChange = { onSetCrossfadeDuration(it.toInt()) },
                            valueRange = 1f..10f
                        )
                    }
                }
            }
        }

        if (state.selectedFiles.size < 2) {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)) {
                Text(stringResource(R.string.merge_need2), modifier = Modifier.padding(16.dp))
            }
        }

        Button(
            onClick = onSave,
            modifier = Modifier.fillMaxWidth(),
            enabled = state.selectedFiles.size >= 2,
            colors = ButtonDefaults.buttonColors(containerColor = MnCyan, contentColor = Color(0xFF041C1E))
        ) {
            Text(stringResource(R.string.merge_save), fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
fun ConverterScreen(
    state: EditorState,
    onSetFormat: (String) -> Unit,
    onSetBitrate: (Int) -> Unit,
    onSave: () -> Unit,
    onBatchConvert: () -> Unit,
    onBackClick: () -> Unit
) {
    BackHandler { onBackClick() }
    val formats = listOf("mp3", "wav", "m4a", "ogg", "flac")
    val bitrates = listOf(128, 192, 256, 320)
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        FadeInItem(0) {
            Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MnSurface)) {
                Column(Modifier.padding(16.dp)) {
                    Text(stringResource(R.string.conv_format), style = MaterialTheme.typography.titleSmall, color = Color.White)
                    formats.forEach { f ->
                        Row(
                            Modifier.fillMaxWidth().clickable { onSetFormat(f) }.padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(selected = state.selectedFormat == f, onClick = { onSetFormat(f) })
                            Text(f.uppercase(), modifier = Modifier.padding(start = 8.dp))
                        }
                    }
                }
            }
        }
        if (state.selectedFormat in listOf("mp3", "m4a", "ogg")) {
            FadeInItem(80) {
                Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MnSurface)) {
                    Column(Modifier.padding(16.dp)) {
                        Text(stringResource(R.string.conv_bitrate, state.bitrate), style = MaterialTheme.typography.titleSmall, color = Color.White)
                        Spacer(Modifier.height(8.dp))
                        bitrates.forEach { b ->
                            Row(
                                Modifier.fillMaxWidth().clickable { onSetBitrate(b) }.padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(selected = state.bitrate == b, onClick = { onSetBitrate(b) })
                                Text(stringResource(R.string.conv_kbps, b), modifier = Modifier.padding(start = 8.dp))
                            }
                        }
                    }
                }
            }
        }
        FadeInItem(120) {
            Button(
                onClick = onSave,
                modifier = Modifier.fillMaxWidth(),
                enabled = state.selectedFiles.isNotEmpty(),
                colors = ButtonDefaults.buttonColors(containerColor = MnCyan, contentColor = Color(0xFF041C1E))
            ) {
                Text(stringResource(R.string.conv_save, state.selectedFormat.uppercase()), fontWeight = FontWeight.Bold)
            }
        }
        FadeInItem(160) {
            Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MnSurface)) {
                Column(Modifier.padding(16.dp)) {
                    Text(stringResource(R.string.conv_batch), style = MaterialTheme.typography.titleSmall, color = Color.White)
                    Spacer(Modifier.height(8.dp))
                    Text(stringResource(R.string.conv_batch_sub, state.selectedFiles.size), style = MaterialTheme.typography.bodySmall, color = Color(0xFF94A3B8))
                    Spacer(Modifier.height(12.dp))
                    OutlinedButton(
                        onClick = onBatchConvert,
                        modifier = Modifier.fillMaxWidth(),
                        enabled = state.selectedFiles.isNotEmpty()
                    ) {
                        Text(stringResource(R.string.conv_batch_btn))
                    }
                }
            }
        }
    }
}

@Composable
fun SplitScreen(state: EditorState, onSave: (Long) -> Unit, onBackClick: () -> Unit) {
    BackHandler { onBackClick() }
    val file = state.selectedFiles.firstOrNull()
    val total = file?.duration ?: 0L
    var splitAtMs by remember(file?.id) { mutableLongStateOf((total / 2).coerceAtLeast(1000L)) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (file == null) {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)) {
                Text(stringResource(R.string.need_file), modifier = Modifier.padding(16.dp))
            }
        } else {
            FadeInItem(0) {
                Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MnSurface)) {
                    Column(Modifier.padding(16.dp)) {
                        Icon(Icons.AutoMirrored.Filled.CallSplit, null, tint = MnCyan)
                        Spacer(Modifier.height(8.dp))
                        Text(stringResource(R.string.split_title), style = MaterialTheme.typography.titleMedium, color = Color.White)
                        Text(file.name, style = MaterialTheme.typography.bodySmall, color = Color(0xFF94A3B8))
                    }
                }
            }
            FadeInItem(90) {
                Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MnSurface)) {
                    Column(Modifier.padding(16.dp)) {
                        Text(stringResource(R.string.split_point, formatTimeMs(splitAtMs)), style = MaterialTheme.typography.titleSmall, color = Color.White)
                        Slider(
                            value = splitAtMs.toFloat(),
                            onValueChange = { splitAtMs = it.toLong() },
                            valueRange = 1000f..(total - 1000).toFloat().coerceAtLeast(2000f)
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(stringResource(R.string.split_part1, formatTimeMs(splitAtMs)), color = MnCyan)
                        Text(stringResource(R.string.split_part2, formatTimeMs(splitAtMs), formatTimeMs(total)), color = MnPink)
                    }
                }
            }
            Button(
                onClick = { onSave(splitAtMs) },
                modifier = Modifier.fillMaxWidth(),
                enabled = splitAtMs > 1000L && total > 2000L,
                colors = ButtonDefaults.buttonColors(containerColor = MnCyan, contentColor = Color(0xFF041C1E))
            ) {
                Text(stringResource(R.string.split_save), fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
fun EffectsScreen(
    state: EditorState,
    onReverse: () -> Unit,
    onLoop: (Int) -> Unit,
    onDenoise: () -> Unit,
    onNormalize: () -> Unit,
    onBackClick: () -> Unit
) {
    BackHandler { onBackClick() }
    val file = state.selectedFiles.firstOrNull()
    var loopCount by remember { mutableIntStateOf(2) }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (file == null) {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)) {
                Text(stringResource(R.string.need_file), modifier = Modifier.padding(16.dp))
            }
        } else {
            FadeInItem(0) {
                Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MnSurface)) {
                    Column(Modifier.padding(16.dp)) {
                        Text(file.name, style = MaterialTheme.typography.titleMedium, color = Color.White)
                        Text("${stringResource(R.string.trim_duration)} ${formatDuration(file.duration)}", color = Color(0xFF94A3B8))
                    }
                }
            }
            FadeInItem(80) {
                Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MnSurface)) {
                    Column(Modifier.padding(16.dp)) {
                        Text(stringResource(R.string.fx_denoise), style = MaterialTheme.typography.titleSmall, color = Color.White)
                        Spacer(Modifier.height(4.dp))
                        Text(stringResource(R.string.fx_denoise_sub), style = MaterialTheme.typography.bodySmall, color = Color(0xFF94A3B8))
                        Spacer(Modifier.height(12.dp))
                        Button(onClick = onDenoise, modifier = Modifier.fillMaxWidth()) {
                            Text(stringResource(R.string.fx_denoise_btn))
                        }
                    }
                }
            }
            FadeInItem(140) {
                Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MnSurface)) {
                    Column(Modifier.padding(16.dp)) {
                        Text(stringResource(R.string.fx_normalize), style = MaterialTheme.typography.titleSmall, color = Color.White)
                        Spacer(Modifier.height(4.dp))
                        Text(stringResource(R.string.fx_normalize_sub), style = MaterialTheme.typography.bodySmall, color = Color(0xFF94A3B8))
                        Spacer(Modifier.height(12.dp))
                        Button(onClick = onNormalize, modifier = Modifier.fillMaxWidth()) {
                            Text(stringResource(R.string.fx_normalize_btn))
                        }
                    }
                }
            }
            FadeInItem(200) {
                Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MnSurface)) {
                    Column(Modifier.padding(16.dp)) {
                        Text(stringResource(R.string.fx_reverse), style = MaterialTheme.typography.titleSmall, color = Color.White)
                        Spacer(Modifier.height(4.dp))
                        Text(stringResource(R.string.fx_reverse_sub), style = MaterialTheme.typography.bodySmall, color = Color(0xFF94A3B8))
                        Spacer(Modifier.height(12.dp))
                        OutlinedButton(onClick = onReverse, modifier = Modifier.fillMaxWidth()) {
                            Text(stringResource(R.string.fx_reverse_btn))
                        }
                    }
                }
            }
            FadeInItem(260) {
                Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MnSurface)) {
                    Column(Modifier.padding(16.dp)) {
                        Text(stringResource(R.string.fx_loop), style = MaterialTheme.typography.titleSmall, color = Color.White)
                        Spacer(Modifier.height(4.dp))
                        Text(stringResource(R.string.fx_loop_sub), style = MaterialTheme.typography.bodySmall, color = Color(0xFF94A3B8))
                        Spacer(Modifier.height(12.dp))
                        Text(stringResource(R.string.fx_loop_count, loopCount))
                        Slider(
                            value = loopCount.toFloat(),
                            onValueChange = { loopCount = it.toInt() },
                            valueRange = 1f..10f
                        )
                        Spacer(Modifier.height(12.dp))
                        OutlinedButton(onClick = { onLoop(loopCount) }, modifier = Modifier.fillMaxWidth()) {
                            Text(stringResource(R.string.fx_loop_btn))
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun MetadataScreen(
    state: EditorState,
    onPrefill: (String, String, String, Int) -> Unit,
    onSetTitle: (String) -> Unit,
    onSetArtist: (String) -> Unit,
    onSetAlbum: (String) -> Unit,
    onSetYear: (Int) -> Unit,
    onPickCover: () -> Unit,
    onRemoveCover: () -> Unit,
    onApply: () -> Unit,
    onBackClick: () -> Unit
) {
    BackHandler { onBackClick() }
    val context = LocalContext.current
    val firstFile = state.selectedFiles.firstOrNull()
    var curTitle by remember { mutableStateOf("") }
    var curArtist by remember { mutableStateOf("") }
    var curAlbum by remember { mutableStateOf("") }
    var curYear by remember { mutableStateOf("") }
    var coverBytes by remember { mutableStateOf<ByteArray?>(null) }

    LaunchedEffect(firstFile?.id) {
        coverBytes = null
        if (firstFile != null) {
            val r = MediaMetadataRetriever()
            try {
                r.setDataSource(context, firstFile.uri)
                val title = r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE) ?: ""
                val artist = r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST)
                    ?: r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_AUTHOR) ?: ""
                val album = r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ALBUM) ?: ""
                val year = r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DATE)?.toIntOrNull() ?: 0
                coverBytes = r.embeddedPicture
                onPrefill(title, artist, album, year)
                curTitle = title
                curArtist = artist
                curAlbum = album
                curYear = if (year > 0) year.toString() else ""
            } catch (_: Exception) {
            } finally {
                r.release()
            }
        }
    }

    val coverBitmap = remember(coverBytes) {
        val bytes = coverBytes
        if (bytes != null) BitmapFactory.decodeByteArray(bytes, 0, bytes.size) else null
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        FadeInItem(0) {
            Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MnSurface)) {
                Column(Modifier.padding(16.dp)) {
                    Text(stringResource(R.string.md_files, state.selectedFiles.size), style = MaterialTheme.typography.titleMedium, color = Color.White)
                    state.selectedFiles.take(4).forEach { f ->
                        Text("• ${f.name}", style = MaterialTheme.typography.bodySmall, color = Color(0xFF94A3B8))
                    }
                    if (state.selectedFiles.size > 4) {
                        Text(stringResource(R.string.md_more, state.selectedFiles.size - 4), style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
        FadeInItem(60) {
            Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MnSurface)) {
                Column(Modifier.padding(16.dp)) {
                    Text(stringResource(R.string.md_current), style = MaterialTheme.typography.titleSmall, color = Color.White)
                    Spacer(Modifier.height(8.dp))
                    Text("${stringResource(R.string.meta_title)}: ${curTitle.ifBlank { "—" }}")
                    Text("${stringResource(R.string.meta_artist)}: ${curArtist.ifBlank { "—" }}")
                    Text("${stringResource(R.string.meta_album)}: ${curAlbum.ifBlank { "—" }}")
                    Text("${stringResource(R.string.meta_year)}: ${curYear.ifBlank { "—" }}")
                    Spacer(Modifier.height(8.dp))
                    if (coverBitmap != null) {
                        Image(
                            bitmap = coverBitmap.asImageBitmap(),
                            contentDescription = stringResource(R.string.md_cover_current),
                            modifier = Modifier.size(96.dp).clip(RoundedCornerShape(10.dp)),
                            contentScale = ContentScale.Crop
                        )
                    } else {
                        Text(stringResource(R.string.md_no_cover), style = MaterialTheme.typography.bodySmall, color = Color(0xFF94A3B8))
                    }
                }
            }
        }
        FadeInItem(120) {
            Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MnSurface)) {
                Column(Modifier.padding(16.dp)) {
                    Text(stringResource(R.string.md_new), style = MaterialTheme.typography.titleSmall, color = Color.White)
                    Text(stringResource(R.string.md_new_hint), style = MaterialTheme.typography.bodySmall, color = Color(0xFF94A3B8))
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = state.metadata.title,
                        onValueChange = onSetTitle,
                        label = { Text(stringResource(R.string.meta_title)) },
                        placeholder = { Text(stringResource(R.string.md_ph_title)) },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = state.metadata.artist,
                        onValueChange = onSetArtist,
                        label = { Text(stringResource(R.string.meta_artist)) },
                        placeholder = { Text(stringResource(R.string.md_ph_artist)) },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = state.metadata.album,
                        onValueChange = onSetAlbum,
                        label = { Text(stringResource(R.string.meta_album)) },
                        placeholder = { Text(stringResource(R.string.md_ph_album)) },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = if (state.metadata.year == 0) "" else state.metadata.year.toString(),
                        onValueChange = { txt -> onSetYear(txt.toIntOrNull() ?: 0) },
                        label = { Text(stringResource(R.string.meta_year)) },
                        placeholder = { Text(stringResource(R.string.md_ph_year)) },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                    )
                }
            }
        }
        FadeInItem(180) {
            Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MnSurface)) {
                Column(Modifier.padding(16.dp)) {
                    Text(stringResource(R.string.md_cover), style = MaterialTheme.typography.titleSmall, color = Color.White)
                    Spacer(Modifier.height(8.dp))
                    if (state.metadataCoverUri != null) {
                        Text(stringResource(R.string.md_cover_new), color = MnCyan)
                        Spacer(Modifier.height(8.dp))
                        OutlinedButton(onClick = onRemoveCover) { Text(stringResource(R.string.md_cover_remove)) }
                    } else {
                        Button(onClick = onPickCover, modifier = Modifier.fillMaxWidth()) {
                            Text(stringResource(R.string.md_cover_pick))
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(stringResource(R.string.md_cover_note), style = MaterialTheme.typography.bodySmall, color = Color(0xFF94A3B8))
                }
            }
        }
        FadeInItem(240) {
            Column {
                Text(stringResource(R.string.md_inplace), style = MaterialTheme.typography.bodySmall, color = Color(0xFF94A3B8))
                Spacer(Modifier.height(8.dp))
                Button(
                    onClick = onApply,
                    modifier = Modifier.fillMaxWidth(),
                    enabled = state.selectedFiles.isNotEmpty(),
                    colors = ButtonDefaults.buttonColors(containerColor = MnCyan, contentColor = Color(0xFF041C1E))
                ) {
                    Text(stringResource(R.string.md_apply, state.selectedFiles.size), fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
fun HistoryScreen(state: EditorState, onClear: () -> Unit, onBackClick: () -> Unit) {
    BackHandler { onBackClick() }
    val df = SimpleDateFormat("dd.MM HH:mm", Locale.getDefault())
    Column(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(stringResource(R.string.hist_title, state.history.size), style = MaterialTheme.typography.titleLarge, color = Color.White)
            if (state.history.isNotEmpty()) {
                OutlinedButton(onClick = onClear) {
                    Icon(Icons.Default.Delete, null)
                    Spacer(Modifier.width(4.dp))
                    Text(stringResource(R.string.hist_clear))
                }
            }
        }
        LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (state.history.isEmpty()) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MnSurface)
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(32.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(Icons.Default.History, null, modifier = Modifier.size(64.dp), tint = MnCyan)
                            Spacer(Modifier.height(16.dp))
                            Text(stringResource(R.string.hist_empty), color = Color.White)
                            Text(stringResource(R.string.hist_empty_hint), color = Color(0xFF94A3B8))
                        }
                    }
                }
            }
            items(state.history) { item ->
                Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MnSurface)) {
                    Row(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.AudioFile, null, tint = MnCyan)
                        Spacer(Modifier.width(16.dp))
                        Column(Modifier.weight(1f)) {
                            Text(item.name, style = MaterialTheme.typography.titleSmall, color = Color.White)
                            Text("${item.action} • ${df.format(Date(item.timestamp))}", style = MaterialTheme.typography.bodySmall, color = Color(0xFF94A3B8))
                        }
                    }
                }
            }
        }
    }
}

/**
 * Display & Security Settings matching MN Music Player's 7 dark themes + privacy/battery status.
 */
@Composable
fun SettingsScreen(
    onOpenThemes: () -> Unit,
    onBackClick: () -> Unit
) {
    BackHandler { onBackClick() }
    val context = LocalContext.current
    val versionName = remember {
        runCatching {
            context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: "1.0.0"
        }.getOrDefault("1.0.0")
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        FadeInItem(0) {
            Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MnSurface)) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Palette, contentDescription = null, tint = MnCyan)
                        Spacer(Modifier.width(8.dp))
                        Text("Display Theme (MN Music Style)", style = MaterialTheme.typography.titleMedium, color = Color.White, fontWeight = FontWeight.Bold)
                    }
                    Text(
                        "Whole app switches instantly and remembers your theme.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFF94A3B8)
                    )
                    MnThemeOption.entries.forEach { option ->
                        val selected = MnThemeState.current == option
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(Brush.horizontalGradient(listOf(option.glowTop, option.bg)))
                                .border(
                                    width = if (selected) 2.dp else 1.dp,
                                    color = if (selected) option.primary else Color.White.copy(alpha = 0.08f),
                                    shape = RoundedCornerShape(14.dp)
                                )
                                .clickable { MnThemeState.set(option) }
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(option.emoji, fontSize = 20.sp)
                            Spacer(Modifier.width(10.dp))
                            Text(option.displayName, color = Color.White, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                            Box(Modifier.size(14.dp).clip(CircleShape).background(option.primary))
                            Spacer(Modifier.width(6.dp))
                            Box(Modifier.size(14.dp).clip(CircleShape).background(option.secondary))
                            if (selected) {
                                Spacer(Modifier.width(8.dp))
                                Icon(Icons.Default.CheckCircle, contentDescription = "Selected", tint = option.primary)
                            }
                        }
                    }
                    OutlinedButton(onClick = onOpenThemes, modifier = Modifier.fillMaxWidth()) {
                        Text("Open Quick Theme Picker")
                    }
                }
            }
        }

        FadeInItem(60) {
            Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MnSurface)) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Lock, contentDescription = null, tint = MnCyan)
                        Spacer(Modifier.width(8.dp))
                        Text("Offline & Security Guarantees", style = MaterialTheme.typography.titleMedium, color = Color.White, fontWeight = FontWeight.Bold)
                    }
                    Text("• 100% Offline: Zero INTERNET or network permissions.", color = Color(0xFFCBD5E1), fontSize = 13.sp)
                    Text("• Ad-Free & Tracker-Free: Zero ads, analytics, or telemetry.", color = Color(0xFFCBD5E1), fontSize = 13.sp)
                    Text("• Scoped File Access: Opens only the MP3 files you select via Android picker.", color = Color(0xFFCBD5E1), fontSize = 13.sp)
                    Text("• Backup Disabled: allowBackup=false keeps private files off cloud backups.", color = Color(0xFFCBD5E1), fontSize = 13.sp)
                }
            }
        }

        FadeInItem(120) {
            Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MnSurface)) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.BatteryChargingFull, contentDescription = null, tint = MnPink)
                        Spacer(Modifier.width(8.dp))
                        Text("Zero-Battery Architecture", style = MaterialTheme.typography.titleMedium, color = Color.White, fontWeight = FontWeight.Bold)
                    }
                    Text("• No background services, alarms, or wake locks.", color = Color(0xFFCBD5E1), fontSize = 13.sp)
                    Text("• Preview playback and timers halt automatically on minimize (ON_STOP).", color = Color(0xFFCBD5E1), fontSize = 13.sp)
                    Spacer(Modifier.height(4.dp))
                    Text("MN Mp3 Edit • v$versionName", color = MnCyan, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}
