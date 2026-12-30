# Switching tabs in Arc 1.0.3

Both benchmark builds used the same Android 14 emulator, software graphics, 540 x 1200 at density 210, 45 weekly classes, 450 attendance entries and 500 synthetic emails. Run `./docs/profile.ps1 -Adb $adb -OutputFolder ./results` from PowerShell on an isolated emulator after installing the benchmark APK. See [fixture setup](PERFORMANCE.md). Use the same script for both builds. Install and launch each once before measuring.

Each of three runs starts a fresh process. The first route opens Schedule and Week, then alternates Assistant and Schedule five times with 850 ms pauses. The second immediately cycles Focus, Assistant and Schedule six times with 150 ms pauses between Android input commands. These are requested pauses, not exact inter-tap timings. Android frame statistics reset between routes.

| Route | Build | Late / total | Late share | Slow UI frames | P95 per run (ms) | Median P95 (ms) |
|---|---|---|---|---|---|---|
| fast | 1.0.2 | 86/189 | 45.50% | 74 | [81, 89, 77] | 81 |
| fast | 1.0.3 | 15/72 | 20.83% | 7 | [32, 32, 46] | 32 |
| week | 1.0.2 | 53/160 | 33.12% | 44 | [69, 125, 133] | 125 |
| week | 1.0.3 | 19/73 | 26.03% | 8 | [117, 129, 150] | 129 |

The previous single-run comparison between 1.0.1 and 1.0.2 went from 25 late frames out of 103 to 23 out of 77. The frame count fell faster than the missed count. Fewer rendered frames per interaction can raise this ratio. Read it alongside absolute counts for the same number of taps and frame durations. These timings measure rendering, not touch latency or sustained physical-device frame rate.

The old implementation discarded display state on tab changes, rebuilt Focus and disabled reuse while a timer was running. The update moves inactive screens outside the clipped viewport and excludes them from accessibility and keyboard focus. It keeps Focus for up to 30 seconds with earlier invalidation on settings changes, timer completion or grace-period expiry. Week creates day sections on demand. The first opening can still miss frame deadlines.
