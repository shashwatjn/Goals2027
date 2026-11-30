package com.shashwat.goals2027

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDate
import java.time.LocalDateTime

const val BYPASS_PHRASE = "SKIP THIS WEEK"

@Composable
fun CheckInScreen(lock: Boolean, onDone: () -> Unit) {
    val now = LocalDateTime.now()
    val week = Logic.reviewWeekKey(now)
    val existing = Store.reviews.find { it.week == week }
    val goals = Store.goals
    val qi = remember { Quotes.indexFor(LocalDate.now()) }

    var weight by remember { mutableStateOf("") }
    var monthRet by remember { mutableStateOf("") }
    val counts = remember { mutableStateMapOf<String, Int>() }
    var moved by remember { mutableStateOf(existing?.moved ?: "") }
    var didnt by remember { mutableStateOf(existing?.didnt ?: "") }
    var fix by remember { mutableStateOf(existing?.fix ?: "") }
    var energy by remember { mutableStateOf(existing?.energy ?: 3) }
    var rest by remember { mutableStateOf(existing?.rest ?: false) }
    var showBypass by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf("") }

    val bodyGoal = goals.find { it.type == GType.NUMBER }
    val tradeGoal = goals.find { it.type == GType.MONTHLY }
    val counterGoals = goals.filter { it.type == GType.COUNTER }
    val streakGoals = goals.filter { it.type == GType.STREAK }
    val dueMilestones = goals.flatMap { g ->
        g.milestones.mapIndexedNotNull { i, m ->
            val d = try {
                LocalDate.parse(m.due)
            } catch (e: Exception) {
                null
            }
            if (!m.done && d != null && d.isBefore(LocalDate.now().plusDays(45))) Triple(g, i, m) else null
        }
    }

    Column(
        Modifier
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Weekly check-in", color = TextC, fontSize = 28.sp, fontWeight = FontWeight.Bold)
        Text(
            if (lock) "Do this first. Your other apps open once it is done."
            else "Week of $week",
            color = MutedC, fontSize = 14.sp
        )

        QuoteCard(qi)

        GCard {
            Text("Quick updates", color = Amber, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(8.dp))
            if (bodyGoal != null) {
                OutlinedTextField(
                    value = weight, onValueChange = { weight = it }, singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Weight today (${bodyGoal.unit}), optional") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                )
                Spacer(Modifier.height(8.dp))
            }
            if (tradeGoal != null) {
                OutlinedTextField(
                    value = monthRet, onValueChange = { monthRet = it }, singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("This month's return so far (%), optional") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                )
                Spacer(Modifier.height(8.dp))
            }
            counterGoals.forEach { g ->
                val n = counts[g.id] ?: 0
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 2.dp)) {
                    Text("${g.emoji} ${g.title}", color = TextC, fontSize = 14.sp, modifier = Modifier.weight(1f))
                    OutlinedButton(onClick = { if (n > 0) counts[g.id] = n - 1 }) { Text("-") }
                    Text("  $n  ", color = TextC, fontSize = 16.sp)
                    OutlinedButton(onClick = { counts[g.id] = n + 1 }) { Text("+") }
                }
            }
            if (counterGoals.isNotEmpty()) {
                Text("Counts for this week are added when you submit.", color = MutedC, fontSize = 12.sp)
            }
        }

        if (streakGoals.isNotEmpty() || dueMilestones.isNotEmpty()) {
            GCard {
                streakGoals.forEach { g ->
                    val doneToday = g.days.contains(LocalDate.now().toString())
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "${g.emoji} ${g.title}  (${Logic.streak(g)} days)",
                            color = TextC, fontSize = 14.sp, modifier = Modifier.weight(1f)
                        )
                        Button(
                            onClick = { Store.markStreakToday(g.id) }, enabled = !doneToday,
                            colors = ButtonDefaults.buttonColors(containerColor = Color(g.accent), contentColor = Color.Black)
                        ) { Text(if (doneToday) "Done" else "Today") }
                    }
                }
                if (dueMilestones.isNotEmpty()) {
                    Spacer(Modifier.height(8.dp))
                    Text("Milestones due soon", color = Amber, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    dueMilestones.forEach { (g, i, m) ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(checked = m.done, onCheckedChange = { Store.toggleMilestone(g.id, i) })
                            Text("${m.title} (due ${m.due})", color = TextC, fontSize = 14.sp)
                        }
                    }
                }
            }
        }

        GCard {
            Text("Review the week", color = Amber, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = moved, onValueChange = { moved = it }, modifier = Modifier.fillMaxWidth(),
                label = { Text("What moved forward?") }
            )
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = didnt, onValueChange = { didnt = it }, modifier = Modifier.fillMaxWidth(),
                label = { Text("What did not?") }
            )
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = fix, onValueChange = { fix = it }, modifier = Modifier.fillMaxWidth(),
                label = { Text("One fix for next week") }
            )
            Spacer(Modifier.height(12.dp))
            Text("Energy this week", color = TextC, fontSize = 14.sp)
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                (1..5).forEach { n ->
                    Box(
                        Modifier
                            .width(46.dp)
                            .height(40.dp)
                            .background(if (energy == n) Amber else TrackC, RoundedCornerShape(12.dp))
                            .clickable { energy = n },
                        contentAlignment = Alignment.Center
                    ) {
                        Text("$n", color = if (energy == n) Color.Black else TextC, fontWeight = FontWeight.Bold)
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("I took at least one real rest day", color = TextC, fontSize = 14.sp, modifier = Modifier.weight(1f))
                Switch(checked = rest, onCheckedChange = { rest = it })
            }
        }

        if (error.isNotEmpty()) Text(error, color = RedC, fontSize = 13.sp)

        Button(
            onClick = {
                if (moved.trim().length < 3 || didnt.trim().length < 3 || fix.trim().length < 3) {
                    error = "Write a few words in each of the three review boxes."
                } else {
                    parseNum(weight)?.let { w -> bodyGoal?.let { Store.logNumber(it.id, w) } }
                    parseNum(monthRet)?.let { r ->
                        tradeGoal?.let { Store.setMonthly(it.id, LocalDate.now().withDayOfMonth(1).toString(), r) }
                    }
                    counts.forEach { (id, n) -> Store.addCount(id, n) }
                    Store.submitReview(
                        Review(week, LocalDate.now().toString(), moved.trim(), didnt.trim(), fix.trim(), energy, rest)
                    )
                    if (existing == null) Store.addWin("Weekly check-in done (week of $week)")
                    onDone()
                }
            },
            modifier = Modifier.fillMaxWidth().height(52.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Amber, contentColor = Color.Black)
        ) { Text("Submit check-in", fontWeight = FontWeight.Bold) }

        if (lock) {
            val canSnooze = Store.snoozeUsedWeek != week
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                TextButton(onClick = { Store.snooze(); onDone() }, enabled = canSnooze) {
                    Text(if (canSnooze) "Snooze 2 hours (once a week)" else "Snooze already used", color = MutedC)
                }
                TextButton(onClick = { showBypass = true }) { Text("Emergency bypass", color = MutedC) }
            }
        }
        Spacer(Modifier.height(24.dp))
    }

    if (showBypass) {
        var phrase by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showBypass = false },
            title = { Text("Skip this week's check-in?") },
            text = {
                Column {
                    Text("Type $BYPASS_PHRASE to unlock. Skipping a week breaks the habit, so use it only for a real emergency.")
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(value = phrase, onValueChange = { phrase = it }, singleLine = true)
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (phrase.trim().uppercase() == BYPASS_PHRASE) {
                            Store.bypass()
                            showBypass = false
                            onDone()
                        }
                    }
                ) { Text("Unlock") }
            },
            dismissButton = { TextButton(onClick = { showBypass = false }) { Text("Cancel") } }
        )
    }
}
