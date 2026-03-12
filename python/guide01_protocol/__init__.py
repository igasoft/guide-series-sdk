import ctypes
import time

from ._lib import lib as _lib
from ._types import (
    G01BatteryData,
    G01DisplayItem,
    G01GifTextStatusItem,
    G01GifTextStatusResponse,
    G01TouchEventData,
)

_touch = _lib.g01_get_touch_consts()
_gtxt  = _lib.g01_get_gif_text_consts()
_img   = _lib.g01_get_image_consts()


class UUIDs:
    SERVICE          = _lib.g01_get_ble_service_uuid().decode()
    SETTINGS_SERVICE = _lib.g01_get_ble_settings_service_uuid().decode()
    SETTINGS_TIME    = _lib.g01_get_ble_settings_time_char().decode()
    MSG_NOTIFY       = _lib.g01_get_ble_msg_notify_char().decode()
    FILE             = _lib.g01_get_ble_file_char().decode()
    BRIGHTNESS       = _lib.g01_get_ble_brightness_char().decode()
    BATTERY_LEVEL    = _lib.g01_get_ble_battery_level_char().decode()
    BATTERY_STATUS   = _lib.g01_get_ble_battery_status_char().decode()
    BOX_BATTERY      = _lib.g01_get_ble_box_battery_char().decode()
    WEATHER          = _lib.g01_get_ble_weather_char().decode()
    LYRIC            = _lib.g01_get_ble_lyric_char().decode()
    SLEEP_TIME       = _lib.g01_get_ble_sleep_time_char().decode()
    GIF_TEXT_DISPLAY = _lib.g01_get_ble_gif_text_display_char().decode()
    SERIAL_NUMBER    = _lib.g01_get_ble_serial_number_uuid().decode()
    FIRMWARE_REV     = _lib.g01_get_ble_firmware_revision_uuid().decode()
    HARDWARE_REV     = _lib.g01_get_ble_hardware_revision_uuid().decode()
    SOFTWARE_REV     = _lib.g01_get_ble_software_revision_uuid().decode()


def lib_version() -> str:
    return _lib.g01_get_version().decode()


def notification(name: str, title: str, content: str, time_str: str = "") -> bytes:
    return _lib.g01_notification(
        name.encode("utf-8"),
        title.encode("utf-8"),
        content.encode("utf-8"),
        time_str.encode("utf-8"),
    ).to_bytes()


def brightness(value: int) -> bytes:
    return _lib.g01_brightness(value).to_bytes()


def battery_request() -> bytes:
    buf = (ctypes.c_uint8 * 64)()
    n = _lib.g01_build_battery_request(buf, 64)
    if n < 0:
        raise RuntimeError(f"[guide01_protocol] battery_request error: {n}")
    return bytes(buf[:n])


def parse_battery_response(data: bytes) -> dict:
    arr = (ctypes.c_uint8 * len(data))(*data)
    out = G01BatteryData()
    rc = _lib.g01_parse_battery_response(arr, len(data), ctypes.byref(out))
    if rc < 0:
        raise RuntimeError(f"[guide01_protocol] parse_battery_response error: {rc}")
    return {"level": out.level, "is_charging": bool(out.is_charging)}


def weather(temperature: str = "") -> bytes:
    return _lib.g01_weather(temperature.encode("utf-8")).to_bytes()


def set_time(timestamp: int = None) -> bytes:
    if timestamp is None:
        timestamp = int(time.time())
    return _lib.g01_time_set(timestamp).to_bytes()


def page_switch_to_time() -> bytes:
    return _lib.g01_page_switch_to_time().to_bytes()


def song_info(title: str, artist: str) -> bytes:
    return _lib.g01_song_info(title.encode("utf-8"), artist.encode("utf-8")).to_bytes()

def lyric_data(line1: str = "", line2: str = "", line3: str = "") -> bytes:
    return _lib.g01_lyric_data(
        line1.encode("utf-8"), line2.encode("utf-8"), line3.encode("utf-8"),
    ).to_bytes()

def lyric_stop() -> bytes:
    return _lib.g01_lyric_stop().to_bytes()

def lyric_text_colors(
    title_r: int, title_g: int, title_b: int,
    prev_r: int, prev_g: int, prev_b: int,
    cur_r: int, cur_g: int, cur_b: int,
    next_r: int, next_g: int, next_b: int,
) -> bytes:
    return _lib.g01_lyric_text_colors(
        title_r, title_g, title_b,
        prev_r, prev_g, prev_b,
        cur_r, cur_g, cur_b,
        next_r, next_g, next_b,
    ).to_bytes()


def image_info(jpeg_data: bytes, md5_hex_bytes: bytes) -> bytes:
    arr = (ctypes.c_uint8 * len(jpeg_data))(*jpeg_data)
    md5_arr = (ctypes.c_uint8 * 32)(*md5_hex_bytes[:32])
    return _lib.g01_image_info(arr, len(jpeg_data), md5_arr).to_bytes()

def image_chunk(chunk_data: bytes, total_chunks: int, chunk_index: int) -> bytes:
    arr = (ctypes.c_uint8 * len(chunk_data))(*chunk_data)
    return _lib.g01_image_chunk(arr, len(chunk_data), total_chunks, chunk_index).to_bytes()

def _build_messages_with_free(lib_build_fn, lib_free_fn, *args) -> list:
    msgs_vp  = ctypes.c_void_p()
    sizes_vp = ctypes.c_void_p()
    count    = ctypes.c_size_t(0)
    rc = lib_build_fn(*args, ctypes.byref(msgs_vp), ctypes.byref(sizes_vp), ctypes.byref(count))
    if rc < 0:
        raise RuntimeError(f"[guide01_protocol] build error: {rc}")
    n         = count.value
    msgs_ptr  = ctypes.cast(msgs_vp,  ctypes.POINTER(ctypes.POINTER(ctypes.c_uint8)))
    sizes_ptr = ctypes.cast(sizes_vp, ctypes.POINTER(ctypes.c_size_t))
    result = [bytes(msgs_ptr[i][:sizes_ptr[i]]) for i in range(n)]
    lib_free_fn(msgs_vp, sizes_vp, n)
    return result


def build_image_messages(jpeg_data: bytes, mtu: int = 512) -> list:
    arr = (ctypes.c_uint8 * len(jpeg_data))(*jpeg_data)
    return _build_messages_with_free(
        _lib.g01_build_image_messages, _lib.g01_free_image_messages,
        arr, len(jpeg_data), mtu,
    )


def build_gif_text_gif_messages(gif_id: int, file_data: bytes, mtu: int = 512) -> list:
    arr = (ctypes.c_uint8 * len(file_data))(*file_data)
    return _build_messages_with_free(
        _lib.g01_build_gif_text_gif_messages, _lib.g01_free_gif_text_upload_messages,
        gif_id, arr, len(file_data), mtu,
    )


def build_gif_text_image_messages(image_id: int, file_data: bytes, mtu: int = 512) -> list:
    arr = (ctypes.c_uint8 * len(file_data))(*file_data)
    return _build_messages_with_free(
        _lib.g01_build_gif_text_image_messages, _lib.g01_free_gif_text_upload_messages,
        image_id, arr, len(file_data), mtu,
    )


NOTIFY_TOUCH_EVENT  = _touch.notify_type

TOUCH_SINGLE_CLICK  = _touch.single_click
TOUCH_DOUBLE_CLICK  = _touch.double_click
TOUCH_SWIPE_FORWARD = _touch.swipe_forward
TOUCH_SWIPE_BACK    = _touch.swipe_back
TOUCH_LONG_PRESS    = _touch.long_press


def parse_touch_event(data: bytes) -> dict:
    arr = (ctypes.c_uint8 * len(data))(*data)
    out = G01TouchEventData()
    rc  = _lib.g01_parse_touch_event(arr, len(data), ctypes.byref(out))
    if rc < 0:
        raise RuntimeError(f"[guide01_protocol] parse_touch_event error: {rc}")
    return {"page_id": out.page_id, "touch_event": out.touch_event}


GIF_TEXT_ELEMENT_TYPE_GIF      = _gtxt.element_type_gif
GIF_TEXT_ELEMENT_TYPE_IMAGE    = _gtxt.element_type_image
GIF_TEXT_ELEMENT_TYPE_TEXT     = _gtxt.element_type_text

GIF_TEXT_RESULT_READY          = _gtxt.result_ready
GIF_TEXT_RESULT_INVALID_ID     = _gtxt.result_invalid_id
GIF_TEXT_RESULT_FILE_TOO_LARGE = _gtxt.result_file_too_large
GIF_TEXT_RESULT_NO_STORAGE     = _gtxt.result_no_storage
GIF_TEXT_RESULT_MD5_FAILED     = _gtxt.result_md5_failed
GIF_TEXT_RESULT_WRITE_FAILED   = _gtxt.result_write_failed
GIF_TEXT_RESULT_PACKET_LOST    = _gtxt.result_packet_lost

GIF_TEXT_STATUS_NOT_EXISTS     = _gtxt.status_not_exists
GIF_TEXT_STATUS_UPLOADED       = _gtxt.status_uploaded

GIF_TEXT_SCREEN_WIDTH          = _gtxt.screen_width
GIF_TEXT_SCREEN_HEIGHT         = _gtxt.screen_height
GIF_TEXT_CONTENT_HEIGHT        = _gtxt.content_height
GIF_TEXT_POS_CENTER            = _gtxt.pos_center

GIF_TEXT_MAX_GIF_SIZE          = _gtxt.max_gif_size
GIF_TEXT_MAX_GIF_COUNT         = _gtxt.max_gif_count
GIF_TEXT_MAX_IMAGE_COUNT       = _gtxt.max_image_count

GIF_TEXT_CMD_GIF_UPLOAD_START  = _gtxt.cmd_gif_upload_start
GIF_TEXT_CMD_GIF_STATUS_QUERY  = _gtxt.cmd_gif_status_query
GIF_TEXT_CMD_IMAGE_UPLOAD_START = _gtxt.cmd_image_upload_start
GIF_TEXT_CMD_IMAGE_STATUS_QUERY = _gtxt.cmd_image_status_query


def gif_text_validate_gif_upload(gif_id: int, file_size: int) -> int:
    return _lib.g01_gif_text_validate_gif_upload(gif_id, file_size)

def gif_text_validate_image_upload(image_id: int, file_size: int) -> int:
    return _lib.g01_gif_text_validate_image_upload(image_id, file_size)


def gif_text_upload_gif(gif_id: int, file_data: bytes) -> bytes:
    if not file_data:
        raise ValueError(f"[guide01_protocol] file_data is empty")
    rc = gif_text_validate_gif_upload(gif_id, len(file_data))
    if rc != 0:
        raise ValueError(f"[guide01_protocol] gif_text_upload_gif validation error: {rc} (gif_id={gif_id}, size={len(file_data)})")
    arr = (ctypes.c_uint8 * len(file_data))(*file_data)
    return _lib.g01_gif_text_upload_gif(gif_id, arr, len(file_data)).to_bytes()

def gif_text_upload_image(image_id: int, file_data: bytes) -> bytes:
    if not file_data:
        raise ValueError(f"[guide01_protocol] file_data is empty")
    rc = gif_text_validate_image_upload(image_id, len(file_data))
    if rc != 0:
        raise ValueError(f"[guide01_protocol] gif_text_upload_image validation error: {rc} (image_id={image_id}, size={len(file_data)})")
    arr = (ctypes.c_uint8 * len(file_data))(*file_data)
    return _lib.g01_gif_text_upload_image(image_id, arr, len(file_data)).to_bytes()

def gif_text_upload_gif_data(total_packets: int, current_index: int, data: bytes) -> bytes:
    arr = (ctypes.c_uint8 * len(data))(*data)
    return _lib.g01_gif_text_upload_gif_data(total_packets, current_index, arr, len(data)).to_bytes()

def gif_text_upload_image_data(total_packets: int, current_index: int, data: bytes) -> bytes:
    arr = (ctypes.c_uint8 * len(data))(*data)
    return _lib.g01_gif_text_upload_image_data(total_packets, current_index, arr, len(data)).to_bytes()

def gif_text_display_gif_center(gif_id: int) -> bytes:
    return _lib.g01_gif_text_display_gif_center(gif_id).to_bytes()

def gif_text_display_gif_at(gif_id: int, x: int, y: int) -> bytes:
    return _lib.g01_gif_text_display_gif_at(gif_id, x, y).to_bytes()

def gif_text_display_gif_with_text(gif_id: int, text: str, text_y: int) -> bytes:
    return _lib.g01_gif_text_display_gif_with_text(gif_id, text.encode("utf-8"), text_y).to_bytes()

def gif_text_display_image_center(image_id: int) -> bytes:
    return _lib.g01_gif_text_display_image_center(image_id).to_bytes()

def gif_text_display_elements(show_status_bar: bool, items: list) -> bytes:
    arr = (G01DisplayItem * len(items))(*items)
    return _lib.g01_gif_text_display_elements(int(show_status_bar), arr, len(items)).to_bytes()

def gif_text_remove_element(layer_id: int) -> bytes:
    return _lib.g01_gif_text_remove_element(layer_id).to_bytes()

def gif_text_close_page() -> bytes:
    return _lib.g01_gif_text_close_page().to_bytes()

def gif_text_status_query_gif(gif_id: int) -> bytes:
    return _lib.g01_gif_text_status_query_gif(gif_id).to_bytes()

def gif_text_status_query_all_gifs() -> bytes:
    return _lib.g01_gif_text_status_query_all_gifs().to_bytes()

def gif_text_status_query_images() -> bytes:
    return _lib.g01_gif_text_status_query_images().to_bytes()


def gif_text_parse_upload_response(data: bytes) -> int:
    arr = (ctypes.c_uint8 * len(data))(*data)
    rc = _lib.g01_parse_gif_text_upload_response(arr, len(data))
    if rc < 0:
        raise RuntimeError(f"[guide01_protocol] gif_text_parse_upload_response error: {rc}")
    return rc


def gif_text_parse_status_response(data: bytes) -> list:
    arr = (ctypes.c_uint8 * len(data))(*data)
    out = G01GifTextStatusResponse()
    rc = _lib.g01_parse_gif_text_status_response(arr, len(data), ctypes.byref(out))
    if rc < 0:
        raise RuntimeError(f"[guide01_protocol] gif_text_parse_status_response error: {rc}")
    result = []
    for i in range(out.count):
        item = out.items[i]
        result.append({
            "id": item.id,
            "status": item.status,
            "file_size": item.file_size,
            "md5_tail": bytes(item.md5_tail).hex(),
        })
    return result


def gif_text_parse_single_gif_status_response(data: bytes) -> dict:
    """0x33 単一照会レスポンスをパース。
    フォーマット: [cmd(1), gif_id(1), status(1), file_size(4LE), md5_tail(4)] = 11 bytes
    """
    arr = (ctypes.c_uint8 * len(data))(*data)
    out = G01GifTextStatusItem()
    rc = _lib.g01_parse_gif_text_single_gif_status_response(arr, len(data), ctypes.byref(out))
    if rc < 0:
        raise RuntimeError(f"[guide01_protocol] gif_text_parse_single_gif_status_response error: {rc} ({data.hex()})")
    return {
        "id":        out.id,
        "status":    out.status,
        "file_size": out.file_size,
        "md5_tail":  bytes(out.md5_tail).hex(),
    }


def set_sleep_time(seconds: int) -> bytes:
    return _lib.g01_sleep_time_set(seconds).to_bytes()

def parse_sleep_time(data: bytes) -> int:
    arr = (ctypes.c_uint8 * len(data))(*data)
    rc = _lib.g01_sleep_time_parse(arr, len(data))
    if rc < 0:
        raise RuntimeError(f"[guide01_protocol] parse_sleep_time error: {rc}")
    return rc


# -- Image --
IMAGE_CMD_INFO       = _img.cmd_info
IMAGE_CMD_CHUNK      = _img.cmd_chunk
IMAGE_CMD_CLEAR      = _img.cmd_clear
IMAGE_CHUNK_OVERHEAD = _img.chunk_overhead


def scan_filter() -> dict:
    f = _lib.g01_get_scan_filter()
    return {f.id: bytes(f.data[:f.data_size])}
