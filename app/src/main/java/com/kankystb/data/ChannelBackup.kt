package com.kankystb.data

import com.kankystb.model.Channel
import com.kankystb.model.ChannelKey
import org.json.JSONArray
import org.json.JSONObject

object ChannelBackup {
    fun export(channels: List<Channel>): String = JSONObject()
        .put("formatVersion", 1)
        .put("channels", JSONArray().apply {
            channels.forEach { channel ->
                put(JSONObject()
                    .put("sid", channel.key.sid)
                    .put("tsid", channel.key.tsid)
                    .put("onid", channel.key.onid)
                    .put("number", channel.number)
                    .put("name", channel.name)
                    .put("frequencyKHz", channel.frequencyKHz ?: JSONObject.NULL)
                    .put("userLocked", channel.userLocked)
                    .put("userDeleted", channel.userDeleted))
            }
        })
        .toString(2)

    fun import(json: String): List<Channel> {
        val root = JSONObject(json)
        require(root.getInt("formatVersion") == 1) { "Desteklenmeyen yedek biçimi." }
        val entries = root.getJSONArray("channels")
        return List(entries.length()) { index ->
            val item = entries.getJSONObject(index)
            val frequency = item.opt("frequencyKHz")
            Channel(
                key = ChannelKey(item.getInt("sid"), item.getInt("tsid"), item.getInt("onid")),
                number = item.getInt("number"),
                name = item.getString("name"),
                frequencyKHz = if (frequency == null || frequency == JSONObject.NULL) null else item.getLong("frequencyKHz"),
                userLocked = item.optBoolean("userLocked", false),
                userDeleted = item.optBoolean("userDeleted", false),
            ).also { require(it.number > 0 && it.name.isNotBlank()) { "Geçersiz kanal kaydı." } }
        }.also { channels ->
            require(channels.map(Channel::key).distinct().size == channels.size) {
                "Yedek dosyasında yinelenen kanal anahtarı var."
            }
        }
    }
}
