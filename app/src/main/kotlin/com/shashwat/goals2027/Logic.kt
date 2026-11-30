package com.shashwat.goals2027

import android.content.Context
import org.json.JSONArray
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.temporal.ChronoUnit

object Logic {
    val YEAR_START: LocalDate = LocalDate.of(2027, 1, 1)
    val YEAR_END: LocalDate = LocalDate.of(2027, 12, 31)

    fun today(): LocalDate = LocalDate.now()

    fun yearProgress(d: LocalDate = today()): Float {
        if (d.isBefore(YEAR_START)) return 0f
        if (d.isAfter(YEAR_END)) return 1f
        return (ChronoUnit.DAYS.between(YEAR_START, d) + 1) / 365f
    }

    fun dayText(d: LocalDate = today()): String {
        if (d.isBefore(YEAR_START)) {
            return "${ChronoUnit.DAYS.between(d, YEAR_START)} days to go"
        }
        if (d.isAfter(YEAR_END)) return "2027 complete"
        return "Day ${ChronoUnit.DAYS.between(YEAR_START, d) + 1} of 365"
    }

    private fun parseDate(s: String): LocalDate? = try {
        LocalDate.parse(s)
    } catch (e: Exception) {
        null
    }

    fun currentValue(g: Goal): Double =
        g.entries.sortedBy { it.date }.lastOrNull()?.value ?: g.start

    fun streak(g: Goal): Int {
        val set = g.days.toSet()
        var d = today()
        if (d.toString() !in set) d = d.minusDays(1)
        var n = 0
        while (d.toString() in set) {
            n++
            d = d.minusDays(1)
        }
        return n
    }

    fun hitMonths(g: Goal): Int = g.entries.count { it.value >= g.target }

    fun progress(g: Goal): Float {
        val p: Double = when (g.type) {
            GType.NUMBER -> {
                val total = g.start - g.target
                if (total == 0.0) 0.0 else (g.start - currentValue(g)) / total
            }
            GType.COUNTER -> if (g.target <= 0) 0.0 else g.entries.size / g.target
            GType.STREAK -> if (g.target <= 0) 0.0 else streak(g) / g.target
            GType.MONTHLY -> hitMonths(g) / 12.0
            GType.MILESTONES ->
                if (g.milestones.isEmpty()) 0.0 else g.milestones.count { it.done }.toDouble() / g.milestones.size
        }
        return p.toFloat().coerceIn(0f, 1f)
    }

    fun status(g: Goal): Status {
        val t = today()
        if (progress(g) >= 1f) return Status("Done", 3)
        return when (g.type) {
            GType.NUMBER -> {
                if (g.entries.isEmpty()) {
                    Status("Log first weigh-in", 0)
                } else if (t.isBefore(YEAR_START)) {
                    Status("On track", 1)
                } else {
                    val end = parseDate(g.deadline) ?: YEAR_END
                    val total = ChronoUnit.DAYS.between(YEAR_START, end).coerceAtLeast(1)
                    val el = ChronoUnit.DAYS.between(YEAR_START, t).coerceIn(0, total)
                    val expected = g.start + (g.target - g.start) * (el.toDouble() / total)
                    val cur = currentValue(g)
                    val ok = if (g.lowerIsBetter) cur <= expected + 0.5 else cur >= expected - 0.5
                    if (ok) Status("On track", 1) else Status("Behind", 2)
                }
            }
            GType.COUNTER -> {
                if (t.isBefore(YEAR_START)) {
                    Status("Starts Jan 1", 0)
                } else {
                    val expected = g.target * yearProgress(t)
                    if (g.entries.size >= expected - 1) Status("On track", 1) else Status("Behind", 2)
                }
            }
            GType.STREAK -> {
                val s = streak(g)
                if (s > 0) Status("On track", 1)
                else if (g.days.isEmpty()) Status("Start today", 0)
                else Status("Streak broken", 2)
            }
            GType.MONTHLY -> {
                val last = g.entries.sortedBy { it.date }.lastOrNull()
                when {
                    last == null -> Status("Not started", 0)
                    last.value < 0 -> Status("Negative month", 2)
                    last.value >= g.target -> Status("On track", 1)
                    else -> Status("Below target", 2)
                }
            }
            GType.MILESTONES -> {
                val overdue = g.milestones.any { m ->
                    val d = parseDate(m.due)
                    !m.done && d != null && d.isBefore(t)
                }
                if (overdue) Status("Behind", 2) else Status("On track", 1)
            }
        }
    }

    fun detail(g: Goal): String = when (g.type) {
        GType.NUMBER -> "${fmt(currentValue(g))} ${g.unit} now, target ${fmt(g.target)} ${g.unit}"
        GType.COUNTER -> "${g.entries.size} of ${g.target.toInt()}"
        GType.STREAK -> "${streak(g)} day streak, goal ${g.target.toInt()}"
        GType.MONTHLY -> "${hitMonths(g)} of ${g.entries.size} logged months hit ${fmt(g.target)}%"
        GType.MILESTONES -> {
            val next = g.milestones.firstOrNull { !it.done }
            "${g.milestones.count { it.done }} of ${g.milestones.size} done" +
                (if (next != null) ", next: ${next.title}" else "")
        }
    }

    // ---------- weekly check-in ----------

    fun weekKey(d: LocalDate): String = d.with(DayOfWeek.MONDAY).toString()

    /** The week the check-in is due for right now, or null if none is due. */
    fun dueWeekKey(now: LocalDateTime): String? = when (now.dayOfWeek) {
        DayOfWeek.SUNDAY -> if (now.hour >= 18) weekKey(now.toLocalDate()) else null
        DayOfWeek.MONDAY -> weekKey(now.toLocalDate().minusDays(1))
        else -> null
    }

    /** Week key for a check-in the user opens by hand. */
    fun reviewWeekKey(now: LocalDateTime): String = dueWeekKey(now) ?: weekKey(now.toLocalDate())

    fun checkInDue(now: LocalDateTime = LocalDateTime.now()): String? {
        val w = dueWeekKey(now) ?: return null
        return if (Store.reviews.any { it.week == w }) null else w
    }

    fun lockDue(now: LocalDateTime = LocalDateTime.now()): Boolean {
        val w = checkInDue(now) ?: return false
        if (Store.bypassWeek == w) return false
        if (Store.snoozeUsedWeek == w && System.currentTimeMillis() < Store.snoozeUntil) return false
        return true
    }
}

object Quotes {
    private var all: List<Quote> = emptyList()

    fun load(ctx: Context) {
        if (all.isNotEmpty()) return
        val s = ctx.applicationContext.assets.open("quotes.json").bufferedReader().use { it.readText() }
        val arr = JSONArray(s)
        all = (0 until arr.length()).map { i ->
            val o = arr.getJSONObject(i)
            Quote(o.getString("t"), o.getString("a"), o.getString("k") == "r")
        }
    }

    fun get(i: Int): Quote? = all.getOrNull(i)

    fun count(): Int = all.size

    /** Index into the combined quote list for the given date. Sundays use rest quotes. */
    fun indexFor(date: LocalDate): Int {
        if (all.isEmpty()) return 0
        val main = all.indices.filter { !all[it].rest }
        val rest = all.indices.filter { all[it].rest }
        var sundays = 0
        var d = date.withDayOfYear(1)
        while (!d.isAfter(date)) {
            if (d.dayOfWeek == DayOfWeek.SUNDAY) sundays++
            d = d.plusDays(1)
        }
        if (date.dayOfWeek == DayOfWeek.SUNDAY && rest.isNotEmpty()) {
            return rest[Math.floorMod(sundays - 1, rest.size)]
        }
        if (main.isEmpty()) return 0
        val ordinal = date.dayOfYear - sundays - 1
        return main[Math.floorMod(ordinal, main.size)]
    }
}
