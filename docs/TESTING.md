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
