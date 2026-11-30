# Ana · Sync scenarios

What the user sees, step by step, under the rule in `design.md` section 6:
**the history in Ana belongs to the connected account; Disconnect moves it out of the app into that account's Drive.**

1. **Never connect.** History lives only on the phone. Uninstalling or losing the phone loses it.
2. **Connect for the first time after using Ana.** The sits on the phone are uploaded. Nothing on screen changes; Settings shows `✓ Synced · time`.
3. **New phone.** Install Ana (empty), connect the same account: the whole history, streak and stats come down, with the synced settings (countdown, timer buttons). Alert settings start at their defaults on the new phone.
   - 3b. Sat on the new phone before connecting: those sits are uploaded and the old history downloaded; both end up together.
4. **Two devices, one account.** A sit saved on the phone appears on the tablet the next time Ana opens there, and the other way round.
5. **Offline.** Sits are saved on the phone and sync on their own when the network returns.
6. **Disconnect, then connect the same account again.** Ana syncs, then the app is empty (the note under Disconnect says the history moved to Drive). Connecting again brings it all back.
   - 6b. Disconnect while offline with unsynced sits: the button is hidden (the card says `Offline · 2 sits not synced`) until the network returns and the sits have synced.
7. **One person moves to a new account for good.** Disconnect the old account (app empty), connect the new one: it starts empty, streak 0. The old history stays in the old account's Drive.
8. **A shared tablet.** Each person disconnects before handing over; the next person connects their own account and sees only their own history.
9. **Delete one sit.** Hold the bin icon on its row in History for 2 s. It disappears on the other devices after they sync.
10. **Delete all history while another device is offline.** Sits that started before the delete are removed everywhere; sits the offline device saved after the delete are kept and uploaded.
11. **Delete all history while not connected.** Only the phone's history goes (it is the only copy). An old account's Drive history is untouched, and connecting that account later brings it down as expected.
12. **A sit waiting for Save or Discard.** The Complete screen blocks the rest of Ana, so a Disconnect cannot happen until it is decided.
13. **Drive access expires or is revoked.** Ana keeps working and saving locally; Settings shows `⚠ Signed out · 2 sits not synced` with a **Reconnect** button. Reconnecting the same account resumes sync with nothing lost.

Known trade-offs: scenario 1 can lose data (by choice, nothing is forced); scenario 6 may surprise a user when history leaves the screen (the note under Disconnect explains it); scenario 7 does not carry history to a new account.
