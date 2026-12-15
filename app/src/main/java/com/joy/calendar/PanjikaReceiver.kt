package com.joy.calendar

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import java.time.LocalDate
import java.util.Calendar

class PanjikaReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        if (!CalendarStore.isPanjikaReminderEnabled(context)) return

        val today = LocalDate.now()
        val panjika = HinduPanjika.forDate(today)
        val festivals = CalendarStore.hinduFestivalsOn(today)

        val lines = ArrayList<String>()
        if (panjika.isEkadashi) lines.add("🙏 আজ একাদশী (${panjika.paksha})")
        if (panjika.isPurnima) lines.add("🌕 আজ পূর্ণিমা (${panjika.paksha})")
        if (panjika.isAmavasya) lines.add("🌑 আজ অমাবস্যা (${panjika.paksha})")
        for (f in festivals) lines.add("🪔 ${f.title}")

        if (lines.isEmpty()) return

        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= 26) {
            val ch = NotificationChannel(CHANNEL_ID, "পঞ্জিকা রিমাইন্ডার", NotificationManager.IMPORTANCE_DEFAULT)
            nm.createNotificationChannel(ch)
        }

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pi = PendingIntent.getActivity(
            context,
            202,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val title = lines.first()
        val body = if (lines.size > 1) lines.drop(1).joinToString(" • ") else panjika.summary

        val builder = if (Build.VERSION.SDK_INT >= 26) {
            android.app.Notification.Builder(context, CHANNEL_ID)
        } else {
            @Suppress("DEPRECATION")
            android.app.Notification.Builder(context)
        }
        builder.setSmallIcon(android.R.mipmap.sym_def_app_icon)
            .setContentTitle(title)
            .setContentText(body)
            .setContentIntent(pi)
            .setAutoCancel(true)

        nm.notify(NOTIF_ID, builder.build())
    }

    companion object {
        private const val CHANNEL_ID = "panjika_reminders"
        private const val NOTIF_ID = 7001

        fun scheduleDaily(context: Context, enabled: Boolean) {
            val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            val intent = Intent(context, PanjikaReceiver::class.java)
            val pi = PendingIntent.getBroadcast(
                context,
                7002,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            if (!enabled) {
                am.cancel(pi)
                return
            }
            val cal = Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, 6)
                set(Calendar.MINUTE, 30)
                set(Calendar.SECOND, 0)
                if (timeInMillis <= System.currentTimeMillis()) {
                    add(Calendar.DAY_OF_YEAR, 1)
                }
            }
            am.setInexactRepeating(
                AlarmManager.RTC_WAKEUP,
                cal.timeInMillis,
                AlarmManager.INTERVAL_DAY,
                pi
            )
        }
    }
}
