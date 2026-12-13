#requires -Version 7.4
# After ./build.ps1 -Variant personal, run ./app/personal/test-selector.ps1
# Needs Node 22+ and npm install --prefix build/offline --ignore-scripts @gkd-kit/selector@0.6.1
param([string]$Snapshot='build/gkd.zip')
$ErrorActionPreference='Stop'
$PSNativeCommandUseErrorActionPreference=$true
Push-Location (Join-Path $PSScriptRoot '../..')
try {
    $javap=Join-Path $env:JAVA_HOME "bin/javap.exe"
    $constant=(& $javap -p -constants -classpath build/personal/classes local.scantimer.GkdClient |
        Select-String 'SAFE_BUTTON =').Line
    if($constant -notmatch 'SAFE_BUTTON = (".+");'){throw 'Build the personal APK before testing.'}
    $selector=$Matches[1] | ConvertFrom-Json
    $entries=@(tar -tf $Snapshot | Where-Object { $_ -match '^(?:[0-9]+/)?[0-9]+\.json$' })
    if($entries.Count -ne 1){throw 'Expected one GKD snapshot in the archive.'}
    tar -xOf $Snapshot $entries[0] | node app/personal/test-selector.mjs $selector
} finally {
    Pop-Location
}
