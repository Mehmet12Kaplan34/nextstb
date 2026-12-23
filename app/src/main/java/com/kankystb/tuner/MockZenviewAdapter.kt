package com.kankystb.tuner

import com.kankystb.model.ChannelKey
import com.kankystb.model.EpgProgram
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

class MockZenviewAdapter : ZenviewBridge {
    private val mutableStatus = MutableStateFlow(ModuleStatus.DISCONNECTED)
    private val mutableSignal = MutableStateFlow(SignalMetrics(78, 91))
    private val mutableEpg = MutableStateFlow(
        listOf(
            EpgProgram("Günün Haberleri", "20:00", "20:45"),
            EpgProgram("Akşam Bülteni", "20:45", "21:30"),
        ),
    )

    override val status: StateFlow<ModuleStatus> = mutableStatus
    override val signal: StateFlow<SignalMetrics> = mutableSignal
    override val nowNext: StateFlow<List<EpgProgram>> = mutableEpg

    override suspend fun connect() {
        mutableStatus.value = ModuleStatus.CONNECTING
        delay(300)
        mutableStatus.value = ModuleStatus.CONNECTED
    }

    override suspend fun disconnect() {
        mutableStatus.value = ModuleStatus.DISCONNECTED
        mutableSignal.value = SignalMetrics()
    }

    override suspend fun tune(channel: ChannelKey) {
        check(status.value == ModuleStatus.CONNECTED) { "Mock tuner bağlı değil." }
        delay(100)
    }
}
