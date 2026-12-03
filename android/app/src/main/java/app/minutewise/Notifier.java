package app.minutewise;

import android.Manifest;
import android.app.AlarmManager;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.os.Build;

import java.util.Calendar;

/** Shows notifications and receives the alarms for focus ends, unwind caps, breaks and hourly check-ins. */
public class Notifier extends BroadcastReceiver {
    static final String CHANNEL = "minutewise";
    static final String PREFS = "minutewise";

    static void ensureChannel(Context c) {
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationChannel ch = new NotificationChannel(CHANNEL, "Reminders", NotificationManager.IMPORTANCE_HIGH);
            ch.setDescription("Hourly check-ins, focus timers, breaks and unwind limits");
            c.getSystemService(NotificationManager.class).createNotificationChannel(ch);
        }
    }

    static void show(Context c, String title, String body, String open, int id) {
        ensureChannel(c);
        if (Build.VERSION.SDK_INT >= 33
                && c.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            return;
        }
        Intent i = new Intent(c, MainActivity.class);
        i.putExtra("open", open);
        i.setFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP | Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK);
        PendingIntent pi = PendingIntent.getActivity(c, id, i,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        Notification.Builder nb = Build.VERSION.SDK_INT >= 26
                ? new Notification.Builder(c, CHANNEL)
                : new Notification.Builder(c);
        nb.setSmallIcon(R.drawable.ic_stat)
                .setContentTitle(title == null ? "Minutewise" : title)
                .setContentText(body == null ? "" : body)
                .setStyle(new Notification.BigTextStyle().bigText(body == null ? "" : body))
                .setAutoCancel(true)
                .setContentIntent(pi);
        if (Build.VERSION.SDK_INT < 26) {
            nb.setPriority(Notification.PRIORITY_HIGH).setDefaults(Notification.DEFAULT_ALL);
        }
        c.getSystemService(NotificationManager.class).notify(id, nb.build());
    }

    private static PendingIntent alarmIntent(Context c, String id, String title, String body, int flags) {
        Intent i = new Intent(c, Notifier.class);
        i.setAction("app.minutewise.ALARM." + id);
        i.putExtra("id", id);
        if (title != null) {
            i.putExtra("title", title);
            i.putExtra("body", body);
        }
        return PendingIntent.getBroadcast(c, id.hashCode(), i, flags | PendingIntent.FLAG_IMMUTABLE);
    }

    private static void setAlarm(Context c, long at, PendingIntent pi) {
        AlarmManager am = c.getSystemService(AlarmManager.class);
        try {
            if (Build.VERSION.SDK_INT >= 31 && !am.canScheduleExactAlarms()) {
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi);
            } else {
                am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi);
            }
        } catch (SecurityException e) {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi);
        }
    }

    static void schedule(Context c, String id, long at, String title, String body) {
        if (at <= System.currentTimeMillis()) return;
        setAlarm(c, at, alarmIntent(c, id, title, body, PendingIntent.FLAG_UPDATE_CURRENT));
    }

    static void cancel(Context c, String id) {
        PendingIntent pi = alarmIntent(c, id, null, null, PendingIntent.FLAG_NO_CREATE);
        if (pi != null) {
            c.getSystemService(AlarmManager.class).cancel(pi);
            pi.cancel();
        }
    }

    static void setHourly(Context c, boolean on) {
        c.getSharedPreferences(PREFS, 0).edit().putBoolean("hourly", on).apply();
        cancel(c, "hourly");
        if (on) scheduleNextHour(c);
    }

    static void scheduleNextHour(Context c) {
        Calendar cal = Calendar.getInstance();
        cal.add(Calendar.HOUR_OF_DAY, 1);
        cal.set(Calendar.MINUTE, 0);
        cal.set(Calendar.SECOND, 0);
        cal.set(Calendar.MILLISECOND, 0);
        setAlarm(c, cal.getTimeInMillis(), alarmIntent(c, "hourly", null, null, PendingIntent.FLAG_UPDATE_CURRENT));
    }

    private static int minutes(String hhmm, int fallback) {
        try {
            String[] p = hhmm.split(":");
            return Integer.parseInt(p[0]) * 60 + Integer.parseInt(p[1]);
        } catch (Exception e) {
            return fallback;
        }
    }

    /** True while the person is meant to be asleep, so check-ins stay quiet. */
    static boolean isQuiet(Context c) {
        SharedPreferences p = c.getSharedPreferences(PREFS, 0);
        int sleep = minutes(p.getString("sleep", "23:00"), 23 * 60);
        int wake = minutes(p.getString("wake", "07:00"), 7 * 60);
        Calendar now = Calendar.getInstance();
        int m = now.get(Calendar.HOUR_OF_DAY) * 60 + now.get(Calendar.MINUTE);
        if (sleep == wake) return false;
        return sleep > wake ? (m >= sleep || m < wake) : (m >= sleep && m < wake);
    }

    @Override
    public void onReceive(Context c, Intent intent) {
        String id = intent.getStringExtra("id");
        if (id == null) return;
        if ("hourly".equals(id)) {
            boolean on = c.getSharedPreferences(PREFS, 0).getBoolean("hourly", true);
            if (on && !isQuiet(c)) {
                show(c, "Hourly check-in", "What did the last hour go to? Tap to log it.", "checkin", 1001);
            }
            if (on) scheduleNextHour(c);
            return;
        }
        show(c, intent.getStringExtra("title"), intent.getStringExtra("body"),
                "focus".equals(id) ? "focus" : "app", 2000 + Math.abs(id.hashCode() % 1000));
    }
}
