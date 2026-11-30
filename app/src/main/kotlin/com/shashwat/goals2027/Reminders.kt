package com.shashwat.goals2027

import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import java.time.DayOfWeek
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.temporal.TemporalAdjusters

object Reminders {
    private fun nextAt(now: LocalDateTime, dow: DayOfWeek, hour: Int): LocalDateTime {
        val day = now.toLocalDate().with(TemporalAdjusters.nextOrSame(dow))
        var t = day.atTime(hour, 0)
        if (!t.isAfter(now)) t = day.plusWeeks(1).atTime(hour, 0)
        return t
    }

    fun nextTrigger(now: LocalDateTime): LocalDateTime {
        val a = nextAt(now, DayOfWeek.SUNDAY, 18)
        val b = nextAt(now, DayOfWeek.MONDAY, 9)
        return if (a.isBefore(b)) a else b
    }

    fun schedule(ctx: Context) {
        val am = ctx.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val pi = PendingIntent.getBroadcast(
            ctx, 1, Intent(ctx, ReminderReceiver::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val at = nextTrigger(LocalDateTime.now()).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi)
    }

    fun notifyDue(ctx: Context) {
        val nm = ctx.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channelId = "weekly"
        nm.createNotificationChannel(
            NotificationChannel(channelId, "Weekly check-in", NotificationManager.IMPORTANCE_HIGH)
        )
        val open = PendingIntent.getActivity(
            ctx, 2, Intent(ctx, MainActivity::class.java).putExtra("checkin", true),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val n = Notification.Builder(ctx, channelId)
            .setSmallIcon(android.R.drawable.star_on)
            .setContentTitle("Weekly check-in is due")
            .setContentText("Two minutes: update your goals and review the week.")
            .setContentIntent(open)
            .setAutoCancel(true)
            .build()
        nm.notify(77, n)
    }
}

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        Store.init(context)
        if (Logic.checkInDue() != null) Reminders.notifyDue(context)
        Reminders.schedule(context)
    }
}

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        Reminders.schedule(context)
    }
}
