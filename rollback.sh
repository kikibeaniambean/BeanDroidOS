#!/usr/bin/env bash
set -e
TARGET="${1:-10.0.0.252:5555}"
if [ ! -d ".rollback_prev" ]; then
  echo "❌ No .rollback_prev snapshot found yet!"
  exit 1
fi
echo "⏪ Restoring previous working Beandroid OS snapshot..."
cp .rollback_prev/assets/index.html assets/index.html
cp .rollback_prev/AndroidManifest.xml AndroidManifest.xml
cp .rollback_prev/src/*.java src/com/beandroid/launcher/
if [ -f ".rollback_prev/BeandroidLauncher.apk" ]; then
  adb connect "$TARGET" >/dev/null 2>&1 || true
  adb -s "$TARGET" install -r -d .rollback_prev/BeandroidLauncher.apk
  adb -s "$TARGET" shell am start -n com.beandroid.launcher/.MainActivity
  echo "✅ Rolled back APK & source files on $TARGET!"
else
  ./deploy.sh "$TARGET"
fi
