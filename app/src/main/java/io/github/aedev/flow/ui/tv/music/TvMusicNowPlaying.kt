package io.github.aedev.flow.ui.tv.music

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.nativeKeyEvent
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.aedev.flow.R
import io.github.aedev.flow.data.music.model.MusicTrack
import io.github.aedev.flow.player.EnhancedMusicPlayerManager
import io.github.aedev.flow.ui.components.music.common.MusicThumbnail
import io.github.aedev.flow.ui.components.shared.MediaButton
import io.github.aedev.flow.ui.tv.theme.LocalTvDimens
import io.github.aedev.flow.utils.formatDurationMillis

/** How far one press of left or right moves a song, the step the remote's seek keys use too. */
private const val SEEK_STEP_MS = 10_000L

private val RingWidth = 2.dp
private val ArtShape = RoundedCornerShape(16.dp)

/**
 * TV's now-playing screen, built for a remote rather than ported from the phone: the cover, the song,
 * a seek bar that answers left and right, and three large transport buttons, all inside the overscan
 * safe area. OK on a button presses it, left and right on the seek bar move the song, and the remote's
 * own play, pause and skip keys work from anywhere on the screen. Back closes it and leaves the music
 * playing under the browse pages.
 */
@Composable
fun TvMusicNowPlaying(
    track: MusicTrack,
    onCollapse: () -> Unit,
) {
    val manager = EnhancedMusicPlayerManager
    val current by manager.currentTrack.collectAsStateWithLifecycle()
    val playerState by manager.playerState.collectAsStateWithLifecycle()
    val position by manager.currentPosition.collectAsStateWithLifecycle()
    val queue by manager.queue.collectAsStateWithLifecycle()
    val queueIndex by manager.currentQueueIndex.collectAsStateWithLifecycle()
    val shown = current ?: track
    val dimens = LocalTvDimens.current
    val artSize = dimens.shelfCardWidth * 2
    val durationMs = playerState.duration
    val positionMs = if (position > 0) position else playerState.position
    val upNext = queue.getOrNull(queueIndex + 1)

    // The bar follows the song at a quarter-second while this screen is open, and drops back to the
    // coarse position the rest of the app uses once it closes.
    DisposableEffect(Unit) {
        manager.acquirePreciseProgress()
        onDispose { manager.releasePreciseProgress() }
    }

    BackHandler(onBack = onCollapse)

    Box(
        modifier =
            Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(horizontal = dimens.overscanHorizontal, vertical = dimens.overscanVertical)
                .onPreviewKeyEvent { event ->
                    if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                    when (MediaButton.forKeyCode(event.nativeKeyEvent.keyCode)) {
                        MediaButton.TOGGLE -> {
                            manager.togglePlayPause()
                            true
                        }

                        MediaButton.PLAY -> {
                            manager.play()
                            true
                        }

                        MediaButton.PAUSE -> {
                            manager.pause()
                            true
                        }

                        MediaButton.NEXT -> {
                            manager.playNext()
                            true
                        }

                        MediaButton.PREVIOUS -> {
                            manager.playPreviousTrack()
                            true
                        }

                        MediaButton.SEEK_BACK -> {
                            manager.seekTo((positionMs - SEEK_STEP_MS).coerceAtLeast(0L))
                            true
                        }

                        MediaButton.SEEK_FORWARD -> {
                            manager.seekTo((positionMs + SEEK_STEP_MS).coerceAtMost(durationMs.coerceAtLeast(0L)))
                            true
                        }

                        null -> {
                            false
                        }
                    }
                },
    ) {
        Row(
            modifier = Modifier.fillMaxSize(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(48.dp),
        ) {
            MusicThumbnail(
                thumbnailUrl = shown.highResThumbnailUrl,
                size = artSize,
                shape = ArtShape,
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = shown.title,
                    fontSize = 34.sp,
                    lineHeight = 40.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = shown.artist,
                    fontSize = 19.sp,
                    lineHeight = 24.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 10.dp),
                )
                Spacer(modifier = Modifier.height(36.dp))
                TvSeekBar(
                    positionMs = positionMs,
                    durationMs = durationMs,
                    onSeek = manager::seekTo,
                )
                Spacer(modifier = Modifier.height(28.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(20.dp),
                ) {
                    TvTransportButton(
                        icon = Icons.Rounded.SkipPrevious,
                        description = stringResource(R.string.previous),
                        onClick = { manager.playPreviousTrack() },
                    )
                    TvTransportButton(
                        icon = if (playerState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        description = stringResource(if (playerState.isPlaying) R.string.pause else R.string.play),
                        onClick = { manager.togglePlayPause() },
                        primary = true,
                        size = 76.dp,
                    )
                    TvTransportButton(
                        icon = Icons.Rounded.SkipNext,
                        description = stringResource(R.string.next),
                        onClick = { manager.playNext() },
                    )
                    if (playerState.isBuffering) {
                        CircularProgressIndicator(
                            modifier =
                                Modifier
                                    .padding(start = 8.dp)
                                    .size(22.dp),
                            strokeWidth = 2.dp,
                        )
                    }
                }
                if (upNext != null) {
                    Text(
                        text = upNext.title,
                        fontSize = 15.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = 26.dp),
                    )
                }
            }
        }
    }
}

/**
 * The song's position, drawn as a bar rather than a slider so one press of left or right is a fixed
 * ten seconds instead of a share of the song. Focus draws the same ring the cards use.
 */
@Composable
private fun TvSeekBar(
    positionMs: Long,
    durationMs: Long,
    onSeek: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    var focused by remember { mutableStateOf(false) }
    val fraction = if (durationMs > 0L) (positionMs.toFloat() / durationMs).coerceIn(0f, 1f) else 0f
    Column(
        modifier =
            modifier
                .fillMaxWidth()
                .onFocusChanged { focused = it.isFocused }
                .focusable()
                .onPreviewKeyEvent { event ->
                    if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                    when (event.key) {
                        Key.DirectionLeft -> {
                            onSeek((positionMs - SEEK_STEP_MS).coerceAtLeast(0L))
                            true
                        }

                        Key.DirectionRight -> {
                            onSeek((positionMs + SEEK_STEP_MS).coerceAtMost(durationMs.coerceAtLeast(0L)))
                            true
                        }

                        else -> {
                            false
                        }
                    }
                }.padding(vertical = 8.dp)
                .then(if (focused) Modifier.border(RingWidth, Color.White, RoundedCornerShape(12.dp)) else Modifier)
                .padding(6.dp),
    ) {
        Box(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(Color.White.copy(alpha = 0.24f)),
        ) {
            Box(
                modifier =
                    Modifier
                        .fillMaxWidth(fraction)
                        .fillMaxHeight()
                        .background(MaterialTheme.colorScheme.primary),
            )
        }
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(top = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = formatDurationMillis(positionMs),
                fontSize = 13.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = formatDurationMillis(durationMs),
                fontSize = 13.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** One transport button: a round target that takes focus and draws the white ring when it has it. */
@Composable
private fun TvTransportButton(
    icon: ImageVector,
    description: String,
    onClick: () -> Unit,
    primary: Boolean = false,
    size: Dp = 64.dp,
) {
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    Surface(
        onClick = onClick,
        interactionSource = interaction,
        shape = CircleShape,
        color = if (primary) Color.White else Color.White.copy(alpha = 0.12f),
        contentColor = if (primary) Color(0xFF101216) else Color.White,
        modifier = Modifier.then(if (focused) Modifier.border(RingWidth, Color.White, CircleShape) else Modifier),
    ) {
        Box(modifier = Modifier.size(size), contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = description,
                modifier = Modifier.size(size / 2),
            )
        }
    }
}
