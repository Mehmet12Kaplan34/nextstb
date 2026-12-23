package com.kankystb.data

import com.kankystb.model.Channel
import com.kankystb.model.ChannelKey
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test

class ChannelRepositoryTest {
    @Test
    fun tkgsUpdatePreservesUserEditsAndLockedDeletedChannels() = runBlocking {
        val changed = Channel(ChannelKey(1, 2, 3), 4, "Kullanıcı adı", userLocked = true)
        val deletedByUser = Channel(ChannelKey(5, 2, 3), 5, "Silinecek")
        val repository = InMemoryChannelRepository(listOf(changed, deletedByUser))
        repository.delete(deletedByUser.key)

        repository.applyTkgsUpdate(
            listOf(
                Channel(changed.key, 1, "TKGS adı"),
                Channel(ChannelKey(9, 2, 3), 2, "Yeni kanal"),
            ),
        )

        assertEquals(
            listOf(Channel(ChannelKey(9, 2, 3), 2, "Yeni kanal"), changed, deletedByUser.copy(userLocked = true, userDeleted = true)),
            repository.channels.value,
        )
    }

    @Test
    fun movingChannelSwapsNumbersAndLocksBothRecords() = runBlocking {
        val first = Channel(ChannelKey(1, 1, 1), 1, "Bir")
        val second = Channel(ChannelKey(2, 1, 1), 2, "İki")
        val repository = InMemoryChannelRepository(listOf(first, second))

        repository.rename(first.key, "Kullanıcı adı")
        repository.move(first.key, 2)

        assertEquals(
            listOf(second.copy(number = 1, userLocked = true), first.copy(number = 2, name = "Kullanıcı adı", userLocked = true)),
            repository.channels.value,
        )
    }
}
