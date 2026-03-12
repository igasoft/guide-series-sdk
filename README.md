#GUIDE01 SDK

GUIDE01 向け SDK
C ライブラリ (clib) をコアとし、Python / Android / iOS の各プラットフォーム向けラッパーを提供します。

## ディレクトリ構成

```
guide01-protocol/
├── libs/                          # ビルド済みバイナリ
│   ├── android/
│   │   ├── arm64-v8a/libguide01_protocol.so
│   │   └── x86_64/libguide01_protocol.so
│   ├── ios/
│   │   └── Guide01Protocol.xcframework/  # iOS/macOS/Simulator
│   ├── macos/
│   │   └── libguide01_protocol.dylib
│   └── include/
│       └── guide01_protocol.h     # 公開ヘッダー
│
├── python/                        # Python ラッパー (ctypes)
│   ├── guide01_protocol/          # パッケージ
│   └── examples/                  # サンプルスクリプト
│
├── android/                       # Android SDK (JNI)
│   ├── guide01sdk/                # AAR ライブラリモジュール
│   └── examples/                  # デモアプリ (Jetpack Compose)
│
├── ios/                           # iOS/macOS SDK (Swift)
│   ├── Guide01SDK/                # Swift Package
│   │   ├── Package.swift
│   │   └── Sources/Guide01SDK/
│   └── Examples/
│       └── Guide01BLEDemo/        # デモアプリ (SwiftUI)
│
└── docs/
    └── screenshots/
```

## デモアプリ

### iOS — Guide01BLEDemo

BLE スキャン・接続・各種機能の動作確認アプリ。

<img src="docs/screenshots/ios_ble_demo_scan.png" width="280" alt="スキャン画面">
<img src="docs/screenshots/ios_ble_demo_features.png" width="280" alt="機能一覧画面">

## ビルド方法

### Python

```bash
cd python
pip install -r requirements.txt

# バージョン確認
python examples/test_protocol.py

# BLE サンプル (デバイス要接続)
python examples/battery.py --device GUIDE01-1234
```

デフォルトのライブラリパス: `libs/macos/libguide01_protocol.dylib`
環境変数 `GUIDE01_PROTOCOL_LIB` で上書き可能。

```bash
GUIDE01_PROTOCOL_LIB=/path/to/libguide01_protocol.dylib python examples/battery.py
```

### Android

Android Studio でプロジェクトを開く:

```
android/
```

SDK ライブラリ単体のビルド:

```bash
cd android
./gradlew :guide01sdk:assembleRelease
```

デモアプリのビルド:

```bash
cd android/examples
./gradlew :app:assembleDebug
```

### iOS / Swift Package

Swift Package Manager でビルド:

```bash
cd ios/Guide01SDK
swift build
```

Xcode でデモアプリを開く:

```
ios/Examples/Guide01BLEDemo/Guide01BLEDemo.xcodeproj
```

## バージョン

| コンポーネント | バージョン |
|---|---|
| clib (guide01_protocol) | 1.0.1 |
| Python SDK | 1.0.1 |
| Android SDK | 1.0.1 |
| iOS SDK | 1.0.1 |
