package com.kankystb.model

data class ChannelKey(
    val sid: Int,
    val tsid: Int,
    val onid: Int,
)

data class Channel(
    val key: ChannelKey,
    val number: Int,
    val name: String,
    val frequencyKHz: Long? = null,
    val userLocked: Boolean = false,
    val userDeleted: Boolean = false,
)

data class EpgProgram(
    val title: String,
    val startsAt: String,
    val endsAt: String,
)
