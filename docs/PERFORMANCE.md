# Arc 1.0.2 performance checks

## Workload

A separate benchmark APK seeds 500 synthetic messages of roughly 2 KB each, 45 classes over six days and 450 attendance entries. Both builds use the same stored records on the same Android 14 emulator at 540 x 1200, density 210, software graphics. The fixture lives in the benchmark source set only. It does not exercise Google sign-in or network delivery.

The baseline uses v1.0.1 with only the benchmark build type and fixture added. To reproduce it in a separate checkout of that tag, copy src/benchmark and the benchmark build type from build.gradle. Build both with the same JDK and Android SDK. Install the older APK first. Use an isolated test emulator with no other connected devices, notifications allowed and gesture navigation. The script drives fixed screen coordinates. Confirm Week is at (330, 505) and the three tabs are around y=1090.

~~~powershell
.\gradlew.bat assembleBenchmark
$adb = Join-Path $env:ANDROID_HOME 'platform-tools/adb.exe'
& $adb install -r -g build/outputs/apk/benchmark/Arc-benchmark.apk
& $adb shell am start -W in.arc.study.bench/in.arc.study.Main
.\docs\benchmark.ps1 -Adb $adb -Runs 3
.\docs\benchmark.ps1 -Adb $adb -Runs 1 -Switches
~~~

Each run force-stops the benchmark process, records Android's launch time, waits 1.2 seconds and resets frame statistics. The mixed script opens Schedule and Week, scrolls twice, visits Focus and Assistant, scrolls three times and revisits Schedule and Assistant. The switching script selects Week and alternates Assistant and Schedule five times. The same gestures can show different content because the new attendance picker takes less space. A launch time measures the first displayed frame. Inbox preparation now continues in the background.

## Results

Frame durations are Android gfxinfo histogram estimates in milliseconds. Columns list each run in order. Percentiles describe rendered frames, not input latency.

| Mixed route | 1.0.1 | 1.0.2 |
| --- | --- | --- |
| Cold process launch | 2120 / 2192 / 2220 | 1600 / 1593 / 1555 |
| Median frame | 20 / 22 / 17 | 20 / 20 / 20 |
| P95 | 38 / 36 / 34 | 31 / 32 / 32 |
| P99 | 450 / 300 / 300 | 125 / 109 / 121 |
| Slow UI thread frames | 14 / 10 / 14 | 8 / 7 / 7 |
| Late frames | 33 / 33 / 30 | 27 / 28 / 26 |
| Total frames | 396 / 401 / 398 | 393 / 387 / 397 |
| Combined late share | 8.03% | 6.88% |

| Switching only, one run each | 1.0.1 | 1.0.2 |
| --- | --- | --- |
| Median frame | 34 | 26 |
| P95 | 550 | 77 |
| P99 | 650 | 250 |
| Slow UI thread frames | 23 | 18 |
| Late frames | 25 / 103 (24.27%) | 23 / 77 (29.87%) |

Long stalls fell substantially. The typical mixed frame stayed near 20 ms. In the short switching test the percentage of missed deadlines increased even as the absolute count decreased. The two builds rendered different numbers of frames for the same inputs. Timings vary with emulator load. These results do not establish consistent 60 fps on a physical phone.

Manual checks covered the oldest message, rapid tab changes during paging, Newer and Older, and attendance totals of 48/60 and 40/50 across the full week. Unit tests traverse every page and check for hidden, removed, duplicated or missing emails.
