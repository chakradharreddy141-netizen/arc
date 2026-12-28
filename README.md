![Arc](docs/arc.svg)

[Download the signed preview](https://github.com/chakradharreddy141-netizen/arc/releases/tag/v0.1.0) · [All releases](https://github.com/chakradharreddy141-netizen/arc/releases) · [Report an issue](https://github.com/chakradharreddy141-netizen/arc/issues)

**Android 9+ · Personal-use preview**  
Start with a class, add a deadline and choose which apps can interrupt a study session. All three work offline. Google sign-in requires separate configuration.

<p align="center">
<img src="docs/assistant.png" width="31%" alt="Assistant with task and inbox controls">
<img src="docs/schedule.png" width="31%" alt="Schedule and next alarm">
<img src="docs/focus.png" width="31%" alt="Active study session">
</p>

## Three screens

| Screen | What you can do |
| --- | --- |
| Assistant | Paste a notice, review a suggested deadline, set reminders and search saved messages. Ask Arc understands local queries like “next class”, “tomorrow”, “deadlines” and “study”. |
| Schedule | Review imported classes, switch between day and week, mark holidays and cancellations, track attendance by subject and calculate how many classes you can miss or need to attend. |
| Focus | Set daily app budgets and grace periods, choose an allowlist and start timed study. Review study minutes, completed tasks and blocked attempts over seven days. |

A home-screen widget combines your next class, earliest pending task and study status. Morning and evening notifications include a short inbox digest. Sunday briefings include a weekly review.

## First five minutes

1. Install the APK from Releases. Allow notifications. In Arc Settings, check exact alarms, full-screen alarm access and sound settings. Run the 15-second test with your phone locked. Keep a backup alarm during testing.
2. Set semester dates and an attendance goal. Add a class in Schedule. Enter Mon for recurring Mondays or a full date for a one-off class.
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

The last field selects every week (0), odd weeks (1) or even weeks (2), counted from the week containing semester start. Check the editable rows before saving. Import appends classes. Dense grids may need manual reconstruction. Semester rollover preserves previous class records locally, with no archive browser yet.

## Independent blocking rules

An exhausted daily limit still applies to a study tool on the allowlist. Ending study leaves daily limits intact. Removing today's block in Focus leaves study restrictions intact. The grace window runs in wall-clock time after detection. The block screen only returns home.

Arc uses foreground package events and Android usage history. It does not request accessibility window contents or run a VPN. Settings, the launcher and essential system surfaces remain reachable. Permission revocation, force-stop and device battery policies can interrupt protection. Multi-window and midnight-spanning usage are experimental.

## Gmail and privacy

No email password is needed. The project owner must enable Gmail API, configure Google OAuth consent and register an Android OAuth client. Campus policies may restrict access.

- Package ID — in.arc.study
- Release SHA-1 — F4:BB:82:91:BF:C1:E1:C6:8B:8A:C0:9F:53:BA:EF:35:83:F4:1C:B6
- Requested scope — https://www.googleapis.com/auth/gmail.readonly
- Debug builds need their own certificate registration.

The connector requests up to 50 inbox messages from the last seven days. Sender, subject, snippet, dates and identifiers are stored in app-private preferences. Refresh is manual or approximately every 30 minutes subject to Android scheduling. Disconnect clears synced previews and retains saved tasks. Local records have no additional encryption. Android backup is disabled. Clearing app storage erases local records.

Classification and Ask Arc use local rules. They can miss notices and misinterpret dates. Live Gmail access remains unverified.

## Build and test

Use JDK 25, Android SDK 35 and Build Tools 36.0.0. Set ANDROID_HOME and JAVA_HOME and run the wrapper from the repository root.

~~~sh
./gradlew testDebugUnitTest assembleDebug
./gradlew assembleRelease
~~~

On Windows use gradlew.bat. The release task generates an unsigned APK under build/outputs/apk/release. Sign separately and keep signing material outside version control.

[Native Java source](src/main/java/in/arc/study) · [Unit tests](src/test/java/in/arc/study)

Start with Rules for policy, Alerts for scheduling, Guard for enforcement, Import for OCR and Mail for inbox handling.

## Validation and roadmap

Seven JVM tests cover restriction combinations, reminder offsets, recurrence, attendance, notice parsing and class validation. Android 14 emulator checks covered installation, navigation, a short alarm and study interception. Physical-device overnight reliability, daily usage accuracy, live Gmail, complex imports and update migrations need validation.

Planned work includes conversational AI with source-linked summaries, attachment analysis, revised deadlines, confirmed email-to-schedule changes, better grid recognition, graduated reminders, per-course overrides, dedicated widgets and a browsable semester archive.
