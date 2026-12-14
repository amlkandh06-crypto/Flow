package io.github.aedev.flow.ui.tv.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Layout tokens for the ten-foot UI. Overscan values keep interactive content inside the ~5% TV safe
 * area; the rest sizes cards and spacing for D-pad browsing.
 *
 * The defaults are the 1080p tokens, drawn for a 960×540 dp canvas. A window of any other size takes
 * its own set from [forWindow]: a safe area is a share of the panel rather than a fixed margin, so a
 * 4K TV (1920×1080 dp) needs twice the margin and a 720p box less, and the feed keeps its cards a
 * readable size by taking as many columns as the canvas fits instead of a fixed count.
 *
 * [forWindow]'s [safeAreaScale] comes from the screen-margin setting: a set that overscans further
 * than 5% needs a wider margin than the app can assume, and no API reports that.
 */
@Immutable
data class TvDimens(
    val overscanHorizontal: Dp = 48.dp,
    val overscanVertical: Dp = 27.dp,
    val railCollapsedWidth: Dp = 96.dp,
    val feedCardMinWidth: Dp = 184.dp,
    val feedMaxColumns: Int = 4,
    val sidePanelWidth: Dp = 400.dp,
    val searchKindSelectorWidth: Dp = 320.dp,
    val settingsContentWidth: Dp = 720.dp,
    val shelfCardWidth: Dp = 157.dp,
    val shelfGap: Dp = 13.dp,
    val shelfRowGap: Dp = 30.dp,
) {
    /**
     * The part of the safe area a page's own cards do not already cover: a grid cell insets its card
     * by [cardInset], so the page pads only the difference. Never negative, because Compose rejects a
     * negative padding and a canvas narrow enough to make one would crash the page instead of tightening it.
     */
    fun insetBeyond(cardInset: Dp): Dp = (overscanHorizontal - cardInset).coerceAtLeast(0.dp)

    companion object {
        /** The canvas the default tokens are drawn for: a 1080p TV at tvdpi. */
        const val REFERENCE_WIDTH_DP = 960f
        const val REFERENCE_HEIGHT_DP = 540f

        /** A panel's safe area is about 5% of each edge, whatever its resolution. */
        private const val SAFE_AREA_FRACTION = 0.05f

        /** The range the screen-margin setting can stretch that share to, as a multiplier. */
        private const val MIN_SAFE_AREA_SCALE = 0.5f
        private const val MAX_SAFE_AREA_SCALE = 3f
        private const val OVERSCAN_HORIZONTAL_MIN_DP = 20f
        private const val OVERSCAN_HORIZONTAL_MAX_DP = 96f
        private const val OVERSCAN_VERTICAL_MIN_DP = 14f
        private const val OVERSCAN_VERTICAL_MAX_DP = 54f

        /** Narrowest card the feed draws before it takes another column, and widest before it stops. */
        private const val CARD_MIN_DP = 184f
        private const val CARD_MAX_DP = 360f
        private const val MAX_FEED_COLUMNS = 6

        /** The rail keeps M3's wide-rail width on every canvas, so it stays the same size on the glass. */
        private const val RAIL_WIDTH_DP = 96f

        /** Panels and the search kind selector take a share of the canvas, clamped to what still reads. */
        private const val SIDE_PANEL_FRACTION = 0.42f
        private const val SIDE_PANEL_MIN_DP = 288f
        private const val SIDE_PANEL_MAX_DP = 760f
        private const val SEARCH_SELECTOR_FRACTION = 0.33f
        private const val SEARCH_SELECTOR_MIN_DP = 240f
        private const val SEARCH_SELECTOR_MAX_DP = 560f

        /** The settings column as a share of the canvas, clamped to what still reads at ten feet. */
        private const val SETTINGS_COLUMN_FRACTION = 0.8f
        private const val SETTINGS_COLUMN_MIN_DP = 560f
        private const val SETTINGS_COLUMN_MAX_DP = 880f

        /** How many cards a shelf shows at once; the remainder of the next one is the peek. */
        private const val SHELF_CARDS_VISIBLE = 5.2f
        private const val SHELF_CARD_MIN_DP = 132f
        private const val SHELF_CARD_MAX_DP = 460f
        private const val SHELF_GAP_FRACTION = 0.014f
        private const val SHELF_ROW_GAP_FRACTION = 0.055f

        /**
         * The tokens for a canvas [widthDp] × [heightDp] across, as the app root measured it. An
         * unmeasured window, as in a preview or a component test, keeps the defaults.
         */
        fun forWindow(
            widthDp: Float,
            heightDp: Float,
            safeAreaScale: Float = 1f,
        ): TvDimens {
            if (!widthDp.isFinite() || !heightDp.isFinite() || widthDp <= 0f || heightDp <= 0f) return TvDimens()
            // A panel that overscans past the assumed 5% takes a wider share; the clamps widen with
            // it, or a 4K set would sit on the cap and the setting would do nothing there.
            val scale =
                if (safeAreaScale.isFinite() && safeAreaScale > 0f) {
                    safeAreaScale.coerceIn(MIN_SAFE_AREA_SCALE, MAX_SAFE_AREA_SCALE)
                } else {
                    1f
                }
            val overscanHorizontal =
                (widthDp * SAFE_AREA_FRACTION * scale)
                    .coerceIn(OVERSCAN_HORIZONTAL_MIN_DP * scale, OVERSCAN_HORIZONTAL_MAX_DP * scale)
            val overscanVertical =
                (heightDp * SAFE_AREA_FRACTION * scale)
                    .coerceIn(OVERSCAN_VERTICAL_MIN_DP * scale, OVERSCAN_VERTICAL_MAX_DP * scale)
            // The columns this canvas fits at a card's usual size, then the width one cell gets: the
            // feed fills the screen at every size instead of leaving a strip of it empty on a 4K panel.
            val contentWidth = (widthDp - RAIL_WIDTH_DP - overscanHorizontal).coerceAtLeast(CARD_MIN_DP)
            val columns = (contentWidth / CARD_MIN_DP).toInt().coerceIn(1, MAX_FEED_COLUMNS)
            return TvDimens(
                overscanHorizontal = overscanHorizontal.dp,
                overscanVertical = overscanVertical.dp,
                railCollapsedWidth = RAIL_WIDTH_DP.dp,
                // A tenth narrower than an even share, so the grid's own padding and gutters do not
                // drop the column the canvas was measured for.
                feedCardMinWidth = (contentWidth / columns * 0.9f).coerceIn(CARD_MIN_DP, CARD_MAX_DP).dp,
                feedMaxColumns = columns,
                sidePanelWidth = (widthDp * SIDE_PANEL_FRACTION).coerceIn(SIDE_PANEL_MIN_DP, SIDE_PANEL_MAX_DP).dp,
                searchKindSelectorWidth = (widthDp * SEARCH_SELECTOR_FRACTION).coerceIn(SEARCH_SELECTOR_MIN_DP, SEARCH_SELECTOR_MAX_DP).dp,
                // Settings reads as one column from a sofa: wide enough for a row's title and its
                // value, narrow enough that the eye does not travel the whole panel for each line.
                settingsContentWidth =
                    (contentWidth * SETTINGS_COLUMN_FRACTION)
                        .coerceIn(
                            SETTINGS_COLUMN_MIN_DP,
                            SETTINGS_COLUMN_MAX_DP,
                        ).dp,
                shelfCardWidth = (contentWidth / SHELF_CARDS_VISIBLE).coerceIn(SHELF_CARD_MIN_DP, SHELF_CARD_MAX_DP).dp,
                shelfGap = (widthDp * SHELF_GAP_FRACTION).coerceIn(8f, 32f).dp,
                shelfRowGap = (heightDp * SHELF_ROW_GAP_FRACTION).coerceIn(16f, 64f).dp,
            )
        }
    }
}

val LocalTvDimens = staticCompositionLocalOf { TvDimens() }
