package com.example.ui.media

import androidx.activity.compose.BackHandler
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Forward10
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Replay10
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import androidx.tv.material3.Border
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.Icon
import androidx.tv.material3.IconButton
import androidx.tv.material3.IconButtonDefaults
import androidx.tv.material3.Text
import com.example.data.model.VideoFeedItem
import com.example.ui.theme.CrispWhite
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.MutedSlate
import com.example.ui.theme.TheaterSurfaceElevated
import com.example.ui.theme.TheaterSurfaceGlass
import com.example.ui.theme.TheaterVoid
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

@OptIn(UnstableApi::class, ExperimentalTvMaterial3Api::class)
@Composable
fun ExoPlayerTheaterScreen(
    video: VideoFeedItem,
    isInPictureInPictureMode: Boolean = false,
    pipPlayPauseSignal: Int = 0,
    onClose: () -> Unit
) {
    BackHandler(enabled = !isInPictureInPictureMode) { onClose() }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val exoPlayer = remember(context) { ExoPlayer.Builder(context).build() }

    var isPlaying by remember { mutableStateOf(true) }
    var showControls by remember { mutableStateOf(true) }
    var positionMs by remember { mutableLongStateOf(0L) }
    var durationMs by remember { mutableLongStateOf(0L) }
    var autoHideJob by remember { mutableStateOf<Job?>(null) }

    val playerFocus = remember { FocusRequester() }

    fun resetAutoHide() {
        autoHideJob?.cancel()
        showControls = true
        autoHideJob = scope.launch {
            delay(4500)
            showControls = false
        }
    }

    LaunchedEffect(pipPlayPauseSignal) {
        if (pipPlayPauseSignal > 0) {
            if (exoPlayer.isPlaying) exoPlayer.pause() else exoPlayer.play()
        }
    }

    DisposableEffect(exoPlayer) {
        val listener = object : Player.Listener {
            override fun onIsPlayingChanged(playing: Boolean) {
                isPlaying = playing
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_ENDED) {
                    showControls = true
                }
            }
        }
        exoPlayer.addListener(listener)
        onDispose {
            autoHideJob?.cancel()
            exoPlayer.removeListener(listener)
            exoPlayer.release()
        }
    }

    LaunchedEffect(video.streamUrl) {
        exoPlayer.setMediaItem(MediaItem.fromUri(video.streamUrl))
        exoPlayer.prepare()
        exoPlayer.playWhenReady = true
        resetAutoHide()
        runCatching { playerFocus.requestFocus() }
        while (isActive) {
            positionMs = exoPlayer.currentPosition.coerceAtLeast(0L)
            durationMs = exoPlayer.duration.coerceAtLeast(0L)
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
                            if (exoPlayer.isPlaying) exoPlayer.pause() else exoPlayer.play()
                            resetAutoHide()
                            true
                        }
                        Key.DirectionLeft, Key.MediaRewind -> {
                            exoPlayer.seekTo((exoPlayer.currentPosition - 10_000L).coerceAtLeast(0L))
                            resetAutoHide()
                            true
                        }
                        Key.DirectionRight, Key.MediaFastForward -> {
                            val dur = exoPlayer.duration.coerceAtLeast(0L)
                            exoPlayer.seekTo((exoPlayer.currentPosition + 10_000L).coerceAtMost(dur))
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
        AndroidView(
            factory = { ctx ->
                PlayerView(ctx).apply {
                    player = exoPlayer
                    useController = false
                }
            },
            modifier = Modifier.fillMaxSize()
        )

        AnimatedVisibility(
            visible = showControls && !isInPictureInPictureMode,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.fillMaxSize()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.48f))
                    .padding(36.dp)
            ) {
                Row(
                    modifier = Modifier.align(Alignment.TopStart),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    IconButton(
                        onClick = onClose,
                        colors = IconButtonDefaults.colors(
                            containerColor = TheaterSurfaceElevated,
                            contentColor = CrispWhite,
                            focusedContainerColor = ElectricCyan,
                            focusedContentColor = TheaterVoid
                        ),
                        border = IconButtonDefaults.border(
                            focusedBorder = Border(BorderStroke(2.5.dp, CrispWhite))
                        ),
                        modifier = Modifier
                            .size(52.dp)
                            .testTag("exoplayer_back_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Exit video")
                    }
                    Column {
                        Text(
                            text = video.title,
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Bold,
                            color = CrispWhite
                        )
                        Text(
                            text = "${video.channel} • ${video.category.label}",
                            fontSize = 15.sp,
                            color = MutedSlate
                        )
                    }
                }

                Column(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .background(TheaterSurfaceGlass, RoundedCornerShape(18.dp))
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = formatDuration(positionMs),
                            color = ElectricCyan,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "D-Pad Left/Right: Seek 10s • OK: Play/Pause • Back: Exit",
                            color = MutedSlate,
                            fontSize = 14.sp
                        )
                        Text(
                            text = formatDuration(durationMs),
                            color = CrispWhite,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = {
                                exoPlayer.seekTo((exoPlayer.currentPosition - 10_000L).coerceAtLeast(0L))
                                resetAutoHide()
                            },
                            colors = IconButtonDefaults.colors(
                                containerColor = TheaterSurfaceElevated,
                                contentColor = CrispWhite,
                                focusedContainerColor = ElectricCyan,
                                focusedContentColor = TheaterVoid
                            ),
                            modifier = Modifier.size(52.dp)
                        ) {
                            Icon(Icons.Default.Replay10, contentDescription = "Rewind 10s")
                        }

                        IconButton(
                            onClick = {
                                if (exoPlayer.isPlaying) exoPlayer.pause() else exoPlayer.play()
                                resetAutoHide()
                            },
                            colors = IconButtonDefaults.colors(
                                containerColor = ElectricCyan,
                                contentColor = TheaterVoid,
                                focusedContainerColor = CrispWhite,
                                focusedContentColor = TheaterVoid
                            ),
                            modifier = Modifier
                                .padding(horizontal = 24.dp)
                                .size(60.dp)
                        ) {
                            Icon(
                                imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                contentDescription = if (isPlaying) "Pause" else "Play",
                                modifier = Modifier.size(30.dp)
                            )
                        }

                        IconButton(
                            onClick = {
                                val dur = exoPlayer.duration.coerceAtLeast(0L)
                                exoPlayer.seekTo((exoPlayer.currentPosition + 10_000L).coerceAtMost(dur))
                                resetAutoHide()
                            },
                            colors = IconButtonDefaults.colors(
                                containerColor = TheaterSurfaceElevated,
                                contentColor = CrispWhite,
                                focusedContainerColor = ElectricCyan,
                                focusedContentColor = TheaterVoid
                            ),
                            modifier = Modifier.size(52.dp)
                        ) {
                            Icon(Icons.Default.Forward10, contentDescription = "Forward 10s")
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
