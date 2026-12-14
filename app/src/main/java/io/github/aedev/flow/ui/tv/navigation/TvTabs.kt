package io.github.aedev.flow.ui.tv.navigation

import androidx.compose.runtime.Immutable
import io.github.aedev.flow.ui.components.layout.navigation.FlowTab
import io.github.aedev.flow.ui.components.layout.navigation.NavigationVisibility
import io.github.aedev.flow.ui.components.layout.navigation.resolveDefaultFlowTab
import io.github.aedev.flow.ui.components.layout.navigation.visibleFlowTabs

/** The rail's foot: Settings is a TV root destination, not a tab the user orders. */
const val TV_SETTINGS_ROUTE = "settings"

/** The rail's tabs in the user's order, and the tab the app opens on. */
@Immutable
data class TvNavigation(
    val tabs: List<FlowTab>,
    val startTab: FlowTab,
) {
    val rootRoutes: Set<String> get() = tabs.mapTo(mutableSetOf(), FlowTab::route) + TV_SETTINGS_ROUTE

    /**
     * The root whose pages are showing: the nearest root from the top of [stackRoutes]. A root brought back
     * keeps the pages opened over it, so the route on top is not enough.
     */
    fun ownerRoot(stackRoutes: List<String?>): String {
        val roots = rootRoutes
        return stackRoutes.asReversed().firstOrNull { it in roots } ?: startTab.route
    }
}

/**
 * The user's tabs as TV shows them. Shorts and Explore stay off TV, and Search and Music are always
 * on: a phone keeps search in its top bar, which TV does not have, and music is a destination of its
 * own here - a TV must not lose its music because a tab was switched off on the phone.
 */
fun tvNavigation(
    order: List<Int>,
    defaultTabId: Int,
    visibility: NavigationVisibility,
): TvNavigation {
    val tvVisibility = visibility.copy(shorts = false, search = true, categories = false, music = true)
    return TvNavigation(
        tabs = visibleFlowTabs(order, tvVisibility),
        startTab = resolveDefaultFlowTab(defaultTabId, order, tvVisibility),
    )
}
