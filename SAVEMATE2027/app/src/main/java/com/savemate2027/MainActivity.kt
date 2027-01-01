package com.savemate2027

import android.content.Context
import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.activity.compose.setContent
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import androidx.core.view.WindowCompat
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.ChronoUnit
import java.util.Locale

internal const val CHALLENGE_YEAR = 2027
internal const val DAILY_GOAL = 66795
internal const val WEEKLY_GOAL = 13780
internal const val MONTHLY_GOAL = 7800
internal const val BONUS_GOAL = 12000

class MainActivity : ComponentActivity() {
    private lateinit var store: SavingsStore
    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        store = SavingsStore(this)
        ReminderScheduler.scheduleDaily(applicationContext)
        setContent { SaveMateApp(store) }
    }
    override fun onResume() {
        super.onResume()
        if (::store.isInitialized) kotlinx.coroutines.MainScope().launch { WidgetState.sync(this@MainActivity) }
    }
}

@Composable
fun SaveMateApp(store: SavingsStore) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("savemate_prefs", Context.MODE_PRIVATE) }
    var dark by remember { mutableStateOf(prefs.getBoolean("dark", false)) }
    val activityIntent = remember { (context as? android.app.Activity)?.intent }
    var tab by remember { mutableIntStateOf((activityIntent?.getIntExtra("open_tab", 0) ?: 0).coerceIn(0, 3)) }
    var refresh by remember { mutableIntStateOf(0) }
    val scope = rememberCoroutineScope()
    val notificationPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }
    fun refreshAll() { refresh++; scope.launch { WidgetState.sync(context) } }
    var showAdd by remember { mutableStateOf(activityIntent?.getBooleanExtra("open_add", false) ?: false) }
    var amountText by remember { mutableStateOf("") }
    var labelText by remember { mutableStateOf("Extra savings") }
    val total = remember(refresh) { store.total() }
    val daily = remember(refresh) { store.totalFor("daily") }
    val weekly = remember(refresh) { store.totalFor("weekly") }
    val monthly = remember(refresh) { store.totalFor("monthly") }
    val bonus = remember(refresh) { store.totalFor("bonus") }
    val enabled = remember(refresh) { mapOf("daily" to store.isEnabled("daily"), "weekly" to store.isEnabled("weekly"), "monthly" to store.isEnabled("monthly")) }
    val activeGoal = (if (enabled["daily"] == true) DAILY_GOAL else 0) +
        (if (enabled["weekly"] == true) WEEKLY_GOAL else 0) +
        (if (enabled["monthly"] == true) MONTHLY_GOAL else 0) + BONUS_GOAL
    val colors = if (dark) darkColorScheme(
        primary = Color(0xFF6FE3A1),
        onPrimary = Color(0xFF063826),
        primaryContainer = Color(0xFF1F5C40),
        onPrimaryContainer = Color(0xFFB8F5CC),
        secondary = Color(0xFF9FD8B6),
        onSecondary = Color(0xFF0B2B1C),
        secondaryContainer = Color(0xFF244434),
        onSecondaryContainer = Color(0xFFCDEEDB),
        tertiary = Color(0xFF8FD0B0),
        onTertiary = Color(0xFF07301F),
        tertiaryContainer = Color(0xFF1E4A37),
        onTertiaryContainer = Color(0xFFC6EEDB),
        error = Color(0xFFFFB4AB),
        onError = Color(0xFF690005),
        errorContainer = Color(0xFF93000A),
        onErrorContainer = Color(0xFFFFDAD6),
        background = Color(0xFF0B1510),
        onBackground = Color(0xFFE3F0E7),
        surface = Color(0xFF14231B),
        onSurface = Color(0xFFE3F0E7),
        surfaceVariant = Color(0xFF33493D),
        onSurfaceVariant = Color(0xFFB7CBBE),
        outline = Color(0xFF8A9B90),
        outlineVariant = Color(0xFF3F5247),
        surfaceContainerLowest = Color(0xFF08110D),
        surfaceContainerLow = Color(0xFF101D16),
        surfaceContainer = Color(0xFF14231B),
        surfaceContainerHigh = Color(0xFF1B2C22),
        surfaceContainerHighest = Color(0xFF22372B)
    ) else lightColorScheme(
        primary = Color(0xFF286B4B),
        onPrimary = Color(0xFFFFFFFF),
        primaryContainer = Color(0xFFC7EEDB),
        onPrimaryContainer = Color(0xFF0B3D29),
        secondary = Color(0xFF4E7160),
        onSecondary = Color(0xFFFFFFFF),
        secondaryContainer = Color(0xFFD6EBDD),
        onSecondaryContainer = Color(0xFF12382A),
        tertiary = Color(0xFF3D6B56),
        onTertiary = Color(0xFFFFFFFF),
        tertiaryContainer = Color(0xFFD3EFE0),
        onTertiaryContainer = Color(0xFF0B3827),
        error = Color(0xFFB3261E),
        onError = Color(0xFFFFFFFF),
        errorContainer = Color(0xFFF9DEDC),
        onErrorContainer = Color(0xFF410E0B),
        background = Color(0xFFF4F8F4),
        onBackground = Color(0xFF16241C),
        surface = Color(0xFFFFFFFF),
        onSurface = Color(0xFF16241C),
        surfaceVariant = Color(0xFFE1EAE3),
        onSurfaceVariant = Color(0xFF414943),
        outline = Color(0xFF717972),
        outlineVariant = Color(0xFFC1C9C2),
        surfaceContainerLowest = Color(0xFFFFFFFF),
        surfaceContainerLow = Color(0xFFF6FAF6),
        surfaceContainer = Color(0xFFEEF4EF),
        surfaceContainerHigh = Color(0xFFE8EFE9),
        surfaceContainerHighest = Color(0xFFE2E9E3)
    )
    SideEffect {
        (context as? android.app.Activity)?.window?.let { window ->
            val controller = WindowCompat.getInsetsController(window, window.decorView)
            controller.isAppearanceLightStatusBars = !dark
            controller.isAppearanceLightNavigationBars = !dark
        }
    }
    MaterialTheme(colorScheme = colors) {
        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            topBar = {
                Row(Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 18.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("SAVEMATE 2027", fontWeight = FontWeight.ExtraBold, fontSize = 21.sp, letterSpacing = 1.2.sp)
                        Text("Plan • Save • Achieve", fontSize = 12.sp, color = MaterialTheme.colorScheme.secondary)
                    }
                    IconButton(onClick = { dark = !dark; prefs.edit().putBoolean("dark", dark).apply() }) { Icon(if (dark) Icons.Default.LightMode else Icons.Default.DarkMode, "Toggle theme") }
                }
            },
            bottomBar = {
                NavigationBar {
                    NavigationBarItem(selected = tab == 0, onClick = { tab = 0 }, icon = { Icon(Icons.Default.Dashboard, null) }, label = { Text("Home") })
                    NavigationBarItem(selected = tab == 1, onClick = { tab = 1 }, icon = { Icon(Icons.Default.CalendarMonth, null) }, label = { Text("Calendar") })
                    NavigationBarItem(selected = tab == 2, onClick = { tab = 2 }, icon = { Icon(Icons.Default.Flag, null) }, label = { Text("Challenges") })
                    NavigationBarItem(selected = tab == 3, onClick = { tab = 3 }, icon = { Icon(Icons.Default.History, null) }, label = { Text("History") })
                }
            },
            floatingActionButton = {
                if (tab == 0 || tab == 3) FloatingActionButton(onClick = { amountText = ""; labelText = "Extra savings"; showAdd = true }) {
                    Icon(Icons.Default.Add, "Add bonus savings")
                }
            }
        ) { padding ->
            when (tab) {
                0 -> HomeScreen(total, daily, weekly, monthly, bonus, enabled, activeGoal, Modifier.padding(padding))
                1 -> CalendarScreen(store, refresh, { refreshAll() }, Modifier.padding(padding))
                2 -> ChallengesScreen(store, refresh, { refreshAll() }, Modifier.padding(padding))
                else -> HistoryScreen(store, refresh, { refreshAll() }, Modifier.padding(padding))
            }
            if (showAdd) AlertDialog(
                onDismissRequest = { showAdd = false }, title = { Text("Add bonus savings") },
                text = { Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = amountText, onValueChange = { amountText = it.filter(Char::isDigit).take(7) }, label = { Text("Amount") }, prefix = { Text("₹") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true)
                    OutlinedTextField(value = labelText, onValueChange = { labelText = it }, label = { Text("Note") }, singleLine = true)
                } },
                confirmButton = { TextButton(onClick = {
                    val amount = amountText.toIntOrNull() ?: 0
                    if (amount > 0) { store.add(amount, "bonus", labelText.ifBlank { "Bonus savings" }); refreshAll(); showAdd = false }
                }) { Text("Save") } },
                dismissButton = { TextButton(onClick = { showAdd = false }) { Text("Cancel") } }
            )
        }
    }
}

@Composable
private fun HomeScreen(total: Int, daily: Int, weekly: Int, monthly: Int, bonus: Int, enabled: Map<String, Boolean>, activeGoal: Int, modifier: Modifier) {
    LazyColumn(modifier.fillMaxSize().padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(13.dp), contentPadding = PaddingValues(bottom = 90.dp, top = 4.dp)) {
        item {
            Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF245C42)), shape = RoundedCornerShape(24.dp)) {
                Column(Modifier.fillMaxWidth().padding(20.dp)) {
                    Text("TOTAL SAVED", color = Color(0xFFB8F5CC), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    Text("₹${inrRupees(total)}", color = Color.White, fontSize = 34.sp, fontWeight = FontWeight.ExtraBold)
                    Text("Across your goals and savings challenges", color = Color(0xFFD1E8D8), fontSize = 13.sp)
                    Spacer(Modifier.height(14.dp))
                    LinearProgressIndicator(progress = { if (activeGoal == 0) 0f else (total.toFloat() / activeGoal).coerceIn(0f,1f) }, modifier = Modifier.fillMaxWidth().height(9.dp), color = Color(0xFF62D88B), trackColor = Color(0xFF47745B))
                    Spacer(Modifier.height(6.dp))
                    Text("Target ₹${inrRupees(activeGoal)} • ${(if (activeGoal == 0) 0 else total * 100 / activeGoal).coerceIn(0,100)}% completed", color = Color.White, fontSize = 12.sp)
                    Text("Remaining: ₹${inrRupees((activeGoal-total).coerceAtLeast(0))}", color = Color(0xFFD1E8D8), fontSize = 12.sp)
                }
            }
        }
        item { Text("ACTIVE SAVINGS CHALLENGES", fontWeight = FontWeight.Bold, fontSize = 14.sp) }
        if (enabled["daily"] == true) item { ChallengeCard("Daily challenge", "Save ₹1 on day 1, ₹2 on day 2 … ₹365 on day 365", daily, DAILY_GOAL, "₹66,795", Icons.Default.Today) }
        if (enabled["weekly"] == true) item { ChallengeCard("Weekly challenge", "Increase by ₹10 each week: ₹10 to ₹520", weekly, WEEKLY_GOAL, "₹13,780", Icons.Default.DateRange) }
        if (enabled["monthly"] == true) item { ChallengeCard("Monthly challenge", "Increase by ₹100 each month: ₹100 to ₹1,200", monthly, MONTHLY_GOAL, "₹7,800", Icons.Default.CalendarMonth) }
        item { ChallengeCard("Bonus savings", "Extra deposits whenever you can", bonus, BONUS_GOAL, "₹12,000 target", Icons.Default.Star) }
        if (enabled.values.none { it }) item { Text("All scheduled challenges are disabled. You can enable them again from Challenges.", color = MaterialTheme.colorScheme.secondary) }
        item { Text("Tip: Add the SAVEMATE widget to your Android home screen to see your savings total.", color = MaterialTheme.colorScheme.secondary, fontSize = 12.sp) }
    }
}

@Composable
private fun ChallengeCard(title: String, subtitle: String, saved: Int, goal: Int, goalText: String, icon: androidx.compose.ui.graphics.vector.ImageVector) {
    Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Column(Modifier.fillMaxWidth().padding(15.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(icon, null, tint = MaterialTheme.colorScheme.primary); Spacer(Modifier.width(9.dp))
                Text(title, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                Text("₹${inrRupees(saved)}", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            }
            Text(subtitle, color = MaterialTheme.colorScheme.secondary, fontSize = 11.sp)
            LinearProgressIndicator(progress = { (saved.toFloat()/goal).coerceIn(0f,1f) }, modifier = Modifier.fillMaxWidth().height(6.dp))
            Text("Goal: $goalText • ${(saved * 100 / goal).coerceIn(0,100)}%", fontSize = 11.sp, color = MaterialTheme.colorScheme.secondary)
        }
    }
}

private data class ChallengeInfo(val kind: String, val title: String, val subtitle: String, val goal: Int)
private val challengeInfo = listOf(
    ChallengeInfo("daily", "365-Day Savings Challenge", "Save ₹1 on day 1, increasing by ₹1 each day", DAILY_GOAL),
    ChallengeInfo("weekly", "52-Week Savings Challenge", "Save ₹10 in week 1, increasing by ₹10 each week", WEEKLY_GOAL),
    ChallengeInfo("monthly", "12-Month Savings Challenge", "Save ₹100 in January, increasing by ₹100 monthly", MONTHLY_GOAL)
)

@Composable
private fun ChallengesScreen(store: SavingsStore, refresh: Int, onChanged: () -> Unit, modifier: Modifier) {
    val now = LocalDate.now()
    val dayOfYear = if (now.year == CHALLENGE_YEAR) now.dayOfYear.coerceIn(1,365) else if (now.year < CHALLENGE_YEAR) 1 else 365
    val week = ((dayOfYear + 6) / 7).coerceAtMost(52)
    val month = if (now.year == CHALLENGE_YEAR) now.monthValue else if (now.year < CHALLENGE_YEAR) 1 else 12
    var pendingDisable by remember { mutableStateOf<ChallengeInfo?>(null) }
    var pendingDelete by remember { mutableStateOf<ChallengeInfo?>(null) }
    val states = remember(refresh) { challengeInfo.associate { it.kind to store.isEnabled(it.kind) } }
    val dailyDone = remember(refresh) { store.hasKey("daily", dayOfYear.toString()) }
    val weeklyDone = remember(refresh) { store.hasKey("weekly", week.toString()) }
    val monthlyDone = remember(refresh) { store.hasKey("monthly", month.toString()) }
    LazyColumn(modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp), contentPadding = PaddingValues(bottom = 90.dp)) {
        item { Text("CHALLENGE SETTINGS", fontSize = 22.sp, fontWeight = FontWeight.ExtraBold) }
        item { Text("Turn each savings plan on or off independently. Disabling a challenge keeps all previous deposits.", color = MaterialTheme.colorScheme.secondary, fontSize = 13.sp) }
        items(challengeInfo) { info ->
            val isOn = states[info.kind] == true
            Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(Modifier.fillMaxWidth().padding(15.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(info.title, fontWeight = FontWeight.Bold)
                            Text(info.subtitle, color = MaterialTheme.colorScheme.secondary, fontSize = 12.sp)
                        }
                        Switch(checked = isOn, onCheckedChange = { checked ->
                            if (checked) { store.setEnabled(info.kind, true); onChanged() } else pendingDisable = info
                        })
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Target ₹${inrRupees(info.goal)} • Saved ₹${inrRupees(store.totalFor(info.kind))}", fontSize = 12.sp, color = MaterialTheme.colorScheme.secondary, modifier = Modifier.weight(1f))
                        TextButton(onClick = { pendingDelete = info }) { Text("Delete history", color = MaterialTheme.colorScheme.error, fontSize = 11.sp) }
                    }
                }
            }
        }
        item { Text("TODAY'S SAVINGS", fontSize = 15.sp, fontWeight = FontWeight.Bold) }
        if (states["daily"] == true) {
            item { CheckChallenge("Today's daily saving", "Day $dayOfYear of 365 • Save ₹$dayOfYear", dailyDone) {
                if (it) store.add(dayOfYear, "daily", "Daily challenge — day $dayOfYear", dayOfYear.toString())
                onChanged()
            } }
        }
        if (states["weekly"] == true) {
            val weekAmount = week * 10
            item { CheckChallenge("This week's saving", "Week $week of 52 • Save ₹$weekAmount", weeklyDone) {
                if (it) store.add(weekAmount, "weekly", "Weekly challenge — week $week", week.toString())
                onChanged()
            } }
        }
        if (states["monthly"] == true) {
            item { CheckChallenge("This month's saving", "Month $month of 12 • Save ₹${month * 100}", monthlyDone) {
                if (it) store.add(month * 100, "monthly", "Monthly challenge — month $month", month.toString())
                onChanged()
            } }
        }
        item { Text("Bonus savings are always available and are not affected by these switches.", color = MaterialTheme.colorScheme.secondary, fontSize = 12.sp) }
    }
    pendingDisable?.let { info -> AlertDialog(
        onDismissRequest = { pendingDisable = null }, title = { Text("Disable ${info.title}?") },
        text = { Text("Future ${info.kind} challenge deposits will stop. Your existing savings and transaction history will be preserved. You can enable this challenge again later.") },
        confirmButton = { TextButton(onClick = { store.setEnabled(info.kind, false); pendingDisable = null; onChanged() }) { Text("Confirm disable", color = MaterialTheme.colorScheme.error) } },
        dismissButton = { TextButton(onClick = { pendingDisable = null }) { Text("Cancel") } }
    ) }
    pendingDelete?.let { info -> AlertDialog(
        onDismissRequest = { pendingDelete = null }, title = { Text("Permanently delete ${info.title}?") },
        text = { Text("This permanently deletes every saved deposit and history record belonging to this challenge. Other challenges and bonus savings will not be changed. This cannot be undone.") },
        confirmButton = { TextButton(onClick = { store.permanentlyDeleteChallenge(info.kind); pendingDelete = null; onChanged() }) { Text("Delete permanently", color = MaterialTheme.colorScheme.error) } },
        dismissButton = { TextButton(onClick = { pendingDelete = null }) { Text("Keep history") } }
    ) }
}

@Composable
private fun CheckChallenge(title: String, subtitle: String, done: Boolean, onCheck: (Boolean) -> Unit) {
    Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(title, fontWeight = FontWeight.Bold)
                Text(subtitle, color = MaterialTheme.colorScheme.secondary, fontSize = 12.sp)
            }
            Checkbox(checked = done, onCheckedChange = { onCheck(it) }, enabled = !done)
        }
    }
}

private enum class CalendarFilter(val label: String) { ALL("All"), DAILY("Daily"), WEEKLY("Weekly"), MONTHLY("Monthly") }
private data class CalendarMark(val kind: String, val amount: Int, val status: String, val saved: Boolean)

@Composable
private fun CalendarScreen(store: SavingsStore, refresh: Int, onChanged: () -> Unit, modifier: Modifier) {
    var shownMonth by remember { mutableStateOf(YearMonth.of(CHALLENGE_YEAR, 1)) }
    var selectedDate by remember { mutableStateOf(LocalDate.of(CHALLENGE_YEAR, 1, 1)) }
    var filter by remember { mutableStateOf(CalendarFilter.ALL) }
    val minMonth = YearMonth.of(CHALLENGE_YEAR, 1)
    val maxMonth = YearMonth.of(CHALLENGE_YEAR, 12)
    val canGoToPreviousMonth = shownMonth.isAfter(minMonth)
    val canGoToNextMonth = shownMonth.isBefore(maxMonth)
    val entries = remember(refresh) { store.entries() }
    val today = LocalDate.now()
    val enabled = remember(refresh) { mapOf("daily" to store.isEnabled("daily"), "weekly" to store.isEnabled("weekly"), "monthly" to store.isEnabled("monthly")) }
    fun marks(date: LocalDate): List<CalendarMark> {
        if (date.year != CHALLENGE_YEAR) return emptyList()
        val day = date.dayOfYear
        val week = ((day + 6) / 7).coerceAtMost(52)
        val month = date.monthValue
        val result = mutableListOf<CalendarMark>()
        if (enabled["daily"] == true && filter in listOf(CalendarFilter.ALL, CalendarFilter.DAILY)) {
            val key = day.toString(); val done = entries.any { it.kind == "daily" && it.entryKey == key }
            result += CalendarMark("daily", day, statusFor(date, done, today), done)
        }
        val weekDue = day == (if (week == 52) 365 else week * 7)
        if (weekDue && enabled["weekly"] == true && filter in listOf(CalendarFilter.ALL, CalendarFilter.WEEKLY)) {
            val key = week.toString(); val done = entries.any { it.kind == "weekly" && it.entryKey == key }
            result += CalendarMark("weekly", week * 10, statusFor(date, done, today), done)
        }
        if (date.dayOfMonth == date.lengthOfMonth() && enabled["monthly"] == true && filter in listOf(CalendarFilter.ALL, CalendarFilter.MONTHLY)) {
            val key = month.toString(); val done = entries.any { it.kind == "monthly" && it.entryKey == key }
            result += CalendarMark("monthly", month * 100, statusFor(date, done, today), done)
        }
        return result
    }
    val selectedMarks = marks(selectedDate)
    val selectedSaved = selectedMarks.filter { it.saved }.sumOf { it.amount }
    val selectedDue = selectedMarks.sumOf { it.amount }
    val firstDayOffset = (shownMonth.atDay(1).dayOfWeek.value % 7) // Sunday-first grid
    val cellCount = ((firstDayOffset + shownMonth.lengthOfMonth() + 6) / 7) * 7
    val monthEntries = entries.filter { runCatching { LocalDate.parse(it.date).let { date -> date.year == shownMonth.year && date.month == shownMonth.month } }.getOrDefault(false) }
    val monthTotal = monthEntries.sumOf { it.amount }

    LazyColumn(modifier.fillMaxSize().padding(horizontal = 14.dp), verticalArrangement = Arrangement.spacedBy(12.dp), contentPadding = PaddingValues(top = 6.dp, bottom = 90.dp)) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("SAVINGS CALENDAR", fontSize = 21.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.weight(1f))
                IconButton(
                    onClick = {
                        val target = shownMonth.minusMonths(1)
                        if (!target.isBefore(minMonth)) { shownMonth = target; selectedDate = target.atDay(1) }
                    },
                    enabled = canGoToPreviousMonth
                ) { Icon(Icons.Default.ChevronLeft, "Previous month") }
                IconButton(
                    onClick = {
                        val target = shownMonth.plusMonths(1)
                        if (!target.isAfter(maxMonth)) { shownMonth = target; selectedDate = target.atDay(1) }
                    },
                    enabled = canGoToNextMonth
                ) { Icon(Icons.Default.ChevronRight, "Next month") }
            }
        }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), shape = RoundedCornerShape(18.dp)) {
                Column(Modifier.fillMaxWidth().padding(13.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(shownMonth.month.name.lowercase().replaceFirstChar { it.titlecase(Locale.getDefault()) } + " ${shownMonth.year}", fontSize = 18.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                        TextButton(onClick = { shownMonth = YearMonth.of(CHALLENGE_YEAR, 1); selectedDate = shownMonth.atDay(1) }) { Text("2027") }
                    }
                    Row(Modifier.fillMaxWidth()) {
                        listOf("Sun","Mon","Tue","Wed","Thu","Fri","Sat").forEach { Text(it, modifier = Modifier.weight(1f), fontSize = 10.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.secondary) }
                    }
                    for (weekRow in 0 until cellCount / 7) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            for (col in 0..6) {
                                val dayNumber = weekRow * 7 + col - firstDayOffset + 1
                                if (dayNumber in 1..shownMonth.lengthOfMonth()) {
                                    val date = shownMonth.atDay(dayNumber)
                                    val dayMarks = marks(date)
                                    val hasDone = dayMarks.any { it.saved }
                                    val hasMissed = dayMarks.any { it.status == "Missed" }
                                    val isSelected = date == selectedDate
                                    val cellColor = when { isSelected -> MaterialTheme.colorScheme.primary; hasDone -> MaterialTheme.colorScheme.primaryContainer; hasMissed -> MaterialTheme.colorScheme.errorContainer; else -> MaterialTheme.colorScheme.surfaceContainerHigh }
                                    val textColor = when { isSelected -> MaterialTheme.colorScheme.onPrimary; hasDone -> MaterialTheme.colorScheme.onPrimaryContainer; hasMissed -> MaterialTheme.colorScheme.onErrorContainer; else -> MaterialTheme.colorScheme.onSurface }
                                    Surface(modifier = Modifier.weight(1f).height(43.dp).clickable { selectedDate = date }, color = cellColor, shape = RoundedCornerShape(8.dp), border = if (date == today) BorderStroke(1.dp, MaterialTheme.colorScheme.primary) else null) {
                                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                                            Text(dayNumber.toString(), fontSize = 12.sp, fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal, color = textColor)
                                            if (dayMarks.isNotEmpty()) Text(if (hasDone) "●" else if (hasMissed) "!" else "·", fontSize = 9.sp, color = textColor)
                                        }
                                    }
                                } else Spacer(Modifier.weight(1f).height(43.dp))
                            }
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        LegendDot(Color(0xFF20834D), "Completed"); LegendDot(Color(0xFFCC5147), "Missed"); LegendDot(MaterialTheme.colorScheme.secondary, "Upcoming")
                    }
                }
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp), modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())) {
                CalendarFilter.values().forEach { item -> FilterChip(selected = filter == item, onClick = { filter = item }, label = { Text(item.label, fontSize = 11.sp) }) }
            }
        }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), shape = RoundedCornerShape(18.dp)) {
                Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    Text("${selectedDate.dayOfMonth} ${selectedDate.month.name.lowercase().replaceFirstChar { it.titlecase(Locale.getDefault()) }} ${selectedDate.year}", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    if (selectedMarks.isEmpty()) Text("No scheduled savings for this date under the selected filter.", color = MaterialTheme.colorScheme.secondary, fontSize = 12.sp)
                    selectedMarks.forEach { mark ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text("${mark.kind.replaceFirstChar { it.titlecase() }} • ₹${mark.amount}", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                                Text(if (mark.saved) "Completed" else mark.status, fontSize = 11.sp, color = if (mark.saved) Color(0xFF20834D) else MaterialTheme.colorScheme.secondary)
                            }
                            if (!mark.saved && selectedDate.year == CHALLENGE_YEAR) {
                                TextButton(onClick = {
                                    val key = when(mark.kind) { "daily" -> selectedDate.dayOfYear.toString(); "weekly" -> ((selectedDate.dayOfYear + 6) / 7).coerceAtMost(52).toString(); else -> selectedDate.monthValue.toString() }
                                    store.add(mark.amount, mark.kind, "${mark.kind.replaceFirstChar { it.titlecase() }} challenge — ${selectedDate}", key, selectedDate)
                                    onChanged()
                                }) { Text("Record deposit") }
                            }
                        }
                    }
                    Divider()
                    Text("Scheduled: ₹${selectedDue} • Completed: ₹${selectedSaved}", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
            }
        }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), shape = RoundedCornerShape(18.dp)) {
                Column(Modifier.fillMaxWidth().padding(14.dp)) {
                    Text("${shownMonth.month.name.lowercase().replaceFirstChar { it.titlecase(Locale.getDefault()) }} summary", fontWeight = FontWeight.Bold)
                    Text("Deposits recorded in this month: ₹${inrRupees(monthTotal)}", color = MaterialTheme.colorScheme.secondary, fontSize = 12.sp)
                    Text("This includes deposits saved from all challenge types and bonus savings.", color = MaterialTheme.colorScheme.secondary, fontSize = 11.sp)
                }
            }
        }
    }
}

private fun statusFor(date: LocalDate, done: Boolean, today: LocalDate): String = when {
    done -> "Completed"
    date.isBefore(today) -> "Missed"
    else -> "Upcoming"
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Box(Modifier.size(8.dp).background(color, RoundedCornerShape(50)))
        Text(label, fontSize = 9.sp, color = MaterialTheme.colorScheme.secondary)
    }
}

@Composable
private fun HistoryScreen(store: SavingsStore, refresh: Int, onChanged: () -> Unit, modifier: Modifier) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var backupMessage by remember { mutableStateOf<String?>(null) }
    var pendingImportUri by remember { mutableStateOf<Uri?>(null) }
    var showRestoreConfirm by remember { mutableStateOf(false) }
    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) {
            val selectedUri: Uri = uri
            scope.launch {
                val ok = withContext(Dispatchers.IO) {
                    try {
                        val json = store.exportJson()
                        val out = context.contentResolver.openOutputStream(selectedUri)
                        if (out == null) false else {
                            out.use { it.write(json.toByteArray(Charsets.UTF_8)) }
                            true
                        }
                    } catch (e: Exception) {
                        false
                    }
                }
                backupMessage = if (ok) "Backup saved" else "Backup failed"
            }
        }
    }
    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            pendingImportUri = uri
            showRestoreConfirm = true
        }
    }
    val entries = remember(refresh) { store.entries() }
    val today = LocalDate.now()
    val currentMonth = YearMonth.from(today)
    val thisMonthTotal = entries.filter { entry ->
        runCatching { YearMonth.from(LocalDate.parse(entry.date)) == currentMonth }.getOrDefault(false)
    }.sumOf { it.amount }
    val bestEntry = entries.maxByOrNull { it.amount }
    val bestDateText = bestEntry?.let { entry ->
        runCatching {
            val date = LocalDate.parse(entry.date)
            "${date.dayOfMonth} ${date.month.name.lowercase().replaceFirstChar { it.titlecase(Locale.getDefault()) }} ${date.year}"
        }.getOrDefault(entry.date)
    }
    val dailyDates = entries.filter { it.kind == "daily" }.mapNotNull { entry ->
        runCatching { LocalDate.parse(entry.date) }.getOrNull()
    }.toSet()
    val streakStart = when {
        today in dailyDates -> today
        today.minusDays(1) in dailyDates -> today.minusDays(1)
        else -> null
    }
    var dailyStreak = 0
    streakStart?.let { start ->
        var streakDate = start
        while (streakDate in dailyDates) {
            dailyStreak++
            streakDate = streakDate.minusDays(1)
        }
    }
    Column(modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        Text("SAVINGS HISTORY", fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.padding(vertical = 12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp)) {
            OutlinedButton(
                onClick = { backupMessage = null; exportLauncher.launch("savemate-backup.json") },
                modifier = Modifier.weight(1f)
            ) { Text("Backup") }
            OutlinedButton(
                onClick = { backupMessage = null; importLauncher.launch(arrayOf("application/json", "text/plain")) },
                modifier = Modifier.weight(1f)
            ) { Text("Restore") }
        }
        backupMessage?.let { message ->
            Text(message, color = MaterialTheme.colorScheme.secondary, fontSize = 12.sp, modifier = Modifier.padding(bottom = 8.dp))
        }
        if (entries.isEmpty()) Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) { Text("No savings recorded yet.\nStart with your first challenge!", color = MaterialTheme.colorScheme.secondary) }
        else LazyColumn(modifier = Modifier.weight(1f).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(bottom = 90.dp)) {
            item {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), shape = RoundedCornerShape(18.dp)) {
                    Column(Modifier.fillMaxWidth().padding(15.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                        Text("SUMMARY", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("This month", fontSize = 13.sp, color = MaterialTheme.colorScheme.secondary, modifier = Modifier.weight(1f))
                            Text("₹${inrRupees(thisMonthTotal)}", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("Deposits", fontSize = 13.sp, color = MaterialTheme.colorScheme.secondary, modifier = Modifier.weight(1f))
                            Text(entries.size.toString(), fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text("Best day", fontSize = 13.sp, color = MaterialTheme.colorScheme.secondary)
                                if (bestDateText != null) Text(bestDateText, fontSize = 11.sp, color = MaterialTheme.colorScheme.secondary)
                            }
                            Text(bestEntry?.let { "₹${inrRupees(it.amount)}" } ?: "—", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("Daily streak", fontSize = 13.sp, color = MaterialTheme.colorScheme.secondary, modifier = Modifier.weight(1f))
                            Text("$dailyStreak ${if (dailyStreak == 1) "day" else "days"}", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }
            items(entries, key = { it.id }) { entry ->
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Row(Modifier.fillMaxWidth().padding(13.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(entry.label, fontWeight = FontWeight.SemiBold)
                            Text("${entry.date} • ${entry.kind.uppercase()}", color = MaterialTheme.colorScheme.secondary, fontSize = 11.sp)
                        }
                        Text("+₹${inrRupees(entry.amount)}", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                        IconButton(onClick = { store.delete(entry.id); onChanged() }) { Icon(Icons.Default.Delete, "Delete entry", tint = MaterialTheme.colorScheme.error) }
                    }
                }
            }
        }
    }
    if (showRestoreConfirm && pendingImportUri != null) AlertDialog(
        onDismissRequest = { showRestoreConfirm = false; pendingImportUri = null },
        title = { Text("Restore backup?") },
        text = { Text("Replace all current savings with this backup? This cannot be undone.") },
        confirmButton = {
            TextButton(onClick = {
                val uri = pendingImportUri
                showRestoreConfirm = false
                pendingImportUri = null
                if (uri != null) {
                    val selectedUri: Uri = uri
                    scope.launch {
                        val ok = withContext(Dispatchers.IO) {
                            try {
                                val text = context.contentResolver.openInputStream(selectedUri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
                                if (text == null) false else store.importJson(text)
                            } catch (e: Exception) {
                                false
                            }
                        }
                        backupMessage = if (ok) "Backup restored" else "Restore failed: invalid backup file"
                        if (ok) onChanged()
                    }
                }
            }) { Text("Restore") }
        },
        dismissButton = {
            TextButton(onClick = { showRestoreConfirm = false; pendingImportUri = null }) { Text("Cancel") }
        }
    )
}
