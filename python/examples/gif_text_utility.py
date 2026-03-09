"""GIF Text ユーティリティ: アップロード・クエリ・削除・クローズ

実行方法:
    python examples/gif_text_utility.py --device GUIDE01-7944 upload-gif --gif-id 0 --file foo.gif
    python examples/gif_text_utility.py --device GUIDE01-7944 upload-image --image-id 0 --file foo.jpg
    python examples/gif_text_utility.py --device GUIDE01-7944 query-gifs
    python examples/gif_text_utility.py --device GUIDE01-7944 query-images
    python examples/gif_text_utility.py --device GUIDE01-7944 remove --layer-id 0
    python examples/gif_text_utility.py --device GUIDE01-7944 close
"""
import asyncio
import argparse
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).parent.parent))
sys.path.insert(0, str(Path(__file__).parent))

import guide01_protocol as g01
from common.ble_client import Guide01BleClient, execute_with_device

MTU         = 512
CHUNK_GAP   = 0.01
NOTIFY_WAIT = 5.0  # query レスポンス待ち時間 (秒)


async def upload_file(client: Guide01BleClient, start_cmd: bytes, file_data: bytes, label: str):
    chunk_size   = max(MTU - 12, 100)
    total_chunks = (len(file_data) + chunk_size - 1) // chunk_size

    print(f"[gif_text_utility] {label} upload start: {len(file_data)} bytes, {total_chunks} chunks")
    await client.write(g01.UUIDs.FILE, start_cmd)
    await asyncio.sleep(0.1)

    for i in range(total_chunks):
        offset = i * chunk_size
        chunk  = file_data[offset:offset + chunk_size]

        if label == "gif":
            cmd = g01.gif_text_upload_gif_data(total_chunks, i, chunk)
        else:
            cmd = g01.gif_text_upload_image_data(total_chunks, i, chunk)

        await client.write(g01.UUIDs.FILE, cmd)
        print(f"[gif_text_utility] chunk [{i+1}/{total_chunks}]")
        if i < total_chunks - 1:
            await asyncio.sleep(CHUNK_GAP)

    print(f"[gif_text_utility] {label} upload complete")


async def cmd_upload_gif(client: Guide01BleClient, gif_id: int, file_path: Path):
    file_data = file_path.read_bytes()
    rc = g01.gif_text_validate_gif_upload(gif_id, len(file_data))
    if rc != 0:
        raise ValueError(f"[gif_text_utility] validate error: {rc} (gif_id={gif_id}, size={len(file_data)})")
    start_cmd = g01.gif_text_upload_gif(gif_id, file_data)
    await upload_file(client, start_cmd, file_data, "gif")


async def cmd_upload_image(client: Guide01BleClient, image_id: int, file_path: Path):
    file_data = file_path.read_bytes()
    rc = g01.gif_text_validate_image_upload(image_id, len(file_data))
    if rc != 0:
        raise ValueError(f"[gif_text_utility] validate error: {rc} (image_id={image_id}, size={len(file_data)})")
    start_cmd = g01.gif_text_upload_image(image_id, file_data)
    await upload_file(client, start_cmd, file_data, "image")


def _parse_status_notify(cmd: int, raw: bytes, label: str) -> list | None:
    """0x33 (GIF) / 0x43 (Image) ステータス応答をパース。
    0x33 単一照会: len=11  [cmd, gif_id, status, file_size(4), md5_tail(4)]
    0x33 全照会 / 0x43:    [cmd, count, {id, status, file_size(4), md5_tail(4)} * count]
    """
    if cmd == g01.GIF_TEXT_CMD_GIF_STATUS_QUERY and len(raw) == 11:
        # 0x33 単一照会レスポンス
        try:
            item = g01.gif_text_parse_single_gif_status_response(raw)
            return [item]
        except RuntimeError:
            return None
    try:
        return g01.gif_text_parse_status_response(raw)
    except RuntimeError:
        return None


def _print_status_items(items: list | None, label: str) -> None:
    if items is None:
        print(f"[gif_text_utility] {label} parse error")
        return
    print(f"[gif_text_utility] {label}: {len(items)} items")
    for item in items:
        exists = "uploaded" if item['status'] == 1 else "not_exists"
        size   = f"{item['file_size']}B" if item['file_size'] else "-"
        print(f"  id={item['id']}  {exists}  size={size}  md5={item['md5_tail']}")


def make_notify_handler(label: str) -> tuple:
    received = asyncio.Event()

    def on_notify(_handle, data: bytearray):
        raw = bytes(data)
        cmd = raw[0] if raw else 0
        gif_cmds   = {g01.GIF_TEXT_CMD_GIF_UPLOAD_START, g01.GIF_TEXT_CMD_GIF_STATUS_QUERY}
        image_cmds = {g01.GIF_TEXT_CMD_IMAGE_UPLOAD_START, g01.GIF_TEXT_CMD_IMAGE_STATUS_QUERY}
        if cmd not in gif_cmds | image_cmds:
            return
        if cmd in {g01.GIF_TEXT_CMD_GIF_STATUS_QUERY, g01.GIF_TEXT_CMD_IMAGE_STATUS_QUERY}:
            items = _parse_status_notify(cmd, raw, label)
            _print_status_items(items, label)
        elif cmd in {g01.GIF_TEXT_CMD_GIF_UPLOAD_START, g01.GIF_TEXT_CMD_IMAGE_UPLOAD_START}:
            result = g01.gif_text_parse_upload_response(raw)
            print(f"[gif_text_utility] upload result: {result}")
        received.set()

    return on_notify, received


async def cmd_query_gif(client: Guide01BleClient, gif_id: int):
    handler, received = make_notify_handler(f"GIF[{gif_id}]")
    await client.start_notify(g01.UUIDs.FILE, handler)
    print(f"[gif_text_utility] query gif id={gif_id}")
    await client.write(g01.UUIDs.FILE, g01.gif_text_status_query_gif(gif_id))
    try:
        await asyncio.wait_for(received.wait(), timeout=NOTIFY_WAIT)
    except asyncio.TimeoutError:
        print("[gif_text_utility] no response (timeout)")
    await client.stop_notify(g01.UUIDs.FILE)


async def cmd_query_gifs(client: Guide01BleClient):
    handler, received = make_notify_handler("GIFs")
    await client.start_notify(g01.UUIDs.FILE, handler)
    print("[gif_text_utility] query all GIFs")
    await client.write(g01.UUIDs.FILE, g01.gif_text_status_query_all_gifs())
    try:
        await asyncio.wait_for(received.wait(), timeout=NOTIFY_WAIT)
    except asyncio.TimeoutError:
        print("[gif_text_utility] no response (timeout)")
    await client.stop_notify(g01.UUIDs.FILE)


async def cmd_query_images(client: Guide01BleClient):
    handler, received = make_notify_handler("Images")
    await client.start_notify(g01.UUIDs.FILE, handler)
    print("[gif_text_utility] query images")
    await client.write(g01.UUIDs.FILE, g01.gif_text_status_query_images())
    try:
        await asyncio.wait_for(received.wait(), timeout=NOTIFY_WAIT)
    except asyncio.TimeoutError:
        print("[gif_text_utility] no response (timeout)")
    await client.stop_notify(g01.UUIDs.FILE)


async def cmd_remove(client: Guide01BleClient, layer_id: int):
    print(f"[gif_text_utility] remove layer_id={layer_id}")
    await client.write(g01.UUIDs.GIF_TEXT_DISPLAY, g01.gif_text_remove_element(layer_id))
    print("[gif_text_utility] sent")


async def cmd_close(client: Guide01BleClient):
    print("[gif_text_utility] close page")
    await client.write(g01.UUIDs.GIF_TEXT_DISPLAY, g01.gif_text_close_page())
    print("[gif_text_utility] sent")


def build_parser() -> argparse.ArgumentParser:
    parser = argparse.ArgumentParser(description="GUIDE01 GIF Text ユーティリティ")
    parser.add_argument("--device", type=str, default="GUIDE01", help="デバイス名  デフォルト: GUIDE01")
    parser.add_argument("--scan-timeout", type=float, default=30.0, help="スキャンタイムアウト秒数")

    sub = parser.add_subparsers(dest="action", required=True)

    p = sub.add_parser("upload-gif", help="GIF ファイルをアップロード")
    p.add_argument("--gif-id",  type=int, required=True, help="GIF ID (0-9)")
    p.add_argument("--file",    type=Path, required=True, help="GIF ファイルパス")

    p = sub.add_parser("upload-image", help="画像ファイルをアップロード")
    p.add_argument("--image-id", type=int, required=True, help="Image ID (0-4)")
    p.add_argument("--file",     type=Path, required=True, help="画像ファイルパス")

    p = sub.add_parser("query-gif", help="GIF 単一ステータスを問い合わせ")
    p.add_argument("--gif-id", type=int, required=True, help="GIF ID (0-9)")

    sub.add_parser("query-gifs",   help="全 GIF のステータスを問い合わせ (0xFF)")
    sub.add_parser("query-images", help="全 Image のステータスを問い合わせ")

    p = sub.add_parser("remove", help="レイヤーを削除")
    p.add_argument("--layer-id", type=int, required=True, help="削除する Layer ID")

    sub.add_parser("close", help="GIF Text ページを閉じる")

    return parser


async def main():
    parser = build_parser()
    args   = parser.parse_args()

    if args.action == "upload-gif" and not args.file.exists():
        print(f"[error] file not found: {args.file}", file=sys.stderr)
        sys.exit(1)
    if args.action == "upload-image" and not args.file.exists():
        print(f"[error] file not found: {args.file}", file=sys.stderr)
        sys.exit(1)

    async def operation(client: Guide01BleClient):
        if args.action == "upload-gif":
            await cmd_upload_gif(client, args.gif_id, args.file)
        elif args.action == "upload-image":
            await cmd_upload_image(client, args.image_id, args.file)
        elif args.action == "query-gif":
            await cmd_query_gif(client, args.gif_id)
        elif args.action == "query-gifs":
            await cmd_query_gifs(client)
        elif args.action == "query-images":
            await cmd_query_images(client)
        elif args.action == "remove":
            await cmd_remove(client, args.layer_id)
        elif args.action == "close":
            await cmd_close(client)

    try:
        await execute_with_device(
            device_name=args.device,
            operation=operation,
            scan_timeout=args.scan_timeout,
        )
    except Exception as e:
        print(f"[error] {e}", file=sys.stderr)
        sys.exit(1)


if __name__ == "__main__":
    asyncio.run(main())
