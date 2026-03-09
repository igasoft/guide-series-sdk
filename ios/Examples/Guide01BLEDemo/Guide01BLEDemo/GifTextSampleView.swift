import SwiftUI

struct GifTextSampleView: View {
    @ObservedObject var ble: BLEManager

    @State private var sampleUploading = false
    @State private var sampleProgress: Double = 0
    @State private var activityLog: [String] = []

    var body: some View {
        ScrollView {
            VStack(spacing: 16) {
                CardSection(title: "Sample: Built-in Image + Diagonal Texts") {
                    VStack(spacing: 8) {
                        Text("組み込みサンプル画像 (ID: 0) をアップロードし、斜めに配置した3つのテキストと一緒に表示します。")
                            .font(.caption)
                            .foregroundColor(.secondary)
                            .frame(maxWidth: .infinity, alignment: .leading)

                        Button(action: { Task { await uploadSampleImage() } }) {
                            Text("1. Upload Sample Image (ID: 0)")
                                .frame(maxWidth: .infinity, alignment: .leading)
                                .padding(8)
                        }
                        .disabled(!ble.isConnected || sampleUploading)

                        if sampleUploading {
                            ProgressView(value: sampleProgress)
                            Text("\(Int(sampleProgress * 100))%").font(.caption).foregroundColor(.secondary)
                        }

                        Button(action: {
                            ble.writeFile(guide01GifTextStatusQueryImages())
                        }) {
                            Text("2. Query Images")
                                .frame(maxWidth: .infinity, alignment: .leading)
                                .padding(8)
                        }
                        .disabled(!ble.isConnected)

                        Button(action: { sendSampleDisplay(showStatusBar: true) }) {
                            Text("3. Display (Image + 3 Diagonal Texts)")
                                .frame(maxWidth: .infinity, alignment: .leading)
                                .padding(8)
                        }
                        .disabled(!ble.isConnected)

                        Button(action: { sendSampleDisplay(showStatusBar: false) }) {
                            Text("4. Display (No Status Bar)")
                                .frame(maxWidth: .infinity, alignment: .leading)
                                .padding(8)
                        }
                        .disabled(!ble.isConnected)

                        Button(action: { ble.writeGifTextDisplay(guide01GifTextClosePage()) }) {
                            Text("Close Page")
                                .frame(maxWidth: .infinity, alignment: .leading)
                                .padding(8)
                        }
                        .disabled(!ble.isConnected)
                    }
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
        .navigationTitle("GIF Text Sample")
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

    private func makeSampleImageData() -> Data {
        let size = CGSize(width: 624, height: 405)
        let format = UIGraphicsImageRendererFormat()
        format.scale = 1.0
        let renderer = UIGraphicsImageRenderer(size: size, format: format)
        let image = renderer.image { ctx in
            let cgCtx = ctx.cgContext
            let colors = [
                UIColor(red: 0.10, green: 0.14, blue: 0.49, alpha: 1).cgColor,
                UIColor(red: 0.08, green: 0.40, blue: 0.75, alpha: 1).cgColor,
                UIColor(red: 0.01, green: 0.53, blue: 0.82, alpha: 1).cgColor,
            ]
            let gradient = CGGradient(
                colorsSpace: CGColorSpaceCreateDeviceRGB(),
                colors: colors as CFArray,
                locations: [0, 0.5, 1]
            )!
            cgCtx.drawLinearGradient(gradient, start: .zero, end: CGPoint(x: size.width, y: size.height), options: [])
            let attrs: [NSAttributedString.Key: Any] = [
                .font: UIFont.boldSystemFont(ofSize: 80),
                .foregroundColor: UIColor.white.withAlphaComponent(0.7),
            ]
            let str = "SAMPLE"
            let strSize = str.size(withAttributes: attrs)
            str.draw(at: CGPoint(x: (size.width - strSize.width) / 2, y: (size.height - strSize.height) / 2), withAttributes: attrs)
        }
        return image.jpegData(compressionQuality: 0.8) ?? Data()
    }

    private func uploadSampleImage() async {
        let fileData = makeSampleImageData()
        await MainActor.run { sampleUploading = true; sampleProgress = 0 }
        addLog("[upload] Sample image start (\(fileData.count) bytes)")

        let startCmd = guide01GifTextUploadImage(imageId: 0, fileData: fileData)
        ble.writeFile(startCmd)
        try? await Task.sleep(nanoseconds: 100_000_000)

        let chunkSize = max(ble.negotiatedMTU - 12, 100)
        let totalChunks = (fileData.count + chunkSize - 1) / chunkSize
        for i in 0..<totalChunks {
            let offset = i * chunkSize
            let chunk = fileData[offset..<min(offset + chunkSize, fileData.count)]
            let cmd = guide01GifTextUploadImageData(totalPackets: UInt16(totalChunks), currentIndex: UInt16(i), data: Data(chunk))
            ble.writeFile(cmd)
            await MainActor.run { sampleProgress = Double(i + 1) / Double(totalChunks) }
            try? await Task.sleep(nanoseconds: 10_000_000)
        }

        await MainActor.run { sampleUploading = false }
        addLog("[upload] Sample image complete \(totalChunks) chunks")
    }

    private func sendSampleDisplay(showStatusBar: Bool) {
        let center: UInt16 = 0xFFFF
        let typeImage = Guide01GifText.elementTypeImage
        let typeText  = Guide01GifText.elementTypeText
        let items: [Guide01DisplayItem] = [
            Guide01DisplayItem(layerId: 0, type: typeImage, x: center, y: center, resourceId: 0),
            Guide01DisplayItem(layerId: 1, type: typeText, x: 10,  y: 10,  fontSize: 64, colorR: 255, colorG: 0,   colorB: 0,   text: "Hello123\nline2"),
            Guide01DisplayItem(layerId: 2, type: typeText, x: 220, y: 170, fontSize: 48, colorR: 0,   colorG: 255, colorB: 0,   text: "Hello123 あいう"),
            Guide01DisplayItem(layerId: 3, type: typeText, x: 390, y: 280, fontSize: 32, colorR: 0,   colorG: 0,   colorB: 255, text: "Hello123"),
        ]
        ble.writeGifTextDisplay(guide01GifTextDisplayElements(showStatusBar: showStatusBar, items: items))
        addLog("[display] sample sent (statusBar=\(showStatusBar))")
    }
}
