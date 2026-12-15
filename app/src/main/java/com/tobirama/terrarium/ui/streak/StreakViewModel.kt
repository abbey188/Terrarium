package com.tobirama.terrarium.ui.streak

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.tobirama.terrarium.data.StreakRecord
import com.tobirama.terrarium.data.StreakStore
import com.tobirama.terrarium.domain.StreakRules
import com.tobirama.terrarium.domain.StreakSummary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate

data class StreakState(
    val wallet: String? = null,
    val record: StreakRecord = StreakRecord(),
    val today: LocalDate = LocalDate.now(),
    val summary: StreakSummary = StreakRules.summarize(emptySet(), LocalDate.now()),
    val signing: Boolean = false,
    /** Signature from a check-in made in this session (shows the stamp). */
    val justSigned: String? = null,
    val error: String? = null,
    /** True once [record] was read from the device for [wallet]. */
    val loaded: Boolean = false,
) {
    val sample: Boolean get() = wallet == null
}

/** Streak per wallet: loads the device record, records a check-in after the wallet signs. */
class StreakViewModel(application: Application) : AndroidViewModel(application) {
    private val _state = MutableStateFlow(StreakState())
    val state: StateFlow<StreakState> = _state.asStateFlow()

    fun bind(wallet: String?) {
        if (wallet == _state.value.wallet && _state.value.loaded) return
        // Not loaded for this wallet yet: nothing shows a number until the record is read.
        _state.value = StreakState(wallet = wallet, loaded = false)
        viewModelScope.launch {
            val today = LocalDate.now()
            val rec = withContext(Dispatchers.IO) { StreakStore.load(getApplication(), wallet ?: StreakStore.SAMPLE_KEY, today) }
            if (_state.value.wallet == wallet) _state.value = StreakState(wallet, rec, today, StreakRules.summarize(rec.dates, today), loaded = true)
        }
    }

    /** Message for today's check-in (the streak it will make). */
    fun message(): String? {
        val s = _state.value
        val w = s.wallet ?: return null
        val after = StreakRules.summarize(s.record.dates + s.today, s.today).current
        return StreakRules.message(w, s.today, after)
    }

    fun signing(on: Boolean) = _state.update { it.copy(signing = on, error = null) }

    /** The wallet returned: record today with its signature, or show a quiet error. */
    fun signed(signature: String?) {
        val s = _state.value
        if (signature == null) {
            _state.update { it.copy(signing = false, error = "Not signed. You can try again any time today.") }
            return
        }
        val rec = s.record.copy(checkIns = (s.record.dates + s.today).sorted().map { it.toString() }, lastSignature = signature)
        _state.update { it.copy(record = rec, summary = StreakRules.summarize(rec.dates, s.today), signing = false, justSigned = signature) }
        val key = s.wallet ?: StreakStore.SAMPLE_KEY
        viewModelScope.launch(Dispatchers.IO) { runCatching { StreakStore.save(getApplication(), key, rec) } }
    }
}
