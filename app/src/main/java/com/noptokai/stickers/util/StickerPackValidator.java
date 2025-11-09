package com.noptokai.stickers.util;


import static com.noptokai.stickers.util.Constants.EXTENSION_PNG;
import static com.noptokai.stickers.util.Constants.EXTENSION_WEBP;

import android.text.TextUtils;

import androidx.annotation.NonNull;

import com.noptokai.stickers.ui.viewmodel.uistate.StickerPackUiState;
import com.noptokai.stickers.ui.viewmodel.uistate.StickerUiState;
import com.noptokai.stickers.ui.viewmodel.uistate.TrayImageUiState;

import java.util.ArrayList;


public class StickerPackValidator {


    private static final int CHAR_COUNT_MAX = 128;


    public StickerPackValidator() {
    }

    public void validateCreation(StickerPackUiState stickerPack) {
        if (stickerPack.getIdentifier() != null) {
            throw new IllegalStateException("new sticker pack's id is not empty");
        }
        validateTextFields(stickerPack.getName(), stickerPack.getPublisher());
        validateTrayIconImage(stickerPack.getTrayImage());
        validateTrayIconImageContent(stickerPack.getTrayImage());
        validateStickers(stickerPack.getStickers());
    }

    public void validateUpdate(StickerPackUiState stickerPack, boolean updatedTrayImage, boolean updatedStickers) {
        validateTextFields(stickerPack.getName(), stickerPack.getPublisher());
        validateTrayIconImage(stickerPack.getTrayImage());
        if (updatedTrayImage) {
            validateTrayIconImageContent(stickerPack.getTrayImage());
        }
        if (updatedStickers) {
            validateStickers(stickerPack.getStickers());
        }
    }

    private void validateTextFields(String name, String publisher) {
        if (TextUtils.isEmpty(name)) {
            throw new IllegalStateException("sticker pack name is empty");
        }
        if (name.length() > CHAR_COUNT_MAX) {
            throw new IllegalStateException("sticker pack name cannot exceed " + CHAR_COUNT_MAX + " characters");
        }
        if (TextUtils.isEmpty(publisher)) {
            throw new IllegalStateException("sticker pack publisher is empty");
        }
        if (publisher.length() > CHAR_COUNT_MAX) {
            throw new IllegalStateException("sticker pack publisher cannot exceed " + CHAR_COUNT_MAX + " characters");
        }
    }

    private void validateTrayIconImage(TrayImageUiState trayImage) {
        if (trayImage == null) {
            throw new IllegalStateException("sticker pack tray image is empty");
        }
        if (trayImage.getUri() == null) {
            throw new IllegalStateException("sticker pack tray image uri is empty");
        }
        validateFileName(trayImage.getFileName(), EXTENSION_PNG);
    }

    private void validateTrayIconImageContent(TrayImageUiState trayImage) {
        if (trayImage.getContent() == null || trayImage.getContent().length == 0) {
            throw new IllegalStateException("sticker pack tray image content is empty");
        }
    }

    private void validateTrayIconImageWithoutContent(TrayImageUiState trayImage) {
        if (trayImage == null) {
            throw new IllegalStateException("sticker pack tray image is empty");
        }
        if (trayImage.getUri() == null) {
            throw new IllegalStateException("sticker pack tray image uri is empty");
        }
        validateFileName(trayImage.getFileName(), EXTENSION_PNG);
    }

    private void validateStickers(ArrayList<StickerUiState> stickers) {
        assert stickers != null;
        stickers.forEach(this::validateSticker);
    }

    private void validateSticker(@NonNull StickerUiState sticker) {
        if (sticker.getUri() == null) {
            throw new IllegalStateException("sticker uri can not be null");
        }
        validateFileName(sticker.getFileName(), EXTENSION_WEBP);
    }

    private void validateFileName(String fileName, @NonNull String expectedExtension) {
        if (TextUtils.isEmpty(fileName)) {
            throw new IllegalStateException("image file name cannot be empty");
        }
        if (!fileName.endsWith(expectedExtension)) {
            throw new IllegalStateException("image file should be " + expectedExtension + " file, image file name is: " + fileName);
        }
        if (fileName.contains("..") || fileName.contains("/")) {
            throw new IllegalStateException("the file name should not contain .. or / to prevent directory traversal, image file is:" + fileName);
        }
    }

}
