package io.github.aedev.flow.ui.tv.diagnostics

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.aedev.flow.ui.tv.theme.LocalTvDimens

/**
 * The crash text, on the glass and scrollable, in the plainest possible layout: one Text and a
 * scroll, so nothing in this screen can be the thing that fails.
 */
@Composable
fun TvCrashScreen(
    text: String,
    modifier: Modifier = Modifier,
) {
    val dimens = LocalTvDimens.current
    Column(
        modifier =
            modifier
                .fillMaxSize()
                .padding(horizontal = dimens.overscanHorizontal, vertical = dimens.overscanVertical)
                .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = "Flow TV stopped here",
            fontSize = 26.sp,
            color = MaterialTheme.colorScheme.error,
        )
        Text(
            text = text,
            fontSize = 13.sp,
            lineHeight = 18.sp,
            fontFamily = FontFamily.Monospace,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}
