package io.github.aedev.flow.ui.tv.theme

import androidx.compose.ui.unit.dp
import com.google.common.truth.Truth.assertThat
import io.github.aedev.flow.ui.components.feedGridLayoutFor
import org.junit.Test

/**
 * The ten-foot tokens have to hold on every panel the app runs on: 720p boxes report a 640×360 dp
 * canvas, 1080p TVs 960×540, and 4K TVs 1920×1080.
 */
class TvDimensTest {
    private fun contentWidth(
        widthDp: Float,
        dimens: TvDimens,
    ): Float = widthDp - dimens.railCollapsedWidth.value - dimens.overscanHorizontal.value

    @Test
    fun `a 1080p canvas keeps the reference safe area`() {
        val dimens = TvDimens.forWindow(TvDimens.REFERENCE_WIDTH_DP, TvDimens.REFERENCE_HEIGHT_DP)
        assertThat(dimens.overscanHorizontal).isEqualTo(48.dp)
        assertThat(dimens.overscanVertical).isEqualTo(27.dp)
        assertThat(dimens.railCollapsedWidth).isEqualTo(96.dp)
        // The fourth column the feed's smaller TV cell width was introduced for (#1336).
        assertThat(dimens.feedMaxColumns).isEqualTo(4)
    }

    @Test
    fun `a wider screen margin grows the safe area without losing the columns`() {
        val standard = TvDimens.forWindow(TvDimens.REFERENCE_WIDTH_DP, TvDimens.REFERENCE_HEIGHT_DP)
        val wider = TvDimens.forWindow(TvDimens.REFERENCE_WIDTH_DP, TvDimens.REFERENCE_HEIGHT_DP, safeAreaScale = 1.5f)
        val widest = TvDimens.forWindow(TvDimens.REFERENCE_WIDTH_DP, TvDimens.REFERENCE_HEIGHT_DP, safeAreaScale = 2f)
        assertThat(wider.overscanHorizontal.value).isGreaterThan(standard.overscanHorizontal.value)
        assertThat(widest.overscanHorizontal.value).isGreaterThan(wider.overscanHorizontal.value)
        assertThat(widest.overscanVertical.value).isGreaterThan(standard.overscanVertical.value)
        // The margin comes out of the content, so the canvas still fills with cards at every margin.
        assertThat(contentWidth(TvDimens.REFERENCE_WIDTH_DP, widest)).isGreaterThan(0f)
        assertThat(widest.feedMaxColumns).isAtLeast(3)
    }

    @Test
    fun `an out of range screen margin falls back to a usable one`() {
        val standard = TvDimens.forWindow(TvDimens.REFERENCE_WIDTH_DP, TvDimens.REFERENCE_HEIGHT_DP)
        assertThat(TvDimens.forWindow(TvDimens.REFERENCE_WIDTH_DP, TvDimens.REFERENCE_HEIGHT_DP, safeAreaScale = 0f).overscanHorizontal)
            .isEqualTo(standard.overscanHorizontal)
        assertThat(
            TvDimens.forWindow(TvDimens.REFERENCE_WIDTH_DP, TvDimens.REFERENCE_HEIGHT_DP, safeAreaScale = Float.NaN).overscanHorizontal,
        ).isEqualTo(standard.overscanHorizontal)
    }

    @Test
    fun `a 4k canvas gets twice the safe area of a 1080p one`() {
        val dimens = TvDimens.forWindow(1920f, 1080f)
        assertThat(dimens.overscanHorizontal).isEqualTo(96.dp)
        assertThat(dimens.overscanVertical).isEqualTo(54.dp)
        // The canvas is twice as wide, so the feed takes more columns at the same card size rather
        // than four cards stretched across it.
        assertThat(dimens.feedMaxColumns).isAtLeast(6)
    }

    @Test
    fun `a 720p box keeps its margin smaller than a 1080p one`() {
        val dimens = TvDimens.forWindow(640f, 360f)
        assertThat(dimens.overscanHorizontal).isEqualTo(32.dp)
        assertThat(dimens.overscanVertical).isEqualTo(18.dp)
        assertThat(dimens.feedMaxColumns).isEqualTo(2)
        // A panel keeps its readable minimum rather than shrinking with the canvas.
        assertThat(dimens.sidePanelWidth).isEqualTo(288.dp)
    }

    @Test
    fun `the feed fits its canvas at every width`() {
        (480..3840 step 40).forEach { width ->
            val dimens = TvDimens.forWindow(width.toFloat(), width * 9f / 16f)
            val content = contentWidth(width.toFloat(), dimens)
            assertThat(dimens.feedCardMinWidth * dimens.feedMaxColumns)
                .isAtMost(content.dp)
            assertThat(dimens.feedMaxColumns).isAtLeast(1)
        }
    }

    @Test
    fun `the tokens give the feed its columns through the real grid`() {
        fun columnsFor(
            width: Int,
            height: Int,
        ): Int {
            val dimens = TvDimens.forWindow(width.toFloat(), height.toFloat())
            val content = width.dp - dimens.railCollapsedWidth - dimens.insetBeyond(16.dp)
            return feedGridLayoutFor(
                maxWidth = content,
                maxAutoColumns = dimens.feedMaxColumns,
                minCellWidth = dimens.feedCardMinWidth,
            ).columns
        }
        // A 1080p TV canvas and a 4K one, as the TV screens size their grids.
        assertThat(columnsFor(960, 540)).isEqualTo(4)
        assertThat(columnsFor(1920, 1080)).isEqualTo(6)
    }

    @Test
    fun `an unmeasured window keeps the defaults`() {
        assertThat(TvDimens.forWindow(0f, 0f)).isEqualTo(TvDimens())
        assertThat(TvDimens.forWindow(Float.NaN, 540f)).isEqualTo(TvDimens())
        assertThat(TvDimens.forWindow(960f, -1f)).isEqualTo(TvDimens())
    }

    @Test
    fun `a page's end inset never goes negative`() {
        assertThat(TvDimens(overscanHorizontal = 8.dp).insetBeyond(16.dp)).isEqualTo(0.dp)
        assertThat(TvDimens(overscanHorizontal = 48.dp).insetBeyond(16.dp)).isEqualTo(32.dp)
    }
}
