"""タッチイベント受信スクリプト

実行方法:
    python examples/touch_event.py --device GUIDE01-7944
"""
import asyncio
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).parent.parent))
sys.path.insert(0, str(Path(__file__).parent))

import guide01_protocol as g01
from common.cli import create_base_parser
from common.ble_client import execute_with_device, Guide01BleClient

DURATION = 60.0  # 受信時間 (秒)

# CMD characteristic UUID (touch event notify)
CMD_UUID = "c1329ce5-b463-31a5-8b78-bd220c1480cd"

TOUCH_NAMES = {
    g01.TOUCH_SINGLE_CLICK:  "single_click",
    g01.TOUCH_DOUBLE_CLICK:  "double_click",
    g01.TOUCH_SWIPE_FORWARD: "swipe_forward",
    g01.TOUCH_SWIPE_BACK:    "swipe_back",
    g01.TOUCH_LONG_PRESS:    "long_press",
}


async def touch_event_operation(client: Guide01BleClient):
    print(f"[touch_event] listening for {DURATION}s... (Ctrl+C to stop)")

    def on_notify(_handle, data: bytearray):
        raw = bytes(data)
        if len(raw) < 1:
            return
        if raw[0] == g01.NOTIFY_TOUCH_EVENT:
            try:
                result = g01.parse_touch_event(raw)
                page  = f"0x{result['page_id']:02x}"
                event = TOUCH_NAMES.get(result["touch_event"], f"0x{result['touch_event']:02x}")
                print(f"[touch_event] page={page}  event={event}")
            except RuntimeError as e:
                print(f"[touch_event] parse error: {e}")
        else:
            print(f"[touch_event] unknown notify (len={len(raw)})")

    await client.start_notify(CMD_UUID, on_notify)
    print("[touch_event] notify started")

    try:
        await asyncio.sleep(DURATION)
    except asyncio.CancelledError:
        pass

    await client.stop_notify(CMD_UUID)
    print("[touch_event] notify stopped")


async def main():
    parser = create_base_parser("GUIDE01 デバイスのタッチイベントを受信")
    args = parser.parse_args()

    try:
        await execute_with_device(
            device_name=args.device,
            operation=touch_event_operation,
            scan_timeout=args.scan_timeout,
        )
    except KeyboardInterrupt:
        print("\n[touch_event] interrupted")
    except Exception as e:
        print(f"[error] {e}", file=sys.stderr)
        sys.exit(1)


if __name__ == "__main__":
    asyncio.run(main())
