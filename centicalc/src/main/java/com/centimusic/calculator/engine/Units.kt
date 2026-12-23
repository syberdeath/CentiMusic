package com.centimusic.calculator.engine

/** A unit, as a multiple of its group's base unit: base = value × [factor] + [offset]. */
data class MeasureUnit(val name: String, val symbol: String, val factor: Double, val offset: Double = 0.0)

enum class UnitGroup(val label: String, val units: List<MeasureUnit>) {
    LENGTH(
        "Length",
        listOf(
            MeasureUnit("Millimetres", "mm", 0.001), MeasureUnit("Centimetres", "cm", 0.01), MeasureUnit("Metres", "m", 1.0),
            MeasureUnit("Kilometres", "km", 1000.0), MeasureUnit("Inches", "in", 0.0254), MeasureUnit("Feet", "ft", 0.3048),
            MeasureUnit("Yards", "yd", 0.9144), MeasureUnit("Miles", "mi", 1609.344), MeasureUnit("Nautical miles", "nmi", 1852.0),
        ),
    ),
    WEIGHT(
        "Weight",
        listOf(
            MeasureUnit("Milligrams", "mg", 1e-6), MeasureUnit("Grams", "g", 0.001), MeasureUnit("Kilograms", "kg", 1.0),
            MeasureUnit("Tonnes", "t", 1000.0), MeasureUnit("Ounces", "oz", 0.028349523125), MeasureUnit("Pounds", "lb", 0.45359237),
            MeasureUnit("Stones", "st", 6.35029318),
        ),
    ),
    TEMPERATURE(
        "Temperature",
        listOf(
            MeasureUnit("Celsius", "°C", 1.0, 273.15), MeasureUnit("Fahrenheit", "°F", 5.0 / 9, 459.67 * 5 / 9), MeasureUnit("Kelvin", "K", 1.0),
        ),
    ),
    VOLUME(
        "Volume",
        listOf(
            MeasureUnit("Millilitres", "ml", 0.001), MeasureUnit("Litres", "L", 1.0), MeasureUnit("Cubic metres", "m³", 1000.0),
            MeasureUnit("Teaspoons (US)", "tsp", 0.00492892159375), MeasureUnit("Tablespoons (US)", "tbsp", 0.01478676478125),
            MeasureUnit("Cups (US)", "cup", 0.2365882365), MeasureUnit("Fluid ounces (US)", "fl oz", 0.0295735295625),
            MeasureUnit("Pints (US)", "pt", 0.473176473), MeasureUnit("Gallons (US)", "gal", 3.785411784), MeasureUnit("Gallons (UK)", "gal UK", 4.54609),
        ),
    ),
    AREA(
        "Area",
        listOf(
            MeasureUnit("Square centimetres", "cm²", 0.0001), MeasureUnit("Square metres", "m²", 1.0), MeasureUnit("Hectares", "ha", 10_000.0),
            MeasureUnit("Square kilometres", "km²", 1e6), MeasureUnit("Square feet", "ft²", 0.09290304), MeasureUnit("Acres", "ac", 4046.8564224),
            MeasureUnit("Square miles", "mi²", 2_589_988.110336),
        ),
    ),
    SPEED(
        "Speed",
        listOf(
            MeasureUnit("Metres per second", "m/s", 1.0), MeasureUnit("Kilometres per hour", "km/h", 1 / 3.6), MeasureUnit("Miles per hour", "mph", 0.44704),
            MeasureUnit("Knots", "kn", 1852.0 / 3600), MeasureUnit("Feet per second", "ft/s", 0.3048),
        ),
    ),
    TIME(
        "Time",
        listOf(
            MeasureUnit("Milliseconds", "ms", 0.001), MeasureUnit("Seconds", "s", 1.0), MeasureUnit("Minutes", "min", 60.0), MeasureUnit("Hours", "h", 3600.0),
            MeasureUnit("Days", "d", 86_400.0), MeasureUnit("Weeks", "wk", 604_800.0), MeasureUnit("Years (365 days)", "yr", 31_536_000.0),
        ),
    ),
    DATA(
        "Data",
        listOf(
            MeasureUnit("Bytes", "B", 1.0), MeasureUnit("Kilobytes", "KB", 1e3), MeasureUnit("Megabytes", "MB", 1e6), MeasureUnit("Gigabytes", "GB", 1e9),
            MeasureUnit("Terabytes", "TB", 1e12), MeasureUnit("Mebibytes", "MiB", 1048576.0), MeasureUnit("Gibibytes", "GiB", 1073741824.0),
            MeasureUnit("Megabits", "Mbit", 125_000.0), MeasureUnit("Gigabits", "Gbit", 1.25e8),
        ),
    ),
    ENERGY(
        "Energy",
        listOf(
            MeasureUnit("Joules", "J", 1.0), MeasureUnit("Kilojoules", "kJ", 1000.0), MeasureUnit("Calories", "cal", 4.184),
            MeasureUnit("Kilocalories", "kcal", 4184.0), MeasureUnit("Watt-hours", "Wh", 3600.0), MeasureUnit("Kilowatt-hours", "kWh", 3.6e6),
        ),
    ),
    PRESSURE(
        "Pressure",
        listOf(
            MeasureUnit("Pascals", "Pa", 1.0), MeasureUnit("Kilopascals", "kPa", 1000.0), MeasureUnit("Bar", "bar", 100_000.0),
            MeasureUnit("PSI", "psi", 6894.757293168), MeasureUnit("Atmospheres", "atm", 101_325.0), MeasureUnit("mmHg", "mmHg", 133.322387415),
        ),
    ),
    ;

    fun convert(value: Double, from: Int, to: Int): Double {
        if (from == to) return value
        val a = units[from]
        val b = units[to]
        return (value * a.factor + a.offset - b.offset) / b.factor
    }
}

/** What's being typed into the converter. Plain digits, so the rules are few and testable. */
object Entry {
    private const val MAX = 15

    fun digit(text: String, d: Char): String = when {
        text.count { it.isDigit() } >= MAX -> text
        text == "0" -> "$d"
        text == "-0" -> "-$d"
        else -> text + d
    }

    fun dot(text: String): String = when {
        '.' in text -> text
        text.isEmpty() || text == "-" -> text + "0."
        else -> "$text."
    }

    fun delete(text: String): String = text.dropLast(1).let { if (it == "-") "" else it }

    fun negate(text: String): String = if (text.startsWith("-")) text.drop(1) else "-$text"

    /** As typed, with thousands separators: a dot or zeros just typed stay visible. */
    fun shown(text: String): String = when (text) {
        "" -> "0"
        "-" -> "−"
        else -> NumberFormat.display(text)
    }

    fun value(text: String): Double = text.toDoubleOrNull() ?: 0.0
}
