package com.happylifecreators.guide01bledemo

import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothGatt
import android.bluetooth.BluetoothGattCallback
import android.bluetooth.BluetoothGattCharacteristic
import android.bluetooth.BluetoothGattDescriptor
import android.bluetooth.BluetoothProfile
import android.bluetooth.le.BluetoothLeScanner
import android.bluetooth.le.ScanCallback
import android.bluetooth.le.ScanFilter
import android.bluetooth.le.ScanResult
import android.bluetooth.le.ScanSettings
import android.content.Context
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.ParcelUuid
import android.util.Log
import com.happylifecreators.guide01sdk.Guide01Protocol
import java.util.UUID

class BleManager(private val context: Context, private val callback: Callback) {

    interface Callback {
        fun onScanResult(device: BluetoothDevice, rssi: Int, name: String)
        fun onConnected()
        fun onDisconnected()
        fun onBatteryLevel(level: Int, isCharging: Boolean)
        fun onBoxBatteryLevel(level: Int, isCharging: Boolean)
        fun onTouchEvent(pageId: Int, touchEvent: Int)
        fun onSerialNumber(value: String)
        fun onFirmwareVersion(value: String)
        fun onHardwareVersion(value: String)
        fun onSoftwareVersion(value: String)
        fun onLog(message: String)
        fun onDataReceived(charUUID: UUID, data: ByteArray)
        fun onGifTextResponse(message: String)
        fun onError(message: String)
    }

    companion object {
        private const val TAG = "[BleManager]"
        private val CCCD_UUID = UUID.fromString("00002902-0000-1000-8000-00805f9b34fb")

        private val SERVICE_UUID          = UUID.fromString(Guide01Protocol.getBleServiceUuid())
        private val MSG_NOTIFY_UUID       = UUID.fromString(Guide01Protocol.getBleMsgNotifyChar())
        private val FILE_UUID             = UUID.fromString(Guide01Protocol.getBleFileChar())
        private val WEATHER_UUID          = UUID.fromString(Guide01Protocol.getBleWeatherChar())
        private val LYRIC_UUID            = UUID.fromString(Guide01Protocol.getBleLyricChar())
        private val CMD_UUID              = UUID.fromString("c1329ce5-b463-31a5-8b78-bd220c1480cd")
        private val GIF_TEXT_DISPLAY_UUID = UUID.fromString(Guide01Protocol.getBleGifTextDisplayChar())
        private val BRIGHTNESS_UUID       = UUID.fromString(Guide01Protocol.getBleBrightnessChar())
        private val BATTERY_LEVEL_UUID    = UUID.fromString(Guide01Protocol.getBleBatteryLevelChar())
        private val BOX_BATTERY_UUID      = UUID.fromString(Guide01Protocol.getBleBoxBatteryChar())
        private val SLEEP_TIME_UUID       = UUID.fromString(Guide01Protocol.getBleSleepTimeChar())

        private val SETTINGS_SERVICE_UUID = UUID.fromString(Guide01Protocol.getBleSettingsServiceUuid())
        private val SETTINGS_TIME_UUID    = UUID.fromString(Guide01Protocol.getBleSettingsTimeChar())

        private val DEVICE_INFO_SERVICE_UUID = UUID.fromString("0000180a-0000-1000-8000-00805f9b34fb")
        private fun shortToFullUuid(short: String) = "0000${short.lowercase()}-0000-1000-8000-00805f9b34fb"
        private val SERIAL_NUMBER_UUID       = UUID.fromString(shortToFullUuid(Guide01Protocol.getBleSerialNumberUuid()))
        private val FIRMWARE_REVISION_UUID   = UUID.fromString(shortToFullUuid(Guide01Protocol.getBleFirmwareRevisionUuid()))
        private val HARDWARE_REVISION_UUID   = UUID.fromString(shortToFullUuid(Guide01Protocol.getBleHardwareRevisionUuid()))
        private val SOFTWARE_REVISION_UUID   = UUID.fromString(shortToFullUuid(Guide01Protocol.getBleSoftwareRevisionUuid()))
    }

    private val mainHandler = Handler(Looper.getMainLooper())
    private var gatt: BluetoothGatt? = null
    private var scanner: BluetoothLeScanner? = null
    private var scanCallback: ScanCallback? = null

    var mtu: Int = 512
        private set

    private var msgNotifyChar: BluetoothGattCharacteristic? = null
    private var fileChar: BluetoothGattCharacteristic? = null
    private var weatherChar: BluetoothGattCharacteristic? = null
    private var lyricChar: BluetoothGattCharacteristic? = null
    private var cmdChar: BluetoothGattCharacteristic? = null
    private var gifTextDisplayChar: BluetoothGattCharacteristic? = null
    private var brightnessChar: BluetoothGattCharacteristic? = null
    private var batteryLevelChar: BluetoothGattCharacteristic? = null
    private var boxBatteryChar: BluetoothGattCharacteristic? = null
    private var sleepTimeChar: BluetoothGattCharacteristic? = null
    private var settingsTimeChar: BluetoothGattCharacteristic? = null
    private var serialNumberChar: BluetoothGattCharacteristic? = null
    private var firmwareRevisionChar: BluetoothGattCharacteristic? = null
    private var hardwareRevisionChar: BluetoothGattCharacteristic? = null
    private var softwareRevisionChar: BluetoothGattCharacteristic? = null

    private val descriptorQueue = ArrayDeque<Pair<BluetoothGattDescriptor, ByteArray>>()
    private var isWritingDescriptor = false

    fun startScan(scanner: BluetoothLeScanner) {
        this.scanner = scanner
        val cb = object : ScanCallback() {
            override fun onScanResult(callbackType: Int, result: ScanResult) {
                val name = result.scanRecord?.deviceName ?: ""
                mainHandler.post { callback.onScanResult(result.device, result.rssi, name) }
            }
            override fun onScanFailed(errorCode: Int) {
                mainHandler.post { callback.onError("Scan failed: $errorCode") }
            }
        }
        scanCallback = cb
        val settings = ScanSettings.Builder().setScanMode(ScanSettings.SCAN_MODE_LOW_LATENCY).build()

        val filters = try {
            val mfgId = Guide01Protocol.getScanFilterManufacturerId()
            val mfgData = Guide01Protocol.getScanFilterData()
            if (mfgData != null) {
                listOf(
                    ScanFilter.Builder()
                        .setManufacturerData(mfgId, mfgData)
                        .build()
                )
            } else null
        } catch (e: Exception) {
            log("scan filter error: ${e.message}")
            null
        }

        scanner.startScan(filters, settings, cb)
        log("scan started")
    }

    fun stopScan() {
        scanCallback?.let { scanner?.stopScan(it) }
        scanCallback = null
    }

    fun connect(device: BluetoothDevice) {
        gatt = device.connectGatt(context, false, gattCallback, BluetoothDevice.TRANSPORT_LE)
    }

    fun disconnect() {
        gatt?.disconnect()
        gatt?.close()
        gatt = null
        clearCharacteristics()
        mainHandler.post { callback.onDisconnected() }
    }

    fun writeMsg(data: ByteArray): Boolean = writeToChar(msgNotifyChar, data)
    fun writeFile(data: ByteArray): Boolean = writeToChar(fileChar, data)
    fun writeWeather(data: ByteArray): Boolean = writeToChar(weatherChar, data)
    fun writeLyric(data: ByteArray): Boolean = writeToChar(lyricChar, data)
    fun writeCmd(data: ByteArray): Boolean = writeToChar(cmdChar, data)
    fun writeGifTextDisplay(data: ByteArray): Boolean = writeToChar(gifTextDisplayChar, data)
    fun writeBrightness(data: ByteArray): Boolean = writeToChar(brightnessChar, data)
    fun writeSleepTime(data: ByteArray): Boolean = writeToChar(sleepTimeChar, data)
    fun writeSettingsTime(data: ByteArray): Boolean = writeToChar(settingsTimeChar, data)

    fun readBattery() {
        val g = gatt ?: run { log("readBattery: gatt is null"); return }
        val ch = batteryLevelChar ?: run { log("readBattery: batteryLevelChar is null"); return }
        val ok = g.readCharacteristic(ch)
        log("readBattery: initiated=$ok")
    }

    fun readBoxBattery() {
        val g = gatt ?: run { log("readBoxBattery: gatt is null"); return }
        val ch = boxBatteryChar ?: run { log("readBoxBattery: boxBatteryChar is null"); return }
        val ok = g.readCharacteristic(ch)
        log("readBoxBattery: initiated=$ok")
    }

    fun readDeviceInfo() {
        val g = gatt ?: run { log("readDeviceInfo: gatt is null"); return }
        serialNumberChar?.let { g.readCharacteristic(it) } ?: log("readDeviceInfo: serialNumberChar is null")
    }

    private fun readNextDeviceInfo(afterUuid: UUID) {
        val g = gatt ?: return
        when (afterUuid) {
            SERIAL_NUMBER_UUID     -> firmwareRevisionChar?.let { g.readCharacteristic(it) }
            FIRMWARE_REVISION_UUID -> hardwareRevisionChar?.let { g.readCharacteristic(it) }
            HARDWARE_REVISION_UUID -> softwareRevisionChar?.let { g.readCharacteristic(it) }
            else -> {}
        }
    }

    private fun writeToChar(ch: BluetoothGattCharacteristic?, data: ByteArray): Boolean {
        val g = gatt ?: run { log("write: gatt is null"); return false }
        val c = ch ?: run { log("write: char is null"); return false }
        val writeType = if (c.properties and BluetoothGattCharacteristic.PROPERTY_WRITE_NO_RESPONSE != 0)
            BluetoothGattCharacteristic.WRITE_TYPE_NO_RESPONSE
        else
            BluetoothGattCharacteristic.WRITE_TYPE_DEFAULT
        val ok = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            g.writeCharacteristic(c, data, writeType) == BluetoothGatt.GATT_SUCCESS
        } else {
            @Suppress("DEPRECATION")
            c.writeType = writeType
            @Suppress("DEPRECATION")
            c.value = data
            @Suppress("DEPRECATION")
            g.writeCharacteristic(c)
        }
        val hex = data.joinToString("") { "%02x".format(it) }
        log("write: uuid=${c.uuid} len=${data.size} type=$writeType ok=$ok hex=$hex")
        return ok
    }

    private fun enableNotify(g: BluetoothGatt, ch: BluetoothGattCharacteristic) {
        g.setCharacteristicNotification(ch, true)
        ch.getDescriptor(CCCD_UUID)?.let { desc ->
            queueDescriptorWrite(g, desc, BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE)
        }
    }

    private fun queueDescriptorWrite(g: BluetoothGatt, desc: BluetoothGattDescriptor, value: ByteArray) {
        descriptorQueue.addLast(desc to value)
        if (!isWritingDescriptor) processDescriptorQueue(g)
    }

    private fun processDescriptorQueue(g: BluetoothGatt) {
        val (desc, value) = descriptorQueue.removeFirstOrNull() ?: run {
            isWritingDescriptor = false
            return
        }
        isWritingDescriptor = true
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            g.writeDescriptor(desc, value)
        } else {
            @Suppress("DEPRECATION")
            desc.value = value
            @Suppress("DEPRECATION")
            g.writeDescriptor(desc)
        }
    }

    private fun clearCharacteristics() {
        msgNotifyChar = null; fileChar = null; weatherChar = null
        lyricChar = null; cmdChar = null; gifTextDisplayChar = null; brightnessChar = null
        batteryLevelChar = null; boxBatteryChar = null
        sleepTimeChar = null; settingsTimeChar = null
        serialNumberChar = null; firmwareRevisionChar = null
        hardwareRevisionChar = null; softwareRevisionChar = null
        descriptorQueue.clear()
        isWritingDescriptor = false
    }

    private fun log(msg: String) {
        Log.d(TAG, msg)
        mainHandler.post { callback.onLog(msg) }
    }

    private val cmdGifUpload = Guide01Protocol.getGifTextCmdGifUploadStart()
    private val cmdGifStatus = Guide01Protocol.getGifTextCmdGifStatusQuery()
    private val cmdImageUpload = Guide01Protocol.getGifTextCmdImageUploadStart()
    private val cmdImageStatus = Guide01Protocol.getGifTextCmdImageStatusQuery()

    private fun handleGifTextResponse(data: ByteArray) {
        if (data.isEmpty()) return
        val cmd = data[0].toInt() and 0xFF
        val msg = when (cmd) {
            cmdGifUpload, cmdImageUpload -> {
                val label = if (cmd == cmdGifUpload) "GIF" else "Image"
                val result = Guide01Protocol.gifTextParseUploadResponse(data)
                if (result == 0) "$label upload: OK" else "$label upload: error ($result)"
            }
            cmdGifStatus, cmdImageStatus -> {
                val label = if (cmd == cmdGifStatus) "GIFs" else "Images"
                // 0x33 単一照会レスポンス (11 bytes) と全照会レスポンスを判別
                val rows: Array<IntArray>? = if (cmd == cmdGifStatus && data.size == 11) {
                    val row = Guide01Protocol.gifTextParseSingleGifStatusResponse(data)
                    if (row != null) arrayOf(row) else null
                } else {
                    Guide01Protocol.gifTextParseStatusResponse(data)
                }
                if (rows != null) {
                    buildString {
                        append("$label: ${rows.size} registered")
                        for (i in rows.indices) {
                            val row = rows[i]
                            val hash = "%02x%02x%02x%02x".format(row[3], row[4], row[5], row[6])
                            append("\n  [$i] id=${row[0]} status=${row[1]} size=${row[2]} hash=$hash")
                        }
                        val hex = data.joinToString(" ") { "%02x".format(it) }
                        append("\n  raw: $hex")
                    }
                } else null
            }
            else -> null
        }
        if (msg != null) {
            log("[gifText] $msg")
            mainHandler.post { callback.onGifTextResponse(msg) }
        }
    }

    private val gattCallback = object : BluetoothGattCallback() {
        override fun onConnectionStateChange(g: BluetoothGatt, status: Int, newState: Int) {
            when (newState) {
                BluetoothProfile.STATE_CONNECTED -> {
                    log("connected, requesting MTU 512")
                    g.requestMtu(512)
                }
                BluetoothProfile.STATE_DISCONNECTED -> {
                    log("disconnected")
                    gatt?.close(); gatt = null
                    clearCharacteristics()
                    mainHandler.post { callback.onDisconnected() }
                }
            }
        }

        override fun onMtuChanged(g: BluetoothGatt, newMtu: Int, status: Int) {
            log("MTU changed: $newMtu (status=$status)")
            this@BleManager.mtu = newMtu
            log("discovering services")
            g.discoverServices()
        }

        override fun onServicesDiscovered(g: BluetoothGatt, status: Int) {
            if (status != BluetoothGatt.GATT_SUCCESS) {
                mainHandler.post { callback.onError("Service discovery failed: $status") }
                return
            }

            for (svc in g.services) {
                log("service: ${svc.uuid}")
                for (ch in svc.characteristics) {
                    log("  char: ${ch.uuid} props=0x${ch.properties.toString(16)}")
                    when (ch.uuid) {
                        MSG_NOTIFY_UUID    -> msgNotifyChar = ch
                        FILE_UUID          -> {
                            fileChar = ch
                            val props = ch.properties
                            if (props and BluetoothGattCharacteristic.PROPERTY_NOTIFY != 0 ||
                                props and BluetoothGattCharacteristic.PROPERTY_INDICATE != 0) {
                                enableNotify(g, ch)
                            }
                        }
                        WEATHER_UUID       -> weatherChar = ch
                        LYRIC_UUID         -> lyricChar = ch
                        CMD_UUID           -> {
                            cmdChar = ch
                            val props = ch.properties
                            if (props and BluetoothGattCharacteristic.PROPERTY_NOTIFY != 0 ||
                                props and BluetoothGattCharacteristic.PROPERTY_INDICATE != 0) {
                                enableNotify(g, ch)
                            }
                        }
                        GIF_TEXT_DISPLAY_UUID -> gifTextDisplayChar = ch
                        BRIGHTNESS_UUID    -> brightnessChar = ch
                        BATTERY_LEVEL_UUID -> batteryLevelChar = ch
                        BOX_BATTERY_UUID   -> boxBatteryChar = ch
                        SLEEP_TIME_UUID    -> sleepTimeChar = ch
                        SETTINGS_TIME_UUID    -> settingsTimeChar = ch
                        SERIAL_NUMBER_UUID    -> serialNumberChar = ch
                        FIRMWARE_REVISION_UUID -> firmwareRevisionChar = ch
                        HARDWARE_REVISION_UUID -> hardwareRevisionChar = ch
                        SOFTWARE_REVISION_UUID -> softwareRevisionChar = ch
                    }
                }
            }

            log(buildString {
                append("Ready")
                append(" msg:${msgNotifyChar != null}")
                append(" file:${fileChar != null}")
                append(" weather:${weatherChar != null}")
                append(" lyric:${lyricChar != null}")
                append(" cmd:${cmdChar != null}")
                append(" gifTextDisplay:${gifTextDisplayChar != null}")
                append(" brightness:${brightnessChar != null}")
                append(" battery:${batteryLevelChar != null}")
                append(" boxBattery:${boxBatteryChar != null}")
                append(" sleepTime:${sleepTimeChar != null}")
                append(" settingsTime:${settingsTimeChar != null}")
            })

            mainHandler.post { callback.onConnected() }
        }

        override fun onCharacteristicRead(g: BluetoothGatt, ch: BluetoothGattCharacteristic, value: ByteArray, status: Int) {
            if (status != BluetoothGatt.GATT_SUCCESS) return
            handleCharacteristicValue(ch.uuid, value)
        }

        override fun onCharacteristicChanged(g: BluetoothGatt, ch: BluetoothGattCharacteristic, value: ByteArray) {
            handleCharacteristicValue(ch.uuid, value)
        }

        @Suppress("DEPRECATION", "OVERRIDE_DEPRECATION")
        override fun onCharacteristicRead(g: BluetoothGatt, ch: BluetoothGattCharacteristic, status: Int) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) return
            if (status != BluetoothGatt.GATT_SUCCESS) return
            val data = ch.value ?: return
            handleCharacteristicValue(ch.uuid, data)
        }

        @Suppress("DEPRECATION", "OVERRIDE_DEPRECATION")
        override fun onCharacteristicChanged(g: BluetoothGatt, ch: BluetoothGattCharacteristic) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) return
            val data = ch.value ?: return
            handleCharacteristicValue(ch.uuid, data)
        }

        override fun onDescriptorWrite(g: BluetoothGatt, descriptor: BluetoothGattDescriptor, status: Int) {
            processDescriptorQueue(g)
        }

        private fun handleCharacteristicValue(uuid: UUID, data: ByteArray) {
            log("charValue uuid=$uuid len=${data.size} hex=${data.joinToString("") { "%02x".format(it) }}")
            when (uuid) {
                BATTERY_LEVEL_UUID -> {
                    val result = Guide01Protocol.parseBatteryResponse(data)
                    log("parseBatteryResponse: ${result?.contentToString()}")
                    if (result != null && result.size >= 2) {
                        mainHandler.post { callback.onBatteryLevel(result[0], result[1] != 0) }
                    }
                }
                BOX_BATTERY_UUID -> {
                    val result = Guide01Protocol.parseBatteryResponse(data)
                    log("parseBoxBattery: ${result?.contentToString()}")
                    if (result != null && result.size >= 2) {
                        mainHandler.post { callback.onBoxBatteryLevel(result[0], result[1] != 0) }
                    }
                }
                FILE_UUID -> {
                    handleGifTextResponse(data)
                }
                CMD_UUID -> {
                    val result = Guide01Protocol.parseTouchEvent(data)
                    log("parseTouchEvent: ${result?.contentToString()}")
                    if (result != null && result.size >= 2) {
                        mainHandler.post { callback.onTouchEvent(result[0], result[1]) }
                    }
                    handleGifTextResponse(data)
                }
                SERIAL_NUMBER_UUID -> {
                    val value = String(data, Charsets.UTF_8)
                    log("[deviceInfo] serial=$value")
                    mainHandler.post { callback.onSerialNumber(value) }
                    readNextDeviceInfo(SERIAL_NUMBER_UUID)
                }
                FIRMWARE_REVISION_UUID -> {
                    val value = String(data, Charsets.UTF_8)
                    log("[deviceInfo] firmware=$value")
                    mainHandler.post { callback.onFirmwareVersion(value) }
                    readNextDeviceInfo(FIRMWARE_REVISION_UUID)
                }
                HARDWARE_REVISION_UUID -> {
                    val value = String(data, Charsets.UTF_8)
                    log("[deviceInfo] hardware=$value")
                    mainHandler.post { callback.onHardwareVersion(value) }
                    readNextDeviceInfo(HARDWARE_REVISION_UUID)
                }
                SOFTWARE_REVISION_UUID -> {
                    val value = String(data, Charsets.UTF_8)
                    log("[deviceInfo] software=$value")
                    mainHandler.post { callback.onSoftwareVersion(value) }
                }
                else -> {
                    mainHandler.post { callback.onDataReceived(uuid, data) }
                }
            }
        }
    }
}
