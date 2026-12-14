package io.github.aedev.flow.ui.tv.screens

import com.google.common.truth.Truth.assertThat
import io.github.aedev.flow.data.music.model.MusicPlaylist
import io.github.aedev.flow.data.music.model.MusicTrack
import io.github.aedev.flow.data.recommendation.MusicSection
import io.github.aedev.flow.ui.screens.music.MusicUiState
import org.junit.Test

/**
 * The TV music home reads the state the music page already loads. Every shelf is one kind of card,
 * empty shelves are dropped rather than drawn blank, and a shelf the server titled keeps its name.
 */
class TvMusicShelvesTest {
    private fun track(id: String) =
        MusicTrack(
            videoId = id,
            title = "track $id",
            artist = "artist",
            thumbnailUrl = "",
            duration = 200,
        )

    private fun album(id: String) =
        MusicPlaylist(
            id = id,
            title = "album $id",
            thumbnailUrl = "",
            trackCount = 10,
            author = "artist",
        )

    @Test
    fun `empty state makes no shelves`() {
        assertThat(musicShelves(MusicUiState())).isEmpty()
    }

    @Test
    fun `shelves keep the order a viewer reads them`() {
        val state =
            MusicUiState(
                forYouTracks = listOf(track("a")),
                topAlbums = listOf(album("x")),
                trendingSongs = listOf(track("b")),
            )
        assertThat(musicShelves(state).map { it.kind })
            .containsExactly(TvMusicShelfKind.FOR_YOU, TvMusicShelfKind.ALBUMS, TvMusicShelfKind.TRENDING)
            .inOrder()
    }

    @Test
    fun `a shelf carries one kind of card`() {
        val state = MusicUiState(forYouTracks = listOf(track("a")), topAlbums = listOf(album("x")))
        val shelves = musicShelves(state)
        val forYou = shelves.first { it.kind == TvMusicShelfKind.FOR_YOU }
        val albums = shelves.first { it.kind == TvMusicShelfKind.ALBUMS }
        assertThat(forYou.tracks).hasSize(1)
        assertThat(forYou.albums).isEmpty()
        assertThat(albums.albums).hasSize(1)
        assertThat(albums.tracks).isEmpty()
    }

    @Test
    fun `quick picks fall back to the speed dial pool when the mix is empty`() {
        val state = MusicUiState(speedDialTracks = listOf(track("a"), track("b")))
        val forYou = musicShelves(state).first()
        assertThat(forYou.kind).isEqualTo(TvMusicShelfKind.FOR_YOU)
        assertThat(forYou.tracks.map { it.videoId }).containsExactly("a", "b").inOrder()
    }

    @Test
    fun `a server-titled section keeps its own title`() {
        val state =
            MusicUiState(
                dailyMixSections = listOf(MusicSection(title = "Daily Mix 1", tracks = listOf(track("a")))),
            )
        val shelf = musicShelves(state).single()
        assertThat(shelf.title).isEqualTo("Daily Mix 1")
        assertThat(shelf.kind).isNull()
    }

    @Test
    fun `a shelf is capped so one row cannot grow without bound`() {
        val state = MusicUiState(forYouTracks = (1..40).map { track("t$it") })
        assertThat(musicShelves(state, maxPerShelf = 24).single().tracks).hasSize(24)
    }

    @Test
    fun `every shelf has a unique key`() {
        val state =
            MusicUiState(
                forYouTracks = listOf(track("a")),
                dailyMixSections =
                    listOf(
                        MusicSection(title = "Mix", tracks = listOf(track("b"))),
                        MusicSection(title = "Mix", tracks = listOf(track("c"))),
                    ),
            )
        val keys = musicShelves(state).map { it.key }
        assertThat(keys).containsNoDuplicates()
    }
}
