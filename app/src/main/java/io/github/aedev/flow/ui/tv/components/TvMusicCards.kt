package io.github.aedev.flow.ui.tv.components

import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.aedev.flow.ui.components.music.common.MusicThumbnail
import io.github.aedev.flow.ui.components.shared.FocusLiftDefaults
import io.github.aedev.flow.ui.components.shared.focusLift
import io.github.aedev.flow.ui.tv.theme.LocalTvDimens

private val CardShape = RoundedCornerShape(12.dp)
private val RingWidth = 2.dp

/**
 * One cover in a TV music shelf: square artwork, the track, then the artist under it.
 *
 * It carries the same focus treatment as [TvPosterCard] - the shared lift and a white ring - so a
 * music row and a video row on the same screen do not read as two different interfaces.
 */
@Composable
fun TvMusicCard(
    title: String,
    subtitle: String,
    thumbnailUrl: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    width: Dp = LocalTvDimens.current.shelfCardWidth,
) {
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    Surface(
        onClick = onClick,
        interactionSource = interaction,
        shape = CardShape,
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier =
            modifier
                .width(width)
                .focusLift(interaction, FocusLiftDefaults.CARD_SCALE)
                .then(if (focused) Modifier.border(RingWidth, Color.White, CardShape) else Modifier),
    ) {
        Column {
            MusicThumbnail(
                thumbnailUrl = thumbnailUrl,
                size = width,
                shape = CardShape,
            )
            Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
                Text(
                    text = title,
                    fontSize = 14.sp,
                    lineHeight = 17.sp,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                if (subtitle.isNotBlank()) {
                    Text(
                        text = subtitle,
                        fontSize = 12.sp,
                        lineHeight = 15.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

/**
 * An artist in a TV shelf: round artwork with the name under it, as the music apps draw people
 * rather than covers. The ring follows the circle, so the focus shape matches the artwork.
 */
@Composable
fun TvArtistCard(
    name: String,
    thumbnailUrl: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    width: Dp = LocalTvDimens.current.shelfCardWidth,
) {
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    Surface(
        onClick = onClick,
        interactionSource = interaction,
        color = Color.Transparent,
        modifier =
            modifier
                .width(width)
                .focusLift(interaction, FocusLiftDefaults.CARD_SCALE),
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            MusicThumbnail(
                thumbnailUrl = thumbnailUrl,
                size = width,
                shape = CircleShape,
                modifier = if (focused) Modifier.border(RingWidth, Color.White, CircleShape) else Modifier,
            )
            Text(
                text = name,
                fontSize = 14.sp,
                lineHeight = 17.sp,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp),
            )
        }
    }
}
