package com.beandroid.launcher;

import android.app.Activity;
import android.content.*;
import android.content.pm.*;
import android.content.res.Resources;
import android.content.res.XmlResourceParser;
import android.graphics.*;
import android.graphics.drawable.Drawable;
import android.net.Uri;
import android.os.*;
import android.util.Base64;
import android.view.*;
import android.webkit.*;
import org.json.*;
import org.xmlpull.v1.XmlPullParser;
import java.io.*;
import java.util.*;

public class MainActivity extends Activity {
    private java.util.Map<String, String> localLawnMap = null;
    private final java.util.Map<String, String> svgCache = new java.util.HashMap<>();
    private String getBundledLawnSvg(String pkg, String accentHex) {
        String ck = pkg + "|" + accentHex;
        if (svgCache.containsKey(ck)) return svgCache.get(ck);
        try {
            if (localLawnMap == null) {
                localLawnMap = new java.util.HashMap<>();
                java.io.InputStream is = getAssets().open("lawnicons/appfilter.xml");
                org.xmlpull.v1.XmlPullParser xp = android.util.Xml.newPullParser();
                xp.setInput(is, "UTF-8");
                int ev = xp.getEventType();
                while (ev != org.xmlpull.v1.XmlPullParser.END_DOCUMENT) {
                    if (ev == org.xmlpull.v1.XmlPullParser.START_TAG && "item".equals(xp.getName())) {
                        String comp = xp.getAttributeValue(null, "component");
                        String draw = xp.getAttributeValue(null, "drawable");
                        if (comp != null && draw != null && comp.startsWith("ComponentInfo{")) {
                            int slash = comp.indexOf('/');
                            if (slash > 14) localLawnMap.put(comp.substring(14, slash), draw);
                        }
                    }
                    ev = xp.next();
                }
                is.close();
            }
            String drawName = localLawnMap.get(pkg);
            if (drawName == null) return null;
            java.io.InputStream sis = getAssets().open("lawnicons/svgs/" + drawName + ".svg");
            java.io.ByteArrayOutputStream baos = new java.io.ByteArrayOutputStream();
            byte[] chunk = new byte[4096];
            int r;
            while ((r = sis.read(chunk)) != -1) baos.write(chunk, 0, r);
            sis.close();
            String svg = baos.toString("UTF-8").replaceAll("<!--[\\s\\S]*?-->", "").replaceAll("<\\?xml[^>]*\\?>", "").replaceAll("\\s+", " ").trim()
                .replace("#000000", accentHex).replace("#000", accentHex)
                .replace("stroke=\"black\"", "stroke=\"" + accentHex + "\"")
                .replace("fill=\"black\"", "fill=\"" + accentHex + "\"");
            String res = "data:image/svg+xml;base64," + android.util.Base64.encodeToString(svg.getBytes("UTF-8"), android.util.Base64.NO_WRAP);
            svgCache.put(ck, res);
            return res;
        } catch (Exception e) { return null; }
    }
    private WebView webView;
    private BroadcastReceiver screenOffReceiver;
    private static final int REQ_WALLPAPER = 404;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (getSharedPreferences("bean_prefs", MODE_PRIVATE).getBoolean("isLocked", false)) { startActivity(new Intent(this, BeanLockActivity.class)); finish(); return; }
        Window w = getWindow();
        w.clearFlags(WindowManager.LayoutParams.FLAG_TRANSLUCENT_STATUS);
        w.addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS);
        w.setStatusBarColor(Color.TRANSPARENT);
        w.setNavigationBarColor(Color.TRANSPARENT);
        w.getDecorView().setSystemUiVisibility(
            View.SYSTEM_UI_FLAG_LAYOUT_STABLE | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
        );

        webView = new WebView(this);
        webView.setBackgroundColor(Color.parseColor("#050811"));
        webView.setLayerType(View.LAYER_TYPE_HARDWARE, null);
        WebSettings ws = webView.getSettings();
        ws.setJavaScriptEnabled(true);
        ws.setDomStorageEnabled(true);
        ws.setAllowFileAccess(true);
        ws.setMediaPlaybackRequiresUserGesture(false);
        webView.setWebViewClient(new WebViewClient());
        webView.addJavascriptInterface(new BeandroidBridge(this), "Beandroid");
        setContentView(webView);
        webView.loadUrl("file:///android_asset/index.html");
        if (android.provider.Settings.canDrawOverlays(this)) startForegroundService(new Intent(MainActivity.this, BeanNavService.class));
        webView.postDelayed(() -> handleBeanIntent(getIntent()), 350);

        screenOffReceiver = new BroadcastReceiver() {
            @Override
            public void onReceive(Context c, Intent i) {
                if (Intent.ACTION_SCREEN_OFF.equals(i.getAction()) && webView != null) {
                    webView.evaluateJavascript("if(window.lockToggle) lockToggle(true);", null);
                }
            }
        };
        registerReceiver(screenOffReceiver, new IntentFilter(Intent.ACTION_SCREEN_OFF));
    }

    private void handleBeanIntent(Intent intent) {
        if (intent == null || webView == null) return;
        String act = intent.getStringExtra("BEAN_ACT");
        if ("HOME".equals(act)) webView.evaluateJavascript("if(window.onBeanHome)onBeanHome();", null);
        else if ("FOLDERS".equals(act)) webView.evaluateJavascript("closeSettings();closeFolder();setTab('folders');", null);
        else if ("SETTINGS".equals(act)) webView.evaluateJavascript("openSettings();", null);
        else if ("LOCK".equals(act)) webView.evaluateJavascript("lockToggle(true);", null);
    }
    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        handleBeanIntent(intent);
    }
    private void notifyNavState(boolean active) {
        if (!android.provider.Settings.canDrawOverlays(this)) return;
        Intent i = new Intent(MainActivity.this, BeanNavService.class);
        i.setAction("LAUNCHER_STATE");
        i.putExtra("ACTIVE", active);
        startForegroundService(i);
    }
    @Override protected void onResume() { super.onResume(); notifyNavState(true); }
    @Override protected void onPause() { super.onPause(); notifyNavState(false); }
    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (screenOffReceiver != null) unregisterReceiver(screenOffReceiver);
    }

    @Override
    protected void onActivityResult(int req, int res, Intent data) {
        super.onActivityResult(req, res, data);
        if (req == REQ_WALLPAPER && res == RESULT_OK && data != null && data.getData() != null) {
            try (InputStream in = getContentResolver().openInputStream(data.getData());
                 OutputStream out = new FileOutputStream(new File(getFilesDir(), "custom_wp.png"))) {
                byte[] buf = new byte[8192];
                int n;
                while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
                if (webView != null) webView.evaluateJavascript("if(window.applyWallpaper) applyWallpaper();", null);
            } catch (Exception e) {}
        }
    }

    @Override
    public void onBackPressed() {
        if (webView != null) webView.evaluateJavascript("if(window.onAndroidBack) onAndroidBack();", null);
    }

    public class BeandroidBridge {
        private final Context ctx;
        public BeandroidBridge(Context c) { this.ctx = c; }

        @JavascriptInterface
        public int getBatteryLevel() {
            Intent bs = ctx.registerReceiver(null, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
            if (bs == null) return 100;
            return (int) ((bs.getIntExtra(BatteryManager.EXTRA_LEVEL, 100) / (float) bs.getIntExtra(BatteryManager.EXTRA_SCALE, 100)) * 100);
        }

        @JavascriptInterface
        public String getDeviceSummary() {
            return Build.MODEL + " • BeandroidOS " + Build.VERSION.RELEASE + " (BOSP 17.1)";
        }

        @JavascriptInterface
        public void pickWallpaper() {
            Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
            i.addCategory(Intent.CATEGORY_OPENABLE);
            i.setType("image/*");
            startActivityForResult(i, REQ_WALLPAPER);
        }

        @JavascriptInterface
        public void clearWallpaper() {
            new File(getFilesDir(), "custom_wp.png").delete();
        }

        @JavascriptInterface
        public String getCustomWallpaperUrl() {
            File f = new File(getFilesDir(), "custom_wp.png");
            return f.exists() ? ("file://" + f.getAbsolutePath() + "?v=" + f.lastModified()) : "";
        }

        @JavascriptInterface
        public String getInstalledApps(boolean useLawnicons) {
            JSONArray arr = new JSONArray();
            try {
                PackageManager pm = ctx.getPackageManager();
                String iconPackPkg = useLawnicons ? findLawniconsPkg(pm) : null;
                Resources packRes = iconPackPkg != null ? pm.getResourcesForApplication(iconPackPkg) : null;
                Map<String, String> iconMap = (packRes != null) ? parseAppFilter(packRes, iconPackPkg) : Collections.emptyMap();

                Intent main = new Intent(Intent.ACTION_MAIN, null);
                main.addCategory(Intent.CATEGORY_LAUNCHER);
                List<ResolveInfo> apps = pm.queryIntentActivities(main, 0);
                Collections.sort(apps, (a, b) -> a.loadLabel(pm).toString().compareToIgnoreCase(b.loadLabel(pm).toString()));

                for (ResolveInfo ri : apps) {
                    try {
                    String pkg = ri.activityInfo.packageName;
                    if (pkg.equals(ctx.getPackageName())) continue;
                    Drawable d = null;
                    if (packRes != null && iconMap.containsKey(pkg)) {
                        int resId = packRes.getIdentifier(iconMap.get(pkg), "drawable", iconPackPkg);
                        if (resId != 0) d = packRes.getDrawable(resId, null);
                    }
                    String bundledSvg = useLawnicons ? getBundledLawnSvg(pkg, "#ffffff") : null;
                    boolean themed = (bundledSvg != null || d != null);
                    if (bundledSvg == null && d == null) d = ri.loadIcon(pm);
                    JSONObject obj = new JSONObject();
                    obj.put("name", ri.loadLabel(pm).toString());
                    obj.put("pkg", pkg);
                    obj.put("cat", ri.activityInfo.applicationInfo.category);
                    obj.put("themed", themed);
                    obj.put("icon", bundledSvg != null ? bundledSvg : drawableToBase64(d, themed));
                    arr.put(obj);
                    } catch (Exception ignored) {}
                }
            } catch (Exception e) {}
            return arr.toString();
        }

        private String findLawniconsPkg(PackageManager pm) {
            for (ApplicationInfo ai : pm.getInstalledApplications(0)) {
                if (ai.packageName.toLowerCase().contains("lawnicons")) return ai.packageName;
            }
            return null;
        }

        private Map<String, String> parseAppFilter(Resources res, String pkg) {
            Map<String, String> map = new HashMap<>();
            try {
                int xmlId = res.getIdentifier("appfilter", "xml", pkg);
                if (xmlId == 0) return map;
                XmlResourceParser xrp = res.getXml(xmlId);
                while (xrp.next() != XmlPullParser.END_DOCUMENT) {
                    if (xrp.getEventType() == XmlPullParser.START_TAG && "item".equals(xrp.getName())) {
                        String comp = xrp.getAttributeValue(null, "component");
                        String draw = xrp.getAttributeValue(null, "drawable");
                        if (comp != null && draw != null && comp.startsWith("ComponentInfo{")) {
                            int slash = comp.indexOf('/');
                            if (slash > 14) map.put(comp.substring(14, slash), draw);
                        }
                    }
                }
            } catch (Exception e) {}
            return map;
        }

        @JavascriptInterface
        public void launchApp(String pkg) {
            try {
                if ("com.android.settings".equals(pkg)) {
                    Intent si = new Intent(android.provider.Settings.ACTION_SETTINGS);
                    si.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
                    startActivity(si);
                    return;
                }
                Intent i = getPackageManager().getLaunchIntentForPackage(pkg);
                if (i != null) {
                    i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                    startActivity(i);
                }
            } catch (Exception e) {
                try { Runtime.getRuntime().exec(new String[]{"su", "-c", "monkey -p " + pkg + " 1"}); } catch (Exception ignored) {}
            }
        }

                @JavascriptInterface
        public String setDisplayRes(int w, int h, int dpi) {
            try {
                String cmd = (w <= 0) ? "wm size reset && wm density reset" : ("wm size " + w + "x" + h + " && wm density " + dpi);
                java.lang.Process p = Runtime.getRuntime().exec(new String[]{"su", "-c", cmd});
                return (p.waitFor() == 0) ? (w <= 0 ? "✅ Reset to Native 800p" : "✅ Set " + w + "x" + h) : "⚠️ Grant root (su) or use ADB";
            } catch (Exception e) { return "⚠️ Needs Root (su) or Shizuku on A24"; }
        }
                                @JavascriptInterface
        public void playUiSfx(int k) { Intent i = new Intent(ctx, BeanNavService.class); i.setAction("PLAY_SFX"); i.putExtra("K", k); ctx.startForegroundService(i); }
        @JavascriptInterface
        public void sysCmd(String cmd) {
            new Thread(() -> {
                try { Runtime.getRuntime().exec(new String[]{"su", "-c", cmd}).waitFor(); }
                catch (Exception ignored) {}
            }).start();
        }
        @JavascriptInterface
        public String getNotificationsJson() {
            if (BeanNotifService.instance == null) return "NEED_PERM";
            return BeanNotifService.instance.getActiveJson();
        }
        @JavascriptInterface
        public void clearAllNotifs() {
            if (BeanNotifService.instance != null) BeanNotifService.instance.cancelAllNotifications();
        }
        @JavascriptInterface
        public void openNotifAccess() {
            Intent i = new Intent("android.settings.ACTION_NOTIFICATION_LISTENER_SETTINGS");
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            ctx.startActivity(i);
        }
        @JavascriptInterface
        public String toggleOverlayNav(boolean enable) {
            if (!android.provider.Settings.canDrawOverlays(ctx)) {
                Intent i = new Intent(android.provider.Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:" + ctx.getPackageName()));
                i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                ctx.startActivity(i);
                return "⚠️ Enable Display Over Other Apps";
            }
            Intent s = new Intent(ctx, BeanNavService.class);
            if (!enable) s.setAction("STOP");
            ctx.startService(s);
            return enable ? "✅ System Overlay Nav Bar ON" : "🛑 System Overlay Nav Bar OFF";
        }
        @JavascriptInterface
        public void navKey(int keyCode) {
            if (keyCode == 3) { runOnUiThread(() -> { if (webView != null) webView.evaluateJavascript("if(window.onBeanHome)onBeanHome();", null); }); return; }
            new Thread(() -> {
                try { Runtime.getRuntime().exec(new String[]{"su", "-c", "input keyevent " + keyCode}).waitFor(); }
                catch (Exception e) { if (keyCode == 4) runOnUiThread(() -> onBackPressed()); }
            }).start();
        }
        @JavascriptInterface
        public String getBlurredWallpaperDataUri(int vw, int vh) {
            try {
                java.io.File wp = new java.io.File(getFilesDir(), "custom_wp.png");
                if (!wp.exists()) return "";
                android.graphics.BitmapFactory.Options opts = new android.graphics.BitmapFactory.Options();
                opts.inJustDecodeBounds = true;
                android.graphics.BitmapFactory.decodeFile(wp.getAbsolutePath(), opts);
                int sample = 1;
                while ((opts.outWidth / sample) > 1280 || (opts.outHeight / sample) > 800) sample *= 2;
                opts.inJustDecodeBounds = false;
                opts.inSampleSize = sample;
                android.graphics.Bitmap raw = android.graphics.BitmapFactory.decodeFile(wp.getAbsolutePath(), opts);
                if (raw == null) return "";
                // 1. Exact 16:10 (640x400) centerCrop matching #wpLayer 1:1 so edges align seamlessly
                int tw = 480, th = (vw > 0 && vh > 0) ? Math.max(160, Math.round(480f * vh / vw)) : 300;
                float scale = Math.max((float) tw / raw.getWidth(), (float) th / raw.getHeight());
                int sw = Math.round(raw.getWidth() * scale), sh = Math.round(raw.getHeight() * scale);
                android.graphics.Bitmap scaled = android.graphics.Bitmap.createScaledBitmap(raw, sw, sh, true);
                android.graphics.Bitmap cropped = android.graphics.Bitmap.createBitmap(scaled, Math.max(0, (sw - tw) / 2), Math.max(0, (sh - th) / 2), tw, th);

                // 2. Boost vibrancy/saturation (1.4x) like macOS/iOS Liquid Glass so colors glow instead of turning muddy
                android.graphics.Bitmap vib = android.graphics.Bitmap.createBitmap(tw, th, android.graphics.Bitmap.Config.ARGB_8888);
                android.graphics.Canvas vc = new android.graphics.Canvas(vib);
                android.graphics.Paint vp = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
                android.graphics.ColorMatrix cm = new android.graphics.ColorMatrix();
                cm.setSaturation(1.42f);
                vp.setColorFilter(new android.graphics.ColorMatrixColorFilter(cm));
                vc.drawBitmap(cropped, 0, 0, vp);

                // 3. Full 640x400 high-DPI multi-pass RenderScript Gaussian blur (zero blockiness!)
                android.graphics.Bitmap out = android.graphics.Bitmap.createBitmap(tw, th, android.graphics.Bitmap.Config.ARGB_8888);
                android.renderscript.RenderScript rs = android.renderscript.RenderScript.create(MainActivity.this);
                android.renderscript.ScriptIntrinsicBlur blur = android.renderscript.ScriptIntrinsicBlur.create(rs, android.renderscript.Element.U8_4(rs));
                android.renderscript.Allocation a1 = android.renderscript.Allocation.createFromBitmap(rs, vib);
                android.renderscript.Allocation a2 = android.renderscript.Allocation.createFromBitmap(rs, out);
                blur.setRadius(25f);
                blur.setInput(a1); blur.forEach(a2);
                blur.setInput(a2); blur.forEach(a1);
                blur.setInput(a1); blur.forEach(a2);
                a2.copyTo(out);
                rs.destroy();

                java.io.ByteArrayOutputStream baos = new java.io.ByteArrayOutputStream();
                out.compress(android.graphics.Bitmap.CompressFormat.JPEG, 82, baos);
                return "data:image/jpeg;base64," + android.util.Base64.encodeToString(baos.toByteArray(), android.util.Base64.NO_WRAP);
            } catch (Exception e) { return ""; }
        }
        @JavascriptInterface
        public void openShade() { Intent i = new Intent(MainActivity.this, BeanNavService.class); i.setAction("OPEN_SHADE"); startService(i); }
        @JavascriptInterface
        public void savePrefsBackup(String json) {
            getSharedPreferences("bean_prefs", MODE_PRIVATE).edit().putString("web_backup", json).apply();
            try (FileOutputStream fos = new FileOutputStream(new File("/sdcard/.beandroid_backup.json"))) {
                fos.write(json.getBytes(java.nio.charset.StandardCharsets.UTF_8));
            } catch (Exception ignored) {}
        }
        @JavascriptInterface
        public String loadPrefsBackup() {
            String s = getSharedPreferences("bean_prefs", MODE_PRIVATE).getString("web_backup", "");
            if (s != null && !s.isEmpty()) return s;
            try {
                File f = new File("/sdcard/.beandroid_backup.json");
                if (f.exists()) {
                    byte[] b = new byte[(int) f.length()];
                    try (FileInputStream fis = new FileInputStream(f)) { fis.read(b); }
                    return new String(b, java.nio.charset.StandardCharsets.UTF_8);
                }
            } catch (Exception ignored) {}
            return "";
        }

        @JavascriptInterface
        public void setUserPin(String pin) {
            getSharedPreferences("bean_prefs", MODE_PRIVATE).edit().putString("userPin", pin).commit();
        }

        @JavascriptInterface
        public void setDeviceLocked(boolean locked) {
            getSharedPreferences("bean_prefs", MODE_PRIVATE).edit().putBoolean("isLocked", locked).apply();
            Intent i = new Intent(MainActivity.this, BeanNavService.class);
            i.setAction("SET_LOCKED");
            i.putExtra("locked", locked);
            startService(i);
        }

        @JavascriptInterface
        public void setNavBlurSheet(String b64) {
            try {
                java.io.File f = new java.io.File(getFilesDir(), "nav_blur.jpg");
                byte[] data = android.util.Base64.decode(b64, android.util.Base64.DEFAULT);
                java.io.FileOutputStream fos = new java.io.FileOutputStream(f);
                fos.write(data); fos.close();
                Intent i = new Intent(MainActivity.this, BeanNavService.class);
                i.setAction("UPDATE_NAV_STYLE");
                startService(i);
            } catch (Exception ignored) {}
        }

        @JavascriptInterface
        public void saveNavAndTint(int h, int wPct, int rad, int iconSp, String btns, String hex, int alpha) {
            getSharedPreferences("bean_prefs", MODE_PRIVATE).edit()
                .putInt("navHeight", h).putInt("navWidthPct", wPct).putInt("navRadius", rad)
                .putInt("navIconSp", iconSp).putString("navButtons", btns)
                .putString("tintHex", hex).putInt("tintAlpha", alpha).apply();
            Intent i = new Intent(MainActivity.this, BeanNavService.class);
            i.setAction("UPDATE_NAV_STYLE");
            i.putExtra("h", h).putExtra("wPct", wPct).putExtra("rad", rad)
             .putExtra("iconSp", iconSp).putExtra("btns", btns)
             .putExtra("hex", hex).putExtra("alpha", alpha);
            startService(i);
        }

        @JavascriptInterface
        public void restartLauncher() {
            runOnUiThread(() -> {
                Intent i = new Intent(MainActivity.this, MainActivity.class);
                i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                startActivity(i);
                finish();
                Runtime.getRuntime().exit(0);
            });
        }
        @JavascriptInterface
        public void openHomeChooser() {
            try {
                Intent i = new Intent(android.provider.Settings.ACTION_HOME_SETTINGS);
                i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                ctx.startActivity(i);
            } catch (Exception e) {}
        }

        private String drawableToBase64(Drawable d, boolean tintWhite) {
            try {
                int sz = 144;
                Bitmap bmp = Bitmap.createBitmap(sz, sz, Bitmap.Config.ARGB_8888);
                Canvas c = new Canvas(bmp);
                if (tintWhite && d instanceof android.graphics.drawable.AdaptiveIconDrawable) {
                    Drawable fg = ((android.graphics.drawable.AdaptiveIconDrawable) d).getForeground();
                    if (fg != null) d = fg;
                }
                if (tintWhite) {
                    d = d.mutate();
                    d.setColorFilter(new PorterDuffColorFilter(Color.WHITE, PorterDuff.Mode.SRC_IN));
                }
                if (tintWhite) d.setBounds(-22, -22, sz + 22, sz + 22); else d.setBounds(4, 4, sz - 4, sz - 4);
                d.draw(c);
                ByteArrayOutputStream baos = new ByteArrayOutputStream();
                bmp.compress(Bitmap.CompressFormat.PNG, 90, baos);
                return "data:image/png;base64," + Base64.encodeToString(baos.toByteArray(), Base64.NO_WRAP);
            } catch (Exception e) { return ""; }
        }
    }
}
