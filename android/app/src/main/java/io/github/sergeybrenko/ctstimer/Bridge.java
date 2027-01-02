package io.github.sergeybrenko.ctstimer;

import android.app.AlarmManager;
import android.content.Context;
import android.os.Build;
import android.webkit.JavascriptInterface;

import org.json.JSONObject;

/** Методы, которые сайт вызывает как window.CtsAndroid.* */
public class Bridge {
    private final MainActivity act;
    private final Context ctx;

    Bridge(MainActivity act) {
        this.act = act;
        this.ctx = act.getApplicationContext();
    }

    @JavascriptInterface
    public String info() {
        try {
            JSONObject o = new JSONObject();
            o.put("version", ctx.getPackageManager().getPackageInfo(ctx.getPackageName(), 0).versionName);
            o.put("notifications", act.notificationsEnabled());
            AlarmManager am = ctx.getSystemService(AlarmManager.class);
            o.put("exact", Build.VERSION.SDK_INT < 31 || am.canScheduleExactAlarms());
            return o.toString();
        } catch (Exception e) {
            return "{}";
        }
    }

    @JavascriptInterface
    public void requestPermission() {
        act.runOnUiThread(act::requestNotificationPermission);
    }

    @JavascriptInterface
    public void openSettings() {
        act.runOnUiThread(act::openNotificationSettings);
    }

    /** Поставить уведомление вкладки на время at (мс с 1970), заменив прежнее */
    @JavascriptInterface
    public void schedule(String tab, double at, String title, String body) {
        Alarms.schedule(ctx, tab, (long) at, title, body);
    }

    @JavascriptInterface
    public void cancel(String tab) {
        Alarms.cancel(ctx, tab);
    }

    /** Уведомление сразу и через 10 секунд — второе проверяет будильник */
    @JavascriptInterface
    public void test() {
        Alarms.notifyNow(ctx, "test", "Тест", "Уведомления работают");
        Alarms.schedule(ctx, "test2", System.currentTimeMillis() + 10_000,
                "Тест через 10 секунд", "Будильник сработал — уведомления придут и при закрытом приложении");
    }
}
