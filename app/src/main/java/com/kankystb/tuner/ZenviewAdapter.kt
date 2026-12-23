package com.kankystb.tuner

import com.kankystb.model.ChannelKey
import com.kankystb.model.EpgProgram
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/**
 * Integration boundary only. Implement after obtaining the vendor's supported SDK/protocol.
 * No USB commands, framing, or Zenview behavior are assumed here.
 */
class ZenviewAdapter : ZenviewBridge {
    private val mutableStatus = MutableStateFlow(ModuleStatus.DISCONNECTED)
    private val mutableSignal = MutableStateFlow(SignalMetrics())
    private val mutableEpg = MutableStateFlow(emptyList<EpgProgram>())

    override val status: StateFlow<ModuleStatus> = mutableStatus
    override val signal: StateFlow<SignalMetrics> = mutableSignal
    override val nowNext: StateFlow<List<EpgProgram>> = mutableEpg

    override suspend fun connect() {
        mutableStatus.value = ModuleStatus.ERROR
        throw UnsupportedOperationException(
            "Zenview SDK/protokolü sağlanmadan donanım bağlantısı uygulanamaz.",
        )
    }

    override suspend fun disconnect() {
        mutableStatus.value = ModuleStatus.DISCONNECTED
    }

    override suspend fun tune(channel: ChannelKey) {
        check(mutableStatus.value == ModuleStatus.CONNECTED) { "Zenview modülü bağlı değil." }
        throw UnsupportedOperationException("Zenview kanal ayarı henüz uygulanmadı.")
    }
}
