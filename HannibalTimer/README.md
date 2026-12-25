# HANNIBAL TIMER

Native Android timer for Xiaomi Redmi Note 13 / Android 15.

## Protocol
- 11 rounds.
- Exercise order: push-ups, pull-ups (overhand), dips, chin-ups (underhand).
- Each exercise interval: 45 seconds work, 15 seconds transition.
- Four intervals per round: 4 minutes; 11 rounds: 44 minutes.
- Final minute is a separate finish/cooldown timer: total plan = 45 minutes.

This is a configurable pacing timer based on the discussed format, not a claim that the schedule is an official Hannibal protocol.

## Build APK
The GitHub Actions workflow builds a debug APK on pushes to the `hannibal-timer` branch or manually:
1. Open Actions.
2. Select **Build HANNIBAL TIMER APK**.
3. Run workflow on branch `hannibal-timer`.
4. Download the `HannibalTimer-Android15` artifact and extract `app-debug.apk`.

The app keeps the screen awake while it is open. It currently does not offer a persistent lock-screen/background service; do not assume it keeps counting after Android kills the app.
