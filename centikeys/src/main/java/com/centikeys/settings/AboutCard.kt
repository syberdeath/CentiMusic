package com.centikeys.settings

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.centikeys.BuildConfig
import com.centikeys.keyboard.KeyboardPalettes
import com.centikeys.keyboard.ui.DotLogo
import com.centikeys.keyboard.ui.KeyboardColors
import com.centikeys.ui.NmDivider
import com.centikeys.ui.SettingsCard
import com.centikeys.ui.theme.NmTheme
import com.centikeys.ui.theme.Spacing

private data class Quote(val text: String, val author: String)

/** Short quotes about words and design. Tap the quote for the next one. */
private val quotes = listOf(
    Quote("Less, but better.", "Dieter Rams"),
    Quote("Good design is as little design as possible.", "Dieter Rams"),
    Quote("Design is not just what it looks like and feels like. Design is how it works.", "Steve Jobs"),
    Quote("Simplicity is prerequisite for reliability.", "Edsger W. Dijkstra"),
    Quote("Words are, of course, the most powerful drug used by mankind.", "Rudyard Kipling"),
    Quote("Either write something worth reading or do something worth writing.", "Benjamin Franklin"),
    Quote("The pen is mightier than the sword.", "Edward Bulwer-Lytton"),
)

/** App name, version, a rotating quote, the developer, and a privacy note. */
@Composable
fun AboutCard() {
    val colors = NmTheme.colors
    var index by rememberSaveable { mutableIntStateOf(quotes.indices.random()) }
    val logo = remember(colors.isDark) {
        KeyboardColors.from(
            if (colors.isDark) KeyboardPalettes.Nothing
            else KeyboardPalettes.Light.copy(accent = KeyboardPalettes.Nothing.accent, dotted = true),
        )
    }
    SettingsCard {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = Spacing.xl, vertical = Spacing.xl),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            DotLogo(logo, Modifier.size(width = 40.dp, height = 46.dp))
            Spacer(Modifier.height(Spacing.m))
            Text("CentiKeys", style = NmTheme.type.screenTitle, color = colors.textPrimary)
            Spacer(Modifier.height(Spacing.xs))
            Text(
                "VERSION ${BuildConfig.VERSION_NAME} · BUILD ${BuildConfig.VERSION_CODE}",
                style = NmTheme.type.dotCaption,
                color = colors.textTertiary,
            )

            Spacer(Modifier.height(Spacing.xl))
            AnimatedContent(
                targetState = index,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "quote",
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(role = Role.Button, onClickLabel = "Next quote") { index = (index + 1) % quotes.size },
            ) { i ->
                Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        "“${quotes[i].text}”",
                        style = NmTheme.type.title,
                        color = colors.textPrimary,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(Spacing.xs))
                    Text(
                        "— ${quotes[i].author.uppercase()}",
                        style = NmTheme.type.dotCaption,
                        color = colors.textTertiary,
                        textAlign = TextAlign.Center,
                    )
                }
            }
            Spacer(Modifier.height(Spacing.xs))
            Text("Tap for another quote", style = NmTheme.type.caption, color = colors.textTertiary)

            Spacer(Modifier.height(Spacing.xl))
            NmDivider(Modifier.padding(horizontal = Spacing.xl))
            Spacer(Modifier.height(Spacing.l))
            Text("DEVELOPED BY", style = NmTheme.type.dotCaption, color = colors.textTertiary)
            Spacer(Modifier.height(Spacing.xs))
            Text("John Vincent Capitulo", style = NmTheme.type.sectionTitle, color = colors.textPrimary, textAlign = TextAlign.Center)

            Spacer(Modifier.height(Spacing.l))
            Row(horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                Spacer(Modifier.width(Spacing.xs))
                Text(
                    "Works offline. What you type stays on your phone.",
                    style = NmTheme.type.caption,
                    color = colors.textSecondary,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}
