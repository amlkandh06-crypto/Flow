package io.github.aedev.flow.ui.tv.theme

import androidx.compose.material3.LocalRippleConfiguration
import androidx.compose.material3.LocalRippleThemeConfiguration
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RippleConfiguration
import androidx.compose.material3.RippleDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import io.github.aedev.flow.ui.components.shared.LocalDpadNavigation
import io.github.aedev.flow.ui.utils.flowWindowDpSize

/**
 * The TV layer over [io.github.aedev.flow.ui.theme.FlowTheme]. Colours, type, shapes and motion stay
 * the app's own: Google's TV type roles at 960×540 dp are the mobile M3 sizes.
 *
 * What it adds is focus. M3's inset focus ring turns on for every component that draws a ripple, so
 * the mobile cards, rows, chips and buttons show TV focus without knowing about TV, and
 * [LocalDpadNavigation] lets shared items lift on focus and keep one focus stop each.
 */
@Composable
fun FlowTvTheme(content: @Composable () -> Unit) {
    val colorScheme = MaterialTheme.colorScheme
    val focusRing =
        remember(colorScheme.onSurface, colorScheme.surface) {
            RippleConfiguration(
                focus = RippleConfiguration.Focus.InsetRing(colorScheme.onSurface, colorScheme.surface),
            )
        }
    // The ten-foot tokens follow the canvas: a 4K panel's safe area is twice a 1080p one's, and its
    // feed takes the columns a wider canvas fits. A window that has not been measured keeps the
    // reference tokens.
    val windowSize = flowWindowDpSize()
    // A set that overscans past the assumed safe area widens the margin from Settings.
    val context = LocalContext.current
    val screenMargin by
        remember(context) { TvScreenMarginStore.observe(context) }
            .collectAsState(initial = TvScreenMarginStore.read(context))
    val dimens =
        remember(windowSize, screenMargin) {
            TvDimens.forWindow(windowSize.width.value, windowSize.height.value, screenMargin.scale)
        }
    CompositionLocalProvider(
        LocalRippleThemeConfiguration provides RippleDefaults.InsetFocusRingThemeConfiguration,
        LocalRippleConfiguration provides focusRing,
        LocalDpadNavigation provides true,
        LocalTvDimens provides dimens,
        content = content,
    )
}
