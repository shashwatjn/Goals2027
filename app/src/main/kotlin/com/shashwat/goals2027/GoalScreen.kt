package com.shashwat.goals2027

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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

fun parseNum(s: String): Double? = s.trim().replace(',', '.').toDoubleOrNull()

@Composable
fun GoalScreen(id: String, onBack: () -> Unit) {
    val g = Store.goals.find { it.id == id }
    if (g == null) {
        LaunchedEffect(Unit) { onBack() }
        return
    }
    val accent = Color(g.accent)
    val st = Logic.status(g)
    var showEdit by remember { mutableStateOf(false) }

    Column(
        Modifier
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onBack) { Text("< Back", color = Amber) }
            Spacer(Modifier.weight(1f))
            TextButton(onClick = { showEdit = true }) { Text("Edit", color = Amber) }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(g.emoji, fontSize = 36.sp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(g.title, color = TextC, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                Text(Logic.detail(g), color = MutedC, fontSize = 13.sp)
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Chip(st.label, statusColor(st.kind))
            Spacer(Modifier.width(10.dp))
            Text("${(Logic.progress(g) * 100).toInt()}% complete", color = MutedC, fontSize = 13.sp)
        }
        ProgressBar(Logic.progress(g), accent)

        when (g.type) {
            GType.NUMBER -> NumberSection(g, accent)
            GType.COUNTER -> CounterSection(g, accent)
            GType.STREAK -> StreakSection(g, accent)
            GType.MONTHLY -> MonthlySection(g)
            GType.MILESTONES -> MilestoneSection(g)
        }

        if (g.history.isNotEmpty()) {
            GCard {
                Text("Goal history", color = Amber, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(6.dp))
                g.history.reversed().forEach { Text(it, color = MutedC, fontSize = 12.sp) }
            }
        }
        Spacer(Modifier.height(24.dp))
    }

    if (showEdit) EditDialog(g) { showEdit = false }
}

@Composable
fun NumberSection(g: Goal, accent: Color) {
    var text by remember { mutableStateOf("") }
    val sorted = g.entries.sortedBy { it.date }
    GCard {
        Text("Log a reading (${g.unit})", color = TextC, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = text, onValueChange = { text = it },
                modifier = Modifier.weight(1f), singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                placeholder = { Text("e.g. 82.4") }
            )
            Spacer(Modifier.width(10.dp))
            Button(
                onClick = {
                    parseNum(text)?.let {
                        Store.logNumber(g.id, it)
                        text = ""
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = Color.Black)
            ) { Text("Save") }
        }
    }
    if (sorted.isNotEmpty()) {
        GCard {
            Text("Trend", color = TextC, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(8.dp))
            LineChart(listOf(g.start) + sorted.map { it.value }, g.target, accent)
            Spacer(Modifier.height(6.dp))
            Text("Dashed line = target ${fmt(g.target)} ${g.unit}", color = MutedC, fontSize = 12.sp)
        }
        GCard {
            Text("Readings", color = TextC, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(6.dp))
            sorted.reversed().take(10).forEach {
                Text("${it.date}: ${fmt(it.value)} ${g.unit}", color = MutedC, fontSize = 13.sp)
            }
        }
    }
}

@Composable
fun CounterSection(g: Goal, accent: Color) {
    var total by remember { mutableStateOf("") }
    GCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("${g.entries.size}", color = TextC, fontSize = 40.sp, fontWeight = FontWeight.Bold)
            Text("  of ${g.target.toInt()}", color = MutedC, fontSize = 18.sp)
        }
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Button(
                onClick = { Store.addCount(g.id) },
                colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = Color.Black)
            ) { Text("+1") }
            OutlinedButton(onClick = { Store.removeCount(g.id) }) { Text("Undo last", color = MutedC) }
        }
        Spacer(Modifier.height(12.dp))
        Text("Or type the total so far", color = MutedC, fontSize = 12.sp)
        Row(verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = total, onValueChange = { total = it },
                modifier = Modifier.weight(1f), singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                placeholder = { Text("e.g. ${g.entries.size + 3}") }
            )
            Spacer(Modifier.width(10.dp))
            Button(
                onClick = {
                    total.trim().toIntOrNull()?.let {
                        Store.setCountTotal(g.id, it)
                        total = ""
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = Color.Black)
            ) { Text("Set") }
        }
        val byMonth = g.entries.groupBy { it.date.take(7) }.toSortedMap()
        if (byMonth.isNotEmpty()) {
            Spacer(Modifier.height(12.dp))
            byMonth.forEach { (m, list) -> Text("$m: ${list.size}", color = MutedC, fontSize = 13.sp) }
        }
    }
}

@Composable
fun StreakSection(g: Goal, accent: Color) {
    val today = LocalDate.now()
    val set = g.days.toSet()
    var days by remember { mutableStateOf("") }
    GCard {
        Text("🔥 ${Logic.streak(g)} day streak", color = TextC, fontSize = 26.sp, fontWeight = FontWeight.Bold)
        Text("Type the number from your app, for example the Duolingo streak.", color = MutedC, fontSize = 13.sp)
        Spacer(Modifier.height(10.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = days, onValueChange = { days = it },
                modifier = Modifier.weight(1f), singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                placeholder = { Text("Streak days now") }
            )
            Spacer(Modifier.width(10.dp))
            Button(
                onClick = {
                    days.trim().toIntOrNull()?.let {
                        Store.setStreak(g.id, it)
                        days = ""
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = Color.Black)
            ) { Text("Set") }
        }
        Spacer(Modifier.height(14.dp))
        Text("Last 28 days", color = MutedC, fontSize = 12.sp)
        Spacer(Modifier.height(6.dp))
        for (row in 0 until 4) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(bottom = 6.dp)) {
                for (col in 0 until 7) {
                    val d = today.minusDays((27 - (row * 7 + col)).toLong())
                    val on = d.toString() in set
                    Box(
                        Modifier
                            .width(34.dp)
                            .height(34.dp)
                            .background(if (on) accent else TrackC, RoundedCornerShape(8.dp))
                    )
                }
            }
        }
    }
}

@Composable
fun MonthlySection(g: Goal) {
    val ym = LocalDate.now().withDayOfMonth(1).toString()
    val existing = g.entries.find { it.date == ym }
    var text by remember { mutableStateOf(existing?.let { fmt(it.value) } ?: "") }
    val year = 2027
    val values: List<Double?> = (1..12).map { m ->
        g.entries.find { it.date == "%d-%02d-01".format(year, m) }?.value
    }
    val last = g.entries.sortedBy { it.date }.lastOrNull()
    GCard {
        Text("This month's return (%) - $ym", color = TextC, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = text, onValueChange = { text = it },
                modifier = Modifier.weight(1f), singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                placeholder = { Text("e.g. 3.2") }
            )
            Spacer(Modifier.width(10.dp))
            Button(
                onClick = { parseNum(text)?.let { Store.setMonthly(g.id, ym, it) } },
                colors = ButtonDefaults.buttonColors(containerColor = GreenC, contentColor = Color.Black)
            ) { Text("Save") }
        }
        if (last != null && last.value < 0) {
            Spacer(Modifier.height(10.dp))
            Text(
                "Last logged month was negative. Check the checklist: was it a loss within plan, or did a rule get broken?",
                color = RedC, fontSize = 13.sp
            )
        }
    }
    GCard {
        Text("2027 by month (dashed = ${fmt(g.target)}%)", color = TextC, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(8.dp))
        BarChart(values, g.target)
        Spacer(Modifier.height(6.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            listOf("J", "F", "M", "A", "M", "J", "J", "A", "S", "O", "N", "D").forEach {
                Text(it, color = MutedC, fontSize = 11.sp)
            }
        }
    }
    GCard {
        Text("Judge yourself on the checklist, not just the number.", color = MutedC, fontSize = 13.sp)
    }
}

@Composable
fun MilestoneSection(g: Goal) {
    var showAdd by remember { mutableStateOf(false) }
    var editIndex by remember { mutableStateOf(-1) }
    var deleteIndex by remember { mutableStateOf(-1) }
    GCard {
        Text("Milestones", color = TextC, fontWeight = FontWeight.SemiBold)
        Text("Tap Edit to change a title or date, or use the arrows to reorder.", color = MutedC, fontSize = 12.sp)
        Spacer(Modifier.height(6.dp))
        g.milestones.forEachIndexed { i, m ->
            val overdue = !m.done && (try {
                LocalDate.parse(m.due).isBefore(LocalDate.now())
            } catch (e: Exception) {
                false
            })
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(checked = m.done, onCheckedChange = { Store.toggleMilestone(g.id, i) })
                Column(Modifier.weight(1f)) {
                    Text(m.title, color = if (m.done) MutedC else TextC, fontSize = 15.sp)
                    Text(
                        if (m.done) "Done ${m.doneOn}" else "Due ${m.due}" + (if (overdue) " (overdue)" else ""),
                        color = if (overdue) RedC else MutedC, fontSize = 12.sp
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.padding(start = 48.dp)) {
                TextButton(onClick = { editIndex = i }) { Text("Edit", color = Amber, fontSize = 13.sp) }
                TextButton(onClick = { deleteIndex = i }) { Text("Delete", color = RedC, fontSize = 13.sp) }
                TextButton(onClick = { Store.moveMilestone(g.id, i, -1) }, enabled = i > 0) {
                    Text("Up", color = MutedC, fontSize = 13.sp)
                }
                TextButton(onClick = { Store.moveMilestone(g.id, i, 1) }, enabled = i < g.milestones.size - 1) {
                    Text("Down", color = MutedC, fontSize = 13.sp)
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        OutlinedButton(onClick = { showAdd = true }) { Text("Add milestone", color = Amber) }
    }
    if (showAdd) {
        MilestoneDialog(
            heading = "New milestone", initTitle = "",
            initDue = LocalDate.now().plusMonths(1).toString(),
            onSave = { t, d -> Store.addMilestone(g.id, t, d) },
            onClose = { showAdd = false }
        )
    }
    if (editIndex in g.milestones.indices) {
        val m = g.milestones[editIndex]
        MilestoneDialog(
            heading = "Edit milestone", initTitle = m.title, initDue = m.due,
            onSave = { t, d -> Store.editMilestone(g.id, editIndex, t, d) },
            onClose = { editIndex = -1 }
        )
    }
    if (deleteIndex in g.milestones.indices) {
        val m = g.milestones[deleteIndex]
        AlertDialog(
            onDismissRequest = { deleteIndex = -1 },
            title = { Text("Delete milestone?") },
            text = { Text(m.title) },
            confirmButton = {
                TextButton(onClick = {
                    Store.deleteMilestone(g.id, deleteIndex)
                    deleteIndex = -1
                }) { Text("Delete") }
            },
            dismissButton = { TextButton(onClick = { deleteIndex = -1 }) { Text("Cancel") } }
        )
    }
}

@Composable
fun MilestoneDialog(
    heading: String,
    initTitle: String,
    initDue: String,
    onSave: (String, String) -> Unit,
    onClose: () -> Unit
) {
    var title by remember { mutableStateOf(initTitle) }
    var due by remember { mutableStateOf(initDue) }
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text(heading) },
        text = {
            Column {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Title") })
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(value = due, onValueChange = { due = it }, label = { Text("Due (YYYY-MM-DD)") })
            }
        },
        confirmButton = {
            TextButton(onClick = {
                if (title.isNotBlank()) onSave(title.trim(), due.trim())
                onClose()
            }) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onClose) { Text("Cancel") } }
    )
}

@Composable
fun EditDialog(g: Goal, onClose: () -> Unit) {
    var title by remember { mutableStateOf(g.title) }
    var target by remember { mutableStateOf(fmt(g.target)) }
    var deadline by remember { mutableStateOf(g.deadline) }
    val hasTarget = g.type != GType.MILESTONES
    val hasDeadline = g.type == GType.NUMBER
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text("Edit goal") },
        text = {
            Column {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Title") })
                if (hasTarget) {
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = target, onValueChange = { target = it }, label = { Text("Target") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                    )
                }
                if (hasDeadline) {
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = deadline, onValueChange = { deadline = it },
                        label = { Text("Deadline (YYYY-MM-DD)") }
                    )
                }
                Spacer(Modifier.height(8.dp))
                Text("Changes are saved in the goal history.", color = MutedC, fontSize = 12.sp)
            }
        },
        confirmButton = {
            TextButton(onClick = {
                Store.editGoal(
                    g.id,
                    title.ifBlank { g.title }.trim(),
                    if (hasTarget) parseNum(target) else null,
                    deadline.trim()
                )
                onClose()
            }) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onClose) { Text("Cancel") } }
    )
}
