package io.github.aedev.flow.ui.components.shared

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

/**
 * A sheet that is a bottom sheet on a phone and the TV side panel on a television.
 *
 * A bottom sheet is a touch surface pinned to the bottom edge of the screen, which is exactly where a
 * television that overscans clips. The panel keeps D-pad focus inside the sheet and stays within the
 * safe area, so a list opened from the couch behaves like the rest of the TV interface. The sheet's
 * own content is unchanged either way.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FlowPresentedSheet(
    onDismiss: () -> Unit,
    onBack: (() -> Unit)? = null,
    containerColor: Color = MaterialTheme.colorScheme.surface,
    content: @Composable ColumnScope.() -> Unit,
) {
    val presenter = LocalFlowSheetPresenter.current
    if (presenter != null) {
        presenter.Present(onDismiss = onDismiss, onBack = onBack, content = content)
        return
    }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberFlowSheetState(),
        containerColor = containerColor,
        modifier = FlowModalSheetDefaults.modifier,
        contentWindowInsets = FlowModalSheetDefaults.contentWindowInsets,
    ) {
        BackHandler(enabled = onBack != null) { onBack?.invoke() }
        content()
    }
}
