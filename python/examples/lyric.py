"""歌詞表示スクリプト

実行方法:
    python examples/lyric.py --device GUIDE01-7944
"""
import asyncio
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).parent.parent))
sys.path.insert(0, str(Path(__file__).parent))

import guide01_protocol as g01
from common.cli import create_base_parser
from common.ble_client import execute_with_device, Guide01BleClient

TITLE    = "Bohemian Rhapsody"
ARTIST   = "Queen"
INTERVAL = 5.0  # 歌詞送信間隔 (秒)

LYRICS = [
    ("Is this the real life?",  "Intro",               ""),
    ("Is this just fantasy?",   "Is this the real life?",  ""),
    ("Caught in a landslide,",  "Is this just fantasy?",   "Is this the real life?"),
    ("No escape from reality.", "Caught in a landslide,",  "Is this just fantasy?"),
    ("Open your eyes,",         "No escape from reality.", "Caught in a landslide,"),
]


async def lyric_operation(client: Guide01BleClient):
    print(f"[lyric] {TITLE} / {ARTIST}")
    await client.write(g01.UUIDs.LYRIC, g01.song_info(TITLE, ARTIST))
    await asyncio.sleep(0.5)

    for line1, line2, line3 in LYRICS:
        print(f"[lyric] {line1!r}")
        await client.write(g01.UUIDs.LYRIC, g01.lyric_data(line1, line2, line3))
        await asyncio.sleep(INTERVAL)

    await client.write(g01.UUIDs.LYRIC, g01.lyric_stop())
    print("[lyric] done")


async def main():
    parser = create_base_parser("GUIDE01 デバイスに歌詞を表示")
    args = parser.parse_args()

    try:
        await execute_with_device(
            device_name=args.device,
            operation=lyric_operation,
            scan_timeout=args.scan_timeout,
        )
    except Exception as e:
        print(f"[error] {e}", file=sys.stderr)
        sys.exit(1)


if __name__ == "__main__":
    asyncio.run(main())
