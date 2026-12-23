package com.kankystb

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.kankystb.data.InMemoryChannelRepository
import com.kankystb.model.Channel
import com.kankystb.model.ChannelKey
import com.kankystb.tuner.MockZenviewAdapter
import com.kankystb.tuner.ZenviewBridge
import com.kankystb.ui.KankyTvApp
import com.kankystb.ui.KankyViewModel

class MainActivity : ComponentActivity() {
    private val viewModel: KankyViewModel by viewModels {
        object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                val repository = InMemoryChannelRepository(
                    listOf(
                        Channel(ChannelKey(1, 1, 1), 1, "TRT 1 HD"),
                        Channel(ChannelKey(2, 1, 1), 2, "Kanal D HD"),
                        Channel(ChannelKey(3, 1, 1), 3, "ATV"),
                        Channel(ChannelKey(4, 1, 1), 4, "Show TV"),
                    ),
                )
                val playbackPreferences = this@MainActivity.getSharedPreferences("playback", MODE_PRIVATE)
                return KankyViewModel(repository, MockZenviewAdapter(), playbackPreferences) as T
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.decorView.keepScreenOn = true
        setContent { KankyTvApp(viewModel) }
    }
}
