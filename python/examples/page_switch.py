"""ページ切替スクリプト

実行方法:
    python examples/page_switch.py --device GUIDE01-7944
"""
import asyncio
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).parent.parent))
sys.path.insert(0, str(Path(__file__).parent))

import guide01_protocol as g01
from common.ble_client import Guide01BleClient, execute_with_device
from common.cli import create_base_parser


async def page_switch_operation(client: Guide01BleClient):
    print("[page_switch] -> time")
    await client.write(g01.UUIDs.FILE, g01.page_switch_to_time())
    print("[page_switch] done")


async def main():
    parser = create_base_parser("GUIDE01 ページ切替デモ")
    args = parser.parse_args()

    try:
        await execute_with_device(
            device_name=args.device,
            operation=page_switch_operation,
            scan_timeout=args.scan_timeout,
        )
    except Exception as e:
        print(f"[error] {e}", file=sys.stderr)
        sys.exit(1)


if __name__ == "__main__":
    asyncio.run(main())
