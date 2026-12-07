package com.pulse.app.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.pulse.app.PulseApplication
import com.pulse.app.domain.Call
import com.pulse.app.domain.Listener
import com.pulse.app.domain.PulseError
import com.pulse.app.domain.PulseRepository
import com.pulse.app.domain.RequestLogEntry
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private const val SEED_CALLER_PHONE = "+910000000001"
private const val HEARTBEAT_MS = 15_000L
private const val MAX_TOP_UP = 10_000
private const val GENERIC_FAILURE = "Something went wrong. Please try again."

enum class Screen { Login, Home, InCall }

data class ToastMessage(val text: String, val ok: Boolean, val id: Long = System.nanoTime())

data class PulseUiState(
    val screen: Screen = Screen.Login,
    val phone: String = SEED_CALLER_PHONE,
    val code: String = "",
    val codeSent: Boolean = false,
    val devCodeHint: String? = null,
    val balance: Int? = null,
    val topUpAmount: String = "5",
    val listeners: List<Listener> = emptyList(),
    val call: Call? = null,
    val callElapsedSeconds: Long = 0,
    val reconnecting: Boolean = false,
    val busy: Boolean = false,
    val error: String? = null,
    val toast: ToastMessage? = null,
    val log: List<RequestLogEntry> = emptyList(),
    val showLog: Boolean = false,
)

private fun nowMs(): Long = System.nanoTime() / 1_000_000

class PulseViewModel(private val repository: PulseRepository) : ViewModel() {
    private val _state = MutableStateFlow(PulseUiState())
    val state: StateFlow<PulseUiState> = _state.asStateFlow()

    private var liveJob: Job? = null
    private var startJob: Job? = null
    private var elapsedAnchorMs = 0L

    init {
        viewModelScope.launch {
            repository.requestLog.collect { entries ->
                _state.update { it.copy(log = entries) }
            }
        }
    }

    fun onPhoneChange(value: String) {
        _state.update { it.copy(phone = value.filter { c -> c.isDigit() || c == '+' }) }
    }

    fun onCodeChange(value: String) {
        _state.update { it.copy(code = value.filter(Char::isDigit).take(6)) }
    }

    fun onTopUpAmountChange(value: String) {
        _state.update { it.copy(topUpAmount = value.filter(Char::isDigit).take(5)) }
    }

    fun dismissError() {
        _state.update { it.copy(error = null) }
    }

    fun dismissToast(id: Long) {
        _state.update { if (it.toast?.id == id) it.copy(toast = null) else it }
    }

    fun setLogVisible(visible: Boolean) {
        _state.update { it.copy(showLog = visible) }
    }

    fun requestCode() {
        launchRequest(mutation = true) {
            val phone = _state.value.phone
            val devCode = repository.requestCode(phone)
            showToast("Code sent to $phone. Enter it below.", ok = true)
            _state.update { it.copy(codeSent = true, devCodeHint = devCode, code = "") }
        }
    }

    fun verifyCode() {
        launchRequest(mutation = true) {
            val account = repository.verifyCode(_state.value.phone, _state.value.code)
            showToast("Signed in as ${account.phone}.", ok = true)
            _state.update {
                it.copy(
                    screen = Screen.Home,
                    balance = account.balance,
                    code = "",
                    devCodeHint = null,
                    codeSent = false,
                )
            }
            loadHome()
        }
    }

    fun refreshHome() {
        launchRequest(mutation = false) {
            loadHome()
        }
    }

    fun topUp() {
        val amount = _state.value.topUpAmount.toIntOrNull()
        if (amount == null || amount !in 1..MAX_TOP_UP) {
            _state.update { it.copy(error = "Top-up must be a whole number from 1 to $MAX_TOP_UP.") }
            return
        }
        launchRequest(mutation = true) {
            val balance = repository.topUp(amount)
            showToast("Added ₹$amount. Balance is ₹$balance.", ok = true)
            _state.update { it.copy(balance = balance) }
        }
    }

    fun startCall(listener: Listener) {
        if (startJob?.isActive == true) return
        if (_state.value.call != null) return
        startJob = launchRequest(mutation = true) {
            val call = repository.startCall(listener.id)
            showToast("Call started with ${listener.name}. The first minute is charged now.", ok = true)
            beginLiveCall(call)
        }
    }

    fun endCall() {
        val call = _state.value.call ?: return
        if (call.ended) return
        launchRequest(mutation = true) {
            val ended = repository.endCall(call.id)
            showToast("Call ended. ${ended.billedMinutes} minute(s) billed, ₹${ended.chargedTotal} charged.", ok = true)
            applyCall(ended)
        }
    }

    fun dismissCall() {
        val call = _state.value.call ?: return
        if (!call.ended) return
        liveJob?.cancel()
        _state.update { it.copy(screen = Screen.Home, call = null, callElapsedSeconds = 0, reconnecting = false) }
        refreshHome()
    }

    fun signOut() {
        logout(message = null)
    }

    private suspend fun loadHome() {
        val balance = repository.balance()
        _state.update { it.copy(balance = balance) }
        val listeners = repository.listeners()
        _state.update { it.copy(listeners = listeners) }
    }

    private fun beginLiveCall(call: Call) {
        applyCall(call)
        liveJob?.cancel()
        liveJob = viewModelScope.launch { runLiveLoops(call.id) }
    }

    private suspend fun runLiveLoops(callId: String) = coroutineScope {
        val ticker = launch {
            while (true) {
                delay(1_000)
                val current = _state.value.call ?: break
                if (current.ended) break
                _state.update {
                    it.copy(callElapsedSeconds = current.elapsedSeconds + (nowMs() - elapsedAnchorMs) / 1_000)
                }
            }
        }

        while (true) {
            delay(HEARTBEAT_MS)
            val current = _state.value.call ?: break
            if (current.ended) break
            try {
                applyCall(repository.heartbeat(callId))
            } catch (e: CancellationException) {
                throw e
            } catch (e: PulseError.SessionExpired) {
                logout(message = e.message)
                break
            } catch (e: Exception) {
                _state.update { it.copy(reconnecting = true) }
            }
        }
        ticker.cancel()
    }

    private fun applyCall(call: Call) {
        if (_state.value.call?.ended == true && !call.ended) return
        elapsedAnchorMs = nowMs()
        _state.update {
            it.copy(
                screen = Screen.InCall,
                call = call,
                balance = call.balance,
                callElapsedSeconds = call.elapsedSeconds,
                reconnecting = false,
            )
        }
    }

    private fun showToast(text: String, ok: Boolean) {
        _state.update { it.copy(toast = ToastMessage(text, ok)) }
    }

    private fun launchRequest(mutation: Boolean, block: suspend () -> Unit): Job = viewModelScope.launch {
        _state.update { it.copy(busy = true, error = null) }
        try {
            block()
        } catch (e: CancellationException) {
            throw e
        } catch (e: PulseError.SessionExpired) {
            logout(message = e.message)
        } catch (e: PulseError.Failed) {
            val text = e.message ?: GENERIC_FAILURE
            if (mutation) showToast(text, ok = false) else _state.update { it.copy(error = text) }
        } catch (e: Exception) {
            _state.update { it.copy(error = GENERIC_FAILURE) }
        } finally {
            _state.update { it.copy(busy = false) }
        }
    }

    private fun logout(message: String?) {
        liveJob?.cancel()
        repository.signOut()
        _state.update { PulseUiState(error = message, log = it.log) }
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val application = this[APPLICATION_KEY] as PulseApplication
                PulseViewModel(application.repository)
            }
        }
    }
}
