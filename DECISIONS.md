# Decisions

One line of why for each.

- **Grow Iku, don't start over.** Its timing already worked on a real locked phone.
- **3 rounds at first.** 18 minutes is easier to start with. Saved lengths are kept.
- **Free walk uses the phone's own GPS, not Google's location service.** That one adds a closed library.
- **No "always allow" location.** Iku does not need it. The price: after a phone restart it takes one tap to carry on.
- **Every GPS reading is saved as it arrives.** A killed app or a restart then loses nothing.
- **A rest counts from when you stopped, not from when it was noticed.** So drift adds no distance.
- **Too fast for walking is left out.** A bus ride home is the most likely forgotten walk.
- **A forgotten walk is never ended by Iku.** It reminds you after 15 minutes and offers to end where you stopped.
- **Without GPS a free walk still counts time.** Saying no to a permission should not block a walk.
- **A free walk makes the day count after 6 minutes.** That is as long as one full round.
- **An early end is saved without asking.** The Log can delete it, with Undo.
- **Sound is there, but off at first.** The buzz is the main signal.
- **Old buzz styles that are gone become Simple.** The new five are easier to tell apart.
- **One hold to finish.** A pocket can't do it, and it stays one step.

## Left for later

Backup and restore on screen (the file format is built and tested), a page for each old week, the first open screen, the moving pictures of the buzz styles and of the pace change.
