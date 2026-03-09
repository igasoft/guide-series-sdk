"""通知送信スクリプト

実行方法:
    python examples/notify.py --device GUIDE01-7944
"""
import asyncio
import sys
from pathlib import Path
from datetime import datetime

sys.path.insert(0, str(Path(__file__).parent.parent))
sys.path.insert(0, str(Path(__file__).parent))

import guide01_protocol as g01
from common.cli import create_base_parser
from common.ble_client import execute_with_device, Guide01BleClient

APP_NAME = "App"
TITLE    = "通知"
CONTENT  = "Hello from GUIDE01 SDK!"


async def notify_operation(client: Guide01BleClient):
    time = datetime.now().strftime("%Y%m%dT%H%M%S")
    print(f"[notify] {APP_NAME} / {TITLE} / {CONTENT}")
    await client.write(g01.UUIDs.MSG_NOTIFY, g01.notification(APP_NAME, TITLE, CONTENT, time))
    print("[notify] sent")


async def main():
    parser = create_base_parser("GUIDE01 デバイスに通知を送信")
    args = parser.parse_args()

    try:
        await execute_with_device(
            device_name=args.device,
            operation=notify_operation,
            scan_timeout=args.scan_timeout,
        )
    except Exception as e:
        print(f"[error] {e}", file=sys.stderr)
        sys.exit(1)


if __name__ == "__main__":
    asyncio.run(main())
