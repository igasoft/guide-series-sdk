/**
 * @file guide01_protocol.h
 * @brief Guide01 BLE Protocol Library - Public API
 *
 * Guide01デバイスとの通信プロトコル処理を提供するライブラリ
 * プロトコルレイヤーのみを担当し、BLE通信はプラットフォーム固有の実装で行う
 */

#ifndef GUIDE01_PROTOCOL_H
#define GUIDE01_PROTOCOL_H

#include <stdint.h>
#include <stddef.h>

#ifdef __cplusplus
extern "C" {
#endif

/* ======================================================================
 * Version
 * ====================================================================== */

const char* g01_get_version(void);

/* ======================================================================
 * Error Codes
 * ====================================================================== */

#define G01_SUCCESS           0
#define G01_ERROR_INVALID_ARG -1
#define G01_ERROR_BUFFER_TOO_SMALL -2
#define G01_ERROR_CRC_MISMATCH -3
#define G01_ERROR_INVALID_PACKET -4
#define G01_ERROR_NOT_IMPLEMENTED -5

/* ======================================================================
 * BLE UUID Getter Functions
 * ====================================================================== */

const char* g01_get_ble_service_uuid(void);
const char* g01_get_ble_settings_service_uuid(void);
const char* g01_get_ble_settings_time_char(void);
const char* g01_get_ble_msg_notify_char(void);
const char* g01_get_ble_file_char(void);
const char* g01_get_ble_brightness_char(void);
const char* g01_get_ble_battery_level_char(void);
const char* g01_get_ble_battery_status_char(void);
const char* g01_get_ble_box_battery_char(void);
const char* g01_get_ble_weather_char(void);
const char* g01_get_ble_lyric_char(void);
const char* g01_get_ble_sleep_time_char(void);
const char* g01_get_ble_gif_text_display_char(void);
const char* g01_get_ble_serial_number_uuid(void);
const char* g01_get_ble_firmware_revision_uuid(void);
const char* g01_get_ble_hardware_revision_uuid(void);
const char* g01_get_ble_software_revision_uuid(void);

/* ======================================================================
 * Common Types
 * ====================================================================== */

typedef struct {
    const uint8_t* data;
    size_t size;
} G01Buffer;

typedef struct {
    uint8_t level;
    uint8_t is_charging;
} G01BatteryData;

typedef struct {
    uint8_t r;
    uint8_t g;
    uint8_t b;
} G01RgbColor;

typedef struct {
    uint8_t layer_id;
    uint8_t type;
    uint16_t x;
    uint16_t y;
    uint16_t width;
    uint16_t height;
    uint8_t resource_id;
    uint8_t font_size;
    G01RgbColor color;
    const char* text;
} G01DisplayItem;

typedef struct {
    uint8_t page_id;
    uint8_t touch_event;
} G01TouchEventData;

typedef struct {
    uint16_t       id;
    const uint8_t* data;
    size_t         data_size;
} G01ScanFilter;

typedef struct {
    uint8_t  id;
    uint8_t  status;
    uint32_t file_size;
    uint8_t  md5_tail[4];
} G01GifTextStatusItem;

typedef struct {
    uint8_t count;
    G01GifTextStatusItem items[10];
} G01GifTextStatusResponse;

/* ======================================================================
 * Battery
 * ====================================================================== */

int g01_build_battery_request(uint8_t* buffer, size_t buffer_size);
int g01_parse_battery_response(const uint8_t* packet, size_t packet_len, G01BatteryData* battery);

/* ======================================================================
 * Settings
 * ====================================================================== */

G01Buffer g01_brightness(uint8_t value);

/* ======================================================================
 * Notification
 * ====================================================================== */

G01Buffer g01_notification(const char* name, const char* title, const char* content, const char* time);

/* ======================================================================
 * Weather
 * ====================================================================== */

G01Buffer g01_weather(const char* temperature);

/* ======================================================================
 * Time Setting
 * ====================================================================== */

G01Buffer g01_time_set(uint32_t timestamp);

/* ======================================================================
 * Page Switch
 * ====================================================================== */

G01Buffer g01_page_switch_to_time(void);

/* ======================================================================
 * Lyrics
 * ====================================================================== */

G01Buffer g01_song_info(const char* title, const char* artist);
G01Buffer g01_lyric_data(const char* line1, const char* line2, const char* line3);
G01Buffer g01_lyric_stop(void);
G01Buffer g01_lyric_text_colors(
    uint8_t title_r, uint8_t title_g, uint8_t title_b,
    uint8_t prev_r,  uint8_t prev_g,  uint8_t prev_b,
    uint8_t cur_r,   uint8_t cur_g,   uint8_t cur_b,
    uint8_t next_r,  uint8_t next_g,  uint8_t next_b
);

/* ======================================================================
 * Image Transfer
 * ====================================================================== */

G01Buffer g01_image_info(const uint8_t* jpeg_data, size_t jpeg_size, const uint8_t* md5_hex);
G01Buffer g01_image_chunk(const uint8_t* chunk_data, size_t chunk_size, uint16_t total_chunks, uint16_t chunk_index);

int g01_build_image_messages(
    const uint8_t* jpeg_data, size_t jpeg_size, size_t mtu,
    uint8_t** messages_out, size_t* message_sizes_out, size_t* message_count_out
);
void g01_free_image_messages(uint8_t** messages, size_t* message_sizes, size_t message_count);

int g01_build_gif_text_gif_messages(
    uint8_t gif_id,
    const uint8_t* file_data, size_t file_size, size_t mtu,
    uint8_t** messages_out, size_t* message_sizes_out, size_t* message_count_out
);
int g01_build_gif_text_image_messages(
    uint8_t image_id,
    const uint8_t* file_data, size_t file_size, size_t mtu,
    uint8_t** messages_out, size_t* message_sizes_out, size_t* message_count_out
);
void g01_free_gif_text_upload_messages(uint8_t** messages, size_t* message_sizes, size_t message_count);

/* ======================================================================
 * GIF Text
 * ====================================================================== */

G01Buffer g01_gif_text_upload_gif(uint8_t gif_id, const uint8_t* file_data, size_t file_size);
G01Buffer g01_gif_text_upload_image(uint8_t image_id, const uint8_t* file_data, size_t file_size);
G01Buffer g01_gif_text_upload_gif_data(uint16_t total_packets, uint16_t current_index, const uint8_t* data, uint16_t data_size);
G01Buffer g01_gif_text_upload_image_data(uint16_t total_packets, uint16_t current_index, const uint8_t* data, uint16_t data_size);
G01Buffer g01_gif_text_display_gif_center(uint8_t gif_id);
G01Buffer g01_gif_text_display_gif_at(uint8_t gif_id, uint16_t x, uint16_t y);
G01Buffer g01_gif_text_display_gif_with_text(uint8_t gif_id, const char* text, uint16_t text_y);
G01Buffer g01_gif_text_display_image_center(uint8_t image_id);
G01Buffer g01_gif_text_display_elements(int show_status_bar, const G01DisplayItem* items, size_t item_count);
G01Buffer g01_gif_text_remove_element(uint8_t layer_id);
G01Buffer g01_gif_text_close_page(void);
G01Buffer g01_gif_text_status_query_gif(uint8_t gif_id);
G01Buffer g01_gif_text_status_query_all_gifs(void);
G01Buffer g01_gif_text_status_query_images(void);

int g01_parse_gif_text_upload_response(const uint8_t* data, size_t len);
int g01_parse_gif_text_status_response(const uint8_t* data, size_t len, G01GifTextStatusResponse* out);
/* 0x33 単一照会レスポンス: [cmd(1), gif_id(1), status(1), file_size(4LE), md5_tail(4)] = 11 bytes */
int g01_parse_gif_text_single_gif_status_response(const uint8_t* data, size_t len, G01GifTextStatusItem* out);
int g01_gif_text_validate_gif_upload(uint8_t gif_id, uint32_t file_size);
int g01_gif_text_validate_image_upload(uint8_t image_id, uint32_t file_size);

/* ======================================================================
 * Sleep Time
 * ====================================================================== */

G01Buffer g01_sleep_time_set(uint16_t seconds);
int32_t   g01_sleep_time_parse(const uint8_t* data, size_t len);

/* ======================================================================
 * BLE Scan Filter
 * ====================================================================== */

G01ScanFilter g01_get_scan_filter(void);

/* ======================================================================
 * Touch Event
 * ====================================================================== */

int g01_parse_touch_event(const uint8_t* data, size_t data_len, G01TouchEventData* touch_event);

/* ======================================================================
 * Protocol Constants Getters (for FFI)
 * ====================================================================== */

typedef struct {
    uint8_t notify_type;
    uint8_t single_click, double_click, swipe_forward, swipe_back, long_press;
} G01TouchConsts;
G01TouchConsts g01_get_touch_consts(void);

typedef struct {
    uint8_t  element_type_gif, element_type_image, element_type_text;
    uint8_t  result_ready, result_invalid_id, result_file_too_large;
    uint8_t  result_no_storage, result_md5_failed, result_write_failed, result_packet_lost;
    uint8_t  status_not_exists, status_uploaded;
    uint16_t screen_width, screen_height, content_height, pos_center;
    uint32_t max_gif_size;
    uint8_t  max_gif_count;
    uint8_t  max_image_count;
    uint8_t  cmd_gif_upload_start;
    uint8_t  cmd_gif_status_query;
    uint8_t  cmd_image_upload_start;
    uint8_t  cmd_image_status_query;
} G01GifTextConsts;
G01GifTextConsts g01_get_gif_text_consts(void);

typedef struct {
    uint8_t cmd_info, cmd_chunk, cmd_clear;
    uint8_t chunk_overhead;
} G01ImageConsts;
G01ImageConsts g01_get_image_consts(void);

#ifdef __cplusplus
}
#endif

#endif /* GUIDE01_PROTOCOL_H */
