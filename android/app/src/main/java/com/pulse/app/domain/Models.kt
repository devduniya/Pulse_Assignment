package com.pulse.app.domain

data class Listener(val id: String, val name: String)

data class Account(val phone: String, val balance: Int)

data class Call(
    val id: String,
    val ended: Boolean,
    val endReason: String?,
    val listenerName: String,
    val elapsedSeconds: Long,
    val billedMinutes: Int,
    val chargedTotal: Int,
    val balance: Int,
)

data class RequestLogEntry(
    val id: Long,
    val method: String,
    val path: String,
    val status: Int,
    val durationMs: Long,
)

sealed class PulseError(message: String) : Exception(message) {
    class SessionExpired : PulseError("Your session ended. Log in again.")

    class Failed(message: String) : PulseError(message)
}
