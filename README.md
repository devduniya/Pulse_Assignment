# Pulse: paid audio-call demo

A caller spends wallet credits to talk to a listener, billed per started minute. Media is mocked. The server is the source of truth for balance and billing; the Android client only displays what the server returns.

- **Demo recording:** [App Working Functionality.mp4](App%20Working%20Functionality.mp4) (1 min 57 s)
- **Release APK:** [Pulse-0.1.0-release.apk](https://github.com/devduniya/Pulse_Assignment/releases/download/v0.1.0/Pulse-0.1.0-release.apk) on the [v0.1.0 release](https://github.com/devduniya/Pulse_Assignment/releases/tag/v0.1.0) (demo-signed, about 8 MB)

```
backend/   Node + TypeScript server, billing, tests
android/   Kotlin + Jetpack Compose client
```

## 1. Backend

Requires Node 22.18+. There is no build step; TypeScript runs through Node's type stripping.

```powershell
cd backend
npm install
npm start      # http://127.0.0.1:3000
npm test       # the two required billing tests, no server needed
```

| Variable | Default | Purpose |
|---|---|---|
| `PORT` | `3000` | Port |
| `HOST` | `127.0.0.1` | `0.0.0.0` lets a phone on the same Wi-Fi connect |
| `EXPOSE_DEV_OTP` | `1` (`0` when `NODE_ENV=production`) | Puts the OTP in the log and in `dev_code` |

Health check: `curl http://127.0.0.1:3000/health`

## 2. Android app

Requires Android Studio (or JDK 17+ with the Android SDK, platform 36) and an emulator or device on API 26+.

```powershell
cd android
.\gradlew.bat installDebug                                        # emulator: backend at http://10.0.2.2:3000
.\gradlew.bat installDebug -PapiBaseUrl=http://192.168.1.20:3000  # physical phone: your laptop's LAN IP
```

For a physical phone, start the backend with `HOST=0.0.0.0`. Cleartext HTTP is allowed because this is a dev build.

**Release APK:** `adb install -r Pulse-0.1.0-release.apk` (start the backend first; the APK defaults to `http://10.0.2.2:3000`). To build your own, run `.\gradlew.bat assembleRelease`. Signing reads `pulseReleaseStoreFile`, `pulseReleaseStorePassword`, `pulseReleaseKeyAlias` and `pulseReleaseKeyPassword` from your Gradle user properties, so no secrets are in the repo. Without them the build is unsigned.

**Screens:** Login, Home (balance, top-up, listeners) and In call (live timer, server balance, End call, summary).

**Feedback:** each successful or failed POST, PUT or PATCH shows a toast with the server's message. GET errors show a banner. Heartbeats never toast. The header button "API log · N" lists requests with method, path, status and timing; response bodies are never shown.

**Code layout:** `domain/` (models, `PulseRepository`), `data/PulseRepositoryImpl.kt` (all HTTP and parsing), `presentation/PulseViewModel.kt` (state and actions), `ui/` (Compose screens and widgets), `PulseApplication.kt` (creates the repository).

## 3. Test accounts and top-up

| Who | Phone | Starting balance |
|---|---|---|
| Caller (seeded) | `+910000000001` | ₹0 |
| Listener | id `asha` ("Asha") | n/a |

Any other valid E.164 number is created on first login with ₹0.

**OTP:** there is no SMS. The code is printed in the backend log (`[mock-sms] OTP for ...`) and returned as `dev_code`. The app shows it on the login screen with a **Use it** button. Codes last 5 minutes, are single-use, and lock after 5 wrong attempts.

**Top-up in the app:** on Home, enter an amount under **Add money** and tap **Top up**. Amounts are whole rupees from 1 to 10,000.

**Top-up from PowerShell:**

```powershell
$b = "http://127.0.0.1:3000"
$o = Invoke-RestMethod -Method Post -Uri "$b/auth/otp/request" -ContentType application/json -Body '{"phone":"+910000000001"}'
$v = Invoke-RestMethod -Method Post -Uri "$b/auth/otp/verify" -ContentType application/json -Body (@{ phone = "+910000000001"; code = $o.dev_code } | ConvertTo-Json)
Invoke-RestMethod -Method Post -Uri "$b/wallet/topups" -ContentType application/json -Headers @{ Authorization = "Bearer $($v.token)" } -Body '{"amount":5}'
```

Data is in memory; restarting the backend resets balances and sessions.

## 4. API

JSON bodies. Authenticated routes take `Authorization: Bearer <token>`. Errors look like `{ "error": { "code", "message" } }`.

| Method | Path | Auth | Body | Response |
|---|---|---|---|---|
| POST | `/auth/otp/request` | no | `{ phone }` | `{ expires_in_seconds, dev_code? }` |
| POST | `/auth/otp/verify` | no | `{ phone, code }` | `{ token, user: { id, phone, balance } }` |
| GET | `/wallet` | yes | | `{ balance, currency }` |
| POST | `/wallet/topups` | yes | `{ amount }` | `{ balance, credited, currency }` |
| GET | `/listeners` | yes | | `{ listeners: [{ id, name }] }` *(extra)* |
| POST | `/calls` | yes | `{ listener_id }` | call; `201` new, `200` if one is already active |
| GET | `/calls/:id` | yes | | call *(extra)* |
| POST | `/calls/:id/heartbeat` | yes | | call; send about every 15 s |
| POST | `/calls/:id/end` | yes | | call; idempotent |

A call object has `id`, `status` (`active` or `ended`), `listener`, `started_at`, `ended_at`, `end_reason`, `elapsed_seconds`, `billed_minutes`, `charged_total`, `balance` and `rate_per_minute`. `end_reason` is `user_ended`, `balance_exhausted` or `disconnected`. Every value is computed on the server.

Error codes: `invalid_phone`, `otp_not_requested`, `otp_expired`, `invalid_code`, `invalid_code_format`, `too_many_attempts`, `unauthorized` (401), `invalid_amount`, `listener_not_found`, `insufficient_balance` (402), `call_not_found` (404, also used for another user's call), `not_found`, `method_not_allowed`.

## 5. Billing rules

- **Rate:** ₹1 per started minute. The first minute is debited on connect, so `POST /calls` needs at least ₹1, otherwise it returns `402 insufficient_balance`. I chose this over holding ₹1.
- **Minute *n*** is paid at `(n-1) × 60 s`. A 61-second call bills ₹2. Two heartbeats in the same minute bill once.
- **At zero:** when the next minute can't be paid, the call ends at the end of the last paid minute (`balance_exhausted`). A ₹5 wallet gets exactly 5 minutes.
- **Silent for 45 s:** the sweeper (every 5 s) ends the call as `disconnected`, billed up to the last heartbeat.
- **Hang-up** bills up to the hang-up time (`user_ended`). A double tap on Call returns the active call, so there is one charge.

## 6. Demo video

[App Working Functionality.mp4](App%20Working%20Functionality.mp4) follows this script:

1. Log in as `+910000000001`: tap **Use it**, then **Verify and continue**.
2. Top up `5`. Balance shows ₹5.
3. Tap **Call** on Asha. The timer ticks and the balance comes from the server.
4. Tap **End call**, then **Done**.
5. Auto-end: log in as `+919999999999`, top up `1`, call Asha. The balance is ₹0 once minute 1 is paid, and the call ends about 60 s later with "the wallet ran out".

## 7. Known limits

- In-memory state only. A restart resets everything, and sessions never expire while the process runs.
- No refresh tokens. No per-phone OTP rate limit; the 5-attempt lockout is the only brute-force protection.
- Cleartext HTTP, dev only. One seeded listener, with no search or pagination.
- The app shows the last server reply. It refreshes only on its own requests.
