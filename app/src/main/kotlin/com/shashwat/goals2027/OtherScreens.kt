package com.shashwat.goals2027

import android.Manifest
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDate
import java.time.LocalDateTime

@Composable
fun WinsScreen() {
    val wins = Store.wins
    val reviews = Store.reviews
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Column(Modifier.padding(top = 8.dp)) {
                Text("Wins", color = TextC, fontSize = 30.sp, fontWeight = FontWeight.Bold)
                Text(
                    "${wins.size} wins and ${reviews.size} weekly reviews so far",
                    color = MutedC, fontSize = 14.sp
                )
            }
        }
        if (wins.isEmpty()) {
            item {
                GCard {
                    Text(
                        "Nothing here yet. Every milestone, streak and checkpoint you complete is saved, so in December you can look back at the whole year.",
                        color = MutedC, fontSize = 14.sp
                    )
                }
            }
        }
        items(wins) { w ->
            GCard {
                Text(w.text, color = TextC, fontSize = 15.sp)
                Text(w.date, color = MutedC, fontSize = 12.sp)
            }
        }
        if (reviews.isNotEmpty()) {
            item { Text("Past reviews", color = Amber, fontSize = 13.sp, fontWeight = FontWeight.Bold) }
            items(reviews.sortedByDescending { it.week }) { r ->
                GCard {
                    Text("Week of ${r.week}" + (if (r.rest) "  -  rested" else ""),
                        color = TextC, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(4.dp))
                    Text("Moved: ${r.moved}", color = MutedC, fontSize = 13.sp)
                    Text("Did not: ${r.didnt}", color = MutedC, fontSize = 13.sp)
                    Text("Fix: ${r.fix}", color = MutedC, fontSize = 13.sp)
                }
            }
        }
        item { Spacer(Modifier.height(24.dp)) }
    }
}

@Composable
fun QuotesScreen() {
    val qi = remember { Quotes.indexFor(LocalDate.now()) }
    val favs = Store.favs.sorted()
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column(Modifier.padding(top = 8.dp)) {
                Text("Quotes", color = TextC, fontSize = 30.sp, fontWeight = FontWeight.Bold)
                Text("Tap the star to keep one", color = MutedC, fontSize = 14.sp)
            }
        }
        item { QuoteCard(qi) }
        item { Text("Favourites", color = Amber, fontSize = 13.sp, fontWeight = FontWeight.Bold) }
        if (favs.isEmpty()) {
            item { Text("No favourites yet.", color = MutedC, fontSize = 14.sp) }
        }
        items(favs) { i -> QuoteCard(i) }
        item { Spacer(Modifier.height(24.dp)) }
    }
}

fun accessibilityEnabled(ctx: Context): Boolean {
    val s = Settings.Secure.getString(ctx.contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES) ?: return false
    return s.contains("${ctx.packageName}/")
}

@Composable
fun SettingsScreen(onPreview: () -> Unit) {
    val ctx = LocalContext.current
    val notifLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
    val enabled = accessibilityEnabled(ctx)
    val due = Logic.checkInDue() != null
    var pasted by remember { mutableStateOf("") }
    var showImport by remember { mutableStateOf(false) }

    Column(
        Modifier
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Settings", color = TextC, fontSize = 30.sp, fontWeight = FontWeight.Bold)

        GCard {
            Text("Weekly lock", color = TextC, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(6.dp))
            Text(
                "From Sunday 6 pm (or Monday if you miss it), other apps ask you to finish the check-in first. " +
                    "Calls, bank and UPI apps, maps and your trading apps are never blocked.",
                color = MutedC, fontSize = 13.sp
            )
            Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Strict lock", color = TextC, fontSize = 15.sp, modifier = Modifier.weight(1f))
                Switch(checked = Store.strict, onCheckedChange = { Store.changeStrict(it) })
            }
            Text(
                "Tip: leave it off for the first 2 weeks. You only get a reminder. Turn it on once the habit has formed.",
                color = MutedC, fontSize = 12.sp
            )
            Spacer(Modifier.height(10.dp))
            Text(
                if (enabled) "Accessibility access: ON" else "Accessibility access: OFF (needed for the lock)",
                color = if (enabled) GreenC else RedC, fontSize = 13.sp
            )
            Spacer(Modifier.height(6.dp))
            OutlinedButton(onClick = {
                ctx.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            }) { Text("Open accessibility settings", color = Amber) }
        }

        GCard {
            Text("Reminders", color = TextC, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(6.dp))
            Text("A notification on Sunday 6 pm and Monday 9 am if the check-in is not done.", color = MutedC, fontSize = 13.sp)
            Spacer(Modifier.height(8.dp))
            Button(
                onClick = {
                    if (Build.VERSION.SDK_INT >= 33) notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    Reminders.schedule(ctx)
                },
                colors = ButtonDefaults.buttonColors(containerColor = Amber, contentColor = Color.Black)
            ) { Text("Allow notifications") }
        }

        GCard {
            Text("Check-in", color = TextC, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
            Text(
                if (due) "A check-in is due right now." else "Not due yet. Next one opens Sunday 6 pm.",
                color = MutedC, fontSize = 13.sp
            )
            Spacer(Modifier.height(8.dp))
            OutlinedButton(onClick = onPreview) { Text("Open check-in now", color = Amber) }
        }

        GCard {
            Text("Import from NightLock", color = TextC, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(6.dp))
            Text(
                "In NightLock, share the weekly or monthly summary to Goals 2027 and it opens here. " +
                    "Or paste the summary text below.",
                color = MutedC, fontSize = 13.sp
            )
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = pasted, onValueChange = { pasted = it },
                modifier = Modifier.fillMaxWidth(), minLines = 2, maxLines = 4,
                placeholder = { Text("Paste summary here") }
            )
            Spacer(Modifier.height(8.dp))
            OutlinedButton(
                onClick = { if (pasted.isNotBlank()) showImport = true },
                enabled = pasted.isNotBlank()
            ) { Text("Preview import", color = Amber) }
        }

        GCard {
            Text("Emergency", color = TextC, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
            Text(
                "If you are ever stuck, switch Strict lock off here, or use Emergency bypass on the lock screen. " +
                    "You can also disable the accessibility service in your phone settings at any time.",
                color = MutedC, fontSize = 13.sp
            )
        }
        Spacer(Modifier.height(24.dp))
    }
    if (showImport) {
        ImportDialog(pasted) {
            showImport = false
            pasted = ""
        }
    }
}
