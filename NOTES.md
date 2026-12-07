# NOTES

## Key design decisions

1. **The server owns every number.** Balance, billed minutes, charge and elapsed time come from the server clock and ledger. The app ticks elapsed time between replies, and each reply replaces it.
2. **Prepaid minutes, debited on start.** Minute 1 is debited on connect and minute *n* at `(n-1) × 60 s`, so a ₹5 wallet buys exactly five minutes. Holding ₹1 would need a second balance state (held vs. free) for no gain.
3. **No double charge.** `Store.debitCallMinute` accepts only `billedMinutes + 1`, and every balance change is a ledger entry, so the balance always equals the ledger sum.
4. **Auto-end at zero ends at the paid boundary** with `balance_exhausted`. The caller gets every paid minute and nothing extra is debited.
5. **Only the sweeper ends a silent call.** After 45 s without a heartbeat it is cut at the last heartbeat (`disconnected`). Heartbeats and hang-ups bill up to their own timestamp.
6. **A top-up can't revive a finished call.** It first settles any exhausted call to its paid boundary.
7. **Double taps are safe.** The server returns the active call (200). The view model ignores Call taps while a start is in flight.
8. **OTP:** codes are stored as SHA-256 hashes and compared in constant time. They expire after 5 minutes, are single-use, and lock after 5 wrong attempts. A new code can't reset the lock until the old one expires.
9. **In-memory storage**, as the brief allows. Each billing step is synchronous, so it is atomic on Node's single thread. SQLite would wrap the same functions in transactions.
10. **Android networking** uses OkHttp and `org.json`, with fewer dependencies than kotlinx-serialization. Requests, parsing and the request log all live in `data/PulseRepositoryImpl.kt`.
11. **Four small Android layers:** `domain/`, `data/`, `presentation/`, `ui/`. The view model sees `PulseError`, never HTTP codes.

## One thing the AI got wrong, and what was fixed

The first billing version ran the silence check on read paths (`GET /calls/:id`, `GET /wallet`, top-up, start-while-active) but not on heartbeats or hang-ups. A call with a long heartbeat gap could end as `disconnected` or keep billing, depending on which request arrived first.

The fix: only the sweeper cuts silent calls, and every request bills up to its own timestamp. A hang-up 61 s in with no heartbeats now bills ₹2, and a GET leaves a silent call alone.

## Verification

- `npm test`: both required billing tests pass. `tsc --noEmit` is clean.
- Live run on the real clock: a ₹1 wallet with heartbeats every 15 s ended at 60 s with `balance_exhausted`, and stayed at ₹0.
- The Android debug build compiles with no Kotlin warnings. On the emulator, elapsed time and the server balance updated during a live call.
- Release APK v0.1.0 installs and launches on the emulator.
