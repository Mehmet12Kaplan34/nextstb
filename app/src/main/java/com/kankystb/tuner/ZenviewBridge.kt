package com.kankystb.tuner

import com.kankystb.model.ChannelKey
import com.kankystb.model.EpgProgram
import kotlinx.coroutines.flow.StateFlow

enum class ModuleStatus { DISCONNECTED, CONNECTING, CONNECTED, ERROR }

data class SignalMetrics(val strengthPercent: Int = 0, val qualityPercent: Int = 0)

interface ZenviewBridge {
    val status: StateFlow<ModuleStatus>
    val signal: StateFlow<SignalMetrics>
    val nowNext: StateFlow<List<EpgProgram>>

    suspend fun connect()
    suspend fun disconnect()
    suspend fun tune(channel: ChannelKey)
}
