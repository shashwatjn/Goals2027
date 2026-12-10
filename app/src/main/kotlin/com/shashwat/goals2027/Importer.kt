package com.shashwat.goals2027

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.sp
import org.json.JSONObject
import java.time.LocalDate

sealed class ImportResult
class ImportReady(
    val key: String,
    val title: String,
    val lines: List<String>,
    val already: Boolean,
    val apply: () -> Unit
) : ImportResult()

class ImportBad(val message: String) : ImportResult()

/**
 * Reads a summary shared from NightLock. Format (see NIGHTLOCK_INTEGRATION.md):
 * {"app":"nightlock","v":1,"period":"week","from":"2027-01-04","to":"2027-01-10",
 *  "data":{"weight":82.4,"trading_pct":3.1,"conversations":2,"dates":1,"coffees":1,
 *          "meetups":1,"japanese_streak":23,"milestones_done":["First sale"]}}
 * Counts are applied from weekly summaries only. The trading return is applied from the month it names.
 */
object Importer {
    fun parse(raw: String): ImportResult {
        val a = raw.indexOf('{')
        val b = raw.lastIndexOf('}')
        if (a < 0 || b <= a) return ImportBad("No NightLock summary found in that text.")
        val o = try {
            JSONObject(raw.substring(a, b + 1))
        } catch (e: Exception) {
            return ImportBad("That text is not a valid summary.")
        }
        if (o.optString("app") != "nightlock") return ImportBad("This summary is not from NightLock.")
        val period = o.optString("period", "week")
        val from = o.optString("from", "")
        val to = o.optString("to", "")
        val d = o.optJSONObject("data") ?: return ImportBad("The summary has no data.")
        val key = "$period:$from"
        val lines = mutableListOf<String>()
        val actions = mutableListOf<() -> Unit>()

        if (d.has("weight")) {
            val w = d.getDouble("weight")
            Store.goals.find { it.id == "body" }?.let { g ->
                lines.add("Weight: ${fmt(w)} ${g.unit}")
                actions.add { Store.logNumber(g.id, w) }
            }
        }
        if (d.has("trading_pct")) {
            val pct = d.getDouble("trading_pct")
            val month = try {
                LocalDate.parse(from).withDayOfMonth(1).toString()
            } catch (e: Exception) {
                LocalDate.now().withDayOfMonth(1).toString()
            }
            lines.add("Trading return for ${month.take(7)}: ${fmt(pct)}%")
            actions.add { Store.setMonthly("trading", month, pct) }
        }
        if (d.has("japanese_streak")) {
            val n = d.getInt("japanese_streak")
            lines.add("Japanese streak: $n days")
            actions.add { Store.setStreak("japanese", n) }
        }
        if (period == "week") {
            val counters = listOf(
                "conversations" to ("talk" to "Conversations"),
                "dates" to ("dates" to "Dates"),
                "coffees" to ("coffee" to "Coffee or calls"),
                "meetups" to ("meetups" to "Meetups"),
                "moments" to ("moments" to "Stranger moments")
            )
            for ((field, pair) in counters) {
                if (d.has(field)) {
                    val n = d.getInt(field)
                    if (n > 0) {
                        lines.add("${pair.second}: +$n")
                        actions.add { Store.addCount(pair.first, n) }
                    }
                }
            }
        } else if (d.has("conversations") || d.has("dates") || d.has("coffees") || d.has("meetups") || d.has("moments")) {
            lines.add("(Counts are only taken from weekly summaries, so they are skipped here.)")
        }
        val done = d.optJSONArray("milestones_done")
        if (done != null) {
            for (i in 0 until done.length()) {
                val name = done.getString(i).trim().lowercase()
                if (name.isEmpty()) continue
                var matched = false
                for (g in Store.goals) {
                    g.milestones.forEachIndexed { idx, m ->
                        if (!matched && !m.done && m.title.lowercase().contains(name)) {
                            matched = true
                            lines.add("Milestone done: ${m.title}")
                            actions.add { Store.toggleMilestone(g.id, idx) }
                        }
                    }
                }
            }
        }
        if (lines.isEmpty() || actions.isEmpty()) return ImportBad("Nothing in this summary can be applied.")
        val title = if (period == "month") "NightLock monthly summary ($from to $to)" else "NightLock weekly summary ($from to $to)"
        return ImportReady(
            key = key,
            title = title,
            lines = lines,
            already = key in Store.imported,
            apply = {
                actions.forEach { it() }
                Store.markImported(key)
            }
        )
    }
}

@Composable
fun ImportDialog(text: String, onClose: () -> Unit) {
    when (val r = Importer.parse(text)) {
        is ImportBad -> AlertDialog(
            onDismissRequest = onClose,
            title = { Text("Cannot import") },
            text = { Text(r.message) },
            confirmButton = { TextButton(onClick = onClose) { Text("OK") } }
        )
        is ImportReady -> AlertDialog(
            onDismissRequest = onClose,
            title = { Text(r.title) },
            text = {
                Column {
                    if (r.already) {
                        Text("You already imported this period. Importing again would add the numbers twice.", fontSize = 13.sp)
                    }
                    r.lines.forEach { Text("- $it", fontSize = 14.sp) }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    r.apply()
                    onClose()
                }) { Text(if (r.already) "Import again" else "Import") }
            },
            dismissButton = { TextButton(onClick = onClose) { Text("Cancel") } }
        )
    }
}
