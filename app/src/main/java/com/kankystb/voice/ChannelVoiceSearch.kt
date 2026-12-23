package com.kankystb.voice

import com.kankystb.model.Channel
import java.text.Normalizer
import java.util.Locale

class ChannelVoiceSearch {
    fun find(query: String, channels: List<Channel>): List<Channel> {
        val normalized = normalize(query)
        if (normalized.isBlank()) return emptyList()
        val number = normalized.toIntOrNull()
        return channels.filter { channel ->
            if (number != null) channel.number == number
            else normalize(channel.name).contains(normalized)
        }.sortedBy(Channel::number)
    }

    private fun normalize(value: String): String = Normalizer
        .normalize(value.lowercase(Locale("tr", "TR")).replace('ı', 'i'), Normalizer.Form.NFD)
        .replace(Regex("\\p{Mn}+"), "")
        .replace(Regex("[^a-z0-9 ]"), " ")
        .trim()
        .replace(Regex("\\s+"), " ")
}
