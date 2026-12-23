package com.centimusic.calculator.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.centi.kit.components.ChoiceDialog
import com.centi.kit.components.FilterPills
import com.centi.kit.components.NmIconButton
import com.centi.kit.components.mechanicalBorder
import com.centi.kit.theme.DialIcons
import com.centi.kit.theme.NmTheme
import com.centi.kit.theme.Spacing
import com.centimusic.calculator.engine.Entry
import com.centimusic.calculator.engine.NumberFormat
import com.centimusic.calculator.engine.UnitGroup

/** Units: pick a kind, type on the keypad, read the answer below. Everything is remembered. */
@Composable
fun ConverterPage(vm: CalcViewModel, landscape: Boolean) {
    val context = LocalContext.current
    var group by remember { mutableStateOf(UnitGroup.entries.find { it.name == vm.saved("group", "") } ?: UnitGroup.LENGTH) }
    fun pair(g: UnitGroup): Pair<Int, Int> {
        val saved = vm.saved("units_${g.name}", "").split(',').mapNotNull { it.toIntOrNull() }.filter { it in g.units.indices }
        if (saved.size == 2) return saved[0] to saved[1]
        fun at(symbol: String) = g.units.indexOfFirst { it.symbol == symbol }
        return when (g) {
            UnitGroup.LENGTH -> at("km") to at("mi")
            UnitGroup.WEIGHT -> at("kg") to at("lb")
            UnitGroup.TEMPERATURE -> at("°C") to at("°F")
            UnitGroup.VOLUME -> at("L") to at("gal")
            UnitGroup.AREA -> at("m²") to at("ft²")
            UnitGroup.SPEED -> at("km/h") to at("mph")
            UnitGroup.TIME -> at("h") to at("min")
            UnitGroup.DATA -> at("GB") to at("MB")
            UnitGroup.ENERGY -> at("kcal") to at("kJ")
            UnitGroup.PRESSURE -> at("bar") to at("psi")
        }
    }
    var units by remember(group) { mutableStateOf(pair(group)) }
    var text by remember { mutableStateOf(vm.saved("amount", "1")) }
    var picking by remember { mutableIntStateOf(0) }
    var turns by remember { mutableIntStateOf(0) }
    fun set(value: String) { text = value; vm.save("amount", value) }
    fun setUnits(from: Int, to: Int) { units = from to to; vm.save("units_${group.name}", "$from,$to") }

    val result = group.convert(Entry.value(text), units.first, units.second)
    val shown = NumberFormat.short(result)

    val cards: @Composable (Modifier) -> Unit = { m ->
        Box(m) {
            Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
                UnitCard(group.units[units.first].name, group.units[units.first].symbol, Entry.shown(text), true, Modifier.weight(1f), onPick = { picking = 1 })
                UnitCard(
                    group.units[units.second].name, group.units[units.second].symbol, shown, false, Modifier.weight(1f), onPick = { picking = 2 },
                ) {
                    NmIconButton(CalcIcons.Copy, "Copy result", { context.copyNumber(shown) }, iconSize = 20.dp, tint = NmTheme.colors.textSecondary)
                    NmIconButton(DialIcons.Calculator, "Use in calculator", { vm.use(NumberFormat.format(result)) }, iconSize = 20.dp, tint = NmTheme.colors.textSecondary)
                }
            }
            // Swap sits on the seam between the two.
            val turn by animateFloatAsState(turns * 180f, label = "swap")
            val c = NmTheme.colors
            Box(
                Modifier.align(Alignment.Center).size(48.dp).clip(CircleShape).background(c.accent)
                    .clickable(role = Role.Button, onClickLabel = "Swap units") { turns++; setUnits(units.second, units.first) },
                contentAlignment = Alignment.Center,
            ) { Icon(DialIcons.Swap, "Swap units", tint = c.onAccent, modifier = Modifier.size(22.dp).rotate(turn)) }
        }
    }
    fun digit(d: Char) = Pad("$d", KeyRole.DIGIT) { set(Entry.digit(text, d)) }
    val keys = listOf(
        listOf(digit('7'), digit('8'), digit('9'), Pad("", KeyRole.FUNCTION, "Delete, hold to clear", icon = DialIcons.Backspace, onHold = { set("") }) { set(Entry.delete(text)) }),
        listOf(digit('4'), digit('5'), digit('6'), Pad("AC", KeyRole.FUNCTION, "Clear") { set("") }),
        listOf(digit('1'), digit('2'), digit('3'), Pad("+/−", KeyRole.FUNCTION, "Change sign") { set(Entry.negate(text)) }),
        listOf(
            digit('0'), Pad("00", KeyRole.DIGIT, "Double zero") { set(Entry.digit(Entry.digit(text, '0'), '0')) },
            Pad(".", KeyRole.DIGIT, "Decimal point") { set(Entry.dot(text)) },
            Pad("Copy", KeyRole.EQUALS, "Copy result") { context.copyNumber(shown) },
        ),
    )

    Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom))) {
        FilterPills(UnitGroup.entries, group, { it.label }, { group = it; vm.save("group", it.name) })
        BoxWithConstraints(
            Modifier.fillMaxSize().padding(start = Spacing.l, end = Spacing.l, bottom = Spacing.m, top = Spacing.xs),
            contentAlignment = Alignment.TopCenter,
        ) {
            val gap = if (maxHeight < 480.dp) 6.dp else 10.dp
            if (landscape) {
                val key = (maxHeight - gap * 3) / 4
                Row(Modifier.fillMaxSize().widthIn(max = 1100.dp), horizontalArrangement = Arrangement.spacedBy(gap * 2)) {
                    cards(Modifier.weight(1f).fillMaxHeight())
                    KeyGrid(keys, key, gap, Modifier.weight(1f))
                }
            } else {
                val width = maxWidth.coerceAtMost(560.dp)
                val key = minOf((width - gap * 3) / 4 * 0.8f, (maxHeight * 0.56f - gap * 3) / 4)
                Column(Modifier.fillMaxSize().widthIn(max = 560.dp)) {
                    cards(Modifier.weight(1f).heightIn(max = 380.dp))
                    Spacer(Modifier.height(Spacing.l))
                    KeyGrid(keys, key, gap)
                }
            }
        }
    }

    if (picking != 0) {
        val current = if (picking == 1) units.first else units.second
        ChoiceDialog(
            if (picking == 1) "Convert from" else "Convert to", group.units.indices.toList(), current,
            { "${group.units[it].name}  (${group.units[it].symbol})" },
            onSelect = {
                // Choosing the other side's unit swaps the two.
                val other = if (picking == 1) units.second else units.first
                if (it == other) setUnits(units.second, units.first) else if (picking == 1) setUnits(it, units.second) else setUnits(units.first, it)
                picking = 0
            },
            onDismiss = { picking = 0 },
        )
    }
}

@Composable
private fun UnitCard(
    name: String, symbol: String, value: String, typing: Boolean, modifier: Modifier, onPick: () -> Unit,
    actions: @Composable () -> Unit = {},
) {
    val c = NmTheme.colors
    val shape = RoundedCornerShape(24.dp)
    BoxWithConstraints(
        modifier.fillMaxWidth().clip(shape).background(c.surface.copy(alpha = 0.94f))
            .then(if (typing) Modifier.border(BorderStroke(1.5.dp, c.accent.copy(alpha = 0.7f)), shape) else Modifier.mechanicalBorder(shape))
            .padding(horizontal = Spacing.l),
    ) {
        val room = maxWidth
        val measurer = rememberTextMeasurer()
        val large = if (maxHeight < 110.dp) 28.sp else 40.sp
        val style = NmTheme.type.number.copy(letterSpacing = 0.sp)
        val density = androidx.compose.ui.platform.LocalDensity.current
        val size = remember(value, room, large, density) {
            val width = with(density) { measurer.measure(value, style.copy(fontSize = large), softWrap = false).size.width.toDp() }
            // The symbol after the number keeps some room.
            large * minOf(1f, (room - 72.dp) / width.coerceAtLeast(1.dp)).coerceAtLeast(0.45f)
        }
        Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.Center) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.weight(1f)) {
                    Row(
                        Modifier.clip(RoundedCornerShape(12.dp)).clickable(role = Role.DropdownList, onClickLabel = "Change unit", onClick = onPick)
                            .heightIn(min = 48.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(name, style = NmTheme.type.title, color = c.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                        Spacer(Modifier.width(Spacing.xs))
                        Icon(CalcIcons.Down, null, tint = c.textSecondary, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(Spacing.s))
                    }
                }
                actions()
            }
            Row(verticalAlignment = Alignment.Bottom) {
                Text(value, style = style.copy(fontSize = size, lineHeight = size * 1.15f), color = c.textPrimary, maxLines = 1, softWrap = false, modifier = Modifier.alignByBaseline())
                Spacer(Modifier.width(Spacing.s))
                Text(symbol, style = NmTheme.type.title, color = c.textSecondary, maxLines = 1, modifier = Modifier.alignByBaseline())
            }
        }
    }
}
