/*
 * Copyright (c) WhatsApp Inc. and its affiliates.
 * All rights reserved.
 *
 * This source code is licensed under the BSD-style license found in the
 * LICENSE file in the root directory of this source tree.
 */

package com.noptokai.stickers.domain.entity;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.PrimaryKey;

import lombok.Data;

@Data
@Entity
public class StickerPack {


    @PrimaryKey(autoGenerate = true)
    private long id;
    private String name;
    private String publisher;
    private String trayImageFile;

    private boolean animatedStickerPack;
    private boolean isWhitelisted;


    public StickerPack(
            long id,
            @NonNull String name,
            @NonNull String publisher,
            @NonNull String trayImageFile,
            boolean animatedStickerPack) {
        this.id = id;
        this.name = name;
        this.publisher = publisher;
        this.trayImageFile = trayImageFile;
        this.animatedStickerPack = animatedStickerPack;
    }

}
