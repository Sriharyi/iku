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
| `walk/Buzzer.kt` | Makes each vibration pattern | The tap on the shoulder |
| `walk/WalkNotification.kt` | Shows the walk in the notification area | A name badge |
| `walk/WalkState.kt` | Holds what is happening now: ready, walking or done | A shared whiteboard |
| `ui/` | Draws the four screens | The face |
| `PhoneChecks.kt` | Warns you if a phone setting would block the buzz | A safety check |
| `LastLength.kt` | Remembers the last walk length you chose | A sticky note |

## Why the timer never drifts

A simple timer counts: one second, two seconds, three seconds. If each count is a tiny bit late, the lateness piles up.

Iku never counts. It writes down the moment you started, and later asks "how long ago was that?" If you started at 7:00 and it is now 7:04, you are 4 minutes in, so you are in the slow part. One late check can't spoil the next.

A pause works the same way. Iku adds up how long you were paused and subtracts it.

It also uses the phone's "time since it was switched on" clock, not the clock on the wall, so changing the time or crossing a time zone changes nothing.

## How it stays awake

1. **A foreground service.** This tells Android "the user knows I am running, please don't stop me". In return, Android makes the app show a notification.
2. **A wake lock.** This keeps the phone's processor awake while the screen stays off. Iku lets go of it when you pause or finish, and it has a time limit in case something goes wrong.

## Why the buzz is labelled as an alarm

Android ignores most vibrations from an app you are not looking at. Alarms are allowed, so Iku labels its buzz as one.

## Why pausing takes a hold

In your hand or pocket, the screen gets touched by accident. A tap does nothing. Holding for 0.7 seconds pauses. People who use TalkBack, Android's screen reader, use its normal double tap instead.

## How we know it works

`WalkTest.kt` is a list of small automatic checks, such as "at exactly 3 minutes, the pace becomes slow". They run in a moment, every time the code changes, on GitHub too. They cover the start, every change, a pause and the finish for all three lengths.
