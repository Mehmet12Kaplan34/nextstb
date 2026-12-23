package com.kankystb.voice

import com.kankystb.model.Channel
import com.kankystb.model.ChannelKey
import org.junit.Assert.assertEquals
import org.junit.Test

class ChannelVoiceSearchTest {
    @Test
    fun normalizesTurkishNamesAndMatchesNumbers() {
        val channels = listOf(Channel(ChannelKey(1, 1, 1), 12, "İstanbul TV"))
        val search = ChannelVoiceSearch()

        assertEquals(channels, search.find("istanbul", channels))
        assertEquals(channels, search.find("12", channels))
    }
}
