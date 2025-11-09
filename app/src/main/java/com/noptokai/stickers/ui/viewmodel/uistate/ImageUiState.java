package com.noptokai.stickers.ui.viewmodel.uistate;

import android.net.Uri;
import android.os.Parcelable;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import lombok.Data;


@Data
public abstract class ImageUiState implements Parcelable {


    private String fileName;
    private Uri uri;
    private byte[] content;
    private boolean temp;


    public ImageUiState() {
    }

    public ImageUiState(@NonNull String fileName, @Nullable Uri uri) {
        this.fileName = fileName;
        this.uri = uri;
    }

    public ImageUiState(@NonNull String fileName, @Nullable Uri uri, byte[] content) {
        this.fileName = fileName;
        this.uri = uri;
        this.content = content;
    }

    public ImageUiState(@NonNull String fileName, @Nullable Uri uri, byte[] content, boolean temp) {
        this.fileName = fileName;
        this.uri = uri;
        this.content = content;
        this.temp = temp;
    }

}
