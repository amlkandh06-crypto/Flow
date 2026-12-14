package io.github.aedev.flow.ui.tv.settings

import androidx.annotation.StringRes
import io.github.aedev.flow.R
import io.github.aedev.flow.ui.components.settings.SettingsDestination

/** The headings the TV settings list is split under, in the order a viewer reads them. */
internal enum class TvSettingsGroup(
    @StringRes val titleRes: Int,
) {
    ACCOUNT(R.string.tv_settings_group_account),
    WATCHING(R.string.tv_settings_group_watching),
    APPEARANCE(R.string.tv_settings_group_appearance),
    DATA(R.string.tv_settings_group_data),
    PRIVACY(R.string.tv_settings_group_privacy),
    ABOUT(R.string.tv_settings_group_about),
}

internal data class TvSettingsEntry(
    val destination: SettingsDestination,
    val labelRes: Int = destination.titleRes,
)

/**
 * Settings as a television shows them: six groups of large rows instead of the phone's forty-two
 * pages. Every row opens a page the phone settings already own, so a setting cannot drift between
 * the two.
 *
 * Left out on a TV, rather than ported for completeness: Widgets (a TV has no home screen to put
 * them on), the equaliser (the TV's own audio path, not the phone's headphone chain), Discord
 * presence (the TV flavour does not run the presence runtime), the custom theme editor (it needs a
 * colour picker and a keyboard), and the taste pages beyond Taste itself, which stay reachable from
 * inside Taste instead of taking a row of their own.
 */
internal fun tvSettingsGroups(): Map<TvSettingsGroup, List<TvSettingsEntry>> =
    mapOf(
        TvSettingsGroup.ACCOUNT to
            listOf(
                TvSettingsEntry(SettingsDestination.PROFILES),
                TvSettingsEntry(SettingsDestination.SYNC),
                TvSettingsEntry(SettingsDestination.NOTIFICATIONS),
            ),
        TvSettingsGroup.WATCHING to
            listOf(
                TvSettingsEntry(SettingsDestination.PLAYBACK),
                TvSettingsEntry(SettingsDestination.QUALITY),
                TvSettingsEntry(SettingsDestination.PLAYER_APPEARANCE),
                TvSettingsEntry(SettingsDestination.TASTE),
                TvSettingsEntry(SettingsDestination.CONTENT),
                TvSettingsEntry(SettingsDestination.MUSIC_HOME),
            ),
        TvSettingsGroup.APPEARANCE to
            listOf(
                TvSettingsEntry(SettingsDestination.APPEARANCE),
                TvSettingsEntry(SettingsDestination.LANGUAGE_REGION),
                TvSettingsEntry(SettingsDestination.NAVIGATION_BAR),
            ),
        TvSettingsGroup.DATA to
            listOf(
                TvSettingsEntry(SettingsDestination.DOWNLOADS),
                TvSettingsEntry(SettingsDestination.BACKUP),
                TvSettingsEntry(SettingsDestination.HISTORY),
            ),
        TvSettingsGroup.PRIVACY to
            listOf(
                TvSettingsEntry(SettingsDestination.SECURITY),
                TvSettingsEntry(SettingsDestination.WELLBEING),
                TvSettingsEntry(SettingsDestination.NETWORK),
                TvSettingsEntry(SettingsDestination.INTEGRATIONS),
                TvSettingsEntry(SettingsDestination.DIAGNOSTICS),
            ),
        TvSettingsGroup.ABOUT to
            listOf(
                TvSettingsEntry(SettingsDestination.ABOUT),
                TvSettingsEntry(SettingsDestination.TV_DISPLAY),
                TvSettingsEntry(SettingsDestination.REMOTE_GUIDE),
            ),
    )
