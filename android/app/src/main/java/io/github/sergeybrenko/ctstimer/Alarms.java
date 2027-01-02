package io.github.sergeybrenko.ctstimer;

import android.app.AlarmManager;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Build;

import org.json.JSONObject;

import java.util.Map;

/**
 * Уведомления через системный будильник: срабатывают, даже если приложение
 * закрыто. Поставленные будильники хранятся в SharedPreferences, чтобы
 * восстановить их после перезагрузки телефона (BootReceiver).
 */
final class Alarms {
    private static final String PREFS = "alarms";
    private static final String CHANNEL = "ready";

    private Alarms() {}

    private static SharedPreferences prefs(Context c) {
        return c.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    static void schedule(Context c, String tab, long at, String title, String body) {
        try {
            JSONObject o = new JSONObject().put("at", at).put("title", title).put("body", body);
            prefs(c).edit().putString(tab, o.toString()).apply();
        } catch (Exception ignored) {
        }
        set(c, tab, at, title, body);
    }

    private static void set(Context c, String tab, long at, String title, String body) {
        AlarmManager am = c.getSystemService(AlarmManager.class);
        PendingIntent pi = alarmIntent(c, tab, title, body);
        if (Build.VERSION.SDK_INT < 31 || am.canScheduleExactAlarms()) {
            am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi);
        } else {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi);
        }
    }

    static void cancel(Context c, String tab) {
        prefs(c).edit().remove(tab).apply();
        c.getSystemService(AlarmManager.class).cancel(alarmIntent(c, tab, "", ""));
    }

    static void forget(Context c, String tab) {
        prefs(c).edit().remove(tab).apply();
    }

    /** После перезагрузки или обновления приложения будильники нужно поставить заново */
    static void rescheduleAll(Context c) {
        long now = System.currentTimeMillis();
        for (Map.Entry<String, ?> e : prefs(c).getAll().entrySet()) {
            try {
                JSONObject o = new JSONObject(String.valueOf(e.getValue()));
                long at = o.getLong("at");
                if (at < now - 10 * 60_000L) {
                    forget(c, e.getKey()); // давно прошло — не напоминаем
                    continue;
                }
                set(c, e.getKey(), at, o.getString("title"), o.getString("body"));
            } catch (Exception ignored) {
                forget(c, e.getKey());
            }
        }
    }

    private static PendingIntent alarmIntent(Context c, String tab, String title, String body) {
        Intent i = new Intent(c, AlarmReceiver.class)
                .setAction("cts.alarm." + tab)
                .putExtra("tab", tab)
                .putExtra("title", title)
                .putExtra("body", body);
        return PendingIntent.getBroadcast(c, tab.hashCode(), i,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    static void notifyNow(Context c, String tab, String title, String body) {
        NotificationManager nm = c.getSystemService(NotificationManager.class);
        if (nm.getNotificationChannel(CHANNEL) == null) {
            NotificationChannel ch = new NotificationChannel(CHANNEL, "Готовность", NotificationManager.IMPORTANCE_HIGH);
            ch.setDescription("Отсчёт на вкладке дошёл до нуля");
            ch.enableVibration(true);
            ch.setVibrationPattern(new long[]{0, 200, 100, 200});
            nm.createNotificationChannel(ch);
        }
        Intent open = new Intent(c, MainActivity.class)
                .putExtra("tab", tab)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        PendingIntent pi = PendingIntent.getActivity(c, tab.hashCode(), open,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        Notification n = new Notification.Builder(c, CHANNEL)
                .setSmallIcon(R.drawable.ic_notify)
                .setColor(0xFF3DDC97)
                .setContentTitle(title)
                .setContentText(body)
                .setCategory(Notification.CATEGORY_REMINDER)
                .setAutoCancel(true)
                .setContentIntent(pi)
                .build();
        nm.notify(tab.hashCode(), n);
    }
}
