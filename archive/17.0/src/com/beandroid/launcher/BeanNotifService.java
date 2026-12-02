package com.beandroid.launcher;

import android.app.Notification;
import android.service.notification.*;
import org.json.*;

public class BeanNotifService extends NotificationListenerService {
    public static BeanNotifService instance;
    @Override public void onListenerConnected() { super.onListenerConnected(); instance = this; }
    @Override public void onListenerDisconnected() { super.onListenerDisconnected(); instance = null; }
    public String getActiveJson() {
        JSONArray arr = new JSONArray();
        try {
            for (StatusBarNotification sbn : getActiveNotifications()) {
                Notification n = sbn.getNotification();
                if (n == null || n.extras == null) continue;
                String title = String.valueOf(n.extras.getCharSequence(Notification.EXTRA_TITLE, ""));
                String text = String.valueOf(n.extras.getCharSequence(Notification.EXTRA_TEXT, ""));
                if (title.isEmpty() && text.isEmpty()) continue;
                JSONObject o = new JSONObject();
                o.put("key", sbn.getKey()); o.put("pkg", sbn.getPackageName()); o.put("title", title); o.put("text", text);
                arr.put(o);
            }
        } catch (Exception ignored) {}
        return arr.toString();
    }
}
