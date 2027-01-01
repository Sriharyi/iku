# Iku

An Android timer for Japanese interval walking: 3 minutes slow, 3 minutes fast. It tells you when to change pace by vibration, and with tones if you like, so the phone can stay locked in your hand.

- Walks of 1 to 7 rounds, with 1 to 5 minutes for each pace
- Start slow or fast
- A different buzz for Fast, Slow and the end of the walk, with 5 buzz styles to try and choose from
- The pace and the time left on the lock screen
- A weekly goal and a streak that waits for you when you miss a week
- Your music gets quieter for a tone and never stops
- Keeps running with the screen off, with battery saver on, or with the app swiped away
- If the phone stops Iku or runs out of battery, your walk waits for you, paused
- No account, no ads, no internet permission. Nothing leaves the phone unless you save a copy or share a bug report

<p>
  <img src="store/screenshots/1-ready.jpg" width="200" alt="Home, with the week and a track of 5 rounds">
  <img src="store/screenshots/2-walk-fast.jpg" width="200" alt="Walking fast, 1:25 left">
  <img src="store/screenshots/3-walk-slow.jpg" width="200" alt="Walking slow, 2:07 left">
  <img src="store/screenshots/7-log.jpg" width="200" alt="The Log, with the last 8 weeks">
  <img src="store/screenshots/6-buzz-style.jpg" width="200" alt="Choosing a buzz style">
</p>

## Try it

Download the newest APK from [Releases](https://github.com/Sriharyi/iku/releases) on an Android 8.0 or later phone. Uninstall any earlier test build first.

## Build it

You need JDK 17 and the Android SDK (platform 37.2).

```bash
./gradlew testDebugUnitTest lintDebug assembleDebug
```

## Read more

- [How it works](docs/HOW_IT_WORKS.md), explained from the beginning
- [Releasing a new version](docs/RELEASING.md)
- [Publishing to Google Play](docs/PUBLISHING.md)
- [Privacy policy](PRIVACY.md)
