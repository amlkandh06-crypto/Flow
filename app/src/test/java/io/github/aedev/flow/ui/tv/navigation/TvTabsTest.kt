package io.github.aedev.flow.ui.tv.navigation

import com.google.common.truth.Truth.assertThat
import io.github.aedev.flow.ui.components.layout.navigation.FlowTab
import io.github.aedev.flow.ui.components.layout.navigation.NavigationVisibility
import org.junit.Test

/**
 * The TV rail's tabs. A TV decides its own roots: music and search are always there because the TV
 * has no top bar and no phone tab setting to lean on, and Shorts and Explore are never there.
 */
class TvTabsTest {
    private val phoneOrder = listOf(0, 1, 2, 3, 4, 5, 6, 7, 8)

    @Test
    fun `music stays on the rail when the phone turned its music tab off`() {
        val navigation = tvNavigation(phoneOrder, 0, NavigationVisibility(music = false))
        assertThat(navigation.tabs).contains(FlowTab.Music)
    }

    @Test
    fun `shorts and explore never reach the rail`() {
        val navigation = tvNavigation(phoneOrder, 0, NavigationVisibility(shorts = true, categories = true))
        assertThat(navigation.tabs).doesNotContain(FlowTab.Shorts)
        assertThat(navigation.tabs).doesNotContain(FlowTab.Explore)
    }

    @Test
    fun `search is on the rail even when the phone hides it in its top bar`() {
        val navigation = tvNavigation(phoneOrder, 0, NavigationVisibility(search = false))
        assertThat(navigation.tabs).contains(FlowTab.Search)
    }

    @Test
    fun `the user's order is kept for the tabs TV shows`() {
        val order = listOf(4, 2, 3, 0, 5)
        val navigation = tvNavigation(order, 4, NavigationVisibility())
        assertThat(navigation.tabs.take(5))
            .containsExactly(FlowTab.Library, FlowTab.Music, FlowTab.Subscriptions, FlowTab.Home, FlowTab.Search)
            .inOrder()
    }
}
