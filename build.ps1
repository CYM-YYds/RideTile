#requires -Version 7.4
$ErrorActionPreference = 'Stop'
$PSNativeCommandUseErrorActionPreference = $true
Set-Location $PSScriptRoot
$jdk = $env:JAVA_HOME
if (-not $jdk) { throw 'Set JAVA_HOME to your JDK installation.' }
$env:JAVA_HOME = $jdk
$env:Path = "$jdk\bin;$env:Path"
$tools = Join-Path $env:ANDROID_HOME "build-tools/34.0.0"
$platform = Join-Path $env:ANDROID_HOME "platforms/android-34/android.jar"
New-Item -ItemType Directory -Force build/classes,build/dex,build/generated | Out-Null
& "$tools/aapt2.exe" compile --dir app/res -o build/resources.zip
& "$tools/aapt2.exe" link -I $platform --manifest app/AndroidManifest.xml --java build/generated -o build/resources.apk build/resources.zip
$sources = (Get-ChildItem app,build/generated/local/scantimer -Filter '*.java').FullName
Get-ChildItem build/classes/local/scantimer -Filter '*.class' -ErrorAction SilentlyContinue |
    Remove-Item
& "$jdk/bin/javac.exe" --release 8 -encoding UTF-8 -cp $platform -d build/classes @sources
$classes = (Get-ChildItem build/classes/local/scantimer -Filter '*.class').FullName
& "$tools/d8.bat" --min-api 24 --lib $platform --output build/dex @classes
Copy-Item build/resources.apk build/unsigned.apk -Force
& "$jdk/bin/jar.exe" uf build/unsigned.apk -C build/dex classes.dex
& "$tools/zipalign.exe" -f 4 build/unsigned.apk build/aligned.apk
if (-not (Test-Path build/debug.jks)) {
    & "$jdk/bin/keytool.exe" -genkeypair -keystore build/debug.jks -storepass android -keypass android -alias scantimer -dname 'CN=Local Scan Timer' -keyalg RSA -keysize 2048 -validity 10000
}
& "$tools/apksigner.bat" sign --ks build/debug.jks --ks-key-alias scantimer --ks-pass pass:android --v4-signing-enabled false --out build/RideTile-debug.apk build/aligned.apk
& "$tools/apksigner.bat" verify --verbose build/RideTile-debug.apk

