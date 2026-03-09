"""
BLE 不要 - プロトコルパケット構築の動作確認スクリプト

実行方法:
    cd projects/guide01-protocol/python
    python examples/test_protocol.py
"""
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).parent.parent))
import guide01_protocol as g01


def dump(label: str, data: bytes) -> None:
    print(f"[{label}] {len(data):3d} bytes: {data.hex()}")


def try_dump(label: str, fn, *args) -> None:
    try:
        dump(label, fn(*args))
    except RuntimeError as e:
        print(f"[{label}] skip: {e}")


def main() -> None:
    print(f"[version] guide01_protocol {g01.lib_version()}")
    print()

    # --- UUIDs ---
    print("[uuids]")
    print(f"  SERVICE          = {g01.UUIDs.SERVICE}")
    print(f"  SETTINGS_SERVICE = {g01.UUIDs.SETTINGS_SERVICE}")
    print(f"  MSG_NOTIFY       = {g01.UUIDs.MSG_NOTIFY}")
    print(f"  FILE             = {g01.UUIDs.FILE}")
    print(f"  WEATHER          = {g01.UUIDs.WEATHER}")
    print(f"  LYRIC            = {g01.UUIDs.LYRIC}")
    print(f"  GIF_TEXT_DISPLAY = {g01.UUIDs.GIF_TEXT_DISPLAY}")
    print(f"  BRIGHTNESS       = {g01.UUIDs.BRIGHTNESS}")
    print(f"  BATTERY_LEVEL    = {g01.UUIDs.BATTERY_LEVEL}")
    print(f"  SLEEP_TIME       = {g01.UUIDs.SLEEP_TIME}")
    print()

    # --- Notification ---
    dump("notification", g01.notification("LINE", "Alice", "こんにちは！"))
    print()

    # --- Settings ---
    try_dump("brightness/50", g01.brightness, 50)
    print()

    # --- Time ---
    dump("set_time", g01.set_time())
    dump("sleep_time/300", g01.set_sleep_time(300))
    print()

    # --- Weather ---
    dump("weather/22C", g01.weather("22C"))
    print()

    # --- Page Switch ---
    dump("page/time", g01.page_switch_to_time())
    print()

    # --- Lyric ---
    dump("lyric/song_info", g01.song_info("Bohemian Rhapsody", "Queen"))
    dump(
        "lyric/data",
        g01.lyric_data("Is this the real life?", "Is this just fantasy?", ""),
    )
    dump("lyric/stop", g01.lyric_stop())
    print()

    # --- Battery ---
    try_dump("battery/request", g01.battery_request)
    dummy = bytes([0x50, 0x01])
    print(f"[battery/parse] {g01.parse_battery_response(dummy)}")
    print()

    # --- GIF Text consts ---
    print(f"[gif_text] screen={g01.GIF_TEXT_SCREEN_WIDTH}x{g01.GIF_TEXT_SCREEN_HEIGHT}")
    print(f"[gif_text] max_gif_count={g01.GIF_TEXT_MAX_GIF_COUNT} max_image_count={g01.GIF_TEXT_MAX_IMAGE_COUNT}")
    print(f"[gif_text] validate_gif(0, 1024)={g01.gif_text_validate_gif_upload(0, 1024)}")
    print()

    # --- Touch consts ---
    print(f"[touch] notify_type=0x{g01.NOTIFY_TOUCH_EVENT:02x}")
    print(f"[touch] single=0x{g01.TOUCH_SINGLE_CLICK:02x} double=0x{g01.TOUCH_DOUBLE_CLICK:02x}")
    print()

    print("[test_protocol] OK")


if __name__ == "__main__":
    main()
