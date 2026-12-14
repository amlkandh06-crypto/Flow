package io.github.aedev.flow.ui.tv.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.aedev.flow.R
import io.github.aedev.flow.data.local.VideoHistoryEntry
import io.github.aedev.flow.data.model.Video
import io.github.aedev.flow.ui.screens.home.HomeCardOrigin
import io.github.aedev.flow.ui.screens.home.HomeUiState
import io.github.aedev.flow.ui.tv.components.TvPosterCard
import io.github.aedev.flow.ui.tv.components.TvShelf
import io.github.aedev.flow.ui.tv.theme.LocalTvDimens
import io.github.aedev.flow.utils.formatDuration

/** The shelves the TV home is built from, in the order a viewer reads them. */
internal enum class TvShelfKind {
    CONTINUE,
    SUBSCRIPTIONS,
    RELATED,
    CHANNELS,
    NEIGHBOURS,
    SEARCHES,
    MORE,
}

internal data class TvHomeShelf(
    val kind: TvShelfKind,
    val videos: List<Video>,
)

/**
 * The flat home feed split into shelves by why each card is there ([HomeCardOrigin]), which the feed
 * already records for every card. A phone shows one long grid; a television reads better as rows of
 * a few cards each, and the origin is the only grouping the feed carries without another request.
 */
internal fun homeShelves(
    videos: List<Video>,
    origins: Map<String, HomeCardOrigin>,
    maxPerShelf: Int = 24,
): List<TvHomeShelf> {
    if (videos.isEmpty()) return emptyList()
    val byKind = LinkedHashMap<TvShelfKind, MutableList<Video>>()
    videos.forEach { video ->
        val kind =
            when (origins[video.id]?.kind) {
                HomeCardOrigin.Kind.SUBSCRIPTION -> TvShelfKind.SUBSCRIPTIONS
                HomeCardOrigin.Kind.RELATED -> TvShelfKind.RELATED
                HomeCardOrigin.Kind.CHANNEL_MEMORY -> TvShelfKind.CHANNELS
                HomeCardOrigin.Kind.NEIGHBOUR -> TvShelfKind.NEIGHBOURS
                HomeCardOrigin.Kind.SEARCH -> TvShelfKind.SEARCHES
                null -> TvShelfKind.MORE
            }
        byKind.getOrPut(kind) { mutableListOf() }.add(video)
    }
    return TvShelfKind.entries.mapNotNull { kind ->
        val shelf = byKind[kind]?.take(maxPerShelf).orEmpty()
        if (shelf.isEmpty()) null else TvHomeShelf(kind, shelf)
    }
}

@Composable
private fun TvShelfKind.title(): String =
    when (this) {
        TvShelfKind.CONTINUE -> stringResource(R.string.tv_shelf_continue)
        TvShelfKind.SUBSCRIPTIONS -> stringResource(R.string.tv_shelf_subscriptions)
        TvShelfKind.RELATED -> stringResource(R.string.tv_shelf_related)
        TvShelfKind.CHANNELS -> stringResource(R.string.tv_shelf_channels)
        TvShelfKind.NEIGHBOURS -> stringResource(R.string.tv_shelf_neighbours)
        TvShelfKind.SEARCHES -> stringResource(R.string.tv_shelf_searches)
        TvShelfKind.MORE -> stringResource(R.string.tv_shelf_more)
    }

/**
 * The TV home: shelves of large cards, the continue-watching row first, then one row per reason a
 * card is on the page. Loading, an error and an empty feed each get a page-level message rather than
 * an empty shelf, and reaching the last shelf asks the feed for its next page.
 */
@Composable
internal fun TvHomeShelves(
    uiState: HomeUiState,
    onVideoClick: (Video) -> Unit,
    onContinueWatchingClick: (VideoHistoryEntry) -> Unit,
    onRequestMore: () -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val dimens = LocalTvDimens.current
    val shelves = remember(uiState.videos, uiState.origins) { homeShelves(uiState.videos, uiState.origins) }
    val listState = rememberLazyListState()
    val hasContent = shelves.isNotEmpty() || uiState.continueWatchingVideos.isNotEmpty()

    LaunchedEffect(listState, hasContent) {
        if (!hasContent) return@LaunchedEffect
        snapshotFlow {
            listState.layoutInfo.visibleItemsInfo
                .lastOrNull()
                ?.index ?: -1
        }.collect { last ->
            val total = listState.layoutInfo.totalItemsCount
            if (total > 0 && last >= total - 2) onRequestMore()
        }
    }

    if (!hasContent) {
        Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            when {
                uiState.error != null -> {
                    TvPageMessage(text = uiState.error, action = stringResource(R.string.retry), onAction = onRetry)
                }

                uiState.isLoading || uiState.isRefreshing -> {
                    CircularProgressIndicator()
                }

                else -> {
                    TvPageMessage(
                        text = stringResource(R.string.tv_home_empty),
                        action = stringResource(R.string.retry),
                        onAction = onRetry,
                    )
                }
            }
        }
        return
    }

    LazyColumn(
        state = listState,
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = dimens.overscanVertical + 32.dp),
        verticalArrangement = Arrangement.spacedBy(dimens.shelfRowGap),
    ) {
        if (uiState.continueWatchingVideos.isNotEmpty()) {
            item(key = TvShelfKind.CONTINUE.name) {
                TvShelf(title = TvShelfKind.CONTINUE.title()) {
                    items(
                        items = uiState.continueWatchingVideos,
                        key = { it.videoId },
                    ) { entry ->
                        TvPosterCard(
                            videoId = entry.videoId,
                            title = entry.title,
                            channelName = entry.channelName,
                            thumbnailModel = entry.thumbnailUrl,
                            progress = entry.progressPercentage / 100f,
                            onClick = { onContinueWatchingClick(entry) },
                        )
                    }
                }
            }
        }
        shelves.forEach { shelf ->
            item(key = shelf.kind.name) {
                TvShelf(title = shelf.kind.title()) {
                    items(
                        items = shelf.videos,
                        key = { it.id },
                    ) { video ->
                        TvPosterCard(
                            videoId = video.id,
                            title = video.title,
                            channelName = video.channelName,
                            thumbnailModel = video.thumbnailUrl,
                            badge = formatDuration(video.duration),
                            onClick = { onVideoClick(video) },
                        )
                    }
                }
            }
        }
    }
}

/** A page-level message with one action, shared by the TV pages that can be empty or fail to load. */
@Composable
internal fun TvPageMessage(
    text: String,
    action: String,
    onAction: () -> Unit,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = Modifier.padding(24.dp),
    ) {
        Text(
            text = text,
            fontSize = 18.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Surface(
            onClick = onAction,
            shape = RoundedCornerShape(8.dp),
            color = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
        ) {
            Text(
                text = action,
                fontSize = 16.sp,
                modifier = Modifier.padding(horizontal = 28.dp, vertical = 14.dp),
            )
        }
    }
}
