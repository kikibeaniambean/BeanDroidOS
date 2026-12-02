package com.beandroid.launcher;

import android.app.Activity;
import android.content.*;
import android.graphics.*;
import android.graphics.drawable.*;
import android.os.*;
import android.view.*;
import android.widget.*;
import java.io.File;
import java.text.SimpleDateFormat;
import java.util.*;

public class BeanLockActivity extends Activity {
    private String entered = "";
    private TextView[] dots = new TextView[4];
    private TextView statusTxt;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN | WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        if (Build.VERSION.SDK_INT >= 27) { setShowWhenLocked(true); setTurnScreenOn(true); }

        SharedPreferences sp = getSharedPreferences("bean_prefs", MODE_PRIVATE);
        sp.edit().putBoolean("isLocked", true).commit();

        Intent stopNav = new Intent(this, BeanNavService.class);
        stopNav.setAction("STOP");
        startService(stopNav);

        FrameLayout root = new FrameLayout(this);
        GradientDrawable grad = new GradientDrawable(GradientDrawable.Orientation.TL_BR,
            new int[]{Color.parseColor("#0A1628"), Color.parseColor("#050811"), Color.parseColor("#110A28")});
        File wpFile = new File(getFilesDir(), "custom_wp.png");
        File blurFile = new File(getFilesDir(), "nav_blur.jpg");
        Bitmap rawBmp = wpFile.exists() ? BitmapFactory.decodeFile(wpFile.getAbsolutePath())
                      : (blurFile.exists() ? BitmapFactory.decodeFile(blurFile.getAbsolutePath()) : null);
        final Bitmap fullBlurSheet = (rawBmp != null) ? makeSmoothBlur(rawBmp) : null;
        if (rawBmp != null) {
            int sw = getResources().getDisplayMetrics().widthPixels, sh = getResources().getDisplayMetrics().heightPixels;
            Bitmap sharpBg = centerCropBitmap(rawBmp, sw, sh);
            GradientDrawable dim = new GradientDrawable(); dim.setColor(Color.parseColor("#2A050811"));
            root.setBackground(new LayerDrawable(new Drawable[]{new BitmapDrawable(getResources(), sharpBg), dim}));
        } else root.setBackground(grad);

        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL); col.setGravity(Gravity.CENTER); col.setPadding(48, 32, 48, 32);

        TextView badge = new TextView(this); badge.setText("🔒 BEANDROID OS 17.2 LOCKED");
        badge.setTextColor(Color.parseColor("#00E676")); badge.setTextSize(13f); badge.setTypeface(Typeface.DEFAULT_BOLD);
        badge.setGravity(Gravity.CENTER); col.addView(badge);

        TextView clock = new TextView(this);
        clock.setText(new SimpleDateFormat("hh:mm a", Locale.getDefault()).format(new Date()));
        clock.setTextColor(Color.WHITE); clock.setTextSize(52f); clock.setTypeface(Typeface.DEFAULT_BOLD);
        clock.setGravity(Gravity.CENTER); col.addView(clock);

        TextView dateTxt = new TextView(this);
        dateTxt.setText(new SimpleDateFormat("EEEE, MMM d", Locale.getDefault()).format(new Date()));
        dateTxt.setTextColor(Color.parseColor("#CBD5E1")); dateTxt.setTextSize(15f);
        dateTxt.setGravity(Gravity.CENTER); dateTxt.setPadding(0, 0, 0, 22); col.addView(dateTxt);

        LinearLayout dotRow = new LinearLayout(this); dotRow.setGravity(Gravity.CENTER); dotRow.setPadding(0, 0, 0, 20);
        for (int i = 0; i < 4; i++) {
            TextView d = new TextView(this); d.setText("○"); d.setTextColor(Color.parseColor("#00E676"));
            d.setTextSize(22f); d.setPadding(16, 0, 16, 0); dots[i] = d; dotRow.addView(d);
        }
        col.addView(dotRow);

        GridLayout pad = new GridLayout(this); pad.setColumnCount(3); pad.setRowCount(4);
        for (String k : new String[]{"1","2","3","4","5","6","7","8","9","CLR","0","⌫"}) {
            TextView btn = new TextView(this); btn.setText(k); btn.setTextColor(Color.WHITE);
            btn.setTextSize(k.length() > 1 ? 15f : 22f); btn.setTypeface(Typeface.DEFAULT_BOLD); btn.setGravity(Gravity.CENTER);
            GradientDrawable g = new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                new int[]{Color.parseColor("#34FFFFFF"), Color.parseColor("#0EFFFFFF"), Color.parseColor("#22FFFFFF")});
            g.setCornerRadius(32f); g.setStroke(2, Color.parseColor("#88FFFFFF")); btn.setBackground(g);
            if (fullBlurSheet != null) {
                btn.post(() -> {
                    try {
                        int[] loc = new int[2]; btn.getLocationOnScreen(loc);
                        int bw = btn.getWidth(), bh = btn.getHeight();
                        if (bw > 0 && bh > 0 && loc[0] >= 0 && loc[1] >= 0 && loc[0] + bw <= fullBlurSheet.getWidth() && loc[1] + bh <= fullBlurSheet.getHeight()) {
                            Bitmap crop = Bitmap.createBitmap(fullBlurSheet, loc[0], loc[1], bw, bh);
                            Bitmap round = Bitmap.createBitmap(bw, bh, Bitmap.Config.ARGB_8888);
                            Canvas c = new Canvas(round);
                            Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
                            p.setShader(new BitmapShader(crop, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP));
                            c.drawRoundRect(new RectF(0, 0, bw, bh), 32f, 32f, p);
                            btn.setBackground(new LayerDrawable(new Drawable[]{new BitmapDrawable(getResources(), round), g}));
                        }
                    } catch (Exception ignored) {}
                });
            }
            GridLayout.LayoutParams gp = new GridLayout.LayoutParams(); gp.width = 132; gp.height = 82; gp.setMargins(10, 8, 10, 8);
            btn.setOnClickListener(v -> { v.setScaleX(0.88f); v.setScaleY(0.88f); v.animate().scaleX(1f).scaleY(1f).setDuration(140).setInterpolator(new android.view.animation.OvershootInterpolator(1.4f)).start(); onKey(k); }); pad.addView(btn, gp);
        }
        LinearLayout.LayoutParams padLp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        padLp.gravity = Gravity.CENTER_HORIZONTAL;
        col.addView(pad, padLp);

        statusTxt = new TextView(this); statusTxt.setText("Default PIN: 1234 (Change in Settings)");
        statusTxt.setTextColor(Color.parseColor("#94A3B8")); statusTxt.setTextSize(12f);
        statusTxt.setGravity(Gravity.CENTER); statusTxt.setPadding(0, 18, 0, 0); col.addView(statusTxt);

        root.addView(col, new FrameLayout.LayoutParams(-1, -1));
        setContentView(root);
        hideBars();
    }

    private void hideBars() {
        getWindow().getDecorView().setSystemUiVisibility(5894);
    }

    private Bitmap centerCropBitmap(Bitmap src, int targetW, int targetH) {
        float scale = Math.max((float) targetW / src.getWidth(), (float) targetH / src.getHeight());
        int sw = Math.round(src.getWidth() * scale);
        int sh = Math.round(src.getHeight() * scale);
        Bitmap scaled = Bitmap.createScaledBitmap(src, sw, sh, true);
        int x = Math.max(0, (sw - targetW) / 2);
        int y = Math.max(0, (sh - targetH) / 2);
        return Bitmap.createBitmap(scaled, x, y, Math.min(targetW, sw - x), Math.min(targetH, sh - y));
    }

    private Bitmap makeSmoothBlur(Bitmap src) {
        try {
            Bitmap small = Bitmap.createScaledBitmap(src, 320, 200, true);
            Bitmap out = Bitmap.createBitmap(320, 200, Bitmap.Config.ARGB_8888);
            android.renderscript.RenderScript rs = android.renderscript.RenderScript.create(this);
            android.renderscript.ScriptIntrinsicBlur blur = android.renderscript.ScriptIntrinsicBlur.create(rs, android.renderscript.Element.U8_4(rs));
            android.renderscript.Allocation inAlloc = android.renderscript.Allocation.createFromBitmap(rs, small);
            android.renderscript.Allocation outAlloc = android.renderscript.Allocation.createFromBitmap(rs, out);
            blur.setRadius(24f);
            blur.setInput(inAlloc);
            blur.forEach(outAlloc);
            outAlloc.copyTo(out);
            rs.destroy();
            return centerCropBitmap(out, getResources().getDisplayMetrics().widthPixels, getResources().getDisplayMetrics().heightPixels);
        } catch (Exception e) {
            return Bitmap.createScaledBitmap(src, getResources().getDisplayMetrics().widthPixels, getResources().getDisplayMetrics().heightPixels, true);
        }
    }

    private void onKey(String k) {
        if ("CLR".equals(k)) { entered = ""; updateDots(); return; }
        if ("⌫".equals(k)) { if (entered.length() > 0) entered = entered.substring(0, entered.length() - 1); updateDots(); return; }
        if (entered.length() < 4) entered += k;
        updateDots();
        if (entered.length() == 4) {
            SharedPreferences sp = getSharedPreferences("bean_prefs", MODE_PRIVATE);
            if (entered.equals(sp.getString("userPin", "1234"))) {
                sp.edit().putBoolean("isLocked", false).commit();
                startService(new Intent(this, BeanNavService.class));
                View rootV = findViewById(android.R.id.content);
                rootV.animate().alpha(0f).scaleX(1.06f).scaleY(1.06f).setDuration(180).withEndAction(() -> {
                    startActivity(new Intent(this, MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP));
                    finish();
                    overridePendingTransition(0, 0);
                }).start();
            } else {
                entered = ""; updateDots();
                statusTxt.setText("❌ Wrong PIN — Try Again"); statusTxt.setTextColor(Color.parseColor("#FF5252")); statusTxt.setTranslationX(-18f); statusTxt.animate().translationX(0f).setDuration(220).setInterpolator(new android.view.animation.CycleInterpolator(3)).start();
            }
        }
    }

    private void updateDots() { for (int i = 0; i < 4; i++) dots[i].setText(i < entered.length() ? "●" : "○"); }
    @Override public void onBackPressed() {}
    @Override public void onWindowFocusChanged(boolean f) { super.onWindowFocusChanged(f); if (f) hideBars(); }
}
