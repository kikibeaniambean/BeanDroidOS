package com.beandroid.launcher;

import android.app.*;
import android.content.*;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.os.*;
import android.provider.Settings;
import android.view.*;
import android.widget.*;
import org.json.*;

public class BeanNavService extends Service {
    private WindowManager wm;
    private LinearLayout bar, notifBox, shadeCard;
    private FrameLayout shadeBackdrop;
    private View topStrip, bottomStrip;
    private float startY, botStartY;
    private boolean inLauncher = true, barShown = true;
    private final Handler navHandler = new Handler(Looper.getMainLooper());
    private final Runnable hideNavTask = () -> {
        if (!inLauncher && bar != null && barShown) {
            barShown = false;
            bar.animate().translationY(76f).setDuration(220).start();
        }
    };
    private void showNavTemp() {
        if (bar == null) return;
        barShown = true;
        bar.animate().translationY(0f).setDuration(200).start();
        navHandler.removeCallbacks(hideNavTask);
        if (!inLauncher) navHandler.postDelayed(hideNavTask, 3000);
    }
    private boolean wifiOn = true, btOn = false, airOn = false, rotOn = true, darkOn = true;

    @Override
    public IBinder onBind(Intent i) { return null; }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent != null && "PLAY_SFX".equals(intent.getAction())) { int k = intent.getIntExtra("K", 2); playToneId(k == 0 ? sfxOpen : k == 1 ? sfxClose : k == 3 ? sfxShutter : sfxClick); return START_STICKY; }
        if (intent != null && "STOP".equals(intent.getAction())) { stopSelf(); return START_NOT_STICKY; }
        if (intent != null && "LAUNCHER_STATE".equals(intent.getAction())) {
            inLauncher = intent.getBooleanExtra("ACTIVE", false);
            if (inLauncher) { navHandler.removeCallbacks(hideNavTask); showNavTemp(); }
            else { navHandler.removeCallbacks(hideNavTask); navHandler.postDelayed(hideNavTask, 600); }
            return START_STICKY;
        }
        if (bar != null || !Settings.canDrawOverlays(this)) return START_STICKY;
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationChannel ch = new NotificationChannel("bean_os", "Beandroid System Bar", NotificationManager.IMPORTANCE_MIN);
            ((NotificationManager) getSystemService(NOTIFICATION_SERVICE)).createNotificationChannel(ch);
            Notification n = new Notification.Builder(this, "bean_os").setContentTitle("Beandroid OS Active").setSmallIcon(android.R.drawable.ic_dialog_info).build();
            startForeground(101, n);
        }
        wm = (WindowManager) getSystemService(WINDOW_SERVICE);

        bar = new LinearLayout(this);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setGravity(Gravity.CENTER);
        bar.setBackgroundColor(Color.parseColor("#DC070B13"));
        bar.setPadding(20, 4, 20, 4);
        bar.addView(makeNavBtn("◁", "#FFFFFF", v -> { playSfx(24, 30); showNavTemp(); runSu("input keyevent 4"); }));
        bar.addView(makeNavBtn("○", "#00E676", v -> { playSfx(25, 45); hideShade(); openBeanAction("HOME"); }));
        bar.addView(makeNavBtn("▢", "#FFFFFF", v -> { playSfx(24, 30); showNavTemp(); hideShade(); new Thread(() -> { try { Runtime.getRuntime().exec(new String[]{"su", "-c", "input keyevent 187"}).waitFor(); } catch (Exception ignored) {} }).start(); }));
        bar.addView(makeNavBtn("📁", "#FFFFFF", v -> { playSfx(24, 30); showNavTemp(); hideShade(); openBeanAction("FOLDERS"); }));
        bar.addView(makeNavBtn("⚙️", "#FFFFFF", v -> { playSfx(24, 30); showNavTemp(); hideShade(); openBeanAction("SETTINGS"); }));
        bar.addView(makeNavBtn("🔒", "#FFD600", v -> { playSfx(28, 50); hideShade(); openBeanAction("LOCK"); }));

        WindowManager.LayoutParams lp = new WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT, 68, WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_ALT_FOCUSABLE_IM,
            PixelFormat.TRANSLUCENT
        );
        lp.gravity = Gravity.BOTTOM;
        if (Build.VERSION.SDK_INT >= 30) lp.setFitInsetsTypes(WindowInsets.Type.ime());
        wm.addView(bar, lp);
        initSfx();

        topStrip = new View(this);
        topStrip.setBackgroundColor(Color.TRANSPARENT);
        topStrip.setOnTouchListener((v, ev) -> {
            if (ev.getAction() == MotionEvent.ACTION_DOWN) { startY = ev.getRawY(); return true; }
            if (ev.getAction() == MotionEvent.ACTION_MOVE && (ev.getRawY() - startY) > 26f && shadeBackdrop == null) {
                runSu("cmd statusbar collapse");
                playToneId(sfxOpen);
                showGlassShade();
                return true;
            }
            return true;
        });
        WindowManager.LayoutParams tp = new WindowManager.LayoutParams(
            720, 76, WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT
        );
        tp.gravity = Gravity.TOP | Gravity.CENTER_HORIZONTAL;
        if (Build.VERSION.SDK_INT >= 30) tp.setFitInsetsTypes(0);
        wm.addView(topStrip, tp);

        bottomStrip = new View(this);
        bottomStrip.setBackgroundColor(Color.TRANSPARENT);
        bottomStrip.setOnTouchListener((v, ev) -> {
            if (barShown) return false;
            int act = ev.getActionMasked();
            if (act == MotionEvent.ACTION_DOWN) { botStartY = ev.getRawY(); return true; }
            if (act == MotionEvent.ACTION_MOVE && (botStartY - ev.getRawY()) > 24f) {
                botStartY = ev.getRawY();
                showNavTemp();
                return true;
            }
            return true;
        });
        WindowManager.LayoutParams bp = new WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT, 28, WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT
        );
        bp.gravity = Gravity.BOTTOM;
        if (Build.VERSION.SDK_INT >= 30) bp.setFitInsetsTypes(0);
        wm.addView(bottomStrip, bp);

        new Thread(() -> { try { Runtime.getRuntime().exec(new String[]{"su", "-c", "cmd statusbar collapse; cmd statusbar send-disable-flag statusbar-expansion quick-settings notification-peek; sleep infinity"}).waitFor(); } catch (Exception ignored) {} }).start();
        return START_STICKY;
    }
    private android.media.ToneGenerator tg;
    private void playSfx(int tone, int ms) {
        try {
            if (tg == null) tg = new android.media.ToneGenerator(android.media.AudioManager.STREAM_MUSIC, 85);
            tg.startTone(tone, ms);
        } catch (Exception ignored) {}
    }
    private android.media.SoundPool spSfx;
    private int sfxOpen, sfxClose, sfxClick, sfxShutter;
    private void initSfx() {
        if (spSfx != null) return;
        android.media.AudioAttributes aa = new android.media.AudioAttributes.Builder()
            .setUsage(android.media.AudioAttributes.USAGE_ALARM)
            .setContentType(android.media.AudioAttributes.CONTENT_TYPE_SONIFICATION).build();
        spSfx = new android.media.SoundPool.Builder().setMaxStreams(6).setAudioAttributes(aa).build();
        spSfx.setOnLoadCompleteListener((sp, id, st) -> { if (id == sfxOpen) sp.play(id, 1f, 1f, 1, 0, 1f); });
        sfxOpen = makeWav(320, 860, 130);
        sfxClose = makeWav(820, 290, 110);
        sfxClick = makeWav(680, 980, 45);
        sfxShutter = makeWav(1500, 350, 75);
    }
    private int makeWav(double f1, double f2, int ms) {
        try {
            int sr = 22050, n = (sr * ms) / 1000, dataLen = n * 2;
            java.io.ByteArrayOutputStream out = new java.io.ByteArrayOutputStream();
            out.write("RIFF".getBytes()); writeInt(out, 36 + dataLen); out.write("WAVEfmt ".getBytes());
            writeInt(out, 16); writeShort(out, 1); writeShort(out, 1); writeInt(out, sr);
            writeInt(out, sr * 2); writeShort(out, 2); writeShort(out, 16);
            out.write("data".getBytes()); writeInt(out, dataLen);
            double ph = 0;
            for (int i = 0; i < n; i++) {
                double t = (double) i / n, f = f1 + (f2 - f1) * t, env = Math.sin(Math.PI * t);
                ph += 2.0 * Math.PI * f / sr;
                short v = (short) (Math.sin(ph) * env * 22000);
                out.write(v & 0xff); out.write((v >> 8) & 0xff);
            }
            java.io.File tmp = java.io.File.createTempFile("bsfx", ".wav", getCacheDir());
            java.io.FileOutputStream fos = new java.io.FileOutputStream(tmp);
            fos.write(out.toByteArray()); fos.close();
            int id = spSfx.load(tmp.getAbsolutePath(), 1);
            tmp.deleteOnExit();
            return id;
        } catch (Exception e) { return 0; }
    }
    private void writeInt(java.io.OutputStream o, int v) throws Exception { o.write(v&255); o.write((v>>8)&255); o.write((v>>16)&255); o.write((v>>24)&255); }
    private void writeShort(java.io.OutputStream o, int v) throws Exception { o.write(v&255); o.write((v>>8)&255); }
    private void playToneId(int id) { initSfx(); if (spSfx != null && id != 0) spSfx.play(id, 1f, 1f, 1, 0, 1f); }
    private void showGlassShade() {
        if (shadeBackdrop != null) { hideShade(); return; }
        shadeBackdrop = new FrameLayout(this);
        shadeBackdrop.setBackgroundColor(Color.parseColor("#6603060E"));
        shadeBackdrop.setOnClickListener(v -> hideShade());

        LinearLayout card = new LinearLayout(this); shadeCard = card;
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(36, 32, 36, 32);
        card.setClickable(true);
        GradientDrawable cardBg = new GradientDrawable();
        cardBg.setColor(Color.parseColor("#B80A0F1A")); cardBg.setCornerRadius(44f); cardBg.setStroke(2, Color.parseColor("#38FFFFFF"));
        card.setBackground(cardBg);

        LinearLayout header = new LinearLayout(this); header.setGravity(Gravity.CENTER_VERTICAL);
        TextView title = new TextView(this); title.setText("🎛️ Beandroid Control & Notification Shade");
        title.setTextColor(Color.parseColor("#00E676")); title.setTextSize(16f); title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        header.addView(title); header.addView(makeChip("▲ Close", "#FFFFFF", v -> hideShade(), false));
        card.addView(header);

        LinearLayout r1 = new LinearLayout(this); r1.setPadding(0, 22, 0, 10);
        r1.addView(makeChip("📶 Wi-Fi: ON", "#FFFFFF", v -> { wifiOn = !wifiOn; ((TextView)v).setText("📶 Wi-Fi: " + (wifiOn ? "ON" : "OFF")); runSu("svc wifi " + (wifiOn ? "enable" : "disable")); }, true));
        r1.addView(makeChip("🔵 Bluetooth: OFF", "#FFFFFF", v -> { btOn = !btOn; ((TextView)v).setText("🔵 Bluetooth: " + (btOn ? "ON" : "OFF")); runSu("svc bluetooth " + (btOn ? "enable" : "disable")); }, true));
        r1.addView(makeChip("✈️ Airplane: OFF", "#FFFFFF", v -> { airOn = !airOn; ((TextView)v).setText("✈️ Airplane: " + (airOn ? "ON" : "OFF")); runSu("cmd connectivity airplane-mode " + (airOn ? "enable" : "disable")); }, true));
        card.addView(r1);

        LinearLayout r2 = new LinearLayout(this); r2.setPadding(0, 0, 0, 16);
        r2.addView(makeChip("🔄 Rotate: ON", "#FFFFFF", v -> { rotOn = !rotOn; ((TextView)v).setText("🔄 Rotate: " + (rotOn ? "ON" : "OFF")); runSu("settings put system accelerometer_rotation " + (rotOn ? "1" : "0")); }, true));
        r2.addView(makeChip("🌙 Dark UI: ON", "#FFFFFF", v -> { darkOn = !darkOn; ((TextView)v).setText("🌙 Dark UI: " + (darkOn ? "ON" : "OFF")); runSu("cmd uimode night " + (darkOn ? "yes" : "no")); }, true));
        r2.addView(makeChip("📸 Screenshot", "#FFFFFF", v -> { hideShade(); playToneId(sfxShutter); new Handler(Looper.getMainLooper()).postDelayed(() -> runSu("mkdir -p /sdcard/Pictures/Screenshots && screencap -p /sdcard/Pictures/Screenshots/bean_" + System.currentTimeMillis() + ".png"), 260); }, true));
        card.addView(r2);
        LinearLayout bRow = new LinearLayout(this); bRow.setGravity(Gravity.CENTER_VERTICAL); bRow.setPadding(24, 14, 24, 14);
        GradientDrawable bBg = new GradientDrawable(); bBg.setColor(Color.parseColor("#12FFFFFF")); bBg.setCornerRadius(24f); bBg.setStroke(2, Color.parseColor("#24FFFFFF")); bRow.setBackground(bBg);
        TextView bLbl = new TextView(this); bLbl.setText("☀️ Brightness"); bLbl.setTextColor(Color.WHITE); bLbl.setTextSize(13f); bLbl.setTypeface(Typeface.DEFAULT_BOLD);
        TextView bPct = new TextView(this); bPct.setText("70%"); bPct.setTextColor(Color.parseColor("#00E676")); bPct.setTextSize(12f); bPct.setTypeface(Typeface.DEFAULT_BOLD);
        SeekBar sb = new SeekBar(this); sb.setMax(255); sb.setProgress(180);
        sb.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            public void onProgressChanged(SeekBar s, int p, boolean f) { bPct.setText(Math.round((p / 255f) * 100) + "%"); if (f) runSu("settings put system screen_brightness_mode 0; settings put system screen_brightness " + Math.max(10, p)); }
            public void onStartTrackingTouch(SeekBar s) {}
            public void onStopTrackingTouch(SeekBar s) {}
        });
        bRow.addView(bLbl); bRow.addView(sb, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)); bRow.addView(bPct);
        card.addView(bRow);

        LinearLayout nHead = new LinearLayout(this); nHead.setGravity(Gravity.CENTER_VERTICAL); nHead.setPadding(0, 18, 0, 10);
        TextView nTitle = new TextView(this); nTitle.setText("🔔 Notifications"); nTitle.setTextColor(Color.parseColor("#00E676")); nTitle.setTextSize(14f); nTitle.setTypeface(Typeface.DEFAULT_BOLD);
        nTitle.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        nHead.addView(nTitle);
        nHead.addView(makeChip("↻ Refresh", "#FFFFFF", v -> populateNotifs(), false));
        nHead.addView(makeChip("🧹 Clear All", "#FFFFFF", v -> { if (BeanNotifService.instance != null) BeanNotifService.instance.cancelAllNotifications(); populateNotifs(); }, false));
        card.addView(nHead);

        ScrollView sv = new ScrollView(this); notifBox = new LinearLayout(this); notifBox.setOrientation(LinearLayout.VERTICAL); sv.addView(notifBox);
        card.addView(sv, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 340));
        populateNotifs();

        int sw = getResources().getDisplayMetrics().widthPixels; FrameLayout.LayoutParams cp = new FrameLayout.LayoutParams(Math.min(980, sw - 48), ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.CENTER_HORIZONTAL | Gravity.TOP); cp.topMargin = 72;
        shadeBackdrop.addView(card, cp);
        WindowManager.LayoutParams sp = new WindowManager.LayoutParams(WindowManager.LayoutParams.MATCH_PARENT, WindowManager.LayoutParams.MATCH_PARENT, WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY, WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN, PixelFormat.TRANSLUCENT);
        if (Build.VERSION.SDK_INT >= 31) sp.setBlurBehindRadius(40);
        card.setTranslationY(-950f);
        wm.addView(shadeBackdrop, sp);
        card.animate().translationY(0f).setDuration(280).setInterpolator(new android.view.animation.DecelerateInterpolator(1.6f)).start();
        android.view.View[] rows = new android.view.View[]{r1, r2, bRow, nHead, sv};
        for (int i = 0; i < rows.length; i++) {
            rows[i].setAlpha(0f); rows[i].setTranslationY(-28f);
            rows[i].animate().alpha(1f).translationY(0f).setStartDelay(55 + i * 38).setDuration(220).setInterpolator(new android.view.animation.DecelerateInterpolator()).start();
        }
    }

    private void populateNotifs() {
        if (notifBox == null) return; notifBox.removeAllViews();
        if (BeanNotifService.instance == null) { notifBox.addView(makeChip("🔓 Grant Notification Access", "#00E676", v -> { hideShade(); Intent i = new Intent("android.settings.ACTION_NOTIFICATION_LISTENER_SETTINGS"); i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK); startActivity(i); }, false)); return; }
        try {
            JSONArray arr = new JSONArray(BeanNotifService.instance.getActiveJson());
            if (arr.length() == 0) { TextView e = new TextView(this); e.setText("No active notifications"); e.setTextColor(Color.parseColor("#94A3B8")); e.setPadding(16, 16, 16, 16); notifBox.addView(e); return; }
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.getJSONObject(i); TextView c = new TextView(this); c.setText(o.optString("pkg") + "\n" + o.optString("title") + "\n" + o.optString("text")); c.setTextColor(Color.WHITE); c.setTextSize(12f); c.setPadding(24, 16, 24, 16);
                GradientDrawable gd = new GradientDrawable(); gd.setColor(Color.parseColor("#14FFFFFF")); gd.setCornerRadius(22f); gd.setStroke(2, Color.parseColor("#24FFFFFF")); c.setBackground(gd);
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT); lp.setMargins(0, 0, 0, 12); notifBox.addView(c, lp);
            }
        } catch (Exception ignored) {}
    }

    private void hideShade() {
        if (wm == null || shadeBackdrop == null) return;
        playToneId(sfxClose);
        final FrameLayout b = shadeBackdrop; final LinearLayout c = shadeCard;
        shadeBackdrop = null; shadeCard = null; notifBox = null;
        if (c != null) c.animate().translationY(-950f).setDuration(200).start();
        b.postDelayed(() -> { try { wm.removeView(b); } catch (Exception ignored) {} }, 210);
    }
    private void openBeanAction(String act) {
        Intent h = new Intent(this, MainActivity.class);
        h.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        h.putExtra("BEAN_ACT", act);
        startActivity(h);
    }
    private TextView makeNavBtn(String l, String h, View.OnClickListener c) {
        TextView t = new TextView(this); t.setText(l); t.setTextColor(Color.parseColor(h)); t.setTextSize(15f); t.setTypeface(Typeface.DEFAULT_BOLD); t.setGravity(Gravity.CENTER);
        GradientDrawable g = new GradientDrawable(); g.setColor(Color.parseColor("#18FFFFFF")); g.setCornerRadius(16f); g.setStroke(2, Color.parseColor("#28FFFFFF")); t.setBackground(g);
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, 48, 1f); p.setMargins(8, 0, 8, 0); t.setLayoutParams(p);         t.setOnClickListener(v -> {
            v.animate().scaleX(0.84f).scaleY(0.84f).setDuration(45).withEndAction(() ->
                v.animate().scaleX(1f).scaleY(1f).setDuration(90).setInterpolator(new android.view.animation.OvershootInterpolator(2f)).start()
            ).start();
            playToneId(sfxClick); c.onClick(v);
        }); return t;
    }
    private TextView makeChip(String l, String h, View.OnClickListener c, boolean flex) {
        TextView t = new TextView(this); t.setText(l); t.setTextColor(Color.parseColor(h)); t.setTextSize(12f); t.setTypeface(Typeface.DEFAULT_BOLD); t.setGravity(Gravity.CENTER); t.setPadding(22, 16, 22, 16);
        GradientDrawable g = new GradientDrawable(); g.setColor(Color.parseColor("#1AFFFFFF")); g.setCornerRadius(22f); g.setStroke(2, Color.parseColor("#28FFFFFF")); t.setBackground(g);
        LinearLayout.LayoutParams p = flex ? new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f) : new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        p.setMargins(8, 0, 8, 0); t.setLayoutParams(p);         t.setOnClickListener(v -> {
            v.animate().scaleX(0.84f).scaleY(0.84f).setDuration(45).withEndAction(() ->
                v.animate().scaleX(1f).scaleY(1f).setDuration(90).setInterpolator(new android.view.animation.OvershootInterpolator(2f)).start()
            ).start();
            playToneId(sfxClick); c.onClick(v);
        }); return t;
    }
    private java.io.OutputStream suOut;
    private synchronized void runSu(String c) {
        try {
            if (suOut == null) suOut = Runtime.getRuntime().exec("su").getOutputStream();
            suOut.write((c + "\n").getBytes());
            suOut.flush();
        } catch (Exception e) { suOut = null; }
    }
    @Override public void onDestroy() { super.onDestroy(); hideShade(); if (wm != null && bar != null) { wm.removeView(bar); bar = null; } if (wm != null && topStrip != null) { wm.removeView(topStrip); topStrip = null; }
        if (wm != null && bottomStrip != null) { wm.removeView(bottomStrip); bottomStrip = null; } runSu("cmd statusbar send-disable-flag none"); }
}
