#include <jni.h>
#include <string.h>
#include <stdlib.h>
#include <android/log.h>
#include "guide01_protocol.h"

#define LOG_TAG "Guide01SDK"
#define LOGD(...) __android_log_print(ANDROID_LOG_DEBUG, LOG_TAG, __VA_ARGS__)
#define LOGE(...) __android_log_print(ANDROID_LOG_ERROR, LOG_TAG, __VA_ARGS__)

#define JNI_CLASS "com_happylifecreators_guide01sdk_Guide01Protocol"
#define FN(name) Java_##com_happylifecreators_guide01sdk_Guide01Protocol_##name

static jbyteArray buf_to_jbytes(JNIEnv* env, G01Buffer buf) {
    if (buf.data == NULL || buf.size == 0) return NULL;
    jbyteArray arr = (*env)->NewByteArray(env, (jsize)buf.size);
    if (arr) (*env)->SetByteArrayRegion(env, arr, 0, (jsize)buf.size, (const jbyte*)buf.data);
    return arr;
}

JNIEXPORT jstring JNICALL
Java_com_happylifecreators_guide01sdk_Guide01Protocol_getVersion(JNIEnv* env, jobject o) {
    (void)o;
    return (*env)->NewStringUTF(env, g01_get_version());
}

#define UUID_GETTER(jname, cfunc) \
JNIEXPORT jstring JNICALL \
Java_com_happylifecreators_guide01sdk_Guide01Protocol_##jname(JNIEnv* env, jobject o) { \
    (void)o; return (*env)->NewStringUTF(env, cfunc()); \
}

UUID_GETTER(getBleServiceUuid,          g01_get_ble_service_uuid)
UUID_GETTER(getBleSettingsServiceUuid,   g01_get_ble_settings_service_uuid)
UUID_GETTER(getBleSettingsTimeChar,      g01_get_ble_settings_time_char)
UUID_GETTER(getBleMsgNotifyChar,        g01_get_ble_msg_notify_char)
UUID_GETTER(getBleFileChar,             g01_get_ble_file_char)
UUID_GETTER(getBleBrightnessChar,       g01_get_ble_brightness_char)
UUID_GETTER(getBleBatteryLevelChar,     g01_get_ble_battery_level_char)
UUID_GETTER(getBleBatteryStatusChar,    g01_get_ble_battery_status_char)
UUID_GETTER(getBleBoxBatteryChar,       g01_get_ble_box_battery_char)
UUID_GETTER(getBleWeatherChar,          g01_get_ble_weather_char)
UUID_GETTER(getBleLyricChar,            g01_get_ble_lyric_char)
UUID_GETTER(getBleSleepTimeChar,        g01_get_ble_sleep_time_char)
UUID_GETTER(getBleGifTextDisplayChar,   g01_get_ble_gif_text_display_char)
UUID_GETTER(getBleSerialNumberUuid,     g01_get_ble_serial_number_uuid)
UUID_GETTER(getBleFirmwareRevisionUuid, g01_get_ble_firmware_revision_uuid)
UUID_GETTER(getBleHardwareRevisionUuid, g01_get_ble_hardware_revision_uuid)
UUID_GETTER(getBleSoftwareRevisionUuid, g01_get_ble_software_revision_uuid)

JNIEXPORT jbyteArray JNICALL
Java_com_happylifecreators_guide01sdk_Guide01Protocol_notification(
    JNIEnv* env, jobject o,
    jstring name, jstring title, jstring content, jstring timeStr
) {
    (void)o;
    const char* c_name    = (*env)->GetStringUTFChars(env, name,    NULL);
    const char* c_title   = (*env)->GetStringUTFChars(env, title,   NULL);
    const char* c_content = (*env)->GetStringUTFChars(env, content, NULL);
    const char* c_time    = (*env)->GetStringUTFChars(env, timeStr, NULL);
    G01Buffer buf = g01_notification(c_name, c_title, c_content, c_time);
    (*env)->ReleaseStringUTFChars(env, name,    c_name);
    (*env)->ReleaseStringUTFChars(env, title,   c_title);
    (*env)->ReleaseStringUTFChars(env, content, c_content);
    (*env)->ReleaseStringUTFChars(env, timeStr, c_time);
    return buf_to_jbytes(env, buf);
}

JNIEXPORT jbyteArray JNICALL
Java_com_happylifecreators_guide01sdk_Guide01Protocol_brightness(JNIEnv* env, jobject o, jint value) {
    (void)o;
    return buf_to_jbytes(env, g01_brightness((uint8_t)value));
}

JNIEXPORT jbyteArray JNICALL
Java_com_happylifecreators_guide01sdk_Guide01Protocol_setTime(JNIEnv* env, jobject o, jlong timestamp) {
    (void)o;
    return buf_to_jbytes(env, g01_time_set((uint32_t)timestamp));
}

JNIEXPORT jbyteArray JNICALL
Java_com_happylifecreators_guide01sdk_Guide01Protocol_weather(
    JNIEnv* env, jobject o, jstring temperature
) {
    (void)o;
    const char* c_temp = (*env)->GetStringUTFChars(env, temperature, NULL);
    G01Buffer buf = g01_weather(c_temp);
    (*env)->ReleaseStringUTFChars(env, temperature, c_temp);
    return buf_to_jbytes(env, buf);
}

#define PAGE_SWITCH(jname, cfunc) \
JNIEXPORT jbyteArray JNICALL \
Java_com_happylifecreators_guide01sdk_Guide01Protocol_##jname(JNIEnv* env, jobject o) { \
    (void)o; return buf_to_jbytes(env, cfunc()); \
}

PAGE_SWITCH(pageSwitchToTime, g01_page_switch_to_time)
PAGE_SWITCH(lyricStop, g01_lyric_stop)

JNIEXPORT jbyteArray JNICALL
Java_com_happylifecreators_guide01sdk_Guide01Protocol_songInfo(
    JNIEnv* env, jobject o, jstring title, jstring artist
) {
    (void)o;
    const char* c_title  = (*env)->GetStringUTFChars(env, title,  NULL);
    const char* c_artist = (*env)->GetStringUTFChars(env, artist, NULL);
    G01Buffer buf = g01_song_info(c_title, c_artist);
    (*env)->ReleaseStringUTFChars(env, title,  c_title);
    (*env)->ReleaseStringUTFChars(env, artist, c_artist);
    return buf_to_jbytes(env, buf);
}

JNIEXPORT jbyteArray JNICALL
Java_com_happylifecreators_guide01sdk_Guide01Protocol_lyricData(
    JNIEnv* env, jobject o, jstring line1, jstring line2, jstring line3
) {
    (void)o;
    const char* c1 = (*env)->GetStringUTFChars(env, line1, NULL);
    const char* c2 = (*env)->GetStringUTFChars(env, line2, NULL);
    const char* c3 = (*env)->GetStringUTFChars(env, line3, NULL);
    G01Buffer buf = g01_lyric_data(c1, c2, c3);
    (*env)->ReleaseStringUTFChars(env, line1, c1);
    (*env)->ReleaseStringUTFChars(env, line2, c2);
    (*env)->ReleaseStringUTFChars(env, line3, c3);
    return buf_to_jbytes(env, buf);
}

JNIEXPORT jbyteArray JNICALL
Java_com_happylifecreators_guide01sdk_Guide01Protocol_lyricTextColors(
    JNIEnv* env, jobject o,
    jint titleR, jint titleG, jint titleB,
    jint prevR, jint prevG, jint prevB,
    jint curR, jint curG, jint curB,
    jint nextR, jint nextG, jint nextB
) {
    (void)o;
    return buf_to_jbytes(env, g01_lyric_text_colors(
        (uint8_t)titleR, (uint8_t)titleG, (uint8_t)titleB,
        (uint8_t)prevR,  (uint8_t)prevG,  (uint8_t)prevB,
        (uint8_t)curR,   (uint8_t)curG,   (uint8_t)curB,
        (uint8_t)nextR,  (uint8_t)nextG,  (uint8_t)nextB
    ));
}

JNIEXPORT jobjectArray JNICALL
Java_com_happylifecreators_guide01sdk_Guide01Protocol_buildImageMessages(
    JNIEnv* env, jobject o, jbyteArray jpegData, jint mtu
) {
    (void)o;
    jsize jpeg_len = (*env)->GetArrayLength(env, jpegData);
    jbyte* jpeg_bytes = (*env)->GetByteArrayElements(env, jpegData, NULL);

    uint8_t** messages = NULL;
    size_t* message_sizes = NULL;
    size_t message_count = 0;

    int rc = g01_build_image_messages(
        (const uint8_t*)jpeg_bytes, (size_t)jpeg_len, (size_t)mtu,
        (uint8_t**)&messages, (size_t*)&message_sizes, &message_count
    );
    (*env)->ReleaseByteArrayElements(env, jpegData, jpeg_bytes, JNI_ABORT);

    if (rc < 0 || message_count == 0) {
        if (messages) g01_free_image_messages(messages, message_sizes, message_count);
        return NULL;
    }

    jclass byteArrayClass = (*env)->FindClass(env, "[B");
    jobjectArray result = (*env)->NewObjectArray(env, (jsize)message_count, byteArrayClass, NULL);

    for (size_t i = 0; i < message_count; i++) {
        jbyteArray arr = (*env)->NewByteArray(env, (jsize)message_sizes[i]);
        (*env)->SetByteArrayRegion(env, arr, 0, (jsize)message_sizes[i], (const jbyte*)messages[i]);
        (*env)->SetObjectArrayElement(env, result, (jsize)i, arr);
        (*env)->DeleteLocalRef(env, arr);
    }

    g01_free_image_messages(messages, message_sizes, message_count);
    return result;
}

#define BUILD_GIF_TEXT_MESSAGES(jname, cfunc) \
JNIEXPORT jobjectArray JNICALL \
Java_com_happylifecreators_guide01sdk_Guide01Protocol_##jname( \
    JNIEnv* env, jobject o, jint id, jbyteArray fileData, jint mtu) { \
    (void)o; \
    jsize len = (*env)->GetArrayLength(env, fileData); \
    jbyte* bytes = (*env)->GetByteArrayElements(env, fileData, NULL); \
    uint8_t** messages = NULL; \
    size_t* message_sizes = NULL; \
    size_t message_count = 0; \
    int rc = cfunc((uint8_t)id, (const uint8_t*)bytes, (size_t)len, (size_t)mtu, \
                   (uint8_t**)&messages, (size_t*)&message_sizes, &message_count); \
    (*env)->ReleaseByteArrayElements(env, fileData, bytes, JNI_ABORT); \
    if (rc < 0 || message_count == 0) { \
        if (messages) g01_free_gif_text_upload_messages(messages, message_sizes, message_count); \
        return NULL; \
    } \
    jclass byteArrayClass = (*env)->FindClass(env, "[B"); \
    jobjectArray result = (*env)->NewObjectArray(env, (jsize)message_count, byteArrayClass, NULL); \
    for (size_t i = 0; i < message_count; i++) { \
        jbyteArray arr = (*env)->NewByteArray(env, (jsize)message_sizes[i]); \
        (*env)->SetByteArrayRegion(env, arr, 0, (jsize)message_sizes[i], (const jbyte*)messages[i]); \
        (*env)->SetObjectArrayElement(env, result, (jsize)i, arr); \
        (*env)->DeleteLocalRef(env, arr); \
    } \
    g01_free_gif_text_upload_messages(messages, message_sizes, message_count); \
    return result; \
}

BUILD_GIF_TEXT_MESSAGES(buildGifTextGifMessages,   g01_build_gif_text_gif_messages)
BUILD_GIF_TEXT_MESSAGES(buildGifTextImageMessages, g01_build_gif_text_image_messages)

JNIEXPORT jint JNICALL
Java_com_happylifecreators_guide01sdk_Guide01Protocol_getImageCmdInfo(JNIEnv* env, jobject o) {
    (void)env; (void)o;
    return (jint)g01_get_image_consts().cmd_info;
}

JNIEXPORT jint JNICALL
Java_com_happylifecreators_guide01sdk_Guide01Protocol_getImageCmdChunk(JNIEnv* env, jobject o) {
    (void)env; (void)o;
    return (jint)g01_get_image_consts().cmd_chunk;
}

JNIEXPORT jint JNICALL
Java_com_happylifecreators_guide01sdk_Guide01Protocol_getImageCmdClear(JNIEnv* env, jobject o) {
    (void)env; (void)o;
    return (jint)g01_get_image_consts().cmd_clear;
}

JNIEXPORT jint JNICALL
Java_com_happylifecreators_guide01sdk_Guide01Protocol_getImageChunkOverhead(JNIEnv* env, jobject o) {
    (void)env; (void)o;
    return (jint)g01_get_image_consts().chunk_overhead;
}

JNIEXPORT jbyteArray JNICALL
Java_com_happylifecreators_guide01sdk_Guide01Protocol_buildBatteryRequest(JNIEnv* env, jobject o) {
    (void)o;
    uint8_t buf[64];
    int n = g01_build_battery_request(buf, sizeof(buf));
    if (n < 0) return NULL;
    jbyteArray arr = (*env)->NewByteArray(env, n);
    (*env)->SetByteArrayRegion(env, arr, 0, n, (const jbyte*)buf);
    return arr;
}

JNIEXPORT jintArray JNICALL
Java_com_happylifecreators_guide01sdk_Guide01Protocol_parseBatteryResponse(JNIEnv* env, jobject o, jbyteArray data) {
    (void)o;
    jsize len = (*env)->GetArrayLength(env, data);
    jbyte* bytes = (*env)->GetByteArrayElements(env, data, NULL);
    G01BatteryData out = {0};
    int rc = g01_parse_battery_response((const uint8_t*)bytes, (size_t)len, &out);
    (*env)->ReleaseByteArrayElements(env, data, bytes, JNI_ABORT);
    if (rc < 0) return NULL;
    jintArray arr = (*env)->NewIntArray(env, 2);
    jint result[2] = { out.level, out.is_charging };
    (*env)->SetIntArrayRegion(env, arr, 0, 2, result);
    return arr;
}

JNIEXPORT jintArray JNICALL
Java_com_happylifecreators_guide01sdk_Guide01Protocol_parseTouchEvent(JNIEnv* env, jobject o, jbyteArray data) {
    (void)o;
    jsize len = (*env)->GetArrayLength(env, data);
    jbyte* bytes = (*env)->GetByteArrayElements(env, data, NULL);
    G01TouchEventData out = {0};
    int rc = g01_parse_touch_event((const uint8_t*)bytes, (size_t)len, &out);
    (*env)->ReleaseByteArrayElements(env, data, bytes, JNI_ABORT);
    if (rc < 0) return NULL;
    jintArray arr = (*env)->NewIntArray(env, 2);
    jint result[2] = { out.page_id, out.touch_event };
    (*env)->SetIntArrayRegion(env, arr, 0, 2, result);
    return arr;
}

JNIEXPORT jbyteArray JNICALL
Java_com_happylifecreators_guide01sdk_Guide01Protocol_setSleepTime(JNIEnv* env, jobject o, jint seconds) {
    (void)o;
    return buf_to_jbytes(env, g01_sleep_time_set((uint16_t)seconds));
}

JNIEXPORT jint JNICALL
Java_com_happylifecreators_guide01sdk_Guide01Protocol_parseSleepTime(JNIEnv* env, jobject o, jbyteArray data) {
    (void)o;
    jsize len = (*env)->GetArrayLength(env, data);
    jbyte* bytes = (*env)->GetByteArrayElements(env, data, NULL);
    int32_t result = g01_sleep_time_parse((const uint8_t*)bytes, (size_t)len);
    (*env)->ReleaseByteArrayElements(env, data, bytes, JNI_ABORT);
    return (jint)result;
}

JNIEXPORT jbyteArray JNICALL
Java_com_happylifecreators_guide01sdk_Guide01Protocol_getScanFilterData(JNIEnv* env, jobject o) {
    (void)o;
    G01ScanFilter f = g01_get_scan_filter();
    if (!f.data || f.data_size == 0) return NULL;
    jbyteArray arr = (*env)->NewByteArray(env, (jsize)f.data_size);
    if (arr) (*env)->SetByteArrayRegion(env, arr, 0, (jsize)f.data_size, (const jbyte*)f.data);
    return arr;
}

JNIEXPORT jint JNICALL
Java_com_happylifecreators_guide01sdk_Guide01Protocol_getScanFilterManufacturerId(JNIEnv* env, jobject o) {
    (void)env; (void)o;
    return (jint)g01_get_scan_filter().id;
}

#define GIF_TEXT_UPLOAD(jname, cfunc) \
JNIEXPORT jbyteArray JNICALL \
Java_com_happylifecreators_guide01sdk_Guide01Protocol_##jname(JNIEnv* env, jobject o, jint id, jbyteArray fileData) { \
    (void)o; \
    jsize len = (*env)->GetArrayLength(env, fileData); \
    jbyte* bytes = (*env)->GetByteArrayElements(env, fileData, NULL); \
    G01Buffer buf = cfunc((uint8_t)id, (const uint8_t*)bytes, (size_t)len); \
    (*env)->ReleaseByteArrayElements(env, fileData, bytes, JNI_ABORT); \
    return buf_to_jbytes(env, buf); \
}

GIF_TEXT_UPLOAD(gifTextUploadGif,   g01_gif_text_upload_gif)
GIF_TEXT_UPLOAD(gifTextUploadImage, g01_gif_text_upload_image)

#define GIF_TEXT_UPLOAD_DATA(jname, cfunc) \
JNIEXPORT jbyteArray JNICALL \
Java_com_happylifecreators_guide01sdk_Guide01Protocol_##jname( \
    JNIEnv* env, jobject o, jint totalPackets, jint currentIndex, jbyteArray data) { \
    (void)o; \
    jsize len = (*env)->GetArrayLength(env, data); \
    jbyte* bytes = (*env)->GetByteArrayElements(env, data, NULL); \
    G01Buffer buf = cfunc((uint16_t)totalPackets, (uint16_t)currentIndex, \
                          (const uint8_t*)bytes, (uint16_t)len); \
    (*env)->ReleaseByteArrayElements(env, data, bytes, JNI_ABORT); \
    return buf_to_jbytes(env, buf); \
}

GIF_TEXT_UPLOAD_DATA(gifTextUploadGifData,   g01_gif_text_upload_gif_data)
GIF_TEXT_UPLOAD_DATA(gifTextUploadImageData, g01_gif_text_upload_image_data)

#define GIF_TEXT_SIMPLE_INT(jname, cfunc, jtype, ctype) \
JNIEXPORT jbyteArray JNICALL \
Java_com_happylifecreators_guide01sdk_Guide01Protocol_##jname(JNIEnv* env, jobject o, jtype id) { \
    (void)o; return buf_to_jbytes(env, cfunc((ctype)id)); \
}

GIF_TEXT_SIMPLE_INT(gifTextDisplayGifCenter,   g01_gif_text_display_gif_center,   jint, uint8_t)
GIF_TEXT_SIMPLE_INT(gifTextDisplayImageCenter, g01_gif_text_display_image_center, jint, uint8_t)
GIF_TEXT_SIMPLE_INT(gifTextRemoveElement,      g01_gif_text_remove_element,       jint, uint8_t)
GIF_TEXT_SIMPLE_INT(gifTextStatusQueryGif,     g01_gif_text_status_query_gif,     jint, uint8_t)

JNIEXPORT jbyteArray JNICALL
Java_com_happylifecreators_guide01sdk_Guide01Protocol_gifTextDisplayGifAt(
    JNIEnv* env, jobject o, jint gifId, jint x, jint y
) {
    (void)o;
    return buf_to_jbytes(env, g01_gif_text_display_gif_at((uint8_t)gifId, (uint16_t)x, (uint16_t)y));
}

JNIEXPORT jbyteArray JNICALL
Java_com_happylifecreators_guide01sdk_Guide01Protocol_gifTextDisplayGifWithText(
    JNIEnv* env, jobject o, jint gifId, jstring text, jint textY
) {
    (void)o;
    const char* c_text = (*env)->GetStringUTFChars(env, text, NULL);
    G01Buffer buf = g01_gif_text_display_gif_with_text((uint8_t)gifId, c_text, (uint16_t)textY);
    (*env)->ReleaseStringUTFChars(env, text, c_text);
    return buf_to_jbytes(env, buf);
}

PAGE_SWITCH(gifTextClosePage,          g01_gif_text_close_page)
PAGE_SWITCH(gifTextStatusQueryAllGifs, g01_gif_text_status_query_all_gifs)
PAGE_SWITCH(gifTextStatusQueryImages,  g01_gif_text_status_query_images)

JNIEXPORT jint JNICALL
Java_com_happylifecreators_guide01sdk_Guide01Protocol_gifTextParseUploadResponse(
    JNIEnv* env, jobject o, jbyteArray data
) {
    (void)o;
    jsize len = (*env)->GetArrayLength(env, data);
    jbyte* bytes = (*env)->GetByteArrayElements(env, data, NULL);
    int result = g01_parse_gif_text_upload_response((const uint8_t*)bytes, (size_t)len);
    (*env)->ReleaseByteArrayElements(env, data, bytes, JNI_ABORT);
    return (jint)result;
}

JNIEXPORT jobjectArray JNICALL
Java_com_happylifecreators_guide01sdk_Guide01Protocol_gifTextParseStatusResponse(
    JNIEnv* env, jobject o, jbyteArray data
) {
    (void)o;
    jsize len = (*env)->GetArrayLength(env, data);
    jbyte* bytes = (*env)->GetByteArrayElements(env, data, NULL);
    G01GifTextStatusResponse out = {0};
    int rc = g01_parse_gif_text_status_response((const uint8_t*)bytes, (size_t)len, &out);
    (*env)->ReleaseByteArrayElements(env, data, bytes, JNI_ABORT);
    if (rc < 0) return NULL;

    jclass intArrayClass = (*env)->FindClass(env, "[I");
    jobjectArray result = (*env)->NewObjectArray(env, (jsize)out.count, intArrayClass, NULL);
    for (uint8_t i = 0; i < out.count; i++) {
        jintArray row = (*env)->NewIntArray(env, 7);
        jint vals[7] = {
            out.items[i].id, out.items[i].status, (jint)out.items[i].file_size,
            out.items[i].md5_tail[0], out.items[i].md5_tail[1],
            out.items[i].md5_tail[2], out.items[i].md5_tail[3]
        };
        (*env)->SetIntArrayRegion(env, row, 0, 7, vals);
        (*env)->SetObjectArrayElement(env, result, (jsize)i, row);
        (*env)->DeleteLocalRef(env, row);
    }
    return result;
}

/* 0x33 single GIF status response → int[7] = {id, status, file_size, md5_0..3} or NULL */
JNIEXPORT jintArray JNICALL
Java_com_happylifecreators_guide01sdk_Guide01Protocol_gifTextParseSingleGifStatusResponse(
    JNIEnv* env, jobject o, jbyteArray data
) {
    (void)o;
    jsize len = (*env)->GetArrayLength(env, data);
    jbyte* bytes = (*env)->GetByteArrayElements(env, data, NULL);
    G01GifTextStatusItem out = {0};
    int rc = g01_parse_gif_text_single_gif_status_response((const uint8_t*)bytes, (size_t)len, &out);
    (*env)->ReleaseByteArrayElements(env, data, bytes, JNI_ABORT);
    if (rc < 0) return NULL;
    jintArray row = (*env)->NewIntArray(env, 7);
    jint vals[7] = {
        out.id, out.status, (jint)out.file_size,
        out.md5_tail[0], out.md5_tail[1], out.md5_tail[2], out.md5_tail[3]
    };
    (*env)->SetIntArrayRegion(env, row, 0, 7, vals);
    return row;
}

#define TOUCH_CONST(jname, field) \
JNIEXPORT jint JNICALL \
Java_com_happylifecreators_guide01sdk_Guide01Protocol_##jname(JNIEnv* env, jobject o) { \
    (void)env; (void)o; \
    return (jint)g01_get_touch_consts().field; \
}

TOUCH_CONST(getTouchNotifyType,   notify_type)
TOUCH_CONST(getTouchSingleClick,  single_click)
TOUCH_CONST(getTouchDoubleClick,  double_click)
TOUCH_CONST(getTouchSwipeForward, swipe_forward)
TOUCH_CONST(getTouchSwipeBack,    swipe_back)
TOUCH_CONST(getTouchLongPress,    long_press)

#define GIF_TEXT_CONST(jname, field) \
JNIEXPORT jint JNICALL \
Java_com_happylifecreators_guide01sdk_Guide01Protocol_##jname(JNIEnv* env, jobject o) { \
    (void)env; (void)o; \
    return (jint)g01_get_gif_text_consts().field; \
}

GIF_TEXT_CONST(getGifTextElementTypeGif,       element_type_gif)
GIF_TEXT_CONST(getGifTextElementTypeImage,     element_type_image)
GIF_TEXT_CONST(getGifTextElementTypeText,      element_type_text)
GIF_TEXT_CONST(getGifTextResultReady,          result_ready)
GIF_TEXT_CONST(getGifTextResultInvalidId,      result_invalid_id)
GIF_TEXT_CONST(getGifTextResultFileTooLarge,   result_file_too_large)
GIF_TEXT_CONST(getGifTextResultNoStorage,      result_no_storage)
GIF_TEXT_CONST(getGifTextResultMd5Failed,      result_md5_failed)
GIF_TEXT_CONST(getGifTextResultWriteFailed,    result_write_failed)
GIF_TEXT_CONST(getGifTextResultPacketLost,     result_packet_lost)
GIF_TEXT_CONST(getGifTextStatusNotExists,      status_not_exists)
GIF_TEXT_CONST(getGifTextStatusUploaded,       status_uploaded)
GIF_TEXT_CONST(getGifTextScreenWidth,          screen_width)
GIF_TEXT_CONST(getGifTextScreenHeight,         screen_height)
GIF_TEXT_CONST(getGifTextContentHeight,        content_height)
GIF_TEXT_CONST(getGifTextPosCenter,            pos_center)
GIF_TEXT_CONST(getGifTextMaxGifSize,           max_gif_size)
GIF_TEXT_CONST(getGifTextMaxGifCount,          max_gif_count)
GIF_TEXT_CONST(getGifTextMaxImageCount,        max_image_count)
GIF_TEXT_CONST(getGifTextCmdGifUploadStart,    cmd_gif_upload_start)
GIF_TEXT_CONST(getGifTextCmdGifStatusQuery,    cmd_gif_status_query)
GIF_TEXT_CONST(getGifTextCmdImageUploadStart,  cmd_image_upload_start)
GIF_TEXT_CONST(getGifTextCmdImageStatusQuery,  cmd_image_status_query)

JNIEXPORT jbyteArray JNICALL
Java_com_happylifecreators_guide01sdk_Guide01Protocol_gifTextDisplayElements(
    JNIEnv* env, jobject o,
    jboolean showStatusBar,
    jbyteArray layerIds, jbyteArray elemTypes,
    jintArray xs, jintArray ys, jintArray widths, jintArray heights,
    jbyteArray resourceIds, jbyteArray fontSizes,
    jbyteArray rs, jbyteArray gs, jbyteArray bs,
    jobjectArray texts
) {
    (void)o;
    jsize count = (*env)->GetArrayLength(env, layerIds);
    if (count <= 0) return NULL;

    G01DisplayItem* items = (G01DisplayItem*)malloc((size_t)count * sizeof(G01DisplayItem));
    if (!items) return NULL;

    jbyte* c_layerIds     = (*env)->GetByteArrayElements(env, layerIds,     NULL);
    jbyte* c_elemTypes    = (*env)->GetByteArrayElements(env, elemTypes,    NULL);
    jint*  c_xs           = (*env)->GetIntArrayElements(env,  xs,           NULL);
    jint*  c_ys           = (*env)->GetIntArrayElements(env,  ys,           NULL);
    jint*  c_widths       = (*env)->GetIntArrayElements(env,  widths,       NULL);
    jint*  c_heights      = (*env)->GetIntArrayElements(env,  heights,      NULL);
    jbyte* c_resourceIds  = (*env)->GetByteArrayElements(env, resourceIds,  NULL);
    jbyte* c_fontSizes    = (*env)->GetByteArrayElements(env, fontSizes,    NULL);
    jbyte* c_rs           = (*env)->GetByteArrayElements(env, rs,           NULL);
    jbyte* c_gs           = (*env)->GetByteArrayElements(env, gs,           NULL);
    jbyte* c_bs           = (*env)->GetByteArrayElements(env, bs,           NULL);

    for (jsize i = 0; i < count; i++) {
        items[i].layer_id    = (uint8_t)c_layerIds[i];
        items[i].type        = (uint8_t)c_elemTypes[i];
        items[i].x           = (uint16_t)c_xs[i];
        items[i].y           = (uint16_t)c_ys[i];
        items[i].width       = (uint16_t)c_widths[i];
        items[i].height      = (uint16_t)c_heights[i];
        items[i].resource_id = (uint8_t)c_resourceIds[i];
        items[i].font_size   = (uint8_t)c_fontSizes[i];
        items[i].color.r     = (uint8_t)c_rs[i];
        items[i].color.g     = (uint8_t)c_gs[i];
        items[i].color.b     = (uint8_t)c_bs[i];
        items[i].text        = NULL;
        if (texts != NULL) {
            jobject jstr = (*env)->GetObjectArrayElement(env, texts, i);
            if (jstr != NULL) {
                items[i].text = (*env)->GetStringUTFChars(env, (jstring)jstr, NULL);
            }
        }
    }

    G01Buffer buf = g01_gif_text_display_elements((int)showStatusBar, items, (size_t)count);
    jbyteArray result = buf_to_jbytes(env, buf);

    if (texts != NULL) {
        for (jsize i = 0; i < count; i++) {
            if (items[i].text != NULL) {
                jobject jstr = (*env)->GetObjectArrayElement(env, texts, i);
                (*env)->ReleaseStringUTFChars(env, (jstring)jstr, items[i].text);
            }
        }
    }

    (*env)->ReleaseByteArrayElements(env, layerIds,    c_layerIds,    JNI_ABORT);
    (*env)->ReleaseByteArrayElements(env, elemTypes,   c_elemTypes,   JNI_ABORT);
    (*env)->ReleaseIntArrayElements(env,  xs,          c_xs,          JNI_ABORT);
    (*env)->ReleaseIntArrayElements(env,  ys,          c_ys,          JNI_ABORT);
    (*env)->ReleaseIntArrayElements(env,  widths,      c_widths,      JNI_ABORT);
    (*env)->ReleaseIntArrayElements(env,  heights,     c_heights,     JNI_ABORT);
    (*env)->ReleaseByteArrayElements(env, resourceIds, c_resourceIds, JNI_ABORT);
    (*env)->ReleaseByteArrayElements(env, fontSizes,   c_fontSizes,   JNI_ABORT);
    (*env)->ReleaseByteArrayElements(env, rs,          c_rs,          JNI_ABORT);
    (*env)->ReleaseByteArrayElements(env, gs,          c_gs,          JNI_ABORT);
    (*env)->ReleaseByteArrayElements(env, bs,          c_bs,          JNI_ABORT);
    free(items);
    return result;
}
