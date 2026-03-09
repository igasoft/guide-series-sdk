import SwiftUI
import UniformTypeIdentifiers

struct DisplayItem: Identifiable {
    let id = UUID()
    var layerId: UInt8
    var type: UInt8
    var x: UInt16
    var y: UInt16
    var resourceId: UInt8 = 0
    var fontSize: UInt8 = 32
    var colorR: UInt8 = 255
    var colorG: UInt8 = 255
    var colorB: UInt8 = 255
    var text: String = ""

    var typeLabel: String {
        switch type {
        case Guide01GifText.elementTypeGIF:   return "GIF"
        case Guide01GifText.elementTypeImage: return "Image"
        case Guide01GifText.elementTypeText:  return "Text"
        default: return "?"
        }
    }

    var summary: String {
        let pos = (x == 0xFFFF && y == 0xFFFF) ? "center" : "(\(x), \(y))"
        switch type {
        case Guide01GifText.elementTypeGIF:   return "GIF #\(resourceId) \(pos)"
        case Guide01GifText.elementTypeImage: return "Image #\(resourceId) \(pos)"
        case Guide01GifText.elementTypeText:  return "\"\(text)\" \(pos)"
        default: return "?"
        }
    }
}

struct GifTextView: View {
    @ObservedObject var ble: BLEManager

    @State private var gifId: Int = 0
    @State private var showGifPicker = false
    @State private var gifFileName: String = ""
    @State private var gifFileData: Data? = nil
    @State private var gifUploading = false
    @State private var gifProgress: Double = 0

    @State private var imageId: Int = 0
    @State private var showImagePicker = false
    @State private var imageFileName: String = ""
    @State private var imageFileData: Data? = nil
    @State private var imageUploading = false
    @State private var imageProgress: Double = 0

    @State private var displayItems: [DisplayItem] = []
    @State private var showStatusBar = true
    @State private var nextLayerId: UInt8 = 0

    @State private var newType: Int = 0
    @State private var newResourceId: Int = 0
    @State private var newX: String = "65535"
    @State private var newY: String = "65535"
    @State private var newFontSize: String = "32"
    @State private var newColorR: String = "255"
    @State private var newColorG: String = "255"
    @State private var newColorB: String = "255"
    @State private var newText: String = "Hello"

    @State private var removeLayerIdStr: String = "0"

    @State private var activityLog: [String] = []

    @State private var selectedTab = 0

    var body: some View {
        VStack(spacing: 0) {
            ScrollView {
                VStack(spacing: 16) {
                    switch selectedTab {
                    case 0:
                        gifUploadSection
                        imageUploadSection
                        querySection
                    default:
                        displayElementsSection
                        controlSection
                    }
                }
                .padding()

                if !activityLog.isEmpty {
                    Divider().padding(.horizontal)
                    HStack(alignment: .top) {
                        VStack(alignment: .leading, spacing: 2) {
                            ForEach(Array(activityLog.enumerated()), id: \.offset) { _, line in
                                Text(line)
                                    .font(.system(size: 10, design: .monospaced))
                                    .foregroundColor(.secondary)
                                    .frame(maxWidth: .infinity, alignment: .leading)
                            }
                        }
                        .padding(.horizontal, 8)
                        .padding(.vertical, 4)

                        Button(action: { activityLog.removeAll() }) {
                            Image(systemName: "xmark.circle.fill")
                                .foregroundColor(.secondary)
                                .padding(.trailing, 8)
                                .padding(.top, 4)
                        }
                    }
                    .background(Color(UIColor.secondarySystemBackground))
                    .padding(.bottom, 8)
                }
            }

            Divider()

            HStack {
                bottomNavButton(title: "Upload", icon: "square.and.arrow.up", tab: 0)
                bottomNavButton(title: "Display", icon: "rectangle.on.rectangle", tab: 1)
            }
            .padding(.top, 8)
            .padding(.bottom, 4)
            .background(Color(UIColor.systemBackground))
        }
        .navigationTitle("GIF Text Utility")
        .navigationBarTitleDisplayMode(.inline)
        .onChange(of: ble.gifTextStatus) { status in
            guard !status.isEmpty else { return }
            addLog(status)
            ble.gifTextStatus = ""
        }
    }

    private func addLog(_ message: String) {
        activityLog.insert(message, at: 0)
        if activityLog.count > 30 { activityLog = Array(activityLog.prefix(30)) }
    }

    private func bottomNavButton(title: String, icon: String, tab: Int) -> some View {
        Button(action: { selectedTab = tab }) {
            VStack(spacing: 4) {
                Image(systemName: icon)
                    .font(.system(size: 20))
                Text(title)
                    .font(.caption2)
            }
            .frame(maxWidth: .infinity)
            .foregroundColor(selectedTab == tab ? .accentColor : .gray)
        }
    }

    private var gifUploadSection: some View {
        CardSection(title: "GIF Upload") {
            VStack(spacing: 8) {
                Text("Max 10 GIFs, 100 KB each")
                    .font(.caption)
                    .foregroundColor(.secondary)
                    .frame(maxWidth: .infinity, alignment: .leading)

                Picker("GIF ID", selection: $gifId) {
                    ForEach(0..<10, id: \.self) { i in Text("\(i)").tag(i) }
                }
                .pickerStyle(.segmented)

                HStack {
                    Button(action: { showGifPicker = true }) {
                        Label("Select GIF", systemImage: "doc.badge.plus")
                    }
                    .fileImporter(
                        isPresented: $showGifPicker,
                        allowedContentTypes: [UTType(filenameExtension: "gif") ?? .data]
                    ) { result in
                        loadFile(result: result, isGif: true)
                    }

                    Spacer()
                    if !gifFileName.isEmpty {
                        VStack(alignment: .trailing) {
                            Text(gifFileName).font(.caption)
                            if let data = gifFileData {
                                Text("\(data.count) bytes").font(.caption2).foregroundColor(.secondary)
                            }
                        }
                    }
                }

                Button(action: { Task { await uploadGif() } }) {
                    Text("Upload GIF")
                        .frame(maxWidth: .infinity)
                        .padding(8)
                }
                .disabled(!ble.isConnected || gifUploading || gifFileData == nil)

                if gifUploading {
                    ProgressView(value: gifProgress)
                    Text("\(Int(gifProgress * 100))%").font(.caption).foregroundColor(.secondary)
                }
            }
        }
    }

    private var imageUploadSection: some View {
        CardSection(title: "Image Upload") {
            VStack(spacing: 8) {
                Text("Max 5 Images, 100 KB each")
                    .font(.caption)
                    .foregroundColor(.secondary)
                    .frame(maxWidth: .infinity, alignment: .leading)

                Picker("Image ID", selection: $imageId) {
                    ForEach(0..<5, id: \.self) { i in Text("\(i)").tag(i) }
                }
                .pickerStyle(.segmented)

                HStack {
                    Button(action: { showImagePicker = true }) {
                        Label("Select Image", systemImage: "photo")
                    }
                    .fileImporter(
                        isPresented: $showImagePicker,
                        allowedContentTypes: [.png, .jpeg]
                    ) { result in
                        loadFile(result: result, isGif: false)
                    }

                    Spacer()
                    if !imageFileName.isEmpty {
                        VStack(alignment: .trailing) {
                            Text(imageFileName).font(.caption)
                            if let data = imageFileData {
                                Text("\(data.count) bytes").font(.caption2).foregroundColor(.secondary)
                            }
                        }
                    }
                }

                Button(action: { Task { await uploadImage() } }) {
                    Text("Upload Image")
                        .frame(maxWidth: .infinity)
                        .padding(8)
                }
                .disabled(!ble.isConnected || imageUploading || imageFileData == nil)

                if imageUploading {
                    ProgressView(value: imageProgress)
                    Text("\(Int(imageProgress * 100))%").font(.caption).foregroundColor(.secondary)
                }
            }
        }
    }

    private var querySection: some View {
        CardSection(title: "Query") {
            VStack(spacing: 8) {
                HStack {
                    Button("Query All GIFs") {
                        ble.writeFile(guide01GifTextStatusQueryAllGifs())
                    }
                    .disabled(!ble.isConnected)
                    Spacer()
                    Button("Query Images") {
                        ble.writeFile(guide01GifTextStatusQueryImages())
                    }
                    .disabled(!ble.isConnected)
                }
            }
        }
    }

    private var displayElementsSection: some View {
        CardSection(title: "Display Elements") {
            VStack(spacing: 8) {
                Toggle("Status Bar", isOn: $showStatusBar)

                HStack {
                    Text("Type").font(.caption).foregroundColor(.secondary)
                    Picker("Type", selection: $newType) {
                        Text("GIF").tag(0)
                        Text("Image").tag(1)
                        Text("Text").tag(2)
                    }
                    .pickerStyle(.segmented)
                }

                if newType == 0 {
                    Stepper("GIF ID: \(newResourceId)", value: $newResourceId, in: 0...9)
                } else if newType == 1 {
                    Stepper("Image ID: \(newResourceId)", value: $newResourceId, in: 0...4)
                } else {
                    TextField("Text", text: $newText)
                        .textFieldStyle(.roundedBorder)
                    HStack {
                        VStack(alignment: .leading) {
                            Text("Font").font(.caption2).foregroundColor(.secondary)
                            TextField("32", text: $newFontSize)
                                .textFieldStyle(.roundedBorder)
                                .keyboardType(.numberPad)
                                .frame(width: 50)
                        }
                        VStack(alignment: .leading) {
                            Text("R").font(.caption2).foregroundColor(.secondary)
                            TextField("255", text: $newColorR)
                                .textFieldStyle(.roundedBorder)
                                .keyboardType(.numberPad)
                                .frame(width: 50)
                        }
                        VStack(alignment: .leading) {
                            Text("G").font(.caption2).foregroundColor(.secondary)
                            TextField("255", text: $newColorG)
                                .textFieldStyle(.roundedBorder)
                                .keyboardType(.numberPad)
                                .frame(width: 50)
                        }
                        VStack(alignment: .leading) {
                            Text("B").font(.caption2).foregroundColor(.secondary)
                            TextField("255", text: $newColorB)
                                .textFieldStyle(.roundedBorder)
                                .keyboardType(.numberPad)
                                .frame(width: 50)
                        }
                    }
                }

                HStack {
                    VStack(alignment: .leading) {
                        Text("X (65535=center)").font(.caption2).foregroundColor(.secondary)
                        TextField("65535", text: $newX)
                            .textFieldStyle(.roundedBorder)
                            .keyboardType(.numberPad)
                    }
                    VStack(alignment: .leading) {
                        Text("Y (65535=center)").font(.caption2).foregroundColor(.secondary)
                        TextField("65535", text: $newY)
                            .textFieldStyle(.roundedBorder)
                            .keyboardType(.numberPad)
                    }
                }

                Button(action: addElement) {
                    Label("Add Element", systemImage: "plus.circle")
                        .frame(maxWidth: .infinity)
                }
                .buttonStyle(.bordered)

                if !displayItems.isEmpty {
                    Divider()
                    ForEach(displayItems) { item in
                        HStack {
                            Text("L\(item.layerId): \(item.typeLabel)")
                                .font(.caption).bold()
                            Text(item.summary)
                                .font(.caption)
                                .foregroundColor(.secondary)
                            Spacer()
                            Button(action: { removeDisplayItem(item) }) {
                                Image(systemName: "xmark.circle.fill")
                                    .foregroundColor(.red)
                            }
                            .buttonStyle(.plain)
                        }
                    }
                    Divider()
                }

                HStack {
                    Button("Send Display") { sendDisplayElements() }
                        .buttonStyle(.borderedProminent)
                        .disabled(!ble.isConnected || displayItems.isEmpty)

                    Button("Close Page") { ble.writeGifTextDisplay(guide01GifTextClosePage()) }
                        .buttonStyle(.bordered)
                        .disabled(!ble.isConnected)
                }
            }
        }
    }

    private var controlSection: some View {
        CardSection(title: "Control") {
            VStack(spacing: 8) {
                HStack {
                    Text("Remove Layer ID:")
                    TextField("0", text: $removeLayerIdStr)
                        .textFieldStyle(.roundedBorder)
                        .keyboardType(.numberPad)
                        .frame(width: 60)
                    Button("Remove") {
                        if let lid = UInt8(removeLayerIdStr) {
                            ble.writeGifTextDisplay(guide01GifTextRemoveElement(layerId: lid))
                        }
                    }
                    .disabled(!ble.isConnected)
                }
                Button("Close Page") { ble.writeGifTextDisplay(guide01GifTextClosePage()) }
                    .frame(maxWidth: .infinity)
                    .disabled(!ble.isConnected)
            }
        }
    }

    private func loadFile(result: Result<URL, Error>, isGif: Bool) {
        switch result {
        case .success(let url):
            guard url.startAccessingSecurityScopedResource() else { return }
            defer { url.stopAccessingSecurityScopedResource() }
            guard let data = try? Data(contentsOf: url) else { return }
            if isGif {
                gifFileName = url.lastPathComponent
                gifFileData = data
                ble.addLog("[gifText] GIF loaded: \(url.lastPathComponent) (\(data.count) bytes)")
            } else {
                imageFileName = url.lastPathComponent
                imageFileData = data
                ble.addLog("[gifText] Image loaded: \(url.lastPathComponent) (\(data.count) bytes)")
            }
        case .failure(let error):
            ble.addLog("[gifText] file picker error: \(error.localizedDescription)")
        }
    }

    private func uploadGif() async {
        guard let fileData = gifFileData else { return }
        guard fileData.count <= 100 * 1024 else {
            addLog("[upload] GIF too large: \(fileData.count) bytes")
            return
        }
        await MainActor.run { gifUploading = true; gifProgress = 0 }
        addLog("[upload] GIF start id=\(gifId) (\(fileData.count) bytes)")

        let startCmd = guide01GifTextUploadGif(gifId: UInt8(gifId), fileData: fileData)
        ble.writeFile(startCmd)
        try? await Task.sleep(nanoseconds: 100_000_000)

        let chunkSize = max(ble.negotiatedMTU - 12, 100)
        let totalChunks = (fileData.count + chunkSize - 1) / chunkSize

        for i in 0..<totalChunks {
            let offset = i * chunkSize
            let end = min(offset + chunkSize, fileData.count)
            let chunk = fileData[offset..<end]
            let chunkCmd = guide01GifTextUploadGifData(
                totalPackets: UInt16(totalChunks),
                currentIndex: UInt16(i),
                data: Data(chunk)
            )
            ble.writeFile(chunkCmd)
            await MainActor.run { gifProgress = Double(i + 1) / Double(totalChunks) }
            try? await Task.sleep(nanoseconds: 10_000_000)
        }

        await MainActor.run { gifUploading = false }
        addLog("[upload] GIF complete id=\(gifId) \(totalChunks) chunks")
    }

    private func uploadImage() async {
        guard let fileData = imageFileData else { return }
        await MainActor.run { imageUploading = true; imageProgress = 0 }
        addLog("[upload] Image start id=\(imageId) (\(fileData.count) bytes)")

        let startCmd = guide01GifTextUploadImage(imageId: UInt8(imageId), fileData: fileData)
        ble.writeFile(startCmd)
        try? await Task.sleep(nanoseconds: 100_000_000)

        let chunkSize = max(ble.negotiatedMTU - 12, 100)
        let totalChunks = (fileData.count + chunkSize - 1) / chunkSize

        for i in 0..<totalChunks {
            let offset = i * chunkSize
            let end = min(offset + chunkSize, fileData.count)
            let chunk = fileData[offset..<end]
            let chunkCmd = guide01GifTextUploadImageData(
                totalPackets: UInt16(totalChunks),
                currentIndex: UInt16(i),
                data: Data(chunk)
            )
            ble.writeFile(chunkCmd)
            await MainActor.run { imageProgress = Double(i + 1) / Double(totalChunks) }
            try? await Task.sleep(nanoseconds: 10_000_000)
        }

        await MainActor.run { imageUploading = false }
        addLog("[upload] Image complete id=\(imageId) \(totalChunks) chunks")
    }

    private func addElement() {
        let typeConst: UInt8
        switch newType {
        case 0: typeConst = Guide01GifText.elementTypeGIF
        case 1: typeConst = Guide01GifText.elementTypeImage
        default: typeConst = Guide01GifText.elementTypeText
        }
        let item = DisplayItem(
            layerId: nextLayerId,
            type: typeConst,
            x: UInt16(newX) ?? 0xFFFF,
            y: UInt16(newY) ?? 0xFFFF,
            resourceId: UInt8(newResourceId),
            fontSize: UInt8(newFontSize) ?? 32,
            colorR: UInt8(newColorR) ?? 255,
            colorG: UInt8(newColorG) ?? 255,
            colorB: UInt8(newColorB) ?? 255,
            text: newText
        )
        displayItems.append(item)
        nextLayerId += 1
    }

    private func removeDisplayItem(_ item: DisplayItem) {
        displayItems.removeAll { $0.id == item.id }
    }

    private func sendDisplayElements() {
        let items = displayItems.map { item -> Guide01DisplayItem in
            Guide01DisplayItem(
                layerId: item.layerId,
                type: item.type,
                x: item.x,
                y: item.y,
                resourceId: item.resourceId,
                fontSize: item.fontSize,
                colorR: item.colorR,
                colorG: item.colorG,
                colorB: item.colorB,
                text: item.type == 2 ? item.text : nil
            )
        }
        ble.writeGifTextDisplay(guide01GifTextDisplayElements(
            showStatusBar: showStatusBar,
            items: items
        ))
    }
}
