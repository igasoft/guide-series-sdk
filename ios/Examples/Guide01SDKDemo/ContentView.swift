import SwiftUI
import Guide01SDK

struct DemoRow: Identifiable {
    let id = UUID()
    let section: String
    let label: String
    let hex: String
}

private func toHex(_ data: Data) -> String {
    guard !data.isEmpty else { return "(empty)" }
    return data.map { String(format: "%02X", $0) }.joined(separator: " ")
}

private func buildDemoRows() -> [DemoRow] {
    var rows: [DemoRow] = []

    rows.append(DemoRow(section: "Info", label: "version", hex: guide01Version()))

    rows.append(DemoRow(section: "UUIDs", label: "service",         hex: Guide01UUIDs.service))
    rows.append(DemoRow(section: "UUIDs", label: "msg_notify",      hex: Guide01UUIDs.msgNotify))
    rows.append(DemoRow(section: "UUIDs", label: "file",            hex: Guide01UUIDs.file))
    rows.append(DemoRow(section: "UUIDs", label: "brightness",      hex: Guide01UUIDs.brightness))
    rows.append(DemoRow(section: "UUIDs", label: "battery_level",   hex: Guide01UUIDs.batteryLevel))
    rows.append(DemoRow(section: "UUIDs", label: "weather",         hex: Guide01UUIDs.weather))
    rows.append(DemoRow(section: "UUIDs", label: "lyric",           hex: Guide01UUIDs.lyric))
    rows.append(DemoRow(section: "UUIDs", label: "sleep_time",      hex: Guide01UUIDs.sleepTime))
    rows.append(DemoRow(section: "UUIDs", label: "gif_text_display", hex: Guide01UUIDs.gifTextDisplay))
    rows.append(DemoRow(section: "UUIDs", label: "settings_svc",    hex: Guide01UUIDs.settingsService))
    rows.append(DemoRow(section: "UUIDs", label: "settings_time",   hex: Guide01UUIDs.settingsTime))

    let filter = guide01GetScanFilter()
    rows.append(DemoRow(section: "Scan", label: "manufacturer_id", hex: String(format: "0x%04X", filter.manufacturerId)))
    rows.append(DemoRow(section: "Scan", label: "filter_data", hex: toHex(filter.data)))

    rows.append(DemoRow(section: "Packet", label: "notification",
        hex: toHex(guide01Notification(name: "TestApp", title: "Hello", content: "Test notification."))))

    rows.append(DemoRow(section: "Packet", label: "brightness 80",
        hex: toHex(guide01Brightness(80))))

    rows.append(DemoRow(section: "Packet", label: "set_time",
        hex: toHex(guide01SetTime(Date(timeIntervalSince1970: 1700000000)))))

    rows.append(DemoRow(section: "Packet", label: "weather 25C",
        hex: toHex(guide01Weather(temperature: "25C"))))

    rows.append(DemoRow(section: "Page", label: "switch -> time",
        hex: toHex(guide01PageSwitchToTime())))

    rows.append(DemoRow(section: "Lyrics", label: "song_info",
        hex: toHex(guide01SongInfo(title: "Test Song", artist: "Artist"))))
    rows.append(DemoRow(section: "Lyrics", label: "lyric_data",
        hex: toHex(guide01LyricData(line1: "prev line", line2: "current line", line3: "next line"))))
    rows.append(DemoRow(section: "Lyrics", label: "lyric_stop",
        hex: toHex(guide01LyricStop())))

    rows.append(DemoRow(section: "Settings", label: "sleep_time 30s",
        hex: toHex(guide01SleepTimeSet(30))))

    rows.append(DemoRow(section: "Battery", label: "battery_request",
        hex: toHex(guide01BatteryRequest())))

    rows.append(DemoRow(section: "Touch", label: "notify_type", hex: "\(Guide01Touch.notifyType)"))
    rows.append(DemoRow(section: "Touch", label: "single_click", hex: "\(Guide01Touch.singleClick)"))
    rows.append(DemoRow(section: "Touch", label: "double_click", hex: "\(Guide01Touch.doubleClick)"))

    rows.append(DemoRow(section: "Image", label: "cmd_info", hex: "\(Guide01Image.cmdInfo)"))
    rows.append(DemoRow(section: "Image", label: "cmd_chunk", hex: "\(Guide01Image.cmdChunk)"))
    rows.append(DemoRow(section: "Image", label: "chunk_overhead", hex: "\(Guide01Image.chunkOverhead)"))

    rows.append(DemoRow(section: "GifText", label: "status_query_all",
        hex: toHex(guide01GifTextStatusQueryAllGifs())))
    rows.append(DemoRow(section: "GifText", label: "display_gif_center id=0",
        hex: toHex(guide01GifTextDisplayGifCenter(gifId: 0))))
    rows.append(DemoRow(section: "GifText", label: "display_gif_at id=0 x=100 y=50",
        hex: toHex(guide01GifTextDisplayGifAt(gifId: 0, x: 100, y: 50))))
    rows.append(DemoRow(section: "GifText", label: "display_image_center id=0",
        hex: toHex(guide01GifTextDisplayImageCenter(imageId: 0))))
    rows.append(DemoRow(section: "GifText", label: "display_elements (gif+text)",
        hex: toHex(guide01GifTextDisplayElements(showStatusBar: true, items: [
            Guide01DisplayItem(layerId: 0, type: Guide01GifText.elementTypeGIF,
                x: Guide01GifText.posCenter, y: Guide01GifText.posCenter,
                resourceId: 0),
            Guide01DisplayItem(layerId: 1, type: Guide01GifText.elementTypeText,
                x: Guide01GifText.posCenter, y: 300,
                fontSize: 24, colorR: 255, colorG: 255, colorB: 255, text: "Hello"),
        ]))))
    rows.append(DemoRow(section: "GifText", label: "remove_element layer=1",
        hex: toHex(guide01GifTextRemoveElement(layerId: 1))))
    rows.append(DemoRow(section: "GifText", label: "close_page",
        hex: toHex(guide01GifTextClosePage())))

    rows.append(DemoRow(section: "GifText Consts", label: "screen", hex: "\(Guide01GifText.screenWidth)x\(Guide01GifText.screenHeight)"))
    rows.append(DemoRow(section: "GifText Consts", label: "pos_center", hex: "\(Guide01GifText.posCenter)"))
    rows.append(DemoRow(section: "GifText Consts", label: "max_gif_size", hex: "\(Guide01GifText.maxGifSize)"))
    rows.append(DemoRow(section: "GifText Consts", label: "max_gif_count", hex: "\(Guide01GifText.maxGifCount)"))

    return rows
}

struct ContentView: View {
    private let rows = buildDemoRows()
    private var sections: [String] {
        var seen = Set<String>()
        return rows.compactMap { seen.insert($0.section).inserted ? $0.section : nil }
    }

    var body: some View {
        NavigationView {
            List {
                ForEach(sections, id: \.self) { section in
                    Section(header: Text(section)) {
                        ForEach(rows.filter { $0.section == section }) { row in
                            VStack(alignment: .leading, spacing: 2) {
                                Text(row.label)
                                    .font(.caption)
                                    .foregroundColor(.secondary)
                                Text(row.hex)
                                    .font(.system(.caption2, design: .monospaced))
                                    .lineLimit(3)
                            }
                            .padding(.vertical, 2)
                        }
                    }
                }
            }
            .navigationTitle("Guide01SDK Demo")
            .navigationBarTitleDisplayMode(.inline)
        }
    }
}

#Preview {
    ContentView()
}
