package com.centi.kit.look

import androidx.compose.runtime.Immutable

/** Two themes that take turns: [day] from [dayFrom], [night] from [nightFrom] (minutes since midnight). */
@Immutable
data class DayNight(
    val on: Boolean = false,
    val day: ThemeMode = ThemeMode.NOTHING_LIGHT,
    val night: ThemeMode = ThemeMode.NOTHING_DARK,
    val dayFrom: Int = 7 * 60,
    val nightFrom: Int = 19 * 60,
) {
    fun isDay(minute: Int): Boolean =
        if (dayFrom <= nightFrom) minute in dayFrom until nightFrom else minute >= dayFrom || minute < nightFrom

    fun themeAt(minute: Int): ThemeMode = if (isDay(minute)) day else night

    /** How many minutes until the other theme's turn, 1 to 1440. */
    fun untilChange(minute: Int): Int = ((if (isDay(minute)) nightFrom else dayFrom) - minute + DAY - 1).mod(DAY) + 1

    /** [theme] for whichever half of the day it is now. */
    fun with(theme: ThemeMode, minute: Int): DayNight = if (isDay(minute)) copy(day = theme) else copy(night = theme)

    companion object {
        private const val DAY = 24 * 60
        val DAY_TIMES = (5..10).map { it * 60 }
        val NIGHT_TIMES = (16..23).map { it * 60 }
        fun clock(minute: Int) = "%d:%02d".format(java.util.Locale.ROOT, minute / 60, minute % 60)
    }
}
