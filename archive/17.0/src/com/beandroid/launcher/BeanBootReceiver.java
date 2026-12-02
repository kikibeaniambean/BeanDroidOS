package com.beandroid.launcher;

import android.content.*;
import android.provider.Settings;

public class BeanBootReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context ctx, Intent i) {
        if (Settings.canDrawOverlays(ctx)) {
            ctx.startForegroundService(new Intent(ctx, BeanNavService.class));
        }
    }
}
