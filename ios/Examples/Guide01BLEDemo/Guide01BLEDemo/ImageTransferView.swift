import SwiftUI
import UIKit
import UniformTypeIdentifiers

private let targetWidth = 624
private let targetHeight = 405

private let qualityPresets: [(String, Int)] = [
    ("Low", 30),
    ("Medium", 60),
    ("High", 80),
    ("Custom", -1),
]

private func resizeToContain(_ image: UIImage, maxW: Int, maxH: Int) -> UIImage {
    let scaleW = CGFloat(maxW) / image.size.width
    let scaleH = CGFloat(maxH) / image.size.height
    let scale = min(scaleW, scaleH)
    if scale >= 1.0 { return image }
    let newSize = CGSize(
        width: max(1, (image.size.width * scale).rounded()),
        height: max(1, (image.size.height * scale).rounded())
    )
    let format = UIGraphicsImageRendererFormat()
    format.scale = 1.0
    let renderer = UIGraphicsImageRenderer(size: newSize, format: format)
    return renderer.image { _ in image.draw(in: CGRect(origin: .zero, size: newSize)) }
}

struct ImageTransferView: View {
    @ObservedObject var ble: BLEManager
    @State private var showFilePicker = false
    @State private var sourceImage: UIImage? = nil
    @State private var previewImage: UIImage? = nil
    @State private var jpegData: Data? = nil
    @State private var isSending = false
    @State private var progress: Double = 0
    @State private var qualityPresetIndex = 2
    @State private var quality: Double = 80

    var body: some View {
        ScrollView {
            VStack(spacing: 16) {
                CardSection(title: "Select Image") {
                    VStack(spacing: 12) {
                        Button(action: { showFilePicker = true }) {
                            Label("Pick JPEG", systemImage: "photo.on.rectangle")
                                .frame(maxWidth: .infinity)
                                .padding()
                        }
                        .fileImporter(isPresented: $showFilePicker, allowedContentTypes: [.jpeg]) { result in
                            loadFromFileResult(result)
                        }

                        if let image = previewImage ?? sourceImage {
                            Image(uiImage: image)
                                .resizable()
                                .scaledToFit()
                                .frame(maxHeight: 200)

                            if let data = jpegData {
                                Text("\(Int(image.size.width))x\(Int(image.size.height))  JPEG: \(data.count) bytes")
                                    .font(.caption)
                                    .foregroundColor(.secondary)
                            }
                        } else {
                            Text("No image selected")
                                .foregroundColor(.secondary)
                                .frame(height: 100)
                        }
                    }
                }

                CardSection(title: "Quality") {
                    VStack(spacing: 8) {
                        Picker("Preset", selection: $qualityPresetIndex) {
                            ForEach(0..<qualityPresets.count, id: \.self) { i in
                                Text(qualityPresets[i].0).tag(i)
                            }
                        }
                        .pickerStyle(.segmented)
                        .onChange(of: qualityPresetIndex) { idx in
                            let preset = qualityPresets[idx].1
                            if preset > 0 { quality = Double(preset) }
                            reencodeIfNeeded()
                        }

                        HStack {
                            Text("Quality")
                            Spacer()
                            Text("\(Int(quality))").foregroundColor(.secondary)
                        }
                        Slider(value: $quality, in: 1...100, step: 1) { editing in
                            if !editing { reencodeIfNeeded() }
                        }
                        .onChange(of: quality) { _ in
                            let preset = qualityPresets[qualityPresetIndex].1
                            if preset > 0 && Int(quality) != preset {
                                qualityPresetIndex = qualityPresets.count - 1
                            }
                        }
                    }
                }

                CardSection(title: "Send Image") {
                    VStack(spacing: 12) {
                        Button(action: {
                            Task { await sendImage() }
                        }) {
                            Text("Send")
                                .frame(maxWidth: .infinity)
                                .padding()
                        }
                        .disabled(!ble.isConnected || isSending || jpegData == nil)

                        if isSending {
                            VStack(spacing: 4) {
                                ProgressView(value: progress)
                                Text("\(Int(progress * 100))%")
                                    .font(.caption)
                                    .foregroundColor(.secondary)
                            }
                        }
                    }
                }

                CardSection(title: "Clear Image") {
                    Button(action: { clearImage() }) {
                        Text("Clear Device Image")
                            .frame(maxWidth: .infinity)
                            .padding()
                    }
                    .disabled(!ble.isConnected)
                }
            }
            .padding()
        }
        .navigationTitle("Image Transfer")
        .navigationBarTitleDisplayMode(.inline)
    }

    private func loadFromFileResult(_ result: Result<URL, Error>) {
        switch result {
        case .success(let url):
            guard url.startAccessingSecurityScopedResource() else { return }
            defer { url.stopAccessingSecurityScopedResource() }
            guard let data = try? Data(contentsOf: url),
                  let image = UIImage(data: data) else { return }
            let resized = resizeToContain(image, maxW: targetWidth, maxH: targetHeight)
            sourceImage = resized
            reencode()
            ble.addLog("[image] loaded \(resized.size.width)x\(resized.size.height) jpeg=\(jpegData?.count ?? 0) bytes")
        case .failure(let error):
            ble.addLog("[image] picker error: \(error.localizedDescription)")
        }
    }

    private func reencodeIfNeeded() {
        guard sourceImage != nil else { return }
        reencode()
    }

    private func reencode() {
        guard let image = sourceImage else { return }
        let jpeg = image.jpegData(compressionQuality: CGFloat(quality) / 100.0)
        jpegData = jpeg
        if let jpeg = jpeg {
            previewImage = UIImage(data: jpeg)
        }
    }

    private func sendImage() async {
        guard let imageData = jpegData else { return }
        await MainActor.run { isSending = true; progress = 0 }

        guard let messages = guide01BuildImageMessages(imageData: imageData, mtu: ble.negotiatedMTU) else {
            ble.addLog("[image] build_image_messages failed")
            await MainActor.run { isSending = false }
            return
        }

        let total = messages.count
        ble.addLog("[image] sending \(total) messages (\(imageData.count) bytes, mtu=\(ble.negotiatedMTU))")

        clearImage()
        try? await Task.sleep(nanoseconds: 200_000_000)

        ble.writeFile(messages[0])
        try? await Task.sleep(nanoseconds: 200_000_000)

        for i in 1..<total {
            ble.writeFile(messages[i])
            await MainActor.run { progress = Double(i) / Double(total - 1) }
            try? await Task.sleep(nanoseconds: 12_000_000)
        }

        await MainActor.run { isSending = false }
    }

    private func clearImage() {
        ble.writeFile(Data([UInt8(Guide01Image.cmdClear)]))
    }
}

struct CardSection<Content: View>: View {
    let title: String
    let content: Content

    init(title: String, @ViewBuilder content: () -> Content) {
        self.title = title
        self.content = content()
    }

    var body: some View {
        VStack(alignment: .leading, spacing: 12) {
            Text(title).font(.headline)
            content
        }
        .frame(maxWidth: .infinity, alignment: .leading)
        .padding()
        .background(Color(UIColor.systemBackground))
        .cornerRadius(12)
        .shadow(color: .black.opacity(0.08), radius: 4, x: 0, y: 2)
    }
}
