package com.noptokai.stickers.entity;

import android.net.Uri;

import androidx.annotation.NonNull;

import java.io.Serial;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

import lombok.Data;


@Data
public class NewStickerPack implements Serializable {


    @Serial
    private static final long serialVersionUID = 666010L;

    private String name;
    private String publisher;
    private Uri trayIconImageUri;
    private boolean animatedStickerPack;
    private final List<Uri> stickerUris = new ArrayList<>();

    public void addStickers(@NonNull List<Uri> stickerUris) {
        this.stickerUris.addAll(stickerUris);
    }
}