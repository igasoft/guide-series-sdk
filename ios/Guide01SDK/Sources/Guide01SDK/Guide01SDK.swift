import Foundation
import Guide01Protocol

public enum Guide01UUIDs {
    public static var service: String          { String(cString: g01_get_ble_service_uuid()) }
    public static var settingsService: String  { String(cString: g01_get_ble_settings_service_uuid()) }
    public static var settingsTime: String     { String(cString: g01_get_ble_settings_time_char()) }
    public static var msgNotify: String        { String(cString: g01_get_ble_msg_notify_char()) }
    public static var file: String             { String(cString: g01_get_ble_file_char()) }
    public static var brightness: String       { String(cString: g01_get_ble_brightness_char()) }
    public static var batteryLevel: String     { String(cString: g01_get_ble_battery_level_char()) }
    public static var batteryStatus: String    { String(cString: g01_get_ble_battery_status_char()) }
    public static var boxBattery: String       { String(cString: g01_get_ble_box_battery_char()) }
    public static var weather: String          { String(cString: g01_get_ble_weather_char()) }
    public static var lyric: String            { String(cString: g01_get_ble_lyric_char()) }
    public static var sleepTime: String        { String(cString: g01_get_ble_sleep_time_char()) }
    public static var gifTextDisplay: String   { String(cString: g01_get_ble_gif_text_display_char()) }
    public static var serialNumber: String     { String(cString: g01_get_ble_serial_number_uuid()) }
    public static var firmwareRevision: String { String(cString: g01_get_ble_firmware_revision_uuid()) }
    public static var hardwareRevision: String { String(cString: g01_get_ble_hardware_revision_uuid()) }
    public static var softwareRevision: String { String(cString: g01_get_ble_software_revision_uuid()) }
}

private func bufToData(_ buf: G01Buffer) -> Data {
    guard buf.size > 0, let ptr = buf.data else { return Data() }
    return Data(bytes: ptr, count: buf.size)
}

public func guide01Version() -> String {
    return String(cString: g01_get_version())
}

public func guide01Notification(
    name: String,
    title: String,
    content: String,
    time: String = ""
) -> Data {
    return name.withCString { nameCStr in
        title.withCString { titleCStr in
            content.withCString { contentCStr in
                time.withCString { timeCStr in
                    bufToData(g01_notification(nameCStr, titleCStr, contentCStr, timeCStr))
                }
            }
        }
    }
}

public func guide01Brightness(_ value: UInt8) -> Data {
    return bufToData(g01_brightness(value))
}

public func guide01BatteryRequest() -> Data {
    var buf = [UInt8](repeating: 0, count: 64)
    let n = buf.withUnsafeMutableBytes { ptr in
        g01_build_battery_request(ptr.baseAddress?.assumingMemoryBound(to: UInt8.self), 64)
    }
    guard n > 0 else { return Data() }
    return Data(buf.prefix(Int(n)))
}

public struct Guide01BatteryInfo {
    public let level: UInt8
    public let isCharging: Bool
}

public func guide01ParseBatteryResponse(_ data: Data) -> Guide01BatteryInfo? {
    var out = G01BatteryData()
    let rc = data.withUnsafeBytes { ptr in
        g01_parse_battery_response(
            ptr.baseAddress?.assumingMemoryBound(to: UInt8.self),
            data.count,
            &out
        )
    }
    guard rc == 0 else { return nil }
    return Guide01BatteryInfo(level: out.level, isCharging: out.is_charging != 0)
}

public func guide01Weather(temperature: String) -> Data {
    return temperature.withCString { tempCStr in
        bufToData(g01_weather(tempCStr))
    }
}

public func guide01SetTime(_ date: Date = Date()) -> Data {
    return bufToData(g01_time_set(UInt32(date.timeIntervalSince1970)))
}

public func guide01PageSwitchToTime() -> Data { bufToData(g01_page_switch_to_time()) }

public func guide01SongInfo(title: String, artist: String) -> Data {
    return title.withCString { tCStr in
        artist.withCString { aCStr in
            bufToData(g01_song_info(tCStr, aCStr))
        }
    }
}

public func guide01LyricData(line1: String = "", line2: String = "", line3: String = "") -> Data {
    return line1.withCString { l1 in
        line2.withCString { l2 in
            line3.withCString { l3 in
                bufToData(g01_lyric_data(l1, l2, l3))
            }
        }
    }
}

public func guide01LyricStop() -> Data {
    return bufToData(g01_lyric_stop())
}

public func guide01LyricTextColors(
    titleR: UInt8, titleG: UInt8, titleB: UInt8,
    prevR: UInt8, prevG: UInt8, prevB: UInt8,
    curR: UInt8, curG: UInt8, curB: UInt8,
    nextR: UInt8, nextG: UInt8, nextB: UInt8
) -> Data {
    return bufToData(g01_lyric_text_colors(
        titleR, titleG, titleB,
        prevR, prevG, prevB,
        curR, curG, curB,
        nextR, nextG, nextB
    ))
}

public enum Guide01Image {
    public static let cmdInfo        = UInt8(g01_get_image_consts().cmd_info)
    public static let cmdChunk       = UInt8(g01_get_image_consts().cmd_chunk)
    public static let cmdClear       = UInt8(g01_get_image_consts().cmd_clear)
    public static let chunkOverhead  = Int(g01_get_image_consts().chunk_overhead)
}

public func guide01ImageInfo(jpegData: Data, md5Hex: Data) -> Data {
    return jpegData.withUnsafeBytes { jpegPtr in
        md5Hex.withUnsafeBytes { md5Ptr in
            let jpegBase = jpegPtr.baseAddress?.assumingMemoryBound(to: UInt8.self)
            let md5Base  = md5Ptr.baseAddress?.assumingMemoryBound(to: UInt8.self)
            return bufToData(g01_image_info(jpegBase, jpegData.count, md5Base))
        }
    }
}

public func guide01ImageChunk(chunkData: Data, totalChunks: UInt16, chunkIndex: UInt16) -> Data {
    return chunkData.withUnsafeBytes { ptr in
        let base = ptr.baseAddress?.assumingMemoryBound(to: UInt8.self)
        return bufToData(g01_image_chunk(base, chunkData.count, totalChunks, chunkIndex))
    }
}

public func guide01BuildImageMessages(imageData: Data, mtu: Int) -> [Data]? {
    return imageData.withUnsafeBytes { ptr -> [Data]? in
        let base = ptr.baseAddress?.assumingMemoryBound(to: UInt8.self)
        var msgsSlot: UnsafeMutablePointer<UInt8>? = nil
        var sizesSlot: Int = 0
        var count: Int = 0

        let rc = g01_build_image_messages(
            base, imageData.count, mtu,
            &msgsSlot, &sizesSlot, &count
        )
        guard rc == 0, let msgsRaw = msgsSlot, count > 0, sizesSlot != 0 else {
            return nil
        }

        let msgs = UnsafeMutableRawPointer(msgsRaw)
            .assumingMemoryBound(to: UnsafeMutablePointer<UInt8>?.self)
        guard let sizes = UnsafeMutablePointer<Int>(bitPattern: sizesSlot) else {
            return nil
        }

        var result: [Data] = []
        for i in 0..<count {
            if let p = msgs[i] {
                result.append(Data(bytes: p, count: sizes[i]))
            }
        }

        g01_free_image_messages(msgs, sizes, count)
        return result
    }
}

public func guide01BuildGifTextGifMessages(gifId: UInt8, fileData: Data, mtu: Int) -> [Data]? {
    return fileData.withUnsafeBytes { ptr -> [Data]? in
        let base = ptr.baseAddress?.assumingMemoryBound(to: UInt8.self)
        var msgsSlot: UnsafeMutablePointer<UInt8>? = nil
        var sizesSlot: Int = 0
        var count: Int = 0

        let rc = g01_build_gif_text_gif_messages(
            gifId, base, fileData.count, mtu,
            &msgsSlot, &sizesSlot, &count
        )
        guard rc == 0, let msgsRaw = msgsSlot, count > 0, sizesSlot != 0 else {
            return nil
        }

        let msgs = UnsafeMutableRawPointer(msgsRaw)
            .assumingMemoryBound(to: UnsafeMutablePointer<UInt8>?.self)
        guard let sizes = UnsafeMutablePointer<Int>(bitPattern: sizesSlot) else {
            return nil
        }

        var result: [Data] = []
        for i in 0..<count {
            if let p = msgs[i] {
                result.append(Data(bytes: p, count: sizes[i]))
            }
        }

        g01_free_gif_text_upload_messages(msgs, sizes, count)
        return result
    }
}

public func guide01BuildGifTextImageMessages(imageId: UInt8, fileData: Data, mtu: Int) -> [Data]? {
    return fileData.withUnsafeBytes { ptr -> [Data]? in
        let base = ptr.baseAddress?.assumingMemoryBound(to: UInt8.self)
        var msgsSlot: UnsafeMutablePointer<UInt8>? = nil
        var sizesSlot: Int = 0
        var count: Int = 0

        let rc = g01_build_gif_text_image_messages(
            imageId, base, fileData.count, mtu,
            &msgsSlot, &sizesSlot, &count
        )
        guard rc == 0, let msgsRaw = msgsSlot, count > 0, sizesSlot != 0 else {
            return nil
        }

        let msgs = UnsafeMutableRawPointer(msgsRaw)
            .assumingMemoryBound(to: UnsafeMutablePointer<UInt8>?.self)
        guard let sizes = UnsafeMutablePointer<Int>(bitPattern: sizesSlot) else {
            return nil
        }

        var result: [Data] = []
        for i in 0..<count {
            if let p = msgs[i] {
                result.append(Data(bytes: p, count: sizes[i]))
            }
        }

        g01_free_gif_text_upload_messages(msgs, sizes, count)
        return result
    }
}

public enum Guide01Touch {
    public static let notifyType    = UInt8(g01_get_touch_consts().notify_type)
    public static let singleClick   = UInt8(g01_get_touch_consts().single_click)
    public static let doubleClick   = UInt8(g01_get_touch_consts().double_click)
    public static let swipeForward  = UInt8(g01_get_touch_consts().swipe_forward)
    public static let swipeBack     = UInt8(g01_get_touch_consts().swipe_back)
    public static let longPress     = UInt8(g01_get_touch_consts().long_press)
}

public struct Guide01TouchEvent: Equatable {
    public let pageId: UInt8
    public let touchEvent: UInt8
}

public func guide01ParseTouchEvent(_ data: Data) -> Guide01TouchEvent? {
    var out = G01TouchEventData()
    let rc = data.withUnsafeBytes { ptr in
        g01_parse_touch_event(
            ptr.baseAddress?.assumingMemoryBound(to: UInt8.self),
            data.count,
            &out
        )
    }
    guard rc >= 0 else { return nil }
    return Guide01TouchEvent(pageId: out.page_id, touchEvent: out.touch_event)
}

public func guide01SleepTimeSet(_ seconds: UInt16) -> Data {
    return bufToData(g01_sleep_time_set(seconds))
}

public func guide01ParseSleepTime(_ data: Data) -> Int32? {
    let rc = data.withUnsafeBytes { ptr in
        g01_sleep_time_parse(
            ptr.baseAddress?.assumingMemoryBound(to: UInt8.self),
            data.count
        )
    }
    guard rc >= 0 else { return nil }
    return rc
}

public struct Guide01ScanFilter {
    public let manufacturerId: UInt16
    public let data: Data
}

public func guide01GetScanFilter() -> Guide01ScanFilter {
    let f = g01_get_scan_filter()
    let data: Data
    if let ptr = f.data, f.data_size > 0 {
        data = Data(bytes: ptr, count: f.data_size)
    } else {
        data = Data()
    }
    return Guide01ScanFilter(manufacturerId: f.id, data: data)
}

public enum Guide01GifTextError: Error, CustomStringConvertible {
    case invalidId(id: UInt8, max: UInt8)
    case fileTooLarge(size: UInt32, max: UInt32)
    case emptyData

    public var description: String {
        switch self {
        case .invalidId(let id, let max):
            return "[guide01_protocol] id=\(id) out of range (0-\(max))"
        case .fileTooLarge(let size, let max):
            return "[guide01_protocol] file size \(size) exceeds max \(max)"
        case .emptyData:
            return "[guide01_protocol] file data is empty"
        }
    }
}

public enum Guide01GifText {
    public static let screenWidth   = UInt16(g01_get_gif_text_consts().screen_width)
    public static let screenHeight  = UInt16(g01_get_gif_text_consts().screen_height)
    public static let contentHeight = UInt16(g01_get_gif_text_consts().content_height)
    public static let posCenter     = UInt16(g01_get_gif_text_consts().pos_center)
    public static let elementTypeGIF   = UInt8(g01_get_gif_text_consts().element_type_gif)
    public static let elementTypeImage = UInt8(g01_get_gif_text_consts().element_type_image)
    public static let elementTypeText  = UInt8(g01_get_gif_text_consts().element_type_text)
    public static let resultReady        = UInt8(g01_get_gif_text_consts().result_ready)
    public static let resultInvalidId    = UInt8(g01_get_gif_text_consts().result_invalid_id)
    public static let resultFileTooLarge = UInt8(g01_get_gif_text_consts().result_file_too_large)
    public static let resultNoStorage    = UInt8(g01_get_gif_text_consts().result_no_storage)
    public static let resultMd5Failed    = UInt8(g01_get_gif_text_consts().result_md5_failed)
    public static let resultWriteFailed  = UInt8(g01_get_gif_text_consts().result_write_failed)
    public static let resultPacketLost   = UInt8(g01_get_gif_text_consts().result_packet_lost)
    public static let statusNotExists = UInt8(g01_get_gif_text_consts().status_not_exists)
    public static let statusUploaded  = UInt8(g01_get_gif_text_consts().status_uploaded)
    public static let maxGifSize: UInt32   = UInt32(g01_get_gif_text_consts().max_gif_size)
    public static let maxGifCount: UInt8   = UInt8(g01_get_gif_text_consts().max_gif_count)
    public static let maxImageCount: UInt8 = UInt8(g01_get_gif_text_consts().max_image_count)
    public static let cmdGifUploadStart:  UInt8 = UInt8(g01_get_gif_text_consts().cmd_gif_upload_start)
    public static let cmdGifStatusQuery:  UInt8 = UInt8(g01_get_gif_text_consts().cmd_gif_status_query)
    public static let cmdImageUploadStart: UInt8 = UInt8(g01_get_gif_text_consts().cmd_image_upload_start)
    public static let cmdImageStatusQuery: UInt8 = UInt8(g01_get_gif_text_consts().cmd_image_status_query)

    public static func validateGifUpload(gifId: UInt8, fileSize: UInt32) throws {
        if gifId >= maxGifCount {
            throw Guide01GifTextError.invalidId(id: gifId, max: maxGifCount - 1)
        }
        if fileSize == 0 {
            throw Guide01GifTextError.emptyData
        }
        if fileSize > maxGifSize {
            throw Guide01GifTextError.fileTooLarge(size: fileSize, max: maxGifSize)
        }
    }

    public static func validateImageUpload(imageId: UInt8, fileSize: UInt32) throws {
        if imageId >= maxImageCount {
            throw Guide01GifTextError.invalidId(id: imageId, max: maxImageCount - 1)
        }
        if fileSize == 0 {
            throw Guide01GifTextError.emptyData
        }
        if fileSize > maxGifSize {
            throw Guide01GifTextError.fileTooLarge(size: fileSize, max: maxGifSize)
        }
    }
}

public struct Guide01GifTextStatusItem {
    public let id: UInt8
    public let status: UInt8
    public let fileSize: UInt32
    public let md5Tail: [UInt8]
}

public func guide01ParseGifTextUploadResponse(data: Data) -> Int? {
    let rc = data.withUnsafeBytes { ptr in
        g01_parse_gif_text_upload_response(
            ptr.baseAddress?.assumingMemoryBound(to: UInt8.self),
            data.count
        )
    }
    guard rc >= 0 else { return nil }
    return Int(rc)
}

public func guide01ParseGifTextStatusResponse(data: Data) -> [Guide01GifTextStatusItem]? {
    var out = G01GifTextStatusResponse()
    let rc = data.withUnsafeBytes { ptr in
        g01_parse_gif_text_status_response(
            ptr.baseAddress?.assumingMemoryBound(to: UInt8.self),
            data.count,
            &out
        )
    }
    guard rc == 0 else { return nil }
    var result: [Guide01GifTextStatusItem] = []
    for i in 0..<Int(out.count) {
        let item = withUnsafePointer(to: &out.items) { ptr in
            ptr.withMemoryRebound(to: G01GifTextStatusItem.self, capacity: 10) { $0[i] }
        }
        result.append(Guide01GifTextStatusItem(
            id: item.id,
            status: item.status,
            fileSize: item.file_size,
            md5Tail: [item.md5_tail.0, item.md5_tail.1, item.md5_tail.2, item.md5_tail.3]
        ))
    }
    return result
}

/// 0x33 単一照会レスポンス: [cmd(1), gif_id(1), status(1), file_size(4LE), md5_tail(4)] = 11 bytes
public func guide01ParseSingleGifStatusResponse(data: Data) -> Guide01GifTextStatusItem? {
    var out = G01GifTextStatusItem()
    let rc = data.withUnsafeBytes { ptr in
        g01_parse_gif_text_single_gif_status_response(
            ptr.baseAddress?.assumingMemoryBound(to: UInt8.self),
            data.count,
            &out
        )
    }
    guard rc == 0 else { return nil }
    return Guide01GifTextStatusItem(
        id: out.id,
        status: out.status,
        fileSize: out.file_size,
        md5Tail: [out.md5_tail.0, out.md5_tail.1, out.md5_tail.2, out.md5_tail.3]
    )
}

public func guide01GifTextUploadGif(gifId: UInt8, fileData: Data) -> Data {
    return fileData.withUnsafeBytes { ptr in
        bufToData(g01_gif_text_upload_gif(
            gifId,
            ptr.baseAddress?.assumingMemoryBound(to: UInt8.self),
            fileData.count
        ))
    }
}

public func guide01GifTextUploadImage(imageId: UInt8, fileData: Data) -> Data {
    return fileData.withUnsafeBytes { ptr in
        bufToData(g01_gif_text_upload_image(
            imageId,
            ptr.baseAddress?.assumingMemoryBound(to: UInt8.self),
            fileData.count
        ))
    }
}

public func guide01GifTextUploadGifData(totalPackets: UInt16, currentIndex: UInt16, data: Data) -> Data {
    return data.withUnsafeBytes { ptr in
        bufToData(g01_gif_text_upload_gif_data(
            totalPackets,
            currentIndex,
            ptr.baseAddress?.assumingMemoryBound(to: UInt8.self),
            UInt16(data.count)
        ))
    }
}

public func guide01GifTextUploadImageData(totalPackets: UInt16, currentIndex: UInt16, data: Data) -> Data {
    return data.withUnsafeBytes { ptr in
        bufToData(g01_gif_text_upload_image_data(
            totalPackets,
            currentIndex,
            ptr.baseAddress?.assumingMemoryBound(to: UInt8.self),
            UInt16(data.count)
        ))
    }
}

public func guide01GifTextDisplayGifCenter(gifId: UInt8) -> Data {
    return bufToData(g01_gif_text_display_gif_center(gifId))
}

public func guide01GifTextDisplayGifAt(gifId: UInt8, x: UInt16, y: UInt16) -> Data {
    return bufToData(g01_gif_text_display_gif_at(gifId, x, y))
}

public func guide01GifTextDisplayGifWithText(gifId: UInt8, text: String, textY: UInt16) -> Data {
    return text.withCString { tCStr in
        bufToData(g01_gif_text_display_gif_with_text(gifId, tCStr, textY))
    }
}

public func guide01GifTextDisplayImageCenter(imageId: UInt8) -> Data {
    return bufToData(g01_gif_text_display_image_center(imageId))
}

public func guide01GifTextRemoveElement(layerId: UInt8) -> Data {
    return bufToData(g01_gif_text_remove_element(layerId))
}

public func guide01GifTextClosePage() -> Data {
    return bufToData(g01_gif_text_close_page())
}

public func guide01GifTextStatusQueryGif(gifId: UInt8) -> Data {
    return bufToData(g01_gif_text_status_query_gif(gifId))
}

public func guide01GifTextStatusQueryAllGifs() -> Data {
    return bufToData(g01_gif_text_status_query_all_gifs())
}

public func guide01GifTextStatusQueryImages() -> Data {
    return bufToData(g01_gif_text_status_query_images())
}

public struct Guide01DisplayItem {
    public let layerId: UInt8
    public let type: UInt8
    public let x: UInt16
    public let y: UInt16
    public let width: UInt16
    public let height: UInt16
    public let resourceId: UInt8
    public let fontSize: UInt8
    public let colorR: UInt8
    public let colorG: UInt8
    public let colorB: UInt8
    public let text: String?
    public init(
        layerId: UInt8,
        type: UInt8,
        x: UInt16,
        y: UInt16,
        width: UInt16 = 0,
        height: UInt16 = 0,
        resourceId: UInt8 = 0,
        fontSize: UInt8 = 0,
        colorR: UInt8 = 255,
        colorG: UInt8 = 255,
        colorB: UInt8 = 255,
        text: String? = nil
    ) {
        self.layerId    = layerId
        self.type       = type
        self.x          = x
        self.y          = y
        self.width      = width
        self.height     = height
        self.resourceId = resourceId
        self.fontSize   = fontSize
        self.colorR     = colorR
        self.colorG     = colorG
        self.colorB     = colorB
        self.text       = text
    }
}

public func guide01GifTextDisplayElements(showStatusBar: Bool, items: [Guide01DisplayItem]) -> Data {
    var textPtrs: [UnsafeMutablePointer<Int8>?] = []
    defer { textPtrs.forEach { if let p = $0 { free(p) } } }

    let cItems: [G01DisplayItem] = items.map { item in
        var c = G01DisplayItem()
        c.layer_id    = item.layerId
        c.type        = item.type
        c.x           = item.x
        c.y           = item.y
        c.width       = item.width
        c.height      = item.height
        c.resource_id = item.resourceId
        c.font_size   = item.fontSize
        c.color       = G01RgbColor(r: item.colorR, g: item.colorG, b: item.colorB)
        if let t = item.text {
            let dup = strdup(t)
            textPtrs.append(dup)
            c.text = UnsafePointer(dup)
        } else {
            textPtrs.append(nil)
            c.text = nil
        }
        return c
    }

    return cItems.withUnsafeBufferPointer { buf in
        bufToData(g01_gif_text_display_elements(showStatusBar ? 1 : 0, buf.baseAddress, buf.count))
    }
}
