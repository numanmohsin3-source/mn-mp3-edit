package com.mn.mp3edit

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Error
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.documentfile.provider.DocumentFile
import androidx.lifecycle.viewmodel.compose.viewModel
import com.mn.mp3edit.data.AudioFile
import com.mn.mp3edit.ui.ConverterScreen
import com.mn.mp3edit.ui.EffectsScreen
import com.mn.mp3edit.ui.HistoryScreen
import com.mn.mp3edit.ui.HomeScreen
import com.mn.mp3edit.ui.MergeScreen
import com.mn.mp3edit.ui.MetadataScreen
import com.mn.mp3edit.ui.SettingsScreen
import com.mn.mp3edit.ui.SplitScreen
import com.mn.mp3edit.ui.TrimLosslessScreen
import com.mn.mp3edit.ui.TrimScreen
import com.mn.mp3edit.ui.components.MnTopBar
import com.mn.mp3edit.ui.components.ThemePickerDialog
import com.mn.mp3edit.ui.formatTimeMs
import com.mn.mp3edit.ui.theme.MnBg
import com.mn.mp3edit.ui.theme.MnMp3EditTheme
import com.mn.mp3edit.ui.theme.MnSurfaceAlt
import com.mn.mp3edit.ui.theme.MnThemeState
import com.mn.mp3edit.viewmodel.AudioEditorViewModel
import com.mn.mp3edit.viewmodel.AudioFileUtils
import com.mn.mp3edit.viewmodel.EditorScreen
import java.util.UUID

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        MnThemeState.init(this)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        setContent {
            val vm: AudioEditorViewModel = viewModel()
            MnMp3EditTheme {
                MnMp3EditApp(vm)
            }
        }
    }
}

@Composable
fun MnMp3EditApp(viewModel: AudioEditorViewModel = viewModel()) {
    val state by viewModel.state.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    var snackbarIsError by remember { mutableStateOf(false) }
    var showThemePicker by remember { mutableStateOf(false) }
    val context = LocalContext.current

    LaunchedEffect(state.message) {
        state.message?.let { msg ->
            snackbarIsError = state.messageIsError
            snackbarHostState.showSnackbar(msg)
            viewModel.setMessage(null)
        }
    }

    val openAudioLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        uris.forEach { uri ->
            try {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                )
            } catch (_: Exception) {
            }
            viewModel.addFile(
                AudioFile(
                    id = UUID.randomUUID().toString(),
                    name = getFileName(context, uri),
                    uri = uri,
                    duration = AudioFileUtils.getAudioDuration(context, uri),
                    size = 0
                )
            )
        }
    }

    val openCoverLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri -> uri?.let { viewModel.setMetadataCover(it) } }

    val srcExt = state.selectedFiles.firstOrNull()?.name?.substringAfterLast('.', "mp3")?.lowercase() ?: "mp3"
    val srcMime = when (srcExt) {
        "m4a", "aac" -> "audio/mp4"
        "ogg", "oga" -> "audio/ogg"
        "flac" -> "audio/flac"
        "wav" -> "audio/wav"
        else -> "audio/mpeg"
    }

    val saveTrimLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("*/*")
    ) { uri ->
        uri?.let { out ->
            state.selectedFiles.firstOrNull()?.let { f ->
                viewModel.trimAudio(f.uri, state.trimStart, state.trimEnd, out)
            }
        }
    }

    val saveTrimLosslessLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("*/*")
    ) { uri ->
        uri?.let { out ->
            state.selectedFiles.firstOrNull()?.let { f ->
                viewModel.trimAudioLossless(f.uri, state.trimStart, state.trimEnd, out)
            }
        }
    }

    val saveMergeLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument(srcMime)
    ) { uri ->
        uri?.let { out ->
            val uris = state.selectedFiles.map { it.uri }
            val vols = List(state.selectedFiles.size) { 1.0f }
            if (state.crossfadeEnabled) {
                viewModel.mergeAudiosWithCrossfade(uris, vols, state.crossfadeDuration, out)
            } else {
                viewModel.mergeAudios(uris, vols, out)
            }
        }
    }

    val saveConvLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("*/*")
    ) { uri ->
        uri?.let { out ->
            state.selectedFiles.firstOrNull()?.let { f -> viewModel.convertAudio(f.uri, out) }
        }
    }

    var pendingSplitFirst by remember { mutableStateOf<Uri?>(null) }
    var pendingSplitMs by remember { mutableLongStateOf(0L) }
    val splitExt = state.selectedFiles.firstOrNull()?.name?.substringAfterLast('.', "mp3") ?: "mp3"
    val splitMime = when (splitExt.lowercase()) {
        "m4a", "aac" -> "audio/mp4"
        "ogg", "oga" -> "audio/ogg"
        "flac" -> "audio/flac"
        "wav" -> "audio/wav"
        else -> "audio/mpeg"
    }

    val saveSplit2Launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument(splitMime)
    ) { uri2 ->
        val uri1 = pendingSplitFirst
        if (uri1 != null && uri2 != null) {
            state.selectedFiles.firstOrNull()?.let { f ->
                viewModel.splitAudio(f.uri, pendingSplitMs, uri1, uri2)
            }
        }
        pendingSplitFirst = null
    }

    val saveSplit1Launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument(splitMime)
    ) { uri1 ->
        if (uri1 != null) {
            pendingSplitFirst = uri1
            saveSplit2Launcher.launch("part2.$splitExt")
        }
    }

    val saveReverseLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument(splitMime)
    ) { uri ->
        uri?.let { out ->
            state.selectedFiles.firstOrNull()?.let { f -> viewModel.reverseAudio(f.uri, out) }
        }
    }

    var pendingLoopCount by remember { mutableIntStateOf(2) }
    val saveLoopLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument(srcMime)
    ) { uri ->
        uri?.let { out ->
            state.selectedFiles.firstOrNull()?.let { f -> viewModel.loopAudio(f.uri, pendingLoopCount, out) }
        }
    }

    val saveDenoiseLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument(splitMime)
    ) { uri ->
        uri?.let { out ->
            state.selectedFiles.firstOrNull()?.let { f -> viewModel.denoiseAudio(f.uri, out) }
        }
    }

    val saveNormalizeLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument(splitMime)
    ) { uri ->
        uri?.let { out ->
            state.selectedFiles.firstOrNull()?.let { f -> viewModel.normalizeAudio(f.uri, out) }
        }
    }

    val saveBatchConvertLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        uri?.let { out -> viewModel.batchConvertAudio(out) }
    }

    val screenTitle = stringResource(
        when (state.currentScreen) {
            EditorScreen.Home -> R.string.app_name
            EditorScreen.Trim -> R.string.screen_trim
            EditorScreen.TrimLossless -> R.string.screen_trim_lossless
            EditorScreen.Merge -> R.string.screen_merge
            EditorScreen.Converter -> R.string.screen_converter
            EditorScreen.Split -> R.string.screen_split
            EditorScreen.Effects -> R.string.screen_effects
            EditorScreen.Metadata -> R.string.screen_metadata
            EditorScreen.History -> R.string.screen_history
            EditorScreen.Settings -> R.string.screen_settings
        }
    )

    Box(Modifier.fillMaxSize().background(MnBg)) {
        Scaffold(
            containerColor = MnBg,
            snackbarHost = {
                SnackbarHost(
                    hostState = snackbarHostState,
                    modifier = Modifier.padding(bottom = 72.dp)
                ) { data ->
                    Snackbar(
                        containerColor = if (snackbarIsError) MaterialTheme.colorScheme.errorContainer else MnSurfaceAlt,
                        contentColor = if (snackbarIsError) MaterialTheme.colorScheme.onErrorContainer else Color.White,
                        shape = MaterialTheme.shapes.extraLarge
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = if (snackbarIsError) Icons.Rounded.Error else Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = if (snackbarIsError) MaterialTheme.colorScheme.onErrorContainer
                                else MaterialTheme.colorScheme.primary
                            )
                            Spacer(Modifier.width(12.dp))
                            Text(data.visuals.message)
                        }
                    }
                }
            },
            topBar = {
                MnTopBar(
                    title = screenTitle,
                    canNavigateBack = state.currentScreen != EditorScreen.Home,
                    onBack = { viewModel.navigate(EditorScreen.Home) },
                    onOpenThemes = { showThemePicker = true },
                    onOpenSettings = { viewModel.navigate(EditorScreen.Settings) }
                )
            },
            contentWindowInsets = WindowInsets(0, 0, 0, 0)
        ) { innerPadding ->
            Box(
                Modifier
                    .padding(innerPadding)
                    .padding(WindowInsets.navigationBars.asPaddingValues())
            ) {
                AnimatedContent(
                    targetState = state.currentScreen,
                    transitionSpec = {
                        val forward = targetState != EditorScreen.Home
                        (fadeIn(tween(240)) + slideInHorizontally(tween(240)) { if (forward) it / 5 else -it / 5 })
                            .togetherWith(
                                fadeOut(tween(240)) + slideOutHorizontally(tween(240)) { if (forward) -it / 5 else it / 5 }
                            )
                    },
                    label = "screenTransition"
                ) { screen ->
                    when (screen) {
                        EditorScreen.Home -> HomeScreen(
                            state = state,
                            onTrimClick = { viewModel.navigate(EditorScreen.Trim) },
                            onTrimLosslessClick = { viewModel.navigate(EditorScreen.TrimLossless) },
                            onMergeClick = { viewModel.navigate(EditorScreen.Merge) },
                            onConvertClick = { viewModel.navigate(EditorScreen.Converter) },
                            onSplitClick = { viewModel.navigate(EditorScreen.Split) },
                            onEffectsClick = { viewModel.navigate(EditorScreen.Effects) },
                            onMetadataClick = { viewModel.navigate(EditorScreen.Metadata) },
                            onHistoryClick = { viewModel.navigate(EditorScreen.History) },
                            onAddClick = { openAudioLauncher.launch(arrayOf("audio/*")) },
                            onRemoveFile = { viewModel.removeFile(it) }
                        )
                        EditorScreen.Trim -> TrimScreen(
                            state = state,
                            onUpdateTrim = viewModel::updateTrim,
                            onUndo = viewModel::undo,
                            onRedo = viewModel::redo,
                            onSaveSnapshot = viewModel::saveSnapshot,
                            onSetFadeIn = viewModel::setFadeIn,
                            onSetFadeOut = viewModel::setFadeOut,
                            onSetFadeInEnabled = viewModel::setFadeInEnabled,
                            onSetFadeOutEnabled = viewModel::setFadeOutEnabled,
                            onSetVolume = viewModel::setVolume,
                            onSetSpeed = viewModel::setSpeed,
                            onSetEqGain = viewModel::setEqGain,
                            onSetSaveName = viewModel::setSaveFileName,
                            onSetTrimFormat = viewModel::setTrimOutputFormat,
                            onSetTitle = viewModel::setMetadataTitle,
                            onSetArtist = viewModel::setMetadataArtist,
                            onSetAlbum = viewModel::setMetadataAlbum,
                            onSetYear = viewModel::setMetadataYear,
                            onPrefill = viewModel::prefillMetadata,
                            onSave = { saveTrimLauncher.launch("${state.saveFileName.ifBlank { "trimmed" }}.${state.trimOutputFormat}") },
                            onBackClick = { viewModel.navigate(EditorScreen.Home) }
                        )
                        EditorScreen.TrimLossless -> TrimLosslessScreen(
                            state = state,
                            onUpdateTrim = viewModel::updateTrim,
                            onSetSaveName = viewModel::setSaveFileName,
                            onSave = {
                                val ext = state.selectedFiles.firstOrNull()?.name?.substringAfterLast('.', "mp3") ?: "mp3"
                                saveTrimLosslessLauncher.launch("${state.saveFileName.ifBlank { "trimmed" }}.$ext")
                            },
                            onBackClick = { viewModel.navigate(EditorScreen.Home) }
                        )
                        EditorScreen.Merge -> MergeScreen(
                            state = state,
                            onSetCrossfadeEnabled = viewModel::setCrossfadeEnabled,
                            onSetCrossfadeDuration = viewModel::setCrossfadeDuration,
                            onMove = viewModel::reorderFiles,
                            onAddMore = { openAudioLauncher.launch(arrayOf("audio/*")) },
                            onSave = { saveMergeLauncher.launch("merged.$srcExt") },
                            onBackClick = { viewModel.navigate(EditorScreen.Home) }
                        )
                        EditorScreen.Converter -> ConverterScreen(
                            state = state,
                            onSetFormat = viewModel::setFormat,
                            onSetBitrate = viewModel::setBitrate,
                            onSave = { saveConvLauncher.launch("converted.${state.selectedFormat}") },
                            onBatchConvert = { saveBatchConvertLauncher.launch(null) },
                            onBackClick = { viewModel.navigate(EditorScreen.Home) }
                        )
                        EditorScreen.Split -> SplitScreen(
                            state = state,
                            onSave = { at ->
                                pendingSplitMs = at
                                saveSplit1Launcher.launch("part1.$splitExt")
                            },
                            onBackClick = { viewModel.navigate(EditorScreen.Home) }
                        )
                        EditorScreen.Effects -> EffectsScreen(
                            state = state,
                            onReverse = { saveReverseLauncher.launch("reversed.$splitExt") },
                            onLoop = { count ->
                                pendingLoopCount = count
                                saveLoopLauncher.launch("looped_x$count.$splitExt")
                            },
                            onDenoise = { saveDenoiseLauncher.launch("denoised.$splitExt") },
                            onNormalize = { saveNormalizeLauncher.launch("normalized.$splitExt") },
                            onBackClick = { viewModel.navigate(EditorScreen.Home) }
                        )
                        EditorScreen.Metadata -> MetadataScreen(
                            state = state,
                            onPrefill = viewModel::prefillMetadata,
                            onSetTitle = viewModel::setMetadataTitle,
                            onSetArtist = viewModel::setMetadataArtist,
                            onSetAlbum = viewModel::setMetadataAlbum,
                            onSetYear = viewModel::setMetadataYear,
                            onPickCover = { openCoverLauncher.launch(arrayOf("image/*")) },
                            onRemoveCover = { viewModel.removeMetadataCover() },
                            onApply = { viewModel.applyMetadataBatch(state.metadataCoverUri) },
                            onBackClick = { viewModel.navigate(EditorScreen.Home) }
                        )
                        EditorScreen.History -> HistoryScreen(
                            state = state,
                            onClear = { viewModel.clearHistory() },
                            onBackClick = { viewModel.navigate(EditorScreen.Home) }
                        )
                        EditorScreen.Settings -> SettingsScreen(
                            onOpenThemes = { showThemePicker = true },
                            onBackClick = { viewModel.navigate(EditorScreen.Home) }
                        )
                    }
                }
                OperationOverlay(
                    viewModel = viewModel,
                    isLoading = state.isLoading,
                    modifier = Modifier.align(Alignment.BottomCenter)
                )
            }
        }

        if (showThemePicker) {
            ThemePickerDialog(onDismiss = { showThemePicker = false })
        }
    }
}

fun getFileName(context: Context, uri: Uri): String =
    try { DocumentFile.fromSingleUri(context, uri)?.name ?: "Unknown.mp3" } catch (_: Exception) { "Unknown.mp3" }

@Composable
private fun OperationOverlay(
    viewModel: AudioEditorViewModel,
    isLoading: Boolean,
    modifier: Modifier = Modifier
) {
    if (!isLoading) return
    val statsTime by viewModel.stats.collectAsState()
    Card(
        modifier = modifier.padding(16.dp),
        colors = CardDefaults.cardColors(containerColor = MnSurfaceAlt)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                Text(
                    "${stringResource(R.string.op_processed)} ${formatTimeMs(statsTime)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White
                )
            }
            Spacer(Modifier.width(12.dp))
            TextButton(onClick = { viewModel.cancelOperation() }) {
                Text(stringResource(R.string.op_cancel))
            }
        }
    }
}
