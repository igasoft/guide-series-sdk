// swift-tools-version: 5.9
import PackageDescription

let package = Package(
    name: "Guide01SDK",
    platforms: [.iOS(.v14), .macOS(.v13)],
    products: [
        .library(name: "Guide01SDK", targets: ["Guide01SDK"]),
    ],
    targets: [
        .binaryTarget(
            name: "Guide01Protocol",
            path: "../../libs/ios/Guide01Protocol.xcframework"
        ),
        .target(
            name: "Guide01SDK",
            dependencies: ["Guide01Protocol"],
            path: "Sources/Guide01SDK"
        ),
    ]
)
