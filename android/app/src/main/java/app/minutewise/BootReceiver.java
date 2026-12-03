package app.minutewise;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** Restores the hourly check-in alarm after a reboot or an app update. */
public class BootReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context c, Intent intent) {
        String a = intent.getAction();
        if (Intent.ACTION_BOOT_COMPLETED.equals(a) || Intent.ACTION_MY_PACKAGE_REPLACED.equals(a)) {
            if (c.getSharedPreferences(Notifier.PREFS, 0).getBoolean("hourly", true)) {
                Notifier.scheduleNextHour(c);
            }
        }
    }
}
