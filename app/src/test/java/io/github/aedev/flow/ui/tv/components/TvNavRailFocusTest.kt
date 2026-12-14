package io.github.aedev.flow.ui.tv.components

import android.app.Application
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotFocused
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.aedev.flow.ui.components.layout.navigation.FlowTab
import io.github.aedev.flow.ui.tv.theme.FlowTvTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/**
 * The rail is where the remote starts when Back leaves a page, and its documented contract is that
 * focus lands on the destination already selected and moves on a D-pad press from there.
 */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], application = Application::class, qualifiers = "w960dp-h540dp")
class TvNavRailFocusTest {
    @get:Rule
    val rule = createComposeRule()

    private val context = ApplicationProvider.getApplicationContext<Application>()

    private fun setRail(requester: FocusRequester) {
        rule.setContent {
            FlowTvTheme {
                Box(Modifier.fillMaxSize()) {
                    TvNavRail(
                        tabs = listOf(FlowTab.Home, FlowTab.Subscriptions, FlowTab.Library),
                        selectedRoute = FlowTab.Home.route,
                        onSelect = {},
                        onFocusChanged = {},
                        focusRequester = requester,
                        onOtherEntry = { false },
                        profile = {},
                    )
                }
            }
        }
    }

    @Test
    fun `focus enters on the selected destination`() {
        val requester = FocusRequester()
        setRail(requester)
        rule.runOnIdle { requester.requestFocus() }
        rule.waitForIdle()
        rule.onNodeWithContentDescription(context.getString(FlowTab.Home.labelRes)).assertIsFocused()
    }

    @Test
    fun `a down press moves focus off the selected destination`() {
        val requester = FocusRequester()
        setRail(requester)
        rule.runOnIdle { requester.requestFocus() }
        rule.waitForIdle()
        val home = rule.onNodeWithContentDescription(context.getString(FlowTab.Home.labelRes))
        home.performKeyInput { pressKey(Key.DirectionDown) }
        rule.waitForIdle()
        home.assertIsNotFocused()
    }
}
