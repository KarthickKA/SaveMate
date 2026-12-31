package com.savemate2027

import android.content.Context
import android.content.Intent
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.updateAll
import androidx.glance.background
import androidx.glance.layout.*
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.action.clickable
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.text.FontWeight

class SavingsWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val store = SavingsStore(context)
        val total = store.total()
        // Target follows the challenge enable switches, matching the Home dashboard.
        val goal = (if (store.isEnabled("daily")) DAILY_GOAL else 0) +
            (if (store.isEnabled("weekly")) WEEKLY_GOAL else 0) +
            (if (store.isEnabled("monthly")) MONTHLY_GOAL else 0) + BONUS_GOAL
        val percent = if (goal == 0) 0 else (total * 100 / goal).coerceIn(0, 100)
        provideContent {
            Column(
                modifier = GlanceModifier.fillMaxSize().background(ColorProvider(Color(0xFF10231B)))
                    .cornerRadius(20.dp).padding(14.dp)
                    .clickable(actionStartActivity(Intent(context, MainActivity::class.java))),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("SAVEMATE 2027", style = TextStyle(color = ColorProvider(Color(0xFFB8F5CC)), fontSize = 12.sp, fontWeight = FontWeight.Bold))
                Spacer(GlanceModifier.height(5.dp))
                Text("₹${"%,d".format(total)}", style = TextStyle(color = ColorProvider(Color.White), fontSize = 25.sp, fontWeight = FontWeight.Bold))
                Text("of ₹${"%,d".format(goal)} • $percent% complete", style = TextStyle(color = ColorProvider(Color(0xFFC6D7CC)), fontSize = 11.sp))
                Spacer(GlanceModifier.height(8.dp))
                Row(GlanceModifier.fillMaxWidth().height(7.dp).background(ColorProvider(Color(0xFF355447))).cornerRadius(8.dp)) {
                    Box(GlanceModifier.fillMaxHeight().width((120f * percent / 100f).dp).background(ColorProvider(Color(0xFF62D88B))).cornerRadius(8.dp)) {}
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
