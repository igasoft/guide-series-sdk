import SwiftUI
import UIKit
import CoreBluetooth

struct MainMenuView: View {
    @ObservedObject var ble: BLEManager

    var body: some View {
        ScrollView {
            VStack(spacing: 16) {
                featureMenuCard
            }
            .padding()
        }
        .navigationTitle(ble.connectedPeripheral?.name ?? "Features")
        .navigationBarTitleDisplayMode(.inline)
        .toolbar {
            ToolbarItem(placement: .navigationBarTrailing) {
                Button("Disconnect") { ble.disconnect() }
                    .foregroundColor(.red)
            }
        }
    }

    private var featureMenuCard: some View {
        VStack(alignment: .leading, spacing: 8) {
            Text("Features")
                .font(.headline)
                .padding(.horizontal, 4)

            VStack(spacing: 8) {
                NavigationLink(destination: StatusView(ble: ble)) {
                    MenuButtonLabel(title: "Status")
                }
                NavigationLink(destination: NotificationView(ble: ble)) {
                    MenuButtonLabel(title: "Notification")
                }
                NavigationLink(destination: LyricsView(ble: ble)) {
                    MenuButtonLabel(title: "Lyrics")
                }
                NavigationLink(destination: GifTextSampleView(ble: ble)) {
                    MenuButtonLabel(title: "GIF Text Sample")
                }
                NavigationLink(destination: GifTextView(ble: ble)) {
                    MenuButtonLabel(title: "GIF Text Utility")
                }
                NavigationLink(destination: ImageTransferView(ble: ble)) {
                    MenuButtonLabel(title: "Image Transfer")
                }
                NavigationLink(destination: TouchEventView(ble: ble)) {
                    MenuButtonLabel(title: "Touch Event")
                }
                NavigationLink(destination: ScreenModeView(ble: ble)) {
                    MenuButtonLabel(title: "Screen Mode")
                }
                Button(action: { ble.writeCmd(guide01PageSwitchToTime()) }) {
                    MenuButtonLabel(title: "Switch Time Page")
                }
                .disabled(!ble.isConnected)
            }
        }
        .padding()
    }
}

struct MenuButtonLabel: View {
    let title: String

    var body: some View {
        Text(title)
            .frame(maxWidth: .infinity)
            .padding()
            .background(Color.blue)
            .foregroundColor(.white)
            .cornerRadius(8)
    }
}
