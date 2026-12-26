package com.mn.mp3edit.viewmodel

import android.app.Application
import android.content.Context
import android.media.MediaMetadataRetriever
import android.net.Uri
import androidx.documentfile.provider.DocumentFile
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.arthenica.ffmpegkit.FFmpegKit
import com.arthenica.ffmpegkit.FFmpegKitConfig
import com.arthenica.ffmpegkit.FFmpegSession
import com.mn.mp3edit.R
import com.mn.mp3edit.data.AudioFile
import com.mn.mp3edit.data.AudioMetadata
import com.mn.mp3edit.data.HistoryItem
import com.mn.mp3edit.data.TrimSnapshot
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

sealed class EditorScreen {
    object Home : EditorScreen()
    object Trim : EditorScreen()
    object TrimLossless : EditorScreen()
    object Merge : EditorScreen()
    object Converter : EditorScreen()
    object Split : EditorScreen()
    object Effects : EditorScreen()
    object Metadata : EditorScreen()
    object History : EditorScreen()
    object Settings : EditorScreen()
}

private data class Tags(
    val title: String = "",
    val artist: String = "",
    val album: String = "",
    val year: Int = 0
)

data class EditorState(
    val currentScreen: EditorScreen = EditorScreen.Home,
    val selectedFiles: List<AudioFile> = emptyList(),
    val isLoading: Boolean = false,
    val message: String? = null,
    val messageIsError: Boolean = false,
    val trimStart: Long = 0,
    val trimEnd: Long = 0,
    val fadeInSec: Int = 0,
    val fadeOutSec: Int = 0,
    val fadeInEnabled: Boolean = false,
    val fadeOutEnabled: Boolean = false,
    val volumeMultiplier: Float = 1.0f,
    val speedMultiplier: Float = 1.0f,
    val eqGains: List<Float> = listOf(0f, 0f, 0f, 0f, 0f),
    val selectedFormat: String = "mp3",
    val bitrate: Int = 192,
    val history: List<HistoryItem> = emptyList(),
    val saveFileName: String = "",
    val trimOutputFormat: String = "mp3",
    val crossfadeEnabled: Boolean = false,
    val crossfadeDuration: Int = 3,
    val metadata: AudioMetadata = AudioMetadata(),
    val metadataCoverUri: Uri? = null,
    val titleDirty: Boolean = false,
    val artistDirty: Boolean = false,
    val albumDirty: Boolean = false,
    val yearDirty: Boolean = false,
    val coverTouched: Boolean = false
)

class AudioEditorViewModel(application: Application) : AndroidViewModel(application) {
    private val _state = MutableStateFlow(EditorState())
    val state: StateFlow<EditorState> = _state

    private val _stats = MutableStateFlow(0L)
    val stats: StateFlow<Long> = _stats

    private val undoStack = mutableListOf<TrimSnapshot>()
    private val redoStack = mutableListOf<TrimSnapshot>()
    private val historyMax = 20
    private var activeOps = 0
    private val ffmpegMutex = Mutex()

    init {
        loadHistory()
        FFmpegKitConfig.enableStatisticsCallback { stats ->
            _stats.value = stats.time.toLong()
        }
    }

    fun navigate(screen: EditorScreen) {
        _state.value = _state.value.copy(currentScreen = screen)
    }

    fun addFile(file: AudioFile) {
        _state.value = _state.value.copy(selectedFiles = _state.value.selectedFiles + file)
    }

    fun removeFile(id: String) {
        _state.value = _state.value.copy(selectedFiles = _state.value.selectedFiles.filterNot { it.id == id })
    }

    fun setMessage(msg: String?, isError: Boolean = false) {
        _state.value = _state.value.copy(message = msg, messageIsError = isError)
    }

    private fun setLoading(loading: Boolean) {
        if (loading) {
            activeOps++
            if (activeOps == 1) _stats.value = 0L
        } else {
            activeOps = (activeOps - 1).coerceAtLeast(0)
        }
        _state.value = _state.value.copy(isLoading = activeOps > 0)
    }

    fun cancelOperation() {
        FFmpegKit.cancel()
    }

    fun updateTrim(start: Long, end: Long) {
        _state.value = _state.value.copy(trimStart = start, trimEnd = end)
    }

    fun setFadeIn(sec: Int) {
        _state.value = _state.value.copy(fadeInSec = sec)
    }

    fun setFadeOut(sec: Int) {
        _state.value = _state.value.copy(fadeOutSec = sec)
    }

    fun setFadeInEnabled(b: Boolean) {
        val it = _state.value
        _state.value = it.copy(
            fadeInEnabled = b,
            fadeInSec = if (b && it.fadeInSec == 0) 2 else it.fadeInSec
        )
    }

    fun setFadeOutEnabled(b: Boolean) {
        val it = _state.value
        _state.value = it.copy(
            fadeOutEnabled = b,
            fadeOutSec = if (b && it.fadeOutSec == 0) 2 else it.fadeOutSec
        )
    }

    fun setVolume(v: Float) {
        _state.value = _state.value.copy(volumeMultiplier = v)
    }

    fun setSpeed(s: Float) {
        _state.value = _state.value.copy(speedMultiplier = s)
    }

    fun setEqGain(band: Int, gain: Float) {
        val list = _state.value.eqGains.toMutableList()
        if (band in list.indices) list[band] = gain
        _state.value = _state.value.copy(eqGains = list)
    }

    fun setFormat(fmt: String) {
        _state.value = _state.value.copy(selectedFormat = fmt)
    }

    fun setBitrate(b: Int) {
        _state.value = _state.value.copy(bitrate = b)
    }

    fun setSaveFileName(name: String) {
        _state.value = _state.value.copy(saveFileName = name)
    }

    fun setTrimOutputFormat(fmt: String) {
        _state.value = _state.value.copy(trimOutputFormat = fmt)
    }

    fun setCrossfadeEnabled(b: Boolean) {
        _state.value = _state.value.copy(crossfadeEnabled = b)
    }

    fun setCrossfadeDuration(sec: Int) {
        _state.value = _state.value.copy(crossfadeDuration = sec)
    }

    fun setMetadataTitle(t: String) {
        val it = _state.value
        _state.value = it.copy(metadata = it.metadata.copy(title = t), titleDirty = true)
    }

    fun setMetadataArtist(a: String) {
        val it = _state.value
        _state.value = it.copy(metadata = it.metadata.copy(artist = a), artistDirty = true)
    }

    fun setMetadataAlbum(a: String) {
        val it = _state.value
        _state.value = it.copy(metadata = it.metadata.copy(album = a), albumDirty = true)
    }

    fun setMetadataYear(y: Int) {
        val it = _state.value
        _state.value = it.copy(metadata = it.metadata.copy(year = y), yearDirty = true)
    }

    fun setMetadataCover(uri: Uri) {
        _state.value = _state.value.copy(metadataCoverUri = uri, coverTouched = true)
    }

    fun removeMetadataCover() {
        _state.value = _state.value.copy(metadataCoverUri = null, coverTouched = true)
    }

    fun prefillMetadata(title: String, artist: String, album: String, year: Int) {
        _state.value = _state.value.copy(
            metadata = AudioMetadata(title, artist, album, year),
            titleDirty = false, artistDirty = false, albumDirty = false, yearDirty = false,
            coverTouched = false
        )
    }

    fun reorderFiles(from: Int, to: Int) {
        val list = _state.value.selectedFiles.toMutableList()
        if (from !in list.indices || to !in list.indices) return
        val item = list.removeAt(from)
        list.add(to, item)
        _state.value = _state.value.copy(selectedFiles = list)
    }

    fun saveSnapshot() {
        val s = _state.value
        undoStack.add(
            TrimSnapshot(s.trimStart, s.trimEnd, s.fadeInSec, s.fadeOutSec, s.volumeMultiplier, s.speedMultiplier, s.eqGains)
        )
        if (undoStack.size > 30) undoStack.removeAt(0)
        redoStack.clear()
    }

    fun undo() {
        if (undoStack.isEmpty()) return
        val s = _state.value
        redoStack.add(
            TrimSnapshot(s.trimStart, s.trimEnd, s.fadeInSec, s.fadeOutSec, s.volumeMultiplier, s.speedMultiplier, s.eqGains)
        )
        val snap = undoStack.removeAt(undoStack.lastIndex)
        _state.value = s.copy(
            trimStart = snap.startMs, trimEnd = snap.endMs,
            fadeInSec = snap.fadeIn, fadeOutSec = snap.fadeOut,
            volumeMultiplier = snap.volume, speedMultiplier = snap.speed,
            eqGains = snap.eqGains
        )
    }

    fun redo() {
        if (redoStack.isEmpty()) return
        val s = _state.value
        undoStack.add(
            TrimSnapshot(s.trimStart, s.trimEnd, s.fadeInSec, s.fadeOutSec, s.volumeMultiplier, s.speedMultiplier, s.eqGains)
        )
        val snap = redoStack.removeAt(redoStack.lastIndex)
        _state.value = s.copy(
            trimStart = snap.startMs, trimEnd = snap.endMs,
            fadeInSec = snap.fadeIn, fadeOutSec = snap.fadeOut,
            volumeMultiplier = snap.volume, speedMultiplier = snap.speed,
            eqGains = snap.eqGains
        )
    }

    private fun loadHistory() {
        val raw = getApplication<Application>().getSharedPreferences("history", Context.MODE_PRIVATE)
            .getString("items", "[]") ?: "[]"
        val arr = JSONArray(raw)
        val list = mutableListOf<HistoryItem>()
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            list.add(
                HistoryItem(
                    o.getString("id"), o.getString("name"),
                    Uri.parse(o.getString("uri")), o.getString("action"), o.getLong("timestamp")
                )
            )
        }
        _state.value = _state.value.copy(history = list)
    }

    private fun saveHistory() {
        val arr = JSONArray()
        _state.value.history.forEach {
            arr.put(JSONObject().apply {
                put("id", it.id)
                put("name", it.name)
                put("uri", it.uri.toString())
                put("action", it.action)
                put("timestamp", it.timestamp)
            })
        }
        getApplication<Application>().getSharedPreferences("history", Context.MODE_PRIVATE)
            .edit().putString("items", arr.toString()).apply()
    }

    private fun addHistory(name: String, uri: Uri, action: String) {
        val list = listOf(HistoryItem(UUID.randomUUID().toString(), name, uri, action, System.currentTimeMillis())) +
            _state.value.history
        _state.value = _state.value.copy(history = list.take(historyMax))
        saveHistory()
    }

    fun clearHistory() {
        _state.value = _state.value.copy(history = emptyList())
        saveHistory()
    }

    private fun buildAudioFilter(totalDurationMs: Long): String? {
        val s = _state.value
        val durSec = totalDurationMs / 1000.0
        val parts = mutableListOf<String>()
        if (s.fadeInEnabled && s.fadeInSec > 0) {
            val d = minOf(s.fadeInSec.toDouble(), durSec / 2).coerceAtLeast(0.1)
            parts.add("afade=t=in:st=0:d=$d")
        }
        if (s.fadeOutEnabled && s.fadeOutSec > 0) {
            val d = minOf(s.fadeOutSec.toDouble(), durSec / 2).coerceAtLeast(0.1)
            val st = (durSec - d).coerceAtLeast(0.0)
            parts.add("afade=t=out:st=$st:d=$d")
        }
        if (s.volumeMultiplier != 1.0f) parts.add("volume=${s.volumeMultiplier}")
        if (s.speedMultiplier != 1.0f) {
            var sp = s.speedMultiplier
            while (sp > 2.0f) { parts.add("atempo=2.0"); sp /= 2.0f }
            while (sp < 0.5f) { parts.add("atempo=0.5"); sp /= 0.5f }
            parts.add("atempo=$sp")
        }
        val eqFreqs = listOf(60, 230, 910, 3600, 14000)
        s.eqGains.forEachIndexed { i, g ->
            if (g != 0f) parts.add("equalizer=f=${eqFreqs[i]}:t=q:w=1.5:g=$g")
        }
        return if (parts.isEmpty()) null else parts.joinToString(",")
    }

    private fun appendMetadataArgs(args: MutableList<String>, meta: AudioMetadata = _state.value.metadata) {
        if (meta.title.isNotBlank()) { args.add("-metadata"); args.add("title=${meta.title}") }
        if (meta.artist.isNotBlank()) { args.add("-metadata"); args.add("artist=${meta.artist}") }
        if (meta.album.isNotBlank()) { args.add("-metadata"); args.add("album=${meta.album}") }
        if (meta.year > 0) { args.add("-metadata"); args.add("date=${meta.year}") }
    }

    private fun audioExtOf(name: String?): String {
        val raw = name?.substringAfterLast('.', "mp3")?.lowercase() ?: "mp3"
        return if (raw in listOf("mp3", "m4a", "aac", "ogg", "oga", "flac", "wav")) raw else "mp3"
    }

    private fun audioCodecNameFor(ext: String): String = when (ext) {
        "m4a", "aac" -> "aac"
        "ogg", "oga" -> "libvorbis"
        "flac" -> "flac"
        "wav" -> "pcm_s16le"
        else -> "libmp3lame"
    }

    /** Executes FFmpeg via argument array (no shell/quote parsing issues). */
    private suspend fun runFfmpegArgs(args: List<String>): FFmpegSession =
        withContext(Dispatchers.IO) {
            ffmpegMutex.withLock {
                FFmpegKit.executeWithArguments(args.toTypedArray())
            }
        }

    private fun readTags(ctx: Context, uri: Uri): Tags {
        val r = MediaMetadataRetriever()
        return try {
            r.setDataSource(ctx, uri)
            Tags(
                r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE) ?: "",
                r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST)
                    ?: r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_AUTHOR) ?: "",
                r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ALBUM) ?: "",
                r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DATE)?.toIntOrNull() ?: 0
            )
        } catch (_: Exception) {
            Tags()
        } finally {
            r.release()
        }
    }

    fun trimAudio(inputUri: Uri, startMs: Long, endMs: Long, outputUri: Uri) {
        viewModelScope.launch {
            setLoading(true)
            val ctx = getApplication<Application>()
            val s = _state.value
            val srcExt = audioExtOf(s.selectedFiles.firstOrNull()?.name)
            val input = copyToCache(ctx, inputUri, "in_trim.$srcExt")
            val stage1 = File(ctx.cacheDir, "stage1_trim_${UUID.randomUUID()}.mkv")
            val output = File(ctx.cacheDir, "out_trim_${UUID.randomUUID()}.${s.trimOutputFormat}")
            try {
                val durMs = (endMs - startMs).coerceAtLeast(1L)
                val cut = runFfmpegArgs(
                    listOf(
                        "-y", "-ss", "${startMs / 1000.0}", "-i", input.absolutePath,
                        "-t", "${durMs / 1000.0}", "-map", "0:a:0", "-c", "copy", stage1.absolutePath
                    )
                )
                if (!cut.returnCode.isValueSuccess || !stage1.exists() || stage1.length() == 0L) {
                    setMessage(cut.failStackTrace?.take(120) ?: ctx.getString(R.string.msg_generic_err), true)
                    return@launch
                }
                val args = mutableListOf("-y", "-i", stage1.absolutePath)
                buildAudioFilter(durMs)?.let { filter ->
                    args.add("-af"); args.add(filter)
                }
                args.add("-acodec"); args.add(audioCodecNameFor(s.trimOutputFormat))
                if (s.trimOutputFormat == "m4a") {
                    args.add("-movflags"); args.add("+faststart")
                }
                if (s.trimOutputFormat in listOf("mp3", "m4a", "ogg")) {
                    args.add("-b:a"); args.add("${s.bitrate}k")
                }
                appendMetadataArgs(args)
                args.add(output.absolutePath)

                val session = runFfmpegArgs(args)
                if (session.returnCode.isValueSuccess && output.exists() && output.length() > 0) {
                    copyToUri(ctx, output, outputUri)
                    addHistory(s.saveFileName.ifBlank { "trimmed.${s.trimOutputFormat}" }, outputUri, "trimmed")
                    setMessage(ctx.getString(R.string.msg_trim_ok, s.trimOutputFormat.uppercase()))
                } else {
                    setMessage(session.failStackTrace?.take(120) ?: ctx.getString(R.string.msg_generic_err), true)
                }
            } catch (e: Throwable) {
                setMessage(e.message ?: ctx.getString(R.string.msg_generic_err), true)
            } finally {
                input.delete()
                stage1.delete()
                output.delete()
                setLoading(false)
            }
        }
    }

    fun trimAudioLossless(inputUri: Uri, startMs: Long, endMs: Long, outputUri: Uri) {
        viewModelScope.launch {
            setLoading(true)
            val ctx = getApplication<Application>()
            val ext = audioExtOf(_state.value.selectedFiles.firstOrNull()?.name)
            val input = copyToCache(ctx, inputUri, "in_lossless.$ext")
            val output = File(ctx.cacheDir, "out_lossless_${UUID.randomUUID()}.$ext")
            try {
                val session = runFfmpegArgs(
                    listOf(
                        "-y", "-i", input.absolutePath,
                        "-ss", "${startMs / 1000.0}", "-to", "${endMs / 1000.0}",
                        "-c", "copy", "-map", "0:a:0", output.absolutePath
                    )
                )
                if (session.returnCode.isValueSuccess && output.exists() && output.length() > 0) {
                    copyToUri(ctx, output, outputUri)
                    addHistory(_state.value.saveFileName.ifBlank { "trimmed.$ext" }, outputUri, "trimmed_lossless")
                    setMessage(ctx.getString(R.string.msg_trim_lossless_ok))
                } else {
                    setMessage(session.failStackTrace?.take(120) ?: ctx.getString(R.string.msg_generic_err), true)
                }
            } catch (e: Throwable) {
                setMessage(e.message ?: ctx.getString(R.string.msg_generic_err), true)
            } finally {
                input.delete()
                output.delete()
                setLoading(false)
            }
        }
    }

    fun applyMetadataBatch(coverUri: Uri?) {
        val files = _state.value.selectedFiles.toList()
        if (files.isEmpty()) {
            setMessage(getApplication<Application>().getString(R.string.msg_no_files), true)
            return
        }
        viewModelScope.launch {
            setLoading(true)
            val ctx = getApplication<Application>()
            val cover = if (coverUri != null) copyToCache(ctx, coverUri, "cover.jpg") else null
            var ok = 0
            var lastErr = ""
            val failed = mutableListOf<String>()
            try {
                for (file in files) {
                    val outExt = when (audioExtOf(file.name)) {
                        "m4a", "aac" -> "m4a"
                        "wav" -> "wav"
                        "ogg", "oga" -> "ogg"
                        "flac" -> "flac"
                        else -> "mp3"
                    }
                    val input = copyToCache(ctx, file.uri, "tag_in.$outExt")
                    val tmp = File(ctx.cacheDir, "tag_out_${UUID.randomUUID()}.$outExt")
                    try {
                        val cur = readTags(ctx, file.uri)
                        val s = _state.value
                        val title = if (s.titleDirty) s.metadata.title else cur.title
                        val artist = if (s.artistDirty) s.metadata.artist else cur.artist
                        val album = if (s.albumDirty) s.metadata.album else cur.album
                        val year = if (s.yearDirty) s.metadata.year else cur.year
                        val canCover = outExt in listOf("mp3", "m4a")

                        val args = mutableListOf("-y", "-i", input.absolutePath)
                        when {
                            cover != null && canCover -> {
                                args.addAll(listOf("-i", cover.absolutePath, "-map", "0:a", "-map", "1:v", "-c:a", "copy", "-c:v", "mjpeg", "-disposition:v", "attached_pic"))
                            }
                            s.coverTouched -> {
                                args.addAll(listOf("-map", "0:a", "-c", "copy"))
                            }
                            else -> {
                                args.addAll(listOf("-map", "0", "-c", "copy"))
                            }
                        }
                        if (outExt == "mp3") args.addAll(listOf("-id3v2_version", "3"))
                        appendMetadataArgs(args, AudioMetadata(title, artist, album, year))
                        args.add(tmp.absolutePath)

                        val session = runFfmpegArgs(args)
                        if (session.returnCode.isValueSuccess && tmp.exists() && tmp.length() > 0) {
                            ctx.contentResolver.openOutputStream(file.uri, "wt")?.use { o ->
                                tmp.inputStream().use { it.copyTo(o) }
                            }
                            ok++
                        } else {
                            lastErr = session.output?.take(240)
                                ?: session.failStackTrace?.take(240) ?: "FFmpeg returned empty file"
                            failed.add(file.name)
                        }
                    } catch (e: Throwable) {
                        lastErr = e.message ?: e.toString()
                        failed.add(file.name)
                    } finally {
                        input.delete()
                        tmp.delete()
                    }
                }
                addHistory("tagged_x$ok", files.first().uri, "tagged")
                val finalMsg = when {
                    ok == files.size -> ctx.getString(R.string.msg_meta_ok, ok)
                    ok > 0 -> ctx.getString(R.string.msg_meta_partial, ok, files.size, failed.joinToString(", "))
                    else -> if (lastErr.isBlank()) ctx.getString(R.string.msg_meta_failed)
                    else ctx.getString(R.string.msg_meta_err, lastErr)
                }
                setMessage(finalMsg, ok == 0)
            } finally {
                cover?.delete()
                setLoading(false)
            }
        }
    }

    fun mergeAudios(uris: List<Uri>, volumes: List<Float>, outputUri: Uri) {
        viewModelScope.launch {
            setLoading(true)
            val ctx = getApplication<Application>()
            val files = _state.value.selectedFiles
            val exts = uris.indices.map { audioExtOf(files.getOrNull(it)?.name) }
            val outExt = exts.firstOrNull() ?: "mp3"
            val allSame = exts.all { it == outExt }
            val codecName = audioCodecNameFor(outExt)
            val inputs = mutableListOf<File>()
            val prepared = mutableListOf<File>()
            val listFile = File(ctx.cacheDir, "concat_${UUID.randomUUID()}.txt")
            val output = File(ctx.cacheDir, "out_merge_${UUID.randomUUID()}.$outExt")
            try {
                uris.forEachIndexed { i, u ->
                    inputs.add(copyToCache(ctx, u, "m_$i.${exts.getOrElse(i) { "mp3" }}"))
                }
                for ((i, f) in inputs.withIndex()) {
                    val v = volumes.getOrElse(i) { 1.0f }
                    val pre = File(ctx.cacheDir, "m_pre_${UUID.randomUUID()}_$i.$outExt")
                    prepared.add(pre)
                    val args = if (allSame && v == 1.0f) {
                        listOf("-y", "-i", f.absolutePath, "-map", "0:a:0", "-c", "copy", pre.absolutePath)
                    } else {
                        val fl = mutableListOf<String>()
                        if (v != 1.0f) fl.add("volume=$v")
                        fl.add("aformat=sample_rates=44100:channel_layouts=stereo")
                        listOf(
                            "-y", "-i", f.absolutePath, "-map", "0:a:0",
                            "-af", fl.joinToString(","), "-acodec", codecName,
                            "-b:a", "${_state.value.bitrate}k", pre.absolutePath
                        )
                    }
                    val s = runFfmpegArgs(args)
                    if (!s.returnCode.isValueSuccess || !pre.exists() || pre.length() == 0L) {
                        setMessage(s.failStackTrace?.take(120) ?: ctx.getString(R.string.msg_generic_err), true)
                        return@launch
                    }
                }
                listFile.writeText(
                    prepared.joinToString("\n") { "file '${it.absolutePath.replace("'", "'\\''")}'" }
                )
                val args = mutableListOf("-y", "-f", "concat", "-safe", "0", "-i", listFile.absolutePath, "-c", "copy")
                if (outExt in listOf("m4a", "aac")) {
                    args.add("-movflags"); args.add("+faststart")
                }
                args.add(output.absolutePath)
                val session = runFfmpegArgs(args)
                if (session.returnCode.isValueSuccess && output.exists() && output.length() > 0) {
                    copyToUri(ctx, output, outputUri)
                    addHistory("merged.$outExt", outputUri, "merged")
                    setMessage(ctx.getString(R.string.msg_merge_ok))
                } else {
                    setMessage(session.failStackTrace?.take(120) ?: ctx.getString(R.string.msg_generic_err), true)
                }
            } catch (e: Throwable) {
                setMessage(e.message ?: ctx.getString(R.string.msg_generic_err), true)
            } finally {
                inputs.forEach { it.delete() }
                prepared.forEach { it.delete() }
                listFile.delete()
                output.delete()
                setLoading(false)
            }
        }
    }

    fun mergeAudiosWithCrossfade(uris: List<Uri>, volumes: List<Float>, crossfadeSec: Int, outputUri: Uri) {
        viewModelScope.launch {
            setLoading(true)
            val ctx = getApplication<Application>()
            val files = _state.value.selectedFiles
            val outExt = audioExtOf(files.firstOrNull()?.name)
            val codecName = audioCodecNameFor(outExt)
            val inputs = mutableListOf<File>()
            val output = File(ctx.cacheDir, "out_merge_cf_${UUID.randomUUID()}.$outExt")
            try {
                uris.forEachIndexed { i, u ->
                    inputs.add(copyToCache(ctx, u, "m_$i.${audioExtOf(files.getOrNull(i)?.name)}"))
                }
                val sb = StringBuilder()
                var prev = "[0:a]"
                for (i in 1 until inputs.size) {
                    val out = if (i == inputs.size - 1) "[aout]" else "[a$i]"
                    sb.append(prev).append("[").append(i).append(":a]acrossfade=d=")
                        .append(crossfadeSec).append(":c1=tri:c2=tri").append(out).append(";")
                    prev = out
                }
                val filter = sb.toString().removeSuffix(";")
                val args = mutableListOf("-y")
                inputs.forEach { args.add("-i"); args.add(it.absolutePath) }
                args.addAll(listOf("-filter_complex", filter, "-map", "[aout]", "-acodec", codecName))
                if (outExt in listOf("mp3", "m4a", "ogg")) {
                    args.add("-b:a"); args.add("${_state.value.bitrate}k")
                }
                if (outExt in listOf("m4a", "aac")) {
                    args.add("-movflags"); args.add("+faststart")
                }
                args.add(output.absolutePath)
                val session = runFfmpegArgs(args)
                if (session.returnCode.isValueSuccess && output.exists() && output.length() > 0) {
                    copyToUri(ctx, output, outputUri)
                    addHistory("merged_crossfade.$outExt", outputUri, "merged")
                    setMessage(ctx.getString(R.string.msg_merge_cross_ok))
                } else {
                    setMessage(session.failStackTrace?.take(120) ?: ctx.getString(R.string.msg_generic_err), true)
                }
            } catch (e: Throwable) {
                setMessage(e.message ?: ctx.getString(R.string.msg_generic_err), true)
            } finally {
                inputs.forEach { it.delete() }
                output.delete()
                setLoading(false)
            }
        }
    }

    fun convertAudio(inputUri: Uri, outputUri: Uri) {
        viewModelScope.launch {
            setLoading(true)
            val ctx = getApplication<Application>()
            val s = _state.value
            val srcExt = audioExtOf(s.selectedFiles.firstOrNull()?.name)
            val input = copyToCache(ctx, inputUri, "in_conv.$srcExt")
            val output = File(ctx.cacheDir, "out_conv_${UUID.randomUUID()}.${s.selectedFormat}")
            try {
                val args = mutableListOf("-y", "-i", input.absolutePath, "-map", "0:a:0", "-acodec", audioCodecNameFor(s.selectedFormat))
                if (s.selectedFormat in listOf("mp3", "m4a", "ogg")) {
                    args.add("-b:a"); args.add("${s.bitrate}k")
                }
                args.add(output.absolutePath)
                val session = runFfmpegArgs(args)
                if (session.returnCode.isValueSuccess && output.exists() && output.length() > 0) {
                    copyToUri(ctx, output, outputUri)
                    addHistory("converted.${s.selectedFormat}", outputUri, "converted")
                    setMessage(ctx.getString(R.string.msg_conv_ok))
                } else {
                    setMessage(session.failStackTrace?.take(120) ?: ctx.getString(R.string.msg_generic_err), true)
                }
            } catch (e: Throwable) {
                setMessage(e.message ?: ctx.getString(R.string.msg_generic_err), true)
            } finally {
                input.delete()
                output.delete()
                setLoading(false)
            }
        }
    }

    fun splitAudio(inputUri: Uri, splitAtMs: Long, outputUri1: Uri, outputUri2: Uri) {
        viewModelScope.launch {
            setLoading(true)
            val ctx = getApplication<Application>()
            val ext = audioExtOf(_state.value.selectedFiles.firstOrNull()?.name)
            val input = copyToCache(ctx, inputUri, "in_split.$ext")
            val out1 = File(ctx.cacheDir, "out_split1_${UUID.randomUUID()}.$ext")
            val out2 = File(ctx.cacheDir, "out_split2_${UUID.randomUUID()}.$ext")
            try {
                val s1 = runFfmpegArgs(listOf("-y", "-i", input.absolutePath, "-t", "${splitAtMs / 1000.0}", "-c", "copy", out1.absolutePath))
                val s2 = runFfmpegArgs(listOf("-y", "-ss", "${splitAtMs / 1000.0}", "-i", input.absolutePath, "-c", "copy", out2.absolutePath))
                if (s1.returnCode.isValueSuccess && s2.returnCode.isValueSuccess && out1.exists() && out2.exists()) {
                    copyToUri(ctx, out1, outputUri1)
                    copyToUri(ctx, out2, outputUri2)
                    addHistory("part1.$ext", outputUri1, "split")
                    addHistory("part2.$ext", outputUri2, "split")
                    setMessage(ctx.getString(R.string.msg_split_ok))
                } else {
                    setMessage(ctx.getString(R.string.msg_split_err), true)
                }
            } catch (e: Throwable) {
                setMessage(e.message ?: ctx.getString(R.string.msg_generic_err), true)
            } finally {
                input.delete()
                out1.delete()
                out2.delete()
                setLoading(false)
            }
        }
    }

    fun reverseAudio(inputUri: Uri, outputUri: Uri) = runSimpleAudioFilter(
        inputUri, outputUri, "areverse", "reversed", R.string.msg_reverse_ok
    )

    fun denoiseAudio(inputUri: Uri, outputUri: Uri) = runSimpleAudioFilter(
        inputUri, outputUri, "afftdn=nf=-25", "denoised", R.string.msg_denoise_ok
    )

    fun normalizeAudio(inputUri: Uri, outputUri: Uri) = runSimpleAudioFilter(
        inputUri, outputUri, "loudnorm=I=-16:TP=-1.5:LRA=11", "normalized", R.string.msg_normalize_ok
    )

    private fun runSimpleAudioFilter(
        inputUri: Uri,
        outputUri: Uri,
        filter: String,
        action: String,
        successMsgRes: Int
    ) {
        viewModelScope.launch {
            setLoading(true)
            val ctx = getApplication<Application>()
            val ext = audioExtOf(_state.value.selectedFiles.firstOrNull()?.name)
            val input = copyToCache(ctx, inputUri, "in_$action.$ext")
            val output = File(ctx.cacheDir, "out_${action}_${UUID.randomUUID()}.$ext")
            try {
                val args = mutableListOf("-y", "-i", input.absolutePath, "-af", filter, "-acodec", audioCodecNameFor(ext))
                if (ext in listOf("mp3", "m4a", "ogg")) {
                    args.add("-b:a"); args.add("${_state.value.bitrate}k")
                }
                args.add(output.absolutePath)
                val session = runFfmpegArgs(args)
                if (session.returnCode.isValueSuccess && output.exists() && output.length() > 0) {
                    copyToUri(ctx, output, outputUri)
                    addHistory("$action.$ext", outputUri, action)
                    setMessage(ctx.getString(successMsgRes))
                } else {
                    setMessage(session.failStackTrace?.take(120) ?: ctx.getString(R.string.msg_generic_err), true)
                }
            } catch (e: Throwable) {
                setMessage(e.message ?: ctx.getString(R.string.msg_generic_err), true)
            } finally {
                input.delete()
                output.delete()
                setLoading(false)
            }
        }
    }

    fun loopAudio(inputUri: Uri, loopCount: Int, outputUri: Uri) {
        viewModelScope.launch {
            setLoading(true)
            val ctx = getApplication<Application>()
            val ext = audioExtOf(_state.value.selectedFiles.firstOrNull()?.name)
            val input = copyToCache(ctx, inputUri, "in_loop.$ext")
            val output = File(ctx.cacheDir, "out_loop_${UUID.randomUUID()}.$ext")
            try {
                val args = mutableListOf(
                    "-y", "-stream_loop", loopCount.toString(), "-i", input.absolutePath,
                    "-map", "0:a:0", "-c", "copy"
                )
                if (ext in listOf("m4a", "aac")) {
                    args.add("-movflags"); args.add("+faststart")
                }
                args.add(output.absolutePath)
                val session = runFfmpegArgs(args)
                if (session.returnCode.isValueSuccess && output.exists() && output.length() > 0) {
                    copyToUri(ctx, output, outputUri)
                    addHistory("looped_x$loopCount.$ext", outputUri, "looped")
                    setMessage(ctx.getString(R.string.msg_loop_ok))
                } else {
                    setMessage(session.failStackTrace?.take(120) ?: ctx.getString(R.string.msg_generic_err), true)
                }
            } catch (e: Throwable) {
                setMessage(e.message ?: ctx.getString(R.string.msg_generic_err), true)
            } finally {
                input.delete()
                output.delete()
                setLoading(false)
            }
        }
    }

    fun batchConvertAudio(outputUri: Uri) {
        val files = _state.value.selectedFiles.toList()
        if (files.isEmpty()) {
            setMessage(getApplication<Application>().getString(R.string.msg_no_files), true)
            return
        }
        viewModelScope.launch {
            setLoading(true)
            val ctx = getApplication<Application>()
            try {
                val fmt = _state.value.selectedFormat
                val tree = DocumentFile.fromTreeUri(ctx, outputUri)
                if (tree == null || !tree.canWrite()) {
                    setMessage(ctx.getString(R.string.msg_generic_err), true)
                    return@launch
                }
                val outMime = when (fmt) {
                    "m4a" -> "audio/mp4"
                    "ogg" -> "audio/ogg"
                    "flac" -> "audio/flac"
                    "wav" -> "audio/x-wav"
                    else -> "audio/mpeg"
                }
                var ok = 0
                for ((idx, file) in files.withIndex()) {
                    val srcExt = audioExtOf(file.name)
                    val input = copyToCache(ctx, file.uri, "batch_$idx.$srcExt")
                    val output = File(ctx.cacheDir, "batch_out_${UUID.randomUUID()}_$idx.$fmt")
                    try {
                        val outName = "${file.name.substringBeforeLast('.', "audio")}_conv.$fmt"
                        val doc = tree.createFile(outMime, outName)
                        val args = mutableListOf("-y", "-i", input.absolutePath, "-acodec", audioCodecNameFor(fmt))
                        if (fmt in listOf("mp3", "m4a", "ogg")) {
                            args.add("-b:a"); args.add("${_state.value.bitrate}k")
                        }
                        args.add(output.absolutePath)
                        val session = runFfmpegArgs(args)
                        if (session.returnCode.isValueSuccess && doc != null && output.exists() && output.length() > 0) {
                            copyToUri(ctx, output, doc.uri)
                            ok++
                        }
                    } finally {
                        input.delete()
                        output.delete()
                    }
                }
                addHistory("batch_converted_x$ok", outputUri, "batch_converted")
                setMessage(ctx.getString(R.string.msg_batch_ok, ok, files.size))
            } catch (e: Throwable) {
                setMessage(e.message ?: ctx.getString(R.string.msg_generic_err), true)
            } finally {
                setLoading(false)
            }
        }
    }

    private fun copyToCache(ctx: Context, uri: Uri, name: String): File {
        val f = File(ctx.cacheDir, "${UUID.randomUUID()}_$name")
        ctx.contentResolver.openInputStream(uri)?.use { i ->
            FileOutputStream(f).use { o -> i.copyTo(o) }
        }
        return f
    }

    private fun copyToUri(ctx: Context, src: File, dest: Uri) {
        ctx.contentResolver.openOutputStream(dest)?.use { o ->
            src.inputStream().use { it.copyTo(o) }
        }
    }
}

object AudioFileUtils {
    fun getAudioDuration(context: Context, uri: Uri): Long {
        val r = MediaMetadataRetriever()
        return try {
            r.setDataSource(context, uri)
            r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLong() ?: 0L
        } catch (_: Exception) {
            0L
        } finally {
            r.release()
        }
    }
}
