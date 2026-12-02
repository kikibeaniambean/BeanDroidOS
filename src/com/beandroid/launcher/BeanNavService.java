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
    private WindowManager.LayoutParams barLp;
    private int navHeight = 68, navWidthPct = 100, navRadius = 0, navIconSp = 18;
    private String navButtons = "BACK,HOME,RECENTS,FILES,SETTINGS,LOCK";
    private String tintHex = "#070B13";
    private int tintAlpha = 86;
    private boolean isLocked = false;
    private FrameLayout shadeBackdrop;
    private View topStrip, bottomStrip;
    private float startY, botStartY;
    private boolean inLauncher = true, barShown = true;
    private final Handler navHandler = new Handler(Looper.getMainLooper());
    private final Runnable hideNavTask = () -> {
        if (!inLauncher && bar != null && barShown) {
            barShown = false;
            bar.animate().translationY(navHeight + 18f).setDuration(220).start();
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

    private Bitmap cachedNavBlur = null;
    private long cachedNavBlurTs = 0;

    private Bitmap getNavWallpaperBlur(int sw, int sh) {
        try {
            java.io.File wp = new java.io.File(getFilesDir(), "custom_wp.png");
            if (!wp.exists()) return null;
            if (cachedNavBlur != null && cachedNavBlurTs == wp.lastModified() && cachedNavBlur.getWidth() == sw) return cachedNavBlur;
            Bitmap src = BitmapFactory.decodeFile(wp.getAbsolutePath());
            if (src == null) return null;
            float scale = Math.max((float) sw / src.getWidth(), (float) sh / src.getHeight());
            int cw = Math.round(src.getWidth() * scale), ch = Math.round(src.getHeight() * scale);
            Bitmap scaled = Bitmap.createScaledBitmap(src, cw, ch, true);
            Bitmap cropped = Bitmap.createBitmap(scaled, Math.max(0, (cw - sw) / 2), Math.max(0, (ch - sh) / 2), sw, sh);
            Bitmap small = Bitmap.createScaledBitmap(cropped, 160, 100, true);
            Bitmap out = Bitmap.createBitmap(160, 100, Bitmap.Config.ARGB_8888);
            android.renderscript.RenderScript rs = android.renderscript.RenderScript.create(this);
            android.renderscript.ScriptIntrinsicBlur blur = android.renderscript.ScriptIntrinsicBlur.create(rs, android.renderscript.Element.U8_4(rs));
            android.renderscript.Allocation inA = android.renderscript.Allocation.createFromBitmap(rs, small);
            android.renderscript.Allocation outA = android.renderscript.Allocation.createFromBitmap(rs, out);
            blur.setRadius(24f); blur.setInput(inA); blur.forEach(outA); outA.copyTo(out); rs.destroy();
            cachedNavBlur = Bitmap.createScaledBitmap(out, sw, sh, true);
            cachedNavBlurTs = wp.lastModified();
            return cachedNavBlur;
        } catch (Exception e) { return null; }
    }

    private android.graphics.drawable.Drawable makeLiquidGlassDrawable(float radiusPx, boolean isClear, boolean isShade) {
        GradientDrawable fresnel = new GradientDrawable(
            GradientDrawable.Orientation.TL_BR,
            isClear ? new int[]{Color.parseColor("#48FFFFFF"), Color.parseColor("#12FFFFFF"), Color.parseColor("#2AFFFFFF")}
                    : new int[]{Color.parseColor("#64161E30"), Color.parseColor("#42080C16"), Color.parseColor("#54121A2A")}
        );
        fresnel.setCornerRadius(radiusPx);
        fresnel.setStroke(2, Color.parseColor(isClear ? "#44FFFFFF" : "#26FFFFFF"));
        try {
            int sw = getResources().getDisplayMetrics().widthPixels;
            int sh = getResources().getDisplayMetrics().heightPixels;
            float d = getResources().getDisplayMetrics().density;
            int bw = isShade ? Math.min(sw - 64, 720) : Math.max(200, (sw * navWidthPct) / 100);
            int bh = isShade ? 420 : Math.max(40, Math.round(navHeight * d));
            Bitmap fullBlur = getNavWallpaperBlur(sw, sh);
            if (fullBlur != null) {
                int cropX = Math.max(0, Math.min(sw - bw, (sw - bw) / 2));
                int cropY = isShade ? Math.max(0, (sh - bh) / 2) : Math.max(0, sh - bh);
                Bitmap slice = Bitmap.createBitmap(fullBlur, cropX, cropY, Math.min(bw, sw - cropX), Math.min(bh, sh - cropY));
                Bitmap rounded = Bitmap.createBitmap(slice.getWidth(), slice.getHeight(), Bitmap.Config.ARGB_8888);
                Canvas rc = new Canvas(rounded);
                Paint rp = new Paint(Paint.ANTI_ALIAS_FLAG);
                rp.setShader(new BitmapShader(slice, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP));
                rc.drawRoundRect(new RectF(0, 0, slice.getWidth(), slice.getHeight()), radiusPx, radiusPx, rp);
                android.graphics.drawable.BitmapDrawable bd = new android.graphics.drawable.BitmapDrawable(getResources(), rounded);
                bd.setAlpha(isClear ? 250 : 215);
                return new android.graphics.drawable.LayerDrawable(new android.graphics.drawable.Drawable[]{bd, fresnel});
            }
        } catch (Exception ignored) {}
        return fresnel;
    }

    private int tintedColor(int alphaPct) {
        try {
            int base = Color.parseColor(tintHex.startsWith("#") ? tintHex : "#" + tintHex);
            int a = Math.max(15, Math.min(250, Math.round((alphaPct / 100f) * 255f)));
            return Color.argb(a, Color.red(base), Color.green(base), Color.blue(base));
        } catch (Exception e) { return Color.argb(218, 7, 11, 19); }
    }
    private void applyNavStyle() {
        if (bar == null || wm == null || barLp == null) return;
        SharedPreferences sp = getSharedPreferences("bean_prefs", MODE_PRIVATE);
        navHeight = sp.getInt("navHeight", 68);
        navWidthPct = sp.getInt("navWidthPct", 100);
        navRadius = sp.getInt("navRadius", 0);
        navIconSp = sp.getInt("navIconSp", 18);
        navButtons = sp.getString("navButtons", "BACK,HOME,RECENTS,FILES,SETTINGS,LOCK");
        tintHex = sp.getString("tintHex", "#070B13");
        tintAlpha = sp.getInt("tintAlpha", 86);
        float d = getResources().getDisplayMetrics().density;
        boolean isClear = tintAlpha <= 45;
        bar.setBackground(makeLiquidGlassDrawable(navRadius * d, isClear, false));
        bar.removeAllViews();
        for (String id : navButtons.split(",")) {
            String k = id.trim();
            View btn = null;
            if ("BACK".equals(k)) btn = makeNavBtn("◁", "#FFFFFF", v -> { if (isLocked) { playSfx(18, 40); return; } playSfx(24, 30); showNavTemp(); runSu("input keyevent 4"); });
            else if ("HOME".equals(k)) btn = makeNavBtn("○", "#00E676", v -> { playSfx(25, 45); hideShade(); openBeanAction("HOME"); });
            else if ("RECENTS".equals(k)) btn = makeNavBtn("▢", "#FFFFFF", v -> { if (isLocked) { playSfx(18, 40); return; } playSfx(24, 30); showNavTemp(); hideShade(); new Thread(() -> { try { Runtime.getRuntime().exec(new String[]{"su", "-c", "input keyevent 187"}).waitFor(); } catch (Exception ignored) {} }).start(); });
            else if ("FILES".equals(k)) btn = makeNavBtn("📁", "#FFFFFF", v -> { playSfx(24, 30); showNavTemp(); hideShade(); openBeanAction("FOLDERS"); });
            else if ("SETTINGS".equals(k)) btn = makeNavBtn("⚙️", "#FFFFFF", v -> { playSfx(24, 30); showNavTemp(); hideShade(); openBeanAction("SETTINGS"); });
            else if ("LOCK".equals(k)) btn = makeNavBtn("🔒", "#FFD600", v -> { playSfx(28, 50); hideShade(); Intent lk = new Intent(this, BeanLockActivity.class); lk.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK); startActivity(lk); });
            else if ("SHADE".equals(k)) btn = makeNavBtn("▾", "#00E5FF", v -> { playToneId(sfxOpen); if (shadeBackdrop == null) openLiquidShade(); else hideShade(); });
            if (btn != null) {
                if (btn instanceof TextView) {
                    ((TextView) btn).setTextSize(navIconSp);
                    ((TextView) btn).setGravity(Gravity.CENTER);
                }
                GradientDrawable pill = new GradientDrawable(
                    GradientDrawable.Orientation.TL_BR,
                    isClear ? new int[]{Color.parseColor("#2EFFFFFF"), Color.parseColor("#0AFFFFFF"), Color.parseColor("#1CFFFFFF")}
                            : new int[]{Color.parseColor("#321A2438"), Color.parseColor("#160A0F1A"), Color.parseColor("#241E2A42")}
                );
                pill.setCornerRadius(Math.max(10f, navRadius * 0.75f));
                pill.setStroke(1, Color.parseColor(isClear ? "#99FFFFFF" : "#58FFFFFF"));
                btn.setBackground(pill);
                LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f);
                blp.setMargins(6, 5, 6, 5);
                bar.addView(btn, blp);
            }
        }
        int sw = getResources().getDisplayMetrics().widthPixels;
        barLp.width = (navWidthPct >= 99) ? WindowManager.LayoutParams.MATCH_PARENT : Math.max(Math.round(240 * d), Math.round(sw * (navWidthPct / 100f)));
        barLp.height = Math.round(navHeight * d);
        barLp.y = (navWidthPct < 99) ? Math.round(10 * d) : 0;
        try { wm.updateViewLayout(bar, barLp); } catch (Exception ignored) {}
    }

    @Override
    public IBinder onBind(Intent i) { return null; }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent != null && "PLAY_SFX".equals(intent.getAction())) { int k = intent.getIntExtra("K", 2); playToneId(k == 0 ? sfxOpen : k == 1 ? sfxClose : k == 3 ? sfxShutter : sfxClick); return START_STICKY; }
        if (intent != null && "STOP".equals(intent.getAction())) { stopSelf(); return START_NOT_STICKY; }
        if (intent != null && "SET_LOCKED".equals(intent.getAction())) { isLocked = intent.getBooleanExtra("locked", false); getSharedPreferences("bean_prefs", MODE_PRIVATE).edit().putBoolean("isLocked", isLocked).apply(); if (isLocked) hideShade(); return START_STICKY; }
        if (intent != null && "OPEN_SHADE".equals(intent.getAction())) { if (shadeBackdrop == null) openLiquidShade(); return START_STICKY; }
        if (intent != null && "UPDATE_NAV_STYLE".equals(intent.getAction())) {
            if (intent.hasExtra("h")) {
                getSharedPreferences("bean_prefs", MODE_PRIVATE).edit()
                    .putInt("navHeight", intent.getIntExtra("h", 68))
                    .putInt("navWidthPct", intent.getIntExtra("wPct", 100))
                    .putInt("navRadius", intent.getIntExtra("rad", 0))
                    .putInt("navIconSp", intent.getIntExtra("iconSp", 18))
                    .putString("navButtons", intent.getStringExtra("btns"))
                    .putString("tintHex", intent.getStringExtra("hex"))
                    .putInt("tintAlpha", intent.getIntExtra("alpha", 86)).commit();
            }
            applyNavStyle();
            return START_STICKY;
        }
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
        bar.addView(makeNavBtn("🔒", "#FFD600", v -> { playSfx(28, 50); hideShade(); Intent lk = new Intent(this, BeanLockActivity.class); lk.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK); startActivity(lk); }));

        WindowManager.LayoutParams lp = new WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT, 68, WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        );
        lp.gravity = Gravity.BOTTOM;
        if (Build.VERSION.SDK_INT >= 30) lp.setFitInsetsTypes(0);
        barLp = lp;
        wm.addView(bar, lp);
        applyNavStyle();
        initSfx();

        topStrip = new View(this);
        topStrip.setBackgroundColor(Color.TRANSPARENT);
        topStrip.setOnTouchListener((v, ev) -> {
            if (ev.getAction() == MotionEvent.ACTION_DOWN) { startY = ev.getRawY(); return true; }
            if (ev.getAction() == MotionEvent.ACTION_MOVE && (ev.getRawY() - startY) > 26f && shadeBackdrop == null) {
                runSu("cmd statusbar collapse");
                playToneId(sfxOpen);
                openLiquidShade();
                return true;
            }
            return true;
        });
        WindowManager.LayoutParams tp = new WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT, 76, WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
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
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT
        );
        bp.gravity = Gravity.BOTTOM;
        if (Build.VERSION.SDK_INT >= 30) bp.setFitInsetsTypes(0);
        wm.addView(bottomStrip, bp);

        new Thread(() -> {
            while (true) {
                try {
                    java.lang.Process p = Runtime.getRuntime().exec(new String[]{"su", "-c", "settings put global policy_control immersive.navigation=*; dumpsys input_method | grep -q mInputShown=true && echo 1 || echo 0"});
                    java.io.BufferedReader br = new java.io.BufferedReader(new java.io.InputStreamReader(p.getInputStream()));
                    boolean imeOpen = "1".equals(br.readLine());
                    p.waitFor();
                    new android.os.Handler(android.os.Looper.getMainLooper()).post(() -> {
                        if (bar != null) bar.setVisibility(imeOpen ? View.GONE : View.VISIBLE);
                    });
                    Thread.sleep(600);
                } catch (Exception ignored) { break; }
            }
        }).start();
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
    private void openLiquidShade() {
        if (isLocked || getSharedPreferences("bean_prefs", MODE_PRIVATE).getBoolean("isLocked", false)) { playSfx(18, 40); return; }
        showGlassShade();
    }

    private void showGlassShade() {
        if (shadeBackdrop != null) { hideShade(); return; }
        shadeBackdrop = new FrameLayout(this);
        shadeBackdrop.setBackgroundColor(Color.parseColor("#3303060E"));
        shadeBackdrop.setOnClickListener(v -> hideShade());

        LinearLayout card = new LinearLayout(this); shadeCard = card;
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(36, 32, 36, 32);
        card.setClickable(true);
        GradientDrawable cardBg = new GradientDrawable();
        card.setBackground(makeLiquidGlassDrawable(44f, tintAlpha <= 45, true));
        if (false) { cardBg.setCornerRadius(44f);
        }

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
        GradientDrawable bBg = new GradientDrawable(); bBg.setColors(new int[]{Color.parseColor("#34FFFFFF"), Color.parseColor("#10FFFFFF"), Color.parseColor("#22FFFFFF")}); bBg.setOrientation(GradientDrawable.Orientation.TL_BR); bBg.setCornerRadius(24f); bBg.setStroke(2, Color.parseColor("#88FFFFFF")); bRow.setBackground(bBg);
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
                GradientDrawable gd = new GradientDrawable(); gd.setColors(new int[]{Color.parseColor("#32FFFFFF"), Color.parseColor("#0EFFFFFF"), Color.parseColor("#20FFFFFF")}); gd.setOrientation(GradientDrawable.Orientation.TL_BR); gd.setCornerRadius(22f); gd.setStroke(2, Color.parseColor("#78FFFFFF")); c.setBackground(gd);
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT); lp.setMargins(0, 0, 0, 12); notifBox.addView(c, lp);
            }
        } catch (Exception ignored) {}
    }

    private void hideShade() { new java.io.File("/sdcard/.bean_shade_bg.png").delete();
        if (wm == null || shadeBackdrop == null) return;
        playToneId(sfxClose);
        final FrameLayout b = shadeBackdrop; final LinearLayout c = shadeCard;
        shadeBackdrop = null; shadeCard = null; notifBox = null;
        if (c != null) c.animate().translationY(-950f).setDuration(200).start();
        b.postDelayed(() -> { try { wm.removeView(b); } catch (Exception ignored) {} }, 210);
    }
    private void openBeanAction(String act) {
        if (isLocked || getSharedPreferences("bean_prefs", MODE_PRIVATE).getBoolean("isLocked", false)) { playSfx(18, 40); return; }
        Intent h = new Intent(this, MainActivity.class);
        h.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        h.putExtra("BEAN_ACT", act);
        startActivity(h);
    }
    private TextView makeNavBtn(String l, String h, View.OnClickListener c) {
        TextView t = new TextView(this); t.setText(l); t.setTextColor(Color.parseColor(h)); t.setTextSize(15f); t.setTypeface(Typeface.DEFAULT_BOLD); t.setGravity(Gravity.CENTER);
        GradientDrawable g = new GradientDrawable(); g.setColors(new int[]{Color.parseColor("#36FFFFFF"), Color.parseColor("#10FFFFFF"), Color.parseColor("#24FFFFFF")}); g.setOrientation(GradientDrawable.Orientation.TL_BR); g.setCornerRadius(16f); g.setStroke(2, Color.parseColor("#88FFFFFF")); t.setBackground(g);
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, 48, 1f); p.setMargins(8, 0, 8, 0); t.setLayoutParams(p);         t.setOnClickListener(v -> {
            v.animate().scaleX(0.84f).scaleY(0.84f).setDuration(45).withEndAction(() ->
                v.animate().scaleX(1f).scaleY(1f).setDuration(90).setInterpolator(new android.view.animation.OvershootInterpolator(2f)).start()
            ).start();
            playToneId(sfxClick); c.onClick(v);
        }); return t;
    }
    private TextView makeChip(String l, String h, View.OnClickListener c, boolean flex) {
        TextView t = new TextView(this); t.setText(l); t.setTextColor(Color.parseColor(h)); t.setTextSize(12f); t.setTypeface(Typeface.DEFAULT_BOLD); t.setGravity(Gravity.CENTER); t.setPadding(22, 16, 22, 16);
        GradientDrawable g = new GradientDrawable(); g.setColors(new int[]{Color.parseColor("#3AFFFFFF"), Color.parseColor("#12FFFFFF"), Color.parseColor("#26FFFFFF")}); g.setOrientation(GradientDrawable.Orientation.TL_BR); g.setCornerRadius(22f); g.setStroke(2, Color.parseColor("#92FFFFFF")); t.setBackground(g);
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
