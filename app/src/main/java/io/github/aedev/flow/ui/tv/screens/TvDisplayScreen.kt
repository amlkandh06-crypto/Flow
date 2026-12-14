package io.github.aedev.flow.ui.tv.screens

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import io.github.aedev.flow.R
import io.github.aedev.flow.ui.components.settings.SettingAvailability
import io.github.aedev.flow.ui.components.settings.SettingEntry
import io.github.aedev.flow.ui.components.settings.SettingsDestination
import io.github.aedev.flow.ui.components.settings.SettingsPage
import io.github.aedev.flow.ui.components.settings.toggleGroup
import io.github.aedev.flow.ui.components.shared.FlowToggleOption
import io.github.aedev.flow.ui.tv.theme.TvScreenMargin
import io.github.aedev.flow.ui.tv.theme.TvScreenMarginStore

/**
 * The margin every TV page keeps from the edge of the panel, under About beside the remote guide.
 *
 * A set that overscans more than the safe area assumes clips the ends of rows and rails, and the app
 * cannot detect that, so the setting is the only way to give that content back. Choosing one
 * re-lays out the whole interface: the theme watches the stored value.
 */
@Composable
fun TvDisplayScreen(onBack: (() -> Unit)?) {
    val context = LocalContext.current
    var margin by remember { mutableStateOf(TvScreenMarginStore.read(context)) }
    val options =
        listOf(
            FlowToggleOption(TvScreenMargin.STANDARD, stringResource(R.string.tv_screen_margin_standard)),
            FlowToggleOption(TvScreenMargin.WIDER, stringResource(R.string.tv_screen_margin_wider)),
            FlowToggleOption(TvScreenMargin.WIDEST, stringResource(R.string.tv_screen_margin_widest)),
        )
    SettingsPage(
        title = stringResource(R.string.tv_display_title),
        subtitle = stringResource(R.string.tv_display_subtitle),
        onBack = onBack,
    ) {
        group(key = "tv_display", footer = R.string.tv_screen_margin_footer) {
            toggleGroup(
                entry =
                    SettingEntry(
                        key = "tv_display.margin",
                        title = R.string.tv_screen_margin_title,
                        destination = SettingsDestination.TV_DISPLAY,
                        summary = R.string.tv_screen_margin_summary,
                        availability = SettingAvailability.TvOnly,
                    ),
                options = options,
                selected = margin,
                onSelected = { picked ->
                    margin = picked
                    TvScreenMarginStore.write(context, picked)
                },
            )
        }
    }
}
