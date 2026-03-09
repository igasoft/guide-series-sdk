package com.happylifecreators.guide01bledemo

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material.icons.filled.ViewCompact
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.happylifecreators.guide01sdk.Guide01Protocol
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt


@Composable
private fun ScreenHeader(title: String, onBack: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        TextButton(onClick = onBack) { Text("< Back") }
        Spacer(Modifier.width(4.dp))
        Text(title, style = MaterialTheme.typography.titleMedium)
    }
    HorizontalDivider()
    Spacer(Modifier.height(12.dp))
}

@Composable
private fun FeatureCard(content: @Composable ColumnScope.() -> Unit) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), content = content)
    }
}

@Composable
private fun FeatureButton(label: String, onClick: () -> Unit) {
    Button(onClick = onClick, modifier = Modifier
        .fillMaxWidth()
        .padding(top = 4.dp)) {
        Text(label)
    }
}

@Composable
private fun FeatureTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    keyboardType: KeyboardType = KeyboardType.Text,
    modifier: Modifier = Modifier.fillMaxWidth(),
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        modifier = modifier.padding(bottom = 4.dp),
        singleLine = true,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FeatureDropdown(
    label: String,
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = it }) {
        OutlinedTextField(
            value = options[selectedIndex],
            onValueChange = {},
            readOnly = true,
            label = { Text(label) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            modifier = Modifier
                .fillMaxWidth()
                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                .padding(bottom = 4.dp),
        )
        ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            options.forEachIndexed { i, opt ->
                DropdownMenuItem(
                    text = { Text(opt) },
                    onClick = { onSelect(i); expanded = false },
                )
            }
        }
    }
}

@Composable
private fun scrollModifier(): Modifier = Modifier
    .fillMaxSize()
    .verticalScroll(rememberScrollState())
    .padding(16.dp)


private val sleepTimePresets = listOf(
    "5 sec" to 5,
    "10 sec" to 10,
    "30 sec" to 30,
    "5 min" to 300,
    "Never" to 65535,
)

@Composable
fun StatusScreen(
    deviceName: String?,
    batteryLevel: Int,
    batteryCharging: Boolean,
    boxBatteryLevel: Int,
    boxBatteryCharging: Boolean,
    serialNumber: String,
    firmwareVersion: String,
    hardwareVersion: String,
    softwareVersion: String,
    ble: BleManager,
    onBack: () -> Unit,
) {
    var brightness by remember { mutableStateOf(50f) }
    var sleepTimeIndex by remember { mutableStateOf(2) } // default 30sec
    var temp by remember { mutableStateOf("20") }
    Column(modifier = scrollModifier()) {
        ScreenHeader("Status", onBack)

        // Device Info section
        FeatureCard {
            Text("Device Info", style = MaterialTheme.typography.titleSmall)
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text("Device Name", style = MaterialTheme.typography.bodyMedium)
                Text(
                    deviceName ?: "--",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text("Serial Number", style = MaterialTheme.typography.bodyMedium)
                Text(
                    serialNumber.ifEmpty { "--" },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text("Firmware", style = MaterialTheme.typography.bodyMedium)
                Text(
                    firmwareVersion.ifEmpty { "--" },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text("Hardware", style = MaterialTheme.typography.bodyMedium)
                Text(
                    hardwareVersion.ifEmpty { "--" },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text("Software", style = MaterialTheme.typography.bodyMedium)
                Text(
                    softwareVersion.ifEmpty { "--" },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(Modifier.height(8.dp))
            FeatureButton("Read Info") { ble.readDeviceInfo() }
        }

        Spacer(Modifier.height(12.dp))

        // Battery section
        FeatureCard {
            Text("Battery", style = MaterialTheme.typography.titleSmall)
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Device", style = MaterialTheme.typography.bodyMedium)
                Spacer(Modifier.weight(1f))
                Text(
                    if (batteryLevel >= 0) "$batteryLevel%" else "--",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.width(8.dp))
                Button(
                    onClick = { ble.readBattery() },
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                ) { Text("Read", style = MaterialTheme.typography.labelSmall) }
            }
            Spacer(Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Case", style = MaterialTheme.typography.bodyMedium)
                Spacer(Modifier.weight(1f))
                Text(
                    if (boxBatteryLevel >= 0) "$boxBatteryLevel%" else "--",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.width(8.dp))
                Button(
                    onClick = { ble.readBoxBattery() },
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                ) { Text("Read", style = MaterialTheme.typography.labelSmall) }
            }
        }

        Spacer(Modifier.height(12.dp))

        // Brightness section
        FeatureCard {
            Text("Brightness", style = MaterialTheme.typography.titleSmall)
            Spacer(Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text("Brightness", style = MaterialTheme.typography.bodyMedium)
                Text("${brightness.roundToInt()}", style = MaterialTheme.typography.bodyMedium)
            }
            Slider(
                value = brightness,
                onValueChange = { brightness = it },
                valueRange = 1f..100f,
                modifier = Modifier.padding(vertical = 4.dp),
            )
            FeatureButton("Set Brightness") {
                ble.writeBrightness(Guide01Protocol.brightness(brightness.roundToInt()))
            }
        }

        Spacer(Modifier.height(12.dp))

        // Sleep Time section
        FeatureCard {
            Text("Sleep Time", style = MaterialTheme.typography.titleSmall)
            Spacer(Modifier.height(8.dp))
            FeatureDropdown(
                "Auto Sleep",
                sleepTimePresets.map { it.first },
                sleepTimeIndex,
            ) { sleepTimeIndex = it }
            FeatureButton("Set Sleep Time") {
                ble.writeSleepTime(Guide01Protocol.setSleepTime(sleepTimePresets[sleepTimeIndex].second))
            }
        }

        Spacer(Modifier.height(12.dp))

        // Time Sync section
        // unix timestamp: seconds since 1970-01-01 00:00:00
        // e.g. 2000-01-01 00:00:00 -> 946684800
        FeatureCard {
            Text("Time Sync", style = MaterialTheme.typography.titleSmall)
            Spacer(Modifier.height(8.dp))
            FeatureButton("Sync Current Time") {
                ble.writeSettingsTime(Guide01Protocol.setTime(System.currentTimeMillis() / 1000))
            }
        }

        Spacer(Modifier.height(12.dp))

        // Weather section
        FeatureCard {
            Text("Weather", style = MaterialTheme.typography.titleSmall)
            Spacer(Modifier.height(8.dp))
            FeatureTextField(temp, { temp = it }, "Temperature (C)", KeyboardType.Number)
            FeatureButton("Send Weather") {
                ble.writeWeather(Guide01Protocol.weather("${temp}C"))
            }
        }
    }
}


@Composable
fun NotificationScreen(ble: BleManager, onBack: () -> Unit) {
    var appName by remember { mutableStateOf("Guide01 Demo") }
    var title by remember { mutableStateOf("Hello") }
    var content by remember { mutableStateOf("Test notification") }
    var showTime by remember { mutableStateOf(true) }
    Column(modifier = scrollModifier()) {
        ScreenHeader("Notification", onBack)
        FeatureCard {
            FeatureTextField(appName, { appName = it }, "App Name")
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text("Show Time", style = MaterialTheme.typography.bodyMedium)
                Switch(checked = showTime, onCheckedChange = { showTime = it })
            }
            Spacer(Modifier.height(4.dp))
            FeatureTextField(title, { title = it }, "Title")
            Text(
                "Max 30 chars",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            FeatureTextField(content, { content = it }, "Content")
            Text(
                "Max 128 chars",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            FeatureButton("Send Notification") {
                val time =
                    if (showTime) SimpleDateFormat("yyyyMMdd'T'HHmmss", Locale.getDefault()).format(Date()) else ""
                ble.writeMsg(Guide01Protocol.notification(appName, title, content, time))
            }
        }
    }
}


@Composable
fun LyricsScreen(ble: BleManager, onBack: () -> Unit) {
    var songTitle by remember { mutableStateOf("Test Song") }
    var artist by remember { mutableStateOf("Artist") }
    var nextLine by remember { mutableStateOf("next line") }
    var currentLine by remember { mutableStateOf("current line") }
    var prevLine by remember { mutableStateOf("prev line") }
    var titleColor by remember { mutableStateOf(Triple(255, 255, 255)) }
    var prevColor by remember { mutableStateOf(Triple(128, 128, 128)) }
    var curColor by remember { mutableStateOf(Triple(255, 255, 255)) }
    var nextColor by remember { mutableStateOf(Triple(128, 128, 128)) }
    var editingLabel by remember { mutableStateOf<String?>(null) }
    Column(modifier = scrollModifier()) {
        ScreenHeader("Lyrics", onBack)
        FeatureCard {
            FeatureTextField(songTitle, { songTitle = it }, "Song Title")
            FeatureTextField(artist, { artist = it }, "Artist")
            FeatureButton("Set Song Info") {
                ble.writeLyric(Guide01Protocol.songInfo(songTitle, artist))
            }
            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
            FeatureTextField(nextLine, { nextLine = it }, "Next Line")
            FeatureTextField(currentLine, { currentLine = it }, "Current Line")
            FeatureTextField(prevLine, { prevLine = it }, "Prev Line")
            FeatureButton("Send Lyric") {
                ble.writeLyric(Guide01Protocol.lyricData(nextLine, currentLine, prevLine))
            }
            Spacer(Modifier.height(8.dp))
            FeatureButton("Stop Lyrics") {
                ble.writeLyric(Guide01Protocol.lyricStop())
            }
        }

        Spacer(Modifier.height(12.dp))

        FeatureCard {
            Text("Text Color", style = MaterialTheme.typography.titleSmall)
            Spacer(Modifier.height(8.dp))
            LyricColorRow("Title", titleColor) { editingLabel = "Title" }
            LyricColorRow("Previous", prevColor) { editingLabel = "Previous" }
            LyricColorRow("Current", curColor) { editingLabel = "Current" }
            LyricColorRow("Next", nextColor) { editingLabel = "Next" }
            FeatureButton("Set Colors") {
                ble.writeLyric(
                    Guide01Protocol.lyricTextColors(
                        titleColor.first, titleColor.second, titleColor.third,
                        prevColor.first, prevColor.second, prevColor.third,
                        curColor.first, curColor.second, curColor.third,
                        nextColor.first, nextColor.second, nextColor.third,
                    )
                )
                ble.writeLyric(Guide01Protocol.lyricData(nextLine, currentLine, prevLine))
            }
        }
    }

    editingLabel?.let { label ->
        val current = when (label) {
            "Title" -> titleColor; "Previous" -> prevColor; "Current" -> curColor; else -> nextColor
        }
        LyricColorPickerDialog(
            label = label,
            initial = current,
            onDismiss = { editingLabel = null },
            onConfirm = { rgb ->
                when (label) {
                    "Title" -> titleColor = rgb; "Previous" -> prevColor = rgb
                    "Current" -> curColor = rgb; else -> nextColor = rgb
                }
                editingLabel = null
            },
        )
    }
}

@Composable
private fun LyricColorRow(label: String, rgb: Triple<Int, Int, Int>, onTap: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onTap)
            .padding(vertical = 8.dp),
    ) {
        Text(label, style = MaterialTheme.typography.labelLarge, modifier = Modifier.width(72.dp))
        Box(
            modifier = Modifier
                .size(24.dp)
                .background(
                    Color(rgb.first / 255f, rgb.second / 255f, rgb.third / 255f),
                    shape = MaterialTheme.shapes.small
                )
        )
        Spacer(Modifier.width(8.dp))
        Text(
            "R:${rgb.first}  G:${rgb.second}  B:${rgb.third}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun LyricColorPickerDialog(
    label: String,
    initial: Triple<Int, Int, Int>,
    onDismiss: () -> Unit,
    onConfirm: (Triple<Int, Int, Int>) -> Unit,
) {
    var r by remember { mutableIntStateOf(initial.first) }
    var g by remember { mutableIntStateOf(initial.second) }
    var b by remember { mutableIntStateOf(initial.third) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("$label Color") },
        text = {
            Column {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .background(Color(r / 255f, g / 255f, b / 255f), shape = MaterialTheme.shapes.medium)
                )
                Spacer(Modifier.height(16.dp))
                RgbSliderRow("R", r) { r = it }
                RgbSliderRow("G", g) { g = it }
                RgbSliderRow("B", b) { b = it }
            }
        },
        confirmButton = { TextButton(onClick = { onConfirm(Triple(r, g, b)) }) { Text("OK") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

@Composable
private fun RgbSliderRow(label: String, value: Int, onValue: (Int) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 2.dp)) {
        Text(label, modifier = Modifier.width(20.dp), style = MaterialTheme.typography.labelMedium)
        Slider(
            value = value.toFloat(),
            onValueChange = { onValue(it.roundToInt()) },
            valueRange = 0f..255f,
            modifier = Modifier.weight(1f),
        )
        OutlinedTextField(
            value = value.toString(),
            onValueChange = { s -> s.toIntOrNull()?.coerceIn(0, 255)?.let(onValue) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.width(60.dp),
            singleLine = true,
        )
    }
}


private data class DisplayItemState(
    val id: Int,
    val layerId: Int,
    val type: Int,  // 0=GIF, 1=Image, 2=Text
    val x: Int,
    val y: Int,
    val resourceId: Int = 0,
    val fontSize: Int = 32,
    val colorR: Int = 255,
    val colorG: Int = 255,
    val colorB: Int = 255,
    val text: String = "",
) {
    val typeLabel
        get() = when (type) {
            0 -> "GIF"; 1 -> "Image"; 2 -> "Text"; else -> "?"
        }
    val summary: String
        get() {
            val pos =
                if (x == Guide01Protocol.getGifTextPosCenter() && y == Guide01Protocol.getGifTextPosCenter()) "center" else "($x, $y)"
            return when (type) {
                0 -> "GIF #$resourceId $pos"
                1 -> "Image #$resourceId $pos"
                2 -> "\"$text\" $pos"
                else -> "?"
            }
        }
}

@Composable
fun GifTextScreen(ble: BleManager, gifTextStatus: String, gifTextStatusVersion: Int, onBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var gifId by remember { mutableIntStateOf(0) }
    var gifFileName by remember { mutableStateOf("") }
    var gifFileData by remember { mutableStateOf<ByteArray?>(null) }
    var gifUploading by remember { mutableStateOf(false) }
    var gifProgress by remember { mutableFloatStateOf(0f) }

    var imageId by remember { mutableIntStateOf(0) }
    var imageFileName by remember { mutableStateOf("") }
    var imageFileData by remember { mutableStateOf<ByteArray?>(null) }
    var imageUploading by remember { mutableStateOf(false) }
    var imageProgress by remember { mutableFloatStateOf(0f) }

    val displayItems = remember { mutableStateListOf<DisplayItemState>() }
    var showStatusBar by remember { mutableStateOf(true) }
    var nextItemId by remember { mutableIntStateOf(0) }
    var nextLayerId by remember { mutableIntStateOf(0) }

    var newType by remember { mutableIntStateOf(0) }
    var newResourceId by remember { mutableIntStateOf(0) }
    var newX by remember { mutableStateOf("65535") }
    var newY by remember { mutableStateOf("65535") }
    var newFontSize by remember { mutableStateOf("32") }
    var newColorR by remember { mutableStateOf("255") }
    var newColorG by remember { mutableStateOf("255") }
    var newColorB by remember { mutableStateOf("255") }
    var newText by remember { mutableStateOf("Hello") }

    var removeLayerIdStr by remember { mutableStateOf("0") }

    val activityLog = remember { mutableStateListOf<String>() }
    fun addLog(msg: String) {
        activityLog.add(0, msg)
        if (activityLog.size > 30) activityLog.removeRange(30, activityLog.size)
    }

    var selectedTab by remember { mutableIntStateOf(0) }

    LaunchedEffect(gifTextStatusVersion) {
        if (gifTextStatus.isNotEmpty()) addLog(gifTextStatus)
    }

    val gifPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val data = withContext(Dispatchers.IO) {
                context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            }
            if (data != null) {
                gifFileData = data
                gifFileName = uri.lastPathSegment?.substringAfterLast('/') ?: "file.gif"
            }
        }
    }

    val imagePicker = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val data = withContext(Dispatchers.IO) {
                context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            }
            if (data != null) {
                imageFileData = data
                imageFileName = uri.lastPathSegment?.substringAfterLast('/') ?: "file.png"
            }
        }
    }

    Scaffold(
        bottomBar = {
            NavigationBar {
                NavigationBarItem(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    icon = { Icon(Icons.Default.Upload, contentDescription = "Upload") },
                    label = { Text("Upload") },
                )
                NavigationBarItem(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    icon = { Icon(Icons.Default.ViewCompact, contentDescription = "Display") },
                    label = { Text("Display") },
                )
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(padding)
                .padding(16.dp)
        ) {
                ScreenHeader("GIF Text Utility", onBack)
                when (selectedTab) {
                    0 -> {
                        FeatureCard {
                            Text("GIF Upload", style = MaterialTheme.typography.titleSmall)
                            Text(
                                "Max 10 GIFs, 100 KB each",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.height(8.dp))

                            FeatureDropdown("GIF ID", (0..9).map { it.toString() }, gifId) { gifId = it }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Button(onClick = { gifPicker.launch("image/gif") }) { Text("Select GIF") }
                                if (gifFileName.isNotEmpty()) {
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text(gifFileName, style = MaterialTheme.typography.bodySmall)
                                        gifFileData?.let {
                                            Text(
                                                "${it.size} bytes", style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }

                            Button(
                                onClick = {
                                    val data = gifFileData ?: return@Button
                                    if (data.size > 100 * 1024) return@Button
                                    scope.launch {
                                        gifUploading = true; gifProgress = 0f
                                        addLog("[upload] GIF start id=$gifId (${data.size} bytes)")
                                        uploadGifTextGif(ble, gifId, data) { gifProgress = it }
                                        gifUploading = false
                                        addLog("[upload] GIF complete id=$gifId")
                                    }
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 4.dp),
                                enabled = !gifUploading && gifFileData != null,
                            ) { Text("Upload GIF") }

                            if (gifUploading) {
                                Spacer(Modifier.height(4.dp))
                                LinearProgressIndicator(progress = { gifProgress }, modifier = Modifier.fillMaxWidth())
                                Text(
                                    "${(gifProgress * 100).toInt()}%", style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Spacer(Modifier.height(12.dp))

                        FeatureCard {
                            Text("Image Upload", style = MaterialTheme.typography.titleSmall)
                            Text(
                                "Max 5 Images, 100 KB each",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.height(8.dp))

                            FeatureDropdown("Image ID", (0..4).map { it.toString() }, imageId) { imageId = it }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Button(onClick = { imagePicker.launch("image/*") }) { Text("Select Image") }
                                if (imageFileName.isNotEmpty()) {
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text(imageFileName, style = MaterialTheme.typography.bodySmall)
                                        imageFileData?.let {
                                            Text(
                                                "${it.size} bytes", style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }

                            Button(
                                onClick = {
                                    val data = imageFileData ?: return@Button
                                    scope.launch {
                                        imageUploading = true; imageProgress = 0f
                                        addLog("[upload] Image start id=$imageId (${data.size} bytes)")
                                        uploadGifTextImage(ble, imageId, data) { imageProgress = it }
                                        imageUploading = false
                                        addLog("[upload] Image complete id=$imageId")
                                    }
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 4.dp),
                                enabled = !imageUploading && imageFileData != null,
                            ) { Text("Upload Image") }

                            if (imageUploading) {
                                Spacer(Modifier.height(4.dp))
                                LinearProgressIndicator(
                                    progress = { imageProgress },
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Text(
                                    "${(imageProgress * 100).toInt()}%", style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Spacer(Modifier.height(12.dp))

                        FeatureCard {
                            Text("Query", style = MaterialTheme.typography.titleSmall)
                            Spacer(Modifier.height(8.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(onClick = {
                                    ble.writeFile(Guide01Protocol.gifTextStatusQueryAllGifs())
                                }, modifier = Modifier.weight(1f)) { Text("Query GIFs") }
                                Button(onClick = {
                                    ble.writeFile(Guide01Protocol.gifTextStatusQueryImages())
                                }, modifier = Modifier.weight(1f)) { Text("Query Images") }
                            }
                        }
                    }

                    1 -> {
                        FeatureCard {
                            Text("Display Elements", style = MaterialTheme.typography.titleSmall)
                            Spacer(Modifier.height(8.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text("Status Bar", style = MaterialTheme.typography.bodyMedium)
                                Switch(checked = showStatusBar, onCheckedChange = { showStatusBar = it })
                            }

                            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                                listOf("GIF", "Image", "Text").forEachIndexed { i, label ->
                                    SegmentedButton(
                                        selected = newType == i,
                                        onClick = { newType = i; newResourceId = 0 },
                                        shape = SegmentedButtonDefaults.itemShape(i, 3),
                                    ) { Text(label, style = MaterialTheme.typography.labelSmall) }
                                }
                            }

                            Spacer(Modifier.height(4.dp))

                            when (newType) {
                                0 -> FeatureDropdown(
                                    "GIF ID",
                                    (0..9).map { it.toString() },
                                    newResourceId
                                ) { newResourceId = it }

                                1 -> FeatureDropdown(
                                    "Image ID",
                                    (0..4).map { it.toString() },
                                    newResourceId
                                ) { newResourceId = it }

                                2 -> {
                                    FeatureTextField(newText, { newText = it }, "Text")
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        FeatureTextField(
                                            newFontSize, { newFontSize = it }, "Font", KeyboardType.Number,
                                            Modifier.weight(1f)
                                        )
                                        FeatureTextField(
                                            newColorR, { newColorR = it }, "R", KeyboardType.Number,
                                            Modifier.weight(1f)
                                        )
                                        FeatureTextField(
                                            newColorG, { newColorG = it }, "G", KeyboardType.Number,
                                            Modifier.weight(1f)
                                        )
                                        FeatureTextField(
                                            newColorB, { newColorB = it }, "B", KeyboardType.Number,
                                            Modifier.weight(1f)
                                        )
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                FeatureTextField(
                                    newX,
                                    { newX = it },
                                    "X (65535=center)",
                                    KeyboardType.Number,
                                    Modifier.weight(1f)
                                )
                                FeatureTextField(
                                    newY,
                                    { newY = it },
                                    "Y (65535=center)",
                                    KeyboardType.Number,
                                    Modifier.weight(1f)
                                )
                            }

                            Button(
                                onClick = {
                                    val item = DisplayItemState(
                                        id = nextItemId++,
                                        layerId = nextLayerId++,
                                        type = newType,
                                        x = newX.toIntOrNull() ?: Guide01Protocol.getGifTextPosCenter(),
                                        y = newY.toIntOrNull() ?: Guide01Protocol.getGifTextPosCenter(),
                                        resourceId = newResourceId,
                                        fontSize = newFontSize.toIntOrNull() ?: 32,
                                        colorR = newColorR.toIntOrNull() ?: 255,
                                        colorG = newColorG.toIntOrNull() ?: 255,
                                        colorB = newColorB.toIntOrNull() ?: 255,
                                        text = newText,
                                    )
                                    displayItems.add(item)
                                },
                                modifier = Modifier.fillMaxWidth(),
                            ) { Text("Add Element") }

                            // Element list
                            if (displayItems.isNotEmpty()) {
                                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                                displayItems.forEach { item ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 2.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(
                                            "L${item.layerId}: ${item.typeLabel}",
                                            style = MaterialTheme.typography.labelMedium
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Text(
                                            item.summary, style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.weight(1f)
                                        )
                                        TextButton(
                                            onClick = { displayItems.removeAll { it.id == item.id } },
                                            contentPadding = PaddingValues(0.dp),
                                        ) { Text("X", color = MaterialTheme.colorScheme.error) }
                                    }
                                }
                                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = {
                                        val n = displayItems.size
                                        ble.writeGifTextDisplay(
                                            Guide01Protocol.gifTextDisplayElements(
                                                showStatusBar,
                                                ByteArray(n) { displayItems[it].layerId.toByte() },
                                                ByteArray(n) { displayItems[it].type.toByte() },
                                                IntArray(n) { displayItems[it].x },
                                                IntArray(n) { displayItems[it].y },
                                                IntArray(n) { 0 },
                                                IntArray(n) { 0 },
                                                ByteArray(n) { displayItems[it].resourceId.toByte() },
                                                ByteArray(n) { displayItems[it].fontSize.toByte() },
                                                ByteArray(n) { displayItems[it].colorR.toByte() },
                                                ByteArray(n) { displayItems[it].colorG.toByte() },
                                                ByteArray(n) { displayItems[it].colorB.toByte() },
                                                Array(n) { if (displayItems[it].type == 2) displayItems[it].text else null },
                                            )
                                        )
                                    },
                                    modifier = Modifier.weight(1f),
                                    enabled = displayItems.isNotEmpty(),
                                ) { Text("Send Display") }
                                OutlinedButton(
                                    onClick = { ble.writeGifTextDisplay(Guide01Protocol.gifTextClosePage()) },
                                    modifier = Modifier.weight(1f),
                                ) { Text("Close Page") }
                            }
                        }

                        Spacer(Modifier.height(12.dp))

                        FeatureCard {
                            Text("Control", style = MaterialTheme.typography.titleSmall)
                            Spacer(Modifier.height(8.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text("Layer ID:", style = MaterialTheme.typography.bodyMedium)
                                OutlinedTextField(
                                    value = removeLayerIdStr,
                                    onValueChange = { removeLayerIdStr = it },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    modifier = Modifier.width(60.dp),
                                    singleLine = true,
                                )
                                Button(onClick = {
                                    val lid = removeLayerIdStr.toIntOrNull() ?: return@Button
                                    ble.writeGifTextDisplay(Guide01Protocol.gifTextRemoveElement(lid))
                                }) { Text("Remove") }
                            }
                            FeatureButton("Close Page") { ble.writeGifTextDisplay(Guide01Protocol.gifTextClosePage()) }
                        }
                    }
                }
            if (activityLog.isNotEmpty()) {
                HorizontalDivider(modifier = Modifier.padding(top = 12.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                    ) {
                        activityLog.forEach { line ->
                            Text(
                                line,
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    IconButton(onClick = { activityLog.clear() }) {
                        Icon(
                            Icons.Default.Close, contentDescription = "Clear log",
                            modifier = Modifier.size(16.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun GifTextSampleScreen(ble: BleManager, gifTextStatus: String, gifTextStatusVersion: Int, onBack: () -> Unit) {
    val scope = rememberCoroutineScope()
    val activityLog = remember { mutableStateListOf<String>() }
    fun addLog(msg: String) {
        activityLog.add(0, msg); if (activityLog.size > 30) activityLog.removeAt(activityLog.lastIndex)
    }

    LaunchedEffect(gifTextStatusVersion) {
        if (gifTextStatus.isNotEmpty()) addLog(gifTextStatus)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        ScreenHeader("GIF Text Sample", onBack)
        SampleTab(ble, scope, ::addLog)
        if (activityLog.isNotEmpty()) {
            HorizontalDivider(modifier = Modifier.padding(top = 12.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                verticalAlignment = Alignment.Top,
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                ) {
                    activityLog.forEach { line ->
                        Text(
                            line,
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                IconButton(onClick = { activityLog.clear() }) {
                    Icon(
                        Icons.Default.Close, contentDescription = "Clear log",
                        modifier = Modifier.size(16.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun SampleTab(ble: BleManager, scope: CoroutineScope, addLog: (String) -> Unit) {
    var sampleUploading by remember { mutableStateOf(false) }
    var sampleProgress by remember { mutableFloatStateOf(0f) }
    val context = LocalContext.current

    FeatureCard {
        Text("Sample: Built-in Image + Diagonal Texts", style = MaterialTheme.typography.titleSmall)
        Spacer(Modifier.height(8.dp))
        Text(
            "Uploads a built-in sample image (ID: 0), then displays it with 3 diagonal text layers.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(8.dp))

        Button(
            onClick = {
                scope.launch {
                    val data = makeSampleImageData(context)
                    sampleUploading = true
                    sampleProgress = 0f
                    addLog("[upload] Sample start (${data.size} bytes)")
                    uploadGifTextImage(ble, 0, data) { sampleProgress = it }
                    sampleUploading = false
                    addLog("[upload] Sample complete")
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp),
            enabled = !sampleUploading,
        ) {
            Text(
                "1. Upload Sample Image (ID: 0)",
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Start
            )
        }

        if (sampleUploading) {
            Spacer(Modifier.height(4.dp))
            LinearProgressIndicator(progress = { sampleProgress }, modifier = Modifier.fillMaxWidth())
            Text(
                "${(sampleProgress * 100).toInt()}%", style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Button(
            onClick = {
                ble.writeFile(Guide01Protocol.gifTextStatusQueryImages())
            },
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp),
            enabled = !sampleUploading,
        ) { Text("2. Query Images", modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Start) }

        fun sendDisplay(showStatusBar: Boolean) {
            val center = Guide01Protocol.getGifTextPosCenter()
            val items = listOf(
                Triple(0, 1, null),
                Triple(1, 2, "Hello123\nline2"),
                Triple(2, 2, "Helloあいう"),
                Triple(3, 2, "Hello")
            )
            val positions = listOf(Pair(center, center), Pair(10, 10), Pair(220, 170), Pair(390, 280))
            val resourceIds = listOf(0, 0, 0, 0)
            val fontSizes = listOf(0, 64, 48, 32)
            val colors = listOf(Triple(0, 0, 0), Triple(255, 0, 0), Triple(0, 255, 0), Triple(0, 0, 255))
            val n = items.size
            ble.writeGifTextDisplay(
                Guide01Protocol.gifTextDisplayElements(
                    showStatusBar,
                    ByteArray(n) { items[it].first.toByte() },
                    ByteArray(n) { items[it].second.toByte() },
                    IntArray(n) { positions[it].first },
                    IntArray(n) { positions[it].second },
                    IntArray(n) { 0 },
                    IntArray(n) { 0 },
                    ByteArray(n) { resourceIds[it].toByte() },
                    ByteArray(n) { fontSizes[it].toByte() },
                    ByteArray(n) { colors[it].first.toByte() },
                    ByteArray(n) { colors[it].second.toByte() },
                    ByteArray(n) { colors[it].third.toByte() },
                    Array(n) { items[it].third },
                )
            )
            addLog("[display] sample sent (statusBar=$showStatusBar)")
        }

        Button(
            onClick = { sendDisplay(true) },
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp),
            enabled = !sampleUploading,
        ) {
            Text(
                "3. Display (Image + 3 Diagonal Texts)",
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Start
            )
        }

        Button(
            onClick = { sendDisplay(false) },
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp),
            enabled = !sampleUploading,
        ) { Text("4. Display (No Status Bar)", modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Start) }

        Button(
            onClick = { ble.writeGifTextDisplay(Guide01Protocol.gifTextClosePage()) },
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp),
        ) { Text("Close Page", modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Start) }
    }
}

private fun makeSampleImageData(context: android.content.Context): ByteArray {
    val width = 624
    val height = 405
    val bitmap = android.graphics.Bitmap.createBitmap(width, height, android.graphics.Bitmap.Config.ARGB_8888)
    val canvas = android.graphics.Canvas(bitmap)
    val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG)

    val gradient = android.graphics.LinearGradient(
        0f, 0f, width.toFloat(), height.toFloat(),
        intArrayOf(0xFF1a237e.toInt(), 0xFF1565C0.toInt(), 0xFF0288D1.toInt()),
        null,
        android.graphics.Shader.TileMode.CLAMP,
    )
    paint.shader = gradient
    canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), paint)
    paint.shader = null

    paint.color = android.graphics.Color.WHITE
    paint.alpha = 178
    paint.textSize = 80f
    paint.typeface = android.graphics.Typeface.DEFAULT_BOLD
    val text = "SAMPLE"
    val textWidth = paint.measureText(text)
    val metrics = paint.fontMetrics
    val textHeight = metrics.descent - metrics.ascent
    canvas.drawText(text, (width - textWidth) / 2, (height - textHeight) / 2 - metrics.ascent, paint)

    val buf = java.io.ByteArrayOutputStream()
    bitmap.compress(android.graphics.Bitmap.CompressFormat.JPEG, 80, buf)
    bitmap.recycle()
    return buf.toByteArray()
}

private suspend fun uploadGifTextGif(
    ble: BleManager,
    gifId: Int,
    fileData: ByteArray,
    onProgress: (Float) -> Unit,
) {
    val startCmd = Guide01Protocol.gifTextUploadGif(gifId, fileData)
    ble.writeFile(startCmd)
    delay(100)

    val chunkSize = maxOf(ble.mtu - 12, 100)
    val totalChunks = (fileData.size + chunkSize - 1) / chunkSize

    for (i in 0 until totalChunks) {
        val offset = i * chunkSize
        val end = minOf(offset + chunkSize, fileData.size)
        val chunk = fileData.copyOfRange(offset, end)
        val chunkCmd = Guide01Protocol.gifTextUploadGifData(totalChunks, i, chunk)
        ble.writeFile(chunkCmd)
        onProgress((i + 1).toFloat() / totalChunks.toFloat())
        delay(10)
    }
}

private suspend fun uploadGifTextImage(
    ble: BleManager,
    imageId: Int,
    fileData: ByteArray,
    onProgress: (Float) -> Unit,
) {
    val startCmd = Guide01Protocol.gifTextUploadImage(imageId, fileData)
    ble.writeFile(startCmd)
    delay(100)

    val chunkSize = maxOf(ble.mtu - 12, 100)
    val totalChunks = (fileData.size + chunkSize - 1) / chunkSize

    for (i in 0 until totalChunks) {
        val offset = i * chunkSize
        val end = minOf(offset + chunkSize, fileData.size)
        val chunk = fileData.copyOfRange(offset, end)
        val chunkCmd = Guide01Protocol.gifTextUploadImageData(totalChunks, i, chunk)
        ble.writeFile(chunkCmd)
        onProgress((i + 1).toFloat() / totalChunks.toFloat())
        delay(10)
    }
}


@Composable
fun ScreenModeScreen(ble: BleManager, onBack: () -> Unit) {
    Column(modifier = scrollModifier()) {
        ScreenHeader("Screen Mode", onBack)
        FeatureCard {
            Text("Switch display side", style = MaterialTheme.typography.titleSmall)
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Button(
                    onClick = { ble.writeCmd(byteArrayOf(0x20, 0x02, 0x00)) },
                    modifier = Modifier.weight(1f)
                ) { Text("Left") }
                Button(
                    onClick = { ble.writeCmd(byteArrayOf(0x20, 0x02, 0x01)) },
                    modifier = Modifier.weight(1f)
                ) { Text("Right") }
            }
        }
    }
}
