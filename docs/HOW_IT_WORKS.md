# How Iku works

You need no Android experience to read this.

## The big idea

Imagine a friend walking beside you with a stopwatch. Every 3 minutes they tap your shoulder: "faster now", "slower now". Iku is that friend, and the tap is a vibration.

The hard part is that a phone tries to sleep when you lock it, to save battery. A sleeping friend can't tap your shoulder. Most of the interesting code is about staying awake politely.

## The pieces

| File | Its job | Like |
|---|---|---|
| `walk/Walk.kt` | Works out which part of the walk you are in | The rule book |
| `walk/WalkService.kt` | Runs the walk while the phone is locked | The friend with the stopwatch |
| `walk/BuzzStyle.kt` | Lists the 9 buzz styles, as buzz and gap lengths | A songbook |
| `walk/Buzzer.kt` | Plays a pattern on the phone | The tap on the shoulder |
| `walk/WalkNotification.kt` | Shows the walk in the notification area | A name badge |
| `walk/WalkState.kt` | Holds what is happening now: ready, walking or done | A shared whiteboard |
| `ui/` | Draws the five screens | The face |
| `PhoneChecks.kt` | Warns you if a phone setting would block the buzz | A safety check |
| `Choices.kt` | Remembers your walk length, first pace and buzz style | A sticky note |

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

A style is only a list of numbers. `800, 250, 800` means buzz for 800 milliseconds, rest for 250, buzz for 800. Each style has one list for fast and one for slow. The "walk done" buzz is the same in all of them, so you learn it once.

There is no way to build your own pattern, on purpose: two buzzes that feel the same in a pocket would make the timer useless.

## Why the buzz is labelled as an alarm

Android ignores most vibrations from an app you are not looking at. Alarms are allowed, so Iku labels its buzz as one.

## Why pausing takes a hold

In your hand or pocket, the screen gets touched by accident. A tap does nothing. Holding for 0.7 seconds pauses. People who use TalkBack, Android's screen reader, use its normal double tap instead.

The notification has a Pause button too. On the lock screen it asks you to unlock the phone first, for the same reason. Phones older than Android 12 can't do that, so there you pause in the app.

## Locking the phone during a buzz

Android stops an app's vibration when you press the power button. If that cuts a signal short, Iku waits half a second and plays it again from the start, so you always feel the whole signal.

## Why the timer shows on the lock screen

Many phones hide "silent" notifications when they are locked. Iku's is a normal one with its sound and vibration turned off: you can see it, but only the walking signals buzz.

Android 14 and later let you swipe it away. That hides the timer but does not stop the walk. It comes back at the next pace change, or as soon as you open Iku.

## How we know it works

`WalkTest.kt` is a list of small automatic checks, such as "at exactly 3 minutes, the pace changes". They run in a moment, every time the code changes, on GitHub too. They cover the start, every change, a pause and the finish, for all three lengths, started slow and started fast. `BuzzStyleTest.kt` checks that fast, slow and done are never alike in any style.
