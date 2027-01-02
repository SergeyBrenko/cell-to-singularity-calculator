package io.github.sergeybrenko.ctstimer;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** Будильник сработал — показываем уведомление */
public class AlarmReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context c, Intent i) {
        String tab = i.getStringExtra("tab");
        if (tab == null) return;
        Alarms.forget(c, tab);
        Alarms.notifyNow(c, tab, i.getStringExtra("title"), i.getStringExtra("body"));
    }
}
