package com.happylifecreators.guide01bledemo

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.happylifecreators.guide01sdk.Guide01Protocol

sealed class DeviceScreen {
    object Main : DeviceScreen()
    object Status : DeviceScreen()
    object Notification : DeviceScreen()
    object Lyrics : DeviceScreen()
    object GifTextSample : DeviceScreen()
    object GifText : DeviceScreen()
    object ImageTransfer : DeviceScreen()
    object TouchEvent : DeviceScreen()
    object ScreenMode : DeviceScreen()
}

private val featureMenuItems = listOf(
    "Status" to DeviceScreen.Status,
    "Notification" to DeviceScreen.Notification,
    "Lyrics" to DeviceScreen.Lyrics,
    "GIF Text Sample" to DeviceScreen.GifTextSample,
    "GIF Text Utility" to DeviceScreen.GifText,
    "Image Transfer" to DeviceScreen.ImageTransfer,
    "Touch Event" to DeviceScreen.TouchEvent,
    "Screen Mode" to DeviceScreen.ScreenMode,
)

@Composable
fun ConnectedDeviceScreen(
    deviceName: String?,
    deviceAddress: String?,
    ble: BleManager,
    batteryLevel: Int,
    batteryCharging: Boolean,
    boxBatteryLevel: Int,
    boxBatteryCharging: Boolean,
    serialNumber: String,
    firmwareVersion: String,
    hardwareVersion: String,
    softwareVersion: String,
    lastTouchEvent: TouchEventData?,
    gifTextStatus: String,
    gifTextStatusVersion: Int,
    onDisconnect: () -> Unit,
) {
    var screenStack by remember { mutableStateOf<List<DeviceScreen>>(listOf(DeviceScreen.Main)) }
    val currentScreen = screenStack.lastOrNull() ?: DeviceScreen.Main

    val navigateTo: (DeviceScreen) -> Unit = { screen ->
        screenStack = screenStack + screen
    }
    val navigateBack: () -> Unit = {
        if (screenStack.size > 1) screenStack = screenStack.dropLast(1)
    }

    when (currentScreen) {
        is DeviceScreen.Main -> MainDeviceScreen(
            deviceName = deviceName,
            deviceAddress = deviceAddress,
            batteryLevel = batteryLevel,
            ble = ble,
            onDisconnect = onDisconnect,
            onNavigate = navigateTo,
        )
        is DeviceScreen.Status -> StatusScreen(
            deviceName, batteryLevel, batteryCharging,
            boxBatteryLevel, boxBatteryCharging,
            serialNumber, firmwareVersion, hardwareVersion, softwareVersion,
            ble, navigateBack,
        )
        is DeviceScreen.Notification -> NotificationScreen(ble, navigateBack)
        is DeviceScreen.Lyrics      -> LyricsScreen(ble, navigateBack)
        is DeviceScreen.GifTextSample -> GifTextSampleScreen(ble, gifTextStatus, gifTextStatusVersion, navigateBack)
        is DeviceScreen.GifText   -> GifTextScreen(ble, gifTextStatus, gifTextStatusVersion, navigateBack)
        is DeviceScreen.ImageTransfer -> ImageTransferScreen(ble, navigateBack)
        is DeviceScreen.TouchEvent  -> TouchEventScreen(lastTouchEvent, navigateBack)
        is DeviceScreen.ScreenMode  -> ScreenModeScreen(ble, navigateBack)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MainDeviceScreen(
    deviceName: String?,
    deviceAddress: String?,
    batteryLevel: Int,
    ble: BleManager,
    onDisconnect: () -> Unit,
    onNavigate: (DeviceScreen) -> Unit,
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(deviceName ?: "Unknown", style = MaterialTheme.typography.titleMedium)
                        if (!deviceAddress.isNullOrEmpty()) {
                            Text(
                                deviceAddress,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                },
                actions = {
                    TextButton(
                        onClick = onDisconnect,
                        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                    ) { Text("Disconnect") }
                },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(padding)
                .padding(horizontal = 16.dp)
        ) {
            Spacer(modifier = Modifier.height(8.dp))
            Text("Features", style = MaterialTheme.typography.titleSmall)
            Spacer(modifier = Modifier.height(8.dp))

            featureMenuItems.forEach { (label, screen) ->
                Button(
                    onClick = { onNavigate(screen) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 3.dp)
                ) {
                    Text(label)
                }
            }

            Button(
                onClick = { ble.writeCmd(Guide01Protocol.pageSwitchToTime()) },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 3.dp)
            ) {
                Text("Switch Time Page")
            }
        }
    }
}
