package com.shashwat.goals2027

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDateTime

class MainActivity : ComponentActivity() {
    private var lock by mutableStateOf(false)
    private var openCheckIn by mutableStateOf(false)
    private var launchedByLock = false
    private var pendingImport by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Store.init(this)
        Quotes.load(this)
        Reminders.schedule(this)
        handle(intent)
        setContent {
            MaterialTheme(
                colorScheme = darkColorScheme(
                    primary = Amber, onPrimary = Color.Black,
                    background = BgC, surface = SurfaceC,
                    onSurface = TextC, onBackground = TextC,
                    surfaceVariant = CardC, onSurfaceVariant = MutedC,
                    secondary = BlueC, outline = MutedC
                )
            ) {
                Box(Modifier.fillMaxSize().background(BgC)) {
                    GoalsApp(
                        lock = lock,
                        startOnCheckIn = openCheckIn,
                        onUnlocked = {
                            lock = false
                            if (launchedByLock) {
                                launchedByLock = false
                                finish()
                            }
                        }
                    )
                    pendingImport?.let { t -> ImportDialog(t) { pendingImport = null } }
                }
            }
        }
    }

    override fun onNewIntent(intent: android.content.Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handle(intent)
    }

    private fun handle(i: android.content.Intent?) {
        val wantsLock = i?.getBooleanExtra("lock", false) ?: false
        lock = wantsLock && Logic.lockDue(LocalDateTime.now())
        if (lock) launchedByLock = true
        openCheckIn = i?.getBooleanExtra("checkin", false) ?: false
        if (i?.action == android.content.Intent.ACTION_SEND) {
            val t = i.getStringExtra(android.content.Intent.EXTRA_TEXT)
            if (!t.isNullOrBlank()) pendingImport = t
        }
    }
}

@Composable
fun GoalsApp(lock: Boolean, startOnCheckIn: Boolean, onUnlocked: () -> Unit) {
    var tab by remember { mutableStateOf(0) }
    var openGoal by remember { mutableStateOf<String?>(null) }
    var checkIn by remember { mutableStateOf(startOnCheckIn) }

    if (lock) {
        BackHandler(enabled = true) { }
        Box(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
            CheckInScreen(lock = true, onDone = onUnlocked)
        }
        return
    }

    if (checkIn) {
        BackHandler(enabled = true) { checkIn = false }
        Box(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
            CheckInScreen(lock = false, onDone = { checkIn = false })
        }
        return
    }

    val goalId = openGoal
    if (goalId != null) {
        BackHandler(enabled = true) { openGoal = null }
    }

    Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
        Box(Modifier.weight(1f)) {
            if (goalId != null) {
                GoalScreen(goalId) { openGoal = null }
            } else {
                when (tab) {
                    0 -> HomeScreen(onOpenGoal = { openGoal = it }, onCheckIn = { checkIn = true })
                    1 -> WinsScreen()
                    2 -> QuotesScreen()
                    else -> SettingsScreen(onPreview = { checkIn = true })
                }
            }
        }
        if (goalId == null) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .background(SurfaceC)
                    .padding(vertical = 10.dp)
            ) {
                val items = listOf("🏠" to "Home", "🏆" to "Wins", "💬" to "Quotes", "⚙️" to "Settings")
                items.forEachIndexed { i, (icon, label) ->
                    Column(
                        Modifier
                            .weight(1f)
                            .clickable { tab = i },
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(icon, fontSize = 20.sp)
                        Text(
                            label,
                            color = if (tab == i) Amber else MutedC,
                            fontSize = 11.sp,
                            fontWeight = if (tab == i) FontWeight.Bold else FontWeight.Normal
                        )
                    }
                }
            }
        }
    }
}
