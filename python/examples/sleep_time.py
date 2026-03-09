"""スリープ時間設定スクリプト

実行方法:
    python examples/sleep_time.py --device GUIDE01-7944
"""
import asyncio
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).parent.parent))
sys.path.insert(0, str(Path(__file__).parent))

import guide01_protocol as g01
from common.ble_client import Guide01BleClient, execute_with_device
from common.cli import create_base_parser

SECONDS = 300  # スリープ時間 (秒)  0 = 常時オン


async def sleep_time_operation(client: Guide01BleClient):
    print(f"[sleep_time] {SECONDS}s")
    await client.write(g01.UUIDs.SLEEP_TIME, g01.set_sleep_time(SECONDS))
    print("[sleep_time] done")

    try:
        current = g01.parse_sleep_time(bytes(await client.read(g01.UUIDs.SLEEP_TIME)))
        print(f"[sleep_time] verified: {current}s")
    except Exception:
        pass


async def main():
    parser = create_base_parser("GUIDE01 デバイスのスリープ時間を設定")
    args = parser.parse_args()

    try:
        await execute_with_device(
            device_name=args.device,
            operation=sleep_time_operation,
            scan_timeout=args.scan_timeout,
        )
    except Exception as e:
        print(f"[error] {e}", file=sys.stderr)
        sys.exit(1)


if __name__ == "__main__":
    asyncio.run(main())
