package io.github.aedev.flow.ui.tv.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import io.github.aedev.flow.ui.components.settings.SettingsDestination
import io.github.aedev.flow.ui.components.settings.SettingsTarget
import io.github.aedev.flow.ui.screens.recap.RecapRoutes
import io.github.aedev.flow.ui.screens.recap.RecapScreen
import io.github.aedev.flow.ui.screens.recap.story.RecapStoryScreen
import io.github.aedev.flow.ui.screens.settings.SettingsHost
import io.github.aedev.flow.ui.screens.settings.SettingsHostOptions
import io.github.aedev.flow.ui.screens.settings.about.DonationsScreen
import io.github.aedev.flow.ui.screens.sync.SyncScreen
import io.github.aedev.flow.ui.screens.update.UPDATE_ROUTE
import io.github.aedev.flow.ui.screens.update.UpdateScreen
import io.github.aedev.flow.ui.tv.components.TvScreenFrame
import io.github.aedev.flow.ui.tv.screens.TvDisplayScreen
import io.github.aedev.flow.ui.tv.screens.TvRemoteGuideScreen
import io.github.aedev.flow.ui.tv.settings.TvSettingsScreen

/** Settings, hosted from the phone with TV's own Sync and remote guide pages, and the screens it opens. */
internal fun NavGraphBuilder.tvSettingsRoutes(navController: NavHostController) {
    // The rail's Settings entry opens TV's own list; a page opened from anywhere else still lands on
    // that page directly, through the route below.
    composable(TV_SETTINGS_ROUTE) {
        TvScreenFrame {
            TvSettingsScreen(
                onOpen = { destination -> navController.navigate(TvRoutes.settingsPage(SettingsTarget(destination))) },
                onExit = { navController.popBackStack() },
            )
        }
    }
    composable(
        route = TvRoutes.SETTINGS_PAGE,
        arguments = listOf(navArgument(TvRoutes.SETTINGS_PAGE_ARG) { type = NavType.StringType }),
    ) { entry ->
        TvSettings(start = SettingsTarget.decode(entry.arguments?.getString(TvRoutes.SETTINGS_PAGE_ARG)), navController = navController)
    }
    composable(TvRoutes.DONATIONS) {
        TvScreenFrame { DonationsScreen(onNavigateBack = { navController.popBackStack() }) }
    }
    composable(UPDATE_ROUTE) {
        TvScreenFrame { UpdateScreen(onClose = { navController.popBackStack() }) }
    }
    composable(
        route = RecapRoutes.STATS,
        arguments =
            listOf(
                navArgument(RecapRoutes.ARG_PERIOD) {
                    type = NavType.StringType
                    nullable = true
                    defaultValue = null
                },
            ),
    ) { backStackEntry ->
        TvScreenFrame {
            RecapScreen(
                onBack = { navController.popBackStack() },
                onPlayStory = { period, source -> navController.navigate(RecapRoutes.story(period, source)) },
                startAt = RecapRoutes.decode(backStackEntry.arguments?.getString(RecapRoutes.ARG_PERIOD)),
            )
        }
    }
    composable(
        route = RecapRoutes.STORY,
        arguments =
            listOf(
                navArgument(RecapRoutes.ARG_PERIOD) { type = NavType.StringType },
                navArgument(RecapRoutes.ARG_SOURCE) {
                    type = NavType.StringType
                    nullable = true
                    defaultValue = null
                },
            ),
    ) { backStackEntry ->
        val period = RecapRoutes.decode(backStackEntry.arguments?.getString(RecapRoutes.ARG_PERIOD))
        if (period == null) {
            LaunchedEffect(Unit) { navController.popBackStack() }
        } else {
            RecapStoryScreen(
                period = period,
                source = RecapRoutes.decodeSource(backStackEntry.arguments?.getString(RecapRoutes.ARG_SOURCE)),
                onClose = { navController.popBackStack() },
            )
        }
    }
}

@Composable
private fun TvSettings(
    start: SettingsTarget?,
    navController: NavHostController,
) {
    val options =
        remember {
            SettingsHostOptions(
                pages =
                    mapOf(
                        SettingsDestination.SYNC to { onBack -> SyncScreen(onBack = onBack, hostOnly = true) },
                        SettingsDestination.REMOTE_GUIDE to { onBack -> TvRemoteGuideScreen(onBack = onBack) },
                        SettingsDestination.TV_DISPLAY to { onBack -> TvDisplayScreen(onBack = onBack) },
                    ),
            )
        }
    TvScreenFrame {
        SettingsHost(
            start = start,
            onExit = { navController.popBackStack() },
            onOpenDonations = { navController.navigate(TvRoutes.DONATIONS) },
            onOpenRecap = { navController.navigate(RecapRoutes.stats()) },
            onOpenUpdate = { navController.navigate(UPDATE_ROUTE) },
            options = options,
        )
    }
}
