# Publishing Iku to Google Play

Checked against Google's help pages on 23 December 2026. The rules change, so trust Play Console if it says something different.

## 1. Open a developer account

Sign up at [play.google.com/console](https://play.google.com/console). It costs US$25 once, and Google checks your ID ([details](https://support.google.com/googleplay/android-developer/answer/6112435)).

## 2. Make your upload key

The key is how Google knows an update really comes from you. Run this and choose a password when it asks:

```bash
mkdir -p ~/keys && keytool -genkeypair -v -keystore ~/keys/iku-upload.jks -alias upload -keyalg RSA -keysize 4096 -validity 10000
```

Then create a file named `keystore.properties` in this project's main folder:

```properties
storeFile=/Users/YOUR_NAME/keys/iku-upload.jks
storePassword=YOUR_PASSWORD
keyAlias=upload
```

Back up the key and its password somewhere safe. Git ignores both files. Never put them on GitHub.

## 3. Build the file to upload

```bash
./gradlew bundleRelease
```

The result is `app/build/outputs/bundle/release/app-release.aab`.

For every later upload, first raise `versionCode` by 1 in `app/build.gradle.kts`.

## 4. Create the app and fill in the forms

Create an app in Play Console, then copy the text and pictures from [store/listing.md](../store/listing.md). Under **App content**, answer:

| Form | Answer |
|---|---|
| Privacy policy | `https://github.com/Sriharyi/iku/blob/main/PRIVACY.md` |
| Ads | No ads |
| App access | Everything is available without signing in |
| Data safety | No data collected, no data shared |
| Health apps | Every app must fill this in. Choose the activity and fitness feature: Iku guides a workout, but records nothing |
| Foreground service | See below |
| Content rating, target audience | Answer truthfully. Iku has no sensitive content. Choosing only adult age groups avoids the extra rules for children's apps |

**Foreground service, type health.** If no listed use fits, choose Other and describe it like this:

> The user taps Start walk to begin a timed interval walking workout of 1 to 7 rounds. A round takes 6 minutes unless the user changes it. The service runs the workout and vibrates every few minutes, 3 by default, to tell the user to walk faster or slower while the phone is locked. The user can pause it in the app and end it when paused. It stops by itself when the workout ends.
>
> If the system delayed or interrupted it, the user would miss the signal to change pace and the workout would be wrong.

Google also wants a link to a video. Record your phone with another phone: open Iku, tap **Start walk**, show the notification, lock the phone, and wait for the buzz at 3 minutes. Upload it to YouTube as Unlisted.

## 5. Test with 12 people, then publish

Personal accounts opened after 13 November 2023 must run a closed test with at least 12 people who stay in it for 14 days in a row ([details](https://support.google.com/googleplay/android-developer/answer/14151465)). After that, apply for production access in Play Console.
