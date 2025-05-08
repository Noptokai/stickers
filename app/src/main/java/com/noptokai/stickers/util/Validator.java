package com.noptokai.stickers.util;


import static com.noptokai.stickers.util.Constants.WEBP_EXTENSION;

import android.content.Context;
import android.text.TextUtils;

import androidx.annotation.NonNull;

import com.noptokai.stickers.entity.NewStickerPack;


public class Validator {


    private static final int CHAR_COUNT_MAX = 128;


    public Validator(){
    }

    public void validateNewStickerPack(@NonNull Context context, NewStickerPack newStickerPack){
        if (TextUtils.isEmpty(newStickerPack.getPublisher())) {
            throw new IllegalStateException("sticker pack publisher is empty");
        }
        if (newStickerPack.getPublisher().length() > CHAR_COUNT_MAX) {
            throw new IllegalStateException("sticker pack publisher cannot exceed " + CHAR_COUNT_MAX + " characters");
        }
        if (TextUtils.isEmpty(newStickerPack.getName())) {
            throw new IllegalStateException("sticker pack name is empty");
        }
        if (newStickerPack.getName().length() > CHAR_COUNT_MAX) {
            throw new IllegalStateException("sticker pack name cannot exceed " + CHAR_COUNT_MAX + " characters");
        }
        if (newStickerPack.getTrayIconImageUri() == null) {
            throw new IllegalStateException("sticker pack tray image Uri is empty");
        }
        if(newStickerPack.getStickerUris() != null){
            newStickerPack.getStickerUris().forEach(uri -> validateSticker(Util.getFileName(context.getContentResolver(), uri)));
        }
    }

    public void validateIdentifier(final String identifier){
        if (TextUtils.isEmpty(identifier)) {
            throw new IllegalStateException("identifier cannot be empty");
        }
        try{
            Long.parseLong(identifier);
        } catch (NumberFormatException e) {
            throw new IllegalStateException("identifier is not a number");
        }
    }

    private void validateSticker(String imageFile) {
        if (TextUtils.isEmpty(imageFile)) {
            throw new IllegalStateException("sticker image_file cannot be empty");
        }
        if (!imageFile.endsWith(WEBP_EXTENSION)) {
            throw new IllegalStateException("image file for stickers should be webp files, image file is: " + imageFile);
        }
        if (imageFile.contains("..") || imageFile.contains("/")) {
            throw new IllegalStateException("the file name should not contain .. or / to prevent directory traversal, image file is:" + imageFile);
        }
    }

}
