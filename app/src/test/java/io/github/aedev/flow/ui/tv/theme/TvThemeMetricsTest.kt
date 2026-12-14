package io.github.aedev.flow.ui.tv.theme

import android.app.Application
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import io.github.aedev.flow.ui.tv.components.TvScreenFrame
import io.github.aedev.flow.ui.tv.components.TvSidePanelSurface
import io.github.aedev.flow.ui.utils.ProvideWindowSizeClass
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/**
 * The ten-foot tokens come from the window the app draws in, and every TV page keeps its content
 * inside that window's safe area. Both are checked on the canvases real panels report: a 720p box
 * (640×360 dp), a 1080p TV (960×540) and a 4K TV (1920×1080).
 */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], application = Application::class, qualifiers = "w960dp-h540dp")
class TvThemeMetricsTest {
    @get:Rule
    val rule = createComposeRule()

    private fun dimens(): TvDimens {
        var captured: TvDimens? = null
        rule.setContent {
            ProvideWindowSizeClass {
                FlowTvTheme {
                    captured = LocalTvDimens.current
                    Box(Modifier.fillMaxSize())
                }
            }
        }
        rule.waitForIdle()
        return requireNotNull(captured)
    }

    @Test
    fun `a 1080p canvas keeps the reference tokens`() {
        val dimens = dimens()
        assertThat(dimens).isEqualTo(TvDimens.forWindow(960f, 540f))
        assertThat(dimens.overscanHorizontal).isEqualTo(48.dp)
        assertThat(dimens.feedMaxColumns).isEqualTo(4)
    }

    @Test
    @Config(qualifiers = "w1920dp-h1080dp")
    fun `a 4k canvas gets its own safe area and more columns`() {
        val dimens = dimens()
        assertThat(dimens.overscanHorizontal).isEqualTo(96.dp)
        assertThat(dimens.feedMaxColumns).isEqualTo(6)
    }

    @Test
    @Config(qualifiers = "w640dp-h360dp")
    fun `a 720p box gets a smaller safe area`() {
        val dimens = dimens()
        assertThat(dimens.overscanHorizontal).isEqualTo(32.dp)
        assertThat(dimens.overscanVertical).isEqualTo(18.dp)
    }

    @Test
    fun `a page keeps its content inside the safe area`() {
        rule.setContent {
            ProvideWindowSizeClass {
                FlowTvTheme {
                    TvScreenFrame {
                        Box(Modifier.fillMaxSize().testTag("page"))
                    }
                }
            }
        }
        val bounds = rule.onNodeWithTag("page").getUnclippedBoundsInRoot()
        // The rail covers the start edge, so a page pads the top and the end only: 27 dp down, and
        // the 48 dp safe area less the 16 dp margin the page's own cards already keep.
        // Compared within half a dp: the bounds come back from pixels, so an odd density rounds them.
        assertThat(bounds.top.value).isWithin(0.5f).of(27f)
        assertThat(bounds.left.value).isWithin(0.5f).of(0f)
        assertThat(bounds.right.value).isWithin(0.5f).of(928f)
        assertThat(bounds.bottom.value).isWithin(0.5f).of(540f)
    }

    @Test
    @Config(qualifiers = "w640dp-h360dp")
    fun `a page on a 720p box still keeps its margin`() {
        rule.setContent {
            ProvideWindowSizeClass {
                FlowTvTheme {
                    TvScreenFrame {
                        Box(Modifier.fillMaxSize().testTag("page"))
                    }
                }
            }
        }
        val bounds = rule.onNodeWithTag("page").getUnclippedBoundsInRoot()
        assertThat(bounds.top.value).isWithin(0.5f).of(18f)
        assertThat(bounds.right.value).isWithin(0.5f).of(624f)
        assertThat(bounds.bottom.value).isWithin(0.5f).of(360f)
    }

    @Test
    @Config(qualifiers = "w1920dp-h1080dp")
    fun `a page on a 4k canvas keeps the wider margin`() {
        rule.setContent {
            ProvideWindowSizeClass {
                FlowTvTheme {
                    TvScreenFrame {
                        Box(Modifier.fillMaxSize().testTag("page"))
                    }
                }
            }
        }
        val bounds = rule.onNodeWithTag("page").getUnclippedBoundsInRoot()
        assertThat(bounds.top.value).isWithin(0.5f).of(54f)
        assertThat(bounds.right.value).isWithin(0.5f).of(1840f)
        assertThat(bounds.bottom.value).isWithin(0.5f).of(1080f)
    }

    @Test
    @Config(qualifiers = "w640dp-h360dp")
    fun `a side panel fits inside a narrow canvas`() {
        rule.setContent {
            ProvideWindowSizeClass {
                FlowTvTheme {
                    Box(Modifier.fillMaxSize()) {
                        TvSidePanelSurface(
                            title = null,
                            onClose = null,
                            keepsFocus = { true },
                            modifier = Modifier.testTag("panel"),
                        ) {}
                    }
                }
            }
        }
        val bounds = rule.onNodeWithTag("panel").getUnclippedBoundsInRoot()
        // DpRect has no width of its own.
        assertThat((bounds.right - bounds.left).value).isWithin(0.5f).of(288f)
        assertThat(bounds.left.value).isAtLeast(0f)
    }
}
