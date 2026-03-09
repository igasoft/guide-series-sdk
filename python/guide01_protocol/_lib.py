import ctypes
import os
from pathlib import Path

from ._types import (
    G01Buffer,
    G01BatteryData,
    G01DisplayItem,
    G01ScanFilter,
    G01TouchEventData,
    G01TouchConsts,
    G01GifTextConsts,
    G01GifTextStatusResponse,
    G01ImageConsts,
)

_LIB_ENV = "GUIDE01_PROTOCOL_LIB"
_DEFAULT_LIB = (
    Path(__file__).parent.parent.parent
    / "libs"
    / "macos"
    / "libguide01_protocol.dylib"
)

_p_u8 = ctypes.POINTER(ctypes.c_uint8)
_sz = ctypes.c_size_t


def _declare(lib: ctypes.CDLL) -> None:
    lib.g01_get_version.restype = ctypes.c_char_p
    lib.g01_get_version.argtypes = []

    _uuid_getters = [
        "g01_get_ble_service_uuid",
        "g01_get_ble_settings_service_uuid",
        "g01_get_ble_settings_time_char",
        "g01_get_ble_msg_notify_char",
        "g01_get_ble_file_char",
        "g01_get_ble_brightness_char",
        "g01_get_ble_battery_level_char",
        "g01_get_ble_battery_status_char",
        "g01_get_ble_box_battery_char",
        "g01_get_ble_weather_char",
        "g01_get_ble_lyric_char",
        "g01_get_ble_sleep_time_char",
        "g01_get_ble_gif_text_display_char",
        "g01_get_ble_serial_number_uuid",
        "g01_get_ble_firmware_revision_uuid",
        "g01_get_ble_hardware_revision_uuid",
        "g01_get_ble_software_revision_uuid",
    ]
    for name in _uuid_getters:
        getattr(lib, name).restype = ctypes.c_char_p
        getattr(lib, name).argtypes = []

    lib.g01_build_battery_request.restype = ctypes.c_int
    lib.g01_build_battery_request.argtypes = [_p_u8, _sz]

    lib.g01_parse_battery_response.restype = ctypes.c_int
    lib.g01_parse_battery_response.argtypes = [_p_u8, _sz, ctypes.POINTER(G01BatteryData)]

    lib.g01_brightness.restype = G01Buffer
    lib.g01_brightness.argtypes = [ctypes.c_uint8]

    lib.g01_sleep_time_set.restype = G01Buffer
    lib.g01_sleep_time_set.argtypes = [ctypes.c_uint16]

    lib.g01_sleep_time_parse.restype = ctypes.c_int32
    lib.g01_sleep_time_parse.argtypes = [_p_u8, _sz]

    _no_arg_funcs = [
        "g01_lyric_stop",
        "g01_gif_text_close_page",
        "g01_gif_text_status_query_all_gifs",
        "g01_gif_text_status_query_images",
        "g01_page_switch_to_time",
    ]
    for name in _no_arg_funcs:
        getattr(lib, name).restype = G01Buffer
        getattr(lib, name).argtypes = []

    lib.g01_notification.restype = G01Buffer
    lib.g01_notification.argtypes = [
        ctypes.c_char_p,
        ctypes.c_char_p,
        ctypes.c_char_p,
        ctypes.c_char_p,
    ]

    lib.g01_weather.restype = G01Buffer
    lib.g01_weather.argtypes = [ctypes.c_char_p]

    lib.g01_time_set.restype = G01Buffer
    lib.g01_time_set.argtypes = [ctypes.c_uint32]

    lib.g01_song_info.restype = G01Buffer
    lib.g01_song_info.argtypes = [ctypes.c_char_p, ctypes.c_char_p]

    lib.g01_lyric_data.restype = G01Buffer
    lib.g01_lyric_data.argtypes = [ctypes.c_char_p, ctypes.c_char_p, ctypes.c_char_p]

    lib.g01_lyric_text_colors.restype = G01Buffer
    lib.g01_lyric_text_colors.argtypes = [ctypes.c_uint8] * 12

    lib.g01_image_info.restype = G01Buffer
    lib.g01_image_info.argtypes = [_p_u8, _sz, _p_u8]

    lib.g01_image_chunk.restype = G01Buffer
    lib.g01_image_chunk.argtypes = [_p_u8, _sz, ctypes.c_uint16, ctypes.c_uint16]

    lib.g01_gif_text_upload_gif.restype = G01Buffer
    lib.g01_gif_text_upload_gif.argtypes = [ctypes.c_uint8, _p_u8, _sz]

    lib.g01_gif_text_upload_image.restype = G01Buffer
    lib.g01_gif_text_upload_image.argtypes = [ctypes.c_uint8, _p_u8, _sz]

    lib.g01_gif_text_upload_gif_data.restype = G01Buffer
    lib.g01_gif_text_upload_gif_data.argtypes = [
        ctypes.c_uint16, ctypes.c_uint16, _p_u8, ctypes.c_uint16
    ]

    lib.g01_gif_text_upload_image_data.restype = G01Buffer
    lib.g01_gif_text_upload_image_data.argtypes = [
        ctypes.c_uint16, ctypes.c_uint16, _p_u8, ctypes.c_uint16
    ]

    lib.g01_gif_text_display_gif_center.restype = G01Buffer
    lib.g01_gif_text_display_gif_center.argtypes = [ctypes.c_uint8]

    lib.g01_gif_text_display_gif_at.restype = G01Buffer
    lib.g01_gif_text_display_gif_at.argtypes = [
        ctypes.c_uint8, ctypes.c_uint16, ctypes.c_uint16
    ]

    lib.g01_gif_text_display_gif_with_text.restype = G01Buffer
    lib.g01_gif_text_display_gif_with_text.argtypes = [
        ctypes.c_uint8, ctypes.c_char_p, ctypes.c_uint16
    ]

    lib.g01_gif_text_display_image_center.restype = G01Buffer
    lib.g01_gif_text_display_image_center.argtypes = [ctypes.c_uint8]

    lib.g01_gif_text_remove_element.restype = G01Buffer
    lib.g01_gif_text_remove_element.argtypes = [ctypes.c_uint8]

    lib.g01_gif_text_status_query_gif.restype = G01Buffer
    lib.g01_gif_text_status_query_gif.argtypes = [ctypes.c_uint8]

    lib.g01_gif_text_display_elements.restype = G01Buffer
    lib.g01_gif_text_display_elements.argtypes = [
        ctypes.c_int,
        ctypes.POINTER(G01DisplayItem),
        _sz,
    ]

    lib.g01_build_image_messages.restype = ctypes.c_int
    lib.g01_build_image_messages.argtypes = [
        _p_u8, _sz, _sz,
        ctypes.POINTER(ctypes.c_void_p),
        ctypes.POINTER(ctypes.c_void_p),
        ctypes.POINTER(_sz),
    ]

    lib.g01_free_image_messages.restype = None
    lib.g01_free_image_messages.argtypes = [
        ctypes.c_void_p,
        ctypes.c_void_p,
        _sz,
    ]

    lib.g01_parse_touch_event.restype = ctypes.c_int
    lib.g01_parse_touch_event.argtypes = [_p_u8, _sz, ctypes.POINTER(G01TouchEventData)]

    lib.g01_get_scan_filter.restype = G01ScanFilter
    lib.g01_get_scan_filter.argtypes = []

    lib.g01_get_touch_consts.restype = G01TouchConsts
    lib.g01_get_touch_consts.argtypes = []

    lib.g01_get_gif_text_consts.restype = G01GifTextConsts
    lib.g01_get_gif_text_consts.argtypes = []

    lib.g01_get_image_consts.restype = G01ImageConsts
    lib.g01_get_image_consts.argtypes = []

    lib.g01_parse_gif_text_upload_response.restype = ctypes.c_int
    lib.g01_parse_gif_text_upload_response.argtypes = [_p_u8, _sz]

    lib.g01_parse_gif_text_status_response.restype = ctypes.c_int
    lib.g01_parse_gif_text_status_response.argtypes = [
        _p_u8, _sz, ctypes.POINTER(G01GifTextStatusResponse)
    ]

    lib.g01_gif_text_validate_gif_upload.restype = ctypes.c_int
    lib.g01_gif_text_validate_gif_upload.argtypes = [ctypes.c_uint8, ctypes.c_uint32]

    lib.g01_gif_text_validate_image_upload.restype = ctypes.c_int
    lib.g01_gif_text_validate_image_upload.argtypes = [ctypes.c_uint8, ctypes.c_uint32]


def _load() -> ctypes.CDLL:
    lib_path = os.environ.get(_LIB_ENV, str(_DEFAULT_LIB))
    lib = ctypes.CDLL(lib_path)
    _declare(lib)
    return lib


lib = _load()
