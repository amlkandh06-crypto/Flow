package io.github.aedev.flow.ui.tv.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.aedev.flow.data.local.VideoHistoryEntry
import io.github.aedev.flow.data.model.Video
import io.github.aedev.flow.ui.components.shared.dpadFocusGroup
import io.github.aedev.flow.ui.screens.home.HomeFeedEffects
import io.github.aedev.flow.ui.screens.home.HomeViewModel
import io.github.aedev.flow.ui.screens.home.chips.HomeChipRow
import io.github.aedev.flow.ui.screens.home.rememberHomeGridStates
import io.github.aedev.flow.ui.tv.theme.LocalTvDimens

/** The card a history row shows, so continue watching opens through the same path as any other card. */
private fun VideoHistoryEntry.asVideo(): Video =
    Video(
        id = videoId,
        title = title,
        channelName = channelName,
        channelId = channelId,
        thumbnailUrl = thumbnailUrl,
        duration = (duration / 1000L).toInt(),
        viewCount = 0L,
        uploadDate = "",
        isMusic = isMusic,
        isShort = isShort,
    )

/** Grid cells sit edge to edge and each card insets itself, so this much of the margin is already there. */
private val CardInset = 16.dp

/**
 * TV Home: Home's own chips and feed, with the phone's cards, shelves, states and
 * prefetch. No page title (the rail says where you are) and no Refresh button: selecting Home on the
 * rail again scrolls up and then refreshes, as reselecting the tab does on a phone.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TvHomeScreen(
    viewModel: HomeViewModel,
    onVideoClick: (Video) -> Unit,
    onPlayPlaylist: (List<Video>, String) -> Unit,
    onOpenLibrary: () -> Unit,
    modifier: Modifier = Modifier,
    settings: TvHomeViewModel = hiltViewModel(),
) {
    val context = LocalContext.current
    val dimens = LocalTvDimens.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val chips by viewModel.chips.collectAsStateWithLifecycle()
    val feedEnabled by settings.feedEnabled.collectAsStateWithLifecycle()
    val refreshOnReselect by settings.refreshOnReselect.collectAsStateWithLifecycle()
    val gridStates = rememberHomeGridStates()

    LaunchedEffect(viewModel) {
        viewModel.initialize(context.applicationContext)
    }
    HomeFeedEffects(
        viewModel = viewModel,
        uiState = uiState,
        chips = chips,
        gridStates = gridStates,
        homeFeedEnabled = feedEnabled,
        refreshHomeOnReselect = refreshOnReselect,
    )

    Column(
        modifier =
            modifier
                .fillMaxSize()
                .padding(top = dimens.overscanVertical),
    ) {
        if (feedEnabled && chips.chips.size > 1) {
            HomeChipRow(
                state = chips,
                onSelect = viewModel::selectChip,
                modifier = Modifier.dpadFocusGroup(),
            )
        }
        // A television reads as shelves of large cards, not the phone's wall of cards: the feed's own
        // reason for each card groups them, and continue watching leads.
        TvHomeShelves(
            uiState = uiState,
            onVideoClick = onVideoClick,
            onContinueWatchingClick = { entry -> onVideoClick(entry.asVideo()) },
            onRequestMore = { viewModel.onHomeViewportChanged(uiState.videos.lastIndex.coerceAtLeast(0)) },
            onRetry = viewModel::refreshFeed,
            modifier =
                Modifier
                    .weight(1f)
                    .padding(end = dimens.insetBeyond(CardInset)),
        )
    }
}
