# Arc 1.0 verification

The checks below used synthetic records, two Android 14 AVDs and local builds from the 1.0 development cycle. Both AVDs accepted the final signed APK. The test suite and lint ran on the final source. Individual device scenarios were exercised across successive builds, without repeating every scenario on the last binary.

| Check | Observed result |
| --- | --- |
| Unit tests | 24 passed, zero failed or skipped. Coverage includes reminder collisions, limits, calendar recurrence, time parsing, grid orientation, countdowns and attendance thresholds. |
| Android lint | Zero errors and ten warnings, including dependency versions, target SDK, translation and rendering advice. Usage access has a scoped lint exception because it is granted manually in Android Settings. |
| Install and upgrade | Fresh install and in-place update from signed 0.1.0. A pre-existing task and running session survived the upgrade. Verify accessibility access after updating or force-stopping. |
| Synthetic mail | A pasted quiz with a relative 11:59 PM deadline created a task for the next day at 23:59. |
| Gemini consent | A dummy value opened the editable review screen. Cancelled before sending. No real credential or model response tested. |
| Timetable | Imported two recurring Tuesday classes from text. 08:00 and 11:00 produced a 06:00 wake-up and a 10:40 class alert in Android scheduling state. Cancelling the first occurrence moved wake-up to 09:00. |
| Short alarm | Observed an alarm notification with Dismiss and Snooze. Snooze scheduled another alarm five minutes later. |
| Screen limit and study | An allowlisted Calendar app remained open through the threshold. Arc warned at the three-minute daily limit and returned to Home after the one-minute grace period. |
| Foreground detection | Fixed a missed threshold by reconciling usage events. Added launcher visibility after detecting duplicate blocks. Final regression check showed one new blocked attempt after a single launch and 19 seconds on Home. |
| APK | Signed with the original release certificate. Verified with Android apksigner. |

## Open validation

No personal mailbox, live Gemini request, provider billing, campus authorization or real timetable was used. PDF and image OCR, notification delivery under deep idle, multi-window behaviour, battery consumption, device restarts, midnight rollover, screen-time precision, widget refresh, scheduled focus and accessibility behaviour across device manufacturers need field testing. Keep an independent wake-up alarm during evaluation. This report does not establish a 14-night reliability record.

## 1.0.1 student workflows

All 28 local unit tests passed. New cases cover mailing-list headers and quotes, midnight and noon, room codes, empty cells and breaks. The Android emulator imported a six-day image offline into 45 weekly classes. Monday through Friday had eight classes each and Saturday had five. The preview excluded the break. The first class began at 2 AM and the schedule showed a midnight wake-up. This checks scheduling only. Overnight delivery and live account access need separate device checks.

For regression testing, upgrade a populated 1.0.0 installation without clearing data. Check the next task and class, open the class editor, test an empty course name, then switch the clock preference and verify existing times. Scroll the populated week and switch tabs during frame measurement.
