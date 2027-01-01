package com.savemate2027

import android.content.Context
import android.content.Intent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.LocalSize
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.state.updateAppWidgetState
import androidx.glance.background
import androidx.glance.currentState
import androidx.glance.layout.*
import androidx.glance.state.PreferencesGlanceStateDefinition
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class WidgetData(val total: Int, val goal: Int, val percent: Int)

/**
 * Single place that computes the numbers shown on the home-screen widget and
 * pushes them into Glance state so an already-placed widget recomposes immediately
 * after a toggle / deposit / delete.
 */
object WidgetState {
    val TOTAL = intPreferencesKey("total")
    val GOAL = intPreferencesKey("goal")
    val PERCENT = intPreferencesKey("percent")

    fun load(store: SavingsStore): WidgetData {
        val total = store.total()
        // Target follows the challenge enable switches, matching the Home dashboard.
        val goal = (if (store.isEnabled("daily")) DAILY_GOAL else 0) +
            (if (store.isEnabled("weekly")) WEEKLY_GOAL else 0) +
            (if (store.isEnabled("monthly")) MONTHLY_GOAL else 0) + BONUS_GOAL
        val percent = if (goal == 0) 0 else (total * 100 / goal).coerceIn(0, 100)
        return WidgetData(total, goal, percent)
    }

    /** Recompute from SQLite, persist into every widget instance's state, and refresh it. */
    suspend fun sync(context: Context) = withContext(Dispatchers.IO) {
        val appContext = context.applicationContext
        val data = load(SavingsStore(appContext))
        val manager = GlanceAppWidgetManager(appContext)
        val ids = manager.getGlanceIds(SavingsWidget::class.java)
        ids.forEach { id ->
            updateAppWidgetState(appContext, id) { prefs ->
                prefs[TOTAL] = data.total
                prefs[GOAL] = data.goal
                prefs[PERCENT] = data.percent
            }
            SavingsWidget().update(appContext, id)
        }
        // Re-evaluate the daily reminder too, so it updates / clears right after a change.
        ReminderManager.checkAndNotify(appContext)
    }
}

class SavingsWidget : GlanceAppWidget() {

    override val stateDefinition = PreferencesGlanceStateDefinition

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        // Used only for the very first render before Glance state has been populated.
        val initial = WidgetState.load(SavingsStore(context))
        provideContent {
            val prefs = currentState<Preferences>()
            val total = prefs[WidgetState.TOTAL] ?: initial.total
            val goal = prefs[WidgetState.GOAL] ?: initial.goal
            val percent = prefs[WidgetState.PERCENT] ?: initial.percent

            Column(
                modifier = GlanceModifier.fillMaxSize().background(ColorProvider(Color(0xFF10231B)))
                    .cornerRadius(20.dp).padding(14.dp)
                    .clickable(actionStartActivity(Intent(context, MainActivity::class.java))),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("SAVEMATE 2027", style = TextStyle(color = ColorProvider(Color(0xFFB8F5CC)), fontSize = 12.sp, fontWeight = FontWeight.Bold))
                Spacer(GlanceModifier.height(5.dp))
                Text("₹${inrRupees(total)}", style = TextStyle(color = ColorProvider(Color.White), fontSize = 25.sp, fontWeight = FontWeight.Bold))
                Text("of ₹${inrRupees(goal)} • $percent% complete", style = TextStyle(color = ColorProvider(Color(0xFFC6D7CC)), fontSize = 11.sp))
                Spacer(GlanceModifier.height(8.dp))
                // Custom proportional bar (plain Boxes) instead of the platform
                // ProgressBar, which some launchers render incorrectly.
                // Fill width is derived from the actual widget width (minus the
                // column's 14dp padding on each side), with a nominal fallback.
                val trackWidth = LocalSize.current.width - 28.dp
                val effectiveTrackWidth = if (trackWidth > 0.dp) trackWidth else 272.dp
                Row(
                    modifier = GlanceModifier.fillMaxWidth().height(7.dp)
                        .background(ColorProvider(Color(0xFF355447))).cornerRadius(8.dp)
                ) {
                    if (percent > 0) {
                        Box(
                            modifier = GlanceModifier.width(effectiveTrackWidth * (percent / 100f)).fillMaxHeight()
                                .background(ColorProvider(Color(0xFF62D88B))).cornerRadius(8.dp)
                        ) {}
                    }
                }
                Spacer(GlanceModifier.height(6.dp))
                Text("Tap to open your savings tracker", style = TextStyle(color = ColorProvider(Color(0xFFC6D7CC)), fontSize = 10.sp))
            }
        }
    }
}

class SavingsWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = SavingsWidget()
}
