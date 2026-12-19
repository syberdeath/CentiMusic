package com.centimusic.player.ui.settings

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.centimusic.player.BuildConfig
import com.centimusic.player.data.preferences.ThemeMode
import com.centimusic.player.ui.components.DancingRobot
import com.centimusic.player.ui.components.Mascot
import com.centimusic.player.ui.components.RobotColors
import com.centimusic.player.ui.components.emoCrowMascot
import com.centimusic.player.ui.components.reggaeDrumMascot
import com.centimusic.player.ui.components.zenDarumaMascot
import com.centimusic.player.ui.theme.NmTheme
import com.centimusic.player.ui.theme.Spacing
import com.centimusic.player.ui.themes.Em
import com.centimusic.player.ui.themes.Nd
import com.centimusic.player.ui.themes.Nl
import com.centimusic.player.ui.themes.Nn
import com.centimusic.player.ui.themes.Rg
import com.centimusic.player.ui.themes.Zn
import com.centimusic.player.ui.themes.drawDotGrid
import com.centimusic.player.ui.themes.drawEmoScene
import com.centimusic.player.ui.themes.drawNeonScene
import com.centimusic.player.ui.themes.drawNothingScene
import com.centimusic.player.ui.themes.drawReggaeScene
import com.centimusic.player.ui.themes.drawZenScene
import com.centimusic.player.ui.themes.neonBorder
import com.centimusic.player.ui.themes.neonCassetteMascot
import com.centimusic.player.ui.themes.nothingDotBotMascot
import com.centimusic.player.ui.themes.tricolor

/** What About wears in each theme: its scene, words and accents. */
private class AboutLook(
    val kicker: String,
    val tagline: String,
    val quote: String,
    val author: String,
    /** Accent for the rules, labels and the Done button. */
    val accent: Color,
    /** Second accent for the developer credit line (gradients use both). */
    val accent2: Color,
    val upperTitle: Boolean,
    /** Where the mascot sits in the banner, as fractions of its size. */
    val mascotAt: Pair<Float, Float>,
    val scene: DrawScope.() -> Unit,
)

private fun aboutLook(mode: ThemeMode): AboutLook = when (mode) {
    ThemeMode.NOTHING_DARK -> AboutLook(
        kicker = "ABOUT · CENTIMUSIC",
        tagline = "Nothing but music.",
        quote = "\u201CMusic is the space between the notes.\u201D",
        author = "CLAUDE DEBUSSY",
        accent = Nd.Red,
        accent2 = Nd.White,
        upperTitle = true,
        mascotAt = 0.5f to 0.5f,
    ) {
        drawRect(Nd.Black)
        drawDotGrid(Nd.White, 10.dp.toPx(), 0.8.dp.toPx(), 0.14f)
        drawNothingScene(Offset(size.width / 2f, size.height / 2f), size.height * 0.38f, Nd.White, Nd.Red, t = 2f)
    }
    ThemeMode.NOTHING_LIGHT -> AboutLook(
        kicker = "ABOUT · CENTIMUSIC",
        tagline = "Less noise. More music.",
        quote = "\u201CWithout music, life would be a mistake.\u201D",
        author = "FRIEDRICH NIETZSCHE",
        accent = Nl.Red,
        accent2 = Nl.Ink,
        upperTitle = true,
        mascotAt = 0.5f to 0.5f,
    ) {
        drawRect(Nl.Paper)
        drawDotGrid(Nl.Ink, 10.dp.toPx(), 0.8.dp.toPx(), 0.12f)
        drawNothingScene(Offset(size.width / 2f, size.height / 2f), size.height * 0.38f, Nl.Ink, Nl.Red, t = 2f, halftone = true)
    }
    ThemeMode.DARK -> AboutLook(
        kicker = "About",
        tagline = "Songs for the long nights.",
        quote = "\u201CMusic is the medicine of a broken heart.\u201D \uD83D\uDC94",
        author = "LEIGH HUNT",
        accent = Em.Red,
        accent2 = Em.Blood,
        upperTitle = false,
        mascotAt = 0.32f to 0.52f,
    ) {
        drawRect(Brush.verticalGradient(listOf(Em.Night, Em.Black)))
        drawEmoScene(Offset(size.width * 0.76f, size.height * 0.34f), size.height * 0.2f, skyline = true, petals = 12)
    }
    ThemeMode.LIGHT -> AboutLook(
        kicker = "About",
        tagline = "Quiet music for a calm mind.",
        quote = "\u201CWhere words fail, music speaks.\u201D",
        author = "HANS CHRISTIAN ANDERSEN",
        accent = Zn.Sakura,
        accent2 = Zn.Bark,
        upperTitle = false,
        mascotAt = 0.3f to 0.55f,
    ) {
        drawRect(Zn.Paper)
        drawZenScene(Offset(size.width * 0.74f, size.height * 0.36f), size.height * 0.17f, petals = 10)
    }
    ThemeMode.JARVIS -> AboutLook(
        kicker = "[ SYSTEM INFO ]",
        tagline = "All systems playing.",
        quote = "\u201CMusic is the electrical soil in which the spirit lives, thinks and invents.\u201D",
        author = "LUDWIG VAN BEETHOVEN",
        accent = Color(0xFFFF3030),
        accent2 = Color(0xFFFF8A3D),
        upperTitle = true,
        mascotAt = 0.5f to 0.5f,
    ) { drawJarvisReactor(Color(0xFFFF3030), Color(0xFFFF8A3D)) }
    ThemeMode.REGGAE -> AboutLook(
        kicker = "About",
        tagline = "One love. One player.",
        quote = "\u201CMusic is the universal language of mankind.\u201D",
        author = "HENRY WADSWORTH LONGFELLOW",
        accent = Rg.Yellow,
        accent2 = Rg.Green,
        upperTitle = false,
        mascotAt = 0.5f to 0.56f,
    ) { drawReggaeScene(Offset(size.width * 0.5f, size.height * 0.62f), size.width * 0.62f) }
    ThemeMode.NEON -> AboutLook(
        kicker = "ABOUT",
        tagline = "Turn it up. Light it up.",
        quote = "\u201CMusic gives a soul to the universe, wings to the mind, flight to the imagination.\u201D",
        author = "PLATO",
        accent = Nn.Cyan,
        accent2 = Nn.Magenta,
        upperTitle = true,
        mascotAt = 0.5f to 0.5f,
    ) {
        drawRect(Brush.verticalGradient(listOf(Nn.Night, Nn.Dusk)))
        drawNeonScene(size.width * 0.5f, size.height * 0.74f, size.height * 0.36f, t = 0f, stars = 40)
    }
}

/** JARVIS banner: a dark HUD with arc-reactor rings and tick marks round the mascot. */
private fun DrawScope.drawJarvisReactor(red: Color, amber: Color) {
    drawRect(Color(0xFF080808))
    drawDotGrid(Color.White, 14.dp.toPx(), 0.6.dp.toPx(), 0.08f)
    val c = Offset(size.width / 2f, size.height / 2f)
    val r = size.height * 0.42f
    drawCircle(Brush.radialGradient(listOf(red.copy(alpha = 0.22f), Color.Transparent), c, r * 1.4f), r * 1.4f, c)
    val w = 1.5.dp.toPx()
    drawCircle(red.copy(alpha = 0.35f), r, c, style = Stroke(w))
    drawCircle(red.copy(alpha = 0.18f), r * 0.8f, c, style = Stroke(w))
    val box = Size(r * 2.2f, r * 2.2f)
    val tl = Offset(c.x - box.width / 2f, c.y - box.height / 2f)
    for (k in 0 until 3) drawArc(red, -80f + k * 120f, 70f, false, tl, box, style = Stroke(3.dp.toPx()))
    drawArc(amber, 140f, 40f, false, tl, box, style = Stroke(3.dp.toPx()), alpha = 0.8f)
    for (i in 0 until 60) {
        val a = Math.toRadians(i * 6.0)
        val inner = r * (if (i % 5 == 0) 1.22f else 1.27f)
        val outer = r * 1.32f
        drawLine(
            red.copy(alpha = if (i % 5 == 0) 0.8f else 0.35f),
            Offset(c.x + (inner * Math.cos(a)).toFloat(), c.y + (inner * Math.sin(a)).toFloat()),
            Offset(c.x + (outer * Math.cos(a)).toFloat(), c.y + (outer * Math.sin(a)).toFloat()),
            strokeWidth = 1.dp.toPx(),
        )
    }
}

@Composable
private fun AboutMascot(mode: ThemeMode, modifier: Modifier) {
    val s = 78.dp
    when (mode) {
        ThemeMode.JARVIS -> DancingRobot(
            RobotColors(body = Color(0xFF2A2A2E), panel = Color.Black, outline = Color(0xFFA0A0A0), eye = Color(0xFFFF3030), light = Color(0xFFFF3030)),
            modifier,
            size = s,
            reactive = false,
        )
        ThemeMode.DARK -> Mascot(modifier, size = s, reactive = false) { emoCrowMascot(it, Em.Red) }
        ThemeMode.LIGHT -> Mascot(modifier, size = s, reactive = false) { zenDarumaMascot(it, Zn.Sakura, Zn.Ink) }
        ThemeMode.REGGAE -> Mascot(modifier, size = s, reactive = false) { reggaeDrumMascot(it, Rg.tri) }
        ThemeMode.NOTHING_DARK -> Mascot(modifier, size = s, reactive = false) { nothingDotBotMascot(it, Nd.White, Nd.Red, Nd.Card) }
        ThemeMode.NOTHING_LIGHT -> Mascot(modifier, size = s, reactive = false) { nothingDotBotMascot(it, Nl.Ink, Nl.Red, Nl.Card) }
        ThemeMode.NEON -> Mascot(modifier, size = s, reactive = false) { neonCassetteMascot(it) }
    }
}

/** About CentiMusic, dressed in the current theme. */
@Composable
internal fun ThemedAboutDialog(mode: ThemeMode, onDismiss: () -> Unit) {
    Dialog(onDismissRequest = onDismiss) { ThemedAboutCard(mode, onDismiss) }
}

/** The card itself (separate so screenshot tests can render it without a dialog window). */
@Composable
internal fun ThemedAboutCard(mode: ThemeMode, onDismiss: () -> Unit, modifier: Modifier = Modifier) {
    val colors = NmTheme.colors
    val type = NmTheme.type
    val look = aboutLook(mode)
    val shape = RoundedCornerShape(if (mode == ThemeMode.NOTHING_DARK || mode == ThemeMode.NOTHING_LIGHT) 28.dp else 24.dp)
    val frame = when (mode) {
        ThemeMode.NEON -> Modifier.neonBorder(shape, Nn.Magenta, strength = 0.8f)
        ThemeMode.JARVIS, ThemeMode.DARK -> Modifier.border(1.dp, look.accent.copy(alpha = 0.45f), shape)
        else -> Modifier.border(1.dp, colors.divider, shape)
    }
    Column(
        modifier
            .fillMaxWidth()
            .then(frame)
            .clip(shape)
            .background(colors.surface)
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // Banner: the theme's own scene with its mascot.
        Box(Modifier.fillMaxWidth().height(176.dp).clipToBounds()) {
            Canvas(Modifier.fillMaxSize()) { look.scene(this) }
            // Fade into the card so the banner doesn't end on a hard edge.
            Canvas(Modifier.fillMaxSize()) {
                drawRect(Brush.verticalGradient(0.7f to Color.Transparent, 1f to colors.surface))
            }
            Box(Modifier.fillMaxSize()) {
                val (fx, fy) = look.mascotAt
                AboutMascot(
                    mode,
                    Modifier.align(androidx.compose.ui.BiasAlignment(fx * 2f - 1f, fy * 2f - 1f)),
                )
            }
        }
        Column(
            Modifier.padding(horizontal = Spacing.xl).padding(bottom = Spacing.s),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(look.kicker, style = type.dotCaption, color = look.accent, textAlign = TextAlign.Center)
            Spacer(Modifier.height(Spacing.xs))
            Text(
                if (look.upperTitle) "CENTIMUSIC" else "CentiMusic",
                style = type.screenTitle.copy(fontSize = 30.sp, lineHeight = 36.sp),
                color = colors.textPrimary,
                textAlign = TextAlign.Center,
            )
            Text(look.tagline, style = type.bodySmall, color = colors.textSecondary, textAlign = TextAlign.Center)
            Spacer(Modifier.height(Spacing.xs))
            Text(
                "Version ${BuildConfig.VERSION_NAME} (build ${BuildConfig.VERSION_CODE})",
                style = type.dotCaption,
                color = colors.textTertiary,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(Spacing.l))
            AboutRule(mode, look)
            Spacer(Modifier.height(Spacing.l))
            Text(look.quote, style = type.title, color = colors.textPrimary, textAlign = TextAlign.Center)
            Spacer(Modifier.height(Spacing.xs))
            Text("\u2014 ${look.author}", style = type.dotCaption, color = colors.textTertiary, textAlign = TextAlign.Center)
            Spacer(Modifier.height(Spacing.l))
            AboutRule(mode, look)
            Spacer(Modifier.height(Spacing.l))
            Text("DEVELOPED BY", style = type.dotCaption, color = look.accent, textAlign = TextAlign.Center)
            Spacer(Modifier.height(Spacing.xs))
            Text("John Vincent Capitulo", style = type.sectionTitle, color = colors.textPrimary, textAlign = TextAlign.Center)
            Spacer(Modifier.height(Spacing.m))
            TextButton(onClick = onDismiss) {
                Text(if (look.upperTitle) "DONE" else "Done", style = type.title, color = look.accent)
            }
        }
    }
}

/** A divider in the theme's manner: dots, a tricolour, a neon gradient or a plain hairline. */
@Composable
private fun AboutRule(mode: ThemeMode, look: AboutLook) {
    val colors = NmTheme.colors
    when (mode) {
        ThemeMode.NOTHING_DARK, ThemeMode.NOTHING_LIGHT -> Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            repeat(9) { i ->
                Box(Modifier.size(4.dp).clip(RoundedCornerShape(50)).background(if (i == 4) look.accent else colors.textTertiary))
            }
        }
        ThemeMode.REGGAE -> Canvas(Modifier.width(160.dp).height(3.dp)) {
            drawRoundRect(tricolor(endX = size.width), cornerRadius = androidx.compose.ui.geometry.CornerRadius(size.height))
        }
        ThemeMode.NEON, ThemeMode.JARVIS, ThemeMode.DARK -> Canvas(Modifier.width(180.dp).height(2.dp)) {
            drawRect(Brush.horizontalGradient(listOf(Color.Transparent, look.accent, look.accent2, Color.Transparent)))
        }
        ThemeMode.LIGHT -> Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.width(56.dp).height(1.dp).background(colors.divider))
            Box(Modifier.padding(horizontal = 8.dp).size(6.dp).clip(RoundedCornerShape(50)).background(look.accent))
            Box(Modifier.width(56.dp).height(1.dp).background(colors.divider))
        }
    }
}
