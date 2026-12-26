package com.centimusic.player.ui

import androidx.compose.foundation.IndicationNodeFactory
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.node.DelegatableNode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import com.centimusic.player.ui.themes.springClick
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Round play buttons must not get Android's box-shaped press shade. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class SpringClickTest {
    @get:Rule val compose = createComposeRule()

    private class Shade : IndicationNodeFactory {
        var shown = 0
        override fun create(interactionSource: InteractionSource): DelegatableNode {
            shown++
            return object : Modifier.Node() {}
        }
        override fun equals(other: Any?) = this === other
        override fun hashCode() = 1
    }

    private fun press(ripple: Boolean): Pair<Int, Int> {
        val shade = Shade()
        var clicks = 0
        compose.setContent {
            CompositionLocalProvider(LocalIndication provides shade) {
                Box(Modifier.testTag("play").size(72.dp).springClick(ripple = ripple) { clicks++ })
            }
        }
        compose.onNodeWithTag("play").performTouchInput { down(center); advanceEventTime(300); up() }
        compose.waitForIdle()
        return shade.shown to clicks
    }

    @Test fun roundButtonsHaveNoSquareShade() = assertEquals(0 to 1, press(ripple = false))

    @Test fun clippedButtonsKeepTheirRipple() = assertEquals(1 to 1, press(ripple = true))
}
