param([string]$Adb,[int]$Runs=3,[switch]$Switches)
$ErrorActionPreference='Stop'
$pkg='in.arc.study.bench'
for($i=1;$i -le $Runs;$i++){
 & $Adb shell am force-stop $pkg
 & $Adb shell am start -W "$pkg/in.arc.study.Main" | Select-String TotalTime
 Start-Sleep -Milliseconds 1200
 & $Adb shell dumpsys gfxinfo $pkg reset | Out-Null
 if($Switches){
 & $Adb shell 'input tap 270 1090; sleep 1; input tap 330 505; sleep 1; for n in 1 2 3 4 5; do input tap 85 1090; sleep 0.85; input tap 270 1090; sleep 0.85; done'
 }else{
 & $Adb shell 'input tap 270 1090; sleep 0.9; input tap 330 505; sleep 0.9; input swipe 300 910 300 310 460; sleep 0.7; input swipe 300 900 300 300 420; sleep 0.7; input tap 440 1090; sleep 0.7; input tap 80 1090; sleep 0.9; input swipe 300 910 300 250 400; sleep 0.7; input swipe 300 910 300 250 400; sleep 0.7; input swipe 300 910 300 250 400; sleep 0.7; input tap 270 1090; sleep 0.9; input tap 80 1090; sleep 1'
 }
 & $Adb shell dumpsys gfxinfo $pkg | Select-String 'Total frames|Janky frames:|percentile|Slow UI|Frame deadline missed' | Select-Object -First 8
}