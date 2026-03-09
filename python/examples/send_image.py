"""画像送信スクリプト

実行方法:
    python examples/send_image.py --device GUIDE01-7944
"""
import asyncio
import io
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).parent.parent))
sys.path.insert(0, str(Path(__file__).parent))

try:
    from PIL import Image
except ImportError:
    print("[error] Pillow が必要です: pip install Pillow", file=sys.stderr)
    sys.exit(1)

import guide01_protocol as g01
from common.ble_client import Guide01BleClient, execute_with_device
from common.cli import create_base_parser

IMAGE_PATH = Path(__file__).parent / "img" / "img.jpg"
WIDTH      = 624        # None = リサイズしない
HEIGHT     = 405        # None = リサイズしない
QUALITY    = 80
MTU      = 512
INTERVAL = 0.01       # チャンク送信間隔 (秒)


async def send_image_operation(client: Guide01BleClient, jpeg_data: bytes):
    messages = g01.build_image_messages(jpeg_data, MTU)
    total = len(messages)
    print(f"[send_image] {total} messages  ({len(jpeg_data)} bytes)")
    for i, msg in enumerate(messages):
        await client.write(g01.UUIDs.FILE, msg)
        print(f"[send_image] [{i+1}/{total}]")
        if i < total - 1:
            await asyncio.sleep(INTERVAL)
    print("[send_image] done")


async def main():
    parser = create_base_parser("GUIDE01 デバイスに画像を送信")
    args = parser.parse_args()

    if not Path(IMAGE_PATH).exists():
        print(f"[error] ファイルが見つかりません: {IMAGE_PATH}", file=sys.stderr)
        sys.exit(1)

    with Image.open(IMAGE_PATH) as img:
        img = img.convert("RGB")
        if WIDTH and HEIGHT:
            img = img.resize((WIDTH, HEIGHT), Image.LANCZOS)
        w, h = img.size
        buf = io.BytesIO()
        img.save(buf, format="JPEG", quality=QUALITY)
        jpeg_data = buf.getvalue()

    print(f"[send_image] {IMAGE_PATH}  {w}x{h}  {len(jpeg_data)} bytes")

    try:
        await execute_with_device(
            device_name=args.device,
            operation=lambda c: send_image_operation(c, jpeg_data),
            scan_timeout=args.scan_timeout,
        )
    except Exception as e:
        print(f"[error] {e}", file=sys.stderr)
        sys.exit(1)


if __name__ == "__main__":
    asyncio.run(main())
