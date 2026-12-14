package io.github.aedev.flow.ui.tv.screens

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.aedev.flow.R
import io.github.aedev.flow.data.music.model.ArtistDetails
import io.github.aedev.flow.data.music.model.MusicPlaylist
import io.github.aedev.flow.data.music.model.MusicTrack
import io.github.aedev.flow.data.recommendation.MusicSection
import io.github.aedev.flow.ui.screens.music.MusicUiState
import io.github.aedev.flow.ui.screens.music.MusicViewModel
import io.github.aedev.flow.ui.screens.music.sharedMusicViewModel
import io.github.aedev.flow.ui.tv.components.TvArtistCard
import io.github.aedev.flow.ui.tv.components.TvMusicCard
import io.github.aedev.flow.ui.tv.components.TvShelf
import io.github.aedev.flow.ui.tv.theme.LocalTvDimens

/** The shelves a TV music home can show, in the order a viewer reads them. */
internal enum class TvMusicShelfKind {
    FOR_YOU,
    LISTEN_AGAIN,
    ON_REPEAT,
    ROTATION,
    MIXES,
    ALBUMS,
    PLAYLISTS,
    ARTISTS,
    NEW_RELEASES,
    TRENDING,
    SECTIONS,
    VIDEOS,
}

/**
 * One shelf of the TV music home. A shelf carries exactly one kind of card - tracks, albums or
 * artists - and [title] is set only for the shelves the server names itself.
 */
internal data class TvMusicShelf(
    val key: String,
    val kind: TvMusicShelfKind?,
    val title: String?,
    val tracks: List<MusicTrack> = emptyList(),
    val albums: List<MusicPlaylist> = emptyList(),
    val artists: List<ArtistDetails> = emptyList(),
)

/**
 * The music home's shelves out of the state the phone music page already loads, so a TV costs no
 * request the phone does not make. Empty shelves are dropped rather than drawn as blank rows, and a
 * shelf the server titled keeps its own name.
 */
internal fun musicShelves(
    uiState: MusicUiState,
    maxPerShelf: Int = 24,
): List<TvMusicShelf> {
    val shelves = mutableListOf<TvMusicShelf>()

    fun tracks(
        kind: TvMusicShelfKind,
        list: List<MusicTrack>,
    ) {
        val capped = list.take(maxPerShelf)
        if (capped.isNotEmpty()) shelves += TvMusicShelf(key = kind.name, kind = kind, title = null, tracks = capped)
    }

    fun albums(
        kind: TvMusicShelfKind,
        list: List<MusicPlaylist>,
    ) {
        val capped = list.take(maxPerShelf)
        if (capped.isNotEmpty()) shelves += TvMusicShelf(key = kind.name, kind = kind, title = null, albums = capped)
    }

    fun artists(
        kind: TvMusicShelfKind,
        list: List<ArtistDetails>,
    ) {
        val capped = list.take(maxPerShelf)
        if (capped.isNotEmpty()) shelves += TvMusicShelf(key = kind.name, kind = kind, title = null, artists = capped)
    }

    fun sections(
        kind: TvMusicShelfKind,
        list: List<MusicSection>,
    ) {
        list.forEachIndexed { index, section ->
            val capped = section.tracks.take(maxPerShelf)
            if (capped.isNotEmpty()) {
                shelves += TvMusicShelf(key = "${kind.name}-$index", kind = null, title = section.title, tracks = capped)
            }
        }
    }

    tracks(TvMusicShelfKind.FOR_YOU, uiState.forYouTracks.ifEmpty { uiState.speedDialTracks })
    tracks(TvMusicShelfKind.LISTEN_AGAIN, uiState.listenAgain)
    tracks(TvMusicShelfKind.ON_REPEAT, uiState.onRepeatTracks)
    tracks(TvMusicShelfKind.ROTATION, uiState.rotationTracks)
    sections(TvMusicShelfKind.MIXES, uiState.dailyMixSections)
    albums(TvMusicShelfKind.ALBUMS, uiState.topAlbums)
    albums(TvMusicShelfKind.PLAYLISTS, uiState.featuredPlaylists.ifEmpty { uiState.chartPlaylists })
    artists(TvMusicShelfKind.ARTISTS, uiState.artistsForYou.ifEmpty { uiState.chartArtists })
    tracks(TvMusicShelfKind.NEW_RELEASES, uiState.newReleases)
    tracks(TvMusicShelfKind.TRENDING, uiState.trendingSongs)
    sections(TvMusicShelfKind.SECTIONS, uiState.dynamicSections)
    tracks(TvMusicShelfKind.VIDEOS, uiState.musicVideos)
    return shelves
}

@StringRes
private fun TvMusicShelfKind.titleRes(): Int =
    when (this) {
        TvMusicShelfKind.FOR_YOU -> R.string.tv_music_for_you
        TvMusicShelfKind.LISTEN_AGAIN -> R.string.tv_music_listen_again
        TvMusicShelfKind.ON_REPEAT -> R.string.tv_music_on_repeat
        TvMusicShelfKind.ROTATION -> R.string.tv_music_rotation
        TvMusicShelfKind.MIXES -> R.string.tv_music_mixes
        TvMusicShelfKind.ALBUMS -> R.string.tv_music_albums
        TvMusicShelfKind.PLAYLISTS -> R.string.tv_music_playlists
        TvMusicShelfKind.ARTISTS -> R.string.tv_music_artists
        TvMusicShelfKind.NEW_RELEASES -> R.string.tv_music_new_releases
        TvMusicShelfKind.TRENDING -> R.string.tv_music_trending
        TvMusicShelfKind.SECTIONS -> R.string.tv_music_more
        TvMusicShelfKind.VIDEOS -> R.string.tv_music_videos
    }

@Composable
private fun TvMusicShelf.title(): String = title ?: kind?.let { stringResource(it.titleRes()) }.orEmpty()

/**
 * The TV music home: the same shelves a viewer knows from the video side, over the tracks the music
 * page already ranks. Songs play on the TV music player, and an artist, album or playlist opens its
 * own page.
 */
@Composable
fun TvMusicHomeScreen(
    onSongClick: (MusicTrack, List<MusicTrack>, String?) -> Unit,
    onArtistClick: (String) -> Unit,
    onAlbumClick: (String) -> Unit,
    onPlaylistClick: (String) -> Unit,
    onSearchClick: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: MusicViewModel = sharedMusicViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val dimens = LocalTvDimens.current
    val shelves = remember(uiState) { musicShelves(uiState) }

    if (shelves.isEmpty()) {
        Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            when {
                uiState.isLoading -> {
                    CircularProgressIndicator()
                }

                uiState.error != null -> {
                    TvPageMessage(
                        text = uiState.error.orEmpty(),
                        action = stringResource(R.string.retry),
                        onAction = viewModel::refresh,
                    )
                }

                else -> {
                    TvPageMessage(
                        text = stringResource(R.string.tv_music_empty),
                        action = stringResource(R.string.tv_music_search),
                        onAction = onSearchClick,
                    )
                }
            }
        }
        return
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = dimens.overscanVertical + 32.dp),
        verticalArrangement = Arrangement.spacedBy(dimens.shelfRowGap),
    ) {
        shelves.forEach { shelf ->
            item(key = shelf.key) {
                TvShelf(title = shelf.title()) {
                    when {
                        shelf.artists.isNotEmpty() -> {
                            items(items = shelf.artists, key = { it.channelId }) { artist ->
                                TvArtistCard(
                                    name = artist.name,
                                    thumbnailUrl = artist.thumbnailUrl,
                                    onClick = { onArtistClick(artist.channelId) },
                                )
                            }
                        }

                        shelf.albums.isNotEmpty() -> {
                            items(items = shelf.albums, key = { it.id }) { album ->
                                TvMusicCard(
                                    title = album.title,
                                    subtitle = album.author,
                                    thumbnailUrl = album.thumbnailUrl,
                                    onClick = {
                                        if (shelf.kind == TvMusicShelfKind.PLAYLISTS) onPlaylistClick(album.id) else onAlbumClick(album.id)
                                    },
                                )
                            }
                        }

                        else -> {
                            items(items = shelf.tracks, key = { it.videoId }) { track ->
                                TvMusicCard(
                                    title = track.title,
                                    subtitle = track.artist,
                                    thumbnailUrl = track.thumbnailUrl,
                                    onClick = { onSongClick(track, shelf.tracks, null) },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
