"""時刻設定スクリプト

実行方法:
    python examples/set_time.py --device GUIDE01-7944
"""
import asyncio
import sys
import time
from pathlib import Path
from datetime import datetime

sys.path.insert(0, str(Path(__file__).parent.parent))
sys.path.insert(0, str(Path(__file__).parent))

import guide01_protocol as g01
from common.cli import create_base_parser
from common.ble_client import execute_with_device, Guide01BleClient


async def set_time_operation(client: Guide01BleClient):
    timestamp = int(time.time())
    dt = datetime.fromtimestamp(timestamp).strftime("%Y-%m-%d %H:%M:%S")
    print(f"[set_time] {dt}")
    await client.write(g01.UUIDs.SETTINGS_TIME, g01.set_time(timestamp))
    print("[set_time] done")


async def main():
    parser = create_base_parser("GUIDE01 デバイスに時刻を設定")
    args = parser.parse_args()

    try:
        await execute_with_device(
            device_name=args.device,
            operation=set_time_operation,
            scan_timeout=args.scan_timeout,
        )
    except Exception as e:
        print(f"[error] {e}", file=sys.stderr)
        sys.exit(1)


if __name__ == "__main__":
    asyncio.run(main())
