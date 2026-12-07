# Pulse: paid audio-call demo

A caller spends wallet credits to talk to a listener, billed per started minute. Media is mocked; no WebRTC or audio vendor is involved. The **server is the source of truth** for balance and billing. The Android client only displays what the server returns.

- **Backend:** Node 22 + TypeScript, no runtime dependencies, in-memory store (`backend/`)
- **Client:** native Android, Kotlin + Jetpack Compose (`android/`)
- **Demo recording:** [App Working Functionality.mp4](App%20Working%20Functionality.mp4) (1 min 57 s, in the project root)

```
Pulse_Assignment/
  backend/   server, billing, tests
  android/   Compose app (Gradle wrapper included)
  README.md  NOTES.md  .gitignore
```

## 1. Run the backend

Requires **Node 22.18+**. TypeScript runs directly through Node's built-in type stripping, so there is no build step.

```powershell
cd backend
npm install
npm start          # listens on http://127.0.0.1:3000
```

Environment variables (all optional):

| Variable | Default | Purpose |
|---|---|---|
| `PORT` | `3000` | Port to listen on |
| `HOST` | `127.0.0.1` | Set to `0.0.0.0` so a physical phone on the same Wi-Fi can connect |
| `EXPOSE_DEV_OTP` | `1` (`0` if `NODE_ENV=production`) | Puts the OTP code in the server log and in the `dev_code` response field |

Health check: `curl http://127.0.0.1:3000/health`

### Run the tests

```powershell
cd backend
npm test
```

No server is needed. The two tests use a fake clock: a double heartbeat in the same minute charges once, and a call auto-ends at zero balance with no extra debit.

## 2. Run the Android app

Requires Android Studio (or JDK 17+ and the Android SDK, platform 36), and an emulator or device running API 26+.

```powershell
cd android
.\gradlew.bat installDebug                                   # emulator: backend at http://10.0.2.2:3000
.\gradlew.bat installDebug -PapiBaseUrl=http://192.168.1.20:3000   # physical phone: your laptop's LAN IP
```

The emulator reaches the laptop's `localhost` at `10.0.2.2`. For a physical phone, start the backend with `HOST=0.0.0.0` and pass your laptop's LAN address with `-PapiBaseUrl`. The app allows cleartext HTTP because it is a dev build. Use HTTPS for anything real.

### Release APK

[Pulse-0.1.0-release.apk](https://github.com/devduniya/Pulse_Assignment/releases/download/v0.1.0/Pulse-0.1.0-release.apk) is attached to the [v0.1.0 release](https://github.com/devduniya/Pulse_Assignment/releases/tag/v0.1.0), not committed to the repo. It is about 8 MB and signed with a demo key.

```powershell
adb install -r Pulse-0.1.0-release.apk   # start the backend first; the APK defaults to http://10.0.2.2:3000
```

To build it yourself, run `.\gradlew.bat assembleRelease`. Signing reads `pulseReleaseStoreFile`, `pulseReleaseStorePassword`, `pulseReleaseKeyAlias` and `pulseReleaseKeyPassword` from your Gradle user properties, so no secrets are in the repo. Without them the build produces an unsigned APK.

### What the app shows

- **Pages**, one composable file each in `ui/screens/`: Login, Home (wallet balance, top-up, listeners) and In call (live timer, server balance, End call, and a summary once the call ends).
- **Reusable widgets**, one file each in `ui/components/`: cards, buttons, status pill, avatar, animated money figure, on-air rings, toast, and the API log.
- **Toasts:** each successful or failed POST, PUT or PATCH the user triggers shows one short message at the bottom of the screen. Green means success, red means failure. On failure the message is the server's error text. The toast closes on its own (a few seconds) or on tap. The raw response is never shown.
- **API log:** the header button "API log · N" lists every request this session, with method, path, status and timing. Heartbeats appear only here. GET requests never produce a toast, and the log never shows response bodies.

### Code layout (Android)

- `domain/`: plain models in `Models.kt` and the `PulseRepository` interface. No Android or HTTP code.
- `data/PulseRepositoryImpl.kt`: the only file that talks to the backend (requests, JSON parsing, request log).
- `presentation/PulseViewModel.kt`: UI state, actions and toasts. It sees only domain types, never HTTP errors.
- `ui/`: Compose screens and widgets. They read state and call view-model functions.
- `PulseApplication.kt`: creates the repository once for the app.

## 3. Test accounts and top-up

| Who | Phone | Starting balance | Notes |
|---|---|---|---|
| Caller (seeded) | `+910000000001` | ₹0 | Log in with the OTP shown on screen |
| Listener | (id `asha`) | n/a | "Asha", auto-accepts |

Any other valid E.164 number also works. It is created on first login with ₹0.

**OTP:** there is no SMS. The code is printed in the backend log (`[mock-sms] OTP for ...`) and returned as `dev_code`. The app shows it on the login screen, with a **Use it** button. Codes last 5 minutes, are single-use, and lock after 5 wrong attempts.

**Top-up, in the app:** on Home, enter an amount under **Add money** and tap **Top up**. Amounts are whole rupees from 1 to 10,000.

**Top-up, from the command line** (PowerShell):

```powershell
$b = "http://127.0.0.1:3000"
$o = Invoke-RestMethod -Method Post -Uri "$b/auth/otp/request" -ContentType application/json -Body '{"phone":"+910000000001"}'
$v = Invoke-RestMethod -Method Post -Uri "$b/auth/otp/verify" -ContentType application/json `
      -Body (@{ phone = "+910000000001"; code = $o.dev_code } | ConvertTo-Json)
Invoke-RestMethod -Method Post -Uri "$b/wallet/topups" -ContentType application/json `
      -Headers @{ Authorization = "Bearer $($v.token)" } -Body '{"amount":5}'
```

Or with curl (bash): request the code, verify it, then send the token as `Authorization: Bearer <token>` to `POST /wallet/topups` with `{"amount":5}`.

Data lives in memory. Restarting the backend resets every balance and session.

## 4. API

Send JSON with `content-type: application/json`. Authenticated routes take `Authorization: Bearer <token>`. Errors look like `{ "error": { "code": "...", "message": "..." } }`.

| Method | Path | Auth | Body | Response |
|---|---|---|---|---|
| POST | `/auth/otp/request` | no | `{ phone }` | `{ expires_in_seconds, dev_code? }` |
| POST | `/auth/otp/verify` | no | `{ phone, code }` | `{ token, user: { id, phone, balance } }` |
| GET | `/wallet` | yes | | `{ balance, currency }` |
| POST | `/wallet/topups` | yes | `{ amount }` | `{ balance, credited, currency }` |
| GET | `/listeners` | yes | | `{ listeners: [{ id, name }] }` *(extra)* |
| POST | `/calls` | yes | `{ listener_id }` | `201` new call, `200` if one is already active |
| GET | `/calls/:id` | yes | | call *(extra, for resync)* |
| POST | `/calls/:id/heartbeat` | yes | | call. Send about every 15 s |
| POST | `/calls/:id/end` | yes | | call. Idempotent |

A call object:

```json
{
  "id": "…", "status": "active|ended",
  "listener": { "id": "asha", "name": "Asha" },
  "started_at": "…", "ended_at": null,
  "end_reason": null,
  "elapsed_seconds": 61, "billed_minutes": 2, "charged_total": 2,
  "balance": 3, "rate_per_minute": 1
}
```

`end_reason` is `user_ended`, `balance_exhausted`, or `disconnected`. Every field is computed on the server.

Error codes: `invalid_phone`, `otp_not_requested`, `otp_expired`, `invalid_code`, `too_many_attempts`, `unauthorized` (401), `invalid_amount`, `listener_not_found`, `insufficient_balance` (402), `call_not_found` (404; also used for another user's call), `not_found`, `method_not_allowed`.

## 5. Billing rules

- **Rate:** ₹1 per started minute.
- **First minute is debited on connect.** I chose this over holding ₹1. `POST /calls` needs a balance of at least ₹1, otherwise it returns `402 insufficient_balance`.
- **Minute *n* is paid when it starts,** at `(n-1) × 60 s`. A 61-second call bills ₹2. Two heartbeats in the same minute bill once. Minutes are debited in strict order, so a minute can't be charged twice.
- **Auto-end at zero:** when the next minute can't be paid, the call ends at the end of the last paid minute (`balance_exhausted`). A ₹5 wallet gets exactly 5 minutes, and nothing extra is debited.
- **Silent phones:** the sweeper (every 5 s) ends a call with no heartbeat for 45 s, billed only up to its last heartbeat (`disconnected`).
- **Hang-up** bills up to the hang-up time (`user_ended`).
- **Double tap on Call** returns the call that's already active, so it creates one call and one charge.

## 6. Demo video and script

The recording [App Working Functionality.mp4](App%20Working%20Functionality.mp4) is in the project root. The steps below are the script it follows.

1. Log in as `+910000000001`. Tap **Use it**, then **Verify and continue**.
2. Enter `5` and tap **Top up**. Balance shows ₹5.
3. Tap **Call** on Asha. Elapsed time ticks. The balance is ₹4, from the server, and the minute count goes up at 60 s.
4. Tap **End call**, then **Done**. Balance is back on Home.
5. **Auto-end:** log out, log in as `+919999999999`, top up `1`, call Asha. The balance goes to ₹0 when minute 1 is paid. About 60 s later the call ends with "the wallet ran out".

## 7. Known limits (deliberate, for a demo)

- In-memory state only. A real system would use a database with transactional debits.
- No refresh tokens. Sessions never expire while the process runs.
- OTP requests have no per-phone rate limit. The 5-attempt lockout is the only brute-force protection.
- Cleartext HTTP to the backend. Dev only.
- No pagination or listener search. There's one seeded listener.
- Balance and charges are only refreshed by the app's requests. The app shows what the last reply said.
