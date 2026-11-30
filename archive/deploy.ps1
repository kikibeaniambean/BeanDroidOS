param([string]$Target = "10.0.0.252:5555")
$Sdk = if ($env:ANDROID_HOME) { $env:ANDROID_HOME } else { "$env:LOCALAPPDATA\Android\Sdk" }
$Bt = (Get-ChildItem "$Sdk\build-tools" | Sort-Object Name | Select-Object -Last 1).FullName
$Ajar = (Get-ChildItem "$Sdk\platforms\android-*\android.jar" | Sort-Object FullName | Select-Object -Last 1).FullName

Write-Host "🔨 Building Universal Beandroid OS 17.0 (Windows)..."
Remove-Item -Recurse -Force build -ErrorAction SilentlyContinue
New-Item -ItemType Directory -Force build\gen, build\obj, build\dex | Out-Null
& "$Bt\aapt2.exe" link -o build\unsigned.apk --manifest AndroidManifest.xml -I $Ajar -A assets --java build\gen
$Javac = if ($env:JAVA_HOME) { "$env:JAVA_HOME\bin\javac.exe" } else { "javac" }
& $Javac --release 8 -cp $Ajar -d build\obj (Get-ChildItem src\com\beandroid\launcher\*.java).FullName
& "$Bt\d8.bat" --lib $Ajar --output build\dex (Get-ChildItem -Recurse build\obj\*.class).FullName
Compress-Archive -Path build\dex\classes.dex -DestinationPath build\dex.zip -Force
tar -xf build\dex.zip -C build
Push-Location build; & "$env:JAVA_HOME\bin\jar.exe" uf unsigned.apk classes.dex; Pop-Location
& "$Bt\zipalign.exe" -f 4 build\unsigned.apk build\aligned.apk
if (!(Test-Path bean_debug.jks)) { keytool -genkeypair -v -keystore bean_debug.jks -alias bean -keyalg RSA -keysize 2048 -validity 10000 -storepass bean1234 -keypass bean1234 -dname "CN=Beandroid,O=BOSP,C=CA" }
& "$Bt\apksigner.bat" sign --ks bean_debug.jks --ks-pass pass:bean1234 --out BeandroidLauncher.apk build\aligned.apk

adb connect $Target
adb -s $Target install --no-incremental -r BeandroidLauncher.apk
adb -s $Target shell "appops set com.beandroid.launcher SYSTEM_ALERT_WINDOW allow; cmd notification allow_listener com.beandroid.launcher/com.beandroid.launcher.BeanNotifService; cmd package set-home-activity com.beandroid.launcher/.MainActivity; su -c 'settings put secure power_button_instantly_locks 1; settings put secure lock_screen_lock_after_timeout 0; settings put global disable_window_blurs 0'; am force-stop com.beandroid.launcher; am start -n com.beandroid.launcher/.MainActivity"
Write-Host "🚀 BEANDROID OS 17.0 LIVE ON $Target!"
