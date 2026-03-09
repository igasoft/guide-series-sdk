"""GIF Text サンプル: 組み込み画像のアップロード・クエリ・表示

実行方法:
    python examples/gif_text_sample.py --device GUIDE01-7944 --step all
    python examples/gif_text_sample.py --device GUIDE01-7944 --step upload
    python examples/gif_text_sample.py --device GUIDE01-7944 --step query
    python examples/gif_text_sample.py --device GUIDE01-7944 --step display
    python examples/gif_text_sample.py --device GUIDE01-7944 --step display --no-status-bar
    python examples/gif_text_sample.py --device GUIDE01-7944 --step close

img/sample.jpg が存在する場合はそのファイルを使用します。
存在しない場合はサンプル画像を自動生成して img/sample.jpg に保存します。
"""
import asyncio
import argparse
import io
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).parent.parent))
sys.path.insert(0, str(Path(__file__).parent))

try:
    from PIL import Image, ImageDraw, ImageFont
except ImportError:
    print("[error] Pillow が必要です: pip install Pillow", file=sys.stderr)
    sys.exit(1)

import guide01_protocol as g01
from guide01_protocol._types import G01DisplayItem, G01RgbColor
from common.ble_client import Guide01BleClient, execute_with_device

IMAGE_ID   = 0
IMAGE_PATH = Path(__file__).parent / "img" / "sample.jpg"
MTU        = 512
CHUNK_GAP  = 0.01


def make_sample_image() -> bytes:
    width, height = 624, 405
    img  = Image.new("RGB", (width, height))
    draw = ImageDraw.Draw(img)

    for y in range(height):
        t = y / height
        r = int((0.10 + t * (0.01 - 0.10)) * 255)
        g = int((0.14 + t * (0.53 - 0.14)) * 255)
        b = int((0.49 + t * (0.82 - 0.49)) * 255)
        draw.line([(0, y), (width, y)], fill=(r, g, b))

    try:
        font = ImageFont.truetype("/System/Library/Fonts/Helvetica.ttc", 80)
    except Exception:
        font = ImageFont.load_default()

    text = "SAMPLE"
    bbox = draw.textbbox((0, 0), text, font=font)
    tw   = bbox[2] - bbox[0]
    th   = bbox[3] - bbox[1]
    draw.text(((width - tw) // 2, (height - th) // 2), text, fill=(255, 255, 255), font=font)

    buf = io.BytesIO()
    img.save(buf, format="JPEG", quality=80)
    return buf.getvalue()


def load_or_generate_image() -> bytes:
    if IMAGE_PATH.exists():
        print(f"[gif_text_sample] loading {IMAGE_PATH}")
        with Image.open(IMAGE_PATH) as img:
            img = img.convert("RGB").resize((624, 405), Image.LANCZOS)
            buf = io.BytesIO()
            img.save(buf, format="JPEG", quality=80)
            return buf.getvalue()

    print(f"[gif_text_sample] generating sample image -> {IMAGE_PATH}")
    data = make_sample_image()
    IMAGE_PATH.parent.mkdir(parents=True, exist_ok=True)
    IMAGE_PATH.write_bytes(data)
    return data


async def step_upload(client: Guide01BleClient):
    jpeg_data    = load_or_generate_image()
    chunk_size   = max(MTU - 12, 100)
    total_chunks = (len(jpeg_data) + chunk_size - 1) // chunk_size

    print(f"[gif_text_sample] image: {len(jpeg_data)} bytes, {total_chunks} chunks")

    start_cmd = g01.gif_text_upload_image(IMAGE_ID, jpeg_data)
    await client.write(g01.UUIDs.FILE, start_cmd)
    print(f"[gif_text_sample] upload start (image_id={IMAGE_ID})")
    await asyncio.sleep(0.1)

    for i in range(total_chunks):
        offset = i * chunk_size
        chunk  = jpeg_data[offset:offset + chunk_size]
        cmd    = g01.gif_text_upload_image_data(total_chunks, i, chunk)
        await client.write(g01.UUIDs.FILE, cmd)
        print(f"[gif_text_sample] chunk [{i+1}/{total_chunks}]")
        if i < total_chunks - 1:
            await asyncio.sleep(CHUNK_GAP)

    print("[gif_text_sample] upload complete")


async def step_query(client: Guide01BleClient):
    print("[gif_text_sample] query images")
    await client.write(g01.UUIDs.FILE, g01.gif_text_status_query_images())
    print("[gif_text_sample] sent")


async def step_display(client: Guide01BleClient, show_status_bar: bool):
    center = g01.GIF_TEXT_POS_CENTER

    img_item             = G01DisplayItem()
    img_item.layer_id    = 0
    img_item.type        = g01.GIF_TEXT_ELEMENT_TYPE_IMAGE
    img_item.x           = center
    img_item.y           = center
    img_item.resource_id = IMAGE_ID

    text_large           = G01DisplayItem()
    text_large.layer_id  = 1
    text_large.type      = g01.GIF_TEXT_ELEMENT_TYPE_TEXT
    text_large.x         = 50
    text_large.y         = 60
    text_large.font_size = 64
    text_large.color     = G01RgbColor(r=255, g=0, b=0)
    text_large.text      = b"Hello"

    text_mid             = G01DisplayItem()
    text_mid.layer_id    = 2
    text_mid.type        = g01.GIF_TEXT_ELEMENT_TYPE_TEXT
    text_mid.x           = 220
    text_mid.y           = 170
    text_mid.font_size   = 48
    text_mid.color       = G01RgbColor(r=0, g=255, b=0)
    text_mid.text        = b"Hello"

    text_small           = G01DisplayItem()
    text_small.layer_id  = 3
    text_small.type      = g01.GIF_TEXT_ELEMENT_TYPE_TEXT
    text_small.x         = 390
    text_small.y         = 280
    text_small.font_size = 32
    text_small.color     = G01RgbColor(r=0, g=0, b=255)
    text_small.text      = b"Hello"

    items       = [img_item, text_large, text_mid, text_small]
    display_cmd = g01.gif_text_display_elements(show_status_bar, items)
    await client.write(g01.UUIDs.GIF_TEXT_DISPLAY, display_cmd)
    print(f"[gif_text_sample] display sent (image + 3 diagonal texts, statusBar={show_status_bar})")


async def step_close(client: Guide01BleClient):
    print("[gif_text_sample] close page")
    await client.write(g01.UUIDs.GIF_TEXT_DISPLAY, g01.gif_text_close_page())
    print("[gif_text_sample] sent")


async def run_operation(client: Guide01BleClient, step: str, show_status_bar: bool):
    if step == "upload":
        await step_upload(client)
    elif step == "query":
        await step_query(client)
    elif step == "display":
        await step_display(client, show_status_bar)
    elif step == "close":
        await step_close(client)
    elif step == "all":
        await step_upload(client)
        await asyncio.sleep(0.5)
        await step_query(client)
        await asyncio.sleep(0.5)
        await step_display(client, show_status_bar)


async def main():
    parser = argparse.ArgumentParser(description="GUIDE01 GIF Text サンプル")
    parser.add_argument("--device",       type=str,   default="GUIDE01",  help="デバイス名  デフォルト: GUIDE01")
    parser.add_argument("--scan-timeout", type=float, default=30.0,       help="スキャンタイムアウト秒数")
    parser.add_argument(
        "--step",
        type=str,
        default="all",
        choices=["all", "upload", "query", "display", "close"],
        help="実行するステップ  デフォルト: all",
    )
    parser.add_argument("--no-status-bar", action="store_true", help="ステータスバーを非表示にする")
    args = parser.parse_args()

    show_status_bar = not args.no_status_bar

    try:
        await execute_with_device(
            device_name=args.device,
            operation=lambda c: run_operation(c, args.step, show_status_bar),
            scan_timeout=args.scan_timeout,
        )
    except Exception as e:
        print(f"[error] {e}", file=sys.stderr)
        sys.exit(1)


if __name__ == "__main__":
    asyncio.run(main())
