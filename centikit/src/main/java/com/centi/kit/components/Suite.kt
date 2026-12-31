package com.centi.kit.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.draw.drawWithContent
import android.app.ActivityOptions
import android.content.Context
import android.content.Intent
import android.provider.CallLog
import android.provider.ContactsContract
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.centi.kit.theme.DialIcons
import com.centi.kit.theme.NmTheme
import kotlin.math.cos
import kotlin.math.sin

// ---- The suite ----

/** The Centi apps. Each sets [LocalSuiteApp] so the shared header draws its mark. */
enum class SuiteApp(val title: String, val packageName: String) {
    DIAL("CentiDial", SuiteLinks.DIAL),
    CONTACT("CentiContact", SuiteLinks.CONTACT),
    MESSAGE("CentiMessage", SuiteLinks.MESSAGE),
    MUSIC("CentiMusic", SuiteLinks.MUSIC),
    FILES("CentiFiles", SuiteLinks.FILES),
    CALC("CentiCalc", SuiteLinks.CALC),
}

val LocalSuiteApp = staticCompositionLocalOf { SuiteApp.DIAL }

/** The app's mark in red: a dial pad, a person or a message bubble. */
@Composable
fun SuiteMark(app: SuiteApp, modifier: Modifier = Modifier, tint: Color = NmTheme.colors.accent) {
    val icon = when (app) {
        SuiteApp.DIAL -> DialIcons.Dialpad
        SuiteApp.CONTACT -> DialIcons.Person
        SuiteApp.MESSAGE -> DialIcons.Message
        SuiteApp.MUSIC -> DialIcons.Music
        SuiteApp.FILES -> DialIcons.Folder
        SuiteApp.CALC -> DialIcons.Calculator
    }
    Icon(icon, null, tint = tint, modifier = modifier)
}

/** The bottom bar's four places. Each app owns some; the others open the sibling app. */
enum class SuiteTab(val label: String, val icon: ImageVector) {
    DIALER("Dialer", DialIcons.Dialpad),
    RECENTS("Recents", DialIcons.Clock),
    CONTACTS("Contacts", DialIcons.Person),
    MESSAGES("Messages", DialIcons.Message),
    MUSIC("Music", DialIcons.Music),
}

/** Moving between the CentiSuite apps, falling back to the phone's own apps. */
object SuiteLinks {
    const val DIAL = "com.centidial"
    const val CONTACT = "com.centi.contacts"
    const val MESSAGE = "com.centimusic.messages"
    const val MUSIC = "com.centimusic.player"
    const val FILES = "com.centimusic.files"
    const val CALC = "com.centimusic.calculator"

    /** Extra naming the [SuiteTab] to show when a sibling opens this app. */
    const val EXTRA_TAB = "com.centi.suite.TAB"

    fun packageFor(tab: SuiteTab) = when (tab) {
        SuiteTab.DIALER, SuiteTab.RECENTS -> DIAL
        SuiteTab.CONTACTS -> CONTACT
        SuiteTab.MESSAGES -> MESSAGE
        SuiteTab.MUSIC -> MUSIC
    }

    fun isInstalled(context: Context, pkg: String) = context.packageManager.getLaunchIntentForPackage(pkg) != null

    /** Opens [tab] in its app, with a cross-fade so the switch feels like a tab change. */
    fun open(context: Context, tab: SuiteTab) {
        val launch = context.packageManager.getLaunchIntentForPackage(packageFor(tab))?.apply {
            putExtra(EXTRA_TAB, tab.name)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        }
        val fallback = when (tab) {
            SuiteTab.DIALER -> Intent(Intent.ACTION_DIAL)
            SuiteTab.RECENTS -> Intent(Intent.ACTION_VIEW).setType(CallLog.Calls.CONTENT_TYPE)
            SuiteTab.CONTACTS -> Intent(Intent.ACTION_VIEW, ContactsContract.Contacts.CONTENT_URI)
            SuiteTab.MESSAGES -> Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_MESSAGING)
            SuiteTab.MUSIC -> Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_MUSIC)
        }.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        val fade = runCatching {
            ActivityOptions.makeCustomAnimation(context, android.R.anim.fade_in, android.R.anim.fade_out).toBundle()
        }.getOrNull()
        runCatching { context.startActivity(launch ?: fallback, fade) }
            .onFailure { if (launch != null) runCatching { context.startActivity(fallback) } }
    }

    /** The tab a sibling asked for, if any. */
    fun tabFrom(intent: Intent?): SuiteTab? =
        intent?.getStringExtra(EXTRA_TAB)?.let { name -> SuiteTab.entries.firstOrNull { it.name == name } }
}

/**
 * The CentiSuite bottom bar, the same in all three apps: Dialer · Recents · Contacts · Messages.
 * [onLocal] handles the tabs this app owns and returns true; any other tab opens its sibling app.
 */
@Composable
fun SuiteNavBar(
    current: SuiteTab,
    onLocal: (SuiteTab) -> Boolean,
    modifier: Modifier = Modifier,
    badge: (SuiteTab) -> Int = { 0 },
    /** The tabs this app shows; an app can leave out siblings it doesn't link to. */
    tabs: List<SuiteTab> = SuiteTab.entries,
) {
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    Dock(modifier) {
        tabs.forEach { tab ->
            DockItem(
                tab.label,
                selected = tab == current,
                badge = badge(tab),
                onClick = {
                    if (tab != current) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    if (!onLocal(tab)) SuiteLinks.open(context, tab)
                },
            ) { tint -> Icon(tab.icon, null, tint = tint, modifier = Modifier.size(22.dp)) }
        }
    }
}

// ---- Light ----

/**
 * A soft coloured glow around this element, drawn behind it. [corner] null means a pill / circle.
 * Uses a blurred shadow layer, so it falls off smoothly like light rather than a hard ring.
 */
fun Modifier.glow(color: Color, radius: Dp, alpha: Float = 0.6f, corner: Dp? = null): Modifier = drawBehind {
    val c = color.copy(alpha = alpha).toArgb()
    drawIntoCanvas { canvas ->
        val paint = Paint().asFrameworkPaint().apply {
            isAntiAlias = true
            this.color = c
            setShadowLayer(radius.toPx(), 0f, 0f, c)
        }
        val r = corner?.toPx() ?: (size.minDimension / 2f)
        canvas.nativeCanvas.drawRoundRect(0f, 0f, size.width, size.height, r, r, paint)
    }
}

/** The floating action button: a soft-cornered accent tile with a glow ("+" for a new contact, a pen for a message). */
@Composable
fun SuiteFab(icon: ImageVector, contentDescription: String, onClick: () -> Unit, modifier: Modifier = Modifier, size: Dp = 60.dp) {
    val corner = if (size < 60.dp) 18.dp else 20.dp
    val colors = NmTheme.colors
    val shape = androidx.compose.foundation.shape.RoundedCornerShape(corner)
    val touch = remember { MutableInteractionSource() }
    val pressed by touch.collectIsPressedAsState()
    // Sinks under the finger and springs back.
    val press by animateFloatAsState(if (pressed) 0.88f else 1f, spring(dampingRatio = 0.45f, stiffness = 700f), label = "press")
    Box(
        modifier
            .graphicsLayer { scaleX = press; scaleY = press }
            .size(size)
            .glow(colors.accent, if (size < 60.dp) 12.dp else 18.dp, 0.45f, corner = corner)
            .clip(shape)
            .background(Brush.linearGradient(listOf(colors.accent, lerpTo(colors.accent, colors.accentDeep, 0.35f))))
            .clickable(touch, LocalIndication.current, role = Role.Button, onClickLabel = contentDescription, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription, tint = colors.onAccent, modifier = Modifier.size(26.dp))
    }
}

/** The big illuminated call button: a red disc, a glow and a thin deep-red ring around it. */
@Composable
fun GlowCallButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 72.dp,
    icon: ImageVector = DialIcons.Phone,
    contentDescription: String = "Call",
    enabled: Boolean = true,
) {
    val colors = NmTheme.colors
    val pulse = rememberInfiniteTransition(label = "call")
    val breathe by pulse.animateFloat(0.45f, 0.7f, infiniteRepeatable(tween(1600), RepeatMode.Reverse), label = "breathe")
    Box(modifier.size(size + 20.dp), contentAlignment = Alignment.Center) {
        Box(
            Modifier
                .size(size + 14.dp)
                .then(
                    if (colors.scene == com.centi.kit.theme.Scene.REGGAE) {
                        Modifier.border(2.dp, Brush.sweepGradient(listOf(Color(0xFFFF3030), Color(0xFFFFD600), Color(0xFF00C853), Color(0xFFFF3030))), CircleShape)
                    } else if (colors.scene == com.centi.kit.theme.Scene.NEON) {
                        Modifier.border(2.dp, Brush.sweepGradient(listOf(Color(0xFFFF2BD6), Color(0xFF8A5CFF), Color(0xFF21E6FF), Color(0xFFFF2BD6))), CircleShape)
                    } else if (colors.scene == com.centi.kit.theme.Scene.GALAXY) {
                        Modifier.border(2.dp, Brush.sweepGradient(listOf(Color(0xFFB65CFF), Color(0xFF5CC8FF), Color(0xFFFF7AC8), Color(0xFFB65CFF))), CircleShape)
                    } else if (colors.scene == com.centi.kit.theme.Scene.JAZZ) {
                        Modifier.border(1.5.dp, Color(0xFFD4AF37), CircleShape)
                    } else if (moreCallRing(colors.scene) != null) {
                        Modifier.border(2.dp, moreCallRing(colors.scene)!!, CircleShape)
                    } else if (colors.scene == com.centi.kit.theme.Scene.OCEAN) {
                        Modifier.border(1.5.dp, Color(0xFFF2D6A2).copy(alpha = 0.7f), CircleShape)
                    } else if (colors.scene == com.centi.kit.theme.Scene.NOTHING || colors.scene == com.centi.kit.theme.Scene.CAFE) {
                        Modifier.border(1.dp, colors.textPrimary.copy(alpha = 0.35f), CircleShape)
                    } else {
                        Modifier.border(1.dp, colors.accentDeep, CircleShape)
                    },
                ),
        )
        val glowScale = when (colors.scene) {
            com.centi.kit.theme.Scene.ZEN -> 0.45f
            com.centi.kit.theme.Scene.NOTHING -> 0f
            else -> 1f
        }
        Box(
            Modifier
                .size(size)
                .glow(colors.accent, 26.dp, (if (enabled) breathe else 0.15f) * glowScale)
                .clip(CircleShape)
                .background(
                    Brush.radialGradient(
                        listOf(colors.accent, lerpTo(colors.accent, colors.accentDeep, 0.45f)),
                    ),
                )
                .clickable(enabled = enabled, role = Role.Button, onClickLabel = contentDescription, onClick = onClick),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription, tint = colors.onAccent, modifier = Modifier.size(size * 0.4f))
        }
    }
}

/** "CentiDial" in dot-matrix type with a red tagline under it, for the hero of a home screen. */
@Composable
fun SuiteWordmark(name: String, tagline: String, modifier: Modifier = Modifier) {
    val colors = NmTheme.colors
    Column(modifier, horizontalAlignment = Alignment.Start) {
        Text(name, style = NmTheme.type.wordmark, color = colors.textPrimary)
        Spacer(Modifier.height(2.dp))
        Text(tagline, style = NmTheme.type.label, color = colors.accent, textAlign = TextAlign.Start)
    }
}

// ---- Backdrop ----

/**
 * The background behind every screen: the theme's scenery, with its small moving parts over it (see
 * [sceneMotion]). The scenery itself is drawn once and kept; only the moving parts are redrawn.
 * [quiet] fades it where lists and text sit. [moving] = false holds it still.
 */
@Composable
fun SuiteBackdrop(modifier: Modifier = Modifier, intensity: Float = 1f, quiet: Boolean = true, moving: Boolean = true) {
    val colors = NmTheme.colors
    val page = colors.background
    // Scenery stays clear behind the header and steps back where lists and text sit.
    val veil = if (quiet) Modifier.drawWithContent {
        drawContent()
        drawRect(Brush.verticalGradient(0f to page.copy(alpha = 0f), 0.10f to page.copy(alpha = 0f), 0.30f to page.copy(alpha = 0.55f), 1f to page.copy(alpha = 0.55f)))
    } else Modifier
    val time = if (moving) rememberMotionTime() else null
    Box(modifier.fillMaxSize()) {
        Scenery(colors, intensity, still = time == null, Modifier.graphicsLayer { if (time != null) compositingStrategy = CompositingStrategy.Offscreen }.then(veil))
        if (time != null) Canvas(Modifier.fillMaxSize().graphicsLayer()) { sceneMotion(colors, time.floatValue, intensity * 0.75f) }
    }
}

@Composable
private fun Scenery(colors: com.centi.kit.theme.NmColors, intensity: Float, still: Boolean, modifier: Modifier) {
    Canvas(modifier.fillMaxSize()) {
        when (colors.scene) {
            com.centi.kit.theme.Scene.EMO -> { emoScene(intensity); return@Canvas }
            com.centi.kit.theme.Scene.ZEN -> { zenScene(intensity); return@Canvas }
            com.centi.kit.theme.Scene.REGGAE -> { reggaeScene(intensity); return@Canvas }
            com.centi.kit.theme.Scene.NOTHING -> { nothingScene(intensity, colors.textPrimary, colors.background, colors.accent, still); return@Canvas }
            com.centi.kit.theme.Scene.NEON -> { neonScene(intensity); return@Canvas }
            com.centi.kit.theme.Scene.CAFE -> { cafeScene(intensity); return@Canvas }
            com.centi.kit.theme.Scene.GALAXY -> { galaxyScene(intensity); return@Canvas }
            com.centi.kit.theme.Scene.JAZZ -> { jazzScene(intensity); return@Canvas }
            com.centi.kit.theme.Scene.OCEAN -> { oceanScene(intensity); return@Canvas }
            com.centi.kit.theme.Scene.ARCADE, com.centi.kit.theme.Scene.SYNTH, com.centi.kit.theme.Scene.FOREST, com.centi.kit.theme.Scene.WINTER, com.centi.kit.theme.Scene.CASSETTE, com.centi.kit.theme.Scene.ROCK, com.centi.kit.theme.Scene.GRAFFITI, com.centi.kit.theme.Scene.KAWAII, com.centi.kit.theme.Scene.WESTERN, com.centi.kit.theme.Scene.CLASSICAL, com.centi.kit.theme.Scene.CLOVER, com.centi.kit.theme.Scene.WALLPAPER -> { if (!still && colors.scene == com.centi.kit.theme.Scene.WALLPAPER) drawRect(colors.background) else moreScene(colors.scene, intensity); return@Canvas }
            com.centi.kit.theme.Scene.SUITE -> Unit
        }
        drawRect(colors.background)
        if (!colors.isDark) return@Canvas
        val w = size.width
        val h = size.height
        // A deep red bloom in the top-right corner and a fainter one bottom-left.
        drawCircle(
            Brush.radialGradient(listOf(colors.accentDeep.copy(alpha = 0.30f * intensity), Color.Transparent), center = Offset(w, h * 0.08f), radius = w * 0.9f),
            radius = w * 0.9f, center = Offset(w, h * 0.08f),
        )
        drawCircle(
            Brush.radialGradient(listOf(colors.accentDeep.copy(alpha = 0.18f * intensity), Color.Transparent), center = Offset(0f, h * 0.95f), radius = w * 0.8f),
            radius = w * 0.8f, center = Offset(0f, h * 0.95f),
        )
        // Armour plates: charcoal facets with a hairline edge.
        val plate = Path().apply {
            moveTo(w * 0.62f, 0f); lineTo(w, 0f); lineTo(w, h * 0.30f); lineTo(w * 0.88f, h * 0.22f); lineTo(w * 0.80f, h * 0.06f); close()
        }
        drawPath(plate, Brush.linearGradient(listOf(colors.surface.copy(alpha = 0.9f * intensity), colors.background), Offset(w, 0f), Offset(w * 0.6f, h * 0.25f)))
        drawPath(plate, colors.divider.copy(alpha = 0.8f * intensity), style = Stroke(1.dp.toPx()))
        val plate2 = Path().apply {
            moveTo(0f, h * 0.80f); lineTo(w * 0.14f, h * 0.86f); lineTo(w * 0.24f, h); lineTo(0f, h); close()
        }
        drawPath(plate2, colors.surface.copy(alpha = 0.7f * intensity))
        drawPath(plate2, colors.divider.copy(alpha = 0.8f * intensity), style = Stroke(1.dp.toPx()))
        // Red seams, each drawn three times: wide and faint, medium, then a bright core.
        val seams = suiteSeams()
        seam(seams[0], colors.accent, intensity)
        seam(seams[1], colors.accent, intensity * 0.6f)
        seam(seams[2], colors.accent, intensity * 0.8f)
    }
}

/** Where the glowing seams run. */
internal fun DrawScope.suiteSeams(): List<List<Offset>> {
    val w = size.width
    val h = size.height
    return listOf(
        listOf(Offset(w * 0.56f, 0f), Offset(w * 0.78f, h * 0.10f), Offset(w * 0.90f, h * 0.27f), Offset(w, h * 0.34f)),
        listOf(Offset(w * 0.70f, 0f), Offset(w * 0.84f, h * 0.05f), Offset(w, h * 0.06f)),
        listOf(Offset(0f, h * 0.74f), Offset(w * 0.16f, h * 0.82f), Offset(w * 0.30f, h)),
    )
}

private fun DrawScope.seam(points: List<Offset>, color: Color, intensity: Float) {
    val path = Path().apply {
        moveTo(points.first().x, points.first().y)
        points.drop(1).forEach { lineTo(it.x, it.y) }
    }
    listOf(10.dp to 0.06f, 4.dp to 0.18f, 1.4.dp to 0.85f).forEach { (width, a) ->
        drawPath(path, color.copy(alpha = a * intensity), style = Stroke(width.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

/**
 * An arc-reactor-inspired ring: a red bloom, an outer ring, ten coil segments, an inner ring and a
 * bright core. It turns slowly and breathes. Original design.
 */
/** False turns the arc ring's motion off (screenshot tests, reduced motion). */
val LocalArcMotion = staticCompositionLocalOf { true }

@Composable
fun ArcRing(size: Dp, modifier: Modifier = Modifier, animate: Boolean = LocalArcMotion.current) {
    val colors = NmTheme.colors
    val t = rememberInfiniteTransition(label = "arc")
    val spin by t.animateFloat(0f, 360f, infiniteRepeatable(tween(24000, easing = LinearEasing)), label = "spin")
    val breathe by t.animateFloat(0.75f, 1f, infiniteRepeatable(tween(1800), RepeatMode.Reverse), label = "breathe")
    val turn = if (animate) spin else 0f
    val glow = if (animate) breathe else 0.9f
    Canvas(modifier.size(size)) {
        val c = center
        val r = this.size.minDimension / 2f
        drawCircle(Brush.radialGradient(listOf(colors.accent.copy(alpha = 0.35f * glow), Color.Transparent), c, r), r, c)
        drawCircle(colors.accentDeep, r * 0.80f, c, style = Stroke(r * 0.035f))
        drawCircle(colors.accent.copy(alpha = 0.45f), r * 0.70f, c, style = Stroke(r * 0.012f))
        rotate(turn, c) {
            for (k in 0 until 10) {
                rotate(k * 36f, c) {
                    drawRoundRect(
                        colors.accent.copy(alpha = 0.85f * glow),
                        topLeft = Offset(c.x - r * 0.09f, c.y - r * 0.64f),
                        size = Size(r * 0.18f, r * 0.17f),
                        cornerRadius = CornerRadius(r * 0.03f),
                    )
                }
            }
        }
        drawCircle(colors.accent.copy(alpha = 0.7f), r * 0.40f, c, style = Stroke(r * 0.025f))
        rotate(-turn * 2f, c) {
            for (k in 0 until 24) {
                val a = Math.toRadians(k * 15.0)
                drawCircle(colors.accent.copy(alpha = 0.6f), r * 0.012f, Offset(c.x + r * 0.33f * cos(a).toFloat(), c.y + r * 0.33f * sin(a).toFloat()))
            }
        }
        drawCircle(
            Brush.radialGradient(listOf(Color.White.copy(alpha = 0.95f * glow), colors.accent, colors.accent.copy(alpha = 0f)), c, r * 0.26f),
            r * 0.26f, c,
        )
    }
}

/** Seconds since this appeared, slowed for a page that is read rather than answered. */
@Composable
fun rememberSceneTime(animate: Boolean = LocalArcMotion.current): androidx.compose.runtime.MutableFloatState {
    val time = androidx.compose.runtime.remember { androidx.compose.runtime.mutableFloatStateOf(1.3f) }
    androidx.compose.runtime.LaunchedEffect(animate) {
        if (!animate) return@LaunchedEffect
        var last = androidx.compose.runtime.withFrameNanos { it }
        while (true) androidx.compose.runtime.withFrameNanos { now ->
            time.floatValue += (now - last) / 1_000_000_000f * 0.35f
            last = now
        }
    }
    return time
}

private fun lerpTo(a: Color, b: Color, f: Float) = androidx.compose.ui.graphics.lerp(a, b, f)

/** Room to leave under scrolling content for the bottom bar and the system navigation bar. */
val SuiteDockClearance: Dp
    @Composable get() = 96.dp + WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
