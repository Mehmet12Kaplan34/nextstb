package com.kankystb.ui

import android.content.ActivityNotFoundException
import android.content.Intent
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Button
import androidx.tv.material3.Card
import androidx.tv.material3.Surface
import com.kankystb.model.Channel
import com.kankystb.tuner.ModuleStatus
import kotlinx.coroutines.delay
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private val Screen = Color(0xFF101317)
private val Panel = Color(0xE620252B)
private val Accent = Color(0xFF5DD6A0)
private val Muted = Color(0xFFAFB8C2)

@Composable
fun KankyTvApp(viewModel: KankyViewModel) {
    val channelList by viewModel.channels.collectAsState()
    val channel by viewModel.currentChannel.collectAsState()
    val status by viewModel.tunerStatus.collectAsState()
    val signal by viewModel.signal.collectAsState()
    val epg by viewModel.nowNext.collectAsState()
    val message by viewModel.message.collectAsState()
    var showGuide by remember { mutableStateOf(false) }
    var showEditor by remember { mutableStateOf(false) }
    var search by remember { mutableStateOf("") }
    var digits by remember { mutableStateOf("") }
    val scope = rememberCoroutineScope()
    val focusRequester = remember { FocusRequester() }
    val context = androidx.compose.ui.platform.LocalContext.current
    val backupLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json"),
    ) { uri ->
        if (uri != null) scope.launch(Dispatchers.IO) {
            try {
                context.contentResolver.openOutputStream(uri)?.use { output ->
                    output.write(viewModel.exportBackup().toByteArray(Charsets.UTF_8))
                } ?: error("Yedek dosyası oluşturulamadı.")
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                viewModel.reportError(failure.message ?: "Yedek alınamadı.")
            }
        }
    }
    val restoreLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) scope.launch {
            try {
                val json = withContext(Dispatchers.IO) {
                    context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
                        ?: error("Yedek dosyası okunamadı.")
                }
                viewModel.restoreBackup(json)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                viewModel.reportError(failure.message ?: "Yedek geri yüklenemedi.")
            }
        }
    }
    val voiceSearchLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        if (result.resultCode == android.app.Activity.RESULT_OK) {
            search = result.data
                ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                ?.firstOrNull()
                .orEmpty()
        }
    }

    BackHandler(showEditor || showGuide || search.isNotEmpty()) {
        when {
            showEditor -> showEditor = false
            showGuide -> showGuide = false
            else -> search = ""
        }
    }

    LaunchedEffect(digits) {
        if (digits.isNotEmpty()) {
            delay(1_200)
            digits.toIntOrNull()?.let(viewModel::selectNumber)
            digits = ""
        }
    }
    LaunchedEffect(Unit) { focusRequester.requestFocus() }

    Surface(
        modifier = Modifier.fillMaxSize().background(Screen).focusRequester(focusRequester)
            .onPreviewKeyEvent { event ->
                if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                when (event.key) {
                    Key.DirectionUp -> { viewModel.zap(-1); true }
                    Key.DirectionDown -> { viewModel.zap(1); true }
                    Key.Menu -> { showEditor = !showEditor; true }
                    Key.Back -> false
                    else -> {
                        val digit = when (event.key) {
                            Key.Zero -> "0"
                            Key.One -> "1"
                            Key.Two -> "2"
                            Key.Three -> "3"
                            Key.Four -> "4"
                            Key.Five -> "5"
                            Key.Six -> "6"
                            Key.Seven -> "7"
                            Key.Eight -> "8"
                            Key.Nine -> "9"
                            else -> ""
                        }
                        if (digit.isNotEmpty()) {
                            digits = (digits + digit).take(4)
                            true
                        } else false
                    }
                }
            }.focusable(),
        colors = androidx.tv.material3.SurfaceDefaults.colors(containerColor = Screen),
    ) {
        Box(Modifier.fillMaxSize().padding(horizontal = 56.dp, vertical = 42.dp)) {
            Column(Modifier.align(Alignment.TopStart)) {
                Text("KankySTB", color = Accent, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(8.dp))
                Text(
                    if (status == ModuleStatus.CONNECTED) "MODÜL BAĞLI" else "MODÜL: ${status.name}",
                    color = if (status == ModuleStatus.CONNECTED) Accent else Muted,
                    fontSize = 12.sp,
                )
            }

            Column(Modifier.align(Alignment.CenterStart).fillMaxWidth(0.62f)) {
                Text(channel?.name ?: "Kanal bekleniyor", color = Color.White, fontSize = 46.sp, fontWeight = FontWeight.Bold)
                Text(channel?.let { "%03d  •  SID %d / TSID %d / ONID %d".format(it.number, it.key.sid, it.key.tsid, it.key.onid) } ?: "", color = Muted, fontSize = 17.sp)
                Spacer(Modifier.height(28.dp))
                Text("ŞİMDİ / SONRA", color = Accent, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                epg.take(2).forEach { program ->
                    Text("${program.startsAt}  ${program.title}", color = Color.White, fontSize = 19.sp, modifier = Modifier.padding(top = 8.dp))
                }
            }

            Column(Modifier.align(Alignment.BottomStart).fillMaxWidth(0.48f)) {
                SignalBar("SİNYAL", signal.strengthPercent)
                Spacer(Modifier.height(10.dp))
                SignalBar("KALİTE", signal.qualityPercent)
                if (digits.isNotEmpty()) Text("Kanal: $digits", color = Accent, fontSize = 22.sp, modifier = Modifier.padding(top = 12.dp))
            }

            Column(
                Modifier.align(Alignment.CenterEnd).width(300.dp).background(Panel).padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text("KANALLAR  ${channelList.size}", color = Muted, fontSize = 14.sp)
                LazyColumn(Modifier.height(250.dp)) {
                    items(channelList.take(8), key = { it.key }) { item ->
                        Button(onClick = { viewModel.select(item) }, modifier = Modifier.fillMaxWidth()) {
                            Text("${item.number}  ${item.name}")
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = { showGuide = !showGuide }) { Text("Mini EPG") }
                    Button(onClick = { showEditor = !showEditor }) { Text("Düzenle") }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = { backupLauncher.launch("kankystb-kanallar.json") }) { Text("JSON yedek") }
                    Button(onClick = { restoreLauncher.launch(arrayOf("application/json", "text/*")) }) { Text("Geri yükle") }
                }
                Button(onClick = {
                    try {
                        voiceSearchLauncher.launch(
                            Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                                putExtra(RecognizerIntent.EXTRA_LANGUAGE, "tr-TR")
                                putExtra(RecognizerIntent.EXTRA_PROMPT, "Kanal adı veya numarası söyleyin")
                            },
                        )
                    } catch (failure: ActivityNotFoundException) {
                        viewModel.reportError("Bu cihazda Türkçe ses tanıma hizmeti bulunamadı.")
                    }
                }) { Text("Sesli ara") }
                BasicTextField(
                    value = search,
                    onValueChange = { search = it },
                    modifier = Modifier.fillMaxWidth().padding(8.dp),
                    textStyle = androidx.compose.ui.text.TextStyle(color = Color.White, fontSize = 16.sp),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text),
                    decorationBox = { inner ->
                        Box {
                            if (search.isEmpty()) Text("Kanal ara / sesli arama metni", color = Muted)
                            inner()
                        }
                    },
                )
                viewModel.search(search).take(3).forEach { result ->
                    Button(onClick = { viewModel.select(result); search = "" }) {
                        Text("${result.number}  ${result.name}")
                    }
                }
            }

            if (showGuide) {
                OverlayPanel("Mini EPG", epg.map { "${it.startsAt}–${it.endsAt}  ${it.title}" }) {
                    showGuide = false
                }
            }
            if (showEditor) {
                ChannelEditor(channelList, viewModel, onClose = { showEditor = false })
            }
            if (message != null) {
                Text(message.orEmpty(), color = Color.White, modifier = Modifier.align(Alignment.BottomEnd).background(Color(0xFF7B302D)).padding(16.dp))
                LaunchedEffect(message) { delay(4_000); viewModel.dismissMessage() }
            }
        }
    }
}

@Composable
private fun SignalBar(label: String, value: Int) {
    Column {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, color = Muted, fontSize = 12.sp)
            Text("$value%", color = Color.White, fontSize = 12.sp)
        }
        Box(Modifier.fillMaxWidth().height(8.dp).background(Color.DarkGray)) {
            Box(Modifier.fillMaxWidth(value.coerceIn(0, 100) / 100f).height(8.dp).background(Accent))
        }
    }
}

@Composable
private fun OverlayPanel(title: String, lines: List<String>, close: () -> Unit) {
    Column(
        Modifier.fillMaxSize().background(Color(0xCC080A0C)).padding(80.dp),
        verticalArrangement = Arrangement.Center,
    ) {
        Text(title, color = Accent, fontSize = 28.sp, fontWeight = FontWeight.Bold)
        lines.forEach { Text(it, color = Color.White, fontSize = 20.sp, modifier = Modifier.padding(top = 12.dp)) }
        Button(onClick = close, modifier = Modifier.padding(top = 20.dp)) { Text("Kapat  •  Back") }
    }
}

@Composable
private fun ChannelEditor(channels: List<Channel>, viewModel: KankyViewModel, onClose: () -> Unit) {
    var selected by remember { mutableStateOf(channels.firstOrNull()) }
    var newName by remember(selected) { mutableStateOf(selected?.name.orEmpty()) }
    var newNumber by remember(selected) { mutableIntStateOf(selected?.number ?: 1) }
    val scope = rememberCoroutineScope()
    Column(
        Modifier.fillMaxSize().background(Color(0xEE080A0C)).padding(64.dp),
        verticalArrangement = Arrangement.Center,
    ) {
        Text("Kanal düzenleme", color = Accent, fontSize = 28.sp, fontWeight = FontWeight.Bold)
        LazyColumn(Modifier.height(220.dp)) {
            items(channels, key = { it.key }) { channel ->
                Card(onClick = { selected = channel }) {
                    Text("${channel.number}  ${channel.name}${if (channel.userLocked) "  •  Kilitli" else ""}", modifier = Modifier.padding(12.dp), color = Color.White)
                }
            }
        }
        selected?.let { channel ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                BasicTextField(newName, { newName = it }, textStyle = androidx.compose.ui.text.TextStyle(color = Color.White, fontSize = 18.sp))
                Spacer(Modifier.width(24.dp))
                BasicTextField(
                    value = newNumber.toString(),
                    onValueChange = { it.toIntOrNull()?.let { number -> newNumber = number } },
                    textStyle = androidx.compose.ui.text.TextStyle(color = Color.White, fontSize = 18.sp),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.padding(top = 16.dp)) {
                Button(onClick = { scope.launch { viewModel.rename(channel, newName) } }) { Text("Adı kaydet") }
                Button(onClick = { scope.launch { viewModel.move(channel, newNumber) } }) { Text("Taşı") }
                Button(onClick = { scope.launch { viewModel.delete(channel); selected = null } }) { Text("Sil") }
                Button(onClick = onClose) { Text("Kapat") }
            }
        } ?: Button(onClick = onClose) { Text("Kapat") }
    }
}
