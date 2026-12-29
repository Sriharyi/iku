# Iku design guide

This is the finished design for Iku, called Running track. It tells you what every screen looks like, says and does, and the order to build it in. Where the app and this guide differ, this guide wins.

**If you are the one building it:** build one part at a time, in the order below. Match the numbers and words exactly. If something is unclear, or this guide can't work on a real phone, ask before you choose. Stop at the end of each part so it can be tried on a phone.

The pictures are in [design/](design/). Look at them before you build a screen.

## The idea

- Iku is held in the hand on a walk. **The buzz is the main signal**, the screen is second, and sound is extra and off at first.
- Green is always Slow and orange is always Fast, and the word is always there too.
- While walking, the whole screen has the colour of the pace, so one glance is enough.
- One lap of the track is one round. The numerals are made of lanes, like the track.
- Calm: no red, no guilt, no badges, no points, no confetti, no exclamation marks. Plain short words, only the first letter in capitals.
- No internet, no account, nothing leaves the phone. Do not add the internet permission.

## Build order

### Part 1: the walk

Home, Slow, Fast, the pace change, Hold to pause, Paused, Walk done and Walk saved.

Pictures: [before and during a walk](design/1-walk-light.png), [the rest of the walk](design/1-walk-and-done-light.png), and in dark: [one](design/1-walk-dark.png), [two](design/1-walk-and-done-dark.png).

- New colours, the font, the numerals and the track. Remove the old pace colours and the time ring.
- The Ready screen becomes Home. Rounds go from 1 to 7 with minus and plus, instead of the three fixed lengths. Keep what people had saved: `SHORT` is 3 rounds, `STANDARD` 5, `LONG` 7.
- Holding to pause takes 1000 ms. It is 700 today.
- The words on screen are Slow and Fast, not Walk slow and Walk fast.
- In this design, Walk saved takes the place of the question Keep walk or Delete walk. The walk is saved, and can be deleted in the Log. Ask first, see "Still to find out".
- Until part 3, Settings opens a plain page with today's "Which pace first?" and "Change buzz style", so nobody loses a choice. Until part 4, Log opens today's log, the weekly goal is 4 days, Goal met is not shown, and the streak line stays empty, except for the words of a first walk. Until part 2, the phone messages stay as they are today, but in the new place and style.

Done when:
- A walk with 1 minute for each part, in a test build, goes through every part and ends on Walk done.
- Fast first swaps the sides of the track.
- 7 rounds are easy to see on a real phone, outdoors.
- It works in light, in dark, and with the largest text size.

### Part 2: the phone

The first open screen, the notification, the chip in the status bar and the phone messages.

Pictures: [light](design/2-phone-light.png), [dark](design/2-phone-dark.png). Android draws the lock screen, the panel and the chip. The app only gives the words, the icon and the colours of the bar.

- The title counts down, such as Fast, 2:05 left. The bar has one part for each pace.
- No buttons in the notification. Today it has Pause and Keep walking. A tap on it opens Iku.
- The Do Not Disturb message that starts with "Do Not Disturb is on. If it blocks alarms" goes away. It warned about something that is mostly not a problem.

Done when:
- On a real walk with the phone locked, the title is right each time the screen turns on, and every buzz comes on time.
- The battery use of one 30-minute walk is compared with version 1.2.0. If it is clearly higher, say so and stop.
- The bar still reads well with 7 rounds, which is 14 parts.
- On a phone older than Android 16 there is one plain bar and nothing is broken.

### Part 3: the buzzes and Settings

Settings, Buzz style, the five styles, Start with, Minutes for each pace, Vibration and Sound.

Pictures: [light](design/3-settings-light.png), [dark](design/3-settings-dark.png).

- Five styles instead of nine. Remove Classic, Gallop, Speed change, Count, Strong and Long alarm. A person who had one of those gets Simple. `Choices.kt` already does that when it can't find a saved name.
- Simple is new, though the name is old: the numbers are different, and Fast now rises.
- Buzzes get a strength, which the app doesn't have today.
- Sound is new. The app has none today. Each buzz gets one tone, so what you hear has the same beat as what you feel.

Done when:
- Each style was felt in the hand on a real phone, and Slow, Fast and Walk done can't be mixed up. **Gears, Waves and the new Simple have never been felt yet**, so their numbers may need to change. Change them here too.
- The picture on a Try card fills in step with the buzz, and with Sound on the tones start and stop with the buzzes.
- `BuzzStyleTest` covers the five styles.

### Part 4: weeks and the Log

The weekly goal, the streak, Goal met and the new Log.

Pictures: [light](design/4-weeks-light.png), [dark](design/4-weeks-dark.png).

- Walks already in the log stay, and count.
- Keep the result of each finished week: the goal it had and whether it was met. For the weeks before this update, work it out once from the log with the goal set at that moment, then keep it.

Done when:
- Tests cover: a missed week, a goal changed in the middle of a week, a deleted walk in an old week, a walk that ends early, and weeks with no walks at all.

### In every part

- Work on a new branch, not on `main`: the final 1.2.0 may still have to be released from there.
- Run `./gradlew testDebugUnitTest lintDebug assembleDebug`.
- Update [HOW_IT_WORKS.md](HOW_IT_WORKS.md) and the README where they no longer match. Both mention nine buzz styles, and the first also mentions the 0.7 second hold and the Pause button.
- Do not change how the walk is timed, how the service stays awake, or how a buzz that was cut is played again. That all works.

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
| outline | #8A8A8A | #7A7A7A | Days not walked, switches that are off | 3.5 light, 4.9 dark |
| quiet | #E2E2E2 | #333333 | Lanes not walked, thin lines between rows | Decoration only |

## Text

One font, Sofia Sans Semi Condensed, in one weight, Medium 500. It is free to use, under the SIL Open Font License. Put the font file and its licence in the app, since Iku works offline. The notification uses the phone's own font.

| Name | Size / line, sp | Used for |
|---|---|---|
| pace | 80 / 84 | Slow, Fast, Paused, Walk done |
| big | 40 / 44 | First open title, round number, Resume, minutes on Walk done |
| title | 32 / 40 | Week line, what comes next |
| label | 24 / 32 | Buttons, total time left, screen titles, 3 rounds |
| body | 20 / 28 | Sentences, rows in Log and Settings |
| small | 18 / 24 | Second lines, day letters, links to Log and Settings |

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
| Main button | 72 high | Start walk, Done, Allow notifications. Full width, fully round, 20 above it |
| Hold to pause | 80 high | Fully round, 2 line, always at the bottom |
| End walk | 56 high | Fully round, 2 line |
| Small buttons | 48 x 48 | Back, minus, plus, delete, Log, Settings, Undo. Nothing you can tap is smaller |
| Track | 364 x 272 | The middle is 220 x 128. Each lane is 72 divided by the rounds, less a gap of 3. Lane 0 is the inner one, and lane i bends at radius 64 + (i + 0.5) x 72 / rounds, around (136, 136) and (228, 136). A lap starts at the top and runs to the left. The pace that starts the walk has the left half |
| Day marks | 40 x 28 and 24 x 17 | The small one is for the Log |
| Rows | 64 to 76 high | Walks 68, switches and Buzz style 64, buzz styles in the list 72, settings with a second line 76 |
| Start with | 52 high | Two choices of 72 x 48 in a line of 2 |
| Try Slow, Try Fast | 120 high | Corners 28. The Undo bar is 56 high with corners 28 |
| Buzz pictures | 116 x 40 | On the Try cards. 92 x 32 in the list. Lines 10 thick with round ends |

The design is drawn on a phone of 412 by 915. On a narrower or wider one, scale the big time and the track to the width less 48. On a short phone, Walking must not scroll: make the track smaller, and never the time.

Icons are drawn in a box of 24 with a line of 2 and round ends:

| Icon | Path |
|---|---|
| Minus | `M5 12H19` |
| Plus | `M5 12H19M12 5V19` |
| Back | `M20 12H4M11 5L4 12L11 19` |
| Delete, line 1.75 | `M4 7H20M9 7V4H15V7M6 7L7 20H17L18 7M10 11V16M14 11V16` |
| Next page | `M9 5L16 12L9 19` |
| Opens outside Iku | `M9 5H19V15M19 5L6 18` |

The small icon in the notification is one lane of the track: a round shape of 20 by 14 with a line of 5 inside its edge.

## Screens

From top to bottom. Leftover height goes where it says "space". The sides are 24 and there is 16 below the last button.

### 1. First open

Only on Android 13 and later, only once, and only if notifications are not allowed yet.

1. Title, big, 16 from the top: **Your timer, on the lock screen**
2. 12 below, body, softInk: **Iku shows your pace and the time left there, so you can walk without unlocking your phone. It needs notifications for that.**
3. Space, then the picture, 364 by 330, then space. Three lanes in half circles around 182, 182, with radii of 170, 146 and 122, each 21 wide and running straight down to 290. Green on the left, orange on the right. Inside: a lock and 7:21. In front, at the bottom: the notification, with a 6 edge in the background colour.
4. Main button: **Allow notifications**. It opens Android's question. Whatever the answer is, Home comes next.
5. Text button, 48 high: **Not now**. It goes to Home, and Iku doesn't ask again.

### 2. Home

1. A row with **Log** on the left and **Settings** on the right, small, 48 high.
2. 20 below, the heading, title. 4 below that, the second line, body, softInk. The words are in "Week and streak".
3. 20 below, the seven days, Monday first. Each is a round shape of 40 by 28 with the letter 4 below, small. Walked: a line of 9 in ink. Today: a line of 2 in ink. Other days: a line of 1 in outline, with the letter in softInk.
4. Space, at least 36.
5. The track, with all lanes in full colour. The names of the paces, body, stand above its corners, 12 into its height: the first pace on the left, the other on the right. In the middle: minus, then **5 rounds** (label) over **30 min** (small, softInk), then plus.
6. Space.
7. The phone message, only if there is a problem: body, ink, at least 56 high, with the "Opens outside Iku" icon, or "Next page" if it opens Iku's Settings.
8. Main button: **Start walk**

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
5. **Ending now saves 8 min.** in the centre, body. In the first minute: **Nothing to save in the first minute.**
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
| Sound | | Switch |

20 below: **Try Slow** and **Try Fast**, side by side, 12 apart. Each has the picture of the picked style on top and its words below the card, small, softInk. With Sound on, the words under Slow end with **, with a low tone** (Simple and Waves) or **, with low tones** (the other three), and the words under Fast end with **, with rising tones**.

20 below: **Privacy policy**, 56 high, with the "Opens outside Iku" icon. It opens [PRIVACY.md](../PRIVACY.md) on GitHub in the browser. Then, small, softInk: **For general fitness. Not medical advice.**

### 10. Buzz style

Back goes to Settings.

1. The two Try cards, the same as in Settings.
2. 24 below, small, softInk: **Tap a style to pick it and feel it.** If Vibration is off in Iku: **Vibration is off in Settings, so you will only see it.** If Vibration is off and Sound is on: **Vibration is off in Settings, so you will only hear it.** On the same line, above the pictures: **Slow** and **Fast**.
3. Five rows, 72 high: a round mark of 24, the name (body), and the two pictures, 92 wide each and 16 apart.

A tap on a row picks the style and plays Slow, then Fast. There is no Save button.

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
| Phones with one strength | Ask hasAmplitudeControl. If it says no, Simple still rises because each buzz is longer, and Waves is left out of the list. |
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
| Battery use is Restricted | Battery use for Iku is Restricted, so your phone may stop the walk. | Phone settings, Iku |
| Vibration and Sound are both off in Iku | Vibration and Sound are off, so only the screen shows the pace change. | Settings in Iku |

Show one at a time: the first in this list that is true, in ink and never in red. Check again each time Home comes on screen. With no problem there is no message. The first message needs Vibration on in Iku, and the second needs Sound off.

### Read aloud by TalkBack

| What | Words |
|---|---|
| The seven days | This week: walked on Monday, Wednesday. Today is Thursday. |
| The time | 2 minutes 5 seconds left |
| The track while walking | Part 4 of 6 |
| Minus and plus on Home | One round fewer, One round more |
| The bin | Delete walk, Thu 14 Jan, 7:12 am |
| The Try cards | Try the Slow cue, Try the Fast cue |

## Rules

| About | Rule |
|---|---|
| What counts | A day counts after 1 full round. A walk that ends sooner is still saved in the Log, and the last screen says: A day counts after 1 full round. Under 1 minute, nothing is saved. |
| Streak | A week adds 1 when the goal is met. A missed week adds nothing and takes nothing away. Save each week’s result when the week ends, so a new goal or a deleted walk never changes an old week. |
| Start with | Slow unless changed in Settings. With Fast first, the track on Home swaps sides, the first line says 3 minutes fast, then 3 minutes slow, and the walk ends on Slow. |
| Cool down | A walk that is finished and ends on Fast says: Walk slowly for a few minutes to cool down. It is not shown after Slow, or when the walk was ended early. |
| Back gesture | Log, Settings and Walk done go back to Home. Buzz style goes back to Settings. While walking or paused, back leaves the app and the walk stays as it is. |
| Status bar | Draw the colour behind the status bar and the gesture bar. The icons in them are white on Slow and in dark mode, black on Fast and on light screens. |
| Larger text | Text follows the phone’s text size. The numerals and the track do not need to, as they already fill the width. If a screen gets too long, the middle scrolls and the main button stays in place. In the Log, each week then takes two lines. |
| Screen reader | The time is read as 2 minutes 5 seconds left, on request and not every second. Give Hold to pause a normal Pause action, since holding is hard with a screen reader on. |
| Notifications off | The walk still runs, with its buzzes. Only the lock screen, the panel and the chip are missing. |
| Notification bar | One part for each pace: 6 parts for 3 rounds, 14 for 7. The parts and the chip need Android 16. Before that, use one plain bar and no chip. |
| Chip | Android draws it, 96 dp wide at most, so do not count on its colours. If the words do not fit, it may show only the icon. It needs the POST_PROMOTED_NOTIFICATIONS permission and setRequestPromotedOngoing. |
| Ticking title | The title and the chip change every second while the screen is on. Stop when it turns off, and update at once when it turns on or the pace changes. Hide Android’s own countdown, so the time shows only once. |
| Limits | Rounds 1 to 7, minutes for each pace 1 to 5, weekly goal 1 to 7 days. |
| At first | 5 rounds, 3 minutes for each pace, Slow first, 4 days a week, Vibration on, Sound off, buzz style Simple. Every choice is kept for next time. |
| Clock and dates | Follow the phone’s language and its 12 or 24-hour setting. |

A walk belongs to the day it started. A week starts on Monday.

## Still to find out

Ask about these when you get there.

1. **Should the question Keep walk or Delete walk stay?** Ask before part 1. It was asked for in the 1.2.0 beta. The design leaves it out: the walk is saved, and the Log can delete it.
2. **Which volume should the tones follow?** Suggested: the music volume, with the music a little quieter for a moment, so they also work in earphones. Following the alarm volume would be louder, but could be heard by everyone around.
3. **Should Iku turn sideways with the phone?** Suggested: no. A phone in a moving hand tips over often, and the design is for a phone held upright.
4. **Is the orange easy to read in full sun?** Only a real phone outdoors can answer that.
