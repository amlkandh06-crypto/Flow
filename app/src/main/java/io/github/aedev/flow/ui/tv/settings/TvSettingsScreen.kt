package io.github.aedev.flow.ui.tv.settings

import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.aedev.flow.R
import io.github.aedev.flow.ui.components.settings.SettingsDestination
import io.github.aedev.flow.ui.components.shared.FocusLiftDefaults
import io.github.aedev.flow.ui.components.shared.focusLift
import io.github.aedev.flow.ui.tv.theme.LocalTvDimens

private val RowShape = RoundedCornerShape(12.dp)
private val RingWidth = 2.dp
private val RowHeight = 72.dp

/**
 * Settings on a television: six groups of large rows, one focus stop each, and every row opens the
 * page that setting already lives on. The list is built from [tvSettingsGroups], which decides what a
 * TV shows at all, so this screen only draws it.
 */
@Composable
fun TvSettingsScreen(
    onOpen: (SettingsDestination) -> Unit,
    onExit: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val dimens = LocalTvDimens.current
    val groups = remember { tvSettingsGroups() }
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding =
            PaddingValues(
                start = dimens.overscanHorizontal,
                end = dimens.overscanHorizontal,
                top = dimens.overscanVertical,
                bottom = dimens.overscanVertical + 24.dp,
            ),
        verticalArrangement = Arrangement.spacedBy(dimens.shelfRowGap),
    ) {
        item(key = "header") {
            Column {
                Text(
                    text = stringResource(R.string.settings_title),
                    fontSize = 34.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(bottom = 16.dp),
                )
                TvSettingsRow(
                    label = stringResource(R.string.close),
                    icon = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                    onClick = onExit,
                    width = dimens.sidePanelWidth / 2,
                )
            }
        }
        groups.forEach { (group, entries) ->
            item(key = group.name) {
                Column {
                    Text(
                        text = stringResource(group.titleRes),
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(bottom = 12.dp),
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        entries.forEach { entry ->
                            TvSettingsRow(
                                label = stringResource(entry.labelRes),
                                onClick = { onOpen(entry.destination) },
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * One settings row at ten-foot size: a 72 dp surface that lifts and rings on focus, the label in a
 * size that reads from a sofa, and an icon on the leading edge.
 */
@Composable
private fun TvSettingsRow(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    width: Dp? = null,
) {
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    Surface(
        onClick = onClick,
        interactionSource = interaction,
        shape = RowShape,
        color = if (focused) MaterialTheme.colorScheme.surfaceContainerHigh else MaterialTheme.colorScheme.surfaceContainer,
        modifier =
            modifier
                .then(if (width != null) Modifier.width(width) else Modifier.fillMaxWidth())
                .height(RowHeight)
                .focusLift(interaction, FocusLiftDefaults.SMALL_SCALE)
                .then(if (focused) Modifier.border(RingWidth, Color.White, RowShape) else Modifier),
    ) {
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(28.dp),
                )
                Spacer(modifier = Modifier.width(18.dp))
            }
            Text(
                text = label,
                fontSize = 21.sp,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}
