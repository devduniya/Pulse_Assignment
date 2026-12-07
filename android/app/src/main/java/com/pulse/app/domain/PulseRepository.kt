package com.pulse.app.domain

import kotlinx.coroutines.flow.Flow

interface PulseRepository {
    val requestLog: Flow<List<RequestLogEntry>>

    suspend fun requestCode(phone: String): String?
    suspend fun verifyCode(phone: String, code: String): Account
    suspend fun balance(): Int
    suspend fun topUp(amount: Int): Int
    suspend fun listeners(): List<Listener>
    suspend fun startCall(listenerId: String): Call
    suspend fun heartbeat(callId: String): Call
    suspend fun endCall(callId: String): Call
    fun signOut()
}
