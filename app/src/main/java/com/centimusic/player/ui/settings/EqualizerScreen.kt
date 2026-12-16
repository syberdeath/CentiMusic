package com.centimusic.player.ui.settings

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.centimusic.player.data.preferences.EqPreset
import com.centimusic.player.data.preferences.EqualizerSettings
import com.centimusic.player.data.preferences.ThemeMode
import com.centimusic.player.navigation.LocalChromePadding
import com.centimusic.player.navigation.LocalNavigator
import com.centimusic.player.ui.appViewModel
import com.centimusic.player.ui.components.TopBar
import com.centimusic.player.ui.components.rememberHaptics
import com.centimusic.player.ui.theme.NmTheme
import com.centimusic.player.ui.theme.Spacing
import com.centimusic.player.ui.themes.Em
import com.centimusic.player.ui.themes.EmoChip
import com.centimusic.player.ui.themes.drawCastle
import com.centimusic.player.ui.themes.drawCrow
import com.centimusic.player.ui.themes.drawPineForest
import com.centimusic.player.ui.themes.drawSmoke
import com.centimusic.player.ui.themes.emoCard
import com.centimusic.player.ui.themes.emoGlowBorder
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * The equalizer: five bands, presets, bass boost and virtualizer. Settings are saved and the
 * playback service applies them to the player's own audio session, so they shape CentiMusic's
 * sound on any output. In the Dark theme it takes the Emo look: red glowing sliders and knobs
 * over a smoky gothic skyline.
 */
@Composable
fun EqualizerScreen() {
    val vm = appViewModel { SettingsViewModel(it) }
    val state by vm.state.collectAsStateWithLifecycle()
    val eq = state.prefs.equalizer
    val navigator = LocalNavigator.current
    val haptics = rememberHaptics()
    val colors = NmTheme.colors
    val type = NmTheme.type
    val emo = NmTheme.mode == ThemeMode.DARK
    val accent = colors.accent

    // Sliders and knobs move locally and save when released.
    val gains = remember(eq.gains) { mutableStateListOf<Float>().apply { addAll(eq.gains) } }
    var bass by remember(eq.bassBoost) { mutableFloatStateOf(eq.bassBoost) }
    var virt by remember(eq.virtualizer) { mutableFloatStateOf(eq.virtualizer) }
    val dim by animateFloatAsState(if (eq.enabled) 1f else 0.45f, label = "eqDim")

    Box(Modifier.fillMaxSize()) {
        if (emo) {
            Canvas(Modifier.fillMaxSize()) {
                drawRect(Brush.verticalGradient(listOf(Color(0xFF0B0B0B), Color(0xFF120C0D), Em.Black)))
                drawSmoke(22, warmAt = Offset(size.width * 0.5f, size.height * 0.75f))
                drawCrow(Offset(size.width * 0.8f, size.height * 0.12f), size.width * 0.03f, Color.Black, 0.9f)
                drawCastle(size.width * 0.5f, size.height * 0.98f, size.width * 0.28f, Color(0xFF070606), 0.9f)
                drawPineForest(size.height, size.height * 0.1f, Color(0xFF050404), 0.95f)
            }
        }
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(bottom = LocalChromePadding.current + Spacing.xxl),
        ) {
            TopBar(onBack = navigator::back, title = "Equalizer") {
                Box(
                    Modifier
                        .padding(end = Spacing.m)
                        .clip(RoundedCornerShape(50))
                        .clickable(role = Role.Switch) {
                            haptics.tick()
                            vm.setEqualizerEnabled(!eq.enabled)
                        }
                        .semantics {
                            contentDescription = "Equalizer"
                            stateDescription = if (eq.enabled) "On" else "Off"
                        }
                        .padding(Spacing.xs),
                ) { DotSwitch(eq.enabled) }
            }
            Text(
                if (eq.enabled) "Shaping CentiMusic's sound on every output." else "Off. Turn it on to shape the sound.",
                style = type.bodySmall,
                color = colors.textSecondary,
                modifier = Modifier.padding(horizontal = Spacing.gutter),
            )
            Spacer(Modifier.height(Spacing.l))

            // Presets.
            Row(
                Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = Spacing.gutter),
                horizontalArrangement = Arrangement.spacedBy(Spacing.s),
            ) {
                EqPreset.entries.forEach { preset ->
                    val selected = eq.preset == preset
                    val pick = {
                        haptics.tick()
                        vm.setEqualizerPreset(preset)
                        if (!eq.enabled) vm.setEqualizerEnabled(true)
                    }
                    if (emo) {
                        EmoChip(preset.label, selected, pick)
                    } else {
                        Box(
                            Modifier
                                .height(36.dp)
                                .clip(RoundedCornerShape(50))
                                .background(if (selected) accent else colors.surface)
                                .border(1.dp, if (selected) accent else colors.divider, RoundedCornerShape(50))
                                .clickable(role = Role.Button, onClick = pick)
                                .padding(horizontal = 16.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(preset.label, style = type.label, color = if (selected) colors.onAccent else colors.textSecondary)
                        }
                    }
                }
            }
            Spacer(Modifier.height(Spacing.l))

            // The five bands.
            val panel = RoundedCornerShape(20.dp)
            Row(
                Modifier
                    .padding(horizontal = Spacing.l)
                    .fillMaxWidth()
                    .then(if (emo) Modifier.emoGlowBorder(panel, 1.dp, 0.3f).emoCard(panel) else Modifier.clip(panel).background(colors.surface))
                    .padding(vertical = Spacing.l, horizontal = Spacing.s)
                    .alpha(dim),
                horizontalArrangement = Arrangement.SpaceEvenly,
            ) {
                EqualizerSettings.BAND_HZ.forEachIndexed { i, hz ->
                    BandSlider(
                        value = gains.getOrElse(i) { 0f },
                        label = EqualizerSettings.label(hz),
                        emo = emo,
                        onChange = { gains[i] = it },
                        onDone = {
                            haptics.tick()
                            vm.setEqualizerBand(i, gains[i])
                            if (!eq.enabled) vm.setEqualizerEnabled(true)
                        },
                    )
                }
            }
            Spacer(Modifier.height(Spacing.xl))

            // Bass boost and virtualizer.
            Row(Modifier.fillMaxWidth().alpha(dim), horizontalArrangement = Arrangement.SpaceEvenly) {
                Knob("Bass Boost", bass, emo, { bass = it }) {
                    haptics.tick()
                    vm.setBassBoost(bass)
                    if (!eq.enabled && bass > 0f) vm.setEqualizerEnabled(true)
                }
                Knob("Virtualizer", virt, emo, { virt = it }) {
                    haptics.tick()
                    vm.setVirtualizer(virt)
                    if (!eq.enabled && virt > 0f) vm.setEqualizerEnabled(true)
                }
            }
            Spacer(Modifier.height(Spacing.l))
            Text(
                "Some phones limit or skip these effects on certain outputs; playback is never affected.",
                style = type.caption,
                color = colors.textTertiary,
                modifier = Modifier.padding(horizontal = Spacing.gutter),
            )
        }
    }
}

/** A vertical band slider from -12 to +12 dB: drag or tap to set, with the value on top. */
@Composable
private fun BandSlider(value: Float, label: String, emo: Boolean, onChange: (Float) -> Unit, onDone: () -> Unit) {
    val colors = NmTheme.colors
    val type = NmTheme.type
    val change by rememberUpdatedState(onChange)
    val done by rememberUpdatedState(onDone)
    val max = EqualizerSettings.MAX_DB
    val accent = colors.accent
    val trackColor = if (emo) Color(0xFF2A2A2A) else colors.surfaceHigh
    val thumbColor = if (emo) Em.White else colors.textPrimary
    fun fromY(y: Float, h: Float): Float {
        val v = (1f - (y / h).coerceIn(0f, 1f)) * 2f * max - max
        return (v * 2f).roundToInt() / 2f // half-dB steps
    }
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            (if (value > 0f) "+" else "") + (if (value % 1f == 0f) value.toInt().toString() else value.toString()),
            style = type.caption.copy(fontWeight = FontWeight.SemiBold),
            color = if (value != 0f) accent else colors.textTertiary,
        )
        Spacer(Modifier.height(Spacing.xs))
        Canvas(
            Modifier
                .width(40.dp)
                .height(220.dp)
                .semantics {
                    contentDescription = "$label band"
                    stateDescription = "${value} decibels"
                    progressBarRangeInfo = ProgressBarRangeInfo(value, -max..max, steps = 47)
                    setProgress { target ->
                        change(target.coerceIn(-max, max))
                        done()
                        true
                    }
                }
                .pointerInput(Unit) {
                    detectTapGestures { pos ->
                        change(fromY(pos.y, size.height.toFloat()))
                        done()
                    }
                }
                .pointerInput(Unit) {
                    detectVerticalDragGestures(onDragEnd = { done() }, onDragCancel = { done() }) { c, _ ->
                        c.consume()
                        change(fromY(c.position.y, size.height.toFloat()))
                    }
                },
        ) {
            val pad = 10.dp.toPx()
            val h = size.height - pad * 2f
            val cx = size.width / 2f
            val w = 4.dp.toPx()
            fun yOf(v: Float) = pad + (1f - (v + max) / (2f * max)) * h
            drawRoundRect(trackColor, topLeft = Offset(cx - w / 2f, pad), size = Size(w, h), cornerRadius = CornerRadius(w))
            // Zero line.
            drawLine(colors.textTertiary, Offset(cx - 9.dp.toPx(), yOf(0f)), Offset(cx + 9.dp.toPx(), yOf(0f)), strokeWidth = 1.dp.toPx(), alpha = 0.6f)
            val y = yOf(value)
            val top = minOf(y, yOf(0f))
            val bottom = maxOf(y, yOf(0f))
            if (emo) {
                // The red fill glows; the whole slider rises out of the base in deep red.
                drawRoundRect(Em.Red, topLeft = Offset(cx - w * 2f, top), size = Size(w * 4f, bottom - top), cornerRadius = CornerRadius(w * 2f), alpha = 0.18f)
                drawRoundRect(Brush.verticalGradient(listOf(Em.Red, Em.Blood), startY = pad, endY = pad + h), topLeft = Offset(cx - w / 2f, top), size = Size(w, bottom - top), cornerRadius = CornerRadius(w))
                drawCircle(Brush.radialGradient(listOf(Em.Red.copy(alpha = 0.55f), Color.Transparent), center = Offset(cx, y), radius = 18.dp.toPx()), radius = 18.dp.toPx(), center = Offset(cx, y))
                drawCircle(thumbColor, radius = 7.dp.toPx(), center = Offset(cx, y))
                drawCircle(Em.Red, radius = 7.dp.toPx(), center = Offset(cx, y), style = Stroke(2.dp.toPx()))
            } else {
                drawRoundRect(accent, topLeft = Offset(cx - w / 2f, top), size = Size(w, bottom - top), cornerRadius = CornerRadius(w))
                drawCircle(accent, radius = 8.dp.toPx(), center = Offset(cx, y))
                drawCircle(colors.onAccent, radius = 3.dp.toPx(), center = Offset(cx, y))
            }
        }
        Spacer(Modifier.height(Spacing.xs))
        Text(label, style = type.caption, color = colors.textSecondary, maxLines = 1)
    }
}

/** A round knob from 0 to 100 %: drag up/right to raise, down/left to lower. */
@Composable
private fun Knob(label: String, value: Float, emo: Boolean, onChange: (Float) -> Unit, onDone: () -> Unit) {
    val size: Dp = 112.dp
    val colors = NmTheme.colors
    val type = NmTheme.type
    val change by rememberUpdatedState(onChange)
    val done by rememberUpdatedState(onDone)
    val current by rememberUpdatedState(value)
    val accent = colors.accent
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(contentAlignment = Alignment.Center) {
            Canvas(
                Modifier
                    .size(size)
                    .semantics {
                        contentDescription = label
                        stateDescription = "${(value * 100).roundToInt()} percent"
                        progressBarRangeInfo = ProgressBarRangeInfo(value, 0f..1f)
                        setProgress { target ->
                            change(target.coerceIn(0f, 1f))
                            done()
                            true
                        }
                    }
                    .pointerInput(Unit) {
                        detectDragGestures(onDragEnd = { done() }, onDragCancel = { done() }) { c, drag ->
                            c.consume()
                            val delta = (drag.x - drag.y) / (this.size.height * 1.6f)
                            change((current + delta).coerceIn(0f, 1f))
                        }
                    },
            ) {
                val stroke = 6.dp.toPx()
                val r = this.size.minDimension / 2f - stroke * 1.5f
                val c = Offset(this.size.width / 2f, this.size.height / 2f)
                val start = 135f
                val sweep = 270f
                val track = if (emo) Color(0xFF2A2A2A) else colors.surfaceHigh
                val topLeft = Offset(c.x - r, c.y - r)
                val arcSize = Size(r * 2f, r * 2f)
                // Body.
                drawCircle(
                    if (emo) Brush.radialGradient(listOf(Color(0xFF1C1C1C), Color(0xFF0A0A0A)), center = c, radius = r) else Brush.radialGradient(listOf(colors.surface, colors.surface)),
                    radius = r - stroke * 1.4f,
                    center = c,
                )
                drawArc(track, start, sweep, false, topLeft, arcSize, style = Stroke(stroke, cap = StrokeCap.Round))
                if (value > 0f) {
                    if (emo) drawArc(Em.Red, start, sweep * value, false, topLeft, arcSize, alpha = 0.22f, style = Stroke(stroke * 3f, cap = StrokeCap.Round))
                    drawArc(
                        if (emo) Brush.sweepGradient(listOf(Em.Blood, Em.Red, Em.Blood), center = c) else Brush.linearGradient(listOf(accent, accent)),
                        start,
                        sweep * value,
                        false,
                        topLeft,
                        arcSize,
                        style = Stroke(stroke, cap = StrokeCap.Round),
                    )
                }
                // Pointer.
                val a = ((start + sweep * value) * PI / 180f).toFloat()
                val inner = r - stroke * 3.2f
                drawLine(if (emo) Em.White else colors.textPrimary, c + Offset(cos(a), sin(a)) * (inner * 0.45f), c + Offset(cos(a), sin(a)) * inner, strokeWidth = 3.dp.toPx(), cap = StrokeCap.Round)
                // Small level bars in the centre.
                val bars = 5
                val bw = 2.5.dp.toPx()
                for (i in 0 until bars) {
                    val bh = r * (0.12f + 0.22f * sin((i + 1) * 0.9f).let { it * it }) * (0.4f + 0.6f * value)
                    val x = c.x + (i - (bars - 1) / 2f) * bw * 2f
                    drawLine(if (emo) Em.Red else accent, Offset(x, c.y + r * 0.42f), Offset(x, c.y + r * 0.42f - bh), strokeWidth = bw, cap = StrokeCap.Round, alpha = 0.8f)
                }
            }
        }
        Spacer(Modifier.height(Spacing.xs))
        Text(label, style = type.title, color = colors.textPrimary)
        Text("${(value * 100).roundToInt()}%", style = type.caption.copy(fontSize = 12.sp), color = if (value > 0f) accent else colors.textTertiary)
    }
}
