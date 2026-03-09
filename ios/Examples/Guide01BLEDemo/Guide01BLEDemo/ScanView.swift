import SwiftUI
import UIKit
import CoreBluetooth

struct ScanView: View {
    @StateObject private var ble = BLEManager()
    @State private var isShowingMainMenu = false

    var body: some View {
        NavigationView {
            VStack(spacing: 0) {
                statusBar
                List(ble.devices, id: \.identifier) { peripheral in
                    Button(action: {
                        ble.connect(peripheral)
                    }) {
                        DeviceRow(
                            name: peripheral.name ?? "Unknown",
                            id: String(peripheral.identifier.uuidString.prefix(8)),
                            rssi: ble.rssiMap[peripheral.identifier]
                        )
                    }
                    .foregroundColor(.primary)
                }
                .listStyle(.plain)
                logPanel
            }
            .navigationTitle("Guide01 BLE Demo")
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .navigationBarTrailing) {
                    Button(ble.state == .scanning ? "Stop" : "Scan") {
                        if ble.state == .scanning { ble.stopScan() }
                        else { ble.startScan() }
                    }
                }
            }
            .background(
                NavigationLink(
                    destination: MainMenuView(ble: ble),
                    isActive: $isShowingMainMenu
                ) {
                    EmptyView()
                }
                .hidden()
            )
            .onChange(of: ble.state) { newState in
                if newState == .connected {
                    isShowingMainMenu = true
                } else if newState == .idle {
                    isShowingMainMenu = false
                }
            }
        }
        .navigationViewStyle(.stack)
    }

    private var logPanel: some View {
        VStack(spacing: 0) {
            HStack {
                Text("Log")
                    .font(.caption2).bold()
                    .foregroundColor(.secondary)
                Spacer()
                Button("Clear") { ble.logs.removeAll() }
                    .font(.caption2)
            }
            .padding(.horizontal, 12)
            .padding(.vertical, 4)
            .background(Color(UIColor.secondarySystemBackground))

            ScrollViewReader { proxy in
                ScrollView {
                    LazyVStack(alignment: .leading, spacing: 1) {
                        ForEach(Array(ble.logs.enumerated()), id: \.offset) { idx, entry in
                            Text(entry)
                                .font(.system(size: 10, design: .monospaced))
                                .foregroundColor(.primary)
                                .frame(maxWidth: .infinity, alignment: .leading)
                                .padding(.horizontal, 12)
                                .id(idx)
                        }
                    }
                    .padding(.vertical, 4)
                }
                .frame(height: 220)
                .background(Color(UIColor.systemBackground))
                .onChange(of: ble.logs.count) { _ in
                    if let last = ble.logs.indices.last {
                        proxy.scrollTo(last, anchor: .bottom)
                    }
                }
            }
        }
    }

    private var statusBar: some View {
        HStack(spacing: 6) {
            Circle()
                .fill(stateColor)
                .frame(width: 8, height: 8)
            Text(ble.statusMessage)
                .font(.caption)
                .foregroundColor(.secondary)
            Spacer()
        }
        .padding(.horizontal, 16)
        .padding(.vertical, 8)
        .background(Color(UIColor.systemGroupedBackground))
    }

    private var stateColor: Color {
        switch ble.state {
        case .idle:       return .gray
        case .scanning:   return .blue
        case .connecting: return .orange
        case .connected:  return .green
        }
    }
}

struct DeviceRow: View {
    let name: String
    let id: String
    let rssi: Int?

    var body: some View {
        HStack {
            VStack(alignment: .leading, spacing: 2) {
                Text(name).font(.headline)
                Text(id).font(.caption).foregroundColor(.secondary)
            }
            Spacer()
            if let rssi = rssi {
                Text("\(rssi) dBm")
                    .font(.caption)
                    .foregroundColor(.secondary)
            }
        }
        .padding(.vertical, 4)
    }
}
