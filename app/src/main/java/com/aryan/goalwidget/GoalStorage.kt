package com.aryan.goalwidget

import android.content.Context
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.sign
import kotlin.math.sqrt

data class GoalSnapshot(
    val name: String,
    val target: Float,
    val unit: String,
    val todayIndex: Int,
    val daysLeft: Int,
    val done: Float,
    val needPerDay: Float,
    val pace: Float,
    val streak: Int,
    val oddsPercent: Int?,
    val projected: Float,
    val statusChip: String,
    val isBehind: Boolean,
    val values: FloatArray
)

object GoalStorage {
    private const val PREFS = "gt_bento_prefs"
    const val TOTAL_DAYS = 21
    val START_DATE: LocalDate = LocalDate.of(2026, 12, 15)

    fun todayIndex(): Int {
        val diff = ChronoUnit.DAYS.between(START_DATE, LocalDate.now()).toInt()
        return diff.coerceIn(0, TOTAL_DAYS - 1)
    }

    fun dateLabel(index: Int): String {
        val d = START_DATE.plusDays(index.toLong())
        return d.format(DateTimeFormatter.ofPattern("dd MMM", Locale.ENGLISH)).uppercase(Locale.ENGLISH)
    }

    fun getValues(context: Context): FloatArray {
        val sp = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        return FloatArray(TOTAL_DAYS) { i -> sp.getFloat("day_$i", 0f) }
    }

    fun addValue(context: Context, dayIndex: Int, delta: Float) {
        val idx = dayIndex.coerceIn(0, TOTAL_DAYS - 1)
        val sp = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val cur = sp.getFloat("day_$idx", 0f)
        sp.edit().putFloat("day_$idx", max(0f, cur + delta)).apply()
    }

    fun setValue(context: Context, dayIndex: Int, value: Float) {
        val idx = dayIndex.coerceIn(0, TOTAL_DAYS - 1)
        val sp = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        sp.edit().putFloat("day_$idx", max(0f, value)).apply()
    }

    fun saveConfig(context: Context, name: String, target: Float, unit: String) {
        val sp = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        sp.edit()
            .putString("goal_name", name.ifBlank { "My goal" })
            .putFloat("goal_target", max(1f, target))
            .putString("goal_unit", unit.ifBlank { "units" })
            .apply()
    }

    private fun erf(xIn: Double): Double {
        val s = sign(xIn)
        val x = abs(xIn)
        val t = 1.0 / (1.0 + 0.3275911 * x)
        val y = 1.0 - (((((1.061405429 * t - 1.453152027) * t) + 1.421413741) * t - 0.284496736) * t + 0.254829592) * t * exp(-x * x)
        return s * y
    }

    private fun phi(z: Double): Double = 0.5 * (1.0 + erf(z / sqrt(2.0)))

    fun computeSnapshot(context: Context): GoalSnapshot {
        val sp = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val name = sp.getString("goal_name", "My goal") ?: "My goal"
        val target = max(1f, sp.getFloat("goal_target", 100f))
        val unit = sp.getString("goal_unit", "units") ?: "units"
        val vals = getValues(context)

        val today = todayIndex()
        var done = 0f
        for (i in 0..today) done += vals[i]

        val rem = max(0f, target - done)
        val todayLogged = vals[today] > 0f
        val counted = today + (if (todayLogged) 1 else 0)
        val rate = if (counted > 0) done / counted else 0f
        val fut = TOTAL_DAYS - counted
        val proj = done + rate * fut
        val daysLeft = TOTAL_DAYS - 1 - today
        val need = rem / max(1, fut)

        var streak = 0
        val startStreak = if (todayLogged) today else today - 1
        for (i in startStreak downTo 0) {
            if (vals[i] > 0f) streak++ else break
        }

        var odds: Int? = null
        if (counted >= 3) {
            val mean = done.toDouble() / counted
            var sq = 0.0
            for (i in 0 until counted) {
                val d = vals[i].toDouble() - mean
                sq += d * d
            }
            val sd = sqrt(sq / (counted - 1))
            val rawProb = if (sd == 0.0) {
                if (proj >= target) 0.99 else 0.01
            } else {
                1.0 - phi((target - proj) / (sd * sqrt(max(1, fut).toDouble())))
            }
            odds = (rawProb * 100.0).roundToInt().coerceIn(1, 99)
        }

        val (chip, behind) = when {
            done >= target -> "REACHED" to false
            counted == 0 -> "FRESH START" to false
            proj >= target -> "ON TRACK" to false
            else -> "BEHIND PACE" to true
        }

        return GoalSnapshot(
            name = name,
            target = target,
            unit = unit,
            todayIndex = today,
            daysLeft = daysLeft,
            done = done,
            needPerDay = if (rem == 0f) 0f else need,
            pace = rate,
            streak = streak,
            oddsPercent = odds,
            projected = proj,
            statusChip = chip,
            isBehind = behind,
            values = vals
        )
    }

    fun fmt(v: Float): String {
        val rounded = (v * 10f).roundToInt() / 10f
        return if (rounded % 1f == 0f) rounded.toInt().toString() else rounded.toString()
    }
}
