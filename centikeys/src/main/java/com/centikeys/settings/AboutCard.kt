package com.centikeys.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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

/** App name, version, a quote, the developer, and a privacy note. */
@Composable
fun AboutCard() {
    val colors = NmTheme.colors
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
            Text(
                "\u201CLess, but better.\u201D",
                style = NmTheme.type.title,
                color = colors.textPrimary,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(Spacing.xs))
            Text("\u2014 DIETER RAMS", style = NmTheme.type.dotCaption, color = colors.textTertiary, textAlign = TextAlign.Center)

            Spacer(Modifier.height(Spacing.xl))
            NmDivider(Modifier.padding(horizontal = Spacing.xl))
            Spacer(Modifier.height(Spacing.l))
            Text("DEVELOPED BY", style = NmTheme.type.dotCaption, color = colors.textTertiary)
            Spacer(Modifier.height(Spacing.xs))
            Text("John Vincent Capitulo", style = NmTheme.type.sectionTitle, color = colors.textPrimary, textAlign = TextAlign.Center)

            Spacer(Modifier.height(Spacing.l))
            Text(
                "Works offline. What you type stays on your phone.",
                style = NmTheme.type.caption,
                color = colors.textSecondary,
                textAlign = TextAlign.Center,
            )
        }
    }
}
