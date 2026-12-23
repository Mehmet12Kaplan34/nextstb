package com.kankystb.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import android.content.SharedPreferences
import com.kankystb.data.ChannelBackup
import com.kankystb.data.ChannelRepository
import com.kankystb.model.Channel
import com.kankystb.model.ChannelKey
import com.kankystb.tuner.ModuleStatus
import com.kankystb.tuner.SignalMetrics
import com.kankystb.tuner.ZenviewBridge
import com.kankystb.voice.ChannelVoiceSearch
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.combine

class KankyViewModel(
    private val repository: ChannelRepository,
    private val tuner: ZenviewBridge,
    private val playbackPreferences: SharedPreferences,
) : ViewModel() {
    val channels: StateFlow<List<Channel>> = repository.channels
        .map { list -> list.filterNot(Channel::userDeleted) }
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5_000),
            repository.channels.value.filterNot(Channel::userDeleted),
        )
    val tunerStatus = tuner.status
    val signal: StateFlow<SignalMetrics> = tuner.signal
    val nowNext = tuner.nowNext
    private val selectedKey = MutableStateFlow<ChannelKey?>(null)
    val currentChannel: StateFlow<Channel?> = combine(channels, selectedKey) { list, key ->
        list.firstOrNull { it.key == key } ?: list.firstOrNull()
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    private val mutableMessage = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = mutableMessage.asStateFlow()
    private val voiceSearch = ChannelVoiceSearch()

    init {
        viewModelScope.launch {
            reconnectUntilConnected()
        }
        viewModelScope.launch {
            channels.collect { list ->
                if (list.none { it.key == selectedKey.value }) {
                    val lastKey = playbackPreferences.takeIf {
                        it.contains("last_sid") && it.contains("last_tsid") && it.contains("last_onid")
                    }?.let {
                        ChannelKey(it.getInt("last_sid", -1), it.getInt("last_tsid", -1), it.getInt("last_onid", -1))
                    }
                    list.firstOrNull { it.key == lastKey }?.let(::select)
                        ?: list.firstOrNull()?.let(::select)
                }
            }
        }
    }

    fun select(channel: Channel) {
        selectedKey.value = channel.key
        playbackPreferences.edit()
            .putInt("last_sid", channel.key.sid)
            .putInt("last_tsid", channel.key.tsid)
            .putInt("last_onid", channel.key.onid)
            .apply()
        if (tuner.status.value == ModuleStatus.CONNECTED) {
            viewModelScope.launch { tune(channel.key) }
        }
    }

    fun zap(delta: Int) {
        val list = channels.value
        if (list.isEmpty()) return
        val currentIndex = list.indexOfFirst { it.key == currentChannel.value?.key }.coerceAtLeast(0)
        select(list[(currentIndex + delta).mod(list.size)])
    }

    fun selectNumber(number: Int) {
        channels.value.firstOrNull { it.number == number }?.let(::select)
    }

    fun search(query: String): List<Channel> = voiceSearch.find(query, channels.value)

    fun exportBackup(): String = ChannelBackup.export(repository.channels.value)

    suspend fun restoreBackup(json: String) {
        repository.replaceAll(ChannelBackup.import(json))
    }

    fun reportError(message: String) {
        mutableMessage.value = message
    }

    fun dismissMessage() {
        mutableMessage.value = null
    }

    suspend fun rename(channel: Channel, name: String) = repository.rename(channel.key, name)
    suspend fun move(channel: Channel, number: Int) = repository.move(channel.key, number)
    suspend fun delete(channel: Channel) {
        repository.delete(channel.key)
        if (selectedKey.value == channel.key) {
            repository.channels.value.firstOrNull { !it.userDeleted }?.let(::select)
        }
    }

    private suspend fun reconnectUntilConnected() {
        var retryDelay = 1_000L
        while (true) {
            try {
                if (tuner.status.value != ModuleStatus.CONNECTED) tuner.connect()
                if (tuner.status.value == ModuleStatus.CONNECTED) {
                    retryDelay = 1_000L
                    selectedKey.value?.let { tune(it) }
                    tuner.status.first { it != ModuleStatus.CONNECTED }
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                mutableMessage.value = failure.message ?: "Tuner modülüne bağlanılamadı."
            }
            delay(retryDelay)
            retryDelay = (retryDelay * 2).coerceAtMost(30_000L)
        }
    }

    private suspend fun tune(key: ChannelKey) {
        try {
            tuner.tune(key)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (failure: Exception) {
            mutableMessage.value = failure.message ?: "Kanal ayarlanamadı."
        }
    }
}
