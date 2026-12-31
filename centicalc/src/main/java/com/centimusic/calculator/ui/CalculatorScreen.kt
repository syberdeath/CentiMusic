package com.centimusic.calculator.ui

import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.navigationBars
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.centi.kit.components.AppHeader
import com.centi.kit.components.FilterPills
import com.centi.kit.components.NmIconButton
import com.centi.kit.components.SuiteBackdrop
import com.centi.kit.theme.DialIcons
import com.centi.kit.theme.NmTheme
import com.centi.kit.theme.Spacing
import com.centimusic.calculator.engine.CalcState
import com.centimusic.calculator.engine.Calculator
import com.centimusic.calculator.engine.Key
import com.centimusic.calculator.engine.NumberFormat
import com.centimusic.calculator.engine.Tok

fun Context.copyNumber(text: String) {
    getSystemService(ClipboardManager::class.java).setPrimaryClip(ClipData.newPlainText("Result", text))
    // Android 13 and later say so themselves.
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) Toast.makeText(this, "Copied $text", Toast.LENGTH_SHORT).show()
}

fun Context.pastedNumber(): String? =
    getSystemService(ClipboardManager::class.java).primaryClip?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.coerceToText(this)?.toString()?.let(Calculator::parse)

@Composable
fun CalcApp(vm: CalcViewModel) {
    val page by vm.page.collectAsStateWithLifecycle()
    val options by vm.options.collectAsStateWithLifecycle()
    BackHandler(page != Page.CALCULATOR) { vm.open(Page.CALCULATOR) }
    CompositionLocalProvider(LocalHaptics provides options.haptics) {
        Box(Modifier.fillMaxSize().background(NmTheme.colors.background)) {
            // Quiet scenery: the keys are the theme's main character here.
            SuiteBackdrop(intensity = 0.45f, quiet = false)
            AnimatedContent(
                page, label = "page",
                transitionSpec = { fadeIn(tween(200)) togetherWith fadeOut(tween(120)) },
                modifier = Modifier.windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)),
            ) {
                when (it) {
                    Page.CALCULATOR -> MainPage(vm)
                    Page.HISTORY -> HistoryScreen(vm)
                    Page.SETTINGS -> SettingsScreen(vm)
                }
            }
        }
    }
}

@Composable
fun MainPage(vm: CalcViewModel) {
    val options by vm.options.collectAsStateWithLifecycle()
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val landscape = maxWidth > maxHeight
        val small = maxHeight < 700.dp
        val actions: @Composable RowScope.() -> Unit = {
            NmIconButton(DialIcons.Clock, "History", { vm.open(Page.HISTORY) })
            NmIconButton(DialIcons.Settings, "Settings", { vm.open(Page.SETTINGS) })
        }
        val modes: @Composable (Modifier) -> Unit = { m ->
            FilterPills(Mode.entries, options.mode, { it.label }, { mode -> vm.setOptions { it.copy(mode = mode) } }, m)
        }
        Column(Modifier.fillMaxSize()) {
            if (small) {
                // Short screens give the title's room to the keys.
                Row(Modifier.statusBarsPadding().padding(end = Spacing.xs), verticalAlignment = Alignment.CenterVertically) {
                    modes(Modifier.weight(1f))
                    actions()
                }
            } else {
                AppHeader("CentiCalc", options.mode.label, actions = actions)
            }
            val bar = WindowInsets.navigationBars.only(WindowInsetsSides.Bottom)
            // With the modes underneath, the pages no longer touch the system bar.
            Box(Modifier.weight(1f).then(if (small) Modifier else Modifier.consumeWindowInsets(bar))) {
                when (options.mode) {
                    Mode.CONVERT -> ConverterPage(vm, landscape)
                    Mode.TOOLS -> ToolsPage(vm)
                    else -> CalculatorPage(vm, options.mode == Mode.SCIENTIFIC, landscape)
                }
            }
            // The modes sit at the bottom, under the thumb.
            if (!small) modes(Modifier.windowInsetsPadding(bar))
        }
    }
}

@Composable
private fun CalculatorPage(vm: CalcViewModel, scientific: Boolean, landscape: Boolean) {
    val state by vm.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    fun key(label: String, key: Key, role: KeyRole, description: String = label, active: Boolean = false) =
        Pad(label, role, description, active = active) { vm.press(key) }
    fun digit(d: Char) = key("$d", Key.Digit(d), KeyRole.DIGIT)
    fun op(label: String, op: String, description: String) = key(label, Key.Operator(op), KeyRole.OPERATOR, description)

    val basic = listOf(
        listOf(
            key("AC", Key.Clear, KeyRole.FUNCTION, "All clear"), key("+/−", Key.Negate, KeyRole.FUNCTION, "Change sign"),
            key("%", Key.Postfix(Tok.PERCENT), KeyRole.FUNCTION, "Percent"), op("÷", Tok.DIVIDE, "Divide"),
        ),
        listOf(digit('7'), digit('8'), digit('9'), op("×", Tok.TIMES, "Multiply")),
        listOf(digit('4'), digit('5'), digit('6'), op("−", Tok.MINUS, "Minus")),
        listOf(digit('1'), digit('2'), digit('3'), op("+", Tok.PLUS, "Plus")),
        listOf(
            digit('0'), key(".", Key.Dot, KeyRole.DIGIT, "Decimal point"),
            Pad("", KeyRole.DIGIT, "Delete, hold to clear", icon = DialIcons.Backspace, onHold = { vm.press(Key.Clear) }) { vm.press(Key.Backspace) },
            key("=", Key.Equals, KeyRole.EQUALS, "Equals"),
        ),
    )
    val display: @Composable (Modifier) -> Unit = { m ->
        Display(
            state, landscape, m,
            onCopy = { if (state.tokens.isNotEmpty()) context.copyNumber(state.preview ?: state.expression) },
        )
    }
    val memory: @Composable () -> Unit = {
        MemoryRow(
            state, onKey = vm::press,
            onCopy = { if (state.tokens.isNotEmpty()) context.copyNumber(state.preview ?: state.expression) },
            onPaste = {
                val number = context.pastedNumber()
                if (number != null) vm.press(Key.Number(number)) else Toast.makeText(context, "There's no number to paste", Toast.LENGTH_SHORT).show()
            },
        )
    }

    BoxWithConstraints(
        Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom))
            .padding(start = Spacing.l, end = Spacing.l, bottom = Spacing.m),
        contentAlignment = Alignment.TopCenter,
    ) {
        val gap = if (maxHeight < 560.dp) 6.dp else 10.dp
        if (landscape) {
            // Two halves: the sum and the scientific keys, then the digits.
            val h = maxHeight
            Row(Modifier.fillMaxSize().widthIn(max = 1100.dp), horizontalArrangement = Arrangement.spacedBy(gap * 2)) {
                Column(Modifier.weight(1.15f).fillMaxHeight()) {
                    display(Modifier.weight(1f).fillMaxWidth())
                    memory()
                    Spacer(Modifier.height(gap))
                    KeyGrid(scienceRows(state, vm::press, 5), ((h * 0.5f - gap * 2) / 3).coerceAtMost(72.dp), gap)
                }
                KeyGrid(basic, (h - gap * 4) / 5, gap, Modifier.weight(1f))
            }
        } else {
            Column(Modifier.fillMaxSize().widthIn(max = 560.dp)) {
                val width = this@BoxWithConstraints.maxWidth.coerceAtMost(560.dp)
                val cell = (width - gap * 3) / 4
                val science = if (scientific) (cell * 0.52f) else 0.dp
                val wanted = (if (scientific) cell * 0.72f else cell * 0.88f) * 5 + gap * 4 + if (scientific) science * 3 + gap * 3 else 0.dp
                val room = this@BoxWithConstraints.maxHeight - 48.dp - gap - (this@BoxWithConstraints.maxHeight * 0.2f).coerceIn(84.dp, 220.dp)
                val gaps = gap * (if (scientific) 7 else 4)
                val scale = if (wanted > room) (room - gaps) / (wanted - gaps) else 1f
                display(Modifier.weight(1f).fillMaxWidth())
                memory()
                Spacer(Modifier.height(gap))
                if (scientific) {
                    KeyGrid(scienceRows(state, vm::press, 5), science * scale, gap)
                    Spacer(Modifier.height(gap))
                }
                KeyGrid(basic, (if (scientific) cell * 0.72f else cell * 0.88f) * scale, gap)
            }
        }
    }
}

/** The 15 scientific keys; "2nd" swaps most of them for their inverse. */
private fun scienceRows(s: CalcState, press: (Key) -> Unit, columns: Int): List<List<Pad>> {
    val inv = s.inverse
    fun pad(label: String, key: Key, description: String, active: Boolean = false) = Pad(label, KeyRole.SCIENCE, description, active = active) { press(key) }
    fun fn(label: String, token: String, description: String) = pad(label, Key.Function(token), description)
    fun post(label: String, op: String, description: String) = pad(label, Key.Postfix(op), description)
    return listOf(
        pad("2nd", Key.ToggleInverse, "Second functions", active = inv),
        pad(if (s.angle.name == "DEG") "Deg" else "Rad", Key.ToggleAngle, if (s.angle.name == "DEG") "Degrees, change to radians" else "Radians, change to degrees"),
        if (inv) fn("sin⁻¹", "asin(", "Inverse sine") else fn("sin", "sin(", "Sine"),
        if (inv) fn("cos⁻¹", "acos(", "Inverse cosine") else fn("cos", "cos(", "Cosine"),
        if (inv) fn("tan⁻¹", "atan(", "Inverse tangent") else fn("tan", "tan(", "Tangent"),
        if (inv) post("1/x", Tok.RECIPROCAL, "Reciprocal") else pad("xʸ", Key.Operator(Tok.POWER), "Power"),
        if (inv) pad("eˣ", Key.PowerOf(Tok.E), "e to the power") else fn("ln", "ln(", "Natural logarithm"),
        if (inv) pad("10ˣ", Key.PowerOf("10"), "Ten to the power") else fn("log", "log(", "Logarithm"),
        if (inv) fn("∛x", "∛(", "Cube root") else fn("√x", "√(", "Square root"),
        if (inv) post("x³", Tok.CUBE, "Cube") else post("x²", Tok.SQUARE, "Square"),
        pad("(", Key.Open, "Open bracket"),
        pad(")", Key.Close, "Close bracket"),
        pad("π", Key.Constant(Tok.PI), "Pi"),
        pad("e", Key.Constant(Tok.E), "Euler's number"),
        post("x!", Tok.FACTORIAL, "Factorial"),
    ).chunked(columns)
}

/** Memory, copy and paste, as quiet text above the keys. */
@Composable
private fun MemoryRow(state: CalcState, onKey: (Key) -> Unit, onCopy: () -> Unit, onPaste: () -> Unit) {
    val c = NmTheme.colors
    val kept = state.memory != null
    Row(Modifier.fillMaxWidth().height(48.dp), verticalAlignment = Alignment.CenterVertically) {
        @Composable
        fun item(label: String, description: String, enabled: Boolean, key: Key) = Box(
            Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(14.dp)).clickable(enabled = enabled) { onKey(key) }
                .semantics { contentDescription = description },
            contentAlignment = Alignment.Center,
        ) {
            Text(label, style = NmTheme.type.title.copy(fontSize = 15.sp), color = if (enabled) c.textPrimary else c.textTertiary, maxLines = 1)
        }
        item("MC", "Memory clear", kept, Key.MemoryClear)
        item("MR", "Memory recall", kept, Key.MemoryRecall)
        item("M+", "Memory add", state.tokens.isNotEmpty(), Key.MemoryAdd)
        item("M−", "Memory subtract", state.tokens.isNotEmpty(), Key.MemorySubtract)
        NmIconButton(CalcIcons.Copy, "Copy result", onCopy, iconSize = 20.dp, tint = c.textSecondary)
        NmIconButton(CalcIcons.Paste, "Paste number", onPaste, iconSize = 20.dp, tint = c.textSecondary)
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun Display(state: CalcState, landscape: Boolean, modifier: Modifier, onCopy: () -> Unit) {
    val c = NmTheme.colors
    val density = LocalDensity.current
    val shake = remember { Animatable(0f) }
    val reveal = remember { Animatable(1f) }
    LaunchedEffect(state.error) {
        if (state.error != null) for (x in listOf(16f, -13f, 9f, -5f, 0f)) shake.animateTo(x, tween(45))
    }
    LaunchedEffect(state.evaluated, state.previousExpression) {
        if (state.evaluated) {
            reveal.snapTo(0f)
            reveal.animateTo(1f, spring(0.75f, Spring.StiffnessMediumLow))
        }
    }

    BoxWithConstraints(
        modifier.clip(RoundedCornerShape(24.dp)).combinedClickable(onLongClickLabel = "Copy", onLongClick = onCopy, onClick = {}, enabled = state.tokens.isNotEmpty())
            .padding(horizontal = Spacing.xs),
    ) {
        val main = state.expression.ifEmpty { "0" }
        val tall = maxHeight > 130.dp
        val showSum = maxHeight > 90.dp
        // As big as fits: the number shrinks to stay on one line, then scrolls.
        val largest = (maxHeight * (if (tall) 0.44f else 0.5f)).coerceIn(28.dp, if (landscape) 56.dp else 76.dp)
        val measurer = rememberTextMeasurer()
        val style = NmTheme.type.number.copy(letterSpacing = 0.sp)
        val room = maxWidth
        val target = remember(main, largest, room, style, density) {
            with(density) {
                val width = measurer.measure(main, style.copy(fontSize = largest.toSp()), softWrap = false, maxLines = 1).size.width.toDp()
                (largest * minOf(1f, room / width.coerceAtLeast(1.dp))).coerceAtLeast(minOf(largest, 30.dp))
            }
        }
        val size by animateFloatAsState(target.value, spring(stiffness = Spring.StiffnessMediumLow), label = "size")
        val scroll = rememberScrollState()
        LaunchedEffect(main, scroll.maxValue) { scroll.scrollTo(scroll.maxValue) }

        if (state.memory != null) {
            Text(
                "M  ${NumberFormat.short(state.memory)}", style = NmTheme.type.bodySmall, color = c.textSecondary, maxLines = 1,
                modifier = Modifier.align(Alignment.TopStart).padding(top = Spacing.xs),
            )
        }
        Column(Modifier.align(Alignment.BottomEnd).fillMaxWidth(), horizontalAlignment = Alignment.End) {
            if (state.evaluated && state.previousExpression.isNotEmpty() && showSum) {
                Text(
                    state.previousExpression + " =", style = NmTheme.type.title.copy(fontSize = 17.sp), color = c.textSecondary,
                    maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
            }
            val sp = with(density) { size.dp.toSp() }
            Row(
                Modifier.fillMaxWidth().horizontalScroll(scroll)
                    .graphicsLayer {
                        translationX = shake.value.dp.toPx()
                        translationY = (1f - reveal.value) * 24.dp.toPx()
                        alpha = 0.3f + 0.7f * reveal.value.coerceIn(0f, 1f)
                    },
            ) {
                Text(
                    main, style = style.copy(fontSize = sp, lineHeight = sp * 1.12f), maxLines = 1, softWrap = false,
                    color = if (state.tokens.isEmpty()) c.textSecondary else c.textPrimary,
                    // A scrolling row has no width of its own, so short numbers need one to sit on the right.
                    textAlign = TextAlign.End, modifier = Modifier.widthIn(min = room).semantics { if (state.evaluated) liveRegion = LiveRegionMode.Polite },
                )
            }
            val note = state.error?.message ?: state.preview?.let { "= $it" }
            val noteSize = if (tall) 23.sp else 17.sp
            Text(
                note ?: " ", style = NmTheme.type.title.copy(fontSize = noteSize, lineHeight = noteSize * 1.25f),
                color = if (state.error != null) c.accent else c.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis,
                modifier = Modifier.semantics { if (state.error != null) liveRegion = LiveRegionMode.Polite },
            )
        }
    }
}
