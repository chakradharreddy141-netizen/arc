param([string]$Adb,[string]$OutputFolder,[int]$Runs=3)
$ErrorActionPreference="Stop"
$pkg='in.arc.study.bench'
New-Item -ItemType Directory -Path $OutputFolder -Force | Out-Null
function Measure-Route([string]$Name,[string]$Route) {
 & $Adb shell dumpsys gfxinfo $pkg reset | Out-Null
 & $Adb shell $Route
 $log = & $Adb shell dumpsys gfxinfo $pkg framestats
 $log | Set-Content "$OutputFolder/$Name.txt"
 $Name
 $log | Select-String 'Total frames|Janky frames:|percentile|Slow UI' | Select-Object -First 7 | ForEach-Object Line
}
for($i=1;$i -le $Runs;$i++){
 & $Adb shell am force-stop $pkg
 & $Adb shell am start -W "$pkg/in.arc.study.Main" | Select-String TotalTime | ForEach-Object Line
 Start-Sleep -Milliseconds 1200
 Measure-Route "week$i" 'input tap 270 1090; sleep 1; input tap 330 520; sleep 1; for n in 1 2 3 4 5; do input tap 85 1090; sleep 0.85; input tap 270 1090; sleep 0.85; done'
 Measure-Route "fast$i" 'for n in 1 2 3 4 5 6; do input tap 440 1090; sleep 0.15; input tap 85 1090; sleep 0.15; input tap 270 1090; sleep 0.15; done; sleep 1'
}
