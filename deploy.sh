#!/usr/bin/env bash
# Auto-snapshot previous working build for instant rollback
if [ -f "assets/index.html" ]; then
  rm -rf .rollback_prev && mkdir -p .rollback_prev/assets .rollback_prev/src
  cp assets/index.html .rollback_prev/assets/
  cp AndroidManifest.xml .rollback_prev/
  cp -r src/com/beandroid/launcher/*.java .rollback_prev/src/ 2>/dev/null || true
  [ -f build/BeandroidLauncher.apk ] && cp build/BeandroidLauncher.apk .rollback_prev/BeandroidLauncher.apk
fi

TARGET="${1:-$(adb devices | awk 'NR==2 && $2=="device"{print $1}')}"
SDK_ROOT="${ANDROID_HOME:-$HOME/Android/Sdk}"
[ -d "$HOME/Library/Android/sdk" ] && SDK_ROOT="$HOME/Library/Android/sdk"
BT=$(ls -d "$SDK_ROOT/build-tools/"* | sort -V | tail -n 1)
AJAR=$(ls "$SDK_ROOT/platforms/android-"*/android.jar | sort -V | tail -n 1)

if [ ! -f assets/lawnicons/appfilter.xml ]; then
  echo "🎨 Fetching official Lawnicons monochrome SVG pack (Apache 2.0)..."
  rm -rf /tmp/lawnicons_repo assets/lawnicons
  git clone --depth 1 https://github.com/LawnchairLauncher/lawnicons.git /tmp/lawnicons_repo || exit 1
  mkdir -p assets/lawnicons/svgs
  cp /tmp/lawnicons_repo/app/assets/appfilter.xml assets/lawnicons/appfilter.xml
  cp /tmp/lawnicons_repo/svgs/*.svg assets/lawnicons/svgs/
  rm -rf /tmp/lawnicons_repo
fi

echo "🔨 Building Universal Beandroid OS 17.2 (BOSP 17.2)..."
rm -rf build && mkdir -p build/gen build/obj build/dex
"$BT/aapt2" link -o build/unsigned.apk --manifest AndroidManifest.xml -I "$AJAR" -A assets --java build/gen || exit 1
javac --release 8 -cp "$AJAR" -d build/obj src/com/beandroid/launcher/*.java || exit 1
"$BT/d8" --lib "$AJAR" --output build/dex $(find build/obj -name "*.class") || exit 1
zip -j build/unsigned.apk build/dex/classes.dex || exit 1
"$BT/zipalign" -f 4 build/unsigned.apk build/aligned.apk || exit 1
[ -f bean_debug.jks ] || keytool -genkeypair -v -keystore bean_debug.jks -alias bean -keyalg RSA -keysize 2048 -validity 10000 -storepass bean1234 -keypass bean1234 -dname "CN=Beandroid,O=BOSP,C=CA"
"$BT/apksigner" sign --ks bean_debug.jks --ks-pass pass:bean1234 --out BeandroidLauncher.apk build/aligned.apk || exit 1
cp BeandroidLauncher.apk BeandroidOS-17.2.apk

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
    settings put global device_provisioned 1
    settings put secure user_setup_complete 1
    settings put global policy_control immersive.navigation=*
    settings put global policy_control immersive.navigation=*
    if [ -d /data/adb/modules ] && [ ! -d /data/adb/modules/beannavbar ]; then
      mkdir -p /data/adb/modules/beannavbar
      printf \"id=beannavbar\nname=Beandroid OS NavBar & Blur\nversion=1.0\nversionCode=1\nauthor=Bean\ndescription=Hides stock navbar and enables SurfaceFlinger blur\n\" > /data/adb/modules/beannavbar/module.prop
      printf \"qemu.hw.mainkeys=1\nro.surface_flinger.supports_background_blur=1\npersist.sys.sf.disable_blurs=0\n\" > /data/adb/modules/beannavbar/system.prop
    fi
  "
  am force-stop com.beandroid.launcher
  am start -n com.beandroid.launcher/.MainActivity
'
echo "🚀 BEANDROID OS 17.2 + BUNDLED LAWNICONS LIVE ON $TARGET!"

[ -f .rollback_prev/BeandroidLauncher.apk ] && adb -s "$1" push .rollback_prev/BeandroidLauncher.apk /sdcard/.beandroid_prev.apk >/dev/null 2>&1 || true
