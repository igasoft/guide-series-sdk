import SwiftUI
import CoreBluetooth

private let sleepTimePresets: [(String, Int)] = [
    ("5 sec", 5), ("10 sec", 10), ("30 sec", 30), ("5 min", 300), ("Never", 65535),
]

struct StatusView: View {
    @ObservedObject var ble: BLEManager
    @State private var brightness: Double = 50
    @State private var sleepTimeIndex = 2
    @State private var temp = "20"
    var body: some View {
        Form {
            Section(header: Text("Device Info")) {
                HStack {
                    Text("Device Name")
                    Spacer()
                    Text(ble.connectedPeripheral?.name ?? "--").foregroundColor(.secondary)
                }
                HStack {
                    Text("Serial Number")
                    Spacer()
                    Text(ble.serialNumber.isEmpty ? "--" : ble.serialNumber).foregroundColor(.secondary)
                }
                HStack {
                    Text("Firmware")
                    Spacer()
                    Text(ble.firmwareVersion.isEmpty ? "--" : ble.firmwareVersion).foregroundColor(.secondary)
                }
                HStack {
                    Text("Hardware")
                    Spacer()
                    Text(ble.hardwareVersion.isEmpty ? "--" : ble.hardwareVersion).foregroundColor(.secondary)
                }
                HStack {
                    Text("Software")
                    Spacer()
                    Text(ble.softwareVersion.isEmpty ? "--" : ble.softwareVersion).foregroundColor(.secondary)
                }
                Button("Read Info") { ble.readDeviceInfo() }
                    .buttonStyle(.bordered)
                    .controlSize(.small)
                    .disabled(!ble.isConnected)
            }

            Section(header: Text("Battery")) {
                HStack {
                    Text("Device")
                    Spacer()
                    Text(ble.batteryLevel >= 0 ? "\(ble.batteryLevel)%" : "--").foregroundColor(.secondary)
                    Button("Read") { ble.readBattery() }
                        .buttonStyle(.bordered)
                        .controlSize(.small)
                        .disabled(!ble.isConnected)
                }
                HStack {
                    Text("Case")
                    Spacer()
                    Text(ble.boxBatteryLevel >= 0 ? "\(ble.boxBatteryLevel)%" : "--").foregroundColor(.secondary)
                    Button("Read") { ble.readBoxBattery() }
                        .buttonStyle(.bordered)
                        .controlSize(.small)
                        .disabled(!ble.isConnected)
                }
            }

            Section(header: Text("Brightness")) {
                HStack {
                    Text("Brightness")
                    Spacer()
                    Text("\(Int(brightness))").foregroundColor(.secondary)
                }
                Slider(value: $brightness, in: 1...100, step: 1)
                Button("Set Brightness") {
                    ble.writeBrightness(guide01Brightness(UInt8(brightness)))
                }
                .frame(maxWidth: .infinity)
                .disabled(!ble.isConnected)
            }

            Section(header: Text("Sleep Time")) {
                Picker("Auto Sleep", selection: $sleepTimeIndex) {
                    ForEach(0..<sleepTimePresets.count, id: \.self) { i in
                        Text(sleepTimePresets[i].0).tag(i)
                    }
                }
                Button("Set Sleep Time") {
                    ble.writeSleepTime(guide01SleepTimeSet(UInt16(sleepTimePresets[sleepTimeIndex].1)))
                }
                .frame(maxWidth: .infinity)
                .disabled(!ble.isConnected)
            }

            Section(header: Text("Time Sync")) {
                Button("Sync Current Time") {
                    let now = Date()
                    let fmt = DateFormatter()
                    fmt.dateFormat = "yyyy-MM-dd HH:mm:ss"
                    ble.addLog("setTime: \(fmt.string(from: now))")
                    ble.writeSettingsTime(guide01SetTime(now))
                }
                .frame(maxWidth: .infinity)
                .disabled(!ble.isConnected)
            }

            Section(header: Text("Weather")) {
                HStack {
                    Text("Temperature")
                    Spacer()
                    TextField("20", text: $temp)
                        .multilineTextAlignment(.trailing)
                        .keyboardType(.numbersAndPunctuation)
                        .frame(width: 60)
                    Text("C").foregroundColor(.secondary)
                }
                Button("Send Weather") {
                    ble.writeWeather(guide01Weather(temperature: "\(Int(temp) ?? 20)C"))
                }
                .frame(maxWidth: .infinity)
                .disabled(!ble.isConnected)
            }
        }
        .navigationTitle("Status")
        .navigationBarTitleDisplayMode(.inline)
    }
}

struct NotificationView: View {
    @ObservedObject var ble: BLEManager
    @State private var appName = "Guide01 Demo"
    @State private var title = "Hello"
    @State private var content = "Test notification"
    @State private var showTime = true

    var body: some View {
        Form {
            Section(header: Text("Notification Settings")) {
                HStack {
                    Text("App Name")
                    Spacer()
                    TextField("Guide01 Demo", text: $appName).multilineTextAlignment(.trailing)
                }
                Toggle("Show Time", isOn: $showTime)
            }

            Section(header: Text("Notification Content")) {
                VStack(alignment: .leading, spacing: 4) {
                    Text("Title (max 30 chars)").font(.caption).foregroundColor(.secondary)
                    TextField("Enter title", text: $title)
                }
                VStack(alignment: .leading, spacing: 4) {
                    Text("Content (max 128 chars)").font(.caption).foregroundColor(.secondary)
                    TextEditor(text: $content)
                        .frame(minHeight: 80)
                        .overlay(RoundedRectangle(cornerRadius: 8).stroke(Color.gray.opacity(0.2), lineWidth: 1))
                }
            }

            Section {
                Button("Send Notification") {
                    let time = showTime ? currentTimeString() : ""
                    ble.writeMsg(guide01Notification(name: appName, title: title, content: content, time: time))
                }
                .frame(maxWidth: .infinity)
                .disabled(!ble.isConnected || title.isEmpty || content.isEmpty)
            }
        }
        .navigationTitle("Notification")
        .navigationBarTitleDisplayMode(.inline)
    }

    private func currentTimeString() -> String {
        let f = DateFormatter(); f.dateFormat = "yyyyMMdd'T'HHmmss"
        return f.string(from: Date())
    }
}

struct LyricsView: View {
    @ObservedObject var ble: BLEManager
    @State private var songTitle = "Test Song"
    @State private var artist = "Artist"
    @State private var nextLine = "next line"
    @State private var currentLine = "current line"
    @State private var prevLine = "prev line"
    @State private var titleRGB: (Double, Double, Double) = (255, 255, 255)
    @State private var prevRGB: (Double, Double, Double) = (128, 128, 128)
    @State private var currentRGB: (Double, Double, Double) = (255, 255, 255)
    @State private var nextRGB: (Double, Double, Double) = (128, 128, 128)
    @State private var editingColorLabel: String?

    var body: some View {
        Form {
            Section(header: Text("Song Info")) {
                TextField("Song Title", text: $songTitle)
                TextField("Artist", text: $artist)
                Button("Set Song Info") {
                    ble.writeLyric(guide01SongInfo(title: songTitle, artist: artist))
                }
                .disabled(!ble.isConnected)
            }

            Section(header: Text("Lyrics")) {
                TextField("Next Line", text: $nextLine)
                TextField("Current Line", text: $currentLine)
                TextField("Prev Line", text: $prevLine)
                Button("Send Lyric") {
                    ble.writeLyric(guide01LyricData(
                        line1: nextLine, line2: currentLine, line3: prevLine
                    ))
                }
                .disabled(!ble.isConnected)
                Button("Stop Lyrics") {
                    ble.writeLyric(guide01LyricStop())
                }
                .foregroundColor(.red)
                .disabled(!ble.isConnected)
            }

            Section(header: Text("Text Color")) {
                LyricColorRow(label: "Title", rgb: titleRGB) { editingColorLabel = "Title" }
                LyricColorRow(label: "Previous", rgb: prevRGB) { editingColorLabel = "Previous" }
                LyricColorRow(label: "Current", rgb: currentRGB) { editingColorLabel = "Current" }
                LyricColorRow(label: "Next", rgb: nextRGB) { editingColorLabel = "Next" }
                Button("Set Colors") {
                    ble.writeLyric(guide01LyricTextColors(
                        titleR: UInt8(titleRGB.0), titleG: UInt8(titleRGB.1), titleB: UInt8(titleRGB.2),
                        prevR: UInt8(prevRGB.0), prevG: UInt8(prevRGB.1), prevB: UInt8(prevRGB.2),
                        curR: UInt8(currentRGB.0), curG: UInt8(currentRGB.1), curB: UInt8(currentRGB.2),
                        nextR: UInt8(nextRGB.0), nextG: UInt8(nextRGB.1), nextB: UInt8(nextRGB.2)
                    ))
                    ble.writeLyric(guide01LyricData(
                        line1: nextLine, line2: currentLine, line3: prevLine
                    ))
                }
                .disabled(!ble.isConnected)
            }
        }
        .navigationTitle("Lyrics")
        .navigationBarTitleDisplayMode(.inline)
        .sheet(item: $editingColorLabel) { label in
            let binding: Binding<(Double, Double, Double)> = {
                switch label {
                case "Title":    return $titleRGB
                case "Previous": return $prevRGB
                case "Current":  return $currentRGB
                default:         return $nextRGB
                }
            }()
            LyricColorPickerSheet(label: label, rgb: binding)
        }
    }
}

extension String: @retroactive Identifiable {
    public var id: String { self }
}

private struct LyricColorRow: View {
    let label: String
    let rgb: (Double, Double, Double)
    let onTap: () -> Void

    var body: some View {
        Button(action: onTap) {
            HStack {
                Text(label)
                    .foregroundColor(.primary)
                Spacer()
                RoundedRectangle(cornerRadius: 4)
                    .fill(Color(red: rgb.0 / 255, green: rgb.1 / 255, blue: rgb.2 / 255))
                    .frame(width: 24, height: 24)
                Text("R:\(Int(rgb.0)) G:\(Int(rgb.1)) B:\(Int(rgb.2))")
                    .font(.caption)
                    .foregroundColor(.secondary)
            }
        }
    }
}

private struct LyricColorPickerSheet: View {
    let label: String
    @Binding var rgb: (Double, Double, Double)
    @Environment(\.dismiss) private var dismiss

    var body: some View {
        NavigationView {
            Form {
                Section {
                    RoundedRectangle(cornerRadius: 8)
                        .fill(Color(red: rgb.0 / 255, green: rgb.1 / 255, blue: rgb.2 / 255))
                        .frame(height: 60)
                }
                Section(header: Text("Red")) {
                    ColorSliderRow(value: $rgb.0)
                }
                Section(header: Text("Green")) {
                    ColorSliderRow(value: $rgb.1)
                }
                Section(header: Text("Blue")) {
                    ColorSliderRow(value: $rgb.2)
                }
            }
            .navigationTitle("\(label) Color")
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .confirmationAction) {
                    Button("Done") { dismiss() }
                }
            }
        }
    }
}

private struct ColorSliderRow: View {
    @Binding var value: Double

    var body: some View {
        HStack {
            Slider(value: $value, in: 0...255, step: 1)
            TextField("", text: Binding(
                get: { String(Int(value)) },
                set: { s in
                    if let v = Int(s), (0...255).contains(v) { value = Double(v) }
                }
            ))
            .keyboardType(.numberPad)
            .frame(width: 48)
            .multilineTextAlignment(.trailing)
        }
    }
}

struct ScreenModeView: View {
    @ObservedObject var ble: BLEManager

    var body: some View {
        Form {
            Section("Switch display side") {
                HStack(spacing: 12) {
                    Button("Left") {
                        ble.writeCmd(Data([0x20, 0x02, 0x00]))
                    }
                    .buttonStyle(.borderedProminent)
                    .frame(maxWidth: .infinity)

                    Button("Right") {
                        ble.writeCmd(Data([0x20, 0x02, 0x01]))
                    }
                    .buttonStyle(.borderedProminent)
                    .frame(maxWidth: .infinity)
                }
                .padding(.vertical, 8)
            }
        }
        .navigationTitle("Screen Mode")
    }
}
