import ctypes


class G01Buffer(ctypes.Structure):
    _fields_ = [
        ("data", ctypes.POINTER(ctypes.c_uint8)),
        ("size", ctypes.c_size_t),
    ]

    def to_bytes(self) -> bytes:
        if not self.data or self.size == 0:
            return b""
        return bytes(self.data[: self.size])

    def hex(self) -> str:
        return self.to_bytes().hex()

    def __repr__(self) -> str:
        return f"G01Buffer(size={self.size}, hex={self.hex()})"


class G01BatteryData(ctypes.Structure):
    _fields_ = [
        ("level", ctypes.c_uint8),
        ("is_charging", ctypes.c_uint8),
    ]


class G01RgbColor(ctypes.Structure):
    _fields_ = [
        ("r", ctypes.c_uint8),
        ("g", ctypes.c_uint8),
        ("b", ctypes.c_uint8),
    ]


class G01DisplayItem(ctypes.Structure):
    _fields_ = [
        ("layer_id", ctypes.c_uint8),
        ("type", ctypes.c_uint8),
        ("x", ctypes.c_uint16),
        ("y", ctypes.c_uint16),
        ("width", ctypes.c_uint16),
        ("height", ctypes.c_uint16),
        ("resource_id", ctypes.c_uint8),
        ("font_size", ctypes.c_uint8),
        ("color", G01RgbColor),
        ("text", ctypes.c_char_p),
    ]


class G01TouchEventData(ctypes.Structure):
    _fields_ = [
        ("page_id", ctypes.c_uint8),
        ("touch_event", ctypes.c_uint8),
    ]


class G01ScanFilter(ctypes.Structure):
    _fields_ = [
        ("id",        ctypes.c_uint16),
        ("data",      ctypes.POINTER(ctypes.c_uint8)),
        ("data_size", ctypes.c_size_t),
    ]


class G01TouchConsts(ctypes.Structure):
    _fields_ = [
        ("notify_type",   ctypes.c_uint8),
        ("single_click",  ctypes.c_uint8),
        ("double_click",  ctypes.c_uint8),
        ("swipe_forward", ctypes.c_uint8),
        ("swipe_back",    ctypes.c_uint8),
        ("long_press",    ctypes.c_uint8),
    ]


class G01GifTextConsts(ctypes.Structure):
    _fields_ = [
        ("element_type_gif",      ctypes.c_uint8),
        ("element_type_image",    ctypes.c_uint8),
        ("element_type_text",     ctypes.c_uint8),
        ("result_ready",          ctypes.c_uint8),
        ("result_invalid_id",     ctypes.c_uint8),
        ("result_file_too_large", ctypes.c_uint8),
        ("result_no_storage",     ctypes.c_uint8),
        ("result_md5_failed",     ctypes.c_uint8),
        ("result_write_failed",   ctypes.c_uint8),
        ("result_packet_lost",    ctypes.c_uint8),
        ("status_not_exists",     ctypes.c_uint8),
        ("status_uploaded",       ctypes.c_uint8),
        ("screen_width",          ctypes.c_uint16),
        ("screen_height",         ctypes.c_uint16),
        ("content_height",        ctypes.c_uint16),
        ("pos_center",            ctypes.c_uint16),
        ("max_gif_size",          ctypes.c_uint32),
        ("max_gif_count",         ctypes.c_uint8),
        ("max_image_count",       ctypes.c_uint8),
        ("cmd_gif_upload_start",  ctypes.c_uint8),
        ("cmd_gif_status_query",  ctypes.c_uint8),
        ("cmd_image_upload_start", ctypes.c_uint8),
        ("cmd_image_status_query", ctypes.c_uint8),
    ]


class G01GifTextStatusItem(ctypes.Structure):
    _fields_ = [
        ("id",        ctypes.c_uint8),
        ("status",    ctypes.c_uint8),
        ("file_size", ctypes.c_uint32),
        ("md5_tail",  ctypes.c_uint8 * 4),
    ]


class G01GifTextStatusResponse(ctypes.Structure):
    _fields_ = [
        ("count", ctypes.c_uint8),
        ("items", G01GifTextStatusItem * 10),
    ]


class G01ImageConsts(ctypes.Structure):
    _fields_ = [
        ("cmd_info",       ctypes.c_uint8),
        ("cmd_chunk",      ctypes.c_uint8),
        ("cmd_clear",      ctypes.c_uint8),
        ("chunk_overhead", ctypes.c_uint8),
    ]
