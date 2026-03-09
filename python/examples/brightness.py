"""明るさ設定スクリプト

実行方法:
    python examples/brightness.py --device GUIDE01-7944
"""
import asyncio
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).parent.parent))
sys.path.insert(0, str(Path(__file__).parent))

import guide01_protocol as g01
from common.cli import create_base_parser
from common.ble_client import execute_with_device, Guide01BleClient

VALUE = 80  # 明るさ値 (1-100)


async def brightness_operation(client: Guide01BleClient):
    print(f"[brightness] {VALUE}")
    await client.write(g01.UUIDs.BRIGHTNESS, g01.brightness(VALUE))
    print("[brightness] done")


async def main():
    parser = create_base_parser("GUIDE01 デバイスの明るさを設定")
    args = parser.parse_args()

    try:
        await execute_with_device(
            device_name=args.device,
            operation=brightness_operation,
            scan_timeout=args.scan_timeout,
        )
    except Exception as e:
        print(f"[error] {e}", file=sys.stderr)
        sys.exit(1)


if __name__ == "__main__":
    asyncio.run(main())
