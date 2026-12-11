package com.shashwat.goals2027

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate

object Store {
    private var prefs: SharedPreferences? = null
    private var loaded = false

    var goals by mutableStateOf<List<Goal>>(emptyList())
        private set
    var reviews by mutableStateOf<List<Review>>(emptyList())
        private set
    var wins by mutableStateOf<List<Win>>(emptyList())
        private set
    var favs by mutableStateOf<Set<Int>>(emptySet())
        private set
    var strict by mutableStateOf(false)
        private set

    var snoozeUntil: Long = 0L
        private set
    var snoozeUsedWeek: String = ""
        private set
    var bypassWeek: String = ""
        private set
    var imported: Set<String> = emptySet()
        private set

    fun init(ctx: Context) {
        if (loaded) return
        val p = ctx.applicationContext.getSharedPreferences("goals2027", Context.MODE_PRIVATE)
        prefs = p
        goals = p.getString("goals", null)?.let { parseGoals(it) } ?: Defaults.goals()
        reviews = p.getString("reviews", null)?.let { parseReviews(it) } ?: emptyList()
        wins = p.getString("wins", null)?.let { parseWins(it) } ?: emptyList()
        favs = p.getString("favs", "")!!.split(",").mapNotNull { it.toIntOrNull() }.toSet()
        strict = p.getBoolean("strict", false)
        snoozeUntil = p.getLong("snoozeUntil", 0L)
        snoozeUsedWeek = p.getString("snoozeUsedWeek", "") ?: ""
        bypassWeek = p.getString("bypassWeek", "") ?: ""
        imported = p.getString("imported", "")!!.split("|").filter { it.isNotBlank() }.toSet()
        addMissingDefaults()
        loaded = true
        save()
    }

    /** Adds goals introduced in later versions to an existing install, without touching existing data. */
    private fun addMissingDefaults() {
        goals = goals.map {
            if (it.id == "casual" && it.title.startsWith("Casual connections (")) it.copy(title = "Casual connections") else it
        }
        for (d in Defaults.goals()) {
            if (d.id != "moments" && d.id != "casual") continue
            if (goals.any { it.id == d.id }) continue
            val after = if (d.id == "casual") "dates" else "meetups"
            val at = goals.indexOfFirst { it.id == after }
            val list = goals.toMutableList()
            list.add(if (at >= 0) at + 1 else list.size, d)
            goals = list
        }
    }

    private fun save() {
        val p = prefs ?: return
        p.edit()
            .putString("goals", goalsToJson(goals))
            .putString("reviews", reviewsToJson(reviews))
            .putString("wins", winsToJson(wins))
            .putString("favs", favs.joinToString(","))
            .putBoolean("strict", strict)
            .putLong("snoozeUntil", snoozeUntil)
            .putString("snoozeUsedWeek", snoozeUsedWeek)
            .putString("bypassWeek", bypassWeek)
            .putString("imported", imported.joinToString("|"))
            .apply()
    }

    private fun today(): String = LocalDate.now().toString()

    // ---------- mutations ----------

    fun updateGoal(id: String, f: (Goal) -> Goal) {
        goals = goals.map { if (it.id == id) f(it) else it }
        save()
    }

    fun addWin(text: String) {
        wins = listOf(Win(today(), text)) + wins
        save()
    }

    fun logNumber(id: String, value: Double) {
        val before = goals.find { it.id == id } ?: return
        updateGoal(id) { it.copy(entries = it.entries + Entry(today(), value)) }
        val after = goals.find { it.id == id } ?: return
        if (Logic.progress(before) < 1f && Logic.progress(after) >= 1f) {
            addWin("${after.emoji} Reached the target for: ${after.title}")
        }
    }

    fun addCount(id: String, n: Int = 1) {
        if (n <= 0) return
        val before = goals.find { it.id == id } ?: return
        val add = List(n) { Entry(today(), 1.0) }
        updateGoal(id) { it.copy(entries = it.entries + add) }
        val after = goals.find { it.id == id } ?: return
        val pb = (Logic.progress(before) * 4).toInt()
        val pa = (Logic.progress(after) * 4).toInt()
        if (pa > pb) {
            addWin("${after.emoji} ${after.title}: ${after.entries.size} of ${after.target.toInt()} (${pa * 25}%)")
        }
    }

    fun removeCount(id: String) {
        updateGoal(id) { g -> if (g.entries.isEmpty()) g else g.copy(entries = g.entries.dropLast(1)) }
    }

    fun markStreakToday(id: String) {
        val t = today()
        val before = goals.find { it.id == id } ?: return
        if (t in before.days) return
        updateGoal(id) { it.copy(days = it.days + t) }
        val after = goals.find { it.id == id } ?: return
        val s = Logic.streak(after)
        if (s in listOf(7, 30, 50, 100, 200, 300, 365)) {
            addWin("${after.emoji} $s-day streak: ${after.title}")
        }
    }

    fun setMonthly(id: String, monthKey: String, pct: Double) {
        val g = goals.find { it.id == id } ?: return
        updateGoal(id) { it.copy(entries = it.entries.filter { e -> e.date != monthKey } + Entry(monthKey, pct)) }
        if (pct >= g.target) {
            addWin("${g.emoji} Hit ${fmt(g.target)}% in $monthKey (${fmt(pct)}%)")
        }
    }

    fun toggleMilestone(id: String, index: Int) {
        val g = goals.find { it.id == id } ?: return
        if (index !in g.milestones.indices) return
        val m = g.milestones[index]
        val nowDone = !m.done
        updateGoal(id) {
            it.copy(milestones = it.milestones.mapIndexed { i, x ->
                if (i == index) x.copy(done = nowDone, doneOn = if (nowDone) today() else "") else x
            })
        }
        if (nowDone) addWin("${g.emoji} Milestone done: ${m.title}")
    }

    fun addMilestone(id: String, title: String, due: String) {
        updateGoal(id) { it.copy(milestones = it.milestones + Milestone(title, due)) }
    }

    fun editGoal(id: String, title: String, target: Double?, deadline: String) {
        updateGoal(id) { g ->
            val newTarget = target ?: g.target
            val notes = mutableListOf<String>()
            if (title != g.title) notes.add("title '${g.title}' -> '$title'")
            if (newTarget != g.target) notes.add("target ${fmt(g.target)} -> ${fmt(newTarget)}")
            if (deadline != g.deadline) notes.add("deadline ${g.deadline} -> $deadline")
            val h = if (notes.isEmpty()) g.history else g.history + "${today()}: ${notes.joinToString(", ")}"
            g.copy(title = title, target = newTarget, deadline = deadline, history = h)
        }
    }

    fun editMilestone(id: String, index: Int, title: String, due: String) {
        updateGoal(id) { g ->
            g.copy(milestones = g.milestones.mapIndexed { i, m ->
                if (i == index) m.copy(title = title, due = due) else m
            })
        }
    }

    fun deleteMilestone(id: String, index: Int) {
        updateGoal(id) { g -> g.copy(milestones = g.milestones.filterIndexed { i, _ -> i != index }) }
    }

    fun moveMilestone(id: String, index: Int, delta: Int) {
        updateGoal(id) { g ->
            val to = index + delta
            if (index !in g.milestones.indices || to !in g.milestones.indices) g
            else {
                val list = g.milestones.toMutableList()
                val m = list.removeAt(index)
                list.add(to, m)
                g.copy(milestones = list)
            }
        }
    }

    /** Set the streak to exactly n days ending today (for example the Duolingo number). */
    fun setStreak(id: String, n: Int) {
        val before = goals.find { it.id == id } ?: return
        val count = n.coerceIn(0, 3650)
        val t = LocalDate.now()
        val days = (0 until count).map { t.minusDays(it.toLong()).toString() }.reversed()
        updateGoal(id) { it.copy(days = days) }
        if (count in listOf(7, 30, 50, 100, 200, 300, 365) && Logic.streak(before) != count) {
            addWin("${before.emoji} $count-day streak: ${before.title}")
        }
    }

    /** Set a counter to exactly n in total. */
    fun setCountTotal(id: String, n: Int) {
        val g = goals.find { it.id == id } ?: return
        val target = n.coerceAtLeast(0)
        val cur = g.entries.size
        if (target > cur) addCount(id, target - cur)
        else if (target < cur) updateGoal(id) { it.copy(entries = it.entries.take(target)) }
    }

    fun markImported(key: String) {
        imported = imported + key
        save()
    }

    fun submitReview(r: Review) {
        reviews = reviews.filter { it.week != r.week } + r
        save()
    }

    fun snooze() {
        val w = Logic.dueWeekKey(java.time.LocalDateTime.now()) ?: return
        snoozeUntil = System.currentTimeMillis() + 2 * 60 * 60 * 1000L
        snoozeUsedWeek = w
        save()
    }

    fun bypass() {
        val w = Logic.dueWeekKey(java.time.LocalDateTime.now()) ?: return
        bypassWeek = w
        save()
    }

    fun toggleFav(i: Int) {
        favs = if (i in favs) favs - i else favs + i
        save()
    }

    fun changeStrict(v: Boolean) {
        strict = v
        save()
    }

    // ---------- json ----------

    private fun goalsToJson(list: List<Goal>): String {
        val arr = JSONArray()
        for (g in list) {
            val o = JSONObject()
            o.put("id", g.id)
            o.put("title", g.title)
            o.put("emoji", g.emoji)
            o.put("type", g.type.name)
            o.put("start", g.start)
            o.put("target", g.target)
            o.put("unit", g.unit)
            o.put("lower", g.lowerIsBetter)
            o.put("deadline", g.deadline)
            o.put("accent", g.accent)
            val e = JSONArray()
            for (x in g.entries) e.put(JSONObject().put("d", x.date).put("v", x.value))
            o.put("entries", e)
            val m = JSONArray()
            for (x in g.milestones) {
                m.put(JSONObject().put("t", x.title).put("due", x.due).put("done", x.done).put("on", x.doneOn))
            }
            o.put("milestones", m)
            val d = JSONArray()
            for (x in g.days) d.put(x)
            o.put("days", d)
            val h = JSONArray()
            for (x in g.history) h.put(x)
            o.put("history", h)
            arr.put(o)
        }
        return arr.toString()
    }

    private fun parseGoals(s: String): List<Goal>? = try {
        val arr = JSONArray(s)
        (0 until arr.length()).map { i ->
            val o = arr.getJSONObject(i)
            val e = o.getJSONArray("entries")
            val m = o.getJSONArray("milestones")
            val d = o.getJSONArray("days")
            val h = o.getJSONArray("history")
            Goal(
                id = o.getString("id"),
                title = o.getString("title"),
                emoji = o.getString("emoji"),
                type = GType.valueOf(o.getString("type")),
                start = o.getDouble("start"),
                target = o.getDouble("target"),
                unit = o.getString("unit"),
                lowerIsBetter = o.getBoolean("lower"),
                deadline = o.getString("deadline"),
                accent = o.getLong("accent"),
                entries = (0 until e.length()).map { j ->
                    val x = e.getJSONObject(j)
                    Entry(x.getString("d"), x.getDouble("v"))
                },
                milestones = (0 until m.length()).map { j ->
                    val x = m.getJSONObject(j)
                    Milestone(x.getString("t"), x.getString("due"), x.getBoolean("done"), x.getString("on"))
                },
                days = (0 until d.length()).map { j -> d.getString(j) },
                history = (0 until h.length()).map { j -> h.getString(j) }
            )
        }
    } catch (ex: Exception) {
        null
    }

    private fun reviewsToJson(list: List<Review>): String {
        val arr = JSONArray()
        for (r in list) {
            arr.put(
                JSONObject().put("week", r.week).put("date", r.date).put("moved", r.moved)
                    .put("didnt", r.didnt).put("fix", r.fix).put("energy", r.energy).put("rest", r.rest)
            )
        }
        return arr.toString()
    }

    private fun parseReviews(s: String): List<Review>? = try {
        val arr = JSONArray(s)
        (0 until arr.length()).map { i ->
            val o = arr.getJSONObject(i)
            Review(
                o.getString("week"), o.getString("date"), o.getString("moved"),
                o.getString("didnt"), o.getString("fix"), o.getInt("energy"), o.getBoolean("rest")
            )
        }
    } catch (ex: Exception) {
        null
    }

    private fun winsToJson(list: List<Win>): String {
        val arr = JSONArray()
        for (w in list) arr.put(JSONObject().put("d", w.date).put("t", w.text))
        return arr.toString()
    }

    private fun parseWins(s: String): List<Win>? = try {
        val arr = JSONArray(s)
        (0 until arr.length()).map { i ->
            val o = arr.getJSONObject(i)
            Win(o.getString("d"), o.getString("t"))
        }
    } catch (ex: Exception) {
        null
    }
}

object Defaults {
    fun goals(): List<Goal> = listOf(
        Goal(
            id = "trading", title = "Trading: at least 3% a month", emoji = "📈",
            type = GType.MONTHLY, target = 3.0, unit = "%", accent = 0xFF3DDC97
        ),
        Goal(
            id = "business", title = "Men's ethnic wear business", emoji = "👔",
            type = GType.MILESTONES, accent = 0xFFF5A524,
            milestones = listOf(
                Milestone("Product and supplier chosen", "2027-02-28"),
                Milestone("Samples ready", "2027-03-31"),
                Milestone("First sale", "2027-04-30"),
                Milestone("Review: continue, scale or pause", "2027-06-30")
            )
        ),
        Goal(
            id = "body", title = "Six-pack (83 to 68 kg)", emoji = "💪",
            type = GType.NUMBER, start = 83.0, target = 68.0, unit = "kg",
            lowerIsBetter = true, deadline = "2027-09-30", accent = 0xFF5B8CFF
        ),
        Goal(
            id = "talk", title = "Real conversations with new women", emoji = "💬",
            type = GType.COUNTER, target = 52.0, accent = 0xFFFF6B9D
        ),
        Goal(
            id = "dates", title = "Dates", emoji = "🥂",
            type = GType.COUNTER, target = 12.0, accent = 0xFFFF6B6B
        ),
        Goal(
            id = "casual", title = "Casual connections", emoji = "💫",
            type = GType.COUNTER, target = 12.0, accent = 0xFFF06292
        ),
        Goal(
            id = "coffee", title = "Coffee or call with someone useful", emoji = "🤝",
            type = GType.COUNTER, target = 12.0, accent = 0xFFA78BFA
        ),
        Goal(
            id = "meetups", title = "Meetups attended", emoji = "🎟️",
            type = GType.COUNTER, target = 12.0, accent = 0xFF4DD0E1
        ),
        Goal(
            id = "moments", title = "Join a stranger moment (filmed)", emoji = "🎬",
            type = GType.COUNTER, target = 12.0, accent = 0xFFFFB74D
        ),
        Goal(
            id = "japanese", title = "Japanese: 365-day streak", emoji = "🗾",
            type = GType.STREAK, target = 365.0, accent = 0xFFFF8A65
        ),
        Goal(
            id = "travel", title = "Travel", emoji = "✈️",
            type = GType.MILESTONES, accent = 0xFF81C784,
            milestones = listOf(
                Milestone("Sri Lanka trip", "2027-01-31"),
                Milestone("Road trip (Amritsar)", "2027-08-31"),
                Milestone("Thailand (bonus, if it happens)", "2027-12-31")
            )
        )
    )
}

fun fmt(v: Double): String =
    if (v == Math.floor(v) && Math.abs(v) < 1e9) String.format("%.0f", v) else String.format("%.1f", v)
