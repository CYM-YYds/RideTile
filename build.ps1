#requires -Version 7.4
param([ValidateSet('public','personal')]$Variant='public',[switch]$LocalRelease)
$ErrorActionPreference='Stop'
$PSNativeCommandUseErrorActionPreference=$true
Set-Location $PSScriptRoot
if($LocalRelease){
    $w=Join-Path $PSScriptRoot '.local'
    $jdk=(Get-Item "$w/sdk/jdk-*").FullName
    $tools="$w/sdk/android-14"
    $platform="$w/sdk/android-34/android.jar"
    $key="$w/build/local-signing.jks"
    if(!(Test-Path $key)){throw 'Missing signing key'}
    $name='RideTile-release.apk'
} else {
    $jdk=$env:JAVA_HOME
    $tools=Join-Path $env:ANDROID_HOME 'build-tools/34.0.0'
    $platform=Join-Path $env:ANDROID_HOME 'platforms/android-34/android.jar'
    $key='build/debug.jks'
    $name='RideTile-debug.apk'
}
$env:JAVA_HOME=$jdk
$env:Path="$jdk/bin;$env:Path"
$out="build/$Variant"
New-Item -ItemType Directory -Force "$out/classes","$out/dex","$out/generated" | Out-Null
$manifest='app/AndroidManifest.xml'
$res='app/res'
$extra=@()
if($Variant -eq 'personal'){
    $manifest='app/personal/AndroidManifest.xml'
    $extra=@('--rename-manifest-package','local.scantimer.personal')
    $res="$out/res"
    New-Item -ItemType Directory -Force $res | Out-Null
    Copy-Item app/res/* $res -Recurse -Force
    Copy-Item app/personal/res/* $res -Recurse -Force
    foreach($file in "$res/values/colors.xml","$res/drawable/bike_app.xml"){
        (Get-Content $file -Raw).Replace('#164379','#007859') | Set-Content $file
    }
}
& "$tools/aapt2.exe" compile --dir $res -o "$out/resources.zip"
& "$tools/aapt2.exe" link -I $platform --manifest $manifest @extra --java "$out/generated" -o "$out/resources.apk" "$out/resources.zip"
$sources=(Get-ChildItem app/common,"app/$Variant","$out/generated/local/scantimer" -Filter '*.java').FullName
Get-ChildItem $out/classes/local/scantimer -Filter '*.class' -ErrorAction SilentlyContinue |
    Remove-Item
& "$jdk/bin/javac.exe" --release 8 -encoding UTF-8 -cp $platform -d $out/classes @sources
$classes = (Get-ChildItem $out/classes/local/scantimer -Filter '*.class').FullName
& "$tools/d8.bat" --min-api 24 --lib $platform --output $out/dex @classes
Copy-Item $out/resources.apk $out/unsigned.apk -Force
& "$jdk/bin/jar.exe" uf $out/unsigned.apk -C $out/dex classes.dex
& "$tools/zipalign.exe" -f 4 $out/unsigned.apk $out/aligned.apk
if (-not (Test-Path $key)) {
    & "$jdk/bin/keytool.exe" -genkeypair -keystore $key -storepass android -keypass android -alias scantimer -dname 'CN=Local Scan Timer' -keyalg RSA -keysize 2048 -validity 10000
}
& "$tools/apksigner.bat" sign --ks $key --ks-key-alias scantimer --ks-pass pass:android --v4-signing-enabled false --out $out/$name $out/aligned.apk
& "$tools/apksigner.bat" verify --verbose $out/$name
