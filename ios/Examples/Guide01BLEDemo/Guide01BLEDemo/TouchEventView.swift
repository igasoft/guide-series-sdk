import SwiftUI

struct TouchEventItem: Identifiable {
    let id = UUID()
    let timestamp: Date
    let event: Guide01TouchEvent

    var formattedTimestamp: String {
        let f = DateFormatter(); f.dateFormat = "HH:mm:ss.SSS"
        return f.string(from: timestamp)
    }

    var eventDescription: String {
        let e = event.touchEvent
        switch e {
        case Guide01Touch.singleClick:  return "Single Click"
        case Guide01Touch.doubleClick:  return "Double Click"
        case Guide01Touch.swipeForward: return "Swipe Forward"
        case Guide01Touch.swipeBack:    return "Swipe Back"
        case Guide01Touch.longPress:    return "Long Press"
        default: return "Unknown(\(e))"
        }
    }

    var detailDescription: String {
        "page:\(event.pageId)  event:\(event.touchEvent)"
    }
}

struct TouchEventView: View {
    @ObservedObject var ble: BLEManager
    @Environment(\.dismiss) private var dismiss
    @State private var eventHistory: [TouchEventItem] = []
    @State private var isListening = false

    var body: some View {
        VStack(spacing: 0) {
            HStack {
                Button("< Back") {
                    isListening = false
                    dismiss()
                }
                Spacer()
                Text("Touch Event").font(.headline)
                Spacer()
                Button("Clear") { eventHistory.removeAll() }
                    .disabled(eventHistory.isEmpty)
            }
            .padding()
            .background(Color(UIColor.systemGray6))

            VStack(spacing: 12) {
                Text(isListening ? "Listening..." : "Stopped")
                    .font(.system(.body, design: .monospaced))
                    .frame(maxWidth: .infinity, alignment: .leading)
                    .padding(.horizontal)

                HStack(spacing: 16) {
                    if !isListening {
                        Button("Start Listener") { isListening = true }
                            .buttonStyle(.borderedProminent)
                    } else {
                        Button("Stop Listener") { isListening = false }
                            .buttonStyle(.bordered)
                            .tint(.red)
                    }
                }
                .padding(.horizontal)
            }
            .padding(.vertical)

            Divider()

            if eventHistory.isEmpty {
                VStack(spacing: 16) {
                    Spacer()
                    Image(systemName: "hand.tap")
                        .font(.system(size: 60))
                        .foregroundColor(.gray)
                    Text("Waiting for touch events")
                        .font(.headline).foregroundColor(.gray)
                    Text("Touch the device to see events here")
                        .font(.subheadline).foregroundColor(.gray)
                        .multilineTextAlignment(.center)
                    Spacer()
                }
            } else {
                List {
                    ForEach(eventHistory) { item in
                        VStack(alignment: .leading, spacing: 6) {
                            Text(item.formattedTimestamp)
                                .font(.system(.caption, design: .monospaced))
                                .foregroundColor(.gray)
                            Text(item.eventDescription)
                                .font(.body).fontWeight(.medium)
                            Text(item.detailDescription)
                                .font(.system(.caption, design: .monospaced))
                                .foregroundColor(.secondary)
                        }
                        .padding(.vertical, 4)
                    }
                }
                .listStyle(.plain)
            }

            Spacer()
        }
        .navigationBarHidden(true)
        .onChange(of: ble.lastTouchEvent) { event in
            guard isListening, let event = event else { return }
            let item = TouchEventItem(timestamp: Date(), event: event)
            eventHistory.insert(item, at: 0)
            if eventHistory.count > 50 { eventHistory = Array(eventHistory.prefix(50)) }
        }
    }
}
