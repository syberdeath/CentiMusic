package com.centimusic.calculator.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.centi.kit.components.CardDivider
import com.centi.kit.components.FilterPill
import com.centi.kit.components.FilterPills
import com.centi.kit.components.NmIconButton
import com.centi.kit.components.SettingsCard
import com.centi.kit.theme.DialIcons
import com.centi.kit.theme.NmTheme
import com.centi.kit.theme.Spacing
import com.centimusic.calculator.engine.NumberFormat
import com.centimusic.calculator.engine.Tools

private enum class Tool(val label: String) { TIP("Tip & split"), DISCOUNT("Discount"), PERCENT("Percent"), LOAN("Loan") }

/** Small forms for the sums people look up: what's typed is kept for next time. */
@Composable
fun ToolsPage(vm: CalcViewModel) {
    var tool by remember { mutableStateOf(Tool.entries.find { it.name == vm.saved("tool", "") } ?: Tool.TIP) }
    Column(Modifier.fillMaxSize().imePadding()) {
        FilterPills(Tool.entries, tool, { it.label }, { tool = it; vm.save("tool", it.name) })
        Column(
            Modifier.align(Alignment.CenterHorizontally).widthIn(max = 600.dp).verticalScroll(rememberScrollState()).navigationBarsPadding().padding(top = Spacing.s, bottom = Spacing.xxl),
            verticalArrangement = Arrangement.spacedBy(Spacing.l),
        ) {
            when (tool) {
                Tool.TIP -> TipTool(vm)
                Tool.DISCOUNT -> DiscountTool(vm)
                Tool.PERCENT -> PercentTool(vm)
                Tool.LOAN -> LoanTool(vm)
            }
        }
    }
}

private class Field(val text: String, val set: (String) -> Unit) {
    val value: Double get() = text.toDoubleOrNull()?.takeIf { it.isFinite() } ?: 0.0
}

/** A typed number that is remembered under [name]. */
@Composable
private fun rememberField(vm: CalcViewModel, name: String, default: String): Field {
    var text by remember(name) { mutableStateOf(vm.saved(name, default)) }
    return Field(text) { text = it; vm.save(name, it) }
}

@Composable
private fun TipTool(vm: CalcViewModel) {
    val bill = rememberField(vm, "tip_bill", "")
    val percent = rememberField(vm, "tip_percent", "15")
    val people = rememberField(vm, "tip_people", "1")
    val count = people.value.toInt().coerceIn(1, 99)
    val r = Tools.tip(bill.value, percent.value, count)
    Answer(vm, if (count == 1) "To pay" else "Each pays", r.each, listOf("Tip" to NumberFormat.money(r.tip), "Total" to NumberFormat.money(r.total)))
    SettingsCard {
        NumberField("Bill", bill)
        CardDivider()
        NumberField("Tip", percent, "%")
        Presets(listOf("5", "10", "15", "20"), percent)
        CardDivider()
        Stepper("People", count, { people.set("$it") })
    }
}

@Composable
private fun DiscountTool(vm: CalcViewModel) {
    val price = rememberField(vm, "discount_price", "")
    val percent = rememberField(vm, "discount_percent", "20")
    val tax = rememberField(vm, "discount_tax", "0")
    val r = Tools.discount(price.value, percent.value, tax.value)
    Answer(
        vm, "You pay", r.final,
        listOfNotNull("You save" to NumberFormat.money(r.saved), ("Tax" to NumberFormat.money(r.tax)).takeIf { tax.value != 0.0 }),
    )
    SettingsCard {
        NumberField("Price", price)
        CardDivider()
        NumberField("Discount", percent, "%")
        Presets(listOf("10", "20", "30", "50"), percent)
        CardDivider()
        NumberField("Tax", tax, "%")
    }
}

@Composable
private fun PercentTool(vm: CalcViewModel) {
    val a = rememberField(vm, "percent_a", "15")
    val b = rememberField(vm, "percent_b", "200")
    val c = NmTheme.colors
    SettingsCard {
        NumberField("First number", a)
        CardDivider()
        NumberField("Second number", b)
    }
    val x = NumberFormat.short(a.value)
    val y = NumberFormat.short(b.value)
    SettingsCard {
        val rows = listOf(
            "$x% of $y" to NumberFormat.short(Tools.percentOf(a.value, b.value)),
            "$x is this share of $y" to (Tools.share(a.value, b.value)?.let { "${NumberFormat.short(it, 5)}%" } ?: "—"),
            "Change from $x to $y" to (Tools.change(a.value, b.value)?.let { (if (it > 0) "+" else "") + NumberFormat.short(it, 5) + "%" } ?: "—"),
            "$y plus $x%" to NumberFormat.short(b.value + Tools.percentOf(a.value, b.value)),
            "$y minus $x%" to NumberFormat.short(b.value - Tools.percentOf(a.value, b.value)),
        )
        val context = LocalContext.current
        rows.forEachIndexed { i, (label, value) ->
            if (i > 0) CardDivider()
            Row(
                Modifier.fillMaxWidth().clickable(onClickLabel = "Copy", enabled = value != "—") { context.copyNumber(value) }.heightIn(min = 56.dp).padding(horizontal = Spacing.gutter, vertical = Spacing.s),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(label, style = NmTheme.type.body.copy(fontSize = 15.sp), color = c.textSecondary, modifier = Modifier.weight(1f))
                Spacer(Modifier.width(Spacing.m))
                Text(value, style = NmTheme.type.sectionTitle, color = c.textPrimary)
            }
        }
    }
}

@Composable
private fun LoanTool(vm: CalcViewModel) {
    val amount = rememberField(vm, "loan_amount", "")
    val rate = rememberField(vm, "loan_rate", "5")
    val years = rememberField(vm, "loan_years", "5")
    val months = (years.value.coerceIn(0.0, 100.0) * 12).toInt()
    val r = Tools.loan(amount.value, rate.value, months)
    Answer(
        vm, "Every month", r?.monthly ?: 0.0,
        listOf("Interest" to NumberFormat.money(r?.interest ?: 0.0), "In total" to NumberFormat.money(r?.total ?: 0.0)),
    )
    SettingsCard {
        NumberField("Amount", amount)
        CardDivider()
        NumberField("Interest a year", rate, "%")
        CardDivider()
        NumberField("Years", years)
        Presets(listOf("1", "3", "5", "10", "25"), years, "")
    }
}

// ---- Parts --------------------------------------------------------------------------------------

/** The answer, large, with what goes with it underneath. */
@Composable
private fun Answer(vm: CalcViewModel, label: String, value: Double, more: List<Pair<String, String>>) {
    val c = NmTheme.colors
    val context = LocalContext.current
    val shown = NumberFormat.money(value)
    SettingsCard {
        Row(Modifier.padding(start = Spacing.gutter, end = Spacing.s), verticalAlignment = Alignment.CenterVertically) {
            Text(label, style = NmTheme.type.title, color = c.textSecondary, modifier = Modifier.weight(1f))
            NmIconButton(CalcIcons.Copy, "Copy result", { context.copyNumber(shown) }, iconSize = 20.dp, tint = c.textSecondary)
            NmIconButton(DialIcons.Calculator, "Use in calculator", { vm.use(NumberFormat.format(NumberFormat.money(value).replace(",", "").replace("−", "-").toDouble())) }, iconSize = 20.dp, tint = c.textSecondary)
        }
        val size = if (shown.length > 14) 28.sp else if (shown.length > 10) 36.sp else 46.sp
        Text(
            shown, style = NmTheme.type.number.copy(fontSize = size, lineHeight = size * 1.15f, letterSpacing = 0.sp), color = c.textPrimary,
            maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(horizontal = Spacing.gutter),
        )
        Spacer(Modifier.height(Spacing.m))
        Row(Modifier.padding(horizontal = Spacing.gutter).padding(bottom = Spacing.s), horizontalArrangement = Arrangement.spacedBy(Spacing.xxl)) {
            more.forEach { (k, v) ->
                Column(Modifier.weight(1f)) {
                    Text(k, style = NmTheme.type.bodySmall, color = c.textSecondary)
                    Text(v, style = NmTheme.type.title, color = c.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

@Composable
private fun NumberField(label: String, field: Field, unit: String = "") {
    val c = NmTheme.colors
    var value by remember { mutableStateOf(TextFieldValue(field.text, TextRange(field.text.length))) }
    // A preset changed it from outside.
    if (value.text != field.text) value = TextFieldValue(field.text, TextRange(field.text.length))
    Row(Modifier.fillMaxWidth().heightIn(min = 60.dp).padding(horizontal = Spacing.gutter), verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = NmTheme.type.title, color = c.textPrimary)
        Spacer(Modifier.width(Spacing.l))
        BasicTextField(
            value,
            onValueChange = { new ->
                // Some keyboards type a comma for the decimal point.
                val text = new.text.replace(',', '.')
                if (text.length <= 12 && text.count { it == '.' } <= 1 && text.all { it.isDigit() || it == '.' }) {
                    value = new.copy(text = text)
                    field.set(text)
                }
            },
            singleLine = true,
            textStyle = NmTheme.type.sectionTitle.copy(fontSize = 20.sp, lineHeight = 26.sp, color = c.textPrimary, textAlign = TextAlign.End),
            cursorBrush = SolidColor(c.accent),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Next),
            modifier = Modifier.weight(1f).semantics { contentDescription = label },
            decorationBox = { inner ->
                Box(Modifier.heightIn(min = 48.dp), contentAlignment = Alignment.CenterEnd) {
                    if (value.text.isEmpty()) Text("0", style = NmTheme.type.sectionTitle.copy(fontSize = 20.sp), color = c.textTertiary)
                    inner()
                }
            },
        )
        if (unit.isNotEmpty()) Text(" $unit", style = NmTheme.type.sectionTitle, color = c.textSecondary)
    }
}

@Composable
private fun ColumnScope.Presets(options: List<String>, field: Field, unit: String = "%") {
    Row(Modifier.fillMaxWidth().padding(start = Spacing.gutter, end = Spacing.gutter, bottom = Spacing.m), horizontalArrangement = Arrangement.spacedBy(Spacing.s, Alignment.End)) {
        options.forEach { FilterPill("$it$unit", field.text == it, { field.set(it) }) }
    }
}

@Composable
private fun Stepper(label: String, value: Int, onChange: (Int) -> Unit) {
    val c = NmTheme.colors
    Row(Modifier.fillMaxWidth().heightIn(min = 60.dp).padding(start = Spacing.gutter, end = Spacing.s), verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = NmTheme.type.title, color = c.textPrimary, modifier = Modifier.weight(1f))
        NmIconButton(CalcIcons.Minus, "Fewer", { onChange(value - 1) }, enabled = value > 1)
        Box(Modifier.clip(RoundedCornerShape(12.dp)).background(c.surfaceHigh).widthIn(min = 44.dp).heightIn(min = 36.dp), contentAlignment = Alignment.Center) {
            Text("$value", style = NmTheme.type.sectionTitle, color = c.textPrimary)
        }
        NmIconButton(DialIcons.Plus, "More", { onChange(value + 1) }, enabled = value < 99)
    }
}
