package com.kankystb.data

import com.kankystb.model.Channel
import com.kankystb.model.ChannelKey
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

interface ChannelRepository {
    val channels: StateFlow<List<Channel>>
    suspend fun applyTkgsUpdate(incoming: List<Channel>)
    suspend fun rename(key: ChannelKey, name: String)
    suspend fun move(key: ChannelKey, newNumber: Int)
    suspend fun delete(key: ChannelKey)
    suspend fun replaceAll(channels: List<Channel>)
}

class InMemoryChannelRepository(initialChannels: List<Channel>) : ChannelRepository {
    private val mutableChannels = MutableStateFlow(initialChannels.sortedBy(Channel::number))
    override val channels: StateFlow<List<Channel>> = mutableChannels.asStateFlow()

    override suspend fun applyTkgsUpdate(incoming: List<Channel>) {
        val oldByKey = mutableChannels.value.associateBy(Channel::key)
        val merged = incoming.map { fresh ->
            oldByKey[fresh.key]
                ?.takeIf(Channel::userLocked)
                ?.let { locked -> locked.copy(userLocked = true) }
                ?: fresh
        }
        val incomingKeys = incoming.mapTo(mutableSetOf(), Channel::key)
        val retainedLocked = mutableChannels.value.filter {
            it.userLocked && it.key !in incomingKeys
        }
        mutableChannels.value = (merged + retainedLocked).distinctBy(Channel::key).sortedBy(Channel::number)
    }

    override suspend fun rename(key: ChannelKey, name: String) {
        require(name.isNotBlank()) { "Kanal adı boş olamaz." }
        update(key) { it.copy(name = name, userLocked = true) }
    }

    override suspend fun move(key: ChannelKey, newNumber: Int) {
        require(newNumber > 0) { "Kanal numarası pozitif olmalıdır." }
        val current = mutableChannels.value
        val moving = current.firstOrNull { it.key == key }
            ?: error("Kanal bulunamadı: $key")
        require(!moving.userDeleted) { "Silinmiş kanal düzenlenemez." }
        val occupant = current.firstOrNull { it.number == newNumber && !it.userDeleted && it.key != key }
        mutableChannels.value = current.map { channel ->
            when (channel.key) {
                key -> channel.copy(number = newNumber, userLocked = true)
                occupant?.key -> channel.copy(number = moving.number, userLocked = true)
                else -> channel
            }
        }.sortedBy(Channel::number)
    }

    override suspend fun delete(key: ChannelKey) {
        update(key) { it.copy(userLocked = true, userDeleted = true) }
    }

    override suspend fun replaceAll(channels: List<Channel>) {
        require(channels.map(Channel::key).distinct().size == channels.size) {
            "Yedek dosyasında yinelenen (sid, tsid, onid) anahtarı var."
        }
        mutableChannels.value = channels.sortedBy(Channel::number)
    }

    private fun update(key: ChannelKey, transform: (Channel) -> Channel) {
        val current = mutableChannels.value
        require(current.any { it.key == key }) { "Kanal bulunamadı: $key" }
        require(current.none { it.key == key && it.userDeleted }) { "Silinmiş kanal düzenlenemez." }
        mutableChannels.value = current.map { if (it.key == key) transform(it) else it }
            .sortedBy(Channel::number)
    }
}
