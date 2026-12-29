# How Iku works

You need no Android experience to read this.

## The big idea

Imagine a friend walking beside you with a stopwatch. Every 3 minutes they tap your shoulder: "faster now", "slower now". Iku is that friend, and the tap is a vibration.

The hard part is that a phone tries to sleep when you lock it, to save battery. A sleeping friend can't tap your shoulder. Most of the interesting code is about staying awake politely.

## The pieces

| File | Its job | Like |
|---|---|---|
| `logic/Walk.kt` | Works out which part of an interval walk you are in | The rule book |
| `logic/FreeWalk.kt` | Turns GPS readings into time, distance and a route | The map maker |
| `logic/Weeks.kt` | Adds up weeks, the goal and the streak | The calendar on the wall |
| `logic/BuzzStyle.kt` | Lists the 5 buzz styles, with their tones | A songbook |
| `walk/WalkService.kt` | Runs an interval walk while the phone is locked | The friend with the stopwatch |
| `walk/FreeWalkService.kt` | Listens to GPS during a free walk | The friend with the map |
| `walk/Buzzer.kt`, `walk/Beeper.kt` | Play a buzz, and a tone | The tap on the shoulder |
| `walk/Notifications.kt` | Shows the walk outside the app, and the reminders | A name badge |
| `walk/WalkState.kt` | Holds what is happening now | A shared whiteboard |
| `data/Store.kt` | Keeps the walks on your phone | The diary |
| `data/Choices.kt` | Remembers your choices | A sticky note |
| `ui/` | Draws the screens | The face |
| `PhoneChecks.kt` | Tells you if a phone setting would get in the way | A safety check |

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

A style is only a list of numbers. `700, 500, 700` means buzz for 700 milliseconds, rest for 500, buzz for 700. Each style has one list for fast and one for slow. The "walk done" buzz is the same in all of them, so you learn it once.

There is no way to build your own pattern, on purpose: two buzzes that feel the same in a pocket would make the timer useless.

## Why the buzz is labelled as an alarm

Android ignores most vibrations from an app you are not looking at. Alarms are allowed, so Iku labels its buzz as one.

## Why pausing takes a hold

In your hand or pocket, the screen gets touched by accident. A tap does nothing. Holding for 1 second pauses. People who use TalkBack, Android's screen reader, use its normal double tap instead.

The notification has no buttons, for the same reason. A tap on it opens Iku.

## Locking the phone during a buzz

Android stops an app's vibration when you press the power button. If that cuts a signal short, Iku waits half a second and plays it again from the start, so you always feel the whole signal.

## How a free walk works

GPS is never exact. Even when you stand still, it says you wander around by a few metres. If Iku simply added up every step GPS reports, a rest on a bench would become a walk.

So Iku asks: did you stay inside a small circle for about 14 seconds? Then you are resting, and it goes back to the moment you stopped. To start again, you must really move away. One reading in an impossible place is ignored. In a tunnel, Iku waits, and draws a straight line when GPS comes back.

If you forget to finish, Iku reminds you after 15 minutes. It never ends the walk itself, but it offers to end it where you stopped.

## How the walk log works

When a walk is over, Iku writes down when it started, how long you walked and how many rounds you did. Pauses don't matter: a walk with a pause still counts, and the paused time is left out.

A walk you end early is saved too. Under 1 minute, nothing is saved, because that was probably a mistake.

The walk is also written down while it is still going on. If the phone stops Iku or restarts, the walk is still there when you open Iku again.

Deleting a walk happens at once, with an Undo button for a few seconds.

## Why the timer shows on the lock screen

Many phones hide "silent" notifications when they are locked. Iku's is a normal one with its sound and vibration turned off: you can see it, but only the walking signals buzz.

Android 14 and later let you swipe it away. That hides the timer but does not stop the walk. It comes back at the next pace change, or as soon as you open Iku.

## How we know it works

`WalkTest.kt` is a list of small automatic checks, such as "at exactly 3 minutes, the pace changes". They run in a moment, every time the code changes, on GitHub too. Others check the buzz styles, the weeks, the backup file and the free walk.

`FreeWalkTest.kt` makes up walks on the computer. It knows the true path, adds the kind of mistakes a real GPS makes, and checks that Iku still finds the right distance. It does that 40 times for each kind of walk, with different mistakes each time.
