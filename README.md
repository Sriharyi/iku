# Iku

An Android timer for Japanese interval walking: 3 minutes slow, 3 minutes fast. It tells you when to change pace by vibration, so the phone can stay locked in your hand.

- Walks of 1 to 7 rounds, which is 6 to 42 minutes
- Start slow or fast
- A different buzz for Fast, Slow and the end of the walk, with 9 buzz styles to try and choose from
- Keeps running with the screen off, with battery saver on, or with the app swiped away
- If the phone stops Iku or runs out of battery, your walk waits for you, paused
- No account, no ads, no internet permission, and nothing leaves the phone

<p>
  <img src="store/screenshots/1-ready.jpg" width="200" alt="Choosing a walk length">
  <img src="store/screenshots/2-walk-fast.jpg" width="200" alt="Walk fast screen">
  <img src="store/screenshots/3-walk-slow.jpg" width="200" alt="Walk slow screen">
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
