package com.happylifecreators.guide01bledemo

import android.Manifest
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import java.util.UUID
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color

data class DeviceItem(
    val device: BluetoothDevice,
    val name: String,
    val rssi: Int,
)

sealed class BleConnState {
    object Disconnected : BleConnState()
    object Connecting : BleConnState()
    object Connected : BleConnState()
}

data class TouchEventData(val pageId: Int, val touchEvent: Int)

class MainActivity : ComponentActivity(), BleManager.Callback {

    companion object {
        private const val TAG = "[MainActivity]"
    }

    private lateinit var ble: BleManager
    private lateinit var bluetoothAdapter: BluetoothAdapter

    private var devices by mutableStateOf<List<DeviceItem>>(emptyList())
    private var connState by mutableStateOf<BleConnState>(BleConnState.Disconnected)
    private var connectedDevice by mutableStateOf<DeviceItem?>(null)
    private var batteryLevel by mutableStateOf(-1)
    private var batteryCharging by mutableStateOf(false)
    private var boxBatteryLevel by mutableStateOf(-1)
    private var boxBatteryCharging by mutableStateOf(false)
    private var lastTouchEvent by mutableStateOf<TouchEventData?>(null)
    private var serialNumber by mutableStateOf("")
    private var firmwareVersion by mutableStateOf("")
    private var hardwareVersion by mutableStateOf("")
    private var softwareVersion by mutableStateOf("")
    private var logs by mutableStateOf<List<String>>(emptyList())
    var gifTextStatus by mutableStateOf("")
    var gifTextStatusVersion by mutableStateOf(0)
    private var pendingDevice: DeviceItem? = null

    private val requestPermissions = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { granted ->
        if (!granted.values.all { it }) {
            Toast.makeText(this, "BLE permissions required", Toast.LENGTH_LONG).show()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        ble = BleManager(this, this)
        val btManager = getSystemService(Context.BLUETOOTH_SERVICE) as BluetoothManager
        bluetoothAdapter = btManager.adapter

        requestBluetoothPermissions()

        setContent {
            MaterialTheme {
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    when (connState) {
                        is BleConnState.Connected -> {
                            ConnectedDeviceScreen(
                                deviceName = connectedDevice?.name,
                                deviceAddress = connectedDevice?.device?.address,
                                ble = ble,
                                batteryLevel = batteryLevel,
                                batteryCharging = batteryCharging,
                                boxBatteryLevel = boxBatteryLevel,
                                boxBatteryCharging = boxBatteryCharging,
                                serialNumber = serialNumber,
                                firmwareVersion = firmwareVersion,
                                hardwareVersion = hardwareVersion,
                                softwareVersion = softwareVersion,
                                lastTouchEvent = lastTouchEvent,
                                gifTextStatus = gifTextStatus,
                                gifTextStatusVersion = gifTextStatusVersion,
                                onDisconnect = { ble.disconnect() },
                            )
                        }
                        else -> {
                            ScanScreen(
                                innerPadding = innerPadding,
                                devices = devices,
                                connState = connState,
                                logs = logs,
                                onScan = {
                                    devices = emptyList()
                                    logs = emptyList()
                                    ble.startScan(bluetoothAdapter.bluetoothLeScanner)
                                },
                                onStop = { ble.stopScan() },
                                onConnect = { item ->
                                    pendingDevice = item
                                    connState = BleConnState.Connecting
                                    ble.connect(item.device)
                                },
                                onClearLogs = { logs = emptyList() },
                            )
                        }
                    }
                }
            }
        }
    }

    override fun onScanResult(device: BluetoothDevice, rssi: Int, name: String) {
        val displayName = name.ifEmpty { device.address }
        val existing = devices.indexOfFirst { it.device.address == device.address }
        devices = if (existing >= 0) {
            devices.toMutableList().also { it[existing] = DeviceItem(device, displayName, rssi) }
        } else {
            devices + DeviceItem(device, displayName, rssi)
        }
    }

    override fun onConnected() {
        connectedDevice = pendingDevice
        connState = BleConnState.Connected
    }

    override fun onDisconnected() {
        connState = BleConnState.Disconnected
        connectedDevice = null
        batteryLevel = -1
        batteryCharging = false
        boxBatteryLevel = -1
        boxBatteryCharging = false
        lastTouchEvent = null
        serialNumber = ""
        firmwareVersion = ""
        hardwareVersion = ""
        softwareVersion = ""
        logs = emptyList()
        pendingDevice = null
    }

    override fun onBatteryLevel(level: Int, isCharging: Boolean) {
        batteryLevel = level
        batteryCharging = isCharging
    }

    override fun onBoxBatteryLevel(level: Int, isCharging: Boolean) {
        boxBatteryLevel = level
        boxBatteryCharging = isCharging
    }

    override fun onTouchEvent(pageId: Int, touchEvent: Int) {
        lastTouchEvent = TouchEventData(pageId, touchEvent)
    }

    override fun onSerialNumber(value: String) { serialNumber = value }
    override fun onFirmwareVersion(value: String) { firmwareVersion = value }
    override fun onHardwareVersion(value: String) { hardwareVersion = value }
    override fun onSoftwareVersion(value: String) { softwareVersion = value }

    override fun onLog(message: String) {
        val time = java.text.SimpleDateFormat("HH:mm:ss.SSS", java.util.Locale.getDefault()).format(java.util.Date())
        logs = (logs + "[$time] $message").takeLast(200)
    }

    override fun onGifTextResponse(message: String) { gifTextStatus = message; gifTextStatusVersion++ }

    override fun onDataReceived(charUUID: UUID, data: ByteArray) {}

    override fun onError(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
        connState = BleConnState.Disconnected
    }

    override fun onDestroy() {
        super.onDestroy()
        ble.stopScan()
        ble.disconnect()
    }

    private fun requestBluetoothPermissions() {
        val permissions = mutableListOf<String>()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            permissions.add(Manifest.permission.BLUETOOTH_SCAN)
            permissions.add(Manifest.permission.BLUETOOTH_CONNECT)
        }
        permissions.add(Manifest.permission.ACCESS_FINE_LOCATION)
        val allGranted = permissions.all {
            ContextCompat.checkSelfPermission(this, it) == PackageManager.PERMISSION_GRANTED
        }
        if (!allGranted) requestPermissions.launch(permissions.toTypedArray())
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScanScreen(
    innerPadding: PaddingValues,
    devices: List<DeviceItem>,
    connState: BleConnState,
    logs: List<String>,
    onScan: () -> Unit,
    onStop: () -> Unit,
    onConnect: (DeviceItem) -> Unit,
    onClearLogs: () -> Unit,
) {
    val isScanning = connState is BleConnState.Disconnected && (devices.isNotEmpty() || logs.isNotEmpty())

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        val (statusColor, statusText) = when (connState) {
                            is BleConnState.Connected -> Color(0xFF4CAF50) to "Connected"
                            is BleConnState.Connecting -> Color(0xFFFF9800) to "Connecting..."
                            is BleConnState.Disconnected -> if (isScanning) {
                                Color(0xFF2196F3) to "Scanning"
                            } else {
                                Color.Gray to "Idle"
                            }
                        }
                        Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(statusColor))
                        Text(statusText, style = MaterialTheme.typography.bodySmall)
                    }
                },
                actions = {
                    TextButton(onClick = if (isScanning) onStop else onScan) {
                        Text(if (isScanning) "Stop" else "Scan")
                    }
                },
            )
        },
    ) { scaffoldPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(scaffoldPadding)
                .padding(horizontal = 16.dp)
        ) {
            if (connState is BleConnState.Connecting) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp))
            }

            Text("Devices (${devices.size})", style = MaterialTheme.typography.titleSmall)
            Spacer(modifier = Modifier.height(8.dp))

            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                items(devices) { item ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onConnect(item) },
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(item.name, style = MaterialTheme.typography.bodyLarge)
                                Text(
                                    item.device.address,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Text(
                                    "${item.rssi} dBm",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }

            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Log", style = MaterialTheme.typography.titleSmall)
                TextButton(onClick = onClearLogs, enabled = logs.isNotEmpty()) { Text("Clear") }
            }
            val logListState = rememberLazyListState()
            LaunchedEffect(logs.size) {
                if (logs.isNotEmpty()) logListState.animateScrollToItem(logs.size - 1)
            }
            LazyColumn(
                state = logListState,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(120.dp)
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)),
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
            ) {
                items(logs) { log ->
                    Text(
                        log,
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                    )
                }
            }
        }
    }
}
