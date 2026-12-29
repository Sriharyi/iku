# Iku

A calm walking app for Android, with two kinds of walk:

- **Intervals**: Japanese interval walking, 3 minutes slow, then 3 minutes fast. It tells you when to change by vibration, and by sound if you like, so the phone can stay locked.
- **Free walk (Beta)**: just walk. It measures your time, distance, pace and route with GPS, and leaves out your rests by itself.

Both share one log, one weekly goal and one streak that waits when you miss a week.

No account, no ads, no internet permission. Nothing leaves the phone.

<p>
  <img src="docs/design/1-walk-light.png" width="800" alt="The design of the interval walk screens">
</p>

## Try it

Download the newest APK from [Releases](https://github.com/Sriharyi/iku/releases) on an Android 8.0 or later phone. Uninstall any earlier test build first.

## Build it

You need JDK 17 and the Android SDK (platform 37.2).

```bash
./gradlew testDebugUnitTest lintDebug assembleDebug
```

## Read more

- [Decisions](DECISIONS.md), each with its reason
- [Five walks to test a beta](docs/TEST_WALKS.md)
- [How it works](docs/HOW_IT_WORKS.md), explained from the beginning
- [Releasing a new version](docs/RELEASING.md)
- [Publishing to Google Play](docs/PUBLISHING.md)
- [Privacy policy](PRIVACY.md)
