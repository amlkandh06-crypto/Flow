package io.github.aedev.flow.ui.tv.screens

import com.google.common.truth.Truth.assertThat
import io.github.aedev.flow.data.model.Video
import io.github.aedev.flow.ui.screens.home.HomeCardOrigin
import org.junit.Test

/**
 * The TV home splits the feed's flat list into shelves by the reason each card is there. The order is
 * the order a viewer reads, and a card is never dropped or shown twice.
 */
class TvHomeShelvesTest {
    private fun video(id: String) =
        Video(
            id = id,
            title = "title $id",
            channelName = "channel",
            channelId = "channel-$id",
            thumbnailUrl = "",
            duration = 60,
            viewCount = 0L,
            uploadDate = "",
        )

    @Test
    fun `cards keep the order the shelves read in`() {
        val videos = listOf(video("a"), video("b"), video("c"), video("d"))
        val origins =
            mapOf(
                "a" to HomeCardOrigin.neighbour(null),
                "b" to HomeCardOrigin.subscription,
                "c" to HomeCardOrigin.related("seed"),
                "d" to HomeCardOrigin.channelMemory,
            )
        val shelves = homeShelves(videos, origins)
        assertThat(shelves.map { it.kind })
            .containsExactly(
                TvShelfKind.SUBSCRIPTIONS,
                TvShelfKind.RELATED,
                TvShelfKind.CHANNELS,
                TvShelfKind.NEIGHBOURS,
            ).inOrder()
    }

    @Test
    fun `every card lands on exactly one shelf`() {
        val videos = (1..30).map { video("v$it") }
        val origins =
            videos
                .filterIndexed { index, _ -> index % 3 == 0 }
                .associate { it.id to HomeCardOrigin.subscription }
        val shown = homeShelves(videos, origins).flatMap { it.videos }
        assertThat(shown.map { it.id }).containsExactlyElementsIn(videos.map { it.id })
        assertThat(shown.map { it.id }.toSet()).hasSize(videos.size)
    }

    @Test
    fun `a card with no recorded reason goes to the last shelf`() {
        val shelves = homeShelves(listOf(video("x")), emptyMap())
        assertThat(shelves).hasSize(1)
        assertThat(shelves.single().kind).isEqualTo(TvShelfKind.MORE)
    }

    @Test
    fun `a shelf stops at its cap and the empty feed makes no shelves`() {
        val videos = (1..40).map { video("v$it") }
        val origins = videos.associate { it.id to HomeCardOrigin.subscription }
        assertThat(homeShelves(videos, origins, maxPerShelf = 24).single().videos).hasSize(24)
        assertThat(homeShelves(emptyList(), emptyMap())).isEmpty()
    }
}
