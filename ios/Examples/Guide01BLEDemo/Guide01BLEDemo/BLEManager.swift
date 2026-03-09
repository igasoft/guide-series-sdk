import CoreBluetooth
import Combine

public enum BLEState: Equatable {
    case idle, scanning, connecting, connected
}

public class BLEManager: NSObject, ObservableObject {
    @Published public var devices: [CBPeripheral] = []
    @Published public var rssiMap: [UUID: Int] = [:]
    @Published public var state: BLEState = .idle
    @Published public var batteryLevel: Int = -1
    @Published public var batteryCharging: Bool = false
    @Published public var boxBatteryLevel: Int = -1
    @Published public var boxBatteryCharging: Bool = false
    @Published public var statusMessage: String = "Ready"
    @Published public var logs: [String] = []
    @Published public var lastTouchEvent: Guide01TouchEvent? = nil
    @Published public var gifTextStatus: String = ""
    @Published public var negotiatedMTU: Int = 512
    @Published public var serialNumber: String = ""
    @Published public var firmwareVersion: String = ""
    @Published public var hardwareVersion: String = ""
    @Published public var softwareVersion: String = ""

    public var isConnected: Bool { state == .connected }

    private static let dateFormatter: DateFormatter = {
        let f = DateFormatter()
        f.dateFormat = "HH:mm:ss.SSS"
        return f
    }()

    public func addLog(_ message: String) {
        let time = Self.dateFormatter.string(from: Date())
        let entry = "[\(time)] \(message)"
        print("[ble] \(entry)")
        logs.append(entry)
        if logs.count > 200 { logs.removeFirst() }
    }

    private(set) public var connectedPeripheral: CBPeripheral?
    private var central: CBCentralManager!

    private var msgNotifyChar: CBCharacteristic?
    private var fileChar: CBCharacteristic?
    private var weatherChar: CBCharacteristic?
    private var lyricChar: CBCharacteristic?
    private var cmdChar: CBCharacteristic?
    private var gifTextDisplayChar: CBCharacteristic?
    private var brightnessChar: CBCharacteristic?
    private var batteryChar: CBCharacteristic?
    private var boxBatteryChar: CBCharacteristic?
    private var sleepTimeChar: CBCharacteristic?
    private var settingsTimeChar: CBCharacteristic?
    private var serialNumberChar: CBCharacteristic?
    private var firmwareRevisionChar: CBCharacteristic?
    private var hardwareRevisionChar: CBCharacteristic?
    private var softwareRevisionChar: CBCharacteristic?

    private let serviceUUID         = CBUUID(string: Guide01UUIDs.service)
    private let settingsServiceUUID = CBUUID(string: Guide01UUIDs.settingsService)
    private let msgNotifyUUID       = CBUUID(string: Guide01UUIDs.msgNotify)
    private let fileUUID            = CBUUID(string: Guide01UUIDs.file)
    private let weatherUUID         = CBUUID(string: Guide01UUIDs.weather)
    private let lyricUUID           = CBUUID(string: Guide01UUIDs.lyric)
    private let cmdUUID             = CBUUID(string: "c1329ce5-b463-31a5-8b78-bd220c1480cd")
    private let gifTextDisplayUUID  = CBUUID(string: Guide01UUIDs.gifTextDisplay)
    private let brightnessUUID      = CBUUID(string: Guide01UUIDs.brightness)
    private let batteryUUID         = CBUUID(string: Guide01UUIDs.batteryLevel)
    private let boxBatteryUUID      = CBUUID(string: Guide01UUIDs.boxBattery)
    private let sleepTimeUUID       = CBUUID(string: Guide01UUIDs.sleepTime)
    private let settingsTimeUUID    = CBUUID(string: Guide01UUIDs.settingsTime)

    private let deviceInfoServiceUUID = CBUUID(string: "180A")
    private let serialNumberUUID      = CBUUID(string: Guide01UUIDs.serialNumber)
    private let firmwareRevisionUUID  = CBUUID(string: Guide01UUIDs.firmwareRevision)
    private let hardwareRevisionUUID  = CBUUID(string: Guide01UUIDs.hardwareRevision)
    private let softwareRevisionUUID  = CBUUID(string: Guide01UUIDs.softwareRevision)

    public override init() {
        super.init()
        central = CBCentralManager(delegate: self, queue: .main)
    }

    public func startScan() {
        guard central.state == .poweredOn else {
            statusMessage = "Bluetooth not available"
            return
        }
        devices.removeAll()
        rssiMap.removeAll()
        logs.removeAll()
        state = .scanning
        statusMessage = "Scanning..."
        addLog("Scan started")

        let paired = central.retrieveConnectedPeripherals(withServices: [serviceUUID])
        for p in paired {
            if !devices.contains(where: { $0.identifier == p.identifier }) {
                devices.append(p)
                rssiMap[p.identifier] = -30
                addLog("PAIRED \(p.name ?? "(no name)")")
            }
        }

        central.scanForPeripherals(withServices: nil,
            options: [CBCentralManagerScanOptionAllowDuplicatesKey: false]
        )
    }

    public func stopScan() {
        central.stopScan()
        if state == .scanning {
            state = .idle
            statusMessage = "Stopped"
            addLog("Scan stopped (\(devices.count) device(s) found)")
        }
    }

    public func connect(_ peripheral: CBPeripheral) {
        stopScan()
        connectedPeripheral = peripheral
        peripheral.delegate = self
        state = .connecting
        statusMessage = "Connecting..."
        addLog("Connecting to \(peripheral.name ?? "Unknown")")
        central.connect(peripheral, options: nil)
    }

    public func disconnect() {
        guard let p = connectedPeripheral else { return }
        central.cancelPeripheralConnection(p)
    }

    public func readBattery() {
        guard let ch = batteryChar, let p = connectedPeripheral else { return }
        p.readValue(for: ch)
    }

    public func readBoxBattery() {
        guard let ch = boxBatteryChar, let p = connectedPeripheral else { return }
        p.readValue(for: ch)
    }

    public func readDeviceInfo() {
        guard let p = connectedPeripheral else { return }
        if let ch = serialNumberChar     { p.readValue(for: ch) }
        if let ch = firmwareRevisionChar { p.readValue(for: ch) }
        if let ch = hardwareRevisionChar { p.readValue(for: ch) }
        if let ch = softwareRevisionChar { p.readValue(for: ch) }
    }

    private func writeChar(_ data: Data, to char: CBCharacteristic?, label: String = "", forceWithResponse: Bool = false) {
        guard let ch = char else {
            if !label.isEmpty { addLog("[writeChar] \(label) char is nil, skipped") }
            return
        }
        guard let p = connectedPeripheral else { return }
        let type: CBCharacteristicWriteType
        if forceWithResponse {
            type = .withResponse
        } else {
            type = ch.properties.contains(.writeWithoutResponse) ? .withoutResponse : .withResponse
        }
        let hex = data.map { String(format: "%02x", $0) }.joined()
        addLog("[write] uuid=\(ch.uuid) len=\(data.count) type=\(type == .withoutResponse ? "noResp" : "withResp") hex=\(hex)")
        p.writeValue(data, for: ch, type: type)
    }

    public func writeMsg(_ data: Data)          { writeChar(data, to: msgNotifyChar) }
    public func writeFile(_ data: Data)         { writeChar(data, to: fileChar) }
    public func writeWeather(_ data: Data)      { writeChar(data, to: weatherChar) }
    public func writeLyric(_ data: Data)        { writeChar(data, to: lyricChar) }
    public func writeCmd(_ data: Data)          { writeChar(data, to: cmdChar) }
    public func writeGifTextDisplay(_ data: Data) { writeChar(data, to: gifTextDisplayChar) }
    public func writeBrightness(_ data: Data)   { writeChar(data, to: brightnessChar) }
    public func writeSleepTime(_ data: Data)    { writeChar(data, to: sleepTimeChar) }
    public func writeSettingsTime(_ data: Data) { writeChar(data, to: settingsTimeChar, label: "settingsTime") }

    private func handleGifTextResponse(_ data: Data) {
        guard !data.isEmpty else { return }
        let cmd = data[0]
        switch cmd {
        case Guide01GifText.cmdGifUploadStart, Guide01GifText.cmdImageUploadStart:
            let label = cmd == Guide01GifText.cmdGifUploadStart ? "GIF" : "Image"
            if let result = guide01ParseGifTextUploadResponse(data: data) {
                let msg = result == 0 ? "\(label) upload: OK" : "\(label) upload: error (\(result))"
                gifTextStatus = msg
                addLog("[gifText] \(msg)")
            }
        case Guide01GifText.cmdGifStatusQuery, Guide01GifText.cmdImageStatusQuery:
            let label = cmd == Guide01GifText.cmdGifStatusQuery ? "GIFs" : "Images"
            // 0x33 単一照会レスポンス (11 bytes) と全照会レスポンスを判別
            let items: [Guide01GifTextStatusItem]?
            if cmd == Guide01GifText.cmdGifStatusQuery && data.count == 11 {
                items = guide01ParseSingleGifStatusResponse(data: data).map { [$0] }
            } else {
                items = guide01ParseGifTextStatusResponse(data: data)
            }
            if let items = items {
                var info = "\(label): \(items.count) registered"
                for (i, item) in items.enumerated() {
                    let hash = item.md5Tail.map { String(format: "%02x", $0) }.joined()
                    info += "\n  [\(i)] id=\(item.id) status=\(item.status) size=\(item.fileSize) hash=\(hash)"
                }
                let hex = data.map { String(format: "%02x", $0) }.joined(separator: " ")
                info += "\n  raw: \(hex)"
                gifTextStatus = info
                addLog("[gifText] \(info)")
            }
        default:
            break
        }
    }
}

extension BLEManager: CBCentralManagerDelegate {
    public func centralManagerDidUpdateState(_ central: CBCentralManager) {
        switch central.state {
        case .poweredOn:  statusMessage = "Ready"
        case .poweredOff: statusMessage = "Bluetooth is off"
        default:          statusMessage = "Bluetooth unavailable"
        }
    }

    public func centralManager(_ central: CBCentralManager, didDiscover peripheral: CBPeripheral,
                                advertisementData: [String: Any], rssi RSSI: NSNumber) {
        let name = peripheral.name ?? ""
        let isNew = !devices.contains(where: { $0.identifier == peripheral.identifier })

        let filter = guide01GetScanFilter()
        let isGuide01: Bool
        if let mfgData = advertisementData[CBAdvertisementDataManufacturerDataKey] as? Data,
           mfgData.count >= 2 {
            let companyId = UInt16(mfgData[0]) | (UInt16(mfgData[1]) << 8)
            isGuide01 = companyId == filter.manufacturerId
        } else {
            isGuide01 = false
        }

        if isNew {
            addLog("\(isGuide01 ? "HIT" : "skip") \(name.isEmpty ? "(no name)" : name) RSSI:\(RSSI)")
        }

        guard isGuide01 else { return }

        if isNew { devices.append(peripheral) }
        rssiMap[peripheral.identifier] = RSSI.intValue
    }

    public func centralManager(_ central: CBCentralManager, didConnect peripheral: CBPeripheral) {
        statusMessage = "Discovering services..."
        addLog("Connected, discovering services...")
        peripheral.discoverServices([serviceUUID, settingsServiceUUID, deviceInfoServiceUUID])
    }

    public func centralManager(_ central: CBCentralManager, didFailToConnect peripheral: CBPeripheral, error: Error?) {
        state = .idle
        connectedPeripheral = nil
        statusMessage = "Connection failed"
        addLog("Connection failed: \(error?.localizedDescription ?? "unknown")")
    }

    public func centralManager(_ central: CBCentralManager, didDisconnectPeripheral peripheral: CBPeripheral, error: Error?) {
        state = .idle
        connectedPeripheral = nil
        clearCharacteristics()
        batteryLevel = -1
        batteryCharging = false
        boxBatteryLevel = -1
        boxBatteryCharging = false
        lastTouchEvent = nil
        serialNumber = ""
        firmwareVersion = ""
        hardwareVersion = ""
        softwareVersion = ""
        statusMessage = "Disconnected"
        addLog("Disconnected")
    }

    private func clearCharacteristics() {
        msgNotifyChar = nil; fileChar = nil; weatherChar = nil
        lyricChar = nil; cmdChar = nil; gifTextDisplayChar = nil; brightnessChar = nil
        batteryChar = nil; boxBatteryChar = nil; sleepTimeChar = nil; settingsTimeChar = nil
        serialNumberChar = nil; firmwareRevisionChar = nil
        hardwareRevisionChar = nil; softwareRevisionChar = nil
    }
}

extension BLEManager: CBPeripheralDelegate {
    public func peripheral(_ peripheral: CBPeripheral, didDiscoverServices error: Error?) {
        guard error == nil, let services = peripheral.services else {
            statusMessage = "Service discovery failed"
            return
        }
        for svc in services {
            peripheral.discoverCharacteristics(nil, for: svc)
        }
    }

    public func peripheral(_ peripheral: CBPeripheral,
                            didDiscoverCharacteristicsFor service: CBService,
                            error: Error?) {
        guard error == nil, let chars = service.characteristics else { return }

        for ch in chars {
            switch ch.uuid {
            case msgNotifyUUID:    msgNotifyChar = ch
            case fileUUID:
                fileChar = ch
                if ch.properties.contains(.notify) || ch.properties.contains(.indicate) {
                    peripheral.setNotifyValue(true, for: ch)
                }
            case weatherUUID:      weatherChar = ch
            case lyricUUID:        lyricChar = ch
            case cmdUUID:
                cmdChar = ch
                if ch.properties.contains(.notify) || ch.properties.contains(.indicate) {
                    peripheral.setNotifyValue(true, for: ch)
                }
            case gifTextDisplayUUID: gifTextDisplayChar = ch
            case brightnessUUID:   brightnessChar = ch
            case batteryUUID:      batteryChar = ch
            case boxBatteryUUID:   boxBatteryChar = ch
            case sleepTimeUUID:    sleepTimeChar = ch
            case settingsTimeUUID:       settingsTimeChar = ch
            case serialNumberUUID:      serialNumberChar = ch
            case firmwareRevisionUUID:  firmwareRevisionChar = ch
            case hardwareRevisionUUID:  hardwareRevisionChar = ch
            case softwareRevisionUUID:  softwareRevisionChar = ch
            default: break
            }
        }

        let allServicesDiscovered = peripheral.services?.allSatisfy { $0.characteristics != nil } ?? false
        guard allServicesDiscovered else { return }

        state = .connected
        statusMessage = "Connected"
        let mtuNoResp = peripheral.maximumWriteValueLength(for: .withoutResponse)
        let mtuWithResp = peripheral.maximumWriteValueLength(for: .withResponse)
        negotiatedMTU = mtuNoResp
        addLog("[mtu] noResp=\(mtuNoResp) withResp=\(mtuWithResp) negotiatedMTU=\(negotiatedMTU)")
        addLog("""
            Ready \
            msg:\(msgNotifyChar != nil) \
            file:\(fileChar != nil) \
            weather:\(weatherChar != nil) \
            lyric:\(lyricChar != nil) \
            cmd:\(cmdChar != nil) \
            gifTextDisplay:\(gifTextDisplayChar != nil) \
            brightness:\(brightnessChar != nil) \
            battery:\(batteryChar != nil) \
            sleepTime:\(sleepTimeChar != nil) \
            settingsTime:\(settingsTimeChar != nil)
            """)
    }

    public func peripheral(_ peripheral: CBPeripheral,
                            didUpdateValueFor characteristic: CBCharacteristic,
                            error: Error?) {
        guard let data = characteristic.value, !data.isEmpty else { return }

        switch characteristic.uuid {
        case batteryUUID:
            if let result = guide01ParseBatteryResponse(data) {
                batteryLevel = Int(result.level)
                batteryCharging = result.isCharging
            }
        case boxBatteryUUID:
            if let result = guide01ParseBatteryResponse(data) {
                boxBatteryLevel = Int(result.level)
                boxBatteryCharging = result.isCharging
            }
        case fileUUID:
            handleGifTextResponse(data)
        case cmdUUID:
            if let event = guide01ParseTouchEvent(data) {
                lastTouchEvent = event
            }
            handleGifTextResponse(data)
        case serialNumberUUID:
            serialNumber = String(data: data, encoding: .utf8) ?? ""
            addLog("[deviceInfo] serial=\(serialNumber)")
        case firmwareRevisionUUID:
            firmwareVersion = String(data: data, encoding: .utf8) ?? ""
            addLog("[deviceInfo] firmware=\(firmwareVersion)")
        case hardwareRevisionUUID:
            hardwareVersion = String(data: data, encoding: .utf8) ?? ""
            addLog("[deviceInfo] hardware=\(hardwareVersion)")
        case softwareRevisionUUID:
            softwareVersion = String(data: data, encoding: .utf8) ?? ""
            addLog("[deviceInfo] software=\(softwareVersion)")
        default:
            break
        }
    }
}
