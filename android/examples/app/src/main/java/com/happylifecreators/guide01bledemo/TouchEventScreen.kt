package com.happylifecreators.guide01bledemo

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material3.Icon
import com.happylifecreators.guide01sdk.Guide01Protocol
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private data class TouchEventItem(
    val id: Long,
    val timestamp: String,
    val pageId: Int,
    val touchEvent: Int,
) {
    val eventName: String get() = when {
        touchEvent == Guide01Protocol.getTouchSingleClick()  -> "Single Click"
        touchEvent == Guide01Protocol.getTouchDoubleClick()  -> "Double Click"
        touchEvent == Guide01Protocol.getTouchSwipeForward() -> "Swipe Forward"
        touchEvent == Guide01Protocol.getTouchSwipeBack()    -> "Swipe Back"
        touchEvent == Guide01Protocol.getTouchLongPress()    -> "Long Press"
        else -> "Unknown($touchEvent)"
    }

    val detail: String get() = "page:$pageId  event:$touchEvent"
}

@Composable
fun TouchEventScreen(lastTouchEvent: TouchEventData?, onBack: () -> Unit) {
    var isListening by remember { mutableStateOf(false) }
    var eventHistory by remember { mutableStateOf<List<TouchEventItem>>(emptyList()) }
    var counter by remember { mutableLongStateOf(0L) }
    val timeFormat = remember { SimpleDateFormat("HH:mm:ss.SSS", Locale.getDefault()) }

    LaunchedEffect(lastTouchEvent) {
        if (!isListening || lastTouchEvent == null) return@LaunchedEffect
        val item = TouchEventItem(
            id = counter++,
            timestamp = timeFormat.format(Date()),
            pageId = lastTouchEvent.pageId,
            touchEvent = lastTouchEvent.touchEvent,
        )
        eventHistory = (listOf(item) + eventHistory).take(50)
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TextButton(onClick = {
                isListening = false
                onBack()
            }) { Text("< Back") }
            Spacer(Modifier.width(4.dp))
            Text("Touch Event", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.weight(1f))
            TextButton(
                onClick = { eventHistory = emptyList() },
                enabled = eventHistory.isNotEmpty(),
            ) { Text("Clear") }
        }

        HorizontalDivider()

        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
            Text(
                if (isListening) "Listening..." else "Stopped",
                style = MaterialTheme.typography.bodyMedium,
                fontFamily = FontFamily.Monospace,
            )
            Spacer(Modifier.height(8.dp))
            if (!isListening) {
                Button(
                    onClick = { isListening = true },
                    modifier = Modifier.fillMaxWidth(),
                ) { Text("Start Listener") }
            } else {
                Button(
                    onClick = { isListening = false },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                    ),
                ) { Text("Stop Listener") }
            }
        }

        HorizontalDivider()

        if (eventHistory.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Icon(
                    imageVector = Icons.Default.TouchApp,
                    contentDescription = null,
                    modifier = Modifier.size(60.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(16.dp))
                Text(
                    "Waiting for touch events",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    "Touch the device to see events here",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(eventHistory, key = { it.id }) { item ->
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                item.timestamp,
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = FontFamily.Monospace,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                item.eventName,
                                style = MaterialTheme.typography.bodyLarge,
                            )
                            Text(
                                item.detail,
                                style = MaterialTheme.typography.bodySmall,
                                fontFamily = FontFamily.Monospace,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
    }
}
