package com.centimusic.messages.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import com.centi.kit.theme.NmTheme
import com.centimusic.messages.data.BubbleStyle

// Colours, type and spacing come from the shared Centi kit (com.centi.kit.theme), so CentiMessages
// looks like CentiDial and CentiContacts. Only the bubble style is CentiMessages' own.

val LocalBubbleStyle = staticCompositionLocalOf { BubbleStyle.HOLO }

/** Outline or filled bubbles for your messages. */
val NmTheme.bubbleStyle: BubbleStyle
    @Composable get() = LocalBubbleStyle.current
