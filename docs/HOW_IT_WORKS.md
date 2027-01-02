# How Iku works

You need no Android experience to read this.

## The big idea

Imagine a friend walking beside you with a stopwatch. Every 3 minutes they tap your shoulder: "faster now", "slower now". Iku is that friend, and the tap is a vibration. If you like, it says it with a few tones too.

The hard part is that a phone tries to sleep when you lock it, to save battery. A sleeping friend can't tap your shoulder. Most of the interesting code is about staying awake politely.

## The pieces

| File | Its job | Like |
|---|---|---|
| `walk/Walk.kt` | Works out which part of the walk you are in | The rule book |
| `walk/WalkService.kt` | Runs the walk while the phone is locked | The friend with the stopwatch |
| `walk/BuzzStyle.kt` | Lists the 5 buzz styles: how long, how strong and which tone | A songbook |
| `walk/CuePlayer.kt` | Plays a pattern on the phone | The tap on the shoulder |
| `walk/Tones.kt` | Makes the tones, if Sound is on | A small bell |
| `walk/WalkNotification.kt` | Shows the timer on the lock screen | A name badge |
| `walk/WalkNote.kt` | Describes how far you are, in one line | A bookmark |
| `walk/WalkState.kt` | Holds what is happening now: ready, walking or done | A shared whiteboard |
| `walk/LoggedWalk.kt` | Describes one walk that is over | One line in a diary |
| `walk/WalkLog.kt` | Keeps the walks and the weeks on your phone | The diary |
| `walk/Week.kt` | Works out your days, your goal and your streak | A wall calendar |
| `ui/` | Draws the screens: the track, the big time, the colors | The face |
| `PhoneMessage.kt` | Warns you if a phone setting would block the buzz | A safety check |
| `Choices.kt` | Remembers what you picked in Settings | A sticky note |
| `ThisPhone.kt` | Remembers what only matters on this phone, such as the bookmark | A note on the fridge |
| `Backup.kt`, `BackupFile.kt` | Write a copy of your walks, and read it back | A photocopier |
| `CrashReport.kt` | Writes down where the app went wrong, if it does | A black box |

## Why the timer never drifts

A simple timer counts: one second, two seconds, three seconds. If each count is a tiny bit late, the lateness piles up.

Iku never counts. It writes down the moment you started, and later asks "how long ago was that?" If you started at 7:00 and it is now 7:04, you are 4 minutes in, so you are in the second part. One late check can't spoil the next.

A pause works the same way. Iku adds up how long you were paused and subtracts it.

It also uses the phone's "time since it was switched on" clock, not the clock on the wall, so changing the time or crossing a time zone changes nothing.

## How it stays awake

1. **A foreground service.** This tells Android "the user knows I am running, please don't stop me". In return, Android makes the app show a notification.
2. **A wake lock.** This keeps the phone's processor awake while the screen stays off. Iku lets go of it when you pause or finish, and it has a time limit in case something goes wrong.

## Slow first or fast first

The original Japanese study walked 3 minutes slow, then 3 minutes fast, so Iku starts slow unless you change it. A slow start also warms you up. The two paces take turns, so a slow start ends fast, and the last screen reminds you to cool down.

## How a buzz style works

A style is mostly a list of numbers. `700, 500, 700` means buzz for 700 milliseconds, rest for 500, buzz for 700. Each style has one list for Slow and one for Fast. The "walk done" buzz is the same in all of them, so you learn it once.

Some buzzes also have a strength. In Simple, the three Fast buzzes get longer and stronger, so you feel them rise. In Waves, the strength changes every 50 milliseconds, so the buzz grows and fades. Some phones can only buzz at one strength. There, a wave is made of short buzzes that get longer until they touch, then shorter again.

There is no way to build your own pattern, on purpose: two buzzes that feel the same in a pocket would make the timer useless.

## How the tones work

Every buzz has one tone. It starts with the buzz and is just as long, so your hand and your ear get the same beat. Slow is always one low note, and Fast always climbs.

There are no sound files. A tone is a wave, and Iku works out its points from the pitch. It lets each tone fade in and out a little, because a tone that starts at full volume clicks.

If you listen to music, Iku asks Android for a moment of attention. Android turns the music down, Iku plays its tones, and Android turns the music up again. Iku never stops the music, and with Sound off it never asks.

## Why the buzz is labelled as an alarm

Android ignores most vibrations from an app you are not looking at. Alarms are allowed, so Iku labels its buzz as one.

## How the track works

The track shows the whole walk. One lap is one round, and the inner lane is the first round. You always walk the left half first, so with Fast first the two colors change sides.

Nothing on the track is a picture. Iku draws it from a few numbers, for 1 to 7 rounds, each time the walker moves.

## Why pausing takes a hold

In your hand or pocket, the screen gets touched by accident. A tap does nothing. Holding for 1 second pauses. People who use TalkBack, Android's screen reader, use its normal double tap instead.

The notification has no buttons, for the same reason. A tap on it opens Iku.

## Locking the phone during a buzz

Android stops an app's vibration when you press the power button. If that cuts a signal short, Iku waits half a second and plays it again from the start, so you always feel the whole signal.

## How the walk log works

When a walk is over, Iku writes down when it started, how long you walked and how many rounds you did. Pauses don't matter: a walk with a pause still counts, and the paused time is left out.

A walk you end early is saved too, without a question. If you don't want it, delete it in the Log. Under 1 minute, nothing is saved, because that was probably a mistake.

Deleting a walk happens at once, with an Undo button for a few seconds.

## How the weekly goal and the streak work

You pick how many days a week you want to walk. A day counts after 1 full round. A week that reaches the goal adds 1 to your streak. A week that doesn't adds nothing, but it takes nothing away either: the streak is only on pause.

When a week is over, Iku writes down its goal and if you met it, and keeps that. So a new goal changes only this week and the next ones, and deleting an old walk never takes a week away.

Each walk also keeps the day it started, as a date. If you fly to another time zone, a walk on Monday evening stays on Monday.

## What happens if the phone stops Iku

Some phones close apps to save battery, and a battery can run empty. Then the friend with the stopwatch is gone, and so is everything they remembered.

So Iku writes a note at the start, at every pace change, and when you pause or resume. When you open Iku again on the same day, it reads the note and shows your walk, paused at that point. Iku can't know if you kept walking after the last note, so it never counts more than the note says.

On a later day it is too late to go on, so Iku saves the walk as it was, for the day you started. When a walk ends, Iku saves it first and throws the note away after that. If it stops right between the two, the walk is still saved once: the log knows each walk by its start time.

## Why the timer shows on the lock screen

Many phones hide "silent" notifications when they are locked. Iku's is a normal one with its sound and vibration turned off: you can see it, but only the walking signals buzz.

Its title counts down every second, but only while the screen is on. With the screen off nobody can see it, so Iku saves the battery and brings it up to date the moment the screen turns on.

Android 14 and later let you swipe it away. That hides the timer but does not stop the walk. It stays away until you open Iku again.

When a walk reaches its end, a plain notification says so, and goes away when you open Iku.

## How a copy works

Save a copy writes your walks, weeks and choices into one file, in a place you pick. It is plain text, so you can open it and read it.

When you restore a copy, Iku first reads and checks the whole file. If one thing in it is wrong, nothing changes. Then it adds the walks that are missing. Two walks with the same start time are the same walk, so restoring twice does no harm.

Android can also copy Iku straight from an old phone to a new one. Iku allows that, but it stays out of Google's online backup.

## What happens after a bug

Iku has no internet, so it can't tell anyone if it crashes. It writes a short report on your phone instead: the time, the version, the phone and where in the code it went wrong. Nothing about your walks is in it. Home then asks if you want to share it, and you pick who gets it.

## How we know it works

`WalkTest.kt` is a list of small automatic checks, such as "at exactly 3 minutes, the pace changes". They run in a moment, every time the code changes, on GitHub too. They cover the start, every change, a pause and the finish, for 1 to 7 rounds, started slow and started fast.

The other files do the same for their part:

| File | It checks |
|---|---|
| `BuzzStyleTest.kt` | Fast, Slow and done are never alike, and the tones start and stop with the buzzes |
| `LoggedWalkTest.kt` | What the log saves, and that old walks still count |
| `WalkNoteTest.kt` | A stopped walk comes back right |
| `WeekTest.kt` | Which days and weeks count, after a new goal or a deleted walk too |
| `ChoicesTest.kt` | Choices from older versions still work |
| `PhoneMessageTest.kt` | The right warning shows, and a crash report says nothing about walks |
| `BackupTest.kt` | A copy reads back the same, and a damaged file changes nothing |
