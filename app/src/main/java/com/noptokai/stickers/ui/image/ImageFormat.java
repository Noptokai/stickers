package com.noptokai.stickers.ui.image;

import static com.noptokai.stickers.util.Constants.ANIMATED_STICKER_MAX_SIZE_KB;
import static com.noptokai.stickers.util.Constants.MIME_TYPE_PNG;
import static com.noptokai.stickers.util.Constants.MIME_TYPE_WEBP;
import static com.noptokai.stickers.util.Constants.EXTENSION_PNG;
import static com.noptokai.stickers.util.Constants.EXTENSION_WEBP;
import static com.noptokai.stickers.util.Constants.STICKER_MAX_SIZE_KB;
import static com.noptokai.stickers.util.Constants.STICKER_MAX_SIZE_PIXELS;
import static com.noptokai.stickers.util.Constants.TRAY_IMAGE_MAX_SIZE_KB;
import static com.noptokai.stickers.util.Constants.TRAY_IMAGE_MAX_SIZE_PIXELS;

import lombok.Getter;


@Getter
public enum ImageFormat {


    PNG(EXTENSION_PNG, MIME_TYPE_PNG, TRAY_IMAGE_MAX_SIZE_PIXELS, TRAY_IMAGE_MAX_SIZE_KB, false),
    WEBP(EXTENSION_WEBP, MIME_TYPE_WEBP, STICKER_MAX_SIZE_PIXELS, STICKER_MAX_SIZE_KB, true);


    private final String extension;
    private final String mimeType;
    private final float sizeInPixels;
    private final float maxSizeInKb;
    private float animationMaxSizeInKb;


    ImageFormat(String extension, String mimeType, float sizeInPixels, float maxSizeInKb, boolean animationCompatible) {
        this.extension = extension;
        this.mimeType = mimeType;
        this.sizeInPixels = sizeInPixels;
        this.maxSizeInKb = maxSizeInKb;
        if (animationCompatible) {
            animationMaxSizeInKb = ANIMATED_STICKER_MAX_SIZE_KB;
        }
    }
}
