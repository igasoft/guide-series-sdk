"""天気情報送信スクリプト

実行方法:
    python examples/weather.py --device GUIDE01-7944
"""
import asyncio
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).parent.parent))
sys.path.insert(0, str(Path(__file__).parent))

import guide01_protocol as g01
from common.cli import create_base_parser
from common.ble_client import execute_with_device, Guide01BleClient

TEMPERATURE = "22C"


async def weather_operation(client: Guide01BleClient):
    print(f"[weather] {TEMPERATURE}")
    data = g01.weather(TEMPERATURE)
    await client.write(g01.UUIDs.WEATHER, data)
    print("[weather] sent")


async def main():
    parser = create_base_parser("GUIDE01 デバイスに天気情報を送信")
    args = parser.parse_args()

    try:
        await execute_with_device(
            device_name=args.device,
            operation=weather_operation,
            scan_timeout=args.scan_timeout,
        )
    except Exception as e:
        print(f"[error] {e}", file=sys.stderr)
        sys.exit(1)


if __name__ == "__main__":
    asyncio.run(main())
