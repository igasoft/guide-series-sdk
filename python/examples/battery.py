"""バッテリー残量確認スクリプト

実行方法:
    python examples/battery.py --device GUIDE01-7944
"""
import asyncio
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).parent.parent))
sys.path.insert(0, str(Path(__file__).parent))

import guide01_protocol as g01
from common.ble_client import Guide01BleClient, execute_with_device
from common.cli import create_base_parser


async def battery_operation(client: Guide01BleClient):
    level_data = await client.read(g01.UUIDs.BATTERY_LEVEL)
    level = g01.parse_battery_response(bytes(level_data))["level"]
    print(f"[battery] guide01 : {level}%")

    try:
        box_data = await client.read(g01.UUIDs.BOX_BATTERY)
        box_level = g01.parse_battery_response(bytes(box_data))["level"]
        print(f"[battery] box   : {box_level}%")
    except Exception:
        pass


async def main():
    parser = create_base_parser("GUIDE01 デバイスのバッテリー残量を確認")
    args = parser.parse_args()

    try:
        await execute_with_device(
            device_name=args.device,
            operation=battery_operation,
            scan_timeout=args.scan_timeout,
        )
    except Exception as e:
        print(f"[error] {e}", file=sys.stderr)
        sys.exit(1)


if __name__ == "__main__":
    asyncio.run(main())
