# NOTES

## Key design decisions

1. **The server owns every number on screen.** Balance, billed minutes, charged total, and elapsed time all come from the server clock and ledger. The Android app keeps an elapsed value only so the timer can tick between replies. Each server reply replaces it.

2. **Prepaid minutes, debited when they start.** Minute 1 is debited on connect. Minute *n* is debited at (n-1) × 60 s. That matches "₹1 per started minute" (61 s bills ₹2), and a ₹5 wallet buys exactly five minutes. I chose this over holding ₹1 at start: a hold needs a second balance state (held vs. free) and buys nothing here.

3. **A double charge can't happen by construction.** `Store.debitCallMinute` accepts only `billedMinutes + 1`. Heartbeats can settle as often as they like, but a minute that's already billed can't be billed again. Every balance change is also a ledger entry, so the balance always equals the sum of the ledger.

4. **Auto-end at zero ends at the paid boundary.** When the next started minute can't be funded, the call ends at the end of the last paid minute (`balance_exhausted`). The caller gets every minute they paid for, and nothing extra is debited.

5. **Only the sweeper ends a silent call.** A call with no heartbeat for 45 s is cut at its last heartbeat (`disconnected`). Heartbeats and hang-ups bill up to their own timestamp. See the mistake below.

6. **A top-up can't revive a finished call.** Before crediting money, a top-up first brings any exhausted call to its paid boundary.

7. **Double taps are safe on both sides.** The server returns the call that's already active (200), not a second call. The view model ignores a Call tap while the first start request is still in flight.

8. **Mock OTP, handled properly.** Codes are stored as SHA-256 hashes and compared in constant time. They expire after 5 minutes, are single-use, and lock after 5 wrong attempts. Requesting a new code can't reset the lock until the old code expires.

9. **In-memory storage.** The brief allows it. Each billing step is synchronous, so it's atomic on Node's single thread. Moving to SQLite would mean wrapping the same functions in transactions.

10. **Android networking: OkHttp and `org.json`.** This has fewer dependencies than kotlinx-serialization, and `org.json` ships with Android. Requests, parsing and the request log all live in `data/PulseRepositoryImpl.kt`.

11. **Four small Android layers.** `domain/` holds the models and the `PulseRepository` interface. `data/` implements the interface over HTTP. `presentation/PulseViewModel.kt` holds the UI state and actions. The screens only read state and call the view model. The view model sees `PulseError` values, never HTTP codes. I kept it to these files so the flow is easy to follow in a live walkthrough.

## One thing the AI got wrong, and what was fixed

*Draft. The assistant made this fix, not the candidate, so review it and put it in your own words before submitting.*

The first version of the billing code called the silence check from the read paths: `GET /calls/:id`, `GET /wallet`, top-up, and the start-while-active check. Heartbeats and hang-ups didn't call it. So a call with a long gap in heartbeats could end as `disconnected` or keep billing, depending on which request reached the server first.

The fix: only the sweeper cuts silent calls, and requests bill up to their own timestamp. A hang-up 61 s in, with no heartbeats, now bills ₹2, and a GET leaves a silent call alone.

## Verification

- Release APK v0.1.0 is signed with a demo key and installs and launches on the emulator. It is attached to the GitHub release, not committed, because build outputs stay out of the repo.
- Demo recording of the app working: `App Working Functionality.mp4` in the project root (1 min 57 s).
- `npm test` on the backend runs the two required billing tests (double heartbeat, auto-end at zero). Both pass.
- `tsc --noEmit` on the backend is clean.
- Live run on the real clock: a ₹1 wallet with heartbeats every 15 s. The call ended at 60 s with `balance_exhausted`, and the wallet stayed at ₹0.
- Android: the debug build compiles without Kotlin warnings. On the emulator I observed the in-call screen during a live call: elapsed time and the server balance were both updating.

## Known limits

- In-memory data, so a restart resets everything.
- No refresh tokens, and sessions don't expire.
- No per-phone rate limit on OTP requests. The 5-attempt lockout is the only brute-force protection.
- Cleartext HTTP to the backend, dev only.
- One seeded listener, with no search or pagination.
