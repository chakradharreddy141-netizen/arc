![Arc](docs/arc.svg)

[Download the signed APK](https://github.com/chakradharreddy141-netizen/arc/releases/latest) · [All releases](https://github.com/chakradharreddy141-netizen/arc/releases) · [Report an issue](https://github.com/chakradharreddy141-netizen/arc/issues)

**Android 9+ · Arc 1.0.3 · Personal use**
Start with a class, add a deadline and choose which apps can interrupt a study session. All three work offline. Google sign-in requires separate configuration.

<p align="center">
<img src="docs/assistant.png" width="31%" alt="Assistant with task and inbox controls">
<img src="docs/schedule.png" width="31%" alt="Schedule and next alarm">
<img src="docs/focus.png" width="31%" alt="Active study session">
</p>

## Three screens

| Screen | What you can do |
| --- | --- |
| Assistant | Paste a notice, review a suggested deadline, set reminders and search all saved messages. Use Older and Newer to browse six emails at a time. Ask Arc understands local queries like “next class”, “tomorrow”, “deadlines” and “study”. |
| Schedule | Review imported classes, switch between day and week, mark holidays and cancellations, track attendance by subject and calculate how many classes you can miss or need to attend. |
| Focus | Set daily app budgets and grace periods, choose an allowlist and start timed study. Review study minutes, completed tasks and blocked attempts over seven days. |

Choose the combined home-screen widget or dedicated class, deadline and focus widgets. Morning and evening notifications include a short inbox digest. Sunday briefings include a weekly review.

## First five minutes

1. Install the APK from Releases. Allow notifications. In Arc Settings, check exact alarms, full-screen alarm access and sound settings. Run the 15-second test with your phone locked. Keep a backup alarm until you have verified overnight delivery on your device.
2. Set semester dates and an attendance goal. Add a class in Schedule. Pick a weekday or a single date. Tap the start and end times to use the clock. Switch to 24-hour time in Settings if you prefer.
3. Wake-up defaults to two hours before the first class. For an 11 AM lecture after another class, alerts default to 10:40, 10:45, 10:50 and 10:55. “I'm going” stops that sequence. Days without classes have no automatic wake-up.
4. Add an exam or paste a notice such as “Due tomorrow at 11:59 pm”. Verify the suggested time before tapping Remind me. Ambiguous dates need manual entry.
5. Enable Usage access for daily budgets and Arc focus protection in Accessibility for blocking. Select apps, set limits and allow essential study tools. Zero daily minutes means unlimited. Try a short custom session first.

## Import a timetable

Choose a text file, device-decodable image or PDF. Latin-script OCR runs locally on images and the first 12 PDF pages. Try a text file with one class per line.

~~~text
Mon|08:00|08:50|Mathematics|F101|0
Mon|11:00|11:50|Digital Design|F201|0
Wed|14:00|16:00|Physics Lab|Lab 2|1
~~~

The last field selects every week (0), odd weeks (1) or even weeks (2), counted from the week containing semester start. Review the detected classes and correct any mistakes before saving. Uncheck unwanted classes. Arc can read split AM/PM ranges in weekday grids. Dense or unusual layouts may need manual entry. Browse past classes and attendance in Settings after semester rollover. Arc can detect some grids with weekday headers and compact time ranges such as 09:00-10:00. Gemini can propose rows from extracted text if you choose to share it.

## Independent blocking rules

An exhausted daily limit still applies to a study tool on the allowlist. Ending study leaves daily limits intact. Removing today's block in Focus leaves study restrictions intact. The grace window runs in wall-clock time after detection. The block screen only returns home.

Arc uses foreground package events and Android usage history. It does not request accessibility window contents or run a VPN. Settings, the launcher and essential system surfaces remain reachable. Permission revocation, force-stop and device battery policies can interrupt protection. Multi-window and midnight-spanning usage are experimental.

## Assistant and privacy

[Connect Gmail and Gemini](docs/CONNECT.md) · Both integrations are optional. Neither requires sending a password or API key to the maintainer.

- **Local mode** uses keyword matching, explicit date extraction and an on-device digest. Review conflicting dates manually. You can apply a class cancellation, move an occurrence, change a room or revise a task from a matching notice. The app requires your confirmation.
- **Google sign-in** requests Gmail read-only access. A refresh checks up to 50 recent inbox messages from seven days and processes message bodies. Device storage includes headers, up to 4,000 characters of body text or a snippet, and a supported attachment reference. Local OCR can read the first supported image or PDF up to 5 MB and six PDF pages per notice. Refresh manually or let Android schedule work approximately every 30 minutes.
- **Gemini** uses a personal API key encrypted using Android Keystore. The editable outgoing request may include tasks, the next week of classes, up to 25 saved notices and the previous exchange. Review it each time. Sending is optional and subject to Google's terms and usage fees. Generated answers can be wrong. Verify cited messages before acting.
- **Storage** uses app-private preferences without separate encryption for academic content. Synced mail expires after 30 days by default on refresh. Disconnect clears synced mail. Saved tasks and manually saved attachment text remain. Clearing app storage erases local records.

## Study and reminders

Schedule daily study or start a timer manually. If blocking is unavailable at the scheduled start, Arc reports a skipped session. Review Accessibility after updating. Class overrides support separate timing and muting. Graduated alerts use quiet, vibration and audible channels. Android notification settings and idle restrictions can affect delivery. Alarm snooze length and maximum repeats are configurable.

## Build and test

Use JDK 25, Android SDK 35 and Build Tools 36.0.0. Set ANDROID_HOME and JAVA_HOME and run the wrapper from the repository root.

~~~sh
./gradlew testDebugUnitTest assembleDebug
./gradlew assembleRelease
~~~

On Windows use gradlew.bat. The release task generates an unsigned APK under build/outputs/apk/release. Sign separately and keep signing material outside version control.

[Native Java source](src/main/java/in/arc/study) · [Unit tests](src/test/java/in/arc/study)

Start with Rules for policy, Alerts for scheduling, Guard for enforcement, Import for OCR and Mail for inbox handling.

## Verification

Read [the tab switching results](docs/SWITCHING.md), [the performance comparison](docs/PERFORMANCE.md) and [the test report](docs/TESTING.md) for checks and limitations. Live Gmail and Gemini account access, physical-device overnight alarms, manufacturer battery policies and real campus timetable accuracy remain unverified.
