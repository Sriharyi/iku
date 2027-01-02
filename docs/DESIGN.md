# Iku design guide

This is the finished design for Iku, called Running track. It tells you what every screen looks like, says and does, and the order to build it in. Where the app and this guide differ, this guide wins.

**If you are the one building it:** build one part at a time, in the order below. Match the numbers and words exactly. If something is unclear, or this guide can't work on a real phone, ask before you choose. Stop at the end of each part so it can be tried on a phone.

The pictures are in [design/](design/). Look at them before you build a screen.

**Where to start from:** the branch `main`, version 1.2.0. The branch `free-walk` holds a parked beta, 1.3.0, with an older copy of this guide. Do not build on it, merge it or copy screens from it. Only two of its files are useful to read, as an example: `git show free-walk:app/src/main/java/io/github/sriharyi/iku/logic/Backup.kt`, and its test `BackupTest.kt`.

## The idea

- Iku is held in the hand on a walk. **The buzz is the main signal**, the screen is second, and sound is extra and off at first.
- Green is always Slow and orange is always Fast, and the word is always there too.
- While walking, the whole screen has the colour of the pace, so one glance is enough.
- One lap of the track is one round. The numerals are made of lanes, like the track.
- Calm: no red, no guilt, no badges, no points, no confetti, no exclamation marks. Plain short words, only the first letter in capitals.
- No internet and no account. Nothing leaves the phone, unless the walker saves a copy or shares a crash report. Do not add the internet permission.
- A walk is never lost and never saved twice.

## Build order

### Part 1: the walk

Home, Slow, Fast, the pace change, Hold to pause, Paused, Walk done and Walk saved.

Pictures: [before and during a walk](design/1-walk-light.png), [the rest of the walk](design/1-walk-and-done-light.png), and in dark: [one](design/1-walk-dark.png), [two](design/1-walk-and-done-dark.png). If Iku was stopped: [light](design/1-walk-stopped-light.png), [dark](design/1-walk-stopped-dark.png). The [app icon](design/1-app-icon.png).

- New colours, the font, the numerals and the track. Remove the old pace colours and the time ring.
- The Ready screen becomes Home. Rounds go from 1 to 7 with minus and plus, instead of the three fixed lengths. Keep what people had saved: `SHORT` is 3 rounds, `STANDARD` 5, `LONG` 7.
- Holding to pause takes 1000 ms. It is 700 today.
- Iku stays upright. Today it turns with the phone. Set `android:screenOrientation="portrait"` on `MainActivity`. Android 16 [ignores that](https://developer.android.com/about/versions/16/behavior-changes-16) on screens of 600 dp and wider, such as tablets and opened folding phones, so there every screen may scroll, also Walking.
- The words on screen are Slow and Fast, not Walk slow and Walk fast.
- After End walk, Iku saves the walk and shows Walk saved with one button, Done. Take out today's question, Keep walk or Delete walk. A walk can still be deleted in the Log. This is decided.
- Write the walk down while it goes on, and find it again when Iku was stopped. Today a walk is saved only when it ends, so it is lost if Android or an empty battery stops Iku. See "If Iku is stopped".
- The new app icon takes the place of the blue and orange ring. See "App icon".
- Until part 3, Settings opens a plain page with today's "Which pace first?" and "Change buzz style", so nobody loses a choice. Until part 4, Log opens today's log, the weekly goal is 4 days, Goal met is not shown, and the streak line stays empty, except for the words of a first walk. Until part 2, the phone messages stay as they are today, but in the new place and style.

Done when:
- A walk with 1 minute for each part, in a test build, goes through every part and ends on Walk done.
- Fast first swaps the sides of the track.
- With auto-rotate on, turning the phone sideways changes nothing, on Home and in the middle of a walk.
- 7 rounds are easy to see on a real phone, outdoors.
- On a real phone, one thumb taps Log, Start walk and Settings without hitting the wrong one.
- It works in light, in dark, and with the largest text size.
- A walk survives a stop. In the middle of a walk, run `adb shell am force-stop io.github.sriharyi.iku` and open Iku: it shows Paused, with the time of the last pace change. Resume, finish, and the Log has this walk once. Do it again with a restart of the phone, and once more with the date moved to the next day: then the walk is already saved.
- On the real phone, a walk goes on after Iku is swiped out of the recent apps, with the screen off, and with the battery saver on.
- Tests cover what is written down and read back, a stop in the first minute, a stop while paused, and a stop at the very end.

### Part 2: the phone

The first open screen, the notification, the chip in the status bar and the phone messages.

Pictures: [light](design/2-phone-light.png), [dark](design/2-phone-dark.png). Android draws the lock screen, the panel and the chip. The app only gives the words, the icon and the colours of the bar.

- The title counts down, such as Fast, 2:05 left. The bar has one part for each pace.
- No buttons in the notification. Today it has Pause and Keep walking. A tap on it opens Iku.
- A timer that was swiped away stays away until Iku is opened. Today it comes back at the next pace change. Use `setDeleteIntent` to hear about the swipe, and send no update after it. Google asks for the same in its [guide to live updates](https://developer.android.com/develop/ui/views/notifications/live-update).
- A walk that reaches its end leaves a plain notification: **Walk done, 18 min**. Use the channel the timer has now, `walk_timer`. It has default importance, since many phones hide anything lower on the lock screen, and it is silent. Post it with an ID of its own, not ongoing, after the timer is gone.
- Keep what Walk done shows until **Done** is pressed or the day is over. A tap on the notification then opens the right screen, even if Android closed Iku in between.
- The crash report. It takes the place of the phone message when there is no other one. See "Crash report".
- The message about the volume at zero comes in part 3, together with Sound.
- The Do Not Disturb message that starts with "Do Not Disturb is on. If it blocks alarms" goes away. It warned about something that is mostly not a problem.

Done when:
- On a real walk with the phone locked, the title is right each time the screen turns on, and every buzz comes on time.
- The battery use of one 30-minute walk is compared with version 1.2.0. If it is clearly higher, say so and stop.
- The bar still reads well with 7 rounds.
- On an unlocked phone, a swipe takes the timer away. It stays away through two pace changes while the buzzes go on, and it is back after Iku is opened.
- A walk that ends on a locked phone shows Walk done on the lock screen. It is gone after Iku is opened, and a walk that was ended early never shows it.
- After a crash made on purpose in a test build, Home shows the message, the share screen shows the report, and nothing in it is about the walks.
- On a phone older than Android 16 there is one plain bar and nothing is broken.

### Part 3: the buzzes and Settings

Settings, Buzz style, the five styles, Start with, Minutes for each pace, Vibration, Sound and Turn on notifications.

Pictures: [light](design/3-settings-light.png), [dark](design/3-settings-dark.png).

- Five styles instead of nine. Remove Classic, Gallop, Speed change, Count, Strong and Long alarm. A person who had one of those gets Simple. `Choices.kt` already does that when it can't find a saved name.
- Simple is new, though the name is old: the numbers are different, and Fast now rises.
- Buzzes get a strength, which the app doesn't have today.
- Sound is new. The app has none today. Each buzz gets one tone, so what you hear has the same beat as what you feel.
- Volume at zero: the message on Home, and the line under Sound in Settings. See "Volume at zero".
- The version and the name of the maker, at the end of Settings. The app shows neither today.

Done when:
- Each style was felt in the hand on a real phone, and Slow, Fast and Walk done can't be mixed up. **Gears, Waves and the new Simple have never been felt yet**, so their numbers may need to change. Change them here too.
- The picture on a Try card fills in step with the buzz, and with Sound on the tones start and stop with the buzzes.
- On a real phone, with music in the earphones: at a pace change the music gets quieter, the tones are easy to hear, and the music comes back. It never pauses. With Sound off, the music does not change at all. If the first tone is hard to hear, ask Android half a second earlier.
- With Vibration off, Sound on and the volume at zero, Home shows the message and a tap shows the phone's volume bar. When the volume goes up, the message and the line in Settings go away. With Vibration on, Home shows nothing.
- `BuzzStyleTest` covers the five styles.
- After Not now, the row in Settings shows Android's question. After two times Don't allow, it opens the phone's settings. In both cases the row is gone when notifications are on.
- The version at the end of Settings is the same as `versionName` in `app/build.gradle.kts`.

### Part 4: weeks and the Log

The weekly goal, the streak, Goal met and the new Log.

Pictures: [light](design/4-weeks-light.png), [dark](design/4-weeks-dark.png).

- Walks already in the log stay, and count.
- Save the day with each walk, as a date, so a trip to another time zone never moves a walk to another day. For older walks, work it out once.
- Keep the result of each finished week: the goal it had and whether it was met. For the weeks before this update, work it out once from the log with the goal set at that moment, then keep it.

Done when:
- Tests cover: a missed week, a goal changed in the middle of a week, a deleted walk in an old week, a walk that ends early, a walk that was found later, and weeks with no walks at all.

### Part 5: your data

Your data in Settings, the move to a new phone, and the privacy policy.

Pictures: [light](design/5-your-data-light.png), [dark](design/5-your-data-dark.png).

- Save a copy and Restore a copy, with one file. See "The backup file".
- Delete everything, with a question first.
- Let Android copy Iku from an old phone to a new one, and keep it out of the online backup. See "Moving to a new phone".
- The new privacy policy. See "Privacy policy".

Done when:
- A copy saved on one phone and restored on another gives the same Log, weeks and choices.
- Restoring the same copy twice adds nothing the second time.
- Tests cover: a file cut in half, a file that is not from Iku, a file from a newer version, a walk that is in both places, and a phone that already has walks. In all the bad cases nothing changes.
- The file can be saved to a drive app and opened from there, on a real phone.
- Delete everything leaves nothing behind but the copies in files. Cancel, the back gesture and a tap next to the dialog change nothing.

### In every part

- Work on a new branch made from `main`, not on `main` itself.
- Run `./gradlew testDebugUnitTest lintDebug assembleDebug`.
- Update [HOW_IT_WORKS.md](HOW_IT_WORKS.md) and the README where they no longer match. Both mention nine buzz styles, and the first also mentions the 0.7 second hold and the Pause button.
- An update of the app must never lose a walk or a choice.
- [PRIVACY.md](../PRIVACY.md) must be true on the day of each release. If a part is released before part 5, take over the lines that it makes true.
- Leave these as they are, since they work: time is measured from the moment the walk started, on the clock that counts since the phone was switched on. The service stays awake the way it does now, as a foreground service of the type `health`. A buzz that was cut is played again. The screen may turn off as usual during a walk. TalkBack says the new pace when it changes. Rounds, minutes and writing the walk down are new, but they don't change any of this.

## Colours

| Name | Light | Dark | Used for | Contrast |
|---|---|---|---|---|
| slowField | #10513A | #072E20 | The whole screen while walking slow, and Resume when slow is paused |  |
| onSlowField | #FFFFFF | #CFEEDF | Everything on slowField | 9.3 light, 11.9 dark |
| slowMark | #10513A | #4FA880 | Slow everywhere else: the track, the Try Slow button, the notification. Always next to the word Slow | 9.3 light, 7.2 dark on background |
| onSlowMark | #FFFFFF | #000000 | Text and signs on slowMark | 9.3 light, 7.2 dark |
| fastField | #FF8A4C | #93400F | The whole screen while walking fast, and Resume when fast is paused |  |
| onFastField | #000000 | #FFE3D2 | Everything on fastField | 9.0 light, 5.8 dark |
| fastMark | #FF8A4C | #FF8A4C | Fast everywhere else: the track, the Try Fast button, the notification. Always next to the word Fast | 2.3 light, 9.0 dark on background |
| onFastMark | #000000 | #000000 | Text and signs on fastMark | 9.0 light, 9.0 dark |
| background | #FFFFFF | #000000 | Every screen except walking |  |
| ink | #000000 | #FFFFFF | Text, main button, days walked, switches that are on | 21.0 light, 21.0 dark |
| softInk | #5F5F5F | #ABABAB | Second lines and day letters | 6.4 light, 9.1 dark |
| outline | #8A8A8A | #7A7A7A | Days not walked, switches that are off, the round buttons on Home | 3.5 light, 4.9 dark |
| quiet | #E2E2E2 | #333333 | Lanes not walked, thin lines between rows | Decoration only |

## Text

One font, Sofia Sans Semi Condensed, in one weight, Medium 500. It is free to use, under the SIL Open Font License. Put the font file and its licence in the app, since Iku works offline. The notification uses the phone's own font.

| Name | Size / line, sp | Used for |
|---|---|---|
| pace | 80 / 84 | Slow, Fast, Paused, Walk done |
| big | 40 / 44 | First open title, round number, Resume, minutes on Walk done |
| title | 32 / 40 | Week line, what comes next |
| label | 24 / 32 | Buttons, total time left, screen titles, 3 rounds |
| body | 20 / 28 | Sentences, rows in Log and Settings, Iku on Home |
| small | 18 / 24 | Second lines, day letters |

Use numbers of equal width (`tnum`) for the time left in total.

## Numerals

The big time is drawn, not typed. Each numeral is one line that is drawn three times, which makes the lanes. Line ends are flat (butt) and corners are sharp (miter).

| Size | How to draw it |
|---|---|
| The time | Each numeral is 104 wide and 224 high. Draw its path three times: 34 wide in the text colour, 14 wide in the background colour, then 8.5 wide in the text colour. That gives three lanes. |
| In the Log, 96 high | Below 120 high, draw it twice instead: 34 wide, then 6 wide in the background colour. Two lanes stay clear when small. |
| Layout of the time | The minute starts at 0, the colon sits at 126, the seconds start at 148 and 264, 368 in all. Scale it to the screen width less 48. Every numeral has the same width, so nothing shifts. |

The two dots of the colon have a radius of 13 and sit at 126, 74 and 126, 150.

| Numeral | Path, in a box of 104 by 224 |
|---|---|
| 0 | `M 17 52 A 35 35 0 0 1 87 52 V 172 A 35 35 0 0 1 17 172 Z` |
| 1 | `M 18 17 H 36 A 32 32 0 0 1 68 49 V 224` |
| 2 | `M 17 70 V 52 A 35 35 0 0 1 87 52 V 77 A 35 35 0 0 1 52 112 A 35 35 0 0 0 17 147 V 207 H 104` |
| 3 | `M 17 70 V 52 A 35 35 0 0 1 87 52 V 77 A 35 35 0 0 1 52 112 H 34 M 52 112 A 35 35 0 0 1 87 147 V 172 A 35 35 0 0 1 17 172 V 154` |
| 4 | `M 17 0 V 118 A 35 35 0 0 0 52 153 H 104 M 76 80 V 224` |
| 5 | `M 100 17 H 17 V 95 H 52 A 35 35 0 0 1 87 130 V 172 A 35 35 0 0 1 17 172 V 154` |
| 6 | `M 87 70 V 52 A 35 35 0 0 0 17 52 V 172 A 35 35 0 0 0 87 172 V 130 A 35 35 0 0 0 17 130` |
| 7 | `M 0 17 H 87 V 82 C 87 142 46 142 46 224` |
| 8 | `M 17 52 A 35 35 0 0 1 87 52 V 77 A 35 35 0 0 1 17 77 Z M 17 147 A 35 35 0 0 1 87 147 V 172 A 35 35 0 0 1 17 172 Z` |
| 9 | `M 17 154 V 172 A 35 35 0 0 0 87 172 V 52 A 35 35 0 0 0 17 52 V 94 A 35 35 0 0 0 87 94` |

## The track

It is 364 by 272. The middle is 220 by 128.

- Lane 0 is the inner one. With n rounds, the lanes are 72 / n apart and each is 72 / n - 3 wide.
- The line of lane i has the radius r = 64 + (i + 0.5) x 72 / n, around the points 136, 136 on the left and 228, 136 on the right.
- A lap starts at the top, at 182, 136 - r. It runs left for 46, around the left bend, right along the bottom for 92, around the right bend, and left for 46 back to the start. Halfway is at the bottom, at 182, 136 + r.
- How far the lap is drawn follows its length, so the runner moves at an even speed.
- The first pace of the walk always has the left half.
- Two short lines, 4 wide, cut the track at the top (182, 0 to 72) and the bottom (182, 200 to 272), in the background colour.

| Where | Lanes walked | Lanes ahead | Runner |
|---|---|---|---|
| Home | All lanes: slowMark and fastMark | None | None |
| Walking | onSlowField or onFastField | The same colour at 20% | A dot in that colour with a 4 line around it in the field colour |
| Paused | The same, on a track filled with the field colour, corners 136 | The same colour at 25% | The same |
| Walk done | slowMark and fastMark | quiet | None |

The radius of the runner is 72 / n / 2 + 4, but at least 13 and at most 20.

## Spacing and sizes

| What | dp | Notes |
|---|---|---|
| Steps | 4, 8, 12, 16, 20, 28 | Gaps inside a screen use only these. Leftover height goes above and below the track |
| Screen sides | 24 | On every screen, and 16 below the last button |
| Main button | 72 high | Start walk, Done, Allow notifications. Full width, fully round, 20 above it. Start walk shares its width with the two round buttons |
| Round buttons | 72 x 72 | Log on the left of Start walk, Settings on the right, 12 apart. A line of 2 in outline, and the icon in the middle. They stay this size with larger text |
| Hold to pause | 80 high | Fully round, 2 line, always at the bottom |
| Second button | 56 high | End walk, and Restore a copy next to Save a copy. Fully round, 2 line |
| Small buttons | 48 x 48 | Back, minus, plus, delete, Undo. Nothing you can tap is smaller |
| Track | 364 x 272 | The middle is 220 x 128. Each lane is 72 divided by the rounds, less a gap of 3. Lane 0 is the inner one, and lane i bends at radius 64 + (i + 0.5) x 72 / rounds, around (136, 136) and (228, 136). A lap starts at the top and runs to the left. The pace that starts the walk has the left half |
| Day marks | 40 x 28 and 24 x 17 | The small one is for the Log |
| Rows | 56 to 76 high | Walks 68, switches, Buzz style, Your data and Privacy policy 56, buzz styles in the list 72, settings with a second line 76 |
| Start with | 52 high | Two choices of 72 x 48 in a line of 2 |
| Try Slow, Try Fast | 120 high | Corners 28. The Undo bar is 56 high with corners 28 |
| Buzz pictures | 116 x 40 | On the Try cards. 92 x 32 in the list. Lines 10 thick with round ends |

The design is drawn on a phone of 412 by 915. On a narrower or wider one, scale the big time and the track to the width less 48. On a short phone, held upright, Walking must not scroll: make the track smaller, and never the time.

Icons are drawn in a box of 24 with a line of 2 and round ends:

| Icon | Path |
|---|---|
| Minus | `M5 12H19` |
| Plus | `M5 12H19M12 5V19` |
| Back | `M20 12H4M11 5L4 12L11 19` |
| Delete, line 1.75 | `M4 7H20M9 7V4H15V7M6 7L7 20H17L18 7M10 11V16M14 11V16` |
| Log | `M6 5H18A3 3 0 0 1 21 8V18A3 3 0 0 1 18 21H6A3 3 0 0 1 3 18V8A3 3 0 0 1 6 5ZM3 10.5H21M8 2.5V6.5M16 2.5V6.5` |
| Settings | `M10.2 4.8L10.5 2.1L13.5 2.1L13.8 4.8L15.8 5.6L17.9 4L20 6.1L18.4 8.2L19.2 10.2L21.9 10.5L21.9 13.5L19.2 13.8L18.4 15.8L20 17.9L17.9 20L15.8 18.4L13.8 19.2L13.5 21.9L10.5 21.9L10.2 19.2L8.2 18.4L6.1 20L4 17.9L5.6 15.8L4.8 13.8L2.1 13.5L2.1 10.5L4.8 10.2L5.6 8.2L4 6.1L6.1 4L8.2 5.6ZM9.2 12A2.8 2.8 0 0 0 14.8 12A2.8 2.8 0 0 0 9.2 12Z` |
| Next page | `M9 5L16 12L9 19` |
| Opens outside Iku | `M9 5H19V15M19 5L6 18` |

The small icon in the notification is one lane of the track: a round shape of 20 by 14 with a line of 5 inside its edge.

## App icon

The track from above with two lanes: slow on the left, fast on the right. [Picture](design/1-app-icon.png). It is an adaptive icon, so the box is 108 by 108 and every phone cuts its own shape out of it.

| Part | In a box of 108 by 108 |
|---|---|
| Background | #10513A, the whole box |
| Left lanes | #FFFFFF, a line of 6, flat ends M52.4,34H46.2A20,20 0 0 0 46.2,74H52.4M52.4,42H46.2A12,12 0 0 0 46.2,66H52.4 |
| Right lanes | #FF8A4C, a line of 6, flat ends M55.6,34H61.8A20,20 0 0 1 61.8,74H55.6M55.6,42H61.8A12,12 0 0 1 61.8,66H55.6 |
| One colour | The same two paths in one colour, as the monochrome layer |

Everything stays inside the circle of 66 that every phone shows. Change `ic_launcher_foreground.xml`, `ic_launcher_monochrome.xml` and the background colour. While Iku opens, Android shows this icon on white in light mode and on black in dark mode.

## Screens

From top to bottom. Leftover height goes where it says "space". The sides are 24 and there is 16 below the last button.

### 1. First open

Only on Android 13 and later, only once, and only if notifications are not allowed yet.

1. Title, big, 16 from the top: **Your timer, on the lock screen**
2. 12 below, body, softInk: **Iku shows your pace and the time left there, so you can walk without unlocking your phone. It needs notifications for that.**
3. Space, then the picture, 364 by 330, then space. Three lanes in half circles around 182, 182, with radii of 170, 146 and 122, each 21 wide and running straight down to 290. Green on the left, orange on the right. Inside: a lock and 7:21. In front, at the bottom: the notification, with a 6 edge in the background colour.
4. Main button: **Allow notifications**. It opens Android's question. Whatever the answer is, Home comes next.
5. Text button, 48 high: **Not now**. It goes to Home, and Iku doesn't ask again. The way back is a row in Settings, see "Settings".

### 2. Home

1. **Iku** on the left, body, ink, in a row 48 high. It is only the name, not a button.
2. 20 below, the heading, title. 4 below that, the second line, body, softInk. The words are in "Week and streak".
3. 20 below, the seven days, Monday first. Each is a round shape of 40 by 28 with the letter 4 below, small. Walked: a line of 9 in ink. Today: a line of 2 in ink. Other days: a line of 1 in outline, with the letter in softInk.
4. Space, at least 36.
5. The track, with all lanes in full colour. The names of the paces, body, stand above its corners, 12 into its height: the first pace on the left, the other on the right. In the middle: minus, then **5 rounds** (label) over **30 min** (small, softInk), then plus.
6. Space.
7. The phone message, only if there is a problem: body, ink, at least 56 high, with the "Opens outside Iku" icon, or "Next page" if it opens Iku's Settings.
8. 20 below, one row: a round button that opens the Log, the main button **Start walk**, and a round button that opens Settings. They are 12 apart and their middles are on one line. The round buttons are 72 by 72 with a line of 2 in outline and no fill, and have the icons "Log" and "Settings" in ink. Start walk takes the width that is left, 196 on this phone. If its words don't fit, they go on two lines and only Start walk gets higher.

This row stays at the bottom when the rest of Home scrolls.

### 3 and 4. Walking, Slow and Fast

The whole screen is in slowField or fastField, behind the status bar too. Everything on it is in one colour, onSlowField or onFastField.

1. **Slow** or **Fast**, pace, moved 4 to the left so it lines up with the numerals.
2. 4 below, the time left in this part, as wide as the screen less 48. It counts from 3:00 to 0:01.
3. 12 below, on one line: **then fast**, **then slow** or **then done** (title) on the left, and **10:12 left in total** (label) on the right. If they don't fit, the second goes below the first.
4. Space, the track, space. In the middle: **Round** (body) over **2 of 3** (big).
5. **Hold to pause**, 80 high.

### 5. Hold to pause

A round button with a line of 2 and no fill. While it is held, the colour fills it from the left. Where the fill has passed, the words take the field colour. A short tap says **Keep holding to pause** for 2 seconds.

### 6. Paused

The screen has the normal background, so it looks clearly different from walking.

1. **Paused**, pace
2. The time left in this part, in ink.
3. **of slow left** or **of fast left** (title), and **9:57 left in total** (label).
4. Space, the track, space. The whole track is the button. In the middle: **Resume** (big) over **Round 2 of 3** (body).
5. **Ending now saves 8 min.** in the centre, body. In the first minute: **Nothing to save in the first minute.** If Iku was stopped and has found this walk again, one line above it: **Iku was stopped, but your walk is safe.** It is gone once the walk goes on.
6. 8 below: **End walk**, 56 high, a line of 2 in ink. It ends the walk at once.

### 7. Walk done

1. **Walk done**, pace. If the walk was ended early: **Walk saved**. If this walk met the weekly goal: **Goal met**, early or not.
2. 4 below, label. What it says:

| When | Line |
|---|---|
| Finished, and it ended on Fast | Walk slowly for a few minutes to cool down. |
| Finished, and it ended on Slow | Nothing |
| Ended early, with 1 full round or more | You ended early. Today still counts. |
| Ended early, with less than 1 round | You ended early. A day counts after 1 full round. |
| Found on a later day, after Iku was stopped | Iku was stopped, but your walk is safe. |
| Goal met | 18 min, 3 rounds. On the next line the cool down words, if it was finished and ended on Fast |

3. Space, the track with only the walked part in colour, space. In the middle: **18 min** (big) over **3 rounds** (small, softInk). Ended early: **1 full round**, or **part of a round**.
   For Goal met, the number of weeks stands here instead of the track: numerals of 104 by 224, 12 apart, and 20 to the right **week streak**, big, on two lines.
4. The heading, the second line and the seven days, as on Home.
5. 28 below, main button: **Done**

A walk that ends in its first minute goes straight to Home.

### 8. Log

1. Back and **Log**, 56 high, label.
2. The streak: numerals 96 high with two lanes, 8 apart, then **week streak**, title. If the streak is on pause, below it, small, softInk: **On pause. 2 more days to pick it up again.** With no streak yet, only: **4 days this week starts a streak.**
3. Eight weeks, this week first. Each row is at least 30 high, small: the first day of the week (**This week**, then **4 Jan**), the seven days as shapes of 24 by 17 with lines of 6, 2 and 1, and on the right **3 of 4**, **Week 6** or **On pause**. The columns are 86, 198 and the rest. The letters stand above the days.
4. 28 below: **Walks**, label. Then every walk, newest first, 68 high with a line of 1 in quiet above it: the day and the time on the left, **18 min** and **3 rounds** on the right, and the bin.
5. A tap on the bin deletes at once. A bar in ink comes up, 16 from the sides: **Walk deleted** and **Undo**.

With no walks: three empty lanes in quiet with **No walks yet** in the middle, and 28 below **Each walk you save shows up here, with your weeks above it.**

### 9. Settings

Back and **Settings**, then these rows, with a line of 1 in quiet between them:

| Row | Second line | On the right |
|---|---|---|
| Weekly goal | Days you want to walk | Minus, 4 days, plus |
| Minutes for each pace | 1 round is 6 min | Minus, 3 min, plus |
| Start with | | Slow and Fast side by side. The picked one is filled with its own colour |
| Vibration | | Switch |
| Buzz style | | The name of the picked style, softInk, and the "Next page" icon |
| Sound | Music volume is at zero. Only while Sound is on and the volume is at zero | Switch |

While notifications are off, one more row stands on top, 76 high: **Turn on notifications**, with **For the timer on the lock screen** as its second line and the "Opens outside Iku" icon. It is gone once they are on. Android's advice is to respect a no, so nothing on Home asks for it.

- Look each time Settings comes on screen: `areNotificationsEnabled()`, and whether the channel `walk_timer` is on.
- A tap shows Android's question if Iku never asked it before, or if `shouldShowRequestPermissionRationale` is true. In every other case Android won't show it, so open the phone's settings for Iku with `ACTION_APP_NOTIFICATION_SETTINGS`.
- If a walk is going on when they are turned on, show the timer at once.

20 below: **Try Slow** and **Try Fast**, side by side, 12 apart. Each has the picture of the picked style on top and its words below the card, small, softInk. With Sound on, the words under Slow end with **, with a low tone** (Simple and Waves) or **, with low tones** (the other three), and the words under Fast end with **, with rising tones**.

20 below: **Your data**, 56 high, with the "Next page" icon. Then **Privacy policy**, 56 high, with the "Opens outside Iku" icon. It opens [PRIVACY.md](../PRIVACY.md) on GitHub in the browser. Then, 12 below the line, small, softInk, on two lines: **For general fitness. Not medical advice.** and **Iku 1.2.0, made by Sriharyi**.

The number is the version of the app that is installed. Read it with `packageManager.getPackageInfo(packageName, 0).versionName` and never type it in, so it can't be wrong after an update. There are no terms of use: Iku has no account, no payments and no internet.

### 10. Buzz style

Back goes to Settings.

1. The two Try cards, the same as in Settings.
2. 24 below, small, softInk: **Tap a style to pick it and feel it.** If Vibration is off in Iku: **Vibration is off in Settings, so you will only see it.** If Vibration is off and Sound is on: **Vibration is off in Settings, so you will only hear it.** On the same line, above the pictures: **Slow** and **Fast**.
3. Five rows, 72 high: a round mark of 24, the name (body), and the two pictures, 92 wide each and 16 apart.

A tap on a row picks the style and plays Slow, then Fast. There is no Save button.

### 11. Your data

Back goes to Settings.

1. 8 below the title: how many walks there are, in numerals 96 high with two lanes, 8 apart. Then 12 to the right **walks**, title. One walk: **walk**.
2. 28 below, body: **Save a copy of your walks, weeks and choices in one file. Keep it on this phone, or in a drive app such as Google Drive.**
3. 12 below, body: **Restoring adds the walks from a copy. It never removes any.**
4. 20 below, small, softInk: **No copy saved yet.** Later: **Last copy: 14 Jan**
5. Space. Main button: **Save a copy**. 12 below, the second button, 56 high: **Restore a copy**. 4 below, a text button, 48 high: **Delete everything**
6. After each of them, a bar in ink, at least 56 high, 12 above the main button. It stays for 6 seconds. Its words are in "Words", under "Your data".

With no walks: three empty lanes in quiet with **No walks yet** in the middle, and 28 below **Coming from another phone? Save a copy there, then restore it here.** The only button is the main one: **Restore a copy**.

**Delete everything** opens a dialog in the middle of the screen, 24 from the sides, with corners of 28 and 24 inside. Behind it the screen is covered in black at 60%. The dialog is white in light mode and #1C1C1C in dark mode.

1. Title: **Delete everything?**
2. 12 below, body: **This deletes 28 walks, your weeks and your choices from this phone. Copies you saved stay where they are.**
3. 12 below, body: **This can't be undone.**
4. 20 below, on the right, two text buttons, 48 high: **Cancel** and **Delete everything**. If they don't fit next to each other, they go below each other. No red.

## Buzz styles

Each list is buzz, gap, buzz, and so on.

| Style | Slow, ms | Fast, ms | Slow, in words | Fast, in words |
|---|---|---|---|---|
| Simple | `800` | `120, 100, 180, 100, 260` | One long buzz | Three rising buzzes |
| Footsteps | `150, 750, 150, 750, 150` | `150, 200, 150, 200, 150, 200, 150, 200, 150, 200, 150` | Three slow steps | Six quick steps |
| Heartbeat | `180, 120, 180` | `180, 120, 180, 450, 180, 120, 180, 450, 180, 120, 180` | One heartbeat | Three heartbeats |
| Gears | `700, 500, 700` | `140, 360, 140, 240, 140, 150, 140, 80, 140` | Two long, heavy buzzes | Five buzzes that speed up |
| Waves | `1600` | `400, 150, 400, 150, 400` | One slow wave | Three quick waves |

| About | Rule |
|---|---|
| Strength | Full strength, except in Simple and Waves. In Simple, the three Fast buzzes are at 55%, 78% and 100%. |
| Waves | Play each wave in steps of 50 ms. The strength of step i is sin(3.14 x (i + 0.5) / steps), and never under 10%. |
| Phones with one strength | Ask hasAmplitudeControl. If it says no, Simple still rises because each buzz is longer. Waves stays in the list too, made of short buzzes: in each step of 50 ms, buzz for the strength of that step, in parts of 10 ms, and rest for what is left. So the buzzes get longer until they touch, then shorter again. |
| Pick a style | A tap picks it, plays Slow, waits 700 ms, then plays Fast. A new tap or leaving the screen stops the old one. |
| Walk done | The same in every style, as in the app now: 300 150 300 150 300 150 1200 |
| Keep from the app | Buzz as an alarm, so it works with the screen locked. If locking the phone cuts a buzz, play it again after 500 ms. |

The pictures are drawn in a box of 116 by 40 with a line of 10 and round ends:

| Style | Slow | Fast |
|---|---|---|
| Simple | `M7.0 32H109.00` | `M7.0 32H13.80M37.8 20H53.00M77.0 8H103.40` |
| Footsteps | `M6.3 20H6.32M58.0 20H58.01M109.7 20H109.70` | `M6.3 20H6.32M26.4 20H26.42M46.5 20H46.52M66.6 20H66.63M86.7 20H86.73M106.8 20H106.83` |
| Heartbeat | `M6.3 20H6.32M20.7 20H20.68` | `M6.3 20H6.32M20.7 20H20.68M50.8 20H50.83M65.2 20H65.19M95.3 20H95.34M109.7 20H109.70` |
| Gears | `M7.0 20H38.26M77.7 20H109.00` | `M6.1 20H6.14M35.6 20H35.61M58.0 20H58.01M75.1 20H75.10M88.1 20H88.07` |
| Waves | `M7.0 34C32.5 34 32.5 8 58.0 8S83.5 34 109.0 34` | `M7.0 34C11.5 34 11.5 8 16.0 8S20.5 34 25.0 34M45.5 34C50.0 34 50.0 8 54.5 8S59.0 34 63.5 34M84.0 34C88.5 34 88.5 8 93.0 8S97.5 34 102.0 34` |

## Tones

The numbers are Hz, one for each buzz.

| Style | Slow | Fast |
|---|---|---|
| Simple | One long tone: 330 | Three tones, each longer: 523, 659, 784 |
| Footsteps | Three tones: 330, 330, 330 | Six quick tones: 523, 587, 659, 698, 784, 880 |
| Heartbeat | One pair: 330, 330 | Three pairs, each pair higher: 523, 523, 659, 659, 784, 784 |
| Gears | Two long tones: 330, 330 | Five tones, closer and closer: 523, 587, 659, 698, 784 |
| Waves | One tone that swells and fades: 330 | Three tones that swell and fade: 523, 659, 784 |
| Walk done | None | The same in every style: 523, 523, 523, 784 |

| About | Rule |
|---|---|
| Beat | Every buzz has one tone. It starts with the buzz and is just as long, so the hand and the ear get the same beat. |
| Pitch | Slow is always one low note, 330 Hz. Fast always climbs, from 523 Hz. |
| Shape | Plain sine tones made in the app, 20 ms fade in and 40 ms fade out. In Waves, the volume grows and fades like the buzz. |
| When | Off until Sound is on. The words under the Try cards then end with: with a low tone, or with low tones if there is more than one, and with rising tones. |
| With music | Iku never stops the music. The music gets quieter while the tones play, then comes back by itself. The tones follow the music volume, so they are in the earphones too. |

How to do that with music:

- Just before the first tone, ask Android for the sound with an `AudioFocusRequest` of the kind `AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK`. Give it back with `abandonAudioFocusRequest` when the last tone ends, once for the whole pattern and not for each tone. Android then lowers the music and brings it back by itself, on every phone Iku runs on. Don't use the other kinds: they stop the music.
- Play the tones with `USAGE_MEDIA` and `CONTENT_TYPE_SONIFICATION`, so they follow the music volume.
- If Android says no to the request, leave the tones out. The buzz is there anyway.
- With Sound off, never ask. A buzz changes nothing about the music.
- Podcasts and audiobooks are different: Android leaves the choice to their app, and it may pause for that moment and then go on. Iku can't change that.

### Volume at zero

- Read the volume with `AudioManager.getStreamVolume(STREAM_MUSIC)`. Look when Home or Settings comes on screen, and once a second while it is there. No need to look during a walk.
- A tap on the message on Home shows the volume bar that the volume keys also show: `adjustStreamVolume(STREAM_MUSIC, ADJUST_SAME, FLAG_SHOW_UI)`. It changes nothing by itself. If the bar doesn't come up on a phone, open the phone's volume panel with `Settings.Panel.ACTION_VOLUME`, which needs Android 10.
- Never turn the volume up for the walker, and never open the bar without a tap.

## Everything that moves

| What | How |
|---|---|
| The pace changes | 600 ms. The new colour runs in from the left in three lanes, over the old screen. The lanes end at 45.5%, 83% and 100% of the height. The easing, for each step, is cubic-bezier(0.2, 0.7, 0.2, 1). At 240 ms the lanes are 75%, 45% and 15% across. At 420 ms they are 100%, 85% and 60%. At 600 ms all are full. |
| Try Slow, Try Fast | The picture turns faint, at 25%, and fills with full colour from left to right at an even speed, in step with the buzz. 116 dp is as long as the longer pattern of the two. When a style is picked, both cards turn faint, Slow fills, then Fast. |
| Hold to pause | Fills from the left in 1000 ms at an even speed, then pauses. The words change colour where the fill has passed. If you let go early it empties in 150 ms and says Keep holding to pause for 2 seconds. |
| Switches | The knob slides in 150 ms. |
| Time and runner | Both move once a second, with no animation between. |
| Undo bar | Comes and goes at once. It stays for 6 seconds. |
| Taps and screens | Android’s own touch effect, and Android’s own move between screens. Nothing extra. |
| Animations off | If the phone has animations turned off, the colour switches at once and the pictures stay still. The buzzes stay the same. |

## Words

### Notification

| While | Title | Line of text | Chip |
|---|---|---|---|
| Slow | Slow, 1:12 left | Then fast. Round 2 of 3. | Slow 1:12 |
| Fast | Fast, 2:05 left | Then slow. Round 2 of 3. | Fast 2:05 |
| Last part | Fast, 2:05 left | Then done. Round 3 of 3. | Fast 2:05 |
| Paused | Paused, 8 min so far | 0:57 of slow left. Round 2 of 3. | Paused |
| Walk done, it ended on Fast | Walk done, 18 min | Now walk slowly to cool down. | None |
| Walk done, it ended on Slow | Walk done, 18 min | 3 rounds. 3 of 4 days this week. | None |

### Week and streak

| When | Heading | Second line |
|---|---|---|
| No walks yet | Your first walk | 3 minutes slow, then 3 minutes fast. That is one round. |
| Walks, but no streak yet | 1 of 4 days this week | 4 days this week starts a streak. |
| Streak going | 2 of 4 days this week | 6-week streak |
| Last week was missed | 2 of 4 days this week | 6-week streak, on pause. 2 more days to pick it up again. |
| Goal met | 4 of 4 days this week | 7-week streak |
| More days than the goal | 5 days this week | 7-week streak |

With other minutes or with Fast first, the first line follows: 2 minutes fast, then 2 minutes slow.

### Phone messages

| When | Words | A tap opens |
|---|---|---|
| Vibration is off in the phone’s settings | Vibration is off on your phone, so you won’t feel the pace change. | Phone settings, sound |
| The phone can’t vibrate | This phone can’t vibrate. Turn on Sound to hear the pace change. | Settings in Iku |
| Do Not Disturb blocks everything | Do Not Disturb blocks everything, so you won’t feel the pace change. | Phone settings, sound |
| Volume at zero, and no buzz | The volume is at zero, so you won’t hear the pace change. | The phone’s volume bar |
| Battery use is Restricted | Battery use for Iku is Restricted, so your phone may stop the walk. | Phone settings, Iku |
| Vibration and Sound are both off in Iku | Vibration and Sound are off, so only the screen shows the pace change. | Settings in Iku |
| A bug closed Iku last time | Iku stopped because of a bug. Share a report to help fix it. | Android’s share screen |

Show one at a time: the first in this list that is true, in ink and never in red. Check again each time Home comes on screen. With no problem there is no message. The first message needs Vibration on in Iku, and the second needs Sound off. The volume message is only for a walk without buzz: Sound is on, and Vibration is off in Iku or the phone can't vibrate.

### Your data

| When | Words |
|---|---|
| Copy saved | Copy saved |
| Walks added | 28 walks restored |
| Every walk was already here | Nothing new in that copy |
| Not a file from Iku, or a damaged one | That isn’t an Iku copy. Nothing has changed. |
| Made by a newer Iku | That copy is from a newer Iku. Update Iku first. |
| The file could not be saved | The copy could not be saved. Try another place. |
| Delete everything was confirmed | Everything is deleted |

With one walk: 1 walk restored.

### Read aloud by TalkBack

| What | Words |
|---|---|
| The seven days | This week: walked on Monday, Wednesday. Today is Thursday. |
| The time | 2 minutes 5 seconds left |
| The track while walking | Part 4 of 6 |
| Minus and plus on Home | One round fewer, One round more |
| The round buttons on Home | Log, Settings |
| The bin | Delete walk, Thu 14 Jan, 7:12 am |
| The Try cards | Try the Slow cue, Try the Fast cue |

## Rules

| About | Rule |
|---|---|
| What counts | A day counts after 1 full round. A walk that ends sooner is still saved in the Log, and the last screen says: A day counts after 1 full round. Under 1 minute, nothing is saved. |
| Streak | A week adds 1 when the goal is met. A missed week adds nothing and takes nothing away. Save each week’s result when the week ends, so a new goal or a deleted walk never changes an old week. |
| Start with | Slow unless changed in Settings. With Fast first, the track on Home swaps sides, the first line says 3 minutes fast, then 3 minutes slow, and the walk ends on Slow. |
| If Iku is stopped | Android or an empty battery can stop Iku in the middle of a walk. So write the walk down when it starts, at every pace change, and on pause and resume. If Iku opens and finds a walk that never ended, on the day it started: show Paused at the last point written down, with the line Iku was stopped, but your walk is safe. On a later day: save it, and show Walk saved with the same line. Under 1 minute, drop it. Never save one walk twice. |
| A walk found late | A walk that is found or restored later counts for the day it started. If that week is already over, work it out again, but a week that was met always stays met. |
| Cool down | A walk that is finished and ends on Fast says: Walk slowly for a few minutes to cool down. It is not shown after Slow, or when the walk was ended early. |
| Back gesture | Log, Settings and Walk done go back to Home. Buzz style and Your data go back to Settings. While walking or paused, back leaves the app and the walk stays as it is. |
| Upright | On a phone, Iku always stays upright, also with auto-rotate on and the phone turned sideways. A tablet or an opened folding phone may still turn it. Nothing may be cut off then, so let the screen scroll. |
| Status bar | Draw the colour behind the status bar and the gesture bar. The icons in them are white on Slow and in dark mode, black on Fast and on light screens. |
| Larger text | Text follows the phone’s text size. The numerals and the track do not need to, as they already fill the width. If a screen gets too long, the middle scrolls and the main button stays in place. In the Log, each week then takes two lines. |
| Screen reader | The time is read as 2 minutes 5 seconds left, on request and not every second. Give Hold to pause a normal Pause action, since holding is hard with a screen reader on. |
| Notifications off | The walk still runs, with its buzzes. Only the lock screen, the panel and the chip are missing. Settings then starts with one more row, Turn on notifications. A tap shows Android’s question, or the phone’s settings for Iku if Android won’t ask again. The row goes away once they are on. No message on Home, so a no stays a no. |
| Notification bar | One part for each pace, such as 6 parts for 3 rounds. Android 16 draws 10 parts at most and turns more into one plain line. So with 6 or 7 rounds it is one part for each round, in the colour of the pace right now. The parts and the chip need Android 16. Before that, use one plain bar and no chip. |
| Chip | Android draws it, 96 dp wide at most, so do not count on its colours. If the words do not fit, it may show only the icon. It needs the POST_PROMOTED_NOTIFICATIONS permission and setRequestPromotedOngoing. |
| Ticking title | The title and the chip change every second while the screen is on. Stop when it turns off, and update at once when it turns on or the pace changes. Hide Android’s own countdown, so the time shows only once. |
| Timer swiped away | On a locked phone, Android keeps the timer in place. On an unlocked phone with Android 14 or later, it can be swiped away. The walk and its buzzes then go on. Stop updating the notification, and bring it back only when Iku is opened, not at the next pace change. The next walk shows it again. |
| Walk done, phone locked | When a walk reaches its end, a plain notification takes the place of the timer, so the lock screen says it too. It has no bar, no chip, no buttons, no sound and no buzz of its own. A tap opens Walk done, a swipe removes it, and it goes away when Iku is opened. Not shown when the walk was ended early, as Iku is open then. |
| Backup file | Save a copy and Restore a copy open Android’s own file screens, which also list drive apps. Iku needs no permission and no internet for that. The file is JSON, named iku-2027-01-14.json, with a version number, all walks, the result of each week, and the choices. |
| Restore | Check the whole file before changing anything. Add the walks that are not here yet: the same start time means the same walk. Remove nothing. A walk that was deleted here comes back if the copy has it. A week counts as met if either side says so. Take the choices only if this phone has no walks yet. |
| Delete everything | It asks first, in a dialog. Then it deletes all walks, weeks, choices and the crash report, and every choice is back to how it was at first. Files with a saved copy stay, since Iku can’t reach them. The dialog closes with Cancel, the back gesture or a tap next to it. |
| Crash report | If a bug closes Iku, it writes one short report on the phone: the time, the version of Iku, the phone model, the version of Android, and where in the code it went wrong. Nothing about the walks. A tap on the message opens Android’s share screen with the report as text, so the walker reads it and picks who gets it. Iku never sends it by itself. The report is deleted after that tap, or when the next walk starts. |
| New phone | Android may also copy Iku by itself while a new phone is set up from the old one. Allow that, but keep Iku out of Google’s online backup. It does not work with every phone maker, so Save a copy is the sure way. |
| Limits | Rounds 1 to 7, minutes for each pace 1 to 5, weekly goal 1 to 7 days. |
| At first | 5 rounds, 3 minutes for each pace, Slow first, 4 days a week, Vibration on, Sound off, buzz style Simple. Every choice is kept for next time. |
| Clock and dates | Follow the phone’s language and its 12 or 24-hour setting. |

A walk belongs to the day it started. A week starts on Monday.

## If Iku is stopped

What to write down, in one place and all at once, so it can't be half written: when the walk started (date and time), its day, rounds, minutes for each pace, which pace is first, and how much was walked. Write it when the walk starts, at every pace change, on pause and on resume. At the end, save the walk to the Log first and only then remove what was written down. The start time is its key in the Log, so even if Iku is stopped between the two, there is still only one walk.

Nobody can know what happened after the last point that was written down. So Iku never guesses: at most one part of the walk is missing.

When Iku opens and finds a walk that never ended, while no walk is running:

| Walked so far | The day it started is today | It started on an earlier day |
|---|---|---|
| Under 1 minute | Drop it, show Home | Drop it, show Home |
| 1 minute or more | Paused, with the line about the stop | Save it, then Walk saved, with the line about the stop |
| All of it | Save it, then Walk done | Save it, then Walk done |

The walk keeps its first start time, also after Resume.

## The backup file

One file in JSON, called `iku-2027-01-14.json` after the day it was saved:

```json
{
  "app": "Iku",
  "version": 1,
  "walks": [
    { "started": 1799891520000, "day": "2027-01-14", "walkedMs": 1080000, "plannedMs": 1080000, "rounds": 3, "roundsDone": 3 }
  ],
  "weeks": [
    { "monday": "2027-01-04", "goal": 4, "met": true }
  ],
  "choices": { "rounds": "5", "paceMinutes": "3", "first": "SLOW", "goal": "4", "vibration": "true", "sound": "false", "style": "SIMPLE" }
}
```

- `started` is in milliseconds since 1970, as in the Log today.
- Save with `ACTION_CREATE_DOCUMENT`, open with `ACTION_OPEN_DOCUMENT`. Both are Android's own screens, so no permission is needed. Some drive apps give a JSON file another type, so let people pick any file and check what is inside.
- Read the whole file and check every value before you change anything. Then save all of it in one go.
- A file with a higher `version` than the app knows is refused. Later versions must still read version 1.
- The walk that is going on now is not in the file. Your data can't be reached during a walk.
- For Delete everything, delete the walks, weeks, choices and the crash report. Keep only the notes that the first open screen was shown and that Android's question was asked.
- This is a copy made by hand. It is not a sync: two phones don't follow each other.

## Crash report

Without internet, Iku can't tell anyone about a bug. So it writes a report on the phone and lets the walker share it.

- Set `Thread.setDefaultUncaughtExceptionHandler` when the app starts. It writes the report to one file and then calls the handler that was there before, so Android still sees the crash. Keep only the newest report.
- The report is plain text: date and time, version of Iku, phone model, version of Android, and the stack trace. No walks, no choices, no name.
- A tap on the message on Home opens Android's share screen with `ACTION_SEND` and the report as text. Iku picks nobody.
- Delete the report after that tap, or when the next walk starts.
- Leave the file out of the copy to a new phone.

## Moving to a new phone

Today Iku is left out of both the online backup and the direct copy from phone to phone. Allow only the direct copy.

In the manifest: `android:allowBackup="true"`, `android:dataExtractionRules="@xml/data_extraction_rules"` and `android:fullBackupContent="@xml/backup_rules"`.

```xml
<!-- res/xml/data_extraction_rules.xml, Android 12 and later -->
<data-extraction-rules>
    <!-- Nothing goes into Google's online backup. -->
    <cloud-backup>
        <exclude domain="root" />
        <exclude domain="file" />
        <exclude domain="database" />
        <exclude domain="sharedpref" />
        <exclude domain="external" />
    </cloud-backup>
    <!-- From an old phone straight to a new one is fine. -->
    <device-transfer>
        <include domain="sharedpref" path="." />
        <exclude domain="sharedpref" path="this_phone.xml" />
    </device-transfer>
</data-extraction-rules>
```

```xml
<!-- res/xml-v28/backup_rules.xml, Android 9 to 11 -->
<full-backup-content>
    <include domain="sharedpref" path="." requireFlags="deviceToDeviceTransfer" />
    <exclude domain="sharedpref" path="this_phone.xml" />
</full-backup-content>
```

```xml
<!-- res/xml/backup_rules.xml, Android 8, which doesn't know requireFlags: nothing at all -->
<full-backup-content>
    <exclude domain="root" />
    <exclude domain="file" />
    <exclude domain="database" />
    <exclude domain="sharedpref" />
    <exclude domain="external" />
</full-backup-content>
```

Keep these in a file of their own, `this_phone`, which is not copied: the walk that is going on, whether the first open screen was shown, and whether Android's question was asked. The new phone has to ask for notifications again.

Check both ways with Android's [guide to testing backup](https://developer.android.com/identity/data/testingbackup): the online backup must hold nothing. Not every phone maker copies apps from outside the Play Store, so this is a bonus and the file is the sure way.

## Privacy policy

[PRIVACY.md](../PRIVACY.md) says today that Iku saves three choices, and that everything is left out of backups. With this design that is no longer true. Set the new date, and use this for the first part, up to "Permissions":

> **Iku does not collect, share or sell any data.** It has no account, no ads and no analytics. It does not have permission to use the internet, so it cannot send anything from your phone by itself.
>
> ## What Iku stores
>
> Iku saves:
>
> - your choices: rounds, minutes for each pace, which pace comes first, weekly goal, buzz style, and whether vibration and sound are on
> - your walk log: when each walk started, how long you walked and how many rounds you did. You can delete any walk from it
> - the result of each week: your goal and whether you met it
> - how far you are during a walk, so the walk is not lost if your phone stops Iku
> - if a bug closes Iku: a short report with the time, the version of Iku, the phone model, the version of Android and where in the code it went wrong. It says nothing about your walks
>
> All of it stays on your phone and is left out of Google's online backup. Delete everything in Iku, uninstalling Iku, or clearing its storage in Android settings deletes it.
>
> ## What can leave your phone
>
> Three things, and only when you do them yourself.
>
> **A copy.** Save a copy puts your walks, weeks and choices in one file, only when you press it, and only in the place you pick. If you pick a drive app such as Google Drive, that app stores the file under its own rules. Anyone who can open the file can read it. Deleting Iku does not delete the file.
>
> **A report about a bug.** It leaves your phone only if you share it. You see it first and pick who gets it. Iku deletes it afterwards, or when your next walk starts.
>
> **A new phone.** When you set up a new phone from your old one, Android may copy your walks, weeks and choices straight to it.

Add one line to the table of permissions, for `POST_PROMOTED_NOTIFICATIONS`:

| Permission | Why Iku has it |
|---|---|
| Live notifications | To show the pace and the time left at the top of the screen, on Android 16 and later |

## Still to find out

Parked for later. Both need a real phone, and neither stops a part from being built.

1. **Is the orange easy to read in full sun?** Only a real phone outdoors can answer that.
2. **What should happen during a phone call?** Left open on purpose: try it on a phone first. Android refuses other sounds during a call, so with the rule in "Tones" there are no tones then, only the buzz. Check that the buzz can be felt while talking, and that it doesn't disturb the call.

## Later, not now

**Help with battery savers.** Xiaomi, Samsung, Oppo and Vivo may stop an app that runs with the screen off. A guide for each brand is too much for now: Iku is used on a Nothing phone, and a walk that was stopped is not lost. Look at it again when someone walks with one of those phones.
