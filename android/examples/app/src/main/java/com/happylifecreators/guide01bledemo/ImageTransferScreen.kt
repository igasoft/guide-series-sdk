package com.happylifecreators.guide01bledemo

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.happylifecreators.guide01sdk.Guide01Protocol
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import kotlin.math.roundToInt

private const val TARGET_WIDTH = 624
private const val TARGET_HEIGHT = 405

private val qualityPresets = listOf(
    "Low" to 30,
    "Medium" to 60,
    "High" to 80,
    "Custom" to -1,
)

private fun resizeToContain(src: Bitmap, maxW: Int, maxH: Int): Bitmap {
    val scale = minOf(maxW.toFloat() / src.width, maxH.toFloat() / src.height)
    if (scale >= 1f) return src
    val w = (src.width * scale).toInt().coerceAtLeast(1)
    val h = (src.height * scale).toInt().coerceAtLeast(1)
    return Bitmap.createScaledBitmap(src, w, h, true)
}

private fun encodeJpeg(bitmap: Bitmap, quality: Int): ByteArray {
    val baos = ByteArrayOutputStream()
    bitmap.compress(Bitmap.CompressFormat.JPEG, quality, baos)
    return baos.toByteArray()
}

@Composable
fun ImageTransferScreen(ble: BleManager, onBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var resizedBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var previewBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var jpegData by remember { mutableStateOf<ByteArray?>(null) }
    var isSending by remember { mutableStateOf(false) }
    var progress by remember { mutableFloatStateOf(0f) }
    var qualityPresetIndex by remember { mutableIntStateOf(2) }
    var quality by remember { mutableFloatStateOf(80f) }

    fun reencodeIfNeeded() {
        val bmp = resizedBitmap ?: return
        scope.launch {
            val jpeg = withContext(Dispatchers.IO) { encodeJpeg(bmp, quality.roundToInt()) }
            jpegData = jpeg
            previewBitmap = withContext(Dispatchers.IO) { BitmapFactory.decodeByteArray(jpeg, 0, jpeg.size) }
        }
    }

    val photoPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val result = withContext(Dispatchers.IO) {
                val inputStream = context.contentResolver.openInputStream(uri)
                val original = BitmapFactory.decodeStream(inputStream)
                inputStream?.close()
                if (original == null) return@withContext null
                val resized = resizeToContain(original, TARGET_WIDTH, TARGET_HEIGHT)
                val jpeg = encodeJpeg(resized, quality.roundToInt())
                Triple(resized, jpeg, BitmapFactory.decodeByteArray(jpeg, 0, jpeg.size))
            }
            resizedBitmap = result?.first
            jpegData = result?.second
            previewBitmap = result?.third
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onBack) { Text("< Back") }
            Spacer(Modifier.width(4.dp))
            Text("Image Transfer", style = MaterialTheme.typography.titleMedium)
        }
        HorizontalDivider()
        Spacer(Modifier.height(12.dp))

        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("Select Image", style = MaterialTheme.typography.titleSmall)
                Spacer(Modifier.height(8.dp))

                Button(
                    onClick = {
                        photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.SingleMimeType("image/jpeg")))
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) { Text("Pick Photo") }

                (previewBitmap ?: resizedBitmap)?.let { bmp ->
                    Spacer(Modifier.height(8.dp))
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = "Selected image",
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 200.dp),
                        contentScale = ContentScale.Fit,
                    )
                    jpegData?.let { data ->
                        Text(
                            "${bmp.width}x${bmp.height}  JPEG: ${data.size} bytes",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                } ?: run {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "No image selected",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        Spacer(Modifier.height(12.dp))

        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("Quality", style = MaterialTheme.typography.titleSmall)
                Spacer(Modifier.height(8.dp))

                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    qualityPresets.forEachIndexed { i, (label, _) ->
                        SegmentedButton(
                            selected = qualityPresetIndex == i,
                            onClick = {
                                qualityPresetIndex = i
                                val preset = qualityPresets[i].second
                                if (preset > 0) {
                                    quality = preset.toFloat()
                                    reencodeIfNeeded()
                                }
                            },
                            shape = SegmentedButtonDefaults.itemShape(i, qualityPresets.size),
                        ) { Text(label, style = MaterialTheme.typography.labelSmall) }
                    }
                }

                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text("Quality", style = MaterialTheme.typography.bodyMedium)
                    Text("${quality.roundToInt()}", style = MaterialTheme.typography.bodyMedium)
                }
                Slider(
                    value = quality,
                    onValueChange = {
                        quality = it
                        val preset = qualityPresets[qualityPresetIndex].second
                        if (preset > 0 && quality.roundToInt() != preset) {
                            qualityPresetIndex = qualityPresets.size - 1
                        }
                    },
                    onValueChangeFinished = { reencodeIfNeeded() },
                    valueRange = 1f..100f,
                    modifier = Modifier.padding(vertical = 4.dp),
                )
            }
        }

        Spacer(Modifier.height(12.dp))

        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("Send Image", style = MaterialTheme.typography.titleSmall)
                Spacer(Modifier.height(8.dp))

                Button(
                    onClick = {
                        val data = jpegData ?: return@Button
                        scope.launch {
                            isSending = true
                            progress = 0f
                            sendImage(ble, data) { progress = it }
                            isSending = false
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !isSending && jpegData != null,
                ) { Text("Send") }

                if (isSending) {
                    Spacer(Modifier.height(8.dp))
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Text(
                        "${(progress * 100).toInt()}%",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        Spacer(Modifier.height(12.dp))

        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("Clear Image", style = MaterialTheme.typography.titleSmall)
                Spacer(Modifier.height(8.dp))
                Button(
                    onClick = {
                        ble.writeFile(byteArrayOf(Guide01Protocol.getImageCmdClear().toByte()))
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) { Text("Clear Device Image") }
            }
        }
    }
}

private suspend fun sendImage(
    ble: BleManager,
    jpegData: ByteArray,
    onProgress: (Float) -> Unit,
) {
    val messages = withContext(Dispatchers.IO) {
        Guide01Protocol.buildImageMessages(jpegData, ble.mtu)
    } ?: return

    val total = messages.size
    if (total == 0) return

    ble.writeFile(byteArrayOf(Guide01Protocol.getImageCmdClear().toByte()))
    delay(200)

    ble.writeFile(messages[0])
    delay(200)

    for (i in 1 until total) {
        var ok = ble.writeFile(messages[i])
        var retries = 0
        while (!ok && retries < 5) {
            retries++
            delay(50)
            ok = ble.writeFile(messages[i])
        }
        onProgress(i.toFloat() / (total - 1).toFloat())
        delay(12)
    }
}
