#!/usr/bin/env bash
TARGET="${1:-10.0.0.252:5555}"
SDK_ROOT="${ANDROID_HOME:-$HOME/Android/Sdk}"
[ -d "$HOME/Library/Android/sdk" ] && SDK_ROOT="$HOME/Library/Android/sdk"
BT=$(ls -d "$SDK_ROOT/build-tools/"* | sort -V | tail -n 1)
AJAR=$(ls "$SDK_ROOT/platforms/android-"*/android.jar | sort -V | tail -n 1)

echo "🔨 Building Universal Beandroid OS 17.0 (BOSP 17.0)..."
rm -rf build && mkdir -p build/gen build/obj build/dex
"$BT/aapt2" link -o build/unsigned.apk --manifest AndroidManifest.xml -I "$AJAR" -A assets --java build/gen || exit 1
javac --release 8 -cp "$AJAR" -d build/obj src/com/beandroid/launcher/*.java || exit 1
"$BT/d8" --lib "$AJAR" --output build/dex $(find build/obj -name "*.class") || exit 1
zip -j build/unsigned.apk build/dex/classes.dex || exit 1
"$BT/zipalign" -f 4 build/unsigned.apk build/aligned.apk || exit 1
[ -f bean_debug.jks ] || keytool -genkeypair -v -keystore bean_debug.jks -alias bean -keyalg RSA -keysize 2048 -validity 10000 -storepass bean1234 -keypass bean1234 -dname "CN=Beandroid,O=BOSP,C=CA"
"$BT/apksigner" sign --ks bean_debug.jks --ks-pass pass:bean1234 --out BeandroidLauncher.apk build/aligned.apk || exit 1

echo "📡 Deploying & auto-provisioning on $TARGET..."
adb connect "$TARGET"
adb -s "$TARGET" install --no-incremental -r BeandroidLauncher.apk || exit 1
adb -s "$TARGET" shell '
  appops set com.beandroid.launcher SYSTEM_ALERT_WINDOW allow
  cmd notification allow_listener com.beandroid.launcher/com.beandroid.launcher.BeanNotifService
  cmd package set-home-activity com.beandroid.launcher/.MainActivity
  su -c "
    settings put secure power_button_instantly_locks 1
    settings put secure lock_screen_lock_after_timeout 0
    settings put global disable_window_blurs 0
    if [ -d /data/adb/modules ] && [ ! -d /data/adb/modules/beannavbar ]; then
      mkdir -p /data/adb/modules/beannavbar
      printf \"id=beannavbar\nname=Beandroid OS NavBar & Blur\nversion=1.0\nversionCode=1\nauthor=Bean\ndescription=Hides stock navbar and enables SurfaceFlinger blur\n\" > /data/adb/modules/beannavbar/module.prop
      printf \"qemu.hw.mainkeys=1\nro.surface_flinger.supports_background_blur=1\npersist.sys.sf.disable_blurs=0\n\" > /data/adb/modules/beannavbar/system.prop
    fi
  "
  am force-stop com.beandroid.launcher
  am start -n com.beandroid.launcher/.MainActivity
'
echo "🚀 BEANDROID OS 17.0 LIVE ON $TARGET!"
