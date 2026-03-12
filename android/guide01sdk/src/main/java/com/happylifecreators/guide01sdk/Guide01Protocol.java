package com.happylifecreators.guide01sdk;

public class Guide01Protocol {

    static {
        System.loadLibrary("guide01sdk");
    }

    public static native String getVersion();

    public static native String getBleServiceUuid();
    public static native String getBleSettingsServiceUuid();
    public static native String getBleSettingsTimeChar();
    public static native String getBleMsgNotifyChar();
    public static native String getBleFileChar();
    public static native String getBleBrightnessChar();
    public static native String getBleBatteryLevelChar();
    public static native String getBleBatteryStatusChar();
    public static native String getBleBoxBatteryChar();
    public static native String getBleWeatherChar();
    public static native String getBleLyricChar();
    public static native String getBleSleepTimeChar();
    public static native String getBleGifTextDisplayChar();
    public static native String getBleSerialNumberUuid();
    public static native String getBleFirmwareRevisionUuid();
    public static native String getBleHardwareRevisionUuid();
    public static native String getBleSoftwareRevisionUuid();

    public static native byte[] notification(String name, String title, String content, String timeStr);
    public static native byte[] brightness(int value);
    public static native byte[] setTime(long timestamp);
    public static native byte[] weather(String temperature);
    public static native byte[] pageSwitchToTime();

    public static native byte[] songInfo(String title, String artist);
    public static native byte[] lyricData(String line1, String line2, String line3);
    public static native byte[] lyricStop();
    public static native byte[] lyricTextColors(
        int titleR, int titleG, int titleB,
        int prevR, int prevG, int prevB,
        int curR, int curG, int curB,
        int nextR, int nextG, int nextB
    );

    public static native byte[][] buildImageMessages(byte[] jpegData, int mtu);
    public static native byte[][] buildGifTextGifMessages(int gifId, byte[] fileData, int mtu);
    public static native byte[][] buildGifTextImageMessages(int imageId, byte[] fileData, int mtu);

    public static native byte[] buildBatteryRequest();
    public static native int[] parseBatteryResponse(byte[] data);
    public static native int[] parseTouchEvent(byte[] data);

    public static native int getTouchNotifyType();
    public static native int getTouchSingleClick();
    public static native int getTouchDoubleClick();
    public static native int getTouchSwipeForward();
    public static native int getTouchSwipeBack();
    public static native int getTouchLongPress();

    public static native byte[] setSleepTime(int seconds);
    public static native int parseSleepTime(byte[] data);

    public static native int getScanFilterManufacturerId();
    public static native byte[] getScanFilterData();

    public static native int getImageCmdInfo();
    public static native int getImageCmdChunk();
    public static native int getImageCmdClear();
    public static native int getImageChunkOverhead();

    public static native int getGifTextElementTypeGif();
    public static native int getGifTextElementTypeImage();
    public static native int getGifTextElementTypeText();
    public static native int getGifTextResultReady();
    public static native int getGifTextResultInvalidId();
    public static native int getGifTextResultFileTooLarge();
    public static native int getGifTextResultNoStorage();
    public static native int getGifTextResultMd5Failed();
    public static native int getGifTextResultWriteFailed();
    public static native int getGifTextResultPacketLost();
    public static native int getGifTextStatusNotExists();
    public static native int getGifTextStatusUploaded();
    public static native int getGifTextScreenWidth();
    public static native int getGifTextScreenHeight();
    public static native int getGifTextContentHeight();
    public static native int getGifTextPosCenter();
    public static native int getGifTextMaxGifSize();
    public static native int getGifTextMaxGifCount();
    public static native int getGifTextMaxImageCount();
    public static native int getGifTextCmdGifUploadStart();
    public static native int getGifTextCmdGifStatusQuery();
    public static native int getGifTextCmdImageUploadStart();
    public static native int getGifTextCmdImageStatusQuery();

    public static void validateGifUpload(int gifId, byte[] fileData) {
        if (fileData == null || fileData.length == 0) {
            throw new IllegalArgumentException("[guide01_protocol] fileData is null or empty");
        }
        int maxCount = getGifTextMaxGifCount();
        if (gifId < 0 || gifId >= maxCount) {
            throw new IllegalArgumentException("[guide01_protocol] gifId=" + gifId + " out of range (0-" + (maxCount - 1) + ")");
        }
        int maxSize = getGifTextMaxGifSize();
        if (fileData.length > maxSize) {
            throw new IllegalArgumentException("[guide01_protocol] fileData size " + fileData.length + " exceeds max " + maxSize);
        }
    }

    public static void validateImageUpload(int imageId, byte[] fileData) {
        if (fileData == null || fileData.length == 0) {
            throw new IllegalArgumentException("[guide01_protocol] fileData is null or empty");
        }
        int maxCount = getGifTextMaxImageCount();
        if (imageId < 0 || imageId >= maxCount) {
            throw new IllegalArgumentException("[guide01_protocol] imageId=" + imageId + " out of range (0-" + (maxCount - 1) + ")");
        }
        int maxSize = getGifTextMaxGifSize();
        if (fileData.length > maxSize) {
            throw new IllegalArgumentException("[guide01_protocol] fileData size " + fileData.length + " exceeds max " + maxSize);
        }
    }

    public static native int gifTextParseUploadResponse(byte[] data);
    public static native int[][] gifTextParseStatusResponse(byte[] data);
    /** 0x33 単一照会レスポンス: [id, status, file_size, md5_0..3] = 7要素, エラー時null */
    public static native int[] gifTextParseSingleGifStatusResponse(byte[] data);

    public static native byte[] gifTextUploadGif(int gifId, byte[] fileData);
    public static native byte[] gifTextUploadImage(int imageId, byte[] fileData);
    public static native byte[] gifTextUploadGifData(int totalPackets, int currentIndex, byte[] data);
    public static native byte[] gifTextUploadImageData(int totalPackets, int currentIndex, byte[] data);
    public static native byte[] gifTextDisplayGifCenter(int gifId);
    public static native byte[] gifTextDisplayGifAt(int gifId, int x, int y);
    public static native byte[] gifTextDisplayGifWithText(int gifId, String text, int textY);
    public static native byte[] gifTextDisplayImageCenter(int imageId);
    public static native byte[] gifTextRemoveElement(int layerId);
    public static native byte[] gifTextClosePage();
    public static native byte[] gifTextStatusQueryGif(int gifId);
    public static native byte[] gifTextStatusQueryAllGifs();
    public static native byte[] gifTextStatusQueryImages();
    public static native byte[] gifTextDisplayElements(
        boolean showStatusBar,
        byte[] layerIds, byte[] types,
        int[] xs, int[] ys, int[] widths, int[] heights,
        byte[] resourceIds, byte[] fontSizes,
        byte[] rs, byte[] gs, byte[] bs,
        String[] texts
    );
}
