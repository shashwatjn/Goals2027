package com.shashwat.goals2027

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDate

@Composable
fun QuoteCard(index: Int) {
    val q = Quotes.get(index) ?: return
    val fav = index in Store.favs
    GCard {
        Row(verticalAlignment = Alignment.Top) {
            Column(Modifier.weight(1f)) {
                Text("QUOTE OF THE DAY", color = Amber, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(8.dp))
                Text(q.text, color = TextC, fontSize = 17.sp, lineHeight = 24.sp)
                Spacer(Modifier.height(8.dp))
                Text("- ${q.author}", color = MutedC, fontSize = 13.sp)
            }
            TextButton(onClick = { Store.toggleFav(index) }) {
                Text(if (fav) "★" else "☆", color = Amber, fontSize = 26.sp)
            }
        }
    }
}

@Composable
fun GoalCard(g: Goal, onOpen: (String) -> Unit) {
    val st = Logic.status(g)
    val p = Logic.progress(g)
    val accent = Color(g.accent)
    val doneToday = g.days.contains(LocalDate.now().toString())
    GCard(Modifier.clickable { onOpen(g.id) }) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(g.emoji, fontSize = 28.sp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(g.title, color = TextC, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                Text(Logic.detail(g), color = MutedC, fontSize = 13.sp)
            }
            Chip(st.label, statusColor(st.kind))
        }
        Spacer(Modifier.height(12.dp))
        ProgressBar(p, accent)
        if (g.type == GType.COUNTER || g.type == GType.STREAK) {
            Spacer(Modifier.height(10.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                if (g.type == GType.COUNTER) {
                    Button(
                        onClick = { Store.addCount(g.id) },
                        colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = Color.Black)
                    ) { Text("+1") }
                } else {
                    Button(
                        onClick = { Store.markStreakToday(g.id) },
                        enabled = !doneToday,
                        colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = Color.Black)
                    ) { Text(if (doneToday) "Done today" else "Done today? Tap") }
                }
            }
        }
    }
}

@Composable
fun HomeScreen(onOpenGoal: (String) -> Unit, onCheckIn: () -> Unit) {
    val goals = Store.goals
    val overall = if (goals.isEmpty()) 0f else goals.map { Logic.progress(it) }.average().toFloat()
    val yearP = Logic.yearProgress()
    val due = Logic.checkInDue() != null
    val qi = remember { Quotes.indexFor(LocalDate.now()) }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column(Modifier.padding(top = 8.dp)) {
                Text("Goals 2027", color = TextC, fontSize = 30.sp, fontWeight = FontWeight.Bold)
                Text(Logic.dayText(), color = MutedC, fontSize = 14.sp)
            }
        }
        item {
            GCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    DoubleRing(outer = yearP, inner = overall)
                    Spacer(Modifier.width(20.dp))
                    Column {
                        Text("Year elapsed", color = Amber, fontSize = 12.sp)
                        Text("${(yearP * 100).toInt()}%", color = TextC, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(8.dp))
                        Text("Goals complete", color = GreenC, fontSize = 12.sp)
                        Text("${(overall * 100).toInt()}%", color = TextC, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
        item { QuoteCard(qi) }
        if (due) {
            item {
                GCard {
                    Text("Weekly check-in is due", color = TextC, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                    Text("Takes two minutes. Update the numbers and review the week.", color = MutedC, fontSize = 13.sp)
                    Spacer(Modifier.height(10.dp))
                    Button(
                        onClick = onCheckIn,
                        colors = ButtonDefaults.buttonColors(containerColor = Amber, contentColor = Color.Black)
                    ) { Text("Start check-in") }
                }
            }
        }
        items(goals, key = { it.id }) { g -> GoalCard(g, onOpenGoal) }
        item { Spacer(Modifier.height(24.dp)) }
    }
}
