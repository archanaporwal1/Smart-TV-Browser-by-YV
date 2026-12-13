package com.example.ui.media

import androidx.activity.compose.BackHandler
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Forward10
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Replay10
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import com.example.data.model.VideoFeedItem
import com.example.ui.components.TvClickButton
import com.example.ui.components.TvClickIconButton
import com.example.ui.theme.CoralDanger
import com.example.ui.theme.CrispWhite
import com.example.ui.theme.DarkBrowserPalette
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.LocalBrowserPalette
import com.example.ui.theme.MutedSlate
import com.example.ui.theme.TheaterSurface
import com.example.ui.theme.TheaterSurfaceElevated
import com.example.ui.theme.TheaterSurfaceGlass
import com.example.ui.theme.TheaterVoid
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

@OptIn(UnstableApi::class)
@Composable
fun ExoPlayerTheaterScreen(
    video: VideoFeedItem,
    isInPictureInPictureMode: Boolean = false,
    pipPlayPauseSignal: Int = 0,
    onClose: () -> Unit
) {
    CompositionLocalProvider(LocalBrowserPalette provides DarkBrowserPalette) {
    BackHandler(enabled = !isInPictureInPictureMode) { onClose() }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val exoPlayer = remember(context) {
        runCatching { ExoPlayer.Builder(context).build() }.getOrNull()
    }

    var isPlaying by remember { mutableStateOf(false) }
    var showControls by remember { mutableStateOf(true) }
    var playbackError by remember(exoPlayer) {
        mutableStateOf(if (exoPlayer == null) "Video player could not initialize on this device." else null)
    }
    var positionMs by remember { mutableLongStateOf(0L) }
    var durationMs by remember { mutableLongStateOf(0L) }
    var playbackSpeed by remember { mutableFloatStateOf(1.0f) }
    var autoHideJob by remember { mutableStateOf<Job?>(null) }

    val playerFocus = remember { FocusRequester() }
    val retryFocus = remember { FocusRequester() }

    LaunchedEffect(playbackError) {
        if (playbackError != null) {
            runCatching { retryFocus.requestFocus() }
        }
    }

    fun resetAutoHide() {
        autoHideJob?.cancel()
        showControls = true
        autoHideJob = scope.launch {
            delay(4500)
            showControls = false
        }
    }

    fun seekForwardTenSeconds() {
        val player = exoPlayer ?: return
        runCatching {
            val dur = player.duration
            val nextPos = player.currentPosition + 10_000L
            player.seekTo(if (dur > 0L) nextPos.coerceAtMost(dur) else nextPos)
        }
    }

    LaunchedEffect(pipPlayPauseSignal, exoPlayer) {
        val player = exoPlayer ?: return@LaunchedEffect
        if (pipPlayPauseSignal > 0) {
            runCatching {
                if (player.isPlaying) player.pause() else player.play()
            }
        }
    }

    DisposableEffect(exoPlayer) {
        val player = exoPlayer
        if (player == null) {
            onDispose { autoHideJob?.cancel() }
        } else {
            val listener = object : Player.Listener {
                override fun onIsPlayingChanged(playing: Boolean) {
                    isPlaying = playing
                    if (playing) playbackError = null
                }

                override fun onPlaybackStateChanged(playbackState: Int) {
                    if (playbackState == Player.STATE_ENDED) {
                        showControls = true
                    }
                }

                override fun onPlayerError(error: PlaybackException) {
                    playbackError = error.localizedMessage ?: "Unable to play stream"
                    showControls = true
                }
            }
            player.addListener(listener)
            onDispose {
                autoHideJob?.cancel()
                runCatching {
                    player.removeListener(listener)
                    player.release()
                }
            }
        }
    }

    LaunchedEffect(video.streamUrl, exoPlayer) {
        val player = exoPlayer ?: return@LaunchedEffect
        playbackError = null
        positionMs = 0L
        durationMs = 0L
        runCatching {
            player.setMediaItem(MediaItem.fromUri(video.streamUrl))
            player.setPlaybackSpeed(playbackSpeed)
            player.prepare()
            player.playWhenReady = true
        }.onFailure {
            playbackError = it.localizedMessage ?: "Unable to prepare video stream"
        }
        resetAutoHide()
        runCatching { playerFocus.requestFocus() }
        while (isActive) {
            runCatching {
                positionMs = player.currentPosition.coerceAtLeast(0L)
                durationMs = player.duration.coerceAtLeast(0L)
            }
            delay(500)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .focusRequester(playerFocus)
            .focusable()
            .testTag("exoplayer_theater_screen")
            .onPreviewKeyEvent { event ->
                if (event.type == KeyEventType.KeyDown) {
                    when (event.key) {
                        Key.DirectionCenter, Key.Enter, Key.NumPadEnter, Key.MediaPlayPause, Key.Spacebar -> {
                            exoPlayer?.let { p ->
                                runCatching { if (p.isPlaying) p.pause() else p.play() }
                            }
                            resetAutoHide()
                            true
                        }
                        Key.DirectionLeft, Key.MediaRewind -> {
                            exoPlayer?.let { p ->
                                runCatching { p.seekTo((p.currentPosition - 10_000L).coerceAtLeast(0L)) }
                            }
                            resetAutoHide()
                            true
                        }
                        Key.DirectionRight, Key.MediaFastForward -> {
                            seekForwardTenSeconds()
                            resetAutoHide()
                            true
                        }
                        Key.DirectionUp, Key.DirectionDown -> {
                            if (showControls) showControls = false else resetAutoHide()
                            true
                        }
                        else -> false
                    }
                } else {
                    false
                }
            }
    ) {
        if (exoPlayer != null) {
            AndroidView(
                factory = { ctx ->
                    PlayerView(ctx).apply {
                        player = exoPlayer
                        useController = false
                    }
                },
                modifier = Modifier.fillMaxSize()
            )
        }

        AnimatedVisibility(
            visible = showControls && playbackError == null && !isInPictureInPictureMode,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.fillMaxSize()
        ) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.48f))
                    .windowInsetsPadding(WindowInsets.safeDrawing)
            ) {
                val compactOverlay = maxWidth < 600.dp
                val pad = if (compactOverlay) 16.dp else 32.dp
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(pad)
                ) {
                    Row(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        TvClickIconButton(
                            onClick = onClose,
                            containerColor = TheaterSurfaceElevated,
                            contentColor = CrispWhite,
                            focusedContainerColor = ElectricCyan,
                            focusedContentColor = TheaterVoid,
                            borderColor = Color.Transparent,
                            focusedBorderColor = CrispWhite,
                            modifier = Modifier
                                .size(52.dp)
                                .testTag("exoplayer_back_button")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Exit video")
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = video.title,
                                fontSize = if (compactOverlay) 18.sp else 24.sp,
                                fontWeight = FontWeight.Bold,
                                color = CrispWhite,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${video.channel} • ${video.category.label}",
                                fontSize = if (compactOverlay) 13.sp else 15.sp,
                                color = MutedSlate,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        TvClickIconButton(
                            onClick = onClose,
                            containerColor = TheaterSurfaceElevated,
                            contentColor = CrispWhite,
                            focusedContainerColor = CoralDanger,
                            focusedContentColor = TheaterVoid,
                            borderColor = Color.Transparent,
                            focusedBorderColor = CrispWhite,
                            revealLabel = "Close Video",
                            modifier = Modifier
                                .size(52.dp)
                                .testTag("exoplayer_close_button")
                        ) {
                            Icon(Icons.Default.Close, contentDescription = "Close video player")
                        }
                    }

                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .background(TheaterSurfaceGlass, RoundedCornerShape(18.dp))
                            .padding(if (compactOverlay) 14.dp else 20.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = formatDuration(positionMs),
                                color = ElectricCyan,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            if (!compactOverlay) {
                                Text(
                                    text = "D-Pad Left/Right: Seek 10s • OK: Play/Pause • Back: Exit",
                                    color = MutedSlate,
                                    fontSize = 14.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Text(
                                text = formatDuration(durationMs),
                                color = CrispWhite,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }

                        val progressFraction = if (durationMs > 0L) {
                            (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
                        } else {
                            0f
                        }
                        LinearProgressIndicator(
                            progress = { progressFraction },
                            color = ElectricCyan,
                            trackColor = TheaterSurfaceElevated,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(4.dp)
                        )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TvClickIconButton(
                            onClick = {
                                exoPlayer?.let { p ->
                                    runCatching { p.seekTo((p.currentPosition - 10_000L).coerceAtLeast(0L)) }
                                }
                                resetAutoHide()
                            },
                            containerColor = TheaterSurfaceElevated,
                            contentColor = CrispWhite,
                            focusedContainerColor = ElectricCyan,
                            focusedContentColor = TheaterVoid,
                            modifier = Modifier.size(52.dp)
                        ) {
                            Icon(Icons.Default.Replay10, contentDescription = "Rewind 10s")
                        }

                        Spacer(modifier = Modifier.width(20.dp))

                        TvClickIconButton(
                            onClick = {
                                exoPlayer?.let { p ->
                                    runCatching { if (p.isPlaying) p.pause() else p.play() }
                                }
                                resetAutoHide()
                            },
                            containerColor = ElectricCyan,
                            contentColor = TheaterVoid,
                            focusedContainerColor = CrispWhite,
                            focusedContentColor = TheaterVoid,
                            modifier = Modifier.size(60.dp)
                        ) {
                            Icon(
                                imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                contentDescription = if (isPlaying) "Pause" else "Play",
                                modifier = Modifier.size(30.dp)
                            )
                        }

                        Spacer(modifier = Modifier.width(20.dp))

                        TvClickIconButton(
                            onClick = {
                                seekForwardTenSeconds()
                                resetAutoHide()
                            },
                            containerColor = TheaterSurfaceElevated,
                            contentColor = CrispWhite,
                            focusedContainerColor = ElectricCyan,
                            focusedContentColor = TheaterVoid,
                            modifier = Modifier.size(52.dp)
                        ) {
                            Icon(Icons.Default.Forward10, contentDescription = "Forward 10s")
                        }

                        Spacer(modifier = Modifier.width(20.dp))

                        TvClickButton(
                            onClick = {
                                val speeds = listOf(0.75f, 1.0f, 1.25f, 1.5f, 2.0f)
                                val nextIdx = (speeds.indexOfFirst { kotlin.math.abs(it - playbackSpeed) < 0.05f } + 1) % speeds.size
                                val nextSpeed = speeds[nextIdx]
                                playbackSpeed = nextSpeed
                                exoPlayer?.let { p -> runCatching { p.setPlaybackSpeed(nextSpeed) } }
                                resetAutoHide()
                            },
                            containerColor = TheaterSurfaceElevated,
                            contentColor = ElectricCyan,
                            focusedContainerColor = ElectricCyan,
                            focusedContentColor = TheaterVoid,
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("exoplayer_speed_button")
                        ) {
                            Icon(Icons.Default.Speed, contentDescription = "Playback speed", modifier = Modifier.size(18.dp))
                            Text(" ${playbackSpeed}x", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        }
                        }
                    }
                }
            }
        }

        playbackError?.let { err ->
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .widthIn(max = 480.dp)
                    .padding(20.dp)
                    .background(TheaterSurface, RoundedCornerShape(18.dp))
                    .border(1.5.dp, CoralDanger, RoundedCornerShape(18.dp))
                    .padding(20.dp)
                    .testTag("exoplayer_error_card")
            ) {
                TvClickIconButton(
                    onClick = onClose,
                    containerColor = TheaterSurfaceElevated,
                    contentColor = CrispWhite,
                    focusedContainerColor = CoralDanger,
                    focusedContentColor = TheaterVoid,
                    revealLabel = "Close",
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .size(48.dp)
                        .testTag("exoplayer_error_close_button")
                ) {
                    Icon(Icons.Default.Close, contentDescription = "Close Playback Error")
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(Icons.Default.Warning, contentDescription = null, tint = CoralDanger, modifier = Modifier.size(30.dp))
                    Text("Playback Error", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = CrispWhite)
                    Text(err, fontSize = 14.sp, color = MutedSlate)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (exoPlayer != null) {
                            TvClickButton(
                                onClick = {
                                    playbackError = null
                                    runCatching {
                                        exoPlayer.setPlaybackSpeed(playbackSpeed)
                                        exoPlayer.prepare()
                                        exoPlayer.playWhenReady = true
                                    }.onFailure {
                                        playbackError = it.localizedMessage ?: "Retry failed"
                                    }
                                    resetAutoHide()
                                },
                                containerColor = ElectricCyan,
                                contentColor = TheaterVoid,
                                focusedContainerColor = CrispWhite,
                                focusedContentColor = TheaterVoid,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .focusRequester(retryFocus)
                                    .testTag("exoplayer_retry_button")
                            ) {
                                Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                                Text(" Retry", fontWeight = FontWeight.Bold)
                            }
                        }
                        TvClickButton(
                            onClick = onClose,
                            containerColor = TheaterSurfaceElevated,
                            contentColor = CrispWhite,
                            focusedContainerColor = CoralDanger,
                            focusedContentColor = TheaterVoid,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                        ) {
                            Text("Close", fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }
    }
    }
}

private fun formatDuration(ms: Long): String {
    val totalSeconds = (ms / 1000L).coerceAtLeast(0L)
    val minutes = totalSeconds / 60L
    val seconds = totalSeconds % 60L
    return "%02d:%02d".format(minutes, seconds)
}
