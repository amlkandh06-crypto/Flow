package io.github.aedev.flow.ui.tv.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.aedev.flow.ui.components.shared.FocusLiftDefaults
import io.github.aedev.flow.ui.components.shared.dpadFocusGroup
import io.github.aedev.flow.ui.tv.theme.LocalTvDimens

/**
 * One row of the TV interface: a title, then cards running off the trailing edge.
 *
 * The cards are sized so the next one is always partly visible, which is what tells a viewer the row
 * scrolls without a scrollbar or a hint. The row keeps its own focus group, so Left and Right move
 * along it and Up and Down leave it for the shelf above or below.
 */
@Composable
fun TvShelf(
    title: String,
    modifier: Modifier = Modifier,
    state: LazyListState = rememberLazyListState(),
    content: LazyListScope.() -> Unit,
) {
    val dimens = LocalTvDimens.current
    // A focused card grows by the focus scale, and a scale is drawn rather than laid out, so a row
    // has to leave that much room itself or a lifted card covers the shelf above it.
    val focusSlack = dimens.shelfCardWidth * ((FocusLiftDefaults.CARD_SCALE - 1f) / 2f) + 4.dp
    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = title,
            fontSize = 20.sp,
            lineHeight = 24.sp,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.padding(start = dimens.overscanHorizontal, end = dimens.overscanHorizontal),
        )
        Spacer(modifier = Modifier.height(8.dp))
        LazyRow(
            state = state,
            modifier =
                Modifier
                    .fillMaxWidth()
                    .dpadFocusGroup(),
            contentPadding = PaddingValues(horizontal = dimens.overscanHorizontal, vertical = focusSlack),
            horizontalArrangement = Arrangement.spacedBy(dimens.shelfGap),
            content = content,
        )
    }
}
