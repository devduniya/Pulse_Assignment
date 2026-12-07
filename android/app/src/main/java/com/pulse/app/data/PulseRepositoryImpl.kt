package com.pulse.app.data

import com.pulse.app.domain.Account
import com.pulse.app.domain.Call
import com.pulse.app.domain.Listener
import com.pulse.app.domain.PulseError
import com.pulse.app.domain.PulseRepository
import com.pulse.app.domain.RequestLogEntry
import java.io.IOException
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicLong
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONException
import org.json.JSONObject

class PulseRepositoryImpl(private val baseUrl: String) : PulseRepository {
    private val http = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()

    private val sequence = AtomicLong()
    private val logEntries = MutableStateFlow<List<RequestLogEntry>>(emptyList())
    override val requestLog: StateFlow<List<RequestLogEntry>> = logEntries.asStateFlow()

    @Volatile
    private var token: String? = null

    override suspend fun requestCode(phone: String): String? {
        val json = send("POST", "/auth/otp/request", JSONObject().put("phone", phone))
        return json.optString("dev_code").ifEmpty { null }
    }

    override suspend fun verifyCode(phone: String, code: String): Account {
        val json = send("POST", "/auth/otp/verify", JSONObject().put("phone", phone).put("code", code))
        token = json.getString("token")
        val user = json.getJSONObject("user")
        return Account(user.getString("phone"), user.getInt("balance"))
    }

    override suspend fun balance(): Int = send("GET", "/wallet").getInt("balance")

    override suspend fun topUp(amount: Int): Int =
        send("POST", "/wallet/topups", JSONObject().put("amount", amount)).getInt("balance")

    override suspend fun listeners(): List<Listener> {
        val array = send("GET", "/listeners").getJSONArray("listeners")
        return List(array.length()) { index ->
            val item = array.getJSONObject(index)
            Listener(item.getString("id"), item.getString("name"))
        }
    }

    override suspend fun startCall(listenerId: String): Call =
        parseCall(send("POST", "/calls", JSONObject().put("listener_id", listenerId)))

    override suspend fun heartbeat(callId: String): Call = parseCall(send("POST", "/calls/$callId/heartbeat"))

    override suspend fun endCall(callId: String): Call = parseCall(send("POST", "/calls/$callId/end"))

    override fun signOut() {
        token = null
    }

    private suspend fun send(method: String, path: String, body: JSONObject? = null): JSONObject =
        withContext(Dispatchers.IO) {
            val started = System.nanoTime()
            val payload = if (method == "GET") null else (body ?: JSONObject()).toString()
            val builder = Request.Builder()
                .url(baseUrl + path)
                .method(method, payload?.toRequestBody(JSON_TYPE))
            token?.let { builder.header("Authorization", "Bearer $it") }

            val (status, text) = try {
                http.newCall(builder.build()).execute().use { response ->
                    response.code to response.body?.string().orEmpty()
                }
            } catch (e: IOException) {
                record(method, path, 0, started)
                throw PulseError.Failed("Can't reach the backend at $baseUrl. Is it running?")
            }
            record(method, path, status, started)

            val json = try {
                if (text.isBlank()) JSONObject() else JSONObject(text)
            } catch (e: JSONException) {
                throw PulseError.Failed("Unexpected response from the server.")
            }
            if (status !in 200..299) {
                val error = json.optJSONObject("error")
                if (error?.optString("code") == "unauthorized") throw PulseError.SessionExpired()
                throw PulseError.Failed(error?.optString("message") ?: "Request failed ($status).")
            }
            json
        }

    private fun record(method: String, path: String, status: Int, startedNs: Long) {
        val entry = RequestLogEntry(
            id = sequence.incrementAndGet(),
            method = method,
            path = path,
            status = status,
            durationMs = (System.nanoTime() - startedNs) / 1_000_000,
        )
        logEntries.update { (listOf(entry) + it).take(LOG_LIMIT) }
    }

    private fun parseCall(json: JSONObject): Call = Call(
        id = json.getString("id"),
        ended = json.getString("status") == "ended",
        endReason = if (json.isNull("end_reason")) null else json.getString("end_reason"),
        listenerName = json.getJSONObject("listener").getString("name"),
        elapsedSeconds = json.getLong("elapsed_seconds"),
        billedMinutes = json.getInt("billed_minutes"),
        chargedTotal = json.getInt("charged_total"),
        balance = json.getInt("balance"),
    )

    private companion object {
        const val LOG_LIMIT = 80
        val JSON_TYPE = "application/json; charset=utf-8".toMediaType()
    }
}
